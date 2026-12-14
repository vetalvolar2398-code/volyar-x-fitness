# Changelog

## 1.0.0-rc3 — 2026-12-14
The trainer is now a real 3D model instead of geometric primitives.
* Anatomical muscular mannequin mesh generated from the founder's original reference with image-to-3D (TRELLIS, MIT licence), rigged by `tools/character/build_avatar.py` (Blender, headless): 19-bone humanoid skeleton, automatic skin weights, webbing removal, muscle-zone vertex data, baked ambient occlusion, exported as GLB (`app/src/main/assets/avatar/mannequin.glb`).
* GPU skinning renderer (OpenGL ES 3.0) for the live trainer; a CPU rasteriser with the same lighting for thumbnails and screenshot tests.
* The existing validated motions are retargeted onto the skeleton; camera rotation and green working-muscle highlighting are kept.
* Nothing else in the app changed. Motions are still checked automatically only, with no expert review.

## 1.0.0-rc2 — 2026-12-12
New 3D trainer look (based on the founder's reference).
* Light grey anatomical mannequin with a faceless egg-shaped head, V-shaped torso and muscle-shaped limbs (lofted elliptical cross-sections instead of plain capsules), dark outlines for contrast.
* Muscle relief: pecs, six-pack, quads, hamstrings, calves, delts, biceps/triceps, lats, glutes.
* Working muscles glow bright green (with a soft halo) and stay visible at grazing angles, e.g. glutes in a side view.
* Auto-framing: the whole motion is fitted to the view, so the athlete is larger and never leaves the frame.
* Library thumbnails highlight the primary muscles.
* Motions themselves are unchanged (same automated checks, still no expert review).

## 1.0.0-rc1 — 2026-12-12
First release candidate.
* Exercise encyclopedia: 111 kettlebell/bodyweight exercises with technique, breathing, mistakes, safety, contraindications, sources.
* Procedural 3D trainer with 36 validated motions (37 exercises), muscle highlighting, rotation, speed control, left/right mirroring.
* Workout engine: Timed, Reps, Circuit, HIIT, Tabata, EMOM, AMRAP, Strength Sets, Custom; drift-free timing; pause/skip/restart/stop; manual rep confirmation; restore after process death.
* 13 programs, local workout generator (level, goal, bells, restrictions, history, RPE, age), workout builder.
* Voice coach on Android TTS (RU/EN/IT) with beep fallback, haptics, keep-screen-on, landscape layout.
* Progress analytics: streak, minutes, volume, RPE, 7-day and 8-week charts, history.
* Offline, no accounts, no analytics, no ads; only the VIBRATE permission; backups disabled.
