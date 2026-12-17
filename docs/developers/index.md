# Developer guide

[![Symfony tests](https://github.com/elkuku/AgentTools/actions/workflows/symfony-tests.yml/badge.svg)](https://github.com/elkuku/AgentTools/actions/workflows/symfony-tests.yml)
[![Android](https://github.com/elkuku/AgentTools/actions/workflows/android.yml/badge.svg)](https://github.com/elkuku/AgentTools/actions/workflows/android.yml)

| Folder                                   | What                                                                     |
|------------------------------------------|--------------------------------------------------------------------------|
| [`app/`](https://github.com/elkuku/AgentTools/tree/master/app) | Android app (Kotlin, Jetpack Compose, minSdk 26, Credential Manager)     |
| [`web/`](https://github.com/elkuku/AgentTools/tree/master/web) | Symfony 8 web app (PostgreSQL): agent stats API, stats pages, user admin |
| [`docs/`](https://github.com/elkuku/AgentTools/tree/master/docs) | This documentation (VitePress), published to GitHub Pages |

## How it works

1. The app signs the user in with **Sign in with Google** and gets a Google **ID token**.
2. In Ingress the agent shares their **all-time stats** with the app. The app converts them to an
   `agent_stat` row (the column names of 4e-website) and saves it right away with
   `POST /api/agent-stats` and `Authorization: Bearer <id token>`:

   ```json
   { "datetime": "2026-10-19 15:35:56", "nickname": "Agent", "faction": "Enlightened", "ap": 243517130, … }
   ```

3. `web` verifies the token against its Google **Web** client ID (`OAUTH_GOOGLE_ID`),
   finds the user (by Google ID, else by email) and stores the stats (once per `datetime`). An
   unknown account is registered as a user and saves stats right away. Without an agent name,
   the first stats set it (unless another user has it).
4. The app shows the latest stats with medals (`GET /api/agent-stats`). On the web, logged-in users
   see their stats at `/agent-stats`.
5. Screenshots of the Ingress medal grid shared with the app are scanned on the device for
   4e-website's custom medals (anomaly, annual and event medals). The agent reviews them; they are
   saved to `web`.

The app uses the **Web** client ID as `serverClientId`; the Android OAuth client only registers
the package name and SHA-1. See [google-sign-in-setup.md](./google-sign-in).

## Quick start

```shell
# Web app (Docker, migrations, fixtures)
cd web && bin/install && bin/start

# Android app (needs a JDK 17–25, e.g. Android Studio's JBR)
cd app
cp local.properties.example local.properties   # set google.serverClientId and server URLs
./gradlew installDebug
```

To try everything without Google credentials, use fake tokens in dev:
[app/README.md → Without Google](https://github.com/elkuku/AgentTools/blob/master/app/README.md#without-google-fake-tokens).

More details: [app/README.md](https://github.com/elkuku/AgentTools/blob/master/app/README.md), [web/CLAUDE.md](https://github.com/elkuku/AgentTools/blob/master/web/CLAUDE.md), [Architecture](./architecture), [API](./api).

## Tests

```shell
cd web && make tests              # PHPUnit, PHPStan, Rector, PHP-CS-Fixer
cd app && ./gradlew testDebugUnitTest lintDebug
```

CI runs both on GitHub Actions; the Symfony test coverage is published with this documentation
([Downloads](/downloads)).

## Documentation

This site is built with [VitePress](https://vitepress.dev) from `docs/`, in English at the top
and in German and Spanish in `docs/de/` and `docs/es/` (the same pages and headings' anchors; a
change to a page goes into all three):

```shell
cd docs
npm install
npm run dev      # http://localhost:5173/AgentTools/
npm run build    # docs/.vitepress/dist
```

The GitHub Pages workflow (`.github/workflows/symfony-pages.yml`) builds it on every push to
master that changes `docs/`, `web/` or `app/`, and adds the dev APK (`/agenttools-dev.apk`) and the
web test coverage (`/coverage/`). The screenshots in `docs/public/screenshots/` show the demo
agents (`symfony console app:demo-agents`; the app signed in as DemoAgent with a fake token), never
real users. Each language has its own: English in `app/` and `web/`, German and Spanish in their
`de/` and `es/` folders, which the German and Spanish pages show.

The website's screenshots are taken by a script, with the web app running in dev and the demo
agents added: headless Chromium in the dark theme and in each language, signed in as DemoAgent,
without the dev-only parts. It needs a Chromium or Chrome (`CHROME`, default `chromium`; not
Brave, which hides the browser's language from sites):

```shell
cd docs
CHROME=/path/to/chrome npm run screenshots:web   # optional: -- <URL of the web app> [en de es]
```

The app's screenshots are taken on a phone over adb, in each language. The script needs the web
app on `127.0.0.1:8001` with fake tokens and the debug app signed in with them as DemoAgent; how
to set that up is at the top of `docs/scripts/app-screenshots.sh`. Real users are private while
it runs, and their settings and the app's language are restored when it ends. A phone or the
Pixel 6a emulator (`Pixel_6a_API_35`, the same screen) works; with both connected `ANDROID_SERIAL`
picks one, and the script's top has the emulator's command (with 2 GB instead of its 6):

```shell
cd docs
npm run screenshots:app   # optional: -- en de es
```

## The event calendar

The website (`/events`) and the app (☰ → **Events**) show the Ingress events worldwide as a month
calendar with a timeline below it. The list is one generated file, published on GitHub Pages as
[`ingress-events.json`](https://elkuku.github.io/AgentTools/ingress-events.json):

- `symfony console app:events:fetch` reads [ingress.com/news](https://ingress.com/news): the
  quarterly schedules, the Mission Day lists, the season overviews (for a quarter without a
  schedule) and the other news articles of about a year. An article gives the first time window in
  its text as an event, unless a schedule already has it (then it only names a redacted
  `▓▓▓▓▓▓▓` one), and its campaigns ("… is free", "… for 15,000 CMU", "Free/Premium Campaign: …").
  Events sold only for CMU are `paid`.
- Each event gets its `details` (the article's "Campaign Details": stages, assignments, tasks; or
  the overview's notes) and, from [ingress.plus](https://ingress.plus/badges), its `medal` and
  `medalImage`. When ingress.plus fails, the events just have no medal from there.
- If ingress.com fails, the file stays as it is; if nothing changed, it is not touched. Entries
  without a real date ("Early May") are reported as warnings.
- `.github/workflows/symfony-pages.yml` runs it every day. The site is only built again when the
  list changed. When ingress.com fails, the published list stays and the run fails.
- The website loads the published file (`INGRESS_EVENTS_URL`) and keeps it for an hour, so new
  events need no commit or deploy. When GitHub Pages cannot be reached, it keeps the last list it
  loaded, else the committed `web/data/ingress-events.json`.
- First Saturdays and Second Sundays that no page lists are worked out from the calendar
  (`confirmed: false`); they are shown like the others.
- Both show our own medal images first (First Saturday, Second Sunday, Mission Day, and a custom
  medal ending on the event's last day whose name shares a word with it), else the ingress.plus
  one. Each event over several days gets a color of the categorical palette in start order, the
  same for its line in the calendar and on the timeline.
- The app loads `GET /api/events` from the website and keeps the last list in its files (`events.json`) for offline.

## The history

[`docs/events/anomalies.md`](https://github.com/elkuku/AgentTools/blob/master/docs/events/anomalies.md)
and [`mission-days.md`](https://github.com/elkuku/AgentTools/blob/master/docs/events/mission-days.md), [`operations.md`](https://github.com/elkuku/AgentTools/blob/master/docs/events/operations.md), [`ingress-years.md`](https://github.com/elkuku/AgentTools/blob/master/docs/events/ingress-years.md)
list past events. They are not published on this site. The website shows them at `/history` and the app (☰ → **History**) through
`GET /api/history/{slug}`: `HistoryParser` reads the Markdown into blocks, so keep to headings, paragraphs, lists, tables, bold text, https links and medal images.
Medals are images from the app's `custom_medals` assets, and country flags are emoji.
`HistoryFileTest` fails on anything else, and on a medal without an image.

Custom medals of events have an `endDate` in the custom medal list (`app/app/src/main/resources/custom-medals.json`): the last day of the event (null without a known one). `TimelineBuilder` and the app's `timeline()` add a saved medal on that day, once it has passed. `HistoryFileTest` compares the event and annual dates with `operations.md` and `ingress-years.md`, so change both.

Signed-in users mark a site or Mission Day as attended, which adds a timeline event with its
`historyKey` (`anomalies:2026-05-16:Prague, Czechia`). Only rows with one exact date that has
passed can be marked, so keep the tables to one row per site. Keys contain the date and the
place: changing either in a document leaves the event on the timeline, without its mark.

## The link list

The Ingress link list of the website (`/links`) and the app (☰ → **Links**) is one Markdown file,
`docs/links.md`, changed with pull requests, and not published on this site. Between
`<!-- #region list -->` and `<!-- #endregion list -->` it has only `## ` sections (in English)
with entries `- [Title](https://…) — Description` (the description is optional, https only).

- The web app reads the file from its checkout (the deploy has the whole repository), so a merged
  change is live after the next deploy. `LinkList/LinkListParser` reads it with league/commonmark
  (cached until the file changes) for `/links` and `GET /api/links`.
- The app loads `GET /api/links` and keeps the last list in its files (`links.json`) for offline.
- `LinkListFileTest` fails on an entry in another format; the Symfony tests run on pull requests
  that change the file.
- `.github/workflows/links.yml` checks every link with [lychee](https://lychee.cli.rs) once a day
  (config in `.github/lychee.toml`: retries, 403 and 429 count as working). A link that fails two
  runs in a row goes into one issue with the label `broken-links`, updated each day and closed
  when all links work again. A pull request that changes the list fails on a broken link.
  Telegram (`t.me`) answers even for a channel that is gone, so the check cannot find those.

## The badge check {#the-badge-check}

The Badge check workflow runs every day. It compares [ingress.plus](https://ingress.plus/badges) with `.github/badges-known.tsv` and looks for the pages in `.github/badges-watch.tsv`, and puts anything new into one issue (label `new-badges`). The issue is updated each day and closes when nothing is new any more. A line of `.github/badges-watch.tsv` is a page address with a note (a 404 means not published yet), or `news:` and a regular expression for an article address on the first page of [ingress.com/news](https://ingress.com/news), for pages whose address Niantic only picks when publishing (`news:ingress-?year-?15`).

Its second job, history, runs `symfony console app:history:check` against the published events and the documents in `docs/events/`: a Mission Day or XM Anomaly site of the list that is not in its document, a row still marked "(upcoming)" after its day, and a past event with a medal of its own (ours or ingress.plus') that neither `operations.md` nor `ingress-years.md` names go into one issue (label `history`), updated each day and closed when the documents are up to date.

To add a new medal:

1. Convert its images to 150 px lossless WebP in `app/app/src/main/assets/custom_medals`.
2. Add it to `app/app/src/main/resources/custom-medals.json`, with its `endDate`. Web and the app both read this file.
3. Add it to the matching document in `docs/events/`.
4. Run `.github/scripts/new-badges.sh --update` and commit the list.

After the next web deploy the app has the medal too, without a new release: it loads
`GET /api/custom-medals` on every start, downloads the images it does not bundle and uses a medal
once it has all its images (`data/CustomMedalSync.kt`). The list and those images are kept in the
app's files, for offline use.

For a badge you don't want, step 4 is enough. A line in the watch list is a URL, a tab and a note on what to do once that page exists.

## Dev app

The GitHub Pages workflow also builds the `dev` build type of the latest master and puts it on the
[Downloads](/downloads) page as `agenttools-dev.apk`. It is a release build with its own package
(`com.elkuku.agenttools.dev`, "AgentTools Dev", installs next to the release app), talks to the
live server and, like debug builds, has the server switch in its settings (HTTPS only). Its version
name is `<versionName>-dev+<run number>.<commit>`.

It is signed with the dev key (`~/megasync/android-keys/agenttools-dev.jks`, alias `agenttools-dev`), stored in the
repository secrets `DEV_KEYSTORE_BASE64` (`base64 -w0 ~/megasync/android-keys/agenttools-dev.jks`) and
`DEV_KEYSTORE_PASSWORD` (store and key password). Its SHA-1 has its own Android OAuth client for
the `.dev` package. Build it locally with the `dev.*` properties (see `local.properties.example`):
`cd app && ./gradlew assembleDev`.

## Releasing the app

1. Raise `versionCode` and `versionName` in `app/app/build.gradle.kts` (an APK with the same or a
   lower `versionCode` doesn't install over the previous one).
2. Build the signed APK: `cd app && ./gradlew assembleRelease`. It is signed with the keystore set
   in `local.properties` (`release.*`, see `local.properties.example`) and uses
   `server.baseUrl.release`. The release key's SHA-1 has its own Android OAuth client.
3. Publish it as a GitHub release, e.g.
   `gh release create v0.2.0 agenttools-0.2.0.apk --title "AgentTools app 0.2.0"`.
   The README links to the latest release.

Release builds look for a newer release once a day (`data/AppUpdates.kt`, GitHub's
`releases/latest`) and show a card with a link to its release page until the user dismisses that
version. So the tag must be `v` and the `versionName`, and the release must not be a draft or a
pre-release.

## Deploying the web app

On the server, `web/bin/deploy` installs the Composer dependencies, dumps `.env.local.php`,
compiles the assets and runs the migrations with Plesk's PHP. The SSH user needs a non-chrooted
shell (`/bin/bash`), otherwise Plesk's PHP isn't available. Production logs are in
`web/var/log/prod-*.log`.

## Slack notifications

The web app posts to Slack: new users, stats uploads (with the AP gain) and CSV imports to an
activity channel (`SLACK_CHANNEL`), and errors (the same one at most every 10 minutes; not 400, 403,
404, 405, 422) and deprecations (each once a day) to an errors channel (`SLACK_ERRORS_CHANNEL`). Production
uses `#agenttools-uploads` and `#agenttools-errors`, dev `#agenttools-uploads-dev` and `#agenttools-errors-dev`
(`web/.env.dev`); tests post nothing. The same messages also go to [Telegram](#telegram-notifications).

1. At [api.slack.com/apps](https://api.slack.com/apps), create an app in your workspace, give its
   bot the scope `chat:write` (OAuth & Permissions) and install it. Copy the bot token (`xoxb-…`).
2. Create the four channels and invite the bot to each (`/invite @AgentTools`).
3. Put the token in `web/.env.local`, on the server and in your dev checkout:
   ```
   SLACK_DSN=slack://xoxb-…@default
   ```
   and deploy (`web/bin/deploy` dumps it into `.env.local.php`). Other channels: set
   `SLACK_CHANNEL` and `SLACK_ERRORS_CHANNEL` there too.
4. Check it with `bin/console app:slack:test` (`-v` shows Slack's answers): it checks the token,
   posts to both channels of the environment and says what to do for Slack's errors, e.g.
   `not_in_channel`.

Without `SLACK_DSN` (`null://null`, the default in dev and tests) nothing is posted. A Slack
failure never breaks a request: activity is sent after the response, and failures only go to the
log.

## Telegram notifications {#telegram-notifications}

The same messages also go to Telegram, through the bot @IngressAgentToolsBot: activity to a
channel (`TELEGRAM_CHAT_ID`), errors and deprecations to another (`TELEGRAM_ERRORS_CHAT_ID`).
Production uses the channels "AgentTools Uploads" and "AgentTools Errors" (`web/.env`), dev
"AgentTools Uploads DEV" and "AgentTools Errors DEV" (`web/.env.dev`); the pictures are in
`images/telegram/`. An empty chat ID leaves Telegram out, as an empty Slack channel leaves Slack out.

1. In Telegram, ask [@BotFather](https://t.me/BotFather) for a new bot (`/newbot`) and copy its
   token (`123456789:AA…`).
2. Create the four channels and add the bot to each as an administrator that may post messages.
3. Put the token in `web/.env.local`, on the server and in your dev checkout:
   ```
   TELEGRAM_DSN=telegram://123456789:AA…@default
   ```
   and deploy.
4. Check it with `bin/console app:telegram:test` (`-v` shows Telegram's answers): it checks the
   token, posts to both chats of the environment and says what to do for Telegram's errors, e.g.
   `chat not found`.

Other chats: `app:telegram:test --chats` lists the chats the bot has seen messages from (Telegram
keeps them for a day, so send a message in a new chat first); set their IDs as `TELEGRAM_CHAT_ID`
and `TELEGRAM_ERRORS_CHAT_ID` in `web/.env.local`. A group's ID starts with `-`, a channel's or
supergroup's with `-100`.
