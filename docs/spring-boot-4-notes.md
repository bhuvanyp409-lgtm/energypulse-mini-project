# Spring Boot 4 notes

Most tutorials still use Spring Boot 3. Differences found so far:
- The web starter is `spring-boot-starter-webmvc` (was `spring-boot-starter-web`), and its test starter is `spring-boot-starter-webmvc-test`.
- `@AutoConfigureMockMvc` is in `org.springframework.boot.webmvc.test.autoconfigure`.
- `@MockitoBean` replaces `@MockBean`.
