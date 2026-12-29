# Security

Report vulnerabilities privately through [GitHub private reporting](https://github.com/rezamardani01/Filmex/security/advisories/new) if enabled, or contact the maintainer privately through [their profile](https://github.com/rezamardani01). Include the version, Android version, impact and minimal reproduction. Redact URLs, credentials, personal data and media. Avoid public issue reports for security problems.

Release disables debugging, uses R8, limits network traffic to HTTPS and checks signed APK permissions against a reviewed list. The launcher is externally accessible. The player is internal. Do not install builds with a different certificate.

The inherited catalogue embeds a client identifier in URL paths. It is recoverable from older source and APKs and may appear in server logs. Treat it as public. The owner confirmed this is an authorized public identifier without private or financial access. Reassess with the provider if privileges change. Rotate compromised credentials and keep privileged operations server-side. An APK secret cannot substitute for server-side authorization.

Review runtime dependency resolution, current vulnerability advisories, licenses, merged manifest, Lint, filesystem access and network behavior for each tag. A successful build alone provides no assurance of a clean scan. No Google approval is claimed.
