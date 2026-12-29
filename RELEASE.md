# Release procedure

1. Confirm content rights, previous version codes, service credentials, developer verification and key recovery. Review [security](SECURITY.md), [testing](TESTING.md) and [performance](PERFORMANCE.md). Resolve blockers before tagging.
2. Update versionName, increment versionCode for upgrades, add bilingual notes under docs/releases and verify the ABI and permission lists. Run release checks, offline tests and capture on development. The emulator-only property cannot sign a tag.
3. Configure the two protected environments in [SIGNING.md](SIGNING.md). After owner approval merge by reviewed PR into the default branch. Confirm its head, then push an annotated vX.Y.Z tag at that exact commit.
4. [Publish Filmex](.github/workflows/release-filmex.yml) builds unsigned binaries, checks lint and unit tests, signs with Android build tools and jarsigner, checks the certificate, identity and ABIs, and records checksums.
5. Before approving publication, test the exact signed artifact on a clean device and as an update where applicable. Review Play Protect, permissions, playback, subtitles, offline mode and network recovery. Reject on any material regression.
6. Publication checks a draft round trip before publishing and compares anonymous downloads byte for byte afterwards. A post-publication failure requires immediate investigation and withdrawal of affected files. Inspect an existing draft before retrying. Never move a public tag.
7. Only after anonymous checks pass, add the verified download links to both READMEs. The stable asset is Filmex-universal.apk. Keep R8 mappings outside public assets for crash analysis.
