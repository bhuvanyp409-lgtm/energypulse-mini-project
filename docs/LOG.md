# Build log

One entry per day: what was built, what was learned, one bug or question.

## Day 1: Spring Boot project and Homes API

- **Built:** Maven project on Spring Boot 4.2 and Java 17. Homes CRUD API with controller, service and repository layers, request and response DTO records, Bean Validation and a global exception handler. 13 tests (6 service unit tests, 7 MockMvc API tests).
- **Learned:** constructor injection; why the service depends on a `HomeRepository` interface; `ConcurrentHashMap` and `AtomicLong` for thread-safe ids; 201 + `Location` for create, 204 for delete; `@Valid` + `@RestControllerAdvice` for clean errors.
- **Bug / note:** Spring Boot 4 moved `@AutoConfigureMockMvc` to `org.springframework.boot.webmvc.test.autoconfigure`, and the web starter is now `spring-boot-starter-webmvc`. Tutorials still show the Boot 3 names.
- **Next (Day 2):** meter readings for each home.
