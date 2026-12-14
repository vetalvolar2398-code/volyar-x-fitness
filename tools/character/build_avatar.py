"""
VOLYAR X FITNESS — character pipeline (Blender 4.x, headless).

Turns a static humanoid mesh (e.g. an Image-to-3D result in GLB/OBJ) into the app's skinned avatar:
  1. import, keep the largest connected piece, normalise orientation (Z up, facing -Y), height 1.70 m,
  2. decimate to a mobile-friendly triangle budget, smooth normals,
  3. place a humanoid skeleton from body landmarks (heights follow the motion engine's anthropometry),
  4. skin it (Blender bone-heat automatic weights, with fallbacks and clean-up),
  5. label every vertex with a muscle zone (for the green highlight) and bake ambient occlusion,
  6. write a glTF 2.0 binary (GLB) with POSITION, NORMAL, COLOR_0, JOINTS_0, WEIGHTS_0 and a skin.

COLOR_0 is data, not a colour:  r = (muscle index + 1) / 64 (0 = none), g = zone strength 0..1,
b = ambient occlusion 0..1, a = 1. Muscle order = core.model.Muscle.

Usage:
  blender -b -P tools/character/build_avatar.py -- --input in.glb --output out.glb [--faces 90000] [--group body]
"""
import argparse
import json
import math
import struct
import sys

import bmesh
import bpy
import numpy as np
from mathutils import Vector

MUSCLES = ["QUADRICEPS", "HAMSTRINGS", "GLUTES", "ADDUCTORS", "CALVES", "HIP_FLEXORS",
           "LOWER_BACK", "UPPER_BACK", "LATS", "TRAPS", "CHEST",
           "FRONT_DELTS", "SIDE_DELTS", "REAR_DELTS", "BICEPS", "TRICEPS", "FOREARMS",
           "ABS", "OBLIQUES"]
M = {n: i for i, n in enumerate(MUSCLES)}

# Joint heights of the motion engine's skeleton (engine/trainer Anthro, standing, metres).
HEIGHT = 1.70
Z_ANKLE, Z_KNEE, Z_HIP, Z_NECK, Z_SHOULDER, Z_HEAD = 0.075, 0.505, 0.945, 1.465, 1.435, 1.595
UPPER_ARM, FOREARM, HAND = 0.33, 0.26, 0.07


def log(*a):
    print("[avatar]", *a, flush=True)


def args():
    argv = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
    p = argparse.ArgumentParser()
    p.add_argument("--input", required=True)
    p.add_argument("--output", required=True)
    p.add_argument("--faces", type=int, default=90000)
    p.add_argument("--group", default=None, help="OBJ group/object name to keep")
    p.add_argument("--ao-samples", type=int, default=48)
    p.add_argument("--report", default=None, help="write landmark/bone JSON report here")
    return p.parse_args(argv)


# ---------------------------------------------------------------- import & normalise
def import_mesh(path, group):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    if path.lower().endswith(".obj"):
        bpy.ops.wm.obj_import(filepath=path, use_split_groups=True, use_split_objects=True)
    else:
        bpy.ops.import_scene.gltf(filepath=path)
    meshes = [o for o in bpy.context.scene.objects if o.type == "MESH"]
    if group:
        meshes = [o for o in meshes if o.name.split(".")[0] == group] or meshes
    for o in list(bpy.context.scene.objects):
        if o not in meshes:
            bpy.data.objects.remove(o, do_unlink=True)
    for o in meshes:
        o.parent = None
    bpy.ops.object.select_all(action="DESELECT")
    for o in meshes:
        o.select_set(True)
    bpy.context.view_layer.objects.active = meshes[0]
    if len(meshes) > 1:
        bpy.ops.object.join()
    obj = bpy.context.view_layer.objects.active
    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
    # drop materials, UVs, colours: the app shades the avatar itself
    obj.data.materials.clear()
    for uv in list(obj.data.uv_layers):
        obj.data.uv_layers.remove(uv)
    for ca in list(obj.data.color_attributes):
        obj.data.color_attributes.remove(ca)
    return obj


