# Build & install

## Install on an Android phone (8.0+)
1. Download `VolyarX-Fitness-1.0.0-rc1-release.apk` to the phone.
2. Open it from Files/Downloads. Allow "Install unknown apps" for that app when Android asks.
3. Install → Open. Accept the safety notice, choose language and fill the profile.
* **Update**: install the newer APK over the old one — data is kept. This works only if it is signed with the same key and has a higher `versionCode`.
* The debug APK (`com.volyarx.fitness.debug`) installs side-by-side with the release build; use it only for testing.
* Voice: the app uses the phone's text-to-speech. If the voice is missing, install the language in Android Settings → System → Languages → Text-to-speech.

## Build from source
Requirements: JDK 17+ (21 recommended), Android SDK platform 36 + build-tools 36, Python 3 (only to regenerate catalog/strings).
```
./gradlew test :app:lintDebug          # all tests + lint
./gradlew :app:assembleDebug           # app/build/outputs/apk/debug
VX_KEYSTORE_PATH=... VX_KEYSTORE_PASSWORD=... VX_KEY_ALIAS=volyarx VX_KEY_PASSWORD=... ./gradlew :app:assembleRelease
```
Without signing variables `assembleRelease` produces an unsigned APK.

## GitHub (from a smartphone)
1. github.com → **+** → New repository → name `volyar-x-fitness` → **Private** → Create (no README).
2. Tell Claude it exists; it will attach the repo and push.
3. Settings → Secrets and variables → Actions → add `VX_KEYSTORE_BASE64` (base64 of the .jks), `VX_KEYSTORE_PASSWORD`, `VX_KEY_ALIAS`, `VX_KEY_PASSWORD`.
4. Actions → "Android build" → Run workflow. APKs and SHA256SUMS appear as the `volyar-x-fitness-apk` artifact.

## Publishing a release (GitHub Releases)
1. With the four signing secrets set, CI publishes the release itself. Without them the tag build still runs tests, but publishes nothing
   (an unsigned APK is never published); the release is then created manually and the APK signed locally with the owner's key.
2. In `app/build.gradle.kts` increase `versionCode` by 1 and set `versionName` (e.g. `1.0.1`). Commit and push.
3. Create a tag `v` + versionName on that commit, e.g. on github.com: Releases → Draft a new release → Choose a tag → `v1.0.1` → **Create new tag**, target `main`, then **cancel** the draft page (the workflow creates the release itself), or from a computer `git tag v1.0.1 && git push origin v1.0.1`.
4. The workflow checks that the tag matches `versionName`, runs all tests and lint, builds the signed APK and publishes the release
   with `VolyarX-Fitness-<version>-release.apk` and its SHA-256. Tags with a `-` (e.g. `v1.0.0-rc1`) are marked as pre-release.
5. Users update by downloading the new APK from the Releases page and installing it over the old one.
