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
 FR3  Process CANCEL events, reversing the trade with the same correlation ID.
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
 NFR9  Maintainability          Layered code, with the API document
                                generated from the code.
 NFR10 Security                 Only health, metrics, swagger and
                                evidence are exposed by Actuator, and errors hide internal
                                details.

Out of scope: authentication, rate limiting, persistence, running more than one
instance, and limits on how much history is kept.


ASSUMPTIONS AND RATIONALE
-------------------------

Storage
- The problem statement says the data is kept in memory, and not in a database
  or in the file system. An in-memory database such as H2 is still a database
  engine, even though it only lives in RAM, so it is read as falling under the
  same exclusion as files and is not used. Plain Java collections (HashMaps and
  lists) are data in memory under any reading of the statement.
- Because the storage sits behind the PositionBookRepository interface, a
  persistent implementation could replace it later without any change to the
  service or the controller.

Processing events
- A request holds many events, because the examples are event streams. The
  number is limited, and a request body that is far larger is rejected before
  it is fully read. The limit stops one request from holding the lock for long.
- Events are applied in order, and either all of them or none. A client never
  has to work out which half of a request was applied. If any one event is
  invalid, the whole request is rejected and the valid events in it are not
  applied either.
- The problem statement does not say what the endpoint that processes events
  should return. Its examples show an output of positions, each with the events
  behind it, so the response gives that. It holds the positions the request
  touched, in the order they were first touched, and not the whole book. In
  every example the two are the same, because each stream starts from an empty
  book.

Correlation IDs, order numbers and cancels
- The ID sent with each event is a correlation ID. It is chosen by the client,
  kept exactly as sent and never rewritten, so it can be used to trace an
  event back to the system that sent it.
- Each event also gets an order number, assigned by the server in the order
  events are applied (1, 2, 3 and so on, with no gaps). It is a label for the
  order of events, and nothing is looked up by it. It is separate from the
  correlation ID, which can repeat because a CANCEL uses the ID of the trade it
  cancels. Trades are assumed to arrive one after another, as this is not a
  high frequency system, so one number per event is enough to give a total
  order. In the JSON it is the field "orderNumber".
- A BUY or SELL needs an unused correlation ID, so a retried request cannot
  count a trade twice.
- A CANCEL uses only the correlation ID, because its other fields are
  meaningless.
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
- Unknown fields are rejected, so a misspelt field name is not ignored.
- Reading is strict about types: an account or security sent as a number or a
  boolean is rejected instead of being read as text, in the same way as a
  quantity sent as text.


WHAT HAS BEEN DONE
------------------

 1. Project setup: Maven project generated with Spring Initializr.
 2. API classes: the request and response classes are written by hand in the
    api package, with validation rules and OpenAPI annotations. The service
    owns the API, so the code is the source of truth.
 3. API document: springdoc generates the OpenAPI document from the controller
    and those classes, at /v3/api-docs. A test checks what it promises, so the
    document cannot drift from the code. The version comes from the pom.
 4. Layered design: controller, mapper, service, business rules, repository and
    domain model are separate.
 5. Business logic: one handler covers BUY and SELL, another covers CANCEL.
    Changes are staged first and saved only if every event succeeds.
 6. Error handling: errors use the RFC 9457 problem format with a clear reason.
    Unexpected errors give a generic message, and the detail is logged.
 7. Tests: unit and API tests cover the four sample event streams, cancel and
    trade rules, input validation and concurrent requests.
 8. Coverage: JaCoCo measures it, and the build fails below 95% for lines or
    90% for branches.
 9. Logging: each applied trade, the resulting position with its drilldown, and
    the reason for a rejected request.
10. Performance: a constant time history snapshot replaced a full copy made
    while holding the lock. In a simple benchmark, a write at 100,000 events
    went from about 268 to 2 microseconds.
11. Leak check: under repeated load with a 256 MB heap, two problems were found
    and fixed. A single 293 KB request ran the application out of memory, so
    requests are now limited while they are read. Memory grew with each unknown
    URL, so static file handling is switched off. Heap use then stayed flat.


API
---

The trade endpoints are under /api/v1 and use JSON. Errors use the problem format
(RFC 9457), described under "Errors" below.

Endpoint summary

  Method  Path                                       Purpose
  ------  -----------------------------------------  ---------------------------------
  POST    /api/v1/trade-events                       Apply a batch of BUY, SELL and
                                                     CANCEL events
  GET     /api/v1/positions/{account}/{security}     Read one position with its events

Other endpoints

  /actuator/swagger     HTML page linking to Swagger UI and the OpenAPI document
  /actuator/evidence    HTML page with the test evidence: the four sample streams
                        and the quantity and cancel rules, as run on the application
  /swagger-ui/index.html  Swagger UI, to try the API from a browser
  /v3/api-docs          OpenAPI document, generated from the code
  /actuator/health      Health check
  /actuator/metrics     Metrics