def keep_largest_piece(obj):
    bm = bmesh.new()
    bm.from_mesh(obj.data)
    bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-5)
    bm.verts.ensure_lookup_table()
    seen = set()
    islands = []
    for v in bm.verts:
        if v.index in seen:
            continue
        stack, isl = [v], []
        seen.add(v.index)
        while stack:
            x = stack.pop()
            isl.append(x)
            for e in x.link_edges:
                o = e.other_vert(x)
                if o.index not in seen:
                    seen.add(o.index)
                    stack.append(o)
        islands.append(isl)
    islands.sort(key=len, reverse=True)
    drop = [v for isl in islands[1:] for v in isl]
    log("pieces", len(islands), "dropping", len(drop), "verts")
    if drop:
        bmesh.ops.delete(bm, geom=drop, context="VERTS")
    bm.to_mesh(obj.data)
    bm.free()


def verts(obj):
    a = np.empty(len(obj.data.vertices) * 3, dtype=np.float64)
    obj.data.vertices.foreach_get("co", a)
    return a.reshape(-1, 3)


def transform(obj, mat3=None, offset=None, scale=None):
    v = verts(obj)
    if mat3 is not None:
        v = v @ np.asarray(mat3).T
    if scale is not None:
        v = v * scale
    if offset is not None:
        v = v + offset
    obj.data.vertices.foreach_set("co", v.ravel())
    obj.data.update()


def normalise(obj):
    v = verts(obj)
    ext = v.max(0) - v.min(0)
    up = int(np.argmax(ext))
    if up != 2:  # put the tallest axis on Z
        m = np.eye(3)
        m[[2, up]] = m[[up, 2]]
        transform(obj, m)
        v = verts(obj)
    h = v[:, 2].max() - v[:, 2].min()
    z0 = v[:, 2].min()
    # shoulders are wider than deep: make shoulder width lie on X
    band = v[(v[:, 2] > z0 + 0.74 * h) & (v[:, 2] < z0 + 0.84 * h)]
    ex = band.max(0) - band.min(0)
    if ex[1] > ex[0]:
        transform(obj, [[0, -1, 0], [1, 0, 0], [0, 0, 1]])
        v = verts(obj)
    # head up, feet down: feet are wider (front-back) than the head
    top = v[v[:, 2] > v[:, 2].max() - 0.06 * h]
    bot = v[v[:, 2] < z0 + 0.06 * h]
    if np.ptp(top[:, 1]) > np.ptp(bot[:, 1]) * 1.3:
        transform(obj, [[1, 0, 0], [0, -1, 0], [0, 0, -1]])
        v = verts(obj)
    z0 = v[:, 2].min()
    # toes point forward (-Y): compare the foot sole band with the ankle band
    sole = v[v[:, 2] < z0 + 0.02 * h]
    ankle = v[(v[:, 2] > z0 + 0.045 * h) & (v[:, 2] < z0 + 0.065 * h)]
    if sole[:, 1].mean() > ankle[:, 1].mean():
        transform(obj, [[-1, 0, 0], [0, -1, 0], [0, 0, 1]])
        v = verts(obj)
    s = HEIGHT / (v[:, 2].max() - v[:, 2].min())
    transform(obj, scale=s)
    v = verts(obj)
    ankle = v[(v[:, 2] > v[:, 2].min() + 0.055) & (v[:, 2] < v[:, 2].min() + 0.1)]
    off = np.array([-ankle[:, 0].mean(), -ankle[:, 1].mean(), -v[:, 2].min()])
    transform(obj, offset=off)
    log("normalised: scale", round(s, 4))


def decimate(obj, faces):
    n = len(obj.data.polygons)
    tri = sum(len(p.vertices) - 2 for p in obj.data.polygons)
    if tri > faces:
        mod = obj.modifiers.new("dec", "DECIMATE")
        mod.ratio = faces / tri
        mod.use_collapse_triangulate = True
        bpy.ops.object.modifier_apply(modifier=mod.name)
    mod = obj.modifiers.new("tri", "TRIANGULATE")
    bpy.ops.object.modifier_apply(modifier=mod.name)
    bpy.ops.object.shade_smooth()
    log("faces", n, "->", len(obj.data.polygons))


