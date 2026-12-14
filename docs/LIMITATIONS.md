# Known limitations

Honest list, in the order they are likely to matter.

## Verification

1. **No malware scan.** No threat-intelligence service is configured, so the app says "not
   available" rather than inventing a verdict. Wiring VirusTotal or similar requires an API
   key, and a key embedded in an APK is a public key, so this belongs in a maintainer-run
   workflow, not the client.
2. **Local checks are static.** Origin Verify reads the archive and the manifest. It does not
   execute the app or sandbox it.
3. **The catalog is not a review.** An entry passing validation means the JSON is well formed.
   Human review decides what is listed.

## Publishing

4. **A static app cannot write to a protected repository.** Publishing is a manifest plus a
   pull request; GitHub authentication is required for the pull request. No mechanism in this
   build writes to the catalog directly, and none pretends to.
5. **Issue-based submissions are queued, not instant.** They are processed by a maintainer
   workflow.

## Catalog

6. **No mirror cache yet.** `mirror.json` and `stars.json` ship empty, so each app resolves its
   release from the GitHub API on first open. Unauthenticated rate limits apply; the app
   surfaces them instead of failing silently.
7. **Two Origin Originals are missing.** PlayZen currently publishes a web build and OneFlux
   has no public repository, so neither is listed. Inventing a download URL was not an option.
8. **Inherited entries keep upstream metadata.** Where an upstream entry lacks a repository URL
   or uses an unusual id, it was left as-is rather than guessed; the validator reports these as
   warnings.

## Build and release

9. **No signed release has been published yet.** The release workflow needs the four keystore
   secrets. Until they exist, tagged builds produce an unsigned APK.
10. **`libadb-android` is JitPack-only.** Networks that block JitPack must build that AAR from
    source. Everything else resolves from Maven Central and Google.
11. **No screenshots in this document yet.** They are produced from a running build; the CI
    artifact is the APK.

## Website

14. **Pages needs one manual toggle.** `site/` and `.github/workflows/pages.yml` are in place and
    the app's `Defaults.WEBSITE` points at `https://sufiyan-sabeel.github.io/Origin-Store`, but
    the site is not live until the repository owner switches Settings -> Pages -> Source:
    GitHub Actions once. The App token used to build this project cannot enable Pages itself.

## Localization

12. **New strings are English only.** Origin Verify, manifest export and the new catalog copy
    have no translations yet; 13 locales fall back to English for those keys.
13. **One inherited string was removed from translations** (`root_donate_nudge_body`) because
    its text described a different operator. Those locales now fall back to English.
