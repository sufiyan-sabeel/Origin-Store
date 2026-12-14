# Origin Store

**Discover. Verify. Install.**

An independent, open-source Android app marketplace. It reads a public catalog from GitHub, installs APKs from the publisher's own release page, and shows you what it knows about a file before you install it. No account, no server, no telemetry.

[![Build](https://github.com/sabeel-sufiyan/Origin-Store/actions/workflows/build.yml/badge.svg)](https://github.com/sabeel-sufiyan/Origin-Store/actions/workflows/build.yml)

- **Catalog:** [sabeel-sufiyan/Origin-Store-Data](https://github.com/sabeel-sufiyan/Origin-Store-Data) — 1,918 listings
- **Website:** https://sabeel-sufiyan.github.io/Origin-Store
- **Creator:** Umaiz Sufiyan
- **Package:** `com.origin.store` · **Deep link:** `originstore://`

## Download

Every release publishes three APKs. Pick by phone, or take the universal one if you are unsure.

| APK | For | Size |
| --- | --- | --- |
| `origin-store-1.0.0-arm64-v8a.apk` | 64-bit ARM phones, nearly everything since ~2017 | 10.5 MB |
| `origin-store-1.0.0-armv7a.apk` | Older 32-bit ARM phones | 10.4 MB |
| `origin-store-1.0.0-universal.apk` | Anything else, or if neither installs | 14.5 MB |

Get them from the [latest release](https://github.com/sabeel-sufiyan/Origin-Store/releases/latest), which also carries `SHA256SUMS.txt`. Minimum Android 7.0 (API 24). Package `com.origin.store`.

> **Signing status:** release APKs are signed with the Android debug key until the four keystore secrets are added to the repository. They install and run normally; the caveat is that a later build signed with a different key needs the old app uninstalled first. Adding `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` fixes that permanently.

## What it does

| Area | Behaviour |
| --- | --- |
| Discover | Curated rows, bundles, categories, search over the static catalog |
| Install | Native Android install, plus Shizuku, Dhizuku and wireless ADB paths |
| Verify | **Origin Verify** reads the APK on your phone: SHA-256, signing certificate, declared identity, permissions, libraries, trackers |
| Update | Tracks installed versions and resolves the next release from the project's own GitHub releases |
| Publish | Developer Publishing Center: fill a form, get a validated manifest, open a pull request — no Origin account |
| Offline | Catalog cached on disk; downloads resume |

Inherited and preserved from upstream: Orbit external sources, Magisk module catalog, Shizuku catalog, download queue, theme system with AMOLED, notifications, on-device diagnostics.

## What verification does and does not prove

This is the part most stores get wrong, so it is stated plainly in the app too.

| Check | Proves | Does not prove |
| --- | --- | --- |
| File hash (SHA-256) | The bytes you install are the bytes that were downloaded | Anything about what the app does |
| Signing certificate | Which key signed this build, and whether it changed between versions | That the signer is trustworthy |
| Declared identity | What the APK itself claims (package, SDK levels) | That the catalog listing is accurate |
| Threat intelligence | Nothing, unless a scan service is configured | — |

A file can be intact, correctly signed and still be something you should not install. **Origin Verify never reports an app as malware-free.**

## F-Droid repository verification

F-Droid's own docs describe the v1 index as a signed JAR containing `index-v1.json`, verified by
checking the JAR signature before trusting anything inside it. That is what
`RepositorySignature.verifyJar()` does, and what the `fdroid-live` CI job proves against the real
repository on every push:

- `META-INF/CIARANG.SF` + `.RSA` present, `SHA1-Digest` manifest entries
- signer `CN=Ciaran Gultnieks`, fingerprint `43238d51…9ccab` — the pinned key from F-Droid's
  published signing-keys page
- result `VERIFIED`

One platform detail is worth writing down, because it cost real debugging time. The JDK's JAR
policy is `SHA1 denyAfter 2019-01-01`, so it declines to check F-Droid's legacy signature and
returns **no certificate at all** — indistinguishable from "unsigned" unless you look. Passing
`-Djdk.jar.disabledAlgorithms` does not change it; a `java.security` properties file does, which is
what the live test JVM uses. On Android the platform verifier has no such cutoff, so the same code
path verifies there.

`UNVERIFIABLE_ALGORITHM` exists for exactly that case: signature files present, runtime refused to
check them. It is never reported as `UNSIGNED`, and never as `VERIFIED`.

## Build

Requirements: JDK 25, Android SDK 37, Gradle 9.7 (wrapper included).

```bash
git clone https://github.com/sabeel-sufiyan/Origin-Store.git
cd Origin-Store
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:testDebugUnitTest      # unit tests
./gradlew :app:lint                   # lint
```

CI runs all of this on every push (`.github/workflows/build.yml`) and publishes the debug APK as a workflow artifact. Tagged builds produce a signed release (`release.yml`), which needs `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` secrets. Without them the release build is unsigned.

The one dependency that only ships on JitPack is `com.github.MuntashirAkon:libadb-android` (built-in wireless ADB). If your network blocks JitPack, build it from source and publish it locally.

## Publishing an app

1. Open **Developer Publishing Center** in the app.
2. Fill in the repository or direct download link; the app resolves the package name, icon and screenshots where it can.
3. Export the manifest (JSON) and open a pull request against [Origin-Store-Data](https://github.com/sabeel-sufiyan/Origin-Store-Data).
4. CI validates the entry. A maintainer reviews it by hand — **a valid file is not an automatic approval**.

Prefer to stay independent? Host your own manifest anywhere public and add its URL. Publishing never requires this repository.

## Structure

```
app/src/main/java/com/origin/store/
  data/       catalog model, release resolution, pure logic (unit tested)
  platform/   download service, install paths, APK analysis, Shizuku/ADB
  ui/         Compose screens: store, detail, inspect, verify, settings, about
app/src/main/res/   strings (13 locales), Material 3 palettes, adaptive icon
tools/        generators for the palette and symbol sets
```

## Releasing

Release signing, keystore backup and recovery are documented in [docs/RELEASE_SIGNING.md](docs/RELEASE_SIGNING.md).
Manual device checks before a release: [docs/DEVICE_CHECKLIST.md](docs/DEVICE_CHECKLIST.md).
A release without the signing secrets now fails instead of publishing a debug-signed APK.

## License and attribution

GPL-3.0. Origin Store is a fork of [Orion Store](https://github.com/RookieEnough/Orion-Store) by RookieEnough, also GPL-3.0. Copyright in the upstream code remains with its authors; this project does not claim authorship of it. See [NOTICE.md](NOTICE.md) for exactly what Origin Store adds.

The GPL means anyone who distributes this app, modified or not, must also provide its source under the same license.
