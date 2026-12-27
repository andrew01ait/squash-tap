# Testing and verification

## 0.23.26 native and web verification

- 378 core, 366 Direct watch UI, 384 Play watch UI and 192 web/relay tests passed (1,320 total).
- Real native Robolectric round 192 dp and rectangular 200 × 240 dp layouts exercised the same two independent live switches and shared Start; numeric consent, revocation, and no preference inheritance passed.
- Synthetic owner-to-referee handoff retains recording, starts the owner’s recording from the referee’s first score, and only shares measured post-consent charts in the authenticated spectator envelope. A follower with a matching ID cannot own the recording. The physical watch and actual background reception remain to be tested.


Current watch release: **v0.23.24 / code 72**. Record the source revision and actual commands for each verification; do not present historical release results as a fresh rerun.

## Direct v0.23.24 and Play-source v0.23.24-play.1 · 2026-12-22

- Fresh results: 378 core and 186 web/relay tests; 356 direct watch UI and 374 Play-source watch UI tests. Synthetic chart regression checks verified source-stamped step rates, missing intervals and stale readings; distinct journal versus live consent; queued idle revocation; two viewer documents, German localization, and 320/360/390px mobile, 852×393 landscape, tablet and desktop layouts.
- Server independently gates encrypted chart expiry, denies retrieval after the deadline, purges expired chart ciphertext on relevant requests, and preserves ordinary score data. The additive 0009 fixture migrated a synthetic legacy row and verified unchanged old watch update/read behavior. No production data was queried or changed.
- Both signing identities matched the existing direct APK and registered Play upload certificate. Direct APK metadata and ZIP alignment; Play bundle structure, signature, absence of the sideload installer; all retained official APK checksums. No actual physical-watch sensor, real-phone or Play-track installation claim.

## Direct v0.23.23 and Play-source v0.23.23-play.1 · 2026-12-22

- Fresh results: 378 core and 181 web/relay tests; 352 direct watch UI and 370 Play-source watch UI tests. The new cases exercise the actual live scoring actions through 10:10, 15:14, 16:14, break and NEXT, the REC/PAUSE indicator in ambient, round 192dp and rectangular 200×240dp score layouts, and a completed-score strip/full list that does not change the stored match.
- Direct APK signed with the original certificate and checked against the previously published APK; package, version, alignment and all retained APK hashes verified. Play package and installer exclusions verified; the candidate is not submitted to Play. No physical-watch recording or handset installation claim.

## Direct v0.23.22 · 2026-12-15

- 378 core, 347 direct watch UI and 159 web/relay tests passed. The cadence regression checks that a later pulse reading in the same bucket cannot move a step reading or change a 60 steps/min, 42 estimated m/min interval.
- Original direct signing certificate, package and alignment verified. No physical-watch check. Play closed test not changed.

## Phone journal player sorting · 2026-12-06

`node --test web-test/*.test.mjs` passed 123 web and relay tests. The roster cases cover both directions, alphabetical ties, a true zero win rate, players without an opponent result, legacy singles and both doubles roles. All 354 shared-core tests also passed. All 51 published watch APK hashes match the release manifest.

## Phone journal statistics layout · 2026-12-01

The synthetic journal showed Matches, Games and Points in one row at 320 and 393 CSS pixels. The three rings also stayed on one row inside a Squash opponent comparison at 320 pixels. In Players, opening Head-to-head expanded the win–loss bar to the full panel width and showed the total match count. The comparison still showed the monthly record and the download control at both phone widths.

`node --test web-test/*.test.mjs` passed 121 web and relay tests.

## Phone journal scorecards · 2026-12-01

The browser downloaded and rendered head-to-head PNGs from Statistics and Players with synthetic data. Coverage includes a single tennis match with unknown points, a squash record across nine playing months with a rising win rate, and the same opponent with sport, singles, period and event filters applied. The card reflects the selected counts and uses a generic filter label. The download control fits a simulated 320 CSS pixel phone viewport.

All 121 web and relay checks and 302 direct watch UI checks passed. The native UI rerun includes the small round Home and player-profile layouts. Physical watch fit still needs a device check.

## Direct v0.23.19 · 2026-12-09

- 363 core, 309 direct watch UI and 139 browser/relay tests passed. The new checks exercise both summary entry points, the known shares, the 0% and 100% endpoints and the missing-data state.
- Verified package, APK signer and alignment, and every retained APK checksum. Physical watch testing is still pending.

## Direct v0.23.18 · 2026-12-09

- 363 core, 308 direct watch UI and 139 browser/relay tests passed.
- Verified package, APK signer and alignment, and every retained APK checksum. Physical watch testing is still pending.

## Direct v0.23.17 · 2026-12-09

- 360 core tests, 306 direct watch UI tests and 123 browser/relay tests passed.
- Verified package, APK signer and alignment, and every retained APK checksum. Physical watch testing is still pending.

## Direct v0.23.16 · 2026-12-09

- 360 core tests, 304 direct watch UI tests and 123 browser/relay tests passed.
- Verified package, APK signer and alignment, and every retained APK checksum. Physical watch testing is still pending.

## Direct v0.23.15 · 2026-12-01

The direct build passed 354 core, 302 native watch UI and 121 web and relay tests. The separate Play-source UI run passed 318 tests using its compiled resources.

The native suite checks the Home greeting and tiles at 192 and 233 dp, larger German text, and the space for the scoreboard header on round displays. It renders the win–loss border on a round profile while scrolling and checks the colour proportions on a rectangular viewport. It also checks recent scorecards, full history, paging and return to the roster.

The phone preview used six synthetic Squash matches. At 320 CSS pixels it verified the match, game and point rings, a rise from 33% to 100%, the monthly history and the last-30-days filter. It also checked the neutral rings for an empty Tennis selection. Physical watch acceptance is pending.

The release procedure verified the original signing certificate, watch package, version, minimum SDK, alignment and the checksums of the 50 earlier APKs.

