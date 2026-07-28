# Security policy

## Supported builds

Security fixes are developed against the latest `main` branch and latest signed GitHub Release.

## Reporting a vulnerability

Please do **not** open a public issue for a suspected security or privacy vulnerability.
Use the repository’s **Security → Report a vulnerability** flow to create a private advisory, and include:

- affected version and Android version;
- clear reproduction steps;
- impact assessment; and
- logs only after removing phone numbers, QR codes, pairing codes, URLs, cookies, and message content.

This project deliberately does not collect WhatsApp credentials or chat content. Never send those values in a report.

## Supply-chain controls

- Release signing material is stored only in GitHub Actions secrets and an owner-held offline backup.
- CI validates Gradle wrapper, builds, checks APK archive integrity, and verifies Android signatures.
- CodeQL and Dependabot are configured for ongoing source and dependency review.

## Known boundary

The optional app lock is a local UI access control using the device’s enrolled biometric or credential. It is not a hardware-key-gated encryption vault for the WebView session; Android sandboxing, device encryption, and the device lock remain the primary protection for data at rest. A future strict-lock mode can require authentication to unwrap local encryption keys.
