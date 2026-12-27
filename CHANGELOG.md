# Releases

## 0.23.26 (76) · Play candidate 0.23.26-play.1 (77)

- One audience-live Start action with independent default-off switches for relative intensity and match charts. The same switches allow consent changes during the link; numeric charts remain explicitly confirmed and no private preferences are inherited.
- The original player’s watch can retain and publish its own measured vitals during external-referee scoring when explicitly authorized; followers cannot share another match’s vitals.
- Separate signed distribution builds use their existing package identities and signing keys. No Play track submission.

## 0.23.25 (74) · Play candidate 0.23.25-play.1 (75)

- Compact phone journal and live audience menus, grouped 48dp touch controls and concise scope/expiration text.
- Private journal remembers two local, default-off switches: include vitals and minute charts. Every new link still requires an explicit Create phone link tap. Turning vitals off clears charts; an existing link retains its original scope.
- Public live chart consent remains separate and per match, with visible revoke/stop controls and no inheritance from private choices.
- Correct landing page APK link/version for the current direct release. Both source ZIP addresses redirect to the version-specific public GitHub source snapshot; all existing APKs including the pilot remain untouched.
- Compact contextual web help and approximate point replay synchronized with available minute-level vitals; missing rates remain explicitly identified and unmeasured.

## Web journal · 2026-12-22 · Expanded opponent cards

- Expanded opponent and partner records use an understated tinted, rounded panel. Timing labels and values stack on narrow phones to prevent overlap; the three balance rings and collapsed rows are unchanged. Web-only refinement; no APK or Play update.

## 0.23.24 · Direct candidate code 72 · Play candidate 73

- Optional selected, finished-match minute charts in the one-hour private journal; summaries alone remain the existing option. Up to 12 bounded charts; raw measurements stay on the watch.
- Separately authorize the current public spectator link to show the watch wearer’s measured charts, only from opt-in. Default off, revoke with the watch, and enforce active chart expiry server-side after at most three minutes without new measured readings. No consent is inherited into a new match or link.
- Pulse, steps/min, estimated metres/min and estimated kcal/min, with measured gaps, known set ends and a readable values table. The scoreboard remains above charts on phones. Older ambiguous step sources and unsupported interval-only rates are not fabricated; genuine summary totals remain.
- Same shared sources for the direct and Play candidate. No Play track submission.

## 0.23.23 · Direct APK code 70 · Play candidate 71

- A dedicated REC badge keeps the active vital recording visible at double-digit scores, game/match ball and in ambient. PAUSE distinguishes a real recording break; no recording is claimed when it is off.
- The scoreboard shows the latest two completed games when readable; tap the score menu for the completed-score strip and full set/game list. Scoring touch targets, sensor capture timing, history and privacy are unchanged.
- Shared-source Play candidate 0.23.23-play.1 (71) uses the existing Play package and upload identity. No Play track submission.

## Landing page · Example scoreboard

- Briefly highlight only the point total that changed in each example rally. Replay, reduced motion and offscreen behavior are unchanged. No watch or real-match changes.

## Website analytics · pending

- The private owner dashboard shows public landing traffic and counts newly accepted website transfers without reading their content. Views of private links, polling and Wear OS app opens are not counted. Google Play metrics are not included. The landing report includes an estimated device breakdown for newly measured views. The dashboard now uses Keep Score’s dark navy, scoreboard blue and sport colours. It also distinguishes zero synced accounts from the number of currently valid temporary phone links. The owner dashboard shows daily landing visits and accepted transfers in bar charts with an exact-values table. The seven-day view uses daily bars; longer windows use seven-day groups. First successful phone-link opens are separately counted once per link, and the live account/link snapshot appears below the charts.

## Web journal · 2026-12-16 · Activity, results and players

- Activity gives each of the four rolling weeks an aligned date, proportional bar and count; the current week is highlighted.
- History keeps match details and scores aligned across win and loss rows, and Saved players groups its filters and roster into a single card.

## 0.23.22 · Direct APK code 68 · Play-source candidate 69

- Post-match vitals: compact totals and comparable average heart rate by set. Missing or sparse pulse values are not ranked.
- Movement charts show steps/min and estimated metres/min from each metric’s capture timestamps. Older recordings without exact times retain cumulative charts. Score-confirmed set ends are shown when recorded; pauses and missing intervals are not filled.
- Existing local recordings remain readable. Phone journal, public audience sharing, permissions and scoring are unchanged.
- Play 0.23.22-play.1 (69) is a source candidate only. No Play track changes.

## v0.23.20 · direct APK code 64 · Play candidate 0.23.20-play.1 / code 65

- **Watch → Settings → Vitals:** Optional match recording for heart rate, steps, estimated distance and energy where the watch supplies the data. A prepared match can opt out before its first start without changing the general setting. Recording pauses during breaks and ends when play is finished or cancelled.
- See timelines and period summaries in Results, and a personal reference in Players → Me. Relative intensity uses only sufficiently complete, comparable recordings; unavailable values are not estimated from other sensors.
- **Phone journal → Statistics → Vitals:** When separately authorized on the watch, selected match summaries appear in the existing journal. Raw measurement traces remain local. The audience can optionally see a short-lived personal effort level, never numerical readings; that choice defaults off for each stream.
- Landing page and privacy policy explain how vitals work and what is shared. Pilot storage is separate and is not copied into the regular edition.

## Web journal · 2026-12-09 · Recent activity and matchups

- Results adds a match-volume panel for the last four rolling weeks that follows the current result filters.
- Players adds a 30-day breakdown of the most-played named opponents across sports, with meetings, wins, losses and win rate. Strongest and toughest recent matchups require at least three meetings; tapping an opponent opens the matching Results history.
- The public landing page shows mobile previews of the three journal screens using fictional match data.

## Web journal · 2026-12-09 · Compare Statistics periods

- Compare this month, recent calendar months, previous full months, or all time with two independent selectors. Win/loss counts, actual dates and arrows show the percentage-point difference without treating overlapping periods as independent.
- Narrow-screen headings stay consistent across tabs in each supported language.

