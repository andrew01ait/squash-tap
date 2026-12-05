# Keep Score distribution

The current public watch release is **v0.23.15 / code 54**. Install it from the [official download page](https://squash-tap-andrew.endruuu.chatgpt.site/) or open Settings → Check for updates on a watch that already has the direct version.

The Google Play internal test uses **v0.23.15-play.2 / code 56**, application ID **`at.andrew.squashtap.play`**, with minimum API 30 and target API 35. The public Sideload APK uses **`at.andrew.squashtap`**. Both editions use the same match and backup formats. Move matches and settings between the separate installations with a full backup.

In the Play edition, **Settings → Privacy policy** opens the website or shows a phone QR when the watch has no browser. The [English and German review copy](play/privacy.html) preserves the Play release packet. The website still needs the page at `/privacy.html` for the installed build's link to work.

## Build and verify

The Sideload source is the development baseline. Both editions compile `android/src`. The Play build adds `android/play-src` and `android/play-res` for its update behaviour and resources. Keep fixes to shared behaviour in the shared source so both editions get them from the same commit.

From a checkout with the [development prerequisites](DEPLOYMENT.md), run:

```sh
npm run install:ci
python3 scripts/bootstrap_android.py
python3 scripts/bootstrap_play.py
python3 scripts/verify_play.py
```

The verifier runs the shared tests and the Android UI suites for both editions, then records their results in `build/play/verification.json`. Run `python3 scripts/build_play.py` to build and validate just the unsigned Play bundle with its Play UI tests. The bundle is written under `build/play/<versionName>/` with an `-unsigned.aab` suffix.

For a new Play upload, allocate an unused version code higher than the last uploaded Play build. Sign the new AAB with the registered **Play upload key** using `jarsigner`. Google Play signs the APKs delivered to testers with the Play app signing key. Keep all private signing material outside the repository. The public Sideload APK continues to use its original signing key.

Record the shared commit, version code and verification result for each edition. Track Play's internal testing or public rollout independently of the Sideload publication. See [versioning](VERSIONING.md).