## Phone journal timing · 2026-11-27

All 120 web and relay tests passed with `node --test web-test/*.test.mjs`. The new tests check both duration limits, a genuine match that crosses midnight and a long recorded result that still contributes to wins and losses.

The browser preview checked collapsed and expanded cards at 320 CSS pixels. It also checked the squash total, time coverage, average duration and monthly chart with a synthetic 42-hour result. The card renderer produced labelled PNGs for both the short overnight match and the outlier.

## Direct v0.23.14 · 2026-11-27

The direct release run passed 354 core, 299 native watch UI and 118 web and relay tests. The Play-source UI suite with compiled resources passed 315 tests.

The watch tests cover moving from the import summary to individual result, note and player changes, before and after values, and explicit apply or cancel. A German round 192 dp simulation with 130% font scale checks that the twelfth changed note remains reachable on the third page and that Back returns to the same page. Physical watch acceptance is pending.

## Phone journal statistics · 2026-11-27

All 118 web and relay tests passed with `node --test web-test/*.test.mjs`. The new checks cover the event and date intersection, recorded local dates at the boundaries, monthly outcomes and elapsed time from valid timestamps.

In the browser, synthetic journal data covered combined filters, older chart pages, win rate, missing time and the unfiltered squash total. The 320px and 393px phone views had no horizontal overflow. The Results tab kept its own filters.

The phone preview also checked that adding, staging and discarding a note works on a 320px screen. The note action recovered keyboard focus after the edit was staged, and both the card and the dialog fit the viewport.

## Website support options · 2026-11-26

All 112 tests passed with `node --test web-test/*.test.mjs`. The browser showed both links when the footer was expanded, kept the QR images behind a separate disclosure and opened the French support shortcut in French. Each published-size QR image decoded to its matching payment link at widths from 180 to 208 pixels.

## Direct v0.23.13 · 2026-11-27

The signed direct release passed 354 core, 298 native watch UI and 115 web/relay tests (767 total). The Play-source UI suite with compiled resources passed 314 tests.

Core tests cover retiring the team field in existing B6 match books, re-encoding notes and events, and stable event filtering and sorting. The watch UI covers creating and reusing an event and preserving the unsaved note while choosing it. Browser and relay tests verify legacy watch note edits, sorting and filtering, and one-hour journal links with fixed deadlines.

The original certificate, package identity, version, minimum SDK, alignment and 48 retained APK checksums were verified. Physical watch acceptance for this release is pending.

## Direct v0.23.12 · 2026-11-27

The signed direct release passed 352 core, 298 native watch UI and 113 web/relay tests (763 total). The Play-source UI suite with compiled resources passed 314 tests.

Core tests cover both B6 score layouts, annotation retention through completion and Undo, deletion, validation, and full backups. The watch UI exercises editing live and saved matches. Transfer tests cover notes isolated to the private journal, shared match IDs, stale edits and watch confirmation.

The original certificate, package identity, version, minimum SDK, alignment and 47 retained APK checksums were verified. Physical watch acceptance for this release is pending.

## Direct v0.23.11 · 2026-11-27

The signed direct release passed 349 core, 295 native watch UI and 112 web/relay tests (756 total). The Play-source UI suite with compiled resources passed 311 tests.

The native suite checks the visible first-name greeting on a 192 dp German round watch, including large type, hyphenated names, surname-first entries and an empty name. The setup tests save and load a named preset into the draft and verify that the active match keeps its score and format.

The original certificate, package identity, version, minimum SDK, alignment and 46 retained APK checksums were verified. Physical watch acceptance for this release is pending.

## Direct v0.23.10 · 2026-11-27

The signed direct release passed 349 core, 295 native watch UI and 112 web/relay tests (756 total). The Play-source UI suite with compiled resources passed 311 tests.

Native tests check subtle filled submenu rows across Settings, history, sharing and the player list. They cover direct actions without a chevron, the selected check mark, text contrast, outlined Back and red confirmation. German tests at 192 dp and 130% text verify the player sorting and match-ending controls on a round display.

The original certificate, package identity, version, minimum SDK, alignment and 45 retained APK checksums were verified. Physical watch acceptance for this release is pending.

## Direct v0.23.9 · 2026-11-27

The signed direct release passed 349 core, 295 native watch UI and 112 web/relay tests (756 total). The Play-source UI suite with compiled resources passed 311 tests.

Native tests check the subdued filled actions, contrast, trailing chevrons and outlined Back. A German test scrolls Cancel match and Save retirement result into view on a 192 dp round watch at 130% text. The local and referee-host flows reach the red Discard match confirmation. Returning from an ending choice retains the match score.

The original certificate, package identity, version, minimum SDK, alignment and 44 retained APK checksums were verified. Physical watch acceptance for this release is pending.

## Direct v0.23.8 · 2026-11-27

The signed direct release passed 349 core, 294 native watch UI and 112 web/relay tests (755 total). The Play-source UI suite with compiled resources passed 310 tests.

Native tests verify that section headings match their menu and that the player controls appear together above the saved names. A German test checks the group order, the sort disclosure, the distinct player row and fit on a simulated 192 dp round watch with 130% text. Existing cases check search, sorting, recent activity, player selection and Back in the directory and pickers.

The original certificate, package identity, version, minimum SDK, alignment and 43 retained APK checksums were verified. Physical watch acceptance for this release is pending.

## Direct v0.23.7 · 2026-11-27

The signed direct release passed 349 core, 293 native watch UI and 112 web/relay tests (754 total). The Play-source UI suite with compiled resources passed 309 tests.

Native tests verify the coloured Home tiles and sport rows, legible neutral primary actions, submenu arrows, outlined Back, and red deletion and discard. They follow result deletion and a phone-referee match discard through the confirmation and verify their effects. The UI suite checks Filter and Options on simulated round watches at larger text sizes.

