# Release signing

Origin Store releases must be signed with **one permanent key**. Android identifies an app by its
signing certificate, not by its package name alone: a build signed with a different key cannot
install over the old one, and users would have to uninstall (losing app data) to update.

Every release up to and including v1.0.6 was signed with the **Android debug key**, because no
release keystore was configured. That key is generated per CI runner, so it is not stable. Fixing
this is a one-time break: the first release signed with the new key cannot update over a
debug-signed install.

## The four secrets

Set these in **Settings → Secrets and variables → Actions**:

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | `base64 -w0 origin-release.jks` — the whole keystore, one line |
| `KEYSTORE_PASSWORD` | the keystore password |
| `KEY_ALIAS` | `origin-release` |
| `KEY_PASSWORD` | the key password (same as the keystore password unless you changed it) |

With `gh`:

```bash
base64 -w0 origin-release.jks | gh secret set KEYSTORE_BASE64
gh secret set KEYSTORE_PASSWORD
gh secret set KEY_ALIAS --body "origin-release"
gh secret set KEY_PASSWORD
```

`release.yml` decodes the keystore, writes a `keystore.properties` the Gradle config reads, and
**refuses to publish** if the secret is missing. It no longer falls back to debug signing.

## What the build does with it

`app/build.gradle.kts`:

```kotlin
signingConfigs {
    if (keystore != null) create("release") { ... enableV1Signing = true; enableV2Signing = true }
}
buildTypes { release { signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug") } }
```

All three ABI APKs (arm64-v8a, armeabi-v7a, universal) come from the same `release` build type, so
they share one certificate — a phone can switch between them without an uninstall.

## Backup and recovery

**Losing this keystore means never shipping an update to existing users again.** There is no
recovery path; the only options would be a new package id or asking every user to uninstall.

Keep at least three copies, offline:

1. the `.jks` file on encrypted storage you control (not in this repository, not in Drive's trash)
2. the password in a password manager
3. a printed or offline copy in a different physical location

Restore check, on any machine with a JDK:

```bash
keytool -list -v -keystore origin-release.jks -alias origin-release | grep SHA256
```

It must print the fingerprint recorded below. If it does not, you have the wrong file.

## Recorded identity

```
Alias:        origin-release
Algorithm:    RSA 4096, SHA256withRSA
Owner:        CN=Origin Store, OU=Release Signing, O=Origin Store, L=Kozhikode, ST=Kerala, C=IN
Valid:        2026-12-09 .. 2054-04-26  (10,000 days)
SHA-256:      B5:0E:74:C3:BE:7A:47:C0:34:BC:6C:82:95:8C:A5:7C:1E:01:A7:F3:7C:F7:F8:26:50:D3:34:80:CF:9A:32:3F
```

## Rotation

Android only accepts an update signed with the same key, or a key rotated through the APK
Signature Scheme v3 lineage. Simple rotation therefore does **not** work: a new keystore is a new
app identity. Keep this key for the life of the package.

The certificate expires in 2054. Google's guidance is that a certificate expiring after 2033 is
fine for apps distributed outside Play; keep the key beyond the expiry anyway, since it still
identifies the app.

## Verifying a published APK

```bash
apksigner verify --print-certs origin-store-1.0.6-arm64-v8a.apk
sha256sum origin-store-1.0.6-arm64-v8a.apk
```

Compare the certificate digest with the recorded identity above. A debug-signed build prints
`CN=Android Debug`, which is the signal that something went wrong.

## The v1.0.6 → first production-signed release transition

### Why an existing install cannot update directly

Android refuses to install a package whose signing certificate differs from the installed one.
Every release up to v1.0.6 was signed with the **Android debug key** — a key generated per CI
runner, not the permanent one. The first production-signed build carries a different certificate,
so Android will report a signature mismatch and refuse the update:

```
INSTALL_FAILED_UPDATE_INCOMPATIBLE: Package com.origin.store signatures do not match
previously installed version
```

This is not a bug to work around. It is Android protecting users from a package that claims to be
an app it is not signed as.

### Safest one-time migration

1. Note what you want to keep (favourites, settings, downloaded APKs still in the app's storage).
2. Uninstall Origin Store from the phone.
3. Install the production-signed APK.
4. Re-apply your settings.

**Uninstalling removes the app's private data.** That includes Origin Store's settings, favourites,
cached catalog, the download history and any APK it stored in its own internal storage. Nothing in
this project can preserve that across an uninstall, and I will not claim otherwise.

### What survives, and what does not

| Data | After uninstall |
| --- | --- |
| Settings, favourites, hidden apps, download history | **Lost** |
| APKs the app downloaded into its internal cache | **Lost** |
| APKs you exported to `Downloads/` yourself | Kept — they are outside the app's storage |
| Apps you installed *from* Origin Store | Kept — they are separate apps with their own signing keys |
| The catalog itself | Nothing to lose: it is fetched from the repository |

### Backing up before you migrate

- Export any APK you want to keep from the app to `Downloads/` first (Share/Save actions).
- Screenshot settings you have changed if you want to restore them quickly.
- There is no in-app backup/restore feature, so do not assume one exists.

### After the migration

Every later release shares the production certificate, so updates install over the top normally,
and users never repeat this. It is a one-time break, caused by shipping debug-signed builds first.
