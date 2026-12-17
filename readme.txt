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
 NFR10 Security                 Only health, metrics, swagger and evidence
                                are exposed by Actuator, and errors hide
                                internal details.


SCOPE
-----

In scope
- Processing BUY, SELL and CANCEL events and keeping a position per account and
  security, with the history of events behind it.
- Reading a position by account and security.
- Input validation, clear errors, logging, tests with coverage, and API
  documentation generated from the code.
- Safe handling of parallel requests inside one running instance.

Out of scope
- Authentication and rate limiting (see "Security and traffic control").
- Persistence (see "Storage").
- Running more than one instance. Each instance would have its own memory and
  its own lock, so positions would differ between instances.
- Limits on how much history is kept for a position.
- Trade rules beyond the problem statement, such as prices, settlement or
  checks on who may sell short.


ADDITIONAL FEATURES (BEYOND THE PROBLEM STATEMENT)
--------------------------------------------------

The problem statement asks for the trade API, in memory storage, validation,
tests and this readme. These were added on top. The documentation and
Actuator pages can be removed without affecting the core API. The ID checks and
the strict reading are stricter forms of the input validation that is asked for.

  Addition                          Purpose
  --------------------------------  --------------------------------------------
  Swagger UI and OpenAPI document   Lets a reader try and read the API from a
  (/swagger-ui/index.html,          browser. Generated from the code.
  /v3/api-docs)
  /actuator/swagger page            One page linking to the two above.
  /actuator/evidence page           Shows the four sample streams as run on the
                                    application, with the output in the form of
                                    the problem statement.
  /actuator/health and              Health check and metrics for operations.
  /actuator/metrics
  Correlation ID checks             An ID used by a different trade gives 409. The
                                    same trade sent again is a replay, accepted and
                                    not applied twice, so a retry is safe.
  Strict JSON reading               Unknown fields, duplicate keys, decimals and
                                    numbers sent as text are rejected, and request
                                    size is limited.
  Error format (RFC 9457)           One standard shape for every error.
  Audit logging                     Each applied trade, the resulting position
                                    and the reason for a rejected request.
  Coverage gate                     The build fails below 95% of lines or 90% of
                                    branches.
  CODEOWNERS file                   Names the owner of the repository.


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
- Trades are assumed to arrive one after another, as this is not a high
  frequency system, so one lock around the position book is enough.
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

Correlation IDs and cancels
- The ID sent with each event is a correlation ID. It is chosen by the client,
  kept exactly as sent and never rewritten, so it can be used to trace an
  event back to the system that sent it.
- A CANCEL repeats the ID of the trade it cancels, as the problem statement
  defines it, so the ID identifies a trade and not a single event.
- A BUY or SELL needs an unused correlation ID. An ID used by a different
  trade (another action, account, security or quantity) gives 409.
- A BUY or SELL identical to one already saved is a replay, for example a retry
  after a lost response. It is accepted with 200, applied once only, and the
  response shows the position as it stands. A client can therefore retry any
  request without telling a retry from a clash. Only a trade saved by an earlier
  request can be replayed: the same trade twice in one request is still a 409.
  A repeated CANCEL stays a 409, because a second cancel is refused by rule.
- A CANCEL finds its trade by correlation ID, and its account and security must
  match that trade, otherwise it is rejected with 400, so a cancel aimed at the
  wrong position is not applied silently. Its quantity is meaningless and ignored.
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


DESIGN
------

Data in memory
  The repository keeps three structures, all plain Java collections:

    ledgers        HashMap  PositionKey (account + security) -> Ledger
    trades         HashMap  correlationId -> the BUY or SELL with that ID
    cancelledIds   HashSet  correlationIds that have been cancelled

  A Ledger holds the current quantity and the events behind the position, in
  an append only list. Reading a position needs no copy of that list: it
  returns a read only view of the events added so far, and later additions
  cannot change that view. Looking a position up by account and security, and
  looking a trade up by correlation ID, are both constant time.

  Example after BUY 100 (ID 21) on ACC1/SEC1:

    trades         21 -> BUY 100 ACC1/SEC1
    cancelledIds   (empty)
    ledgers        ACC1/SEC1 -> quantity 100, events [21 BUY 100]

