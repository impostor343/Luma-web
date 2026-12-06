/**
 * LUMA Web Edition Configuration
 * ---------------------------------------------------------------------------
 * Set ANDROID_APK_RELEASE_URL to the direct download URL of your published
 * Android APK from GitHub Releases (built by .github/workflows/build-apk.yml).
 *
 * Example once you create a GitHub Release tag (e.g., v1.0.0):
 *   ANDROID_APK_RELEASE_URL: "https://github.com/<your-username>/<your-repo>/releases/latest/download/LUMA-debug.apk"
 *
 * Leave empty ("") if no release URL is configured yet — the Download LUMA for
 * Android button will guide visitors with clear setup/release instructions
 * instead of pointing to a broken or invented link.
 */
export const LUMA_WEB_CONFIG = Object.freeze({
  APP_NAME: "LUMA",
  WEB_EDITION_VERSION: "1.0.0",

  // TODO: Paste your GitHub Releases APK download URL here (do not invent a URL)
  ANDROID_APK_RELEASE_URL: "",

  // Optional: Link to your GitHub Releases page (e.g., "https://github.com/<owner>/<repo>/releases")
  ANDROID_RELEASES_PAGE_URL: "",

  // Matches the artifact name built by .github/workflows/build-apk.yml
  ANDROID_APK_FILENAME: "LUMA-debug.apk"
});