The original certificate, package identity, version, minimum SDK, alignment and 42 retained APK checksums were verified. Physical watch acceptance for this release is pending.

## Direct v0.23.6 · 2026-11-27

The signed direct release passed 349 core, 293 native watch UI and 112 web/relay tests (754 total). The Play-source UI suite with compiled resources passed 309 tests.

German navigation tests select Squash and Tennis from Home, open a nested setup choice, go back, create a match and check the menu path while ready, playing and paused. A referee setup test returns to sharing after creating a match. A simulated 192 dp round watch at 130% text checks the download percentage, round spinner during verification and install handoff, as well as visibility, return, failure and retry. The suite also exercises the shared QR layout and the tappable menu title.

The original certificate, package identity, version, minimum SDK, alignment and 41 retained APK checksums were verified. Physical watch acceptance for this release is pending.

## Direct v0.23.5 · 2026-11-27

The signed direct release passed 349 core, 292 native watch UI and 112 web/relay tests (753 total). The Play-source UI suite with compiled resources passed 308 tests.

Tests check the tappable breadcrumb, its collapsed state, Back through nested panels and its absence on QR pages. On a simulated 192 dp round watch, the four initial Home tiles and the German Settings label fit the circle at standard text size. Scrolling exposes the full Settings button at standard and 130% font scale. Badminton tests check the whole Filter and Options buttons at 130%, including return from filters. The suite tests stacked controls on a 180 dp round watch at 180%.

The original certificate, package identity, version, minimum SDK, alignment and 40 retained APK checksums were verified. Physical watch acceptance for this release is pending.

## Direct v0.23.4 · 2026-11-27

The signed direct release passed 349 core, 290 native watch UI and 112 web/relay tests (751 total). The Play-source UI suite with compiled resources passed 306 tests.

The native suite verifies that the German QR can be decoded from a simulated 192 dp round watch at 130% font scale with the menu depth bars absent. It follows the watch invitation's QR, manual code and NFC screens back through Pair watches and Share with watches. It tests disabling new joins separately from removing a connected device. The Badminton regression creates a match from Home, gives control to a phone referee and discards the match from the host menu. Two swipe dismissals go through the sport selector to Home and the saved results remain available.

The original certificate, package identity, version, minimum SDK, alignment and 39 retained APK checksums were verified. Physical watch acceptance for this release is pending.

## Direct v0.23.3 · 2026-11-26

The direct release passed 349 core, 288 native watch UI and 110 web/relay tests (747 total). The Play source set passed 304 native UI tests.

On a simulated 192 dp round watch, the watch test opens the German Über mich page, decodes its contact QR from the rendered screen, checks the official URL and verifies Back and the saved match state. Web tests cover the three gallery images, the search and social metadata, public and private routes, four imprint translations and contact disclosure without JavaScript. The first response omits the contact links. The reply to a same-origin form contains the configured links and forbids caching.

The release check verified the original signing certificate, package name, minimum SDK, version, APK alignment and the hashes and sizes of 38 earlier APKs. This release has yet to be tried on a physical watch.

## Direct v0.23.2 · 2026-11-26

The direct release passed 349 core, 287 native watch UI and 106 web/relay tests (742 total). The separate Play source set passed 303 native UI tests.

On a simulated 192 dp round watch, the logo and app name fit inside the visible circle at standard and 130% German text size. The four primary tile labels fit on the first screen at standard size. Tests cover all ten menu colours in normal, pressed and disabled states, label contrast of at least 4.5:1, consistent shortcuts from Home and Statistics, and inherited section colours on nested pages. A player named Settings keeps the Players colour. The system Tile test resolves its artwork to the launcher drawable and checks the idle launch destination. The web test checks both menu guides and the phone journal against the watch palette.

The release was checked for package name, version code, APK alignment, the original signing certificate and historical APK checksums. Physical-watch testing for this version is pending.

## Direct v0.23.1 · 2026-11-26

The signed release passed 349 core, 284 native watch UI and 105 web/relay checks (738 total). A simulated 192 dp round watch at 130% German text checked the bounds of every score, opponent and date label on the first result card. At 180 dp and larger text the controls switch to full-width rows. Coverage includes a fresh visit at the newest match, scroll restoration after details, paging, filtered empty results, direct past-match entry in empty sport history and cancellation back to Options.

Home and match-review coverage includes cold and warm launch, the three-hour boundary and interaction on a result, closing local and saved shared results, preserving saved scores, and prepared, running, paused and in-progress setup routes. On a simulated 192 dp German watch, the four main home tile labels fit within the round display. Player-filter checks cover both date boundaries, doubles partners, both opponents, search, sorting and both watch and phone histories. A separate interaction check also exercised the phone directory’s rendered rows and checkbox, search and sort handlers.

The navigation test reached the sixth level through a phone QR. It checked the dimensions and count of the horizontal strokes, the accessible level, and the heading after returning. The Play source set passed 300 native UI checks. Signing, package identity, alignment and the older APK checksums were verified. Testing this release on a physical watch remains pending.

## Direct v0.23.0 · 2026-11-26

The Java 17 release run passed 348 core tests, 274 native watch UI tests and 104 web and relay tests (726 total). The watch suite won a squash match by entering the final rally on a simulated 192 dp round watch at 130% text in German. It checked the full label of the green New match button against the physical circular viewport, the order of New match and Quick rematch, and the complete saved result after opening and cancelling setup.

Player cases cover accented names, all pages, date-based activity, backfilled results, doubles roles, archived players and preference backup validation. Navigation cases cover the actual path from the launcher and from a sport, Back and swipe, preserved search focus and a player literally named Settings. The phone menu map has nine sections in each language. Its section links, language switch, search, empty state and expand/collapse controls were checked.

The Play source set passed 290 native UI tests with compiled Play resources. Signing and package checks verified the direct APK and all 35 older APKs retained their recorded checksums. The small-watch render and menu-path illustration are included in the [menu map](public/watch-menus.html). Physical OnePlus testing of this release remains open.

