# Flyway migrations

Drop SQL files here named `V<N>__<snake_case_description>.sql` (e.g. `V2__add_user_phone.sql`).

## How it works in this template

| Profile | `ddl-auto` | Flyway | What runs |
|---|---|---|---|
| `local` | `validate` | enabled | Flyway applies `V1__…` (and later) on H2; Hibernate validates entities match. |
| `dev` / `stg` / `prod` | `validate` | enabled | Same — Flyway owns the schema; Hibernate only validates. |

`V1__create_users_and_event_publication.sql` ships with the sample User domain and Modulith outbox tables. Replace or extend it when you start a real project.

## Conventions

- File name: `V<N>__<description>.sql` where `<N>` is a strictly increasing integer. Use `V0001__`, `V0002__`, ... if you want zero-padded sort.
- One change per migration. Easier to roll back, easier to review.
- Never edit a migration after it's been applied to a shared environment. If you need to fix it, write `V<N+1>__fix_<...>.sql`.
- For destructive changes (drop table/column), squash into a deliberate migration and coordinate with the team — Flyway has no automatic rollback.

## When you start a real project on this template

1. Remove the sample `User` domain (controller / service / facade / entity / etc.) **OR** keep it.
2. Either edit `V1` before first shared deploy, or add `V2__…` for your next schema change.
3. After that, every schema change = a new `V<N+1>__*.sql` file in this directory.

## Repeatable migrations (`R__*.sql`)

Flyway also supports repeatable migrations (views, stored procedures). File name starts with `R__`. They re-run whenever their checksum changes. Not used in this template yet — add if you need them.

## Reference

- Spring Boot Flyway support: https://docs.spring.io/spring-boot/reference/data/sql.html#data.sql.migration.flyway
- Flyway naming: https://documentation.red-gate.com/flyway/flyway-concepts/migrations
