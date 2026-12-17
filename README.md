# SupportHub: companion code for *Spring Boot 4 and Spring AI: The Complete Reference*

SupportHub is a customer-support help desk built step by step through the book. Every
numbered listing in the book is copied from this project by the book's build.

## Requirements

- JDK 21 or 25 (the code compiles with `release 21`)
- Docker, for the Testcontainers tests (MongoDB, Cassandra, RabbitMQ, Kafka, PostgreSQL)
- Maven is optional: use the included wrapper (`./mvnw`, or `mvnw.cmd` on Windows)

## Build and test

```text
./mvnw test                          # all modules
./mvnw -pl supporthub-app test       # one module
./mvnw -pl supporthub-app spring-boot:run
```

No test calls a paid AI service. The evaluation tests in `supporthub-ai` run only with
`SUPPORTHUB_RUN_EVALUATIONS=true` and a valid `OPENAI_API_KEY`.

## Modules

| Module | Chapters | Contents |
|---|---|---|
| `first-app` | 2 | The smallest useful Spring Boot web application |
| `container-examples` | 3 | Beans, injection, scopes, lifecycle, proxies, a custom auto-configuration |
| `supporthub-app` | 4-6, 8-14, 22-24 | The main web application and REST API, Dockerfile and Kubernetes manifests |
| `jdbc-examples` | 5 | JdbcClient and Spring Data JDBC |
| `nosql-examples` | 7 | MongoDB and Cassandra |
| `auth-server` | 12 | OAuth 2 authorization server (port 9000) |
| `billing-client` | 12 | OAuth 2 client credentials with an HTTP service interface |
| `messaging-examples` | 13 | RabbitMQ and Kafka |
| `supporthub-reactive` | 15-17 | Reactor, WebFlux, R2DBC and RSocket |
| `supporthub-ai` | 18-21 | Spring AI features and an MCP server |

## Demo accounts (development profile only)

| Email | Password | Role |
|---|---|---|
| `carla@customer.example` | `demo-customer-pass` | CUSTOMER |
| `arjun@supporthub.example` | `demo-agent-pass` | AGENT |
| `ada@supporthub.example` | `demo-admin-pass` | ADMIN |

These accounts are created by a development-only Flyway migration (`db/demo`) and never
exist with the `prod` profile.

## Versions

Spring Boot 4.2.0, Spring Framework 7.1.0, Spring Security 7.2.0, Spring AI 2.1.0.
See the book's "Conventions and Companion Code" section and Appendix A for the full list
and the verification record.

## Differences with newer releases

None recorded yet. If a newer minor release changes behaviour shown in the book, the
difference will be listed here.

## Feedback and errata

Found a mistake in the book or the code? Open an issue at
https://github.com/raj-ansh/springboot4-springai-complete-reference/issues

## Licence

The companion code is licensed under the Apache License, Version 2.0; see `LICENSE`.
You may use it in your own projects under those terms. The book's text is not covered
by this licence.
