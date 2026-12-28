# Building and installing Keep Score

The current direct Wear OS release is **v0.23.26**, Android version code **76**. To install or update the app on a watch, follow the [phone installation guide](INSTALLATION.md). The latest user-facing changes are in the [changelog](CHANGELOG.md).

## Development builds

Use Java 17 and Python 3 for the native project. The project records the Android dependencies and test libraries it uses. For the web application, use Node.js 22.13 or later and the package manager version in `package.json`. From the repository root, install the locked web dependencies with `npm run install:ci`. Build the web application with `npm run build`.

To build the watch from the public source, run:

```sh
python3 scripts/bootstrap_android.py
python3 scripts/build.py --sdk .local/android-sdk --junit .local/android-sdk/junit.jar --hamcrest .local/android-sdk/hamcrest-core.jar --unsigned
```

The aligned development APK is written to `build/0.23.26/aligned.apk`. For installation over an existing official app, use the release on the download page.

The native tests exercise Android views and scoring behavior. The web suite covers the phone interfaces, scoring interoperability and temporary sharing. See the [test guide](TESTING.md) for the commands and prerequisites appropriate to these suites.

## Source distribution

The public repository and downloadable source contain the application, tests, dependency declarations, guides and third-party notices. Run `python3 scripts/check_docs.py` to check guide links and release identifiers. The watch download page provides the signed release for installation. See [versioning](VERSIONING.md) for the direct and Google Play preparation channels.

## Private website usage dashboard

The existing Site and landing page stay public. The Worker serves the same
landing HTML on `/` (`/index.html` redirects there), and counts successful
browser navigations in daily D1 aggregates. The device breakdown is estimated
from browser headers; only a coarse class and daily count are stored. No
headers or device fingerprints are retained by the analytics collector. Earlier
landing visits have no device classification. No analytics script is installed
on the private journal, transfer, live match, referee or room pages, or on Wear OS.

The Worker separately counts newly accepted phone uploads or replies, initial
live publications, and newly created shared rooms. Only the day, a fixed
feature label and an increment reach the collector. No content, request path,
headers, session or user identifier is recorded by the collector. Polling,
downloads, native starts, access failures and duplicate writes are excluded.
The graphs show accepted requests, not active people or devices.

The owner dashboard also shows that Keep Score has no synced accounts. A
separate point-in-time total counts currently unexpired temporary phone links
using a read-only aggregate over the existing relay expiry column; it is not
a user count. The analytics layer does not read individual transfer rows. Landing traffic
and successful exchange activity use bar charts with exact-value tables.
The seven-day window uses daily bars; the longer windows use labeled
seven-day groups. The current link count remains a live snapshot, not a series.

A separate time series counts first successful visible opens of temporary
phone links. The browser sends a same-origin confirmation to the existing
guest-authorized transfer relay after decrypting, validating and displaying
the transfer. The daily total contains no link identifiers or payloads. An
`opened` bit on the existing expiring relay row prevents duplicates and is
deleted along with that row. This requires additive migration `0008`; it does
not change native clients, recordings, or any existing expiry rules.

Open `/admin` with the authorized ChatGPT account and set a separate dashboard
password. The dashboard does not connect to Google Play. Migrations are additive;
do not copy test fixtures or admin credentials to a hosted database. This
website-only change does not alter release feeds, APKs or Play tracks.


## Nutzungsstatistik: öffentliche Startseite

Ein im eigenen Tab sichtbar gewordener Besuch der öffentlichen Startseite wird einmal als aggregierter Aufruf erfasst. Kein Cookie oder Gerätekennzeichen wird angelegt; Herkunft und Geräteklasse bleiben grob. Ein Land wird nur angezeigt, wenn es der Hosting-Dienst übermittelt. Private Handy-Links, Schiedsrichter- und Zuschaueransichten führen dieses Startseiten-Skript nicht aus. Diese Web-Änderung ändert keine Wear-OS-Version oder APK.

## Live chart retention migration 0009

Migration 0009 adds only two nullable columns to the existing live score relay table for a separate authenticated chart ciphertext and bounded expiry. Existing score ciphertext and rows are unchanged. Apply through the Site deployment’s packaged migrations before new chart-capable clients are advertised. Old clients send neither optional field and remain compatible; a missing field clears a prior chart. The relay never returns expired chart ciphertext and purges it on relevant requests. No production data was queried or altered in local QA. Test with a migrated synthetic legacy row before deployment.

### Historical APK archive
Older releases through 0.23.4 remain unchanged in the public archive at
https://keep-score-apk-archiv.endruuu.chatgpt.site/. Keep their exact original
bytes in the private canonical source checkout. The build validates the explicit
archive allowlist against `public/builds.json`, then removes only the duplicate
generated copies from `dist/client/apks`. Old download URLs redirect to fixed
archive URLs. Keep the current watch updater APK and the separate pilot directly
served on the original origin; the native updater deliberately rejects redirects.
Before adding archive entries, first publish and byte-verify the archive
downloads. Do not remove historical source files or change the release hashes.