## Web journal · 2026-12-09 · Consistent headers and a distinct Results banner

- Results, Statistics, Players, and the Files pages use the same title, expiry and tab layout.
- Results highlights the latest result matching the active filters, with the match score, outcome and a direct link that preserves those filters. Statistics retains aggregate win rate, form and average match duration.

## Web journal · 2026-12-09 · Compare all games and close games

- Compare win rates and won/lost counts for all completed squash games and the two-point subset. The overall record labels game and set counts as wins and losses rather than for and against.

## Web journal · 2026-12-09 · Results, Players and deeper squash analysis

- Results and Players get their own visual overview banners. The Results and Statistics banners show average match duration from usable recorded timestamps.
- Close squash games now break down wins and losses and link only the relevant scores to their matches. Best-of-five squash matches show how many finished in three, four or five games.
- Watch, Play, match data, private transfer and audience view remain unchanged.

## Web journal · 2026-12-09 · dashboard-first Statistics

- Lead with a large win-rate ring, win/loss counts, and chronological form strips with clearly labeled comparison windows.
- Put sport, mode, period, and event into one Filters panel; keep one compact jump selector for the detailed breakdowns.
- No changes to the APK, data, relay contracts, or audience view.

## Web journal · 2026-12-09 · visual Statistics overview

- Each Statistics section starts with a compact result and can be expanded. The shortcut bar links to every section shown for the current filters.
- Compare win rates and event records with bars. Close squash games show their share, with readable score tiles grouped by match instead of a wide grid.
- No changes to the watch APK, match calculations, private transfer data, or audience view.

## v0.23.19 · 2026-12-09 · direct APK code 62

- Quick stats in Results and player profiles use read-only 0–100% bars for the match, game, set and point shares. The counts stay visible; arrows show which side has the higher count, not a trend. Missing point scores do not turn into zeroes.
- Average match duration remains a separate value, with coverage shown when some matches have no usable timing. The web journal and audience broadcast are unchanged.

## v0.23.18 · 2026-12-09 · direct APK code 60

- Watch Results and player profiles add completed games and sets, known points, and average recorded duration to the match record. Missing data is not counted as zero.
- The private Phone Link journal adds Form (last 10 vs. preceding 10), Opponent Lab, event comparisons, close squash games, and responsive doubles combinations.
- Open a saved result to replay real recorded rallies when available. Older or manually entered results without point history do not offer replay. The live audience never receives this private replay data.

## Phone journal action styling · 2026-12-09

- Unified primary, secondary and destructive buttons across the phone journal. Added consistent outline icons with visible labels for common actions.

## Phone journal result cards · 2026-12-09

- Made the match score and game breakdown easier to scan on phones. Editing actions share one style; timing and sharing sit behind a details control.

## Phone journal QR startup · 2026-12-09

- Fixed a statistics rendering error that displayed a transfer failure after a successful QR scan.

## v0.23.17 · 2026-12-09 · direct APK code 58

- Results shows matches played, wins, losses and win rate for the current filters. A player profile shows the head-to-head record against that player. More detailed statistics stay in the phone journal.

## v0.23.16 · 2026-12-09 · direct APK code 55

- Save the actual rally order in new watch results, respecting Undo. Old and manually entered results do not get invented points.
- Optionally choose or create an event while starting a match on the watch.
- First released on the sideload channel for testing. Google Play remains unchanged; web replay is not included.

## Phone journal result editing · 2026-12-09

- Select a saved player or add a new name directly when editing a singles or doubles result. Edits still require confirmation on the watch.
- See Won and Lost at the top of each result card, with distinct text and symbols.

## Phone journal player sorting · 2026-12-06

- Sort saved players by head-to-head win rate or matches played in either direction. Sorting by match count displays totals that include doubles partners and opponents.

## Phone journal statistics layout · 2026-12-01

- Show the Matches, Games and Points rings side by side on phones, including in sport-specific head-to-head comparisons.
- Expand the win–loss bar in a player's head-to-head view and show the total matches, wins, losses and win rate above it.

## Phone journal scorecards · 2026-12-01

- Download a head-to-head PNG from an opponent’s record in Statistics or Players. The card includes wins, losses, win rate, the recent trend and up to six months with meetings.
- Statistics cards follow the current sport, mode, period and event filters. Players cards cover the history against that opponent across sports in the open journal.

## v0.23.15 · 2026-12-01 · direct APK code 54

- Centre the five Home tiles and greeting on round watches. Give the scoreboard header more room inside the curve.
- See wins and losses beside each player. Open a player for a display-shaped balance border, the latest three results and the full match history.
- View circular charts for matches, sets or games, and points in the phone journal. Open a head-to-head record for the recent change in win rate and a month-by-month breakdown.

## Phone journal timing · 2026-11-27

- Omit unusually long elapsed times from the squash total, averages and monthly time charts. Count these matches in the results and win rate.
- Show duration on collapsed result cards and label outliers on both the journal card and the exported image.

## v0.23.14 · 2026-11-27 · direct APK code 53

- Review phone imports by change type and count on the watch. Open an individual result or note to compare old and new values, and page through larger batches before applying.

## Phone journal · 2026-11-27

- Filter statistics by event and the last 30 days.
- Switch the monthly chart between match totals, outcomes and measured time. See total squash playing time and the number of timed squash matches in the open journal.
- Give match notes their own area on the result card, with a prominent note action and distinct controls for discarding a staged edit.

## v0.23.13 · 2026-11-27 · direct APK code 52

- Private phone journal links last one hour from creation.
- Choose existing events or add a new event. Filter results by event or sort events A–Z on the watch and in the phone journal.
- The update migrates match notes and events and removes previous club and team labels from match notes.

## v0.23.12 · 2026-11-27 · direct APK code 51

- Add optional personal notes, opposing club or team, and one event or league to the current match or a saved result.
- Edit notes for saved matches in the private phone journal and confirm the changes on the watch. Full backups carry the notes.

## v0.23.11 · 2026-11-27 · direct APK code 50

- Home greets the watch owner by first name above the tiles.
- Match presets explain which settings can be saved and loaded for future matches.