# ---------------------------------------------------------------- landmarks
def clusters2d(pts, cell=0.015):
    """Connected components of 2D points on a grid; returns list of index arrays."""
    if len(pts) == 0:
        return []
    keys = np.floor(pts / cell).astype(int)
    cells = {}
    for i, k in enumerate(map(tuple, keys)):
        cells.setdefault(k, []).append(i)
    seen, out = set(), []
    for k in cells:
        if k in seen:
            continue
        stack, comp = [k], []
        seen.add(k)
        while stack:
            c = stack.pop()
            comp.extend(cells[c])
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    n = (c[0] + dx, c[1] + dy)
                    if n in cells and n not in seen:
                        seen.add(n)
                        stack.append(n)
        out.append(np.array(comp))
    return out


def slice_at(v, z, half=0.008):
    return np.where(np.abs(v[:, 2] - z) < half)[0]


def leg_center(v, z, side):
    idx = slice_at(v, z)
    p = v[idx]
    p = p[p[:, 0] * side > 0.0]
    if len(p) == 0:
        return np.array([0.09 * side, 0.0, z])
    cl = clusters2d(p[:, :2])
    cl.sort(key=lambda c: abs(p[c, 0].mean()))  # innermost cluster = leg (hands are outside)
    q = p[cl[0]]
    return np.array([(q[:, 0].min() + q[:, 0].max()) / 2, (q[:, 1].min() + q[:, 1].max()) / 2, z])


def torso_center(v, z):
    p = v[slice_at(v, z)]
    cl = clusters2d(p[:, :2])
    cl.sort(key=lambda c: abs(p[c, 0].mean()))
    q = p[cl[0]]
    return np.array([0.0, (q[:, 1].min() + q[:, 1].max()) / 2, z])


def trace_arm(v, side, shoulder):
    """Follow the arm from the shoulder down to the fingertips using horizontal slices."""
    path = [shoulder]
    prev = shoulder
    z = shoulder[2] - 0.06
    tip = None
    while z > 0.35:
        p = v[slice_at(v, z, 0.006)]
        p = p[p[:, 0] * side > 0.02]
        found = None
        for c in clusters2d(p[:, :2]):
            q = p[c]
            cen = q.mean(0)
            # the arm is the outermost blob, near the previous point, narrower than the torso
            if np.ptp(q[:, 0]) < 0.16 and np.linalg.norm(cen[:2] - prev[:2]) < 0.09 and cen[0] * side > 0.10:
                if found is None or abs(cen[0]) > abs(found[0]):
                    found = cen
        if found is not None:
            found = np.array([found[0], found[1], z])
            path.append(found)
            prev = found
            tip = found
        elif tip is not None and shoulder[2] - z > 0.45:
            break
        z -= 0.01
    return np.array(path)


def along(path, dist):
    acc = 0.0
    for a, b in zip(path[:-1], path[1:]):
        d = np.linalg.norm(b - a)
        if acc + d >= dist:
            return a + (b - a) * ((dist - acc) / max(d, 1e-6))
        acc += d
    return path[-1]


