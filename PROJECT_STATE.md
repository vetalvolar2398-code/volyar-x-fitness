# PROJECT STATE

| Field | Value |
|---|---|
| Version | 1.0.0-rc2 (versionCode 2) |
| applicationId | com.volyarx.fitness (debug: com.volyarx.fitness.debug) |
| Release status | **RELEASE CANDIDATE** — built, signed, automated tests PASS; not yet tested on a physical device |
| Build | PASS — `assembleDebug`, `assembleRelease` (R8, signed v2) |
| Lint | PASS — 0 errors, 8 warnings (plural suggestions for short labels, v26 icon folder) |
| Tests | PASS — 63/63 (JVM + Robolectric) |
| Exercises | 111 (RU/EN; IT names/UI, texts fall back to EN) |
| Animations | 36 motions; 37 exercises READY (automated checks passed); 74 ANIMATION_PENDING; 0 expert-verified |
| Programs | 13 templates + generator + builder |
| Built from commit | see tag v1.0.0-rc2 |
| Repository | https://github.com/vetalvolar2398-code/volyar-x-fitness (public) |

## Release APK (1.0.0-rc2)
| File | Size | SHA-256 |
|---|---|---|
| VolyarX-Fitness-1.0.0-rc2-release.apk | 2 368 805 B | `ba4306c0a503c7ba95cbc9255f2cd8963193f7c7811b466c6e354be258eebd18` |

Published on GitHub Releases (tag v1.0.0-rc2) by the publish-release workflow. Previous: v1.0.0-rc1.

3D trainer (since 1.0.0-rc3): skinned GLB mannequin (`app/src/main/assets/avatar/mannequin.glb`, mesh from the founder's reference via TRELLIS image-to-3D, MIT; rigged by `tools/character/build_avatar.py`), motions retargeted by `engine/trainer/avatar/AvatarPose.kt`, GPU skinning in `app/ui/trainer/AvatarGlRenderer.kt`, CPU fallback `AvatarRaster.kt`; green highlight of working muscles, auto-framing (`SceneBuilder.fitCamera`). Known: small skin spike at the upper back in deep hinges; GL path not yet tested on a physical device.

Signing certificate SHA-256: `2F:07:AE:80:F5:4D:BB:93:81:6F:C5:AA:06:EF:95:E7:C8:BC:A7:B0:F7:ED:0B:25:F8:7C:32:0C:AE:F5:70:3B`

## Stage statuses
| Stage | Status |
|---|---|
| Architecture, modules | IMPLEMENTED |
| Exercise catalog | IMPLEMENTED, TESTED |
| Procedural trainer + validator | IMPLEMENTED, TESTED (automated) |
| Workout engine | IMPLEMENTED, TESTED |
| Programs / generator / builder | IMPLEMENTED, TESTED |
| Data layer | IMPLEMENTED, TESTED |
| UI (all screens) | IMPLEMENTED, TESTED (Robolectric render + flows) |
| Voice coach (TTS) | IMPLEMENTED; phrases TESTED; real TTS output NOT tested (needs device) |
| CI workflow | WRITTEN, not yet executed on GitHub (no repository yet) |
| Device testing | BLOCKED — no emulator/KVM in the cloud environment, no device attached |
| Expert technique review | NOT STARTED — requires a certified coach |

## Known issues / limitations
* Not run on real hardware: TTS voices, audio focus during calls, vibration, performance of the Canvas trainer on low-end phones are unverified.
* Gradle wrapper has no `distributionSha256Sum` (official checksum host blocked from the build environment); CI validates the wrapper jar.
* Italian exercise descriptions/instructions fall back to English.
* AMRAP and Tabata exist in programs; the builder supports Tabata but not AMRAP.

## Next task
Install the release APK on a phone and walk through: onboarding → generator → full workout with voice → summary → progress; report issues.
Then create the private GitHub repository and push (see BUILD_INSTRUCTIONS.md).
