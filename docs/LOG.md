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

## Day 2: meter readings for each home

- **Built:** `MeterReading` record (time, kW). `POST /api/homes/{id}/readings` takes a JSON list and replies 201 with how many were added and replaced; `GET /api/homes/{id}/readings?from=&to=` returns them oldest first. Deleting a home deletes its readings. New web page `/homes/{id}/readings`: a table of readings, a date filter (a plain GET form) and a form to add one reading, linked from the homes list. 45 tests (28 new).
- **Learned:** a record is a class for data that never changes; Java writes the constructor, getters, `equals` and `hashCode`. `LocalDateTime` has no time zone, which fits a meter's own clock. `ConcurrentSkipListMap` is a sorted, thread-safe map: readings come back in time order, `subMap(from, to)` gives a date range, and the time as key means a repeated time overwrites instead of duplicating. `Optional` says "there may be no value" (a home with no readings has no first reading) instead of returning null. `List<@Valid ReadingRequest>` uses a generic type to check every item in the list. Status codes: 201 for created, 400 for a mistake the client can fix (reversed dates, negative kW), 404 for an unknown home, 200 with `[]` for a range that simply has no readings.
- **Bug / note:** validation inside a JSON list doesn't raise `MethodArgumentNotValidException` like Day 1's single object. Spring 7 runs it as method validation and throws `HandlerMethodValidationException`, which fell into the 500 handler until it got its own handler. The error now names the item: `"[1].kw": "Power can't be negative."`. Also, `to=2025-01-01` has to mean the whole of 1 January, so the search ends at the start of 2 January.
- **Next (Day 3):** the overview: average kW for each hour, busiest and quietest hour, with streams and `Collectors.groupingBy`.