def skeleton(obj):
    v = verts(obj)
    bones = {}
    pel = torso_center(v, Z_HIP + 0.02)
    pelvis = np.array([0.0, pel[1], Z_HIP])
    spine_z, chest_z = 1.12, 1.29
    spine = torso_center(v, spine_z)
    chest = torso_center(v, chest_z)
    neck = torso_center(v, Z_NECK)
    head = torso_center(v, Z_HEAD)
    bones["pelvis"] = (pelvis, np.array([0, spine[1], spine_z]), None)
    bones["spine"] = (bones["pelvis"][1], np.array([0, chest[1], chest_z]), "pelvis")
    bones["chest"] = (bones["spine"][1], neck, "spine")
    # neck and head bones stay vertical: the retargeter maps their rest direction onto the
    # motion's neck->head line, so a tilted rest bone would bend the head in every pose
    bones["neck"] = (neck, np.array([0, neck[1], 1.535]), "chest")
    bones["head"] = (bones["neck"][1], np.array([0, neck[1], HEIGHT]), "neck")
    report = {"arms": {}}
    for side, s in (("l", 1), ("r", -1)):
        # shoulder joint: inside the deltoid, ~4.5 cm in from the outer arm surface at shoulder height
        band = v[(np.abs(v[:, 2] - (Z_SHOULDER - 0.02)) < 0.02) & (v[:, 0] * s > 0)]
        outer = np.abs(band[:, 0]).max()
        sx = (outer - 0.06) * s
        sh_y = band[np.abs(band[:, 0]) > outer - 0.08][:, 1].mean()
        shoulder = np.array([sx, sh_y, Z_SHOULDER])
        path = trace_arm(v, s, shoulder)
        length = sum(np.linalg.norm(b - a) for a, b in zip(path[:-1], path[1:]))
        k = length / (UPPER_ARM + FOREARM + HAND + 0.1)  # path ends at the fingertips
        elbow = along(path, UPPER_ARM * k)
        wrist = along(path, (UPPER_ARM + FOREARM) * k)
        hand = along(path, (UPPER_ARM + FOREARM + HAND) * k)
        tip = path[-1]
        report["arms"][side] = {"path_points": len(path), "length": round(float(length), 3)}
        clav = np.array([0.035 * s, chest[1], Z_SHOULDER])
        bones[f"clavicle_{side}"] = (clav, shoulder, "chest")
        bones[f"upperarm_{side}"] = (shoulder, elbow, f"clavicle_{side}")
        bones[f"forearm_{side}"] = (elbow, wrist, f"upperarm_{side}")
        bones[f"hand_{side}"] = (wrist, tip if np.linalg.norm(tip - wrist) > 0.05 else hand, f"forearm_{side}")
        knee = leg_center(v, Z_KNEE, s)
        # hip joint: extend the upper-thigh centre line (below the crotch) up to hip height
        thigh_pt = leg_center(v, Z_HIP - 0.2, s)
        k = (Z_HIP - Z_KNEE) / (thigh_pt[2] - Z_KNEE)
        hip = knee + (thigh_pt - knee) * k
        hip = np.array([np.clip(abs(hip[0]), 0.06, 0.13) * s, pelvis[1], Z_HIP])
        ankle = leg_center(v, Z_ANKLE, s)
        foot = v[(v[:, 2] < 0.05) & (v[:, 0] * s > 0)]
        toe = np.array([foot[:, 0].mean(), foot[:, 1].min() + 0.03, 0.025])
        bones[f"thigh_{side}"] = (hip, knee, "pelvis")
        bones[f"shin_{side}"] = (knee, ankle, f"thigh_{side}")
        bones[f"foot_{side}"] = (ankle, toe, f"shin_{side}")
    return bones, report


# ---------------------------------------------------------------- rig & weights
BONE_ORDER = ["pelvis", "spine", "chest", "neck", "head",
              "clavicle_l", "upperarm_l", "forearm_l", "hand_l", "clavicle_r", "upperarm_r", "forearm_r", "hand_r",
              "thigh_l", "shin_l", "foot_l", "thigh_r", "shin_r", "foot_r"]


def build_armature(obj, bones):
    arm_data = bpy.data.armatures.new("Rig")
    arm = bpy.data.objects.new("Rig", arm_data)
    bpy.context.scene.collection.objects.link(arm)
    bpy.context.view_layer.objects.active = arm
    bpy.ops.object.mode_set(mode="EDIT")
    eb = {}
    for name in BONE_ORDER:
        h, t, parent = bones[name]
        b = arm_data.edit_bones.new(name)
        b.head = Vector(h)
        b.tail = Vector(t)
        eb[name] = b
    for name in BONE_ORDER:
        parent = bones[name][2]
        if parent:
            eb[name].parent = eb[parent]
    bpy.ops.object.mode_set(mode="OBJECT")
    bpy.ops.object.select_all(action="DESELECT")
    obj.select_set(True)
    arm.select_set(True)
    bpy.context.view_layer.objects.active = arm
    bpy.ops.object.parent_set(type="ARMATURE_AUTO")
    return arm


