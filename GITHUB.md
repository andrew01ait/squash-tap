# Keep Score on GitHub

The official watch release is **0.23.25 (74)**. Its public source includes optional match vitals, watch statistics and a private phone journal. App and website changes are reviewed together in [pull request #5](https://github.com/andrew01ait/squash-tap/pull/5). The same source is available as a [ZIP download](https://squash-tap-andrew.endruuu.chatgpt.site/KeepScore-source.zip).

## Finding the source

The watch application and its tests are in `android/`. The phone, tablet and audience pages are in `public/`. The [navigation guide](FLOW.md) describes the routes for scorers, referees and following watches. The [rules](RULES.md) cover the six supported sports.

For a local build, see [building Keep Score](DEPLOYMENT.md) and [test coverage](TESTING.md). To install an official watch update, use the [download page](https://squash-tap-andrew.endruuu.chatgpt.site/).

The two public source-download URLs redirect to the release snapshot branch named `source-<versionName>` (for this release, `source-0.23.25`). Before publishing a release, synchronize the sanitized source export to the draft PR, create a version-specific snapshot at that same commit, and verify that the generated GitHub ZIP includes the matching exported source files. Keep version-specific snapshots stable; never repoint an existing release snapshot. `scripts/package_source.py` also generates a local backup under `outputs/` outside the deployed site.