## Direct v0.22.1 · 2026-11-22

The signed direct release passed 345 core, 270 native watch UI and 103 web/relay tests (718 total) with Java 17 and `scripts/build.py`. A simulated German watch played a tennis game from 1–3 to 2–3 and sent “Spiel für Andrew. Susi führt 3 zu 2.” to the speech engine. Undo restored the previous point call. The room payload and player catalogue retained both full names.

Scoring sequences cover all six sports and all four watch languages. They check trailing game winners, equal sets, ordinary and deciding tie-breaks, the three padel deuce modes, squash game and match ball on either side of service, both badminton scoring caps, table tennis after ten all and three pickleball scoring presets. Referee snapshots cover single rallies, skipped intermediate rallies, repeated updates and corrections. The APK passed the original signer, package identity, ZIP alignment and checksum checks. All 34 older APKs matched their release records. The speech-text checks use a simulated engine. Actual voice, pronunciation and volume depend on the installed voice and physical audio output.

The Play source set and resources passed a separate run of 286 native UI checks with `scripts/test_ui.py --play`, including distribution checks on simulated APIs 34 and 35.

## Direct v0.22.0 · 2026-11-22

The Java 17 direct release build passed 345 core tests, 256 native watch UI tests on simulated API 34, and 103 web and relay tests. New cases cover all six sports, localized tennis and padel calls, pickleball service changes, Undo, repeated referee snapshots, the Settings switch, backup validation and speech lifecycle. Tests with simulated voices check late initialization, the latest queued score and missing local voices. The APK was signed with the original certificate. Speaker volume, Bluetooth routing and audibility during a rally require a physical watch.

## Direct v0.21.6 · 2026-11-19

344 core, 246 native watch UI and 103 web/relay tests passed. On a simulated 192 dp round watch with German labels and 130% text, the entire **Partie abbrechen** button is visible when the host reopens the match menu. The navigation tests also cover both entry points, Keep playing, Back, swipe, discarding offline, revoking access on reconnect and preserving a referee result received during confirmation. The Play source set also passed all 262 native UI checks, including the separate distribution checks on APIs 34 and 35. The signed APK passed the package, certificate, alignment and retained-release checks. Physical watch acceptance is pending.

## Direct v0.21.5 · 2026-11-19

344 core, 243 native UI and 103 web/relay tests passed. A German watch UI test with a 192 dp round screen and 130% text starts from the scrolled download button. It verifies that the entire progress bar fits inside the circular display, the percentage reflects the transfer, and the status survives pause, resume and returning to the page. It also checks verification, handoff, failure and retry. A scan of the rendered diagnostic QR recovered the complete NFC end reason and elapsed time despite later stop and resume events. The 295-byte test link fits the 318-byte limit. All 16 Play-distribution checks on API 34 and 35 also passed, including the guards on download and installation. Physical NFC reception still requires a watch-to-phone tap.

## Direct v0.21.4 · 2026-11-19

The release passed 343 core, 243 native UI and 103 web/relay tests. NFC tests distinguish a two-second activity pause, a closed sharing page and a full 60-second timeout with zero commands. The German diagnostic QR on a 192 dp round display retains the NFC end reason and elapsed time. On the same display with text at 130%, starting a download reveals the initial status, percentage and installation request. A physical watch-to-phone tap still needs a device test.

## Direct v0.21.3 · 2026-11-19

343 core, 242 native UI and 103 web/relay tests passed. A regression test seeds an older installation with eighty events and a long synthetic crash stack. The next event trims the stored trace to twelve. A German 192 dp round-watch render at 130% text decodes after the physical circular mask is applied. The 317-byte URL from that render opens as a German phone report with the newest NFC event, the current match state and the correct saved-results count. Additional cases cover long Unicode events, sparse logs, old phone links and the 318-byte URL ceiling. An optical scan on the OnePlus watch remains a device check.

## Direct v0.21.2 · 2026-11-19

The release suite passed 340 core, 241 watch UI and 101 web/relay tests. Before the fix the Android v1 application-selection command returned `6A82`. Tests now exercise both mapped application identifiers from the compiled manifest, read the exact URI and fragment with each reader sequence, and check that a modern reader can tap after a legacy reader. The German QR-to-NFC flow distinguishes zero commands, an unrecognized selection, an interrupted read and a complete read. It also checks that local diagnostics omit the URI and fragment. A physical watch-to-phone retest is pending.

## Direct v0.21.1 · 2026-11-19

The release build passed 340 core, 239 watch UI and 101 web/relay tests. The NFC regression opens the German share action on an actual watch QR screen, exercises the HCE service and reads back the exact HTTPS link and fragment. It checks the compiled non-payment NDEF route, interrupted and complete reads, expiry, retry, Back and pause. Split, overlapping and extended-length requests cross-check the read status. The user reported “Neues Tag erfasst – Leeres Tag” with the previous release. A radio tap on the new version still needs a physical watch and phone.

## Direct v0.21.0 · 2026-11-18

340 core, 236 native UI and 101 web/relay tests passed. NFC tests read a multi-chunk HTTPS record including its fragment and pair a read-only follower using the transmitted invitation. They check role separation, file selection, write rejection, disconnection, expiry, reader and sender capability gates, and reader shutdown when navigating away or backgrounding the app. Radio handover between physical watches and tag dispatch on a real phone require hardware verification.

In a browser, editing a tennis set from 6–3 to 6–6 removed the winner mark. Entering 6–7 moved it to the other player. A downloaded PNG for a three-set match showed both players, the 2–1 finish and the correct winner of each set. Automated web tests cover sport-specific win margins and caps, unfinished and retired periods, deciding tie-breaks and snapshots from older watches.

## Direct v0.20.2 · 2026-11-18

The release suite covers 340 core, 231 watch UI and 98 web/relay tests. A separate run of 100 navigation and distribution checks exercises the Play source set.