## v0.23.10 · 2026-11-27 · direct APK code 49

- Secondary watch menu buttons that had no surface now use the subtle dark fill. This includes submenu links, direct actions and unselected options. Chevrons lead into submenus and ticks mark the selected options.

## v0.23.9 · 2026-11-27 · direct APK code 48

- Cancel match and Save retirement result use a subtle dark fill and a chevron. Buttons that open match-ending or deletion choices share the style. Back keeps its outline, and the final discard or deletion uses red.

## v0.23.8 · 2026-11-27 · direct APK code 47

- Section headings share the colour of the open menu and use larger text.
- Search, the Last 30 days filter and sorting sit in one group above Saved players. Saved names have their own tinted rows. Manage names includes the watch owner's name.

## v0.23.7 · 2026-11-27 · direct APK code 46

- Home keeps its coloured tiles, and sport selection keeps its coloured rows and icons. Menu colours identify the titles.
- A filled neutral button highlights the primary action. Arrows mark submenus, and Back and Cancel use a neutral outline. Red marks the action that deletes an entry or discards work.

## v0.23.6 · 2026-11-27 · direct APK code 45

- New match shows the selected sport in the menu path, for example Home › Squash › New match. During play, Players & options groups the player selection and match options. Referee invitations return to the sharing path after setup.
- App updates shows a horizontal percentage bar during the download and a round spinner while checking, verifying or handing the update to the installer.

## v0.23.5 · 2026-11-27 · direct APK code 44

- Tap the watch menu title to show or hide the current path. The depth bars are gone.
- Home tiles, Settings and the result Filter and Options controls have more room at the edges of round displays. Controls stack when the labels need more width.

## v0.23.4 · 2026-11-27 · direct APK code 43

- QR screens show the code and its instructions without the menu depth indicator.
- Sharing keeps its familiar entry button and uses a softer accent inside its menus. Share with watches groups the invitation QR, manual code and supported NFC pairing on one page. Connected devices opens separately. Audience and phone referee access remain in Live sharing & referee.
- After discarding a match, Back and swipe take you from its sport menu through sport selection to the Home tiles, including when a phone referee scored the match.

## Website · 2026-11-26

- The optional support section in the footer offers Buy Me a Coffee and PayPal. Each has a direct link and a QR code for visitors who prefer to scan with a phone.
- The imprint lists Andrew Lindley’s city, Vienna, Austria, in all four website languages. The watch’s existing contact QR opens the updated page.
- The public source archive and GitHub mirror include an automated test summary. Personal device-test records are kept internally.

## v0.23.3 · 2026-11-26 · direct APK code 42

- Settings → About me introduces Andrew Lindley. The contact QR opens the public imprint in the selected watch language without sharing any match data.
- The website shows match setup, scoring and history with watch screenshots. It includes publisher details, a contact reveal, search metadata, a sitemap and a social preview.

## v0.23.2 · 2026-11-26 · direct APK code 41

- Home displays the Keep Score logo and name above the quick actions. The Wear OS Tile shows the same artwork and opens Home when idle.
- Every main menu destination has a distinct colour. Shortcuts use the destination colour wherever they appear. Headings and horizontal depth bars carry it into submenus. Results, Statistics and Players use matching accents in the phone journal.

## v0.23.1 · 2026-11-26 · direct APK code 40

- Home tiles open New match, Results, Players, Sports and Settings when idle. A saved finished match can be marked as done and closes after three hours without interaction. A prepared or running match opens its scoreboard. A paused match opens Resume.
- Last 30 days filters the watch and phone player lists using completed matches in any sport, including doubles partners. It combines with name search and each sort order.
- Results opens on the newest matching scorecard with the outcome, opponent or teams, and date. Filters and Options follow the first card. Add past match leads Options and is directly available when the sport’s history is empty.
- Each menu level adds a horizontal bar beside the badge. Tap the heading for the full route. Screen readers announce the exact level.

## v0.23.0 · 2026-11-26 · direct APK code 39

- Type part of a name in any watch player list. Sort A–Z, Z–A or by most recent match activity. Partners and both opponents count in doubles. The phone player directory includes the same three orders.
- After a saved finish, the final score and a green New match button appear above Quick rematch. The sport selector and sport menu also lead with a new match when idle. A prepared, playing or paused match retains its own primary action.
- Watch menus show the page title and current depth. Tap the heading for the path from your entry point. Explore the [watch menu map](public/watch-menus.html) in English or German.

## v0.22.1 · 2026-11-22 · direct APK code 38

- Spoken calls in all six sports use first names. Both members of a named doubles team are called by first name. Players with identical first names can be distinguished by their player number.
- Tennis and padel distinguish the game winner from the side leading the set. Calls mark a level set, the start of the tie-break at 6–6, and the leading player or pair during the tie-break. Padel identifies Golden Point and Star Point according to the chosen rules.
- Squash calls game ball, match ball and the two-point margin at 10–10. Badminton calls service changes and game and match points for both scoring presets. Table tennis announces the next server’s points first during play and the winner’s points first at the end of a game.
- Traditional pickleball distinguishes a side out from a handover to the second server. In a one-game match the final call gives the winning score and winner. All six sports support the four watch languages and corrections.

## v0.22.0 · 2026-11-22 · direct APK code 37

- Added optional spoken scores below Vibrations in watch Settings. An installed voice calls the live score, Undo corrections and game or match wins in English, German, French or Spanish.
- Tennis and padel use their game, advantage and tie-break scores. Traditional doubles pickleball includes the server number. A watch following a referee calls the latest score it receives while its scoreboard is open.

## v0.21.6 · 2026-11-19 · direct APK code 36

- When a referee scores on a phone, **Cancel match** is the first action in the host watch’s **Match menu** and **Live sharing & referee**. Choose **Discard match** to end play for everyone without saving a result, or **Keep playing** to return.

## v0.21.5 · 2026-11-19 · direct APK code 35

