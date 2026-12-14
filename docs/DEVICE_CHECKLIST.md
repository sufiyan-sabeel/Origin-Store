# Device test checklist

Manual checks for a release build on a real phone. Each line is pass/fail; do not mark a section
done from a partial run.

## Install

- [ ] Copy `origin-store-<version>-universal.apk` to the phone and open it
- [ ] Android asks to allow installs from this source; allow it
- [ ] Install completes; launcher shows the Origin Store ring icon (teal dot, broken ivory ring)
- [ ] App opens to Home without a crash
- [ ] If a previous build is installed: note whether it installed over the top (same certificate)
      or required an uninstall (different certificate)

## Catalog and browsing

- [ ] Home shows rows, including **Origin Originals**
- [ ] Origin Originals contains CloudZen, Luma Music, GenZ Keyboard, MemoZen
- [ ] A category opens and lists apps
- [ ] Search returns results for a known app name
- [ ] Search by package name returns the app
- [ ] Pull to refresh updates the catalog without losing the list

## App details and downloads

- [ ] Open **GenZ Keyboard**: icon, developer, version, size, screenshots render
- [ ] Download button is enabled (not "Currently unavailable")
- [ ] Download completes and the installer opens
- [ ] Open **Kinora Effect** and **Method Call**: both offer a download, not "Currently unavailable"
- [ ] Open **CloudZen**: offers a download (arm64 device)
- [ ] Turn on airplane mode, reopen an app page: button reads **Network unavailable**
- [ ] Turn airplane mode off: the button returns to Download without restarting the app

## Developer diagnostics

- [ ] Settings → Developer (unlock dev mode if needed) → **Catalog diagnostics**
- [ ] Header shows the listing total and repository count
- [ ] Filter chips show counts; tapping one filters the list
- [ ] Tapping a listing expands its reason and source
- [ ] A `pending` listing reads **Download (unverified)**, never a plain Download

## F-Droid signature verification

- [ ] In Catalog diagnostics, tap **Verify** on the F-Droid card
- [ ] Progress appears; the download is ~19 MB, so use Wi-Fi
- [ ] Result reads **VERIFIED**
- [ ] Subject shows `CN=Ciaran Gultnieks…`
- [ ] Fingerprint reads `43238d512c1e5eb2d6569f4a3afbf5523418…`
- [ ] Turn off Wi-Fi and data, tap Re-check: the result is an error, **not** VERIFIED

## Update path

- [ ] With an older build installed, install the new APK over it
- [ ] App data survives (favourites, settings)
- [ ] If the certificate changed, the install is refused — record this and uninstall once

## Regression

- [ ] Themes: light, dark, dusk and AMOLED all render without unreadable text
- [ ] Downloads list opens and shows history
- [ ] Installed apps list matches the phone
- [ ] About shows the creator name and the website link opens
- [ ] No crash after 10 minutes of browsing, searching and opening app pages
