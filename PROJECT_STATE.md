# PROJECT STATE

| Field | Value |
|---|---|
| Version | 1.0.0-rc1 (versionCode 1) |
| applicationId | com.volyarx.fitness (debug: com.volyarx.fitness.debug) |
| Release status | **RELEASE CANDIDATE** — built, signed, automated tests PASS; not yet tested on a physical device |
| Build | PASS — `assembleDebug`, `assembleRelease` (R8, signed v2) |
| Lint | PASS — 0 errors, 8 warnings (plural suggestions for short labels, v26 icon folder) |
| Tests | PASS — 63/63 (JVM + Robolectric) |
| Exercises | 111 (RU/EN; IT names/UI, texts fall back to EN) |
| Animations | 36 motions; 37 exercises READY (automated checks passed); 74 ANIMATION_PENDING; 0 expert-verified |
| Programs | 13 templates + generator + builder |
| Built from commit | `aac1b01` |
| Repository | local only — private GitHub repo `volyar-x-fitness` not created yet (integration lacks permission) |

## Release APK (1.0.0-rc1)
| File | Size | SHA-256 |
|---|---|---|
| VolyarX-Fitness-1.0.0-rc1-release.apk | 2 352 425 B | `a9a8cf298f7992e347e61979b452b156ee97e0ffe94af1a7490c1c5b581b19c7` |
| VolyarX-Fitness-1.0.0-rc1-debug.apk | 21 514 478 B | `b9626c4c4746269c8a503ede19aac3d71e980436992554fff0ed26ad786f7993` |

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
