# Security

Report vulnerabilities privately through [GitHub private reporting](https://github.com/rezamardani01/Filmex/security/advisories/new) if enabled, or contact the maintainer privately through [their profile](https://github.com/rezamardani01). Include the version, Android version, impact and minimal reproduction. Redact URLs, credentials, personal data and media. Avoid public issue reports for security problems.

Release disables debugging, uses R8, requires HTTPS for API calls, images and updates and checks signed APK permissions against a reviewed list. The launcher is externally accessible. The player is internal. For updates to the stable app, verify that the signing certificate matches the previous official release.

## Optional isolated test build

The development workflow builds a separate package named com.filmex.app.preview with the CI debug certificate. It can coexist with the stable app and has its own private storage. Use the artifact from the exact workflow run linked in the [development report](docs/development-review.fa.md) and check the extracted APK hash against the preview job. The archive and the APK have different digests. A later test run may use a different debug certificate. Keep the stable app installed. Removing a previous preview to switch test certificates would erase that preview’s local data.

## Media transport

Android permits cleartext traffic app-wide to support HTTP playback from changing providers. The full player uses Media3 DefaultHttpDataSource with cross-protocol redirects disabled. HTTPS still verifies certificates and hostnames. No failed HTTPS request is retried over HTTP. HTTP exposes paths, queries and content to network observers and permits modification. Use trusted networks and prefer HTTPS sources. Catalog, update and image clients require TLS and disallow cross-protocol redirects. New clients must enforce their own HTTPS policies.

Internal downloads retain the original HTTP or HTTPS scheme on any host for media GET and HEAD requests without user information or private headers. HTTP is unencrypted, including query parameters. The download dialog warns users before an HTTP transfer. Up to four redirects are accepted. HTTP may upgrade to HTTPS, but HTTPS may never redirect to HTTP. A local OkHttp tag scopes this policy to the download worker. Playlist parsing still requires segments on the original origin. Inline movie and series trailers use the same platform media source and HTTP policy as full playback.

The in-app diagnostic contains the app and OS versions, a failure category and numeric codes. Player diagnostics may include scheme, hostname, redirect status and exception class names. They omit paths, queries, exception messages and headers. Do not share full device logs publicly.

The episode notification uses an immutable explicit intent. The launcher checks the local follow list before opening a numeric series ID. Notifications are private on the lock screen. Picture-in-picture controls target a package-scoped receiver registered only during playback. Instrumentation fixtures trust a temporary localhost certificate in the test process and restore the app client after use. Production code has no certificate exception.

The inherited catalogue embeds a client identifier in URL paths. It is recoverable from older source and APKs and may appear in server logs. Treat it as public. The owner confirmed this is an authorized public identifier without private or financial access. Reassess with the provider if privileges change. Rotate compromised credentials and keep privileged operations server-side. An APK secret cannot substitute for server-side authorization.

Review runtime dependency resolution, current vulnerability advisories, licenses, merged manifest, Lint, filesystem access and network behavior for each tag. A successful build alone provides no assurance of a clean scan. No Google approval is claimed.