How a request is applied
  1. The controller reads and validates the JSON. Anything invalid is rejected
     here with 400 or 415, before the business rules run.
  2. The mapper builds domain requests, and the service takes the lock.
  3. A TradeBatch is created for the request. It holds the changes of this
     request only: staged trades and cancellations (in a CorrelationIndex),
     staged quantities and staged events. It reads saved data through the
     repository but writes nothing to it. Handlers see it only through the
     TradeStaging interface.
  4. Each event goes to the handler for its action. BuySellHandler checks the
     quantity and that the ID is unused or a replay. CancelHandler checks that
     the trade exists, that the account and security match it, and that it is
     not cancelled yet. Because the batch is checked first, a
     CANCEL can cancel a BUY sent earlier in the same request.
  5. If every event passed, commit() saves all staged events to the repository
     in one go. If any event failed, an exception ends the request, the batch is
     discarded and the repository was never touched. This is why a request is
     all or nothing.
  6. Still under the lock, the service reads the positions the request touched.
     The lock is then released, the result is logged and the response is built.

  Handlers follow the Strategy pattern, one per kind of event. The service
  fails at start up if an action has no handler or has more than one, so
  neither can show up at run time. Handlers depend on the TradeStaging
  interface and not on TradeBatch, so a unit test can give them a small fake.
  The rule for what counts as a trade and what counts as a cancellation sits in
  one class, CorrelationIndex, which asks TradeAction.cancelsTrade().

Parallel requests and the lock
  The service holds one lock. Every write and every read runs inside it, so
  requests are handled one at a time. The lock is global and not per account or
  per security.

  Only the business rules and the map updates are inside the lock. Parsing,
  validation and mapping happen before it, and logging happens after it, so a
  slow client or a slow log write never holds up other requests.

  What this gives:
  - No lost updates. Two parallel BUYs on one position are applied one after the
    other, and the second reads the quantity the first wrote. 100 and 50 give
    150 in either order.
  - Different securities of the same account also queue. The result is
    correct, only throughput is limited.
  - A correlation ID can be used once. The check that it is unused and the
    saving happen under one lock, so of any number of requests racing with the
    same ID, one is applied. Identical ones are replays and get 200, different
    ones get 409. The same holds for racing
    CANCELs of one trade.
  - A reader never sees half a request, because GET takes the same lock.
  - A failing request cannot block others. Java releases a synchronized lock
    when an exception leaves the block, and nothing was saved before commit().
  - Plain HashMaps are safe, because every access is inside the lock, and
    synchronized also makes each thread see the latest values. No concurrent
    collections are needed.

  Why one lock and not one per position: a request can touch several positions
  and must stay all or nothing. Locking per position would need the locks to be
  taken in a fixed order to avoid deadlock, and a failure halfway would need an
  undo. The work inside the lock is a few map lookups, and trades are assumed
  to arrive one after another, so one lock is the simpler and safer choice. It
  can be revisited if the load grows.

Decisions and reasons
  Decision                         Reason
  -------------------------------  ----------------------------------------------
  POST for processing events       A request adds new events and is not an
                                   idempotent replace of a known resource, which
                                   is what PUT means. Repeating a request is
                                   safe anyway: an identical trade is a replay
                                   and is not applied twice.
  Client correlation ID as the     The client's ID stays the source of truth and
  only ID, no server generated     can be traced across systems. The order of
  key                              events is the order in the history. A
                                   server number would add a second ID to
                                   explain and no information the history
                                   does not already hold.
  Code first API                   The service owns the API, so the classes
                                   come first and the OpenAPI document is
                                   generated from them. A test checks the
                                   document against the code.
  Staged batch, then commit        Gives all or nothing without needing undo.
                                   Nothing is saved until every event passed.
  Handlers per action              A new kind of event is a new handler, with no
                                   change to the service.
  Plain collections, repository    Meets "in memory, not in a database". The
  behind an interface              interface lets a persistent store replace it
                                   without touching the service.
  Append only history with a       Reading a position does not copy its whole
  read only view                   history while the lock is held. At 100,000
                                   events a write went from about 268 to 2
                                   microseconds in a simple benchmark.
  Problem format for errors        RFC 9457 is a standard, and clients can read
                                   status, title and detail the same way for
                                   every error.
  Only needed Actuator endpoints   Endpoints such as env and heapdump can leak
                                   internal data, so only health, metrics,
                                   swagger and evidence are exposed, and all
                                   others are switched off.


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
10. Performance: the history snapshot is constant time (see Design).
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
  needs Content-Type: application/json and holds 1 to 5,000 events.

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
  trade's account and security, with quantity 0.

    {"positions":[{
      "account":"ACC1","security":"SEC1","quantity":5,
      "events":[
        {"correlationId":21,"action":"BUY","account":"ACC1","security":"SEC1","quantity":100},
        {"correlationId":21,"action":"CANCEL","account":"ACC1","security":"SEC1","quantity":0},
        {"correlationId":22,"action":"BUY","account":"ACC1","security":"SEC1","quantity":5}
      ]}]}

  Responses

    Status  When
    ------  -------------------------------------------------------------------
    200     Every event was applied.
    400     An event is invalid: a missing or wrong field, a quantity below 1, a
            CANCEL for a correlationId that was never used or with an account or
            security that differs from the trade's, or a quantity that
            would overflow. Nothing was applied.
    409     A BUY or SELL reused a correlationId of a different trade, or a trade
            was cancelled twice.
            Nothing was applied.
    415     The body is not application/json.
    500     Unexpected error. The body gives no detail, which is only logged.