- Tapping **Download & update** opens the progress bar at the top of the watch display. It shows the percentage of the APK received, then switches to an animated indicator while Keep Score verifies the package and opens the Android installer.
- The small diagnostic QR gives the latest NFC sharing entry priority over routine pause, stop and resume events. The QR still fits the same size limit.

## v0.21.4 · 2026-11-19 · direct APK code 34

- Tapping **Download & update** scrolls the watch back to the current download and installation status.
- The last NFC sharing event records how long the offer was active and whether it timed out, the app paused, or the sharing page closed.
- The website illustrates how to award a point as referee and how to share a page by scanning the watch.

## v0.21.3 · 2026-11-19 · direct APK code 33

- The diagnostic QR takes up more of the watch display and carries only the most recent events that fit. The watch automatically discards events beyond the newest twelve.
- Copy details in Diagnostics includes the system report and the recorded crash stack.

## v0.21.2 · 2026-11-19 · direct APK code 32

- The watch now accepts the older NFC reader request that Android can try when its first attempt to open the shared link fails. Both formats serve the same page or watch invitation.
- If the watch is still waiting after a minute, it shows whether it received any NFC request. Settings → Diagnostics records the command count and the last stage reached.

## v0.21.1 · 2026-11-19 · direct APK code 31

- Android can discover the watch’s NFC link service as soon as the app is installed. Opening the share page supplies the complete link before the watch asks Android to route a tap.
- The watch shows when a reader connects and when it has read the complete link or invitation. If an attempt times out, the watch distinguishes an interrupted read from one that never reached Keep Score.

## v0.21.0 · 2026-11-18 · direct APK code 30

- Pair compatible watches by tapping them together to follow the same match. The host can invite watches while scoring or while a referee scores.
- Hand an audience, referee or journal page to an NFC-capable phone directly from the watch. QR and manual watch codes are also available.
- The browser marks each completed game or set with a green check. Result entry updates while typing. Downloadable PNG cards show the teams, final score and winners of each completed game or set, including a partial-period label after retirement.

## v0.20.2 · 2026-11-18 · direct APK code 29

- Players is directly accessible on the sports screen and in every sport menu. Select an opponent or doubles team in Current match.
- Current match groups the score, match setup, sharing and end-of-match actions. Finished matches offer the result, summary, available sharing and next match.
- Watch menus share page headings, row spacing, text fields and selection marks. Results uses full-width actions. QR pages provide a native Back button and support the system Back gesture.

## v0.20.1 · 2026-11-18 · direct APK code 28

- Watch language has one home in Settings. A shared scoreboard opens a match menu for set scores, saving, sharing and app settings.
- Sport menus, saved results, players, doubles teams and invitations have task-specific headings. Device lists group player watches and referees.
- Live scorecards use the available display width and reserve separate space for names, points and the serving badge. Lower buttons fit the round edge and keep 48 dp touch targets.

## v0.20.0 · 2026-11-18 · direct APK code 27

- Choose a sport first on the launcher. Live sharing & referee sits below all six sports. The watch Back gesture and button return one level, including during pairing.
- Couple every player watch with the same code. The host can identify each player watch or referee browser by its short ID, check its last contact and remove it individually.
- Finished matches prioritise the saved result, a new match and the result card. Match setup, score entry and discard actions are available in their corresponding phases.

## v0.19.0 · 2026-11-18 · direct APK code 26

- Add results in the phone or tablet journal for all six sports, including doubles, deciding tie-breaks and retirements.
- Open a saved match to correct players, scores or a date-only entry. Review and confirm the batch on the watch. Concurrent changes prompt a fresh transfer.
- A correction updates the existing match and its statistics. The latest finished scoreboard keeps the actual rallies for unchanged games. Undo of a corrected retirement can restore the original live score.

## v0.18.1 · 2026-11-18 · direct APK code 25

- Open Live sharing & referee from the sports launcher, a sport menu or an active match. Share an audience link, invite a phone referee, or pair additional watches with a short code. A new host selects the sport and confirms the match before sharing.
- Read the current period and match tally above the points on the watch. Match details lists completed and current scores with the most recent first. The same layout supports referee-host and spectator watches, ambient mode and large text.
- The website uses the original Keep Score launcher artwork. The audience broadcast, referee console, results journal and roster adapt to phones in either orientation and to wider tablet screens.

## v0.18.0 · 2026-11-18 · direct APK code 24

- Hand over scoring to a phone referee by private QR. An offline rally, correction or confirmed finish is stored locally and uploaded on reconnect. Both the host watch and other watches follow read-only and can save the confirmed result independently.
- Pair spectator watches with a ten-character code. Handing an already shared match to a referee keeps existing readers connected. Follower imports use the selected player's side, position and retirement outcome.
- Browse phone results across sports and filter by player, role, mode, date or outcome. Explore form, streaks, deciding sets, time played and separate partner and opponent records. Redesigned roster editing keeps drafts across language changes.
- Add automatic language detection and a persistent override for English, German, French and Spanish on the watch and throughout the web interfaces.

## Play contact confirmation — 2026-11-12 (public watch v0.16.4 unchanged)

- Record the owner-confirmed support and privacy contact in the Play drafts and release checklist. Account registration is user-reported; account verification remains pending.
- Keep publisher identity, provider/request-handling review, policy publication, signing enrollment, testing and Google approval as outstanding gates. This documentation update does not change Play Console settings or submit a release.

## Google Play preparation — 2026-11-12 (public watch v0.16.4 unchanged)

- Add a separate API-35 AAB candidate, 0.17.0-play.1/code 23, using the original package/signer and locked official build tools. Preserve all published APK/feed bytes.
- Use Play-managed update navigation and exclude the APK installer permissions, receiver and implementation from the Play package. Retain direct distribution separately.
- Add Play-only black launch/scoreboard backgrounds, matching splash icon, native distribution/state tests, both-channel verification, store/privacy drafts and an explicit launch/test checklist. Account setup, final privacy publication, upload-key enrollment, physical upgrade acceptance, closed testing and Store review remain pending.

## Live streaming feature section — 2026-11-11 (watch v0.16.4 unchanged)

