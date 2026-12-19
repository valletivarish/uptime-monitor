# uptime-monitor

Add the URLs you care about and it checks them on a schedule. When one goes down you get a message on Slack (or any webhook) and an email, and another when it's back up. Each team also gets a public status page it can share with its users.

Several teams can use one deployment. Each signs up separately and only ever sees its own monitors.

![Dashboard](docs/1-dashboard.jpg)

<details>
<summary>More screenshots</summary>

![Monitor detail](docs/2-monitor-detail.jpg)

The public status page, no login needed:

![Status page](docs/3-public-status-page.jpg)

</details>

## Running it

You need Docker.

```bash
docker compose up --build
```

- Dashboard: http://localhost:3003 (register a team to get started)
- API: http://localhost:8080 (Swagger UI at `/swagger-ui.html`, metrics at `/actuator/prometheus`)
- Mailpit, to see alert emails: http://localhost:8025

Add a monitor for something that's up (`https://example.com`) and one that isn't (`http://localhost:9/`). Within a minute the second one goes down, an incident opens, an email shows up in Mailpit, and the dashboard updates without a refresh. Your public page is at `/status/<your-team-slug>`.

## How it works

**Checks.** A scheduler runs every 5 seconds, finds monitors whose `next_check_at` has passed, and runs each check on its own virtual thread with `java.net.http.HttpClient`. Thousands of checks waiting on slow sites cost almost nothing in threads.

**Running more than one instance.** Before a check runs, the instance takes a Redis lock for that monitor (`SET check-lock:{id} 1 NX PX 25000`). Only one instance gets it. The lock isn't deleted afterwards. It expires by itself, which stops a second instance that read the monitor as due a moment earlier from checking it again. That works because checks time out within 20s and the shortest interval is 30s.

**Not flapping.** A single failed check is often a network blip, so a monitor only goes DOWN after two failures in a row, and comes back UP after one success. This logic lives in `StatusTransition`, a small class with no I/O, and it's unit tested.

**Incidents and alerts.** Going DOWN opens an incident and coming back UP resolves it. Alerts go out only after the transaction commits, so nobody is told about a state that was rolled back. If an alert fails to send it's logged, and it never stops the check loop.

**Multi-tenancy.** Login returns a JWT that carries the user's team id. Every monitor query filters by that team id, so asking for another team's monitor returns 404 (not 403, which would confirm it exists). There's an integration test for this.

**Status page.** `GET /api/public/status/{slug}` needs no login and is cached in Redis for 30 seconds, so a busy status page doesn't hit the database on every request.

**Live dashboard.** The browser holds a Server-Sent Events connection and gets a `monitor-updated` event after each check. EventSource can't send headers, so that one endpoint accepts the token as a query parameter.

**Housekeeping.** Check results are kept for 30 days, and a nightly job deletes older ones. `check_results` is indexed on `(monitor_id, checked_at)`, which is what the uptime and chart queries use.

## Tests

```bash
cd backend && mvn verify
```

- `StatusTransitionTest`: the up/down rules, including flapping.
- `MonitorApiTest`: Postgres and Redis in Testcontainers. It checks tenant isolation (team B gets 404 on team A's monitor, no token gets 401). It also points a monitor at a local server that returns 500 twice, then 200, and checks the monitor goes DOWN, an incident opens and two alerts are sent, then it comes back UP and the incident is resolved. The public status page is covered too.

If Testcontainers can't find Docker on macOS, run with `DOCKER_HOST=unix:///var/run/docker.sock`.

## Deploying

The backend is a single jar in a non-root container, configured with environment variables (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `REDIS_HOST`, `JWT_SECRET`, `MAIL_HOST`, `MAIL_PORT`, `CORS_ORIGINS`). On AWS I'd run it on EC2 or Elastic Beanstalk with RDS PostgreSQL and ElastiCache Redis, keep `JWT_SECRET` and the DB password in Parameter Store, and ship logs to CloudWatch.

## What I'd add next

- Blocking private IP ranges for monitor URLs (SSRF). Right now a user could point a monitor at an internal address.
- Live updates only reach browsers connected to the instance that ran the check. With several instances I'd publish updates through Redis pub/sub.
- Inviting more users to a team, and roles within it.

## Stack

Java 21, Spring Boot 3.5, Spring Security with JWT, Spring Data JPA, PostgreSQL, Flyway, Redis (locks and cache), Spring Mail, Micrometer/Prometheus, springdoc OpenAPI, JUnit 5, Mockito, Testcontainers, React 18 with Vite, Docker Compose, GitHub Actions.
