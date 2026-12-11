# Signing

The AuraGallery release key is not in this repo and must never be.

## Where it lives

| Copy | What it is | Where |
| --- | --- | --- |
| Private Drive folder | `auragallery-release.jks`, `auragallery-keystore.properties`, this note | the apps keystore folder in the owner's Drive |
| Repo secrets | `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` | Bilal140202/AuraGallery, Actions secrets |
| Vault | the keystore password as a saved login | vault entry "AuraGallery release keystore password" |

## Identity

- Alias: `auragallery`
- Algorithm: RSA 2048, self-signed, valid 10000 days
- Certificate SHA-256:
  `14:29:BA:27:94:33:F8:ED:6D:F6:E2:AA:54:0D:15:3A:D9:67:FA:DF:CA:33:42:63:CC:66:20:D2:31:D2:3A:F4`

This key was created on 2026-12-11 and replaces an older `the-gallery-release.jks` in the same Drive folder. That older file's password was never recorded anywhere, so it is a dead key; no published APK was signed with it, so nothing needs re-signing.

## The debug-key fallback

`app/build.gradle.kts` falls back to a debug keystore when `AURA_KEYSTORE_PATH` is not set. A release APK signed with that key has the alias `androiddebugkey` and the password `android`, which is public: anyone could forge an update over it. Never publish a release built without the environment variables. CI sets them and fails the build if the release APK's certificate is the debug one or is not the fingerprint above.

## How CI signs

`.github/workflows/ci.yml` decodes `KEYSTORE_BASE64` to `auragallery-release.jks` at the workspace root and passes `AURA_KEYSTORE_PATH`, `AURA_KEYSTORE_PASSWORD`, `AURA_KEY_ALIAS` and `AURA_KEY_PASSWORD` to the release build.

## Local builds

Set those four environment variables, or the release build is signed with the debug key and must not be shipped.

## If the key is lost

Every published APK becomes un-updatable: the Play Store rejects the update and sideloaded installs fail with a signature mismatch. There is no recovery short of a new applicationId. Keep all three copies current.