def seg_dist(p, a, b):
    ab = b - a
    t = np.clip(((p - a) @ ab) / max(ab @ ab, 1e-9), 0, 1)
    return np.linalg.norm(p - (a + np.outer(t, ab)), axis=1), t


def weights(obj, bones):
    v = verts(obj)
    nv, nb = len(v), len(BONE_ORDER)
    w = np.zeros((nv, nb))
    gi = {g.index: BONE_ORDER.index(g.name) for g in obj.vertex_groups if g.name in BONE_ORDER}
    for vert in obj.data.vertices:
        for g in vert.groups:
            if g.group in gi:
                w[vert.index, gi[g.group]] = g.weight
    dist = np.stack([seg_dist(v, np.asarray(bones[n][0]), np.asarray(bones[n][1]))[0] for n in BONE_ORDER], 1)
    empty = w.sum(1) < 1e-4
    log("heat weights missing on", int(empty.sum()), "of", nv, "verts")
    # fallback: smooth inverse-distance weights to the nearest bones
    soft = np.exp(-(dist - dist.min(1, keepdims=True)) / 0.02)
    w[empty] = soft[empty]
    # arm / leg weights must not leak onto far-away torso skin (arms hang close to the body)
    allow = dist <= 0.16
    # image-to-3D meshes often fuse the hanging arm to the waist: an arm bone may only move skin
    # that is nearer to that arm than to the trunk or legs, so a swinging arm never drags the hip
    body = [BONE_ORDER.index(n) for n in BONE_ORDER if not n.startswith(("upperarm", "forearm", "hand"))]
    body_d = dist[:, body].min(1)
    for side in ("l", "r"):
        for b in ("upperarm", "forearm", "hand"):
            i = BONE_ORDER.index(f"{b}_{side}")
            allow[dist[:, i] > body_d + (0.01 if b == "upperarm" else 0.0), i] = False
    w = w * allow
    gone = w.sum(1) < 1e-6
    softm = np.where(allow, soft, 0.0) + 1e-9 * allow
    w[gone] = softm[gone]
    # keep the 4 strongest influences
    idx = np.argsort(-w, 1)[:, :4]
    top = np.take_along_axis(w, idx, 1)
    top = top / top.sum(1, keepdims=True)
    return idx.astype(np.uint8), top.astype(np.float32), dist


