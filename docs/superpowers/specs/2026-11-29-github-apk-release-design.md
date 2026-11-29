# VOCABLOOM GitHub APK Release Design

## Intent

Build and publish an installable VOCABLOOM Android APK as a GitHub Release, with repeatable builds that do not depend on the developer machine's Android SDK.

## Goals

- Release version `2.3.0`, `versionCode 4`, following current `2.2.0` / `3`.
- Produce `VOCABLOOM-2.3.0.apk`.
- Build and sign on GitHub Actions using repository secrets; never commit signing material.
- Publish the APK as an asset on GitHub Release `v2.3.0` only after successful build and verification.

## Non-goals

- Upload to Google Play.
- Create or replace the app's signing key.
- Change application behavior or add an unsigned/debug APK to the release.

## Constraints

- Repository currently has no GitHub Releases/tags and no release keystore/signing environment variables. This is the **first release**, so there is no existing signing key to reuse.
- Release signing uses alias `upload` in `app/build.gradle.kts`.
- A new upload keystore must be generated once and stored safely; its base64 and passwords become GitHub Actions secrets. Reusing the same key for later releases is required for upgrade compatibility.

## Approaches

1. **GitHub Actions on version tag (selected):** reproducible CI build, signed asset upload and Release publication in one workflow. Requires repository secrets and a committed Gradle wrapper.
2. **Local build and manual upload:** simpler workflow file footprint, but blocked here by missing Gradle/Android SDK and signing key.

## Design

- Bump Android metadata to `versionName = "2.3.0"` and `versionCode = 4`; synchronize README's displayed project version.
- Add the Gradle wrapper using a Gradle version compatible with the repository's Android Gradle Plugin.
- Add a tag-triggered GitHub Actions workflow for `v*` tags. It validates tag/version agreement, runs unit tests, builds the signed release APK, verifies the APK signature, renames the artifact to `VOCABLOOM-<version>.apk`, then creates the GitHub Release and attaches the APK.
- Generate a fresh release keystore (alias `upload`) once before tagging; keep the `.jks` file outside the repo and store base64 + passwords in GitHub Actions secrets (`ANDROID_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`). Workflow fails without secrets rather than silently publishing a debug build.
- Release notes summarize the project version and link to source/tag; no unverified feature claims.

## Acceptance

- Build/test workflow succeeds for tag `v2.3.0`.
- APK package/version/signature are verified before publication.
- GitHub Release has tag `v2.3.0` and asset `VOCABLOOM-2.3.0.apk`.
- No key, password, or generated signing file is committed.

## Open operational prerequisite

Repository owner must generate the release keystore once, keep it safely, and add the three signing secrets before tagging. The same keystore must be reused for all later releases.
