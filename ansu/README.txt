Jamiah Muhammadia Badaria — APK V27 Signing & Verification Tools
=================================================================

Contents in ansu/:
- Jamiah_Muhammadia_Badaria_v27.apk : Cleanly aligned & v2+v3 signed release APK (versionCode 27, versionName "27")
- output-metadata.json              : Standard Android APK metadata pointing to v27
- tools/apksigner.jar               : Official Android apksigner (cross-platform Java JAR, runs with Java 11+)
- sign_and_verify_apk.sh            : Strips stale META-INF signatures, aligns (4-byte + 16 KB), signs (v2+v3 for minSdk 24+), and verifies APKs

Key installability fixes applied:
1. Clean v2 + v3 signing (with prior META-INF/*.SF, *.RSA, *.DSA, *.EC, MANIFEST.MF stripped)
   — eliminates the broken JAR signature ordering warning reported by jarsigner.
2. Explicit <uses-feature android:name="android.hardware.camera" android:required="false" />
   — allows installation on tablets and phones without a standard rear camera.
3. Signed with the project's debug.keystore (SHA-1: EFA4072FA78F1A4902FC0C6A2F8F775C53E33208),
   matching app/google-services.json and .build-outputs/app-debug.apk.

Troubleshooting if Android still refuses to install:
- "App not installed as package conflicts with an existing package":
  Uninstall the previous Jamiah Muhammadia Badaria app from the phone first (different signing key).
- "Blocked by Play Protect" / "Unsafe app blocked":
  Tap "More details" -> "Install anyway" (expected for sideloaded APKs signed with Android Debug key).
- "Install unknown apps":
  Enable Settings -> Install unknown apps for Files / Chrome / WhatsApp before tapping the APK.
- "Parse error" / "Package appears to be invalid":
  Do NOT download binary APKs from AI Studio's web Code Explorer sidebar.
  Use AI Studio Settings -> Generate APK / AAB, or Export ZIP / Push to GitHub and extract `ansu/Jamiah_Muhammadia_Badaria_v27.apk`.
- Device requirements: Android 7.0+ (API 24+), at least ~200 MB free storage.
