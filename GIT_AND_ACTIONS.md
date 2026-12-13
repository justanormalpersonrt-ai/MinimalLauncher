# Using Aether Launcher in a Git Repository & GitHub Actions

## 1. Push to Git
```bash
git init
git add .
git commit -m "Initial commit: Aether Launcher with GitHub Actions APK build"
git branch -M main
git remote add origin <YOUR_REPO_URL>
git push -u origin main
```

## 2. How GitHub Actions Builds the APK
The workflow at `.github/workflows/build-apk.yml` runs on every push, pull request, or manual trigger (`workflow_dispatch`):
1. Checks out the repository and provisions **Temurin JDK 17** with Gradle caching.
2. Installs/uses **Gradle 8.9** via `gradle/gradle-build-action@v3` and executes `assembleDebug assembleRelease` against `compileSdk = 35` (`minSdk = 29`).
3. Copies all compiled `.apk` outputs from `app/build/outputs/apk/` into `dist/` and uploads them as the **`AetherLauncher-APKs`** artifact in the workflow run summary.
