# CLAUDE.md — working notes for AI agents

* Build: JDK 17+ (21 used), Android SDK 36. `./gradlew test :app:lintDebug :app:assembleDebug`.
* Catalog is generated: edit `tools/catalog/exercises.py` / `families.py`, then `python3 tools/catalog/build_catalog.py`. Never edit `exercises.json` by hand.
* UI strings are generated: edit `tools/i18n/strings.py`, run it. Default `values/` is Russian.
* A motion may be marked READY only when `MotionLibraryTest` passes with zero validator issues (both sides, 8 and 24 kg).
  Never mark anything `EXPERT_VERIFIED` — that requires a human specialist.
* Do not add automatic rep counting, camera, microphone, location, network or analytics.
* Never commit keystores or passwords (`*.jks`, `keystore.properties` are git-ignored). Release signing comes from env `VX_KEYSTORE_*` / CI secrets.
* Keep `applicationId` `com.volyarx.fitness`; increase `versionCode` for every distributed build.
* Room schema changes need a migration and a new exported schema in `data/schemas`.
* Diagnostics: `./gradlew :engine:trainer:test -DmotionReport=1 -Dmotion=<id>`; contact sheets `-Dpreviews=<dir>`.
* Screenshots: `./gradlew :app:testDebugUnitTest -Proborazzi.test.record=true` → `app/build/outputs/roborazzi`.
