# Signed release APKs

Each `VolyarX-Fitness-<version>-release.apk` here is signed with the owner's private key (kept outside the repository)
and is published automatically as a GitHub Release by `.github/workflows/publish-release.yml`.
Files per version: the APK, `<version>.sha256`, `<version>.md` (release notes).
To publish a new version: increase `versionCode`, set `versionName`, build and sign locally, add the three files here, push to `main`.