- Give live result streaming a dedicated landing-page section with navigation/hero links, watch-to-QR-to-share setup, an illustrative audience scoreboard, previous-meeting details and ten-minute final results. Explain connection and link-access requirements alongside the feature.
- Add responsive portrait/landscape QA frames, check mobile layout and links, and refresh documentation/source artifacts. This website-only update preserves the watch release and retained APK bytes.

## Website explanations — 2026-11-11 (watch v0.16.4 unchanged)

- Add result-filter reset and live-sharing instructions to the landing page. Align privacy wording with encrypted head-to-head/last-meeting summaries, the live window and ten-minute final results. Keep the current v0.16.4 download and all release bytes.
- Validate documentation/export parity, landing-page links and a fresh website build; native release checks are not rerun for this copy-only change.

## 0.16.4 — 2026-11-11

- Make Reset all filters the first watch filter action and show a direct reset row in filtered/empty Results. Clear player/date/mode, retain the sport and return to page one/top despite remembered scrolling.
- Fix phone reset to clear Singles/Doubles as well as player/dates and refresh scoped statistics without discarding staged edits. Use the same Reset all filters label.
- Verify 331 core + 191 native UI + 64 web/relay cases (586), combined native filters/pagination/scroll and storage/session preservation, browser reset behavior, original signing/metadata/alignment and retained APK hashes. Refresh current guides and source/download artifacts.

## 0.16.3 — 2026-11-11

- Sort sport choices and badges alphabetically on watch and phone. Preserve selected/current sport IDs and unfinished-match locks.
- Share previous head-to-head and the latest meeting date/result for the same saved opponent or complete doubles teams in this sport/mode. Exclude the current match and unknown identities; keep aggregates and one result encrypted without publishing unrelated history or player IDs.
- Replace audience link controls with accessible share/copy icons. Show a final winner, game/set score breakdown, retirement outcome and remaining availability in portrait/landscape layouts.
- Expire final links ten minutes after completion, including delayed offline completion. Repeated updates never extend the final deadline; Undo restores the original live deadline. Preserve and retry final results across rematch/task dismissal while the process survives. Add a compatible live-deadline column migration.
- Verify 331 core + 190 native UI + 64 web/relay cases (585), native renders, browser layout previews, original signer/package/SDK/alignment and all retained APK hashes. Physical watch acceptance remains separate.

## 0.16.2 — 2026-11-11

- Use Keep Score as the identity on shared menus, Players, Settings and their subpages, replacing the misleading All Sports badge. Use the same app name on the sport selector and app section headings; sport-specific screens retain their sport name/icon/accent and contextual Back/swipe.
- Verify the full 325 core + 185 native UI + 58 web/relay release suite (568), native renders, original package/signer/SDK/alignment and all retained APK hashes. Refresh release downloads, current guides and sanitized source export; physical watch acceptance remains separate.

## 0.16.1 — 2026-11-11

- Group Settings by purpose. Keep vibration/reminder/display/palette selectors open after saving, with selected ticks, scroll retention and explicit Back to Settings. Reselecting an active option no longer implicitly goes Back. Preserve contextual hardware/swipe navigation and score/session data.
- Automatically reconcile live-sharing controls and open Audience QR when ready from the visible waiting page. Restore Start after failure; ignore late callbacks on other/background screens. Preserve one-minute QR screen retention.
- After a committed discard, replace the shared match with an encrypted anonymous notice containing no names/scores, retry it on reconnect and show Match discarded to viewers. Stop refreshing terminal views. Revoked/expired links also clear stale Playing scores. Cancelling discard preserves the match/broadcast. No scoring or storage schema changes.
- Verify 325 core + 185 native UI + 58 web/relay cases (568), original package/signer/SDK/alignment and retained APKs. Update native patch, viewer cache versions, release/source artifacts and all current guides. Physical device acceptance remains separate.


## 0.16.0 — 2026-11-11

- Rename the app display and current downloads to Keep Score while preserving package, preferences, original signer, existing data, repository/site URLs and all historical APK bytes. Add optional Your name in Players and reviewed phone editing, used on watch/live/result images without creating an opponent identity.
- Add pickleball singles/doubles, 11/15/21 points and one/BO3/BO5 games. Keep traditional side-out, 2025 rally win-on-serve and 2026 rally either-side finish explicit. Track doubles server/court/call and genuine non-point rallies in Undo. Preserve legacy readers and validated CSV schema 3.
- Adapt round/square/rectangular menus, full-width headings, 48dp targets and system text scaling. Add Classic, Neon Lime and high-contrast Sunlight scoreboard presets with a preview list; preserve monochrome ambient and system brightness, with a Display-settings shortcut.
- Add quick rematch of the last completed current match, named favourite formats, configurable point/game/set/match haptics, optional non-blocking interval/change-ends prompts and event-updated read-only Wear OS tile/score complications.
- Add complete checksummed JSON backup/restore through a private encrypted phone link: all sports, current rallies/Undo, players, own name, favourites and settings. Validate/stale-guard before atomic replacement, pause restored unfinished matches and retain a downloadable pre-restore copy. Preserve ordinary envelope 1 and add bounded AAD-bound envelope 2 for full backups.
- Add explicit encrypted eight-hour live score mirroring with separate read-only audience links, event-driven watch pushes/latest-score reconnect, guarded revisions, expiry/revoke, bounded/rate-limited D1 storage and visible-only browser refresh. Local scoring stays offline; offline stop honestly reports delayed expiry. Add selected-result PNG download/sharing from the phone view.
- Refresh the six-sport landing page, privacy, current APK/source links and native previews. Update all current guides, dependency locks/notices and synthetic tests; retain historical device reports. Release checks cover 325 core + 170 native UI + 56 web/relay cases (551), nine size/shape/font profiles, three palettes, signer/package/SDK/alignment and retained hashes. Physical watch acceptance remains separate.


## 0.15.1 — 2026-11-10

