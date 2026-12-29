#!/usr/bin/env bash
set -euo pipefail
umask 077
export LC_ALL=C
: "${KEY_STORE:?}" "${KEY_PASSWORD:?}" "${KEY_STORE_PASSWORD:?}" "${KEY_ALIAS:?}"
[[ "$KEY_ALIAS" == filmex ]]
key=$(mktemp)
trap 'rm -f -- "$key"' EXIT
printf %s "$KEY_STORE" | base64 --decode > "$key"
unset KEY_STORE
cert=B3427790305A8164295AC1A5C80D7AF0084B5D132DA2B26634FB5027BFA4E944
actual=$(keytool -exportcert -alias "$KEY_ALIAS" -keystore "$key" -storepass:env KEY_STORE_PASSWORD | sha256sum | cut -d' ' -f1)
[[ "${actual^^}" == "$cert" ]]
keytool -exportcert -alias "$KEY_ALIAS" -keystore "$key" -storepass:env KEY_STORE_PASSWORD | openssl x509 -inform DER -checkend 86400 -noout
tools="$ANDROID_HOME/build-tools/36.0.0"
mkdir dist
prefix="Filmex-$FILMEX_VERSION"
for abi in arm64-v8a armeabi-v7a x86 x86_64 universal; do
    src="app/build/outputs/apk/release/app-$abi-release-unsigned.apk"
    dst="dist/$prefix-$abi.apk"
    "$tools/apksigner" sign --ks "$key" --ks-key-alias "$KEY_ALIAS" --ks-pass env:KEY_STORE_PASSWORD --key-pass env:KEY_PASSWORD --v4-signing-enabled false --out "$dst" "$src"
    "$tools/zipalign" -c 4 "$dst"
    sig=$("$tools/apksigner" verify --verbose --print-certs "$dst")
    grep -Fqi "Signer #1 certificate SHA-256 digest: $cert" <<< "$sig"
    grep -Fq 'Number of signers: 1' <<< "$sig"
    grep -Eq '^Verified using v2 .*true$' <<< "$sig"
    python3 scripts/release_verify.py "$tools/aapt" "$dst" "$abi"
done
cp "dist/$prefix-universal.apk" dist/Filmex-universal.apk
cmp "dist/$prefix-universal.apk" dist/Filmex-universal.apk
bundle="dist/$prefix.aab"
jarsigner -keystore "$key" -storepass:env KEY_STORE_PASSWORD -keypass:env KEY_PASSWORD -signedjar "$bundle" app/build/outputs/bundle/release/app-release.aab "$KEY_ALIAS"
jarsigner -verify -strict -keystore "$key" -storepass:env KEY_STORE_PASSWORD "$bundle" "$KEY_ALIAS"
cd dist
sha256sum *.apk *.aab > SHA256SUMS.txt
sha256sum -c SHA256SUMS.txt
