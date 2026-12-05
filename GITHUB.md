# Keep Score on GitHub

The public Sideload release is **0.23.15 (54)** and the Play internal test uses **0.23.15-play.2 (56)**. The `main` branch holds the shared sources and both build configurations. The source distributed with the public APK and website is also available as a [release ZIP](https://squash-tap-andrew.endruuu.chatgpt.site/KeepScore-source.zip).

Fix shared behaviour once and run `python3 scripts/verify_play.py` before merging. Record the commit and the test results for both variants in the pull request. See [Google Play distribution](PLAY_RELEASE.md) for signing and release tracking.

## Finding the source

The watch application and its tests are in `android/`. The phone, tablet and audience pages are in `public/`. The [navigation guide](FLOW.md) describes the routes for scorers, referees and following watches. The [rules](RULES.md) cover the six supported sports.

For a local build, see [building Keep Score](DEPLOYMENT.md) and [test coverage](TESTING.md). To install an official watch update, use the [download page](https://squash-tap-andrew.endruuu.chatgpt.site/).
