# Security & privacy

* **Data**: stored only on the device (Room DB `volyar.db`, DataStore). No accounts, servers, analytics, crash reporting or ads. No `INTERNET` permission.
* **Permissions**: only `android.permission.VIBRATE` (normal, install-time). No camera, microphone, location, contacts or storage access.
* **Backups**: `allowBackup=false`; data-extraction rules exclude all domains from cloud backup and device transfer.
* **Signing**: the release keystore is never committed (`*.jks`, `keystore.properties`, `signing/` are git-ignored).
  Locally the build reads `keystore.properties` (untracked) or env `VX_KEYSTORE_PATH`, `VX_KEYSTORE_PASSWORD`, `VX_KEY_ALIAS`, `VX_KEY_PASSWORD`.
  In CI the keystore comes from GitHub Secrets `VX_KEYSTORE_BASE64`, `VX_KEYSTORE_PASSWORD`, `VX_KEY_ALIAS`, `VX_KEY_PASSWORD`.
  Losing the keystore means future versions cannot be installed over the current one — keep it backed up privately.
* **CI**: workflow uses `permissions: contents: read`, wrapper validation, no third-party services.
* **Health**: the app gives no medical advice and shows a disclaimer that must be accepted on first launch.

Report issues privately to the repository owner.
