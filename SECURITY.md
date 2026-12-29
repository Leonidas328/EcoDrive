# Security Policy

## Supported Versions
| Version | Supported |
| :--- | :---: |
| Latest `v0.x` release on `main` | ✅ |
| Older tags | Best-effort |

## Reporting a Vulnerability
Please report security issues privately via **GitHub Security Advisories** (`Security` tab → *Report a vulnerability*) rather than opening a public issue. Include:
- Affected module (`:app`, Android Auto, or `:wear`)
- Steps to reproduce
- Potential impact

## Privacy & Permissions Stance
- **Location & Motion Sensors**: Processed **strictly on-device** to compute smoothness/eco telemetry. No raw GPS traces are uploaded to third-party servers.
- **Demo Mode**: Enabled by default so users can evaluate the full app without granting GPS permissions.
- **Release Signing**: Keystores and credentials are never committed to the repository; CI reads optional signing secrets exclusively from GitHub Actions Secrets.

## Production Hardening Note
`EcoDriveCarAppService.createHostValidator()` currently returns `HostValidator.ALLOW_ALL_HOSTS_VALIDATOR` for Desktop Head Unit (DHU) and Unknown Sources testing. Switch to `HostValidator.createDefaultHostValidator(this)` for Play Store release builds.