# ---------------------------------------------------------------- muscle zones
def muscle_zones(v, n, bones, joints, wts):
    """Return (muscle id or -1, strength) per vertex from the dominant bone and position around it."""
    dom = np.array([BONE_ORDER[i] for i in joints[:, 0]])
    mid = np.full(len(v), -1)
    stren = np.ones(len(v), dtype=np.float32)
    fwd = np.array([0, -1.0, 0])
    pelvis_z, neck_z = Z_HIP, Z_NECK
    for i in range(len(v)):
        b = dom[i]
        p = v[i]
        h, t, _ = bones[b]
        h = np.asarray(h); t = np.asarray(t)
        axis = (t - h) / max(np.linalg.norm(t - h), 1e-6)
        r = p - h
        tt = float(r @ axis) / max(np.linalg.norm(t - h), 1e-6)
        radial = r - axis * (r @ axis)
        rl = np.linalg.norm(radial)
        rd = radial / rl if rl > 1e-6 else radial
        front = float(rd @ fwd)
        side = 1 if p[0] > 0 else -1
        outer = float(rd[0] * side)
        name = None
        if b.startswith("thigh"):
            if tt < 0.18 and front > 0.4:
                name = "HIP_FLEXORS"
            elif front > 0.15 or (outer > 0.6 and front > -0.35):
                name = "QUADRICEPS"
            elif outer < -0.55:
                name = "ADDUCTORS"
            else:
                name = "HAMSTRINGS"
        elif b.startswith("shin"):
            if front < -0.2 and tt < 0.7:
                name = "CALVES"
        elif b == "pelvis":
            if front < -0.15 or (abs(p[0]) > 0.11 and front < 0.2):
                name = "GLUTES"
            elif front > 0.3 and abs(p[0]) > 0.06:
                name = "HIP_FLEXORS"
            elif front > 0.3:
                name = "ABS"
        elif b in ("spine", "chest"):
            hf = (p[2] - pelvis_z) / (neck_z - pelvis_z)
            ax = abs(p[0])
            if front > 0.25:
                if hf > 0.6 and ax > 0.025:
                    name = "CHEST"
                elif ax < 0.085 and hf < 0.62:
                    name = "ABS"
                elif hf < 0.62:
                    name = "OBLIQUES"
                else:
                    name = "CHEST"
            elif front < -0.25:
                if hf > 0.82:
                    name = "TRAPS"
                elif hf > 0.55 and ax < 0.09:
                    name = "UPPER_BACK"
                elif hf < 0.38 and ax < 0.085:
                    name = "LOWER_BACK"
                else:
                    name = "LATS"
            else:
                name = "LATS" if hf > 0.35 else "OBLIQUES"
        elif b.startswith("clavicle"):
            name = "TRAPS" if (p[2] > Z_SHOULDER + 0.01 and front < 0.3) else ("CHEST" if front > 0.2 else "SIDE_DELTS")
        elif b == "neck":
            name = "TRAPS" if front < 0.2 else None
        elif b.startswith("upperarm"):
            if tt < 0.33:
                name = "FRONT_DELTS" if front > 0.45 else ("REAR_DELTS" if front < -0.45 else "SIDE_DELTS")
            else:
                name = "BICEPS" if front > 0.0 else "TRICEPS"
        elif b.startswith("forearm"):
            name = "FOREARMS" if tt < 0.85 else None
        if name:
            mid[i] = M[name]
    return mid, stren


def smooth_strength(obj, mid):
    """Strength falls off where neighbouring vertices belong to another zone (soft highlight edges)."""
    me = obj.data
    e = np.empty(len(me.edges) * 2, dtype=np.int64)
    me.edges.foreach_get("vertices", e)
    e = e.reshape(-1, 2)
    same = np.ones(len(me.vertices))
    cnt = np.ones(len(me.vertices))
    diff = (mid[e[:, 0]] != mid[e[:, 1]]).astype(float)
    np.add.at(same, e[:, 0], 1 - diff)
    np.add.at(same, e[:, 1], 1 - diff)
    np.add.at(cnt, e[:, 0], 1)
    np.add.at(cnt, e[:, 1], 1)
    s = same / cnt
    for _ in range(2):
        acc = s.copy(); c = np.ones_like(s)
        np.add.at(acc, e[:, 0], s[e[:, 1]]); np.add.at(acc, e[:, 1], s[e[:, 0]])
        np.add.at(c, e[:, 0], 1); np.add.at(c, e[:, 1], 1)
        s = acc / c
    return np.clip(s * 1.25 - 0.1, 0.35, 1.0).astype(np.float32)


