# Cloud Phone Manager

Android app for organizing cloud-phone accounts and provider-specific device groups.

## Current implementation
- 20 pages × 4 slots (80 account slots), with page navigation.
- Providers: VMOS Cloud, VSPhone, UGPhone, and a custom provider entry.
- Credentials are encrypted with AES/GCM using an Android Keystore key. Passwords are never sent to provider websites by this app.
- Provider portal launcher.
- APK-link handoff helper: validates an HTTPS link and copies it for use in the provider's own cloud-device interface.
- Provider-isolated sync-group configuration and master selection. This is configuration only until the provider's supported control SDK/API is integrated.

## Important integration status
This first build is an account-management MVP, **not** a universal remote-control client. Provider credentials do not imply permission to automate login. VMOS publishes OpenAPI and client SDK documentation; VSPhone has separate SDK/API scope. Each adapter must be implemented and tested against that provider's official SDK and account permissions. UGPhone integration remains unverified. The app does not claim that remote touch mirroring, remote APK installation, or automatic login works across all brands.

Official references:
- VMOS API: https://cloud.vmoscloud.com/vmoscloud/doc/en/server/OpenAPI.html
- VMOS PC SDK: https://cloud.vmoscloud.com/vmoscloud/doc/en/client/pc/pc-sdk.html
- VMOS H5 SDK: https://cloud.vmoscloud.com/vmoscloud/doc/en/client/h5/h5-sdk.html
- VSPhone API: https://cloud.vsphone.com/vsphone/doc/en/server/OpenAPI.html
- VSPhone PC SDK: https://cloud.vsphone.com/vsphone/doc/en/client/pc/pc-sdk.html

## Build
Open this project in Android Studio (JDK 17, Android SDK 35), or run:
```bash
gradle assembleDebug
gradle testDebugUnitTest
```
The GitHub Actions workflow builds and uploads the debug APK on every push to `main`.

Build status is tracked in GitHub Actions; do not distribute the APK until the workflow and device-level smoke test pass.
