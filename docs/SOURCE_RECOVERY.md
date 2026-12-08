# APK Source Recovery Notes

## APK Details Previously Examined in the Recovery Environment

- **File name:** `0.0.0-sgined.apk`
- **File size:** 59,034,451 bytes
- **SHA-256:** `2c8b2f3018c2a98330b30b779ae696fe39127046929102139813b57c326ad5e5`
- **Application ID:** `dev.servers.app`
- **Version reported in the manifest:** `0.0.0`, version code 0
- **Reported compile SDK:** 35
- **Reported target SDK:** 34
- **Reported minimum SDK:** 28

## Code Components Reported in JADX Output

- `MainActivity.java`
- `ServerRuntimeService.java`
- `ServerRepository.java`
- `RuntimeInstaller.java`
- `PackInstaller.java`
- `ShizukuProcessManager.java`
- `ShizukuProcessUserService.java`
- `IRemoteProcessBridge.java`
- `AppStorage.java`
- `AppLocalizer.java`
- `ServerWizardLocalizer.java`

The recovered APK was also reported to contain native PRoot libraries for ARM64 and an ARM64-specific runtime archive.

## Important Limitations

This information is a recovery report only; it does not mean that the complete source code has been delivered. JADX output may contain synthetic classes, decompilation artifacts, missing project files, and code that cannot be compiled. The discrepancy between the manifest version and the BuildConfig version also remains to be checked against the APK.

The complete `sources/` and `resources/` directories have not yet been committed to this repository. Do not describe the project as build-ready until these files have been added, the Gradle configuration has been reconstructed, and a successful build has been verified.

## Signing Information

APK-signing information and credentials are intentionally excluded from this repository. Do not add any keystore, private key, password, or access token to a public repository.
