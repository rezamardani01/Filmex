# Security

Report vulnerabilities privately through [GitHub private reporting](https://github.com/rezamardani01/Filmex/security/advisories/new) if enabled, or contact the maintainer privately through [their profile](https://github.com/rezamardani01). Include the version, Android version, impact and minimal reproduction. Redact URLs, credentials, personal data and media. Avoid public issue reports for security problems.

Release disables debugging, uses R8, requires HTTPS except for the legacy video CDN and checks signed APK permissions against a reviewed list. The launcher is externally accessible. The player is internal. For updates to the stable app, verify that the signing certificate matches the previous official release.

## Optional isolated test build

The development workflow builds a separate package named com.filmex.app.preview with the CI debug certificate. It can coexist with the stable app and has its own private storage. Use the artifact from the exact workflow run linked in the [development report](docs/development-review.fa.md) and check the extracted APK hash against the preview job. The archive and the APK have different digests. A later test run may use a different debug certificate. Keep the stable app installed. Removing a previous preview to switch test certificates would erase that preview’s local data.

## Media transport on the development branch

The standard player, inline trailer and internal transfers use the same OkHttp policy. The experimental preview player uses Android HTTP directly. Only the separately installed Preview APK permits arbitrary HTTP origins at the Android layer for direct playback. HTTP exposes paths, queries and content to network observers and permits modification. Preview restricts catalog, image and update clients to TLS and disables cross-protocol redirects. The OkHttp media allowlist is unchanged. Android verifies the certificate chain and hostname for HTTPS. HTTPS errors never result in an HTTP retry. Only original public HTTP GET or HEAD requests on port 80 to dlserver9090.info or dlserver8080.info and their subdomains retain HTTP when Android permits it. Other HTTP inputs are upgraded to HTTPS. Redirects require HTTPS. The filter rejects query strings, user information, recognized sensitive path parameters and headers outside the public allowlist. The policy cannot establish that an arbitrary path is public. HTTP reveals the path and permits content modification. Retire both Android exceptions once the provider migrates.

Redirects are limited to four HTTPS hops on the same host and port, or port 443 within the same named CDN family. Cross-host requests drop nonpublic headers. A legitimate migration to a different domain can therefore require provider review. The in-app diagnostic contains the app and OS versions, a failure category and numeric codes. It omits original exceptions, request URLs and headers. Do not share full device logs publicly.

The episode notification uses an immutable explicit intent. The launcher checks the local follow list before opening a numeric series ID. Notifications are private on the lock screen. Picture-in-picture controls target a package-scoped receiver registered only during playback. Instrumentation fixtures trust a temporary localhost certificate in the test process and restore the app client after use. Production code has no certificate exception.

The inherited catalogue embeds a client identifier in URL paths. It is recoverable from older source and APKs and may appear in server logs. Treat it as public. The owner confirmed this is an authorized public identifier without private or financial access. Reassess with the provider if privileges change. Rotate compromised credentials and keep privileged operations server-side. An APK secret cannot substitute for server-side authorization.

Review runtime dependency resolution, current vulnerability advisories, licenses, merged manifest, Lint, filesystem access and network behavior for each tag. A successful build alone provides no assurance of a clean scan. No Google approval is claimed.