- Keep serving visible with a dedicated pale-gold badge and score-card outline. Fit names by measured pixel width; fixed doubles role labels keep the serve cue independent of long or missing names. Preserve known service in ambient and full names in accessibility text; hide serve cues after a game/match finishes.
- Refresh the landing page around the five sports, native example previews, supported modes/rules, shared players/separate results, clearer navigation, installation/update guidance and transfer privacy. Preserve blue score/red playing branding and the single current APK version. Native radio/CSS preview switching needs no JavaScript. Update page metadata and export PNG source assets.
- Verify 299 core + 135 native UI + 43 web/relay checks = 477, native renders across four sizes, original signing identity/package/API/alignment and all 15 retained APK hashes. Update documentation and the matching public source package.


## 0.15.0 — 2026-11-10

- Identify each sport with its own vector mark and accent in the selector, menu badges and live scoreboard; retain blue/red scoring sides. Separate sport actions and app-wide controls, with shared purple Players, grey Settings, red discard/delete and contextual Back/Cancel.
- Lock other sports while a match is unfinished, including paused and explicitly created unplayed matches. Finish or cancel first. Preserve the lock across restart and reject stale sport-selection/new-match callbacks. Completed or discarded matches unlock selection.
- Add Current match → Cancel match → Discard match to quit without saving a result, retirement or win/loss. Commit the replacement state, abandoned role-link removal and cleared session/pause/prepared flags together; retain saved history, shared names and daily counters. Undo/resume cannot restore discarded rallies. Keep retirement as the separate Save retirement result action.
- Replace cycling mode/scoring/deuce/decider/result-mode controls with explicit selected lists. Put match length in its own picker and provide explicit screen-policy choices. Back/swipe/cancellation and reselecting the same choice keep the draft and serving choices.
- Return shared Players/Settings to the sport selector or sport Menu that opened them, prevent unrelated score shortcuts, and label tennis/padel’s next opposing server correctly. Make new-match replacement commits atomic before replacing the in-memory state.
- Put choices before help text, preserve setup/options/settings/serving scroll on picker return, and omit the Scoreboard shortcut from confirmation questions. Verify 299 core + 130 native UI + 43 web checks = 472, inspect round-screen native renders, and retain original signer/package/API/alignment and historical APK hashes. Physical watch acceptance remains separate.


## 0.14.0 — 2026-11-10

- Add the five-sport entry selector: squash, tennis, badminton, padel and table tennis. Keep one current match, explicit replacement confirmation, independent sport/mode history and statistics, and shared Players/Settings. Keep the original Squash Tap name, package and release signer.
- Support singles/doubles where applicable, two team scoring cards, shared optional opponent/partner identities and derived vector sport badges for every saved role. Removing/reopening results updates badges; bulk deletion is scoped to the selected sport.
- Preserve squash PAR-11/BO3/BO5; add badminton 21/30 and 15/21, tennis advantage/No-Ad, padel Advantage/Golden/Star, and table tennis BO3/BO5/BO7. Add nested games/sets, standard tie-breaks, optional ten-point deciding match tie-breaks and Undo across boundaries. Freeze each match's rules.
- Keep one-tap point scoring without first/second serve, let or stroke recording. Add optional server guidance, squash Game Ball/Match Ball cues and sport-specific rules/help. Do not infer missing initial service choices or automate conduct/injury rulings.
- Add B5/M4 and separate O2 team-role metadata while reading legacy B1–B4/M1–M3/O1, retaining once-only B4/O1 recovery backups, counters, timing, UUIDs and deletion markers. Preserve true rally order and unknown manual timing.
- Add CSV schema 3 with sport/mode/rules, extra participants, seven-game scores, known rally/tie-break and partial tennis retirement details. Keep schemas 1/2, reject unsupported old-watch imports, and extend phone filtering/statistics/partner records/player badges without changing relay encryption or expiry.
- Verify 294 core + 113 native UI + 43 web checks = 450; inspect native round-screen Canvas renders and synthetic phone flows. Java 17 release build, original certificate/package/API/alignment and all retained APK hashes are checked. Physical OnePlus acceptance remains separate.

## Documentation and GitHub source — 2026-11-09 (watch v0.13.0/code 14 unchanged)

- Publish the sanitized watch/site source, tests and documentation to andrew01ait/squash-tap after repository write authorization succeeds; verify all 221 imported file blobs.
- Consolidate current user, architecture, build, test and maintenance guides; add phone installation and independent versioning/source-sync documentation. Retain historical release entries and actual device evidence.
- Add documentation/link/release-identifier/parity checks and a repeatable sanitized public source export including website components and complete guides. Keep private artifact references, official hosting identity, signing keys, caches and generated APKs out of public source.
- Keep current watch/runtime behavior, update feed and every retained APK byte unchanged. Verification of this maintenance change is distinct from the recorded 400-check native release.

## Website refresh — 2026-11-07 (app v0.13.0 unchanged)

- Colour the landing-page headline’s “score.” blue while retaining red “playing.”

- Refresh the simple landing page with current scoring/manual-entry/history/opponent/CSV features, offline/no-account wording, installation/menu paths and clear QR privacy information. Remove the generic transfer launcher.
- Link only the current APK while retaining every archived APK and its metadata/checksum unchanged. Clarify the bare transfer page has no open session, and that a complete active QR link grants access until expiry.
- Verify the 35 existing web/crypto/relay checks and synthetic two-user isolation. No Android rebuild or update-feed change.

## 0.13.0 — 2026-11-07

- Reorganize the root into Current match, Results, Statistics, Opponents and Settings. Prioritize session actions, move infrequent changes/retirement into Match options, and separate current-set entry from Add past match in Results. Hide inapplicable actions after completion.
- Stage format/name choices until Create match, with explicit replacement confirmation. Clarify score review, next-set, archive-name and parent Back labels. Use light blue-arrow secondary rows, purple people, grey Settings, red removal and outlined returns.
- Bind named Back/Cancel, system Back and native Wear swipe dismissal to the same caller. Preserve result filters/page/scroll and setup drafts. A Scoreboard shortcut preserves playing/paused state. Put bulk deletion and CSV under Result options.
- Open contextual phone QR links on Results/Opponents/Import, preserve their caller and prevent late network completions from reopening menus over scoring. Keep original signing identity, B4/M3/O1/timing/CSV/encryption, power rules and every prior APK byte.
- Add 18 Android navigation regressions and two browser launch-tab cases: 265 core + 100 Android UI + 35 browser/relay = 400 checks. Physical gesture/layout/battery acceptance remains separate.

