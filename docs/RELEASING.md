# Publishing Android updates

TipCalcApp checks the repository's latest stable GitHub Release when the app
opens and whenever **Check for updates** is tapped. A newer release is offered
when its tag contains a higher Android version code, such as `v9`.

Android requires every update to use the same application ID and signing key,
with a version code at least as high as the installed build. Keep the release
keystore private and backed up: losing it means existing installations cannot
be updated.

## One-time signing setup

1. Generate a dedicated Android release keystore with Android Studio or
   `keytool`. Do not put the keystore or its passwords in this repository.
2. Keep an encrypted backup outside GitHub.
3. Add these repository Actions secrets:
   - `ANDROID_KEYSTORE_BASE64`: the keystore encoded as one base64 string
   - `ANDROID_KEYSTORE_PASSWORD`
   - `ANDROID_KEY_ALIAS`
   - `ANDROID_KEY_PASSWORD`

The first release-signed APK will not update an older debug-signed installation.
Uninstall the debug build once, install the first APK from GitHub Releases, and
all later release-signed APKs can update it in place without clearing app data.

## Publish an update

1. Merge or push the finished code to the branch you want to release.
2. Choose the next integer version code. The first updater build uses `v8`, so
   the next release should be `v9`.
3. Create and push that tag:

   ```text
   git tag v9
   git push origin v9
   ```

The `Publish signed APK release` workflow tests and lints the project, builds a
minified arm64 APK, verifies its signature, and attaches it to a GitHub Release.
GitHub supplies a SHA-256 digest for the asset; the app checks that digest before
opening Android's installer.

On Android 8 and later, the user must enable **Allow from this source** for
TipCalcApp the first time it requests an update. Android always keeps the final
install/update confirmation under the user's control.
