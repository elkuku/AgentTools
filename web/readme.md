# AgentTools – web

[![Symfony tests](https://github.com/elkuku/AgentTools/actions/workflows/symfony-tests.yml/badge.svg)](https://github.com/elkuku/AgentTools/actions/workflows/symfony-tests.yml)

## What's this?
The [Symfony](https://symfony.com) web app that stores Ingress agent stats, sent by the Android app
in [`../app`](../app), and lists them. It includes:

* [API Platform](https://api-platform.com) JSON-LD API (`/api/agent-stats`, `/api/me`),
  authenticated with a Google ID token (`Authorization: Bearer …`). Only known users are accepted;
  accounts are never created automatically. OpenAPI docs at `/api/docs`.
* `/agent-stats` — each user's stats
* Stats stored in `agent_stat` with the columns of 4e-website
* Symfony 8.*, PostgreSQL via Docker compose
* `dev` login form <br/> `prod` Social login with Google, GitLab, GitHub
* A user CRUD interface
* Bootstrap

Setting up Google Sign-In for the app: [docs/developers/google-sign-in.md](../docs/developers/google-sign-in.md).

## Installation
In this folder (`web/`), run

```shell
bin/install
```

or run the steps in that script by hand. It installs the dependencies, starts the database
container, runs the migrations and starts the Symfony server.

Google credentials (`OAUTH_GOOGLE_ID`, …) go in `.env.local`.

## Usage
Create and administer user accounts. The API only accepts Google accounts that exist here,
with their email address as identifier.
```shell
symfony console user-admin
```
Start and stop the environment.
```shell
bin/start
```
```shell
bin/stop
```

## API

Ingress all-time stats, stored in `agent_stat` with the columns of 4e-website. The app converts
stats shared from Ingress into this format; the keys are the column names.

Built with [API Platform](https://api-platform.com): JSON-LD (`application/ld+json`), errors as
RFC 7807 problems (`application/problem+json`). The interactive docs are at `/api/docs` (linked in
the footer): click **Authorize** and paste a Google ID token (without `Bearer `). After a Google
sign-in on the web, `/profile` shows yours with a copy button (valid for about an hour). In `dev` with
`APP_FAKE_GOOGLE_TOKENS=1`, a fake token works: `fake|<googleId>|<email>|verified`.

```http
POST /api/agent-stats
Authorization: Bearer <Google ID token>
Content-Type: application/ld+json

{ "datetime": "2026-10-19 15:35:56", "nickname": "Agent", "faction": "Enlightened",
  "ap": 243517130, "level": 16, "explorer": 27659, "mind_controller": 35236, … }
```

`datetime`, `nickname`, `faction` and `ap` are required; the other stats are optional integers.

| Status | Body                                                                              |
|--------|-----------------------------------------------------------------------------------|
| `201`  | the `AgentStat` (`@id`, `id`, `createdAt`, the stats), `Location: /api/agent-stats/1` |
| `401`  | problem, `detail`: missing/invalid token, unverified email                        |
| `409`  | problem, `detail`: `Stat entry already added!` (same user and `datetime` again)   |
| `422`  | problem with `violations` (`propertyPath`, `message`); or `detail`: stats of another agent, or (setting the agent name from the first stats) a nickname another user has |

| Endpoint                   | Returns                                                                    |
|----------------------------|----------------------------------------------------------------------------|
| `GET /api/agent-stats`     | the user's stats, newest first: a collection (`member`, `totalItems`), 30 per page, `view.next` links the next page |
| `GET /api/agent-stats/{id}`| one stat, `403` if it is someone else's                                    |
| `GET /api/me`              | the signed-in user: `id`, `identifier`, `role`                             |

`datetime` comes back in the input format (`Y-m-d H:i:s`), the stats under their column names.

## Deployment

Push to the `elkuku.dev` git remote (Plesk); `bin/deploy` runs in `web/` on the server after each pull, with Plesk's
PHP and Composer from `bin/deploy.env`. It turns maintenance mode on, removes the prod cache, runs `composer install`, the asset compiler and the migrations, and turns maintenance mode off again, but
only if `bin/console about` succeeds. If a step fails, the site stays in maintenance mode; fix the problem and deploy again.

While maintenance mode is on, `public/index.php` answers every request (the API too) with the static page
`templates/maintenance.html` (English, German and Spanish at once) and status 503, except requests from the
IP addresses or CIDR ranges given to `on`, e.g. your own, to check the site. Turn it on or off by hand, or show its status:

```shell
bin/maintenance on [IP|CIDR ...]
bin/maintenance off
bin/maintenance status
```

If maintenance mode was turned on with `bin/maintenance`, `bin/deploy` leaves it on.
`bin/deploy`, `bin/install`, `bin/start`, `bin/stop`, `bin/maintenance` and `bin/maintenance.php`
come from [elkuku/symfony-utils](https://github.com/elkuku/symfony-utils); don't edit them here: project-specific deploy
steps go into `bin/deploy.pre`, `bin/deploy.pre-migrate` or `bin/deploy.post`. `bin/deploy`, `bin/install`, `bin/start` and `bin/stop` run the scripts of that package from `vendor/`, so `composer update elkuku/symfony-utils` updates them (a new deploy script takes effect one deploy later). Only when a release changes the stubs or the maintenance scripts, get them with `composer recipes:install elkuku/symfony-utils --force --reset`.

## Testing

```shell
make tests
```

Runs PHPUnit, PHPStan, Rector (dry run) and PHP-CS-Fixer.

## Check for updates
Check for outdated PHP deps, recipes and assets.

```shell
composer check
```

## Database

![Database Diagram](assets/docs/database.svg)

You can create this with 

```shell
composer db-diagram
```

----

Happy coding `=;)`
