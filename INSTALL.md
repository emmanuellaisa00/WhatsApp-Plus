# Installing Companion for WhatsApp Web

## Recommended route

1. Open the repository’s **Releases** page in a browser.
2. Download the asset whose name ends in `.apk`, for example
   `WaCompanion-v0.2.2-android13-release.apk`.
3. Open that downloaded `.apk` from Android’s Downloads app or file manager.
4. When prompted, allow that browser or file manager to **install unknown apps**,
   then proceed with installation.

The production-signed APK can be sideloaded. It requires **Android 13 / API 33
or newer**. It is a single universal APK containing ARM64, ARM32, x86, and x86_64
native-library variants, so no split-APK installer is needed.

## Do not install the workflow artifact ZIP

GitHub Actions artifacts download as a `.zip` file even if the artifact contains an
APK. Android will show a package-parsing error if you tap that ZIP as though it were
an app. Extract the ZIP first and install its contained `app-debug.apk`, or use the
direct APK on the Releases page instead.

## Troubleshooting “There was a problem parsing the package”

1. Delete the file and download it again from the release asset. Confirm its name
   ends in `.apk`, not `.zip`, `.html`, or a partial-download extension.
2. Confirm the device runs Android 13 or newer. Older Android versions cannot
   install this build.
3. Ensure there is sufficient free storage, then open the APK from Downloads rather
   than a messaging app preview.
4. If Android reports a signature conflict (a different message from parse failure),
   uninstall the old Companion build and install this one again.

## WhatsApp linking

After installation, go to **Chats**. The unmodified official WhatsApp Web page
supports its own secure linking options:

- **QR:** WhatsApp on the primary phone → **Linked devices** → **Link a device** →
  scan the QR visible on the official page.
- **Phone number:** On the official page, choose **Link with phone number**, enter
  the registered number, then approve or enter the displayed eight-character code
  in the primary WhatsApp app’s linked-device flow.

The companion never receives, stores, or validates the phone number or pairing
code. Availability and wording of these options are controlled by WhatsApp Web.