Native tests open the player list from the launcher and sport menu, assign a singles opponent and doubles partner from Current match, and cancel both retirement steps. They check the selected player, saved score, active session and return destination. The Results actions use the full menu width and have a minimum height of 48 dp.

The layout suite renders nine watch size and font profiles. A QR regression test renders a German page on a 192 dp round viewport at 130% text, masks the physical circle, decodes the displayed pixels and activates the native Back button. Physical watch use and optical scans remain device checks.

## Direct v0.20.1 · 2026-11-18

The release suite passed 340 core, 226 native watch UI and 98 web/relay tests (664 total). API 34 native renders cover nine square, rectangular and round size/font profiles, including 192 dp round at 130% text. Geometry checks cover the five tap regions, their minimum dimensions and non-scoring gaps. A large-text German scoring test measures the actual ink bounds of long names, two-digit points and the serving badge. Four-language tests cover the period and tally. Menu tests exercise semantic headings, simple choices, history, team roles, and hardware Back through the German settings of a referee-hosted match. On a following watch a remote finish arrives while the language chooser is open and remains available after returning. Physical watch acceptance is pending.

## Direct v0.20.0 · 2026-11-18

The release suite covers 339 core, 222 native watch UI and 98 web/relay tests (659 total). The menu review follows the launcher and all six sport menus, new-match setup, serving and player selectors, active/paused controls, score and set details, shared matches, finished and retired results, history/filter/pagination, statistics, phone transfers, Players and Settings. Native round and rectangular layouts include the small round display at 130% font. See the stage-by-stage table in [FLOW.md](FLOW.md).

Regression cases exercise the system Back dispatcher of the dialog and activity, the legacy Back key, swipe dismissal, stale callbacks, pending join cancellation, result-first ordering and removal confirmation. The room service test pairs two watches with one code and two referee devices. It removes one of each, rejects their later reads and writes, accepts a new watch on the original code and preserves the other referee’s ability to score. Legacy room and referee paths have separate coverage. A synthetic match in the German browser interface advanced from 0–0 to 1–0. Reload preserved its score and device identifier. A fresh referee invitation opened the scoring view without a manual reload. Native signature, alignment, package, compiled system Back opt-in and retained APKs are release checks. Physical OnePlus gesture, optical QR and multi-device acceptance are still open.

## Direct v0.19.0 · 2026-11-18

The release passed 339 core, 215 watch UI and 95 web/relay tests (649 total). The original signing certificate, Android package and SDK, alignment and all 22 previously published APK hashes were verified. Journal regression checks cover all six sports, invalid and incomplete scores, retirement, doubles identities, date changes and original tennis timing/tie-break detail. Native tests cover fresh and stale corrections, the shared match scope, unchanged live rallies, M5 persistence, cancellation, atomic application and Undo. A synthetic browser session staged a new tennis match (6–4, 7–5), corrected an existing first set from 6–3 to 6–4 and submitted both changes in one encrypted transfer. The form fit the 320 px and 393 px phone frames and 768 px portrait tablet frame without horizontal scrolling. The tablet showed the match details and score inputs side by side. Physical watch installation and optical QR scanning remain hardware checks.

## Direct v0.18.1 · 2026-11-18

The direct release passed all 335 core JUnit tests and 214 Robolectric watch UI tests. The final web and relay suite passed 91 tests, including Java-to-browser scoring parity, referee offline cache coverage, and a check that the website logo uses the native watch artwork. An additional 41 Play-source UI checks covered navigation, distribution and the period panel. APK signature, package, code 25, ZIP alignment, embedded language files, feed and SHA-256 were verified along with all 21 older direct APKs.

The managed browser exercised phone, foldable and tablet layouts from 320 to 1024 CSS pixels, plus a desktop broadcast. Tests included a long doubles team name, a staged roster edit across language changes, per-sport statistics, referee scoring and undo. With the preview server stopped, the referee recorded a point, reloaded it offline, completed two squash games and confirmed the final. A separate native host/follower integration run exercised referee handover, an interrupted upload and a restart, then verified independent final imports. Wear OS checks use native rendering and simulated watches. Physical screen readability, battery and radio behaviour require hardware.

## Direct v0.18.0 · 2026-11-18

The direct release passed 335 JUnit core tests, 206 Robolectric watch UI tests and 90 browser/relay tests (631 total). An additional 31 checks exercised the Play source set. The direct APK was checked for the original signer, package, minimum API 30, target API 34, code 24, aligned ZIP, embedded language resources, feed size and SHA-256. All 20 older APKs matched their original release records.

A synthetic end-to-end run connected the native host and a second native room client to the actual Worker running on local D1. A browser referee confirmed a 2–0 match without a connection. A lost upload response, client restart and reconnect yielded the same final on both watches. Both imports were explicit, deduplicated and reflected each player's selected side. The separate referee-rule suite compares 213 traces against the Java match engine.

On the browser preview, a staged roster name survived a language switch, and the results journal and per-player insights displayed the synthetic watch transfer. With the preview service stopped, the referee completed two squash games, confirmed the final, and reloaded the page offline with both game scores intact. Physical watch pairing, radio behaviour and power consumption still require a real-device trial.

## Play contact documentation — 2026-11-12

Record the owner-confirmed support and privacy contact in the Play drafts and release checklist, with account verification still pending. Verify documentation links/release identity, exact guide and draft parity with the sanitized export, and that only these five Markdown files change in the public source. Regenerate the source download. Runtime code, retained APKs, release feeds, signing identity and Play candidate configuration stay byte-for-byte; native/physical tests are not rerun for this documentation-only update. No Play Console change or policy approval is claimed.

The documentation checker passes for 12 guides and 73 local links, with exact export parity. All 299 public-source hashes/modes match the reviewed GitHub head before editing; the reviewed update changes only five Markdown files. The generated ZIP matches that export. The local frontend build cannot run because this restored checkout has no Vinext dependencies; source-download publication requires the supported remote build of the exact pushed source.

