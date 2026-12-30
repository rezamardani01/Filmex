# Security

Report vulnerabilities privately through [GitHub private reporting](https://github.com/rezamardani01/Filmex/security/advisories/new) if enabled, or contact the maintainer privately through [their profile](https://github.com/rezamardani01). Include the version, Android version, impact and minimal reproduction. Redact URLs, credentials, personal data and media. Avoid public issue reports for security problems.

Release disables debugging, uses R8, requires HTTPS except for the legacy video CDN and checks signed APK permissions against a reviewed list. The launcher is externally accessible. The player is internal. Do not install builds with a different certificate.

Android blocks cleartext by default. Some media links supplied by the catalogue use HTTP on numbered subdomains of dlserver9090.info and dlserver8080.info. Only these domain families are exempt in the Android network policy. This is a domain-wide exception, including downloads. For other HTTP media hosts, Filmex attempts the same resource over HTTPS, including requests from the player for playlist segments. Existing HTTPS links retain normal certificate and hostname verification. A server without a working TLS endpoint outside the exceptions cannot serve these requests. HTTP video URLs and content may be observed or modified in transit. Avoid untrusted networks and remove the exception when the provider supports HTTPS for these links.

The inherited catalogue embeds a client identifier in URL paths. It is recoverable from older source and APKs and may appear in server logs. Treat it as public. The owner confirmed this is an authorized public identifier without private or financial access. Reassess with the provider if privileges change. Rotate compromised credentials and keep privileged operations server-side. An APK secret cannot substitute for server-side authorization.

Review runtime dependency resolution, current vulnerability advisories, licenses, merged manifest, Lint, filesystem access and network behavior for each tag. A successful build alone provides no assurance of a clean scan. No Google approval is claimed.