POST /api/v1/trade-events
  Applies a list of events in the order given, all or nothing. The request
  needs Content-Type: application/json and holds 1 to 1,000 events.

  Each event in the request:

    Field          Type     Rules
    -------------  -------  -----------------------------------------------------
    correlationId  number   Required, 1 or more. Chosen by the client and kept as
                            sent. A BUY or SELL needs one not used before. A CANCEL
                            names the BUY or SELL it cancels.
    action         text     Required: BUY, SELL or CANCEL.
    account        text     Required. 1 to 64 characters of letters, digits, dot,
                            underscore or hyphen, starting with a letter or digit.
                            Case sensitive.
    security       text     Same rules as account.
    quantity       number   Whole number, 1 or more, required for BUY and SELL.
                            Ignored for CANCEL. Decimals and text are rejected.

  Unknown fields are rejected.

  Example request (the fourth sample stream):

    [
      {"correlationId":21,"action":"BUY","account":"ACC1","security":"SEC1","quantity":100},
      {"correlationId":21,"action":"CANCEL","account":"ACC1","security":"SEC1"},
      {"correlationId":22,"action":"BUY","account":"ACC1","security":"SEC1","quantity":5}
    ]

  Example response, 200. The CANCEL event is recorded against the original
  trade's account and security, with quantity 0. Each event carries its order
  number, assigned by the server.

    {"positions":[{
      "account":"ACC1","security":"SEC1","quantity":5,
      "events":[
        {"orderNumber":1,"correlationId":21,"action":"BUY","account":"ACC1","security":"SEC1","quantity":100},
        {"orderNumber":2,"correlationId":21,"action":"CANCEL","account":"ACC1","security":"SEC1","quantity":0},
        {"orderNumber":3,"correlationId":22,"action":"BUY","account":"ACC1","security":"SEC1","quantity":5}
      ]}]}

  Responses

    Status  When
    ------  -------------------------------------------------------------------
    200     Every event was applied.
    400     An event is invalid: a missing or wrong field, a quantity below 1, a
            CANCEL for a correlationId that was never used, or a quantity that
            would overflow. Nothing was applied.
    409     A BUY or SELL reused a correlationId, or a trade was cancelled twice.
            Nothing was applied.
    415     The body is not application/json.
    500     Unexpected error. The body gives no detail, which is only logged.

GET /api/v1/positions/{account}/{security}
  Returns the current quantity for the account and security, with every event
  that built it. The path values follow the same rules as in a request.

  Example: GET /api/v1/positions/ACC1/SEC1

    {"account":"ACC1","security":"SEC1","quantity":5,
     "events":[
       {"orderNumber":1,"correlationId":21,"action":"BUY","account":"ACC1","security":"SEC1","quantity":100},
       {"orderNumber":2,"correlationId":21,"action":"CANCEL","account":"ACC1","security":"SEC1","quantity":0},
       {"orderNumber":3,"correlationId":22,"action":"BUY","account":"ACC1","security":"SEC1","quantity":5}
     ]}

  Responses

    Status  When
    ------  -------------------------------------------------------------------
    200     The position exists. The quantity is negative for a short position.
    400     The account or security is not valid.
    404     No event has been recorded for that account and security.
    500     Unexpected error.

Errors
  Every error is application/problem+json with a status, a title and a detail.
  Validation errors also list each problem in "errors", with the position of
  the event in the request:

    {"title":"Bad Request","status":400,"detail":"Validation failed",
     "errors":["events[0].quantity: is not valid"]}

  Business rule errors give the reason in "detail":

    {"title":"Conflict","status":409,"detail":"Correlation id 1 has already been used"}


CODE LAYOUT (src/main/java/com/positionbook)
--------------------------------------------

  api/                  request and response classes, with OpenAPI annotations
  config/               API document title and version
  actuator/             the HTML page at /actuator/swagger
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

Results of running the sample streams on the running application, and the
rules for quantities, are shown at /actuator/evidence. The page is the file
src/main/resources/evidence/test-evidence.html.

"mvn verify" also writes the test results and coverage as HTML:
  target/reports/surefire.html        test results
  target/site/jacoco/index.html       coverage


KNOWN LIMITS
------------

- A response carries the full history of every touched position, so it grows
  with that history. This matches the sample output.
- The DEBUG log prints that history too. For heavier use, com.positionbook
  should be set to INFO.
- One lock serialises all requests. It is simple and makes each request atomic.
- History is kept without limit, at about 240 bytes per trade, and is lost on
  restart. The application runs as a single instance.