## Google Play preparation — 2026-11-12

Fresh `python3 scripts/verify_play.py` verification passes **331 core, 191 direct-distribution native UI, 207 Play-distribution native UI and 64 web/relay tests**. The Play total includes the 191 shared API-34 cases and eight distribution/state/visual scenarios run on both API 34 and API 35. They check retained saved/current scores and names/settings/session, no website updater creation/polling, guarded legacy update/setup entry points, Play Store navigation and contextual Back, the black scoreboard background and matching black splash theme. These are two distribution runs with shared cases, not a count of distinct tests or physical watch tests.

The preparation-only 0.17.0-play.1/code 23 AAB validates with bundletool and JAR signing. A generated universal test APK has the original signer/package, minimum API 30/target API 35 and aligned ZIP entries. It excludes installer permissions, PackageInstaller implementation and InstallReceiver and has no native libraries. The AAB's certificate is also compared with the original public fingerprint. All 20 retained APK sizes/hashes and public release metadata/report remain unchanged. Pinned official tool archives and installed critical files are checksum-verified. No new app signing key is generated.

Initial preparation failures were harness/tooling issues: the managed image supplied an incomplete JDK without Java release symbols, so a verified full JDK 17 was restored; browser/native vectors required the established `build/test-classes` path; and Maven AAPT2 names its badging field `minSdkVersion`. The final full command passes after those corrections and switching the pixel-rendering assertion to native graphics mode. Native dependency debug-local warnings are nonfatal; no dependency lock changes are made.

The original APK-to-Play Store upgrade, real watch behaviour, foreground-service review, privacy/contact completion, closed testing and Google approval remain pending. Detailed gates, test instructions and review drafts are in [PLAY_RELEASE.md](PLAY_RELEASE.md). Candidate artifacts stay outside public APK feeds; source publication does not launch Google Play distribution.

## Recorded release evidence

| Suite | v0.13 recorded passing checks | Coverage |
| --- | ---: | --- |
| Shared core / JUnit | 265 | PAR-11/deuce/BO3/BO5, Undo, persistence/migrations/recovery, timing, manual totals, retirement, counters/tombstones, people, filters/statistics, CSV, crypto and update/download policy. |
| Native UI / Robolectric API 34 | 100 | Real MainActivity/dialog/button callbacks, compiled AAPT resources, contextual Back/swipe wiring, styles/targets, session/window flags, manual controls and late transfer completion guards. |
| Browser/relay | 35 | 13 interchange/crypto, 12 transfer-state and 10 Miniflare D1/R2 relay checks; native/browser vectors, CSV and capability/isolation/expiry/storage behavior. |
| Total | 400 | Automated release evidence; not a physical Wear OS emulator/watch battery test. |

The public report contains automated test counts and release checks. The release builder verified APK identity, signatures, alignment and retained APK checksums. [Automated release report](public/test-results.txt)

## Checks without the private signing key

Documentation integrity and the independent phone-state suite require only Python 3 and Node.js >=22.13:

```sh
python3 scripts/check_docs.py
node --test web-test/transfer-state.test.mjs
```

With JUnit/Hamcrest prepared by `scripts/bootstrap_android.py`, the shared-core tests can run before any signing step:

```sh
python3 - <<'PY'
from pathlib import Path
import os, subprocess
root = Path.cwd()
folder = root / 'android/src/at/andrew/squashtap'
names = ('HeadToHead','ScorePalette','BackupArchive','MatchPresets','MatchReminders','PickleballGame','MatchFormat','ServiceOrder','ScoreState','TouchTargets','UpdatePolicy','VerifiedDownload','MatchState',
         'MatchResult','MatchStatistics','ManualMatchEntry','MatchBook','MatchDisplayPolicy',
         'DiagnosticTransfer','OpponentDirectory','ResultFilter','MatchCsv','TransferCrypto')
tests = sorted((root / 'android/test').rglob('*Test.java'))
classes = root / 'build/test-classes'
classes.mkdir(parents=True, exist_ok=True)
cp = os.pathsep.join(str(root / '.local/android-sdk' / p)
                     for p in ('junit.jar', 'hamcrest-core.jar'))
subprocess.run(['java','com.sun.tools.javac.Main','--release','8','-classpath',cp,
                '-d',str(classes),*[str(folder / (n + '.java')) for n in names],
                *map(str, tests)], check=True)
subprocess.run(['java','-cp',str(classes) + os.pathsep + cp,'org.junit.runner.JUnitCore',
                *['at.andrew.squashtap.' + p.stem for p in tests]], check=True)
PY
```

After core classes exist, install locked Node dependencies and run the complete web suite:

```sh
node --test web-test/interchange.test.mjs web-test/transfer-state.test.mjs web-test/relay.test.mjs web-test/multisport.test.mjs web-test/backup.test.mjs web-test/live.test.mjs
```

Native/browser interchange cases execute Java fixtures; the full command requires the compiled core tests. Relay cases require Miniflare from the project's locked Wrangler dependency. Do not silently skip missing prerequisites and claim all 56 ran.

## Full native release checks

Follow [DEPLOYMENT.md](DEPLOYMENT.md) for SDK, locked runtime/UI dependencies, original signing key and verified retained APKs. The standard builder executes core/web tests, compiles real AAPT resources and runs native UI tests before D8/signing. UI tests can also be repeated once those resources/generated classes exist:

```sh
python3 scripts/test_ui.py --version 0.16.4
```

Robolectric executes API 34 and uses its configured API 35 framework for resource parsing. Test tooling stays under ignored `.local/`; it is not bundled in the APK. A fresh export does not contain the maintainer's signing key, SDK or prior unsigned build, so the complete release pipeline is not a key-free out-of-box build.

