# multitenant-saas-api

Still building this one.

A single Spring Boot API that several companies (tenants) share, where each one only ever sees its own data. Login goes through Keycloak, and the tenant comes from the JWT, so nobody can ask for another tenant's records by changing an id in the URL.

Other things I want to get right here: Redis caching and per-tenant rate limits, search with Elasticsearch, file uploads to S3 (LocalStack locally), and a few report jobs with Spring Batch. I'll load test it with k6 and put the before/after numbers in this README.

Planned stack: Java 21, Spring Boot 3, Spring Security, Keycloak, Postgres, Flyway, Redis, Elasticsearch, Docker Compose, Testcontainers.
