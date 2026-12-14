# Implemented in this fork

Status legend: **inherited** = upstream behaviour, rebranded and kept; **changed** = upstream
behaviour modified; **new** = written for Origin Store.

## Brand and identity

| Item | Status |
| --- | --- |
| Application id `com.origin.store`, namespace, package tree | changed |
| Product name, About screen, developer identity (Umaiz Sufiyan) | changed |
| Launcher icon: adaptive foreground/background, monochrome, legacy 48-192 px, round, TV banner, splash mark | new |
| Material 3 palette: graphite / ivory / muted teal, light + dark + dusk + AMOLED | new |
| Deep-link scheme `originstore://` | changed |
| Splash background and mark colours | changed |
| Catalog endpoints -> `sufiyan-sabeel/Origin-Store-Data` | changed |
| Support links, releases API, TV bug-report link, bundle submission link | changed |

## Security

| Item | Status |
| --- | --- |
| APK inspection: frameworks, ABIs, 16 KB page check, libraries, trackers, permissions, components, signer, debug flags | inherited |
| **Origin Verify** card: file SHA-256, certificate fingerprint, declared identity, threat-intelligence honesty note | new |
| Copy-to-clipboard for fingerprints | new |
| Debug-signed warning | new |

## Publishing

| Item | Status |
| --- | --- |
| Submission form with repository auto-detection (name, package, icon, screenshots, category) | inherited |
| Validated JSON manifest export of the exact catalog entry | new |
| Contribution-guide link | new |
| Issue-based submission to the data repository | inherited, retargeted |
| No Origin account, no Firebase, no private backend | preserved |

## Catalog and updates

| Item | Status |
| --- | --- |
| 1,918 listings with upstream identity and release provenance | inherited |
| Origin Originals collection (Luma Music, GenZ Keyboard, MemoZen) with real hashes | new |
| Catalog repairs: missing id, four broken bundle references | changed |
| Live release resolution when the mirror cache is absent | inherited |

## Tooling

| Item | Status |
| --- | --- |
| Unit tests, debug APK, signed release workflows | new |
| Catalog validation script and workflow | new |
| Weekly maintenance: stats rebuild, link sampling | new |
| Public website configuration constant | new |