Before distributing any new APK, verify original certificate/package/version/SDK/watch metadata, alignment, download size/SHA-256 and all retained APK hashes. Inspect the updated update feed and report. B1/B2/B3 migration fixtures, manual/live mixtures, retirement, Undo, deletion and optional-name assignment must remain covered.

## Documentation/source synchronization checks

`check_docs.py` requires the complete guide set, validates local Markdown links, verifies current release identifiers and can compare every current guide with an exported copy:

```sh
python3 scripts/package_source.py --github-dir /absolute/path/to/empty-public-source
python3 scripts/check_docs.py --compare /absolute/path/to/empty-public-source
```

Verify public export paths, sanitized hosting/signing metadata and absence of credentials, private artifact references, real user exports, generated APKs and Git/build/cache directories. Verify runtime source bytes and existing release artifacts are unchanged for docs-only work. After publishing, compare the exact GitHub tree/blob hashes and check the internal pushed revision/deployment status. This is source verification, not new native/physical acceptance.

## Physical OnePlus acceptance

- Scoring/deuce/Undo/BO3/BO5, NEXT and completed result storage, including optional opponents and retained history across updates.
- Real swipe recognition, contextual Back, round-screen readability, 48dp target comfort, wheels and manually entered sets/past matches.
- No silent name reassignment after phone catalog edits; correct filtered-page/scroll return and confirmed single/bulk deletion.
- Retirement winner versus actual sets/points, Undo retirement and resumed play; missing/manual/overnight times shown honestly.
- Optical QR scan, browser file picking/download/sharing, explicit receive/preview/apply/cancel, schema/conflict/expiry behavior and updater installation.
- Active-match availability/ambient transitions and idle sleep after Pause/completion/task dismissal. Measure battery on the actual device; event snapshots alone do not attribute energy to this app.

Record physical acceptance separately for each app and firmware version.

## Documentation/publication verification — 2026-11-09

The GitHub import ran all 12 dependency-free phone-state checks, reviewed public-source metadata and verified 221 uploaded blob hashes against the prepared source. This documentation refresh passed checks for all 10 guides and 51 local links, exact guide/export parity, a complete 224-file sanitized source ZIP, all 12 retained APK hashes and all 12 phone-state cases. Application/runtime source, release metadata and historical device reports were verified unchanged. Export guards reject existing/checkout-local destinations, and repeated packaging is deterministic. The local frontend build could not run because its Vinext dependency cache is absent; Site publication therefore requires the supported remote build of the verified pushed source. The historical 400-case native release was not rerun and no physical watch/battery acceptance is claimed. The app remains v0.13.0/code 14.

## Multisport release verification — 2026-11-10

The historical v0.14.0/code 15 release suite contained 294 core checks, 113 native UI checks and 43 web/crypto/relay checks (450 total). New tests cover five formats, old/new badminton and padel presets, nested game/set and deciding tie-break Undo, seven-game table tennis, service rotation including the deciding-game receiving switch, B4/B5/O1/O2 compatibility, team roles, derived badges after deletion/reopening, partial tennis retirement scores and native/browser CSV-3 parity.

Native Canvas renders inspect all five scoreboards, the sport selector and player badges on a round 233dp viewport. The phone preview uses synthetic data and checks separate sport history, scoped statistics, unknown point totals and shared player sport badges. Native UI tests preserve timing, manual entry, Back/swipe, session/power and transfer guards. These remain automated/desktop checks: installation, optical QR scanning, physical OnePlus touch/ambient behavior and battery acceptance require the user's watch. No new physical-device report is added.

Build using the documented Java 17 toolchain. The environment's initial Java 21 compiler passed model/UI checks but generated an anonymous-class form that the pinned Android 34 D8 could not process. The official package uses a fresh Java 17 build and the original signer; no Android dependency lock or identity check is weakened.

## Navigation release verification — 2026-11-10

v0.15.0/code 16 passes **299 core + 130 native UI + 43 web/relay checks = 472** using the documented Java 17 release builder. The added checks cover discard without a result/reference, preservation of shared names/history/counters, all sport formats, finished-match protection, active/paused/prepared sport locks across restart and session removal, stale selection/create/discard callbacks, selected rule/mode/decider lists, picker cancellation/swipe and shared Players/Settings returns.

Native Canvas inspection covers the five sport scoreboards, coloured sport menu, shared player badges, setup, scoring list, current controls, discard confirmation and locked sport selector at a round 233dp viewport. Selection options precede help text, confirmations omit the Scoreboard shortcut, and setup/options/settings/serving preserve scroll on picker return. The full builder also checks the original certificate/package/API/watch metadata, ZIP alignment and all retained release hashes. A local website build passes. Physical OnePlus installation, touch/swipe, ambient behavior and battery acceptance remain separate; no new device report is claimed.

## Serving and landing release — 2026-11-10

v0.15.1/code 17 passes 299 core + 135 native UI + 43 web/relay checks = 477. Five additional native rendering regressions cover empty/long names at 180/200/233/260dp equivalents, all four doubles service slots, unknown/completed state, side changes with Undo and ambient service text. Native Canvas previews show the actual synthetic app views; they do not establish physical-device acceptance. Original signing identity, metadata/alignment and all 15 retained APK hashes are verified. The website refresh is checked separately for preview switching, links, images and responsive layout.

Landing-page browser QA verified five radio/CSS previews and keyboard arrow selection, all eight PNGs loaded, installation anchors and retirement/discard help. Desktop width 1363px and narrow CSS viewports 454px/340px have no horizontal overflow. Narrow checks use browser zoom/reflow, not a physical phone.

## Keep Score verification — 2026-11-11

v0.16.0/code 18 uses the Java 17 release pipeline. The suite is 325 core + 170 native UI + 56 web/relay cases (551 total). Added coverage includes traditional pickleball non-point rallies/server two/courts, singles/doubles and 2025/2026 finishing differences, all preset/CSV/book combinations, backup validation/checksum/Undo/presets/name/settings, envelope-version binding and native↔browser backup interoperability, reminders and high-contrast palette checks. Native UI covers own name, favourite/rematch behavior, backup cancel/atomic apply/stale-setting rejection/recovery access, live coalescing/offline reconnect/stale-session guards, tile/complication data and tap actions, colour list/cancel/ambient and system brightness delegation.