GET /api/v1/positions/{account}/{security}
  Returns the current quantity for the account and security, with every event
  that built it. The path values follow the same rules as in a request.

  Example: GET /api/v1/positions/ACC1/SEC1

    {"account":"ACC1","security":"SEC1","quantity":5,
     "events":[
       {"correlationId":21,"action":"BUY","account":"ACC1","security":"SEC1","quantity":100},
       {"correlationId":21,"action":"CANCEL","account":"ACC1","security":"SEC1","quantity":0},
       {"correlationId":22,"action":"BUY","account":"ACC1","security":"SEC1","quantity":5}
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

    {"title":"Conflict","status":409,"detail":"Correlation id 1 has already been used by a different trade"}


CODE LAYOUT (src/main/java/com/positionbook)
--------------------------------------------

  api/                  request and response classes, with OpenAPI annotations
  config/               API document title and version, strict reading of JSON text,
                        encoded slash in the path left to the identifier check
  actuator/             the HTML pages at /actuator/swagger and /actuator/evidence
  constants/            API paths, limits and error messages
  controller/           HTTP endpoints and input validation
  mapper/               converts between API classes and the domain model
  service/              locking and logging
  service/processing/   business rules, one handler per kind of event, the
                        TradeStaging interface they use and its TradeBatch
  repository/           in memory storage: the HashMaps and the append only list
  model/                domain records, and CorrelationIndex (lookup of trades and
                        cancellations by correlation ID)
  exception/            errors and how they become responses

A request flows from controller to service to handler to repository.


TEST EVIDENCE
-------------

Results of running the sample streams on the running application, and the
rules for quantities, are shown at /actuator/evidence. The page is the file
src/main/resources/evidence/test-evidence.html. It is a snapshot captured from
a real run of the application. The build does not generate it, so it has to be
captured again if the behaviour changes. The tests in "mvn verify" are what
check the behaviour on every build.

"mvn verify" also writes the coverage report as HTML:
  target/site/jacoco/index.html       coverage

Parallel request test
A script sent parallel requests (50 threads at a time) to the running
application, with unique correlation IDs and accounts for each run. 22 checks
were made, and all passed.

  Check                                                 Result
  ----------------------------------------------------  -----------------------
  300 BUYs, same account and security                   quantity 300, none lost
  300 BUYs, same account, 6 securities                  exactly 100 each
  100 BUYs, 5 accounts, same security                   exactly 20 each
  30 requests with the same ID, different trades        one 200, 29 are 409
  30 CANCELs of the same trade                          one 200, 29 are 409
  100 BUYs and 100 SELLs together                       position ends at 0
  100 SELLs (short position)                            quantity -100
  100 requests of BUY, CANCEL, BUY                      quantity 100
  200 two-event requests mixed with 200 reads           no half applied read,
                                                        final quantity 400
  40 requests failing on the last event                 all 400, nothing stored
  10 requests pushing the quantity past the long limit  one 200, nine 400
  One request with 5000 events, and one with 5001       5000 accepted, 5001 is 400
  120 invalid requests of 12 kinds                      all 400
  60 malformed bodies                                   all 400, nothing stored
  100 reads of unknown positions                        all 404
  400 mixed valid, invalid, read and duplicate requests quantity equals the
                                                        number of events
  Health after the run                                  UP

The same rules are also covered by PositionBookConcurrencyTest in the build.


KNOWN LIMITS
------------

- A response carries the full history of every touched position, so it grows
  with that history. This matches the sample output.
- The DEBUG log prints that history too. It is off by default (com.positionbook
  is set to INFO in logback.xml) and should stay off for heavy use.
- One lock serialises all requests, as explained under "Parallel requests and
  the lock".
- History is kept without limit, at about 240 bytes per trade, and is lost on
  restart. The application runs as a single instance.
