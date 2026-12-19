# uptime-monitor

Still building this one.

Add the URLs you care about, and it checks them every minute or so. When one goes down you get a message on Telegram, Slack or email, and another when it's back up. Each team also gets a public status page they can share with their users.

It's multi-tenant: teams sign in through Keycloak and only ever see their own monitors. The checks run on Java 21 virtual threads, so a few thousand of them don't need a few thousand OS threads. Redis handles rate limits and keeps alerts from firing on every single failed check.

I'll host a live instance and link a status page here once it's running, along with k6 numbers for how many checks one instance handles.

Planned stack: Java 21, Spring Boot 3, Spring Security, Keycloak, Postgres, Flyway, Redis, Docker Compose, Testcontainers, GitHub Actions.
