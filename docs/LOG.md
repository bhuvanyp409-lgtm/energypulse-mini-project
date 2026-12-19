# Build log

One entry per day: what was built, what was learned, one bug or question.

## Day 1: Spring Boot project and Homes API

- **Built:** Maven project on Spring Boot 4.2 and Java 17. Homes CRUD API with controller, service and repository layers, request and response DTO records, Bean Validation and a global exception handler. 13 tests (6 service unit tests, 7 MockMvc API tests).
- **Learned:** constructor injection; why the service depends on a `HomeRepository` interface; `ConcurrentHashMap` and `AtomicLong` for thread-safe ids; 201 + `Location` for create, 204 for delete; `@Valid` + `@RestControllerAdvice` for clean errors.
- **Bug / note:** Spring Boot 4 moved `@AutoConfigureMockMvc` to `org.springframework.boot.webmvc.test.autoconfigure`, and the web starter is now `spring-boot-starter-webmvc`. Tutorials still show the Boot 3 names.
- **Next (Day 2):** meter readings for each home.

## Day 1 (extra): clear folders and a Java-made web page

**Built**
- Moved every class into a folder for its layer: `controller/`, `service/`, `repository/`, `model/`, `dto/`, `exception/`, `config/`.
- First web page, `/`, made in Java with Spring MVC and Thymeleaf and styled with CSS. It lists homes, adds one from a form, deletes one, and shows form errors next to the field. No JavaScript.

**Learned**
- `@Controller` returns a page name; `@RestController` returns JSON. Both use the same `HomeService`.
- Post/Redirect/Get: after a form is saved, redirect, so refreshing doesn't send it twice. Flash attributes carry the "Added My flat." message across that redirect.

**Bug / note**
- After adding a home the browser got a 404. Tomcat had put `;jsessionid=...` in the redirect URL, and Spring rejects that. Fixed with `server.servlet.session.tracking-modes=cookie`. MockMvc tests didn't catch it; trying the real page did.
