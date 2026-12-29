# Filmex v1.0.0

[Public release](https://github.com/rezamardani01/Filmex/releases/tag/v1.0.0) · [Signed build and anonymous download checks](https://github.com/rezamardani01/Filmex/actions/runs/52548349871) · [Signing identity](SIGNING.md)

Version code 1, package com.filmex.app, minimum Android 7.0. The annotated tag identifies the [merge commit](https://github.com/rezamardani01/Filmex/commit/abdbd3b034d95839423f01f2e1d52a5b57f23551). The universal aliases are byte-identical.

| Download | Bytes | SHA-256 |
|---|---:|---|
| [Filmex-universal.apk](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-universal.apk) | 11271169 | `28a1c1bf1183b73ed4bb38470c441bababa0b386a40b2d09b20ead45937678e1` |
| [Filmex-v1.0.0-arm64-v8a.apk](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-v1.0.0-arm64-v8a.apk) | 11221760 | `8fb3ae68d4c3603ed58692b4ab9190cf70593205affb77c595920cbd8dcb1cc9` |
| [Filmex-v1.0.0-armeabi-v7a.apk](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-v1.0.0-armeabi-v7a.apk) | 11217666 | `aff9987da87e66dfff53d71830d7974701e5d5e300ffb7e00c93263774e6c593` |
| [Filmex-v1.0.0-universal.apk](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-v1.0.0-universal.apk) | 11271169 | `28a1c1bf1183b73ed4bb38470c441bababa0b386a40b2d09b20ead45937678e1` |
| [Filmex-v1.0.0-x86.apk](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-v1.0.0-x86.apk) | 11221754 | `fefc924252fcad09be18f06607cea005214ed9a341cb12f00000dad68581b0eb` |
| [Filmex-v1.0.0-x86_64.apk](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-v1.0.0-x86_64.apk) | 11221757 | `3a300c1278477c29e46d479e5d2199e4e516acca41e54379e3ded308034b5f31` |
| [Filmex-v1.0.0.aab](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-v1.0.0.aab) | 14994655 | `71dc1b443d2ad8aa39633cc5c2dc711f4115da712957911438a865ba4cdd59c1` |

# Release procedure

1. Confirm content rights, previous version codes, service credentials, developer verification and key recovery. Review [security](SECURITY.md), [testing](TESTING.md) and [performance](PERFORMANCE.md). Resolve blockers before tagging.
2. Update versionName, increment versionCode for upgrades, add bilingual notes under docs/releases and verify the ABI and permission lists. Run release checks, offline tests and capture on development. The emulator-only property cannot sign a tag.
3. Configure the two protected environments in [SIGNING.md](SIGNING.md). After owner approval merge by reviewed PR into the default branch. Confirm its head, then push an annotated vX.Y.Z tag at that exact commit.
4. [Publish Filmex](.github/workflows/release-filmex.yml) builds unsigned binaries, checks lint and unit tests, signs with Android build tools and jarsigner, checks the certificate, identity and ABIs, and records checksums.
5. Before approving publication, test the exact signed artifact on a clean device and as an update where applicable. Review Play Protect, permissions, playback, subtitles, offline mode and network recovery. Reject on any material regression.
6. Publication checks a draft round trip before publishing and compares anonymous downloads byte for byte afterwards. A post-publication failure requires immediate investigation and withdrawal of affected files. Inspect an existing draft before retrying. Never move a public tag.
7. Only after anonymous checks pass, add the verified download links to both READMEs. The stable asset is Filmex-universal.apk. Keep R8 mappings outside public assets for crash analysis.
