# Filmex signing identity

| Field | Value |
|---|---|
| Package | com.filmex.app |
| Subject | CN=Reza Mardani, O=Filmex |
| Key | RSA 3072, alias filmex, PKCS12 |
| SHA-256 of DER certificate | `B3427790305A8164295AC1A5C80D7AF0084B5D132DA2B26634FB5027BFA4E944` |

The public digest identifies the expected signer. Never replace the private key for routine updates. A lost key may prevent upgrades. If compromised, halt distribution and revoke automation access.

## Recovery

The owner holds the password-protected PKCS12 file and a second Windows DPAPI-encrypted copy outside the checkout. The password is separately protected by CurrentUser DPAPI. Keep the original Windows profile intact. A second file on the same drive cannot recover from drive or account loss. Before publishing, escrow the PKCS12 on encrypted offline media and the password separately in an owner-controlled password manager. Restore to a clean machine and compare the public certificate with the value above.

Run `keytool -list -v -keystore Filmex.p12 -alias filmex` and enter the password interactively. To verify an APK run `apksigner verify --verbose --print-certs Filmex.apk`. Ignore letter case and separators when comparing the signer certificate digest.

## GitHub

Restrict the filmex-signing environment to approved version tags and require owner review. Set KEY_STORE to base64 of the PKCS12, KEY_STORE_PASSWORD and KEY_PASSWORD to its password, KEY_ALIAS to filmex. Never put secrets in workflow inputs, issues, command arguments, screenshots or the checkout. Base64 provides no secrecy by itself. Protect tags and review the exact commit before approving access. Require a separate filmex-publication approval after installation testing. The publisher does not need the signing secrets.