API-34 native Canvas renders cover six sport scoreboards and nine profiles: round 192/216/233/240dp, square 180/240dp, rectangular 201×238dp, and round 192/240dp with 130% system text. Scoreboard, current menu, menu bottom and Players are rendered for each; long player names retain an independent serving cue. Three palette renders inspect Classic/Neon Lime/Sunlight. These are actual native view renders with synthetic data, not installed watch screenshots.

The live API suite checks audience read-only roles, encrypted content, no listing/CORS/cache, ordered/parallel revisions, expiry/revocation, field/body bounds and hashed-IP rate limits. Browser QA uses only local synthetic fixtures, separately from production sessions. Physical OnePlus sunlight/brightness/reflection, vibration feel, tile/complication system rendering, touch/swipe/ambient, optical QR, phone file sharing and watch-network reconnect/battery acceptance remain to be performed.

The audience page adapts to portrait phones and short landscape screens. Portrait keeps two large aligned cards; landscape places match details and controls alongside them. Full team names wrap, serving has its own badge, and viewers independently choose Classic/Neon Lime/Sunlight. Browser QA covers actual 393×852 and 852×393 CSS viewports with synthetic doubles names, aligned scores, all controls reachable and no horizontal overflow. These are browser layout checks, not physical phone acceptance.

## Navigation and live corrections — v0.16.1, 2026-11-11

The patch suite includes 325 core + 185 native UI + 58 web/relay cases (568). New native checks cover persistent Settings ticks, selected-option taps, contextual Back/swipe, auto QR readiness/failure/background/late response behavior, bounded QR retention, discard confirmation versus cancellation, anonymous terminal payloads, offline reconnect and starting another broadcast. Web checks reject names/scores in discard notices and verify replacement ciphertext with audience read-only access. Old release evidence remains historical. Physical watch and live-network acceptance remain pending.

## Shared menu branding — v0.16.2, 2026-11-11

The full release suite passes 325 core + 185 native UI + 58 web/relay cases (568). The existing shared-navigation regression checks Keep Score on the sport selector, Players, Settings and a nested settings selector, absence of ALL SPORTS identity text, and return to the sport selector. Existing sport-context tests retain the actual sport name/icon/accent. Native Canvas renders cover updated shared headers and sport menus. Original signer/package/SDK/alignment, immutable retained APK hashes, documentation/export parity and a matching local website build are verified. Physical watch acceptance remains pending.

## Audience history and final results — v0.16.3, 2026-11-11

331 core + 190 native UI + 64 web/relay checks pass (585). Added coverage includes stable/archived/renamed identities, exact doubles teams with swapped opposing roles, unknown identity exclusion, backfilled result dates, current/deleted result exclusion, retirement winners, native summary privacy, stable completion metadata, Undo and queued final retries after rematch/task dismissal. API tests cover fixed ten-minute completion deadlines, the live cutoff, delayed offline completion, legacy rows, invalid markers, read-only roles and revision ordering. The alphabetical selector and browser/native fixture tests verify all six sports without positional sport assumptions.

Native renders inspect the alphabetical selector and badges. Browser preview verifies portrait 393×852 and landscape 852×393 frames, aligned current/final scores, long doubles names, head-to-head/last meeting, winner/score breakdown, remaining availability and labelled share/copy icons without horizontal overflow. Browser-driven transition controls could not be verified because the test iframe hit the browser URL policy; the API/native transition regressions pass. Physical OnePlus acceptance remains pending. Original signer/package/SDK/alignment, all retained hashes, documentation/export parity and the local site build are checked separately.

## Result filter reset — v0.16.4, 2026-11-11

331 core + 191 native UI + 64 web/relay checks pass (586). The native regression combines mode, opponent and date filters, resets from page two, checks page one/top despite an earlier remembered scroll, retains Tennis, and verifies byte-identical match/name books and the active session. It also checks the first filter action and recovery from an empty result list. Browser QA applies Doubles, a named player and both dates, then verifies All modes/All players/empty dates, the same Tennis scope, restored results and the success message. Documentation/export parity, original signer/package/SDK/alignment, all retained APK hashes and the website build are verified. No new physical-watch acceptance is claimed.

## Website explanation audit — 2026-11-11

The live landing page/update feed report v0.16.4/code 22; APK, source ZIP and checksum links return HTTP 200. The audit identified missing reset instructions and an outdated match-only/eight-hour privacy sentence. Updated feature/FAQ/privacy copy now matches the existing implementation. Documentation and sanitized-export parity, referenced local assets, current source/website build and unchanged release metadata/20 APK hashes are checked. This is a website-copy update: the recorded 586 native/web release checks and physical-device evidence remain unchanged and are not claimed as a fresh native rerun.

## Dedicated live streaming feature section — 2026-11-11

Browser QA inspects the new setup steps and illustrative scoreboard in 393×852 and 852×393 frames. A 320×852 frame checks the compact navigation and score cards; all three page widths have matching client/scroll widths without horizontal overflow. The two example score cards align and remain readable, with the sample clearly labelled. The development-only layout fixture uses the public landing HTML at `/index.html`; a cached service worker from an unrelated local preview served stale content at `/`, so that cached root was not used as feature evidence.

Validate unique section/preview IDs, navigation/hero anchor targets, all referenced local files, matching HTML/framework descriptions, documentation/export parity, production fixture exclusion and the website build. Recheck all 20 retained APK hashes/sizes and byte-identical release metadata. This update changes website presentation and documentation only; the v0.16.4 release's recorded 586 checks are not a fresh native rerun, and physical-watch acceptance remains unchanged.
