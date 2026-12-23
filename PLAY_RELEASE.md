# Keep Score distribution

The current public watch release is **v0.23.25 / code 74**. Install it from the [official download page](https://squash-tap-andrew.endruuu.chatgpt.site/) or open Settings → Check for updates on a watch that already has the direct version.

The project also has a separate Google Play preparation build. The published APK and all watch navigation described in the [installation guide](INSTALLATION.md) use the direct distribution channel. A Google Play release will be announced separately.

See the [changelog](CHANGELOG.md) for release features and the [versioning guide](VERSIONING.md) for the distinction between direct and preparation builds.

## 0.23.25-play.1 candidate (75): pre-submission checklist

- Keep the existing Play package `at.andrew.squashtap.play` and upload key. No sideload installer is included.
- In App content, review **Health apps → Activity and Fitness**, the **health foreground service** declaration (visible recording notification, start/stop and breaks), and **Data safety** against the published [privacy policy](https://squash-tap-andrew.endruuu.chatgpt.site/privacy.html). Optional journal summaries and charts and separately enabled live effort/category or minute chart envelopes do leave the watch through an encrypted relay. Review whether the disclosures and sharing declarations reflect each user-authorized data flow before any Play upload; do not describe it as watch-only.
- Confirm the privacy URL is reachable without an account. Test one full game on a supported real watch before promoting the Play build. Google Play publication remains separate from the direct release.
- [Health apps declaration](https://support.google.com/googleplay/android-developer/answer/14738291) · [Foreground service declaration](https://support.google.com/googleplay/android-developer/answer/13392821)
