POSITION BOOK
=============

A REST API that processes trade events (BUY, SELL, CANCEL) and returns the real
time position for a trading account and security. All data is held in memory.

Built with Java 21, Spring Boot 4.2 and Maven. The application runs with
"mvn spring-boot:run" on port 8080, and "mvn clean verify" builds it and runs
the tests.


ASSUMPTIONS AND RATIONALE
-------------------------

Processing events
- A request holds 1 to 1,000 events, because the examples are event streams.
  The upper limit stops one request from holding the lock for long.
- Events are applied in order, and either all of them or none. A client never
  has to work out which half of a request was applied.
- The problem statement defines no response for processing events, so every
  position the request touched is returned with its events, like the output in
  the examples.

Trade IDs and cancels
- A BUY or SELL needs an unused trade ID, so a retried request cannot count a
  trade twice.
- A CANCEL uses only the trade ID, because its other fields are meaningless.
- A cancel for an unknown ID is rejected (400), as is a second cancel of the
  same trade (409).
- A cancelled trade stays in the history, followed by the CANCEL with
  quantity 0.

Quantities and identifiers
- A BUY or SELL needs a whole quantity of 1 or more. Decimals and numbers sent
  as text are rejected instead of being converted.
- Selling more than is held is allowed, so a position can be negative.
- Account and security identifiers are case sensitive: 1 to 64 characters,
  starting with a letter or digit, then letters, digits, dot, underscore or
  hyphen.
- Unknown fields are rejected, so a misspelt field name is not ignored.


WHAT HAS BEEN DONE
------------------

 1. Project setup: Maven project generated with Spring Initializr.
 2. API contract first: both endpoints and their errors are described in
    src/main/resources/swagger/json/position_book_swaggerv1.json
 3. Generated classes: openapi-generator-maven-plugin creates the request and
    response classes from that file.
 4. Layered design: controller, mapper, service, business rules, repository and
    domain model are separate.
 5. Business logic: one handler covers BUY and SELL, another covers CANCEL.
    Changes are staged first and saved only if every event succeeds.
 6. Error handling: errors use the RFC 9457 problem format with a clear reason.
    Unexpected errors give a generic message, and the detail is logged.
 7. Tests: unit and API tests cover the four sample event streams, cancel and
    trade rules, input validation and concurrent requests.
 8. Coverage: JaCoCo measures about 98% for lines and branches. The build fails
    below 95% for lines or 90% for branches.
 9. Logging: each applied trade, the resulting position with its drilldown, and
    the reason for a rejected request.
10. Performance: a constant time history snapshot replaced a full copy made
    while holding the lock. In a simple benchmark, a write at 100,000 events
    went from about 268 to 2 microseconds.

Spring Boot Actuator is included, with only health and metrics exposed.


API
---

POST /api/v1/trade-events
  Applies a list of events. Responses: 200, 400, 409, 415, 500.

GET /api/v1/positions/{account}/{security}
  Returns one position and its events. Responses: 200, 400, 404, 500.

Example request:

  [
    {"id":21,"action":"BUY","account":"ACC1","security":"SEC1","quantity":100},
    {"id":21,"action":"CANCEL","account":"ACC1","security":"SEC1","quantity":0},
    {"id":22,"action":"BUY","account":"ACC1","security":"SEC1","quantity":5}
  ]

After these events, the position for ACC1 / SEC1 is 5.


CODE LAYOUT (src/main/java/com/positionbook)
--------------------------------------------

  controller/           HTTP endpoints and input validation
  mapper/               converts between API classes and the domain model
  service/              locking and logging
  service/processing/   business rules, one handler per kind of event
  repository/           in memory storage
  model/                domain records
  exception/            errors and how they become responses

A request flows from controller to service to handler to repository.


TEST EVIDENCE
-------------

Results of running the sample streams by hand are in docs/Test-Evidence.docx


KNOWN LIMITS
------------

- A response carries the full history of every touched position, so it grows
  with that history. This matches the sample output.
- The DEBUG log prints that history too. For heavier use, com.positionbook
  should be set to INFO.
- One lock serialises all requests. It is simple and makes each request atomic.
- History is kept without limit and is lost on restart, and the application
  runs as a single instance.
- There is no authentication.
