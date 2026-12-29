# Contributing to EcoDrive

Thank you for helping make daily commutes safer, smoother, and more fun.

## Workflow & Branch Protection
`main` is protected by required CI checks (`Unit Tests`, `Android Lint`, `Build Debug APK`).
1. Create a feature branch from `main`:
   ```bash
   git checkout -b feat/my-feature
   ```
2. Use **Conventional Commits** so automated releases bump versions accurately:
   - `feat:` → **minor** release (`v0.X.0`)
   - `fix:`, `perf:`, `ci:`, `docs:` → **patch** release (`v0.X.Y`)
   - `feat!:` / `BREAKING CHANGE:` → **major** release (`vX.0.0`)
3. Run the **full verification suite** locally before pushing:
   ```bash
   ./gradlew :app:testDebugUnitTest :wear:testDebugUnitTest :app:lintDebug :wear:lintDebug :app:assembleDebug :wear:assembleDebug
   ```
4. Open a Pull Request using the PR checklist template.

## Android Auto & Safety Constraints
- **Never** add features that incentivize speeding or unsafe road racing.
- Always respect Car App Library template constraints (e.g., `ListTemplate.setActionStrip` allows max 2 actions, max 1 with a title).
- Keep `:app` and `:wear` `applicationId` identical (`com.ecodrive.app`).