# ---------------------------------------------------------------- ambient occlusion
def bake_ao(obj, samples, reach=0.22):
    """Ambient occlusion per vertex: cosine-weighted hemisphere rays against the mesh itself (BVH)."""
    from mathutils.bvhtree import BVHTree
    me = obj.data
    bvh = BVHTree.FromObject(obj, bpy.context.evaluated_depsgraph_get())
    rng = np.random.default_rng(7)
    u = rng.random((samples, 2))
    # cosine-weighted directions around +Z
    r = np.sqrt(u[:, 0]); th = 2 * np.pi * u[:, 1]
    local = np.stack([r * np.cos(th), r * np.sin(th), np.sqrt(1 - u[:, 0])], 1)
    v = verts(obj)
    n = np.empty(len(me.vertices) * 3)
    me.vertices.foreach_get("normal", n)
    n = n.reshape(-1, 3)
    ao = np.ones(len(v), dtype=np.float32)
    for i in range(len(v)):
        z = n[i]
        t = np.array([1.0, 0, 0]) if abs(z[0]) < 0.9 else np.array([0, 1.0, 0])
        x = np.cross(z, t); x /= np.linalg.norm(x); y = np.cross(z, x)
        dirs = local[:, :1] * x + local[:, 1:2] * y + local[:, 2:3] * z
        origin = Vector(v[i] + z * 0.002)
        hit = 0
        for d in dirs:
            loc, _, _, dist = bvh.ray_cast(origin, Vector(d), reach)
            if loc is not None:
                hit += 1.0 - (dist / reach) * 0.5
        ao[i] = 1.0 - hit / samples
    log("ao min/mean", float(ao.min()), float(ao.mean()))
    return ao


# ---------------------------------------------------------------- GLB writer
def to_gltf(p):  # Blender (x, y, z) Z-up facing -Y  ->  glTF (x, z, -y) Y-up facing +Z
    p = np.asarray(p, dtype=np.float64)
    return np.stack([p[..., 0], p[..., 2], -p[..., 1]], -1)


def write_glb(path, pos, nrm, col, joints, wts, idx, bones):
    chunks, views, accessors = bytearray(), [], []

    def add(arr, comp, typ, target=None, minmax=False):
        nonlocal chunks
        while len(chunks) % 4:
            chunks += b"\0"
        data = np.ascontiguousarray(arr).tobytes()
        view = {"buffer": 0, "byteOffset": len(chunks), "byteLength": len(data)}
        if target:
            view["target"] = target
        views.append(view)
        chunks += data
        acc = {"bufferView": len(views) - 1, "componentType": comp, "count": int(arr.shape[0]), "type": typ}
        if minmax:
            acc["min"] = [float(x) for x in arr.min(0)]
            acc["max"] = [float(x) for x in arr.max(0)]
        accessors.append(acc)
        return len(accessors) - 1

    F, U8, U16, U32 = 5126, 5121, 5123, 5125
    a_pos = add(pos.astype(np.float32), F, "VEC3", 34962, True)
    a_nrm = add(nrm.astype(np.float32), F, "VEC3", 34962)
    a_col = add(col.astype(np.float32), F, "VEC4", 34962)
    a_jnt = add(joints.astype(np.uint8), U8, "VEC4", 34962)
    a_wgt = add(wts.astype(np.float32), F, "VEC4", 34962)
    big = idx.max() > 65535
    a_idx = add(idx.astype(np.uint32 if big else np.uint16).reshape(-1, 1), U32 if big else U16, "SCALAR", 34963)
    ibm = []
    nodes = []
    for i, n in enumerate(BONE_ORDER):
        h, t, parent = bones[n]
        hg, tg = to_gltf(h), to_gltf(t)
        m = np.eye(4)
        m[:3, 3] = -hg
        ibm.append(m.T.ravel())  # column-major
        nodes.append({"name": n, "translation": [float(x) for x in hg],
                      "extras": {"tail": [float(x) for x in tg], "parent": parent}})
    a_ibm = add(np.array(ibm, dtype=np.float32), F, "MAT4")
    joint_nodes = list(range(len(nodes)))
    nodes.append({"name": "Rig", "children": joint_nodes})
    nodes.append({"name": "Mannequin", "mesh": 0, "skin": 0})
    gltf = {
        "asset": {"version": "2.0", "generator": "volyarx build_avatar.py"},
        "scene": 0,
        "scenes": [{"nodes": [len(nodes) - 2, len(nodes) - 1]}],
        "nodes": nodes,
        "meshes": [{"name": "Mannequin", "primitives": [{
            "attributes": {"POSITION": a_pos, "NORMAL": a_nrm, "COLOR_0": a_col, "JOINTS_0": a_jnt, "WEIGHTS_0": a_wgt},
            "indices": a_idx, "mode": 4}],
            "extras": {"muscles": MUSCLES, "color0": "r=(muscle+1)/64 g=zone strength b=ambient occlusion"}}],
        "skins": [{"name": "Rig", "joints": joint_nodes, "inverseBindMatrices": a_ibm, "skeleton": len(nodes) - 2}],
        "accessors": accessors,
        "bufferViews": views,
        "buffers": [{"byteLength": len(chunks)}],
    }
    js = json.dumps(gltf, separators=(",", ":")).encode()
    while len(js) % 4:
        js += b" "
    while len(chunks) % 4:
        chunks += b"\0"
    total = 12 + 8 + len(js) + 8 + len(chunks)
    with open(path, "wb") as f:
        f.write(struct.pack("<III", 0x46546C67, 2, total))
        f.write(struct.pack("<II", len(js), 0x4E4F534A) + js)
        f.write(struct.pack("<II", len(chunks), 0x004E4942) + bytes(chunks))
    log("wrote", path, total, "bytes")


