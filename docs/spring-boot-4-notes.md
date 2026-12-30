# Spring Boot 4 notes

Most tutorials still use Spring Boot 3. Differences found so far:
- The web starter is `spring-boot-starter-webmvc` (was `spring-boot-starter-web`), and its test starter is `spring-boot-starter-webmvc-test`.
- `@AutoConfigureMockMvc` is in `org.springframework.boot.webmvc.test.autoconfigure`.
- `@MockitoBean` replaces `@MockBean`.
- Status 413 is `HttpStatus.CONTENT_TOO_LARGE`; tutorials use the older name `PAYLOAD_TOO_LARGE`.
- springdoc needs version 3; version 2 is for Spring Boot 3.
- Flyway needs `spring-boot-starter-flyway`. With only `flyway-core`, as in older tutorials, migrations don't run at startup.
