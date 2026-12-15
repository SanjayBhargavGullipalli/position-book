POSITION BOOK
=============

A REST API that processes trade events (BUY, SELL, CANCEL) and returns the real
time position for a trading account and security. All data is held in memory.

Built with Java 21, Spring Boot 4.2 and Maven. The application runs with
"mvn spring-boot:run" on port 8080, and "mvn clean verify" builds it and runs
the tests.


FUNCTIONAL REQUIREMENTS
-----------------------

From the problem statement:

 FR1  Process BUY trade events, adding to the position.
 FR2  Process SELL trade events, taking from the position.
 FR3  Process CANCEL events, reversing the trade with the same event ID.
 FR4  Keep one position per trading account and security.
 FR5  Keep the details of all events behind each position.
 FR6  Retrieve a position by trading account and security, through a REST API.


NON-FUNCTIONAL REQUIREMENTS
---------------------------

From the problem statement:

 NFR1  Java REST API            Spring Boot 4.2 on Java 21.
 NFR2  In memory storage        No database or files for position data.
 NFR3  Input validation         Invalid requests get a 400 or 415 with a
                                reason, and change nothing.
 NFR4  High test coverage       About 99% of lines, 100% of branches, enforced by
                                the build.

Design goals added for this solution:

 NFR5  Thread safety            Parallel requests lose no trades, and readers
                                never see half a request.
 NFR6  Atomicity                A request is applied in full or not at all.
 NFR7  Performance              Time holding the lock does not grow with the
                                history. Response size still does.
 NFR8  Observability            Logs, plus health and metrics endpoints.
 NFR9  Maintainability          Layered code, with the API contract as the
                                source of the request and response classes.
 NFR10 Security                 Only health and metrics are exposed by
                                Actuator, and errors hide internal details.

Out of scope: authentication, rate limiting, persistence, running more than one
instance, and limits on how much history is kept.


ASSUMPTIONS AND RATIONALE
-------------------------

Processing events
- A request holds 1 to 1,000 events, because the examples are event streams.
  A request body that is far larger is rejected before it is fully read.
  The upper limit stops one request from holding the lock for long.
- Events are applied in order, and either all of them or none. A client never
  has to work out which half of a request was applied. If any one event is
  invalid, the whole request is rejected and the valid events in it are not
  applied either.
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

Security and traffic control
- Authentication and rate limiting are not implemented in the application. They
  are assumed to be handled by the API gateway or load balancer in front of it.

Quantities and identifiers
- The problem statement gives no minimum quantity. A BUY or SELL needs a whole
  quantity of 1 or more. The reasons:
    - Zero trades nothing and would only add a meaningless line to the history.
    - A negative quantity would make BUY -50 act as a SELL of 50, and SELL -50
      act as a BUY of 50, giving two ways to say the same thing. The direction
      comes only from the action, and a SELL is how a position is reduced.
    - The same rules apply to SELL: SELL 0, SELL -50, SELL 0.5 and SELL "5"
      are all rejected with 400, and a request holding any of them is rejected
      as a whole.
    - Decimals and numbers sent as text are rejected instead of being
      converted, because the examples use whole numbers only. Quantities with
      decimals would need a different type.
  A CANCEL needs no quantity, because its quantity is meaningless.
- Selling more than is held is allowed, so a position can be negative. This is
  a short position, which is normal for an investment bank. Permission to short
  is assumed to be checked before a trade reaches the position book. It also
  means a BUY that was already partly sold can still be cancelled.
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
 8. Coverage: JaCoCo measures about 99% for lines and 100% for branches. The build fails
    below 95% for lines or 90% for branches.
 9. Logging: each applied trade, the resulting position with its drilldown, and
    the reason for a rejected request.
10. Performance: a constant time history snapshot replaced a full copy made
    while holding the lock. In a simple benchmark, a write at 100,000 events
    went from about 268 to 2 microseconds.
11. Leak check: under repeated load with a 256 MB heap, two problems were found
    and fixed. A single 293 KB request ran the application out of memory, so
    requests are now limited while they are read. Memory grew with each unknown
    URL, so static file handling is switched off. Heap use then stayed flat.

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

  constants/            API paths, limits and error messages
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
- History is kept without limit, at about 240 bytes per trade, and is lost on
  restart. The application runs as a single instance.
- The application has no authentication or rate limiting of its own, so it
  should not be exposed directly to clients.


CHECKING MEMORY AND REQUEST LIMITS
----------------------------------

Start the application with a small heap:

  mvn clean package
  java -Xmx256m -jar target/position-book-0.0.1-SNAPSHOT.jar

Measure memory and threads from a second terminal, before and after sending
load. "jps -l" shows the process ID (pid) of the jar.

  jps -l
  jcmd <pid> GC.run
  jcmd <pid> GC.heap_info
  jcmd <pid> Thread.print
  jcmd <pid> GC.class_histogram

Check that an oversized request is rejected (Git Bash). The expected result is
status 400 and a short message.

  python -c "print('[' + ','.join(['{}'] * 100000) + ']')" > big.json
  curl -s -w ' [%{http_code}]\n' -H 'Content-Type: application/json' --data-binary @big.json http://localhost:8080/api/v1/trade-events
  rm big.json
