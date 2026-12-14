# Notice

Origin Store is an independent product built on the Orion Store project.

## Upstream

- **Orion Store** — https://github.com/RookieEnough/Orion-Store — GPL-3.0
- **Orion Data** (catalog) — https://github.com/RookieEnough/Orion-Data — GPL-3.0

The client, its architecture, and much of the feature surface originate there. Copyright in
that code remains with the Orion Store authors and contributors. The GPL-3.0 license and all
upstream copyright notices are preserved unmodified in `LICENSE`.

## What this fork adds

- product identity: Origin Store, `com.origin.store`, `originstore://`
- an original launcher icon (adaptive, monochrome, legacy, TV banner, splash mark)
- a graphite / ivory / muted-teal Material 3 palette replacing the indigo default
- catalog endpoints and configuration for Origin-Store-Data
- **Origin Verify**: a verification card stating file hash, signing certificate and declared
  identity, with an explicit statement of what each check does not prove
- **manifest export** in the Developer Publishing Center
- CI: unit tests, debug APK, signed release, and catalog validation in the data repo
- catalog repairs documented in the data repository (`docs/CATALOG_NOTES.md`)

## Not claimed

No part of the upstream code is presented as original work here. The fork keeps the upstream
license, keeps attribution, and keeps the upstream commit history available through the public
repositories above.

## Third-party

Shizuku, Dhizuku, libadb-android, BouncyCastle, Conscrypt, OkHttp, Coil, Unity Ads and the
AndroidX libraries are used under their own licenses. Catalog entries and their icons,
screenshots and descriptions belong to the projects they describe.