## 0.12.1 — 2026-11-07

- When saving a manually entered set, use the current watch date/time and timezone as the match start if no start is set. Keep existing starts across later entries, Undo, live scoring and reopening. Explain the fallback on confirmation; cancelling sets no time.
- Apply the rule to a current untimed v0.12/legacy match only when a new valid set is explicitly saved. Keep historical whole-match capture date-only and leave manually entered finishes unknown. Preserve B4/M3/O1, power/session rules and every prior APK byte.
- Add four core and two native UI regressions, plus update the existing continuation cases: 265 core + 82 Android UI + 33 browser/relay = 380 checks. Sign code 13 with the original app key.

## 0.12.0 — 2026-11-07

- Add MENU → Match → Enter scores with completed-set entry and independent whole-match history capture. Keep the main scoreboard clean. Use blue/red cards, winner selection, losing-score wheels, +/− and presets; dates and optional saved names also need no keyboard.
- Mix entered set totals with live scoring, preserving earlier sets. Review partial-set replacement; Continue match starts/resumes the next set. The final set saves a result. Whole-match drafts support BO3/BO5, dates, optional people, editing/removing sets and an atomic independent save that preserves the current match/session.
- Store score-only sets without a fabricated rally sequence. Confirm before whole-set Undo; unknown timing stays unknown. Add B4 with B1/B2/B3 readers/private backups and M3 for entered current sets, preserving CSV/relay/O1, original signer, references and tombstones.
- Add 23 core and 14 real Android view regressions: 261 core + 80 Android UI + 33 browser/relay = 374 checks. Retained v0.3–v0.11 APKs remain unchanged. Physical wheel/rendering acceptance is still required.

## 0.11.0 — 2026-11-07

- Fix the phone name-entry bug: additions/restorations change only the saved catalog. Match assignment requires a separate opt-in and selection; native preview ignores accidental older-page selections and highlights deliberate current/last completed changes. Existing wrong assignments can be corrected from their saved result.
- Add MENU → Match → End match with I quit / Opponent quit and confirmation. Save a clear retirement outcome with actual partial scores and timing. Count match W/L without inventing set wins/points; Undo retirement keeps every rally and waits for Resume.
- Write B3 with B1/B2 migration and private B2 backup. Keep O1 and normal M1, extend retired state as M2, support retirement CSV schema 2 while retaining schema 1 for ordinary exports. Preserve references/tombstones and original signing identity.
- Add Browse on phone under Match results, paginated/filterable expanded phone history, overall W/L across all players, per-opponent balances and recent W/L links via the existing encrypted ten-minute QR sessions. Overall scope is independent of browsing filters; selected exports identify their subset.
- Add 17 core, 12 native view and 12 browser/interchange regressions: 238 + 66 + 33 = 337 checks. Physical watch layout/retirement remains device acceptance. Retained v0.3–v0.10 APK bytes are preserved.

## 0.10.0 — 2026-11-07

- Shorten completed-match details to one date with Start/End times and duration. Keep a separate end date for overnight matches, the recorded timezone, the daily match number and every set score. Legacy missing times remain unknown; timestamps/CSV are unchanged.
- Add a separate Statistics page for overall Me match wins/losses, win rate, sets (games), points and signed balances. Derive totals from all saved completed results; imported/legacy results count, unfinished/deleted/Undo-reopened results do not. Result filters stay unchanged and do not limit these overall totals.
- Add 14 core and seven real Android UI regressions: 221 core, 54 Android UI and 21 browser/relay checks pass (296 total). B2/O1, session/power behaviour, original signer and retained v0.3–v0.9 APK bytes are preserved. Physical new-screen readability remains a watch check.

## 0.9.0 — 2026-11-04

- Give saved people and name-selection fields a distinct purple style with a person icon, left-aligned text and separate pressed/disabled colours. Menu actions remain blue, Settings grey, deletion red and Back/Cancel outlined.
- Add an optional opponent choice above BO3/BO5 during new-match setup, defaulting to No name. Choose a saved person or add/dictate a name, or skip directly to a format. Stage the choice until confirmation; cancellation keeps the old match/person/session. New matches remain idle until play.
- Add ten real Android UI regressions covering roles, optional/empty-name paths, staged selection, cancellations, adding names during setup, future results and idle policy. 207 core, 47 Android UI and 21 browser/relay tests pass. B2/O1 schemas, original signer and retained v0.3–v0.8 APK bytes are unchanged.
- Record the user’s general v0.8 success report without inferring individual CSV/dictation/battery passes.

## 0.8.0 — 2026-11-04

- Add optional opponent identities, saved-name picking, system dictation and central add/rename/remove management. Renaming updates linked history; removing names keeps past results. Existing scores/results remain unnamed without invented metadata.
- Add combined opponent/unnamed and inclusive date filters, recorded-zone date handling and filtered CSV exports. Validate CSV quoting, Unicode/BOM, semicolon files, final scores/timing and spreadsheet formula escaping. Imports preview merges, duplicates, conflicts and adjusted daily references without overwriting the active match.
- Add browser-only encrypted ten-minute transfers for CSV and opponent/current-match changes. QR fragments carry keys; the relay stores opaque ciphertext and hashed role tokens. Receive/apply are explicit, incoming changes are one-shot and stale previews are rejected. No account, phone companion app or background polling is required.
- Add the supported Worker/D1/R2 backend while preserving the public site, signing identity, package, update URL and retained v0.3–v0.7 APK bytes. Canonical assets move to public/ so framework output can be regenerated. The diagnostics QR remains independent. Expired data is inaccessible immediately and physically cleaned during later API traffic; end/apply requests delete live data.
- 207 core, 37 Android UI and 21 browser/relay checks pass, including cross-runtime crypto vectors, real local D1/R2 role/expiry/size/rate checks and native preview persistence. Physical OnePlus/phone dictation, transfer/file-picker/QR and battery checks remain pending.

