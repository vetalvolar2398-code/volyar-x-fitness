#!/usr/bin/env python3
"""Builds the versioned exercise encyclopedia.

Outputs:
  core/model/src/main/resources/catalog/exercises.json  (bundled in the app, offline)
  EXERCISE_MANIFEST.json                                (repository-level summary)
Run:  python3 tools/catalog/build_catalog.py
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from families import FAM, SRC
from exercises import X, M

SCHEMA_VERSION = 1
CATALOG_VERSION = "1.0.0"
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DIFF = {"B": "BEGINNER", "I": "INTERMEDIATE", "A": "ADVANCED"}

def build():
    ids = {x["id"] for x in X}
    out, errors = [], []
    for x in X:
        f = FAM[x["fam"]]
        for ref in x.get("alt", []) + x.get("pre", []):
            if ref not in ids: errors.append(f"{x['id']}: unknown reference {ref}")
        contra = list(dict.fromkeys(f["contra"] + x.get("contra_extra", [])))
        if x["fam"] in ("WARM_UP", "COOL_DOWN", "MOBILITY") and x["n"] == 0: contra = x.get("contra_extra", [])
        reps = x.get("reps", (8, 12))
        dur = x.get("dur")
        rec = {
            "id": x["id"], "slug": x["id"].replace("_", "-"),
            "nameRu": x["ru"], "nameEn": x["en"], "nameIt": x["it"],
            "description": {"ru": x["d"][0], "en": x["d"][1]},
            "exerciseFamily": x["fam"],
            "equipmentType": x.get("eq", "KETTLEBELL"),
            "equipmentCount": x["n"],
            "difficulty": DIFF[x["diff"]],
            "primaryMuscles": [M[m] for m in x["prim"]],
            "secondaryMuscles": [M[m] for m in x["sec"] if m],
            "movementPattern": x["pat"],
            "ballistic": x.get("ball", False),
            "instructions": {"ru": x["sru"], "en": x["sen"]},
            "breathingInstructions": {"ru": f["br"][0], "en": f["br"][1], "it": f["br"][2]},
            "commonMistakes": {"ru": f["mis"][0], "en": f["mis"][1]},
            "safetyWarnings": {"ru": f["safe"][0], "en": f["safe"][1], "it": f["safe"][2]},
            "contraindications": contra,
            "prerequisites": x.get("pre", []),
            "unilateral": x.get("uni", False),
            "sideSwitchRequired": x.get("uni", False),
            "recommendedReps": {"min": reps[0], "max": reps[1]} if reps else None,
            "recommendedDuration": {"min": dur[0], "max": dur[1]} if dur else {"min": 30, "max": 45},
            "animationAsset": f"motion:{x['motion']}" if x["motion"] else None,
            "thumbnailAsset": None,
            "animationStatus": "READY" if x["motion"] else "ANIMATION_PENDING",
            # READY motions are verified by MotionLibraryTest (automated geometry checks only).
            "verificationStatus": "AUTOMATED_CHECKS_PASSED" if x["motion"] else "UNVERIFIED",
            "sourceReferences": [SRC[s] for s in f["src"]],
            "alternativeExercises": x.get("alt", []),
        }
        out.append({k: v for k, v in rec.items() if v is not None})
    if errors:
        print("\n".join(errors)); sys.exit(1)
    catalog = {"schemaVersion": SCHEMA_VERSION, "catalogVersion": CATALOG_VERSION, "exercises": out}
    res = os.path.join(ROOT, "core/model/src/main/resources/catalog/exercises.json")
    os.makedirs(os.path.dirname(res), exist_ok=True)
    with open(res, "w", encoding="utf-8") as fh: json.dump(catalog, fh, ensure_ascii=False, indent=1)
    fams = {}
    for r in out: fams.setdefault(r["exerciseFamily"], [0, 0]); fams[r["exerciseFamily"]][0] += 1; fams[r["exerciseFamily"]][1] += r["animationStatus"] == "READY"
    manifest = {
        "schemaVersion": SCHEMA_VERSION, "catalogVersion": CATALOG_VERSION,
        "totalExercises": len(out),
        "animationReady": sum(r["animationStatus"] == "READY" for r in out),
        "animationPending": sum(r["animationStatus"] != "READY" for r in out),
        "expertVerified": 0,
        "note": "READY = procedural animation exists and passes automated biomechanical checks. No exercise has been verified by a qualified coach yet.",
        "families": {k: {"total": v[0], "ready": v[1]} for k, v in sorted(fams.items())},
        "exercises": [{"id": r["id"], "nameRu": r["nameRu"], "nameEn": r["nameEn"], "family": r["exerciseFamily"],
                       "difficulty": r["difficulty"], "animationStatus": r["animationStatus"],
                       "verificationStatus": r["verificationStatus"], "animationAsset": r.get("animationAsset")} for r in out],
    }
    with open(os.path.join(ROOT, "EXERCISE_MANIFEST.json"), "w", encoding="utf-8") as fh: json.dump(manifest, fh, ensure_ascii=False, indent=2)
    print(f"catalog: {len(out)} exercises, {manifest['animationReady']} animation-ready")

if __name__ == "__main__":
    build()
