# Cloud Phone Manager

Android app for managing cloud-phone accounts and provider-specific remote-control groups.

## Implemented
- 20 pages × 4 slots = 80 account slots.
- Providers: VMOS Cloud, VSPhone, UGPhone and custom portal.
- Account data encrypted with AES/GCM using Android Keystore; app backup is disabled.
- Per-provider sync groups with a selectable master; providers are isolated from one another.
- VMOS OpenAPI integration: device discovery, SDK token, direct APK URL install and simulated touch.
- VMOS H5 SDK viewer in immersive landscape mode, with pinch/zoom behavior supplied by the provider SDK.
- VMOS group mode uses the provider's group-control session token and H5 SDK multi-control mode.
- APK install fallback copies a direct HTTPS APK URL for manual installation inside the cloud phone.

## Provider capability and setup
### VMOS Cloud
1. In VMOS Cloud Console, open Developer → API and create/copy an AK/SK pair.
2. In the app, open Cấu hình API VMOS and save the keys.
3. Use Lấy danh sách thiết bị VMOS to import devices into slots. Imported devices are API-only entries and do not require the website login password.
4. Open a VMOS slot to request a temporary SDK token and connect through the H5 SDK.
5. Enable the VMOS sync group and choose a master to use H5 multi-control. Touch synchronization is restricted to VMOS devices only.
6. For direct APK installation, choose a VMOS slot, a direct HTTPS .apk URL and the Android package name (for example com.example.app).

Security note: VMOS documentation explicitly says not to expose the SecretAccessKey in browser/client apps. This personal-use build stores AK/SK encrypted with Android Keystore, but a rooted/compromised device or runtime inspection can still expose a key while it is in use. Use a dedicated least-privilege API key and revoke it if the device is lost. A server-side signing proxy is the recommended production architecture.

### VSPhone
VSPhone has a separate OpenAPI and H5 SDK. Configure its own AK/SK in Cấu hình API VSPhone, then import devices into slots. The app can request a temporary account token for H5 multi-control, stream/control a same-brand VSPhone group, send group tap/swipe/text actions through its API, and submit direct APK install tasks (requires a direct APK URL and Android package name). VSPhone API scope still does not expose every operation available on its website. VMOS credentials and calls are kept separate.

### UGPhone / Other
Portal launch and account organization are available. UgPhone's own product materials describe multi-instance operation and synchronized group control in its native clients, but this build has not found a public developer API/SDK for external integration. Use the native UgPhone client for its group-control feature; this app does not fake or cross-wire it. Automatic login and remote installation are not claimed.

## Build and checks
- GitHub Actions builds the debug APK with JDK 17 / Gradle.
- JVM tests cover dashboard startup, account serialization compatibility and provider isolation.
- GitHub Actions artifact: cloud-phone-manager-debug-apk (14-day retention).

Build locally:
```bash
gradle assembleDebug
gradle testDebugUnitTest
```

## Official API references
- VMOS OpenAPI: https://cloud.vmoscloud.com/vmoscloud/doc/en/server/OpenAPI.html
- VMOS V2 signing: https://cloud.vmoscloud.com/vmoscloud/doc/en/server/example.html
- VMOS H5 SDK: https://cloud.vmoscloud.com/vmoscloud/doc/en/client/h5/h5-sdk.html
- VSPhone OpenAPI: https://cloud.vsphone.com/vsphone/doc/en/server/OpenAPI.html