## 0.7.0 — 2026-11-03

- Require an explicitly started session before keeping the scoreboard awake, attaching ambient support or running the ongoing service. Opening a fresh 0–0 draft or saved results stays idle; the first point or Start/Resume begins play. Pause, completion, task dismissal and new-match setup release the session.
- Older unfinished saved scores wait for Resume after upgrading; points, sets, Undo, timing and B2/B1 data are preserved. Undo to zero during active play retains the session; correcting a completed match stays idle until resumed. Ordinary background/ambient transitions still preserve active play.
- Guard null-intent/stale foreground-service restarts against reviving idle matches. Notification permission is requested during play. Remove launch-time update checks; manual Settings checks/downloads remain.
- Add whole-watch battery/charging snapshots on session changes and diagnostic views without polling. Bound the diagnostic QR screen flag to one minute and clear it on backgrounding. No physical battery savings are claimed.
- Add six core power-policy cases and 15 Android session/power regressions: 174 core and 25 Android tests pass. Original signer and retained v0.3–v0.6 APKs are preserved. OnePlus battery consumption and dynamic ambient-controller behaviour remain physical checks.

## 0.6.0 — 2026-11-03

- Replaced Match N result headings with local start time. Result cards/details show start and finish timestamps, total duration and the secondary daily match reference.
- Start timing on the first accepted point and finish on the match-winning point. Timing includes breaks/pauses and survives reopening, set transitions and format changes. Undo retains start and updates finish on re-completion.
- Added B2 timing storage with B1 migration/backup. Existing untimed results remain available with Not recorded; ongoing legacy matches can record a future finish without inventing start/duration.
- Added 28 timing/migration/core tests and two Android UI regressions: 168 core and 10 Android UI tests pass. Synthetic fixtures cover prior B1 formats, counters, saved scores, Undo and deletion markers.

## 0.5.0 — 2026-11-03

- Replaced the misleading Match menu root with neutral Menu and separate Match, Match results and Settings destinations. Match settings are inside Match; app updates/version/diagnostics stay inside Settings.
- Replaced inherited styling with explicit roles: blue match actions, neutral-grey Settings (including its root entry), red delete actions and confirmations, and outlined Back/Cancel controls, including the QR return control.
- Clarified diagnostic package-update/state-change exits, added page/window state to reports and pre-pause events, and kept compact traces on complete lines.
- Added 8 Robolectric tests of real Android navigation, role colours/states, deletion confirmations, result cards and format/persistence wiring. The default release builder runs these alongside the 140 core tests.

## Public website — 2026-11-03

- Simplified the landing page for external users: features, current download and concise phone installation/update instructions. Removed internal debugging/chat and test-status narratives.
- Kept the separate diagnostic exporter functional with neutral support wording. App binaries, version numbers, release feed and the v0.3 retention baseline are unchanged.

## Release retention — 2026-11-03

- Made v0.3.0 the oldest retained public release at the user’s request. Removed v0.1/v0.2 APKs, their download links, inventory entries and checksums.
- Future builds enforce the minimum retained version code of 3. v0.3/v0.4 APKs, the signing identity and current update feed are unchanged; no app update is required for this website cleanup.
- Historical release notes and device-test evidence below remain as project history.

## 0.4.0 — 2026-11-03

- Split Match menu from general Settings. Results and match controls have separate menu entries; Settings holds version, updates, display/notification options and diagnostics. The scoreboard header now says MENU.
- Added a visible Match format page. BO3/BO5 can change an unfinished match in place while retaining points, set scores, match ID and Undo history. Completed formats are locked; shortening is unavailable after two set wins. No storage migration.
- Replaced grey result buttons with blue/red winner-accented cards containing date, match number and score. Match actions and scoreboard controls use blue; grey buttons are reserved for Settings and its subpages.
- Recorded the user’s v0.3 installation and navigation feedback; idle/ambient and QR tests remain pending.
- 140 shared-core tests pass, including format persistence, result consistency, final-win thresholds and deletion/reference invariants. Original signing key and historical APKs retained.

## 0.3.0 — 2026-11-03

- Blue player is Me; red is Opponent. Added BO3/BO5 matches, per-set score retention, explicit Next and cross-set Undo.
- Automatically save completed matches with local completion date and daily match number on a separate results page. Added individual/delete-all confirmations, durable deletion markers and non-reused daily numbers.
- Preserve the v0.1/v0.2 score and rally history in set 1 of BO3. Persist current match/results/counters as a validated atomic match book.
- Moved version and update controls into Settings.
- Address reported watch-face returns with a quiet ongoing match/foreground service and monochrome ambient scoreboard. Keep screen on now defaults ON for active scoreboards; added pause/resume and notification permission. Physical OnePlus behaviour remains to be tested.
- Added bounded lifecycle/session/crash/process-exit diagnostics and QR transfer to a phone-side page with TXT save/share/copy. No automatic upload.
- Added pinned AndroidX/ZXing dependencies, notices and a source-packaging helper. 127 automated core tests pass; original signer, metadata, alignment and historical APK hashes checked. No emulator/Robolectric run claimed.

## Distribution change — 2026-11-03

- Enabled public access to the release page, APKs and update feed at the user's explicit request.
- Documented HTTP Basic Auth as a possible future addition; current APKs do not support authenticated downloads. App binaries and versions are unchanged.

## 0.2.0 — 2026-11-03

- Update-test release: visible top version changes to v0.2.0.
- Same score format and signing identity as v0.1.0; scores and Undo history are retained by an in-place update.

## 0.1.0 — 2026-11-03

- First standalone Wear OS build with blue/red tap scoring, PAR-11/deuce handling, Undo and confirmed New game.
- Persistent score/undo history, optional keep-awake mode and visible version/menu.
- Built-in release checks, verified APK downloads, install-source setup, PackageInstaller handoff, phone fallback help and diagnostics.
- 64 local tests and verified signed APK packaging.
- The direct download site became publicly available.