def drop_webbing(tris, v, joints, wts):
    """Image-to-3D meshes often stretch a thin membrane between a hanging arm and the hip.
    In rest pose it is invisible; once the arm moves it becomes a flat sheet. Remove every
    triangle below the armpit that joins arm-driven skin to trunk/leg-driven skin."""
    dom = np.array([BONE_ORDER[j] for j in joints[np.arange(len(joints)), wts.argmax(1)]])
    arm = np.char.startswith(dom, "forearm") | np.char.startswith(dom, "hand") | (np.char.startswith(dom, "upperarm") & (v[:, 2] < 1.2))
    body = np.isin(dom, ["pelvis", "spine", "thigh_l", "thigh_r", "shin_l", "shin_r"])
    bad = arm[tris].any(1) & body[tris].any(1)
    log("webbing triangles removed", int(bad.sum()))
    return tris[~bad]


def main():
    a = args()
    obj = import_mesh(a.input, a.group)
    keep_largest_piece(obj)
    normalise(obj)
    bpy.context.view_layer.objects.active = obj
    obj.select_set(True)
    decimate(obj, a.faces)
    bones, report = skeleton(obj)
    for n in BONE_ORDER:
        log(n, np.round(bones[n][0], 3), "->", np.round(bones[n][1], 3))
    build_armature(obj, bones)
    joints, wts, dist = weights(obj, bones)
    v = verts(obj)
    me = obj.data
    me.calc_normals_split() if hasattr(me, "calc_normals_split") else None
    nrm = np.empty(len(me.vertices) * 3)
    me.vertices.foreach_get("normal", nrm)
    nrm = nrm.reshape(-1, 3)
    mid, _ = muscle_zones(v, nrm, bones, joints, wts)
    stren = smooth_strength(obj, mid)
    ao = bake_ao(obj, a.ao_samples)
    tris = np.empty(len(me.polygons) * 3, dtype=np.int64)
    me.polygons.foreach_get("vertices", tris)
    tris = drop_webbing(tris.reshape(-1, 3), v, joints, wts).reshape(-1)
    col = np.stack([(mid + 1) / 64.0, np.where(mid >= 0, stren, 0), ao, np.ones(len(v))], 1)
    counts = {MUSCLES[k]: int((mid == k).sum()) for k in range(len(MUSCLES))}
    log("muscle vertices", counts)
    write_glb(a.output, to_gltf(v), to_gltf(nrm), col, joints, wts, tris, bones)
    if a.report:
        report["bones"] = {n: {"head": [round(float(x), 4) for x in to_gltf(bones[n][0])],
                               "tail": [round(float(x), 4) for x in to_gltf(bones[n][1])]} for n in BONE_ORDER}
        report["vertices"] = int(len(v)); report["triangles"] = int(len(tris) // 3); report["muscles"] = counts
        with open(a.report, "w") as f:
            json.dump(report, f, indent=1)


if __name__ == "__main__":
    main()
