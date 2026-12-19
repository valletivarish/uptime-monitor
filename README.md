# Multi-Tenant SaaS API

A production-style Spring Boot API that serves many isolated tenants (organisations) from one deployment, built around security, API design and measured performance.

> Status: in progress.

## Architecture (planned)

```
 client ──▶ Keycloak (OAuth2 / OIDC) ──JWT──▶ ┌──────────────────────────┐
                                               │  multitenant-saas-api    │
                                               │  Spring Security + RBAC  │
                                               │  tenant resolution       │
                                               └─┬───────┬───────┬──────┬─┘
                                                 ▼       ▼       ▼      ▼
                                           PostgreSQL  Redis  Elastic-  S3
                                           (per-tenant (cache, search  (files,
                                            isolation) rate    index   LocalStack)
                                                       limits)
```

## Key engineering problems

- **Multi-tenancy**: tenant resolved from the JWT, data isolation enforced on every query
- **Security**: OAuth2 resource server, role-based access control, method-level authorisation
- **Performance**: Redis caching and per-tenant rate limiting, load-tested with k6 (before/after numbers here)
- **Search**: full-text search with Elasticsearch
- **Batch**: scheduled tenant reports with Spring Batch
- **API design**: versioning, pagination, RFC 7807 error responses, OpenAPI docs

## Stack

Java 21 · Spring Boot 3 · Spring Security · Keycloak · PostgreSQL · Flyway · Redis · Elasticsearch · Spring Batch · AWS S3 (LocalStack) · OpenAPI · Docker Compose · JUnit 5 · Testcontainers · k6 · GitHub Actions
