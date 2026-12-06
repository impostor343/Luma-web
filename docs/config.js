/**
 * LUMA Web Edition Configuration
 * ---------------------------------------------------------------------------
 * Set ANDROID_APK_RELEASE_URL so tapping "Download LUMA for Android" starts
 * downloading your APK file immediately in one tap.
 *
 * OPTION 1 (Recommended — GitHub Releases auto-built by GitHub Actions):
 *   1. Push a tag like `v1.0.0` (e.g., `git tag v1.0.0 && git push origin v1.0.0`).
 *   2. Wait ~2 minutes for `.github/workflows/build-apk.yml` to publish the Release.
 *   3. Set ANDROID_APK_RELEASE_URL to:
 *      "https://github.com/<your-username>/<your-repo>/releases/latest/download/LUMA-debug.apk"
 *
 * OPTION 2 (Direct file inside GitHub Pages `/docs/` folder):
 *   1. Place your `.apk` file at `docs/downloads/LUMA.apk`.
 *   2. Set ANDROID_APK_RELEASE_URL to:
 *      "./downloads/LUMA.apk"
 *
 * Leave empty ("") if no APK URL or file is added yet — LUMA never invents a URL.
 */
export const LUMA_WEB_CONFIG = Object.freeze({
  APP_NAME: "LUMA",
  WEB_EDITION_VERSION: "1.0.0",

  // Paste your direct GitHub Release APK URL OR "./downloads/LUMA.apk" here:
  ANDROID_APK_RELEASE_URL: "",

  // Optional: Link to your GitHub Releases page (e.g., "https://github.com/<owner>/<repo>/releases")
  ANDROID_RELEASES_PAGE_URL: "",

  // Filename saved on the user's device when downloading directly
  ANDROID_APK_FILENAME: "LUMA.apk"
});
