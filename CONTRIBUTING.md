# Contributing to VÆLITH (`فاليث`)

Thank you for your interest in contributing to **VÆLITH** (formerly *Moriyumi*).

## Non-Negotiable Engineering Rules

1. **Zero `INTERNET` Permission:** Never add `android.permission.INTERNET`, analytics SDKs, ad libraries, or remote telemetry. CI fails automatically if `INTERNET` appears in the merged release manifest.
2. **Preserve User Data & Upgrade Compatibility:** Never perform destructive Room migrations, never change `applicationId` (`com.moryjin.moriyumi`) or legacy DB/DataStore keys without an explicit tested migration, and never silently drop fields during backup import/export.
3. **Screenshots Stay Allowed:** Never re-introduce `FLAG_SECURE`. Use `setRecentsScreenshotEnabled` on API 33+ for recents privacy when locked.
4. **Test-First for Security & Data Fixes:** Write a failing unit test or reproducible check before fixing a security or migration bug, and keep it as a permanent regression guard.
5. **Arabic RTL First-Class Support:** All user-facing UI, PDF/DOCX exports, and documentation must preserve clean Arabic RTL layout and avoid leaking internal developer jargon into end-user screens.

## Local Verification Before Opening a PR

```powershell
# 1. Android unit tests across all modules
.\gradlew.bat :core:model:test :core:security:test :core:database:testDebugUnitTest :core:data:testDebugUnitTest :app:testDebugUnitTest

# 2. Android Lint & Stage 3P security verification suite
powershell -ExecutionPolicy Bypass -File .\scripts\security\run_security_suite.ps1

# 3. Windows Desktop (.NET 8) tests (if touching desktop-windows/)
dotnet test desktop-windows\MoriyumiDesktop.sln -c Release
```

## Pull Request Workflow

- Always open a Pull Request against `main` (never push directly to `main`).
- Keep PRs focused and well-scoped; ensure all GitHub Actions checks pass cleanly.
- Never commit `.env` files, keystores (`.p12`/`.jks`), device serials, or local absolute paths.

## Reporting Security Issues

Please report vulnerabilities privately via **GitHub Security Advisories** rather than opening a public issue. See [`SECURITY.md`](SECURITY.md) for our threat model and verification suite.
