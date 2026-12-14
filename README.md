# Position Book

REST API that processes trade events (BUY, SELL, CANCEL) and returns the real time position for a trading account and security. All data is held in memory.

## Status

Both endpoints work, including BUY, SELL and CANCEL. Errors are returned in the contract's format. Unit and API tests are in place, with coverage measured by JaCoCo.

## Run it

You need JDK 21 and Maven 3.9 or later.

```
mvn clean test          # generate classes, compile, test
mvn spring-boot:run     # start on http://localhost:8080
```

## Tests

`mvn clean test` runs them all and writes a coverage report to `target/site/jacoco/index.html`.

`mvn clean verify` also fails the build if line coverage drops below 95% or branch coverage below 90%. Generated classes are not counted.

| Test class | What it checks |
|---|---|
| `SampleEventStreamsTest` | The four sample event streams |
| `CancelTradeTest` | Cancel rules |
| `TradeRulesTest` | Trade IDs, quantities, overflow, all or nothing |
| `PositionBookConcurrencyTest` | Parallel requests and readers |
| `PositionBookApiTest` | Both endpoints over HTTP and business errors |
| `RequestValidationTest` | Invalid input |
| `UnexpectedErrorTest` | A 500 response reveals nothing internal |
| `HandlerRegistrationTest` | Startup fails if a trade action has no handler |
| `TradeAuditLoggerTest` | What is logged at each level |
| `ActuatorExposureTest` | Only health and metrics are reachable |

## Performance

| Finding | State |
|---|---|
| Each read and write copied the whole history while holding the lock: 268 us per write at 100,000 events | Fixed. Snapshots now take constant time (`AppendOnlyLog`) |
| Every response carries the full history of each touched position: 735 KB at 10,000 events | Open. It mirrors the sample output; paging or a summary response would change the contract |
| `DEBUG` logs that history too: 352 KB per request at 10,000 events | Open. Run with `com.positionbook` at `INFO` outside local testing |
| One lock serialises all requests | Accepted. It is now held only briefly, and keeps multi position requests atomic |

## Health and metrics

Spring Boot Actuator runs on the same port. Only these two endpoints are exposed:

- `http://localhost:8080/actuator/health`
- `http://localhost:8080/actuator/metrics`

They have no authentication.

## Logging

Logs go to the console, configured in [logback.xml](src/main/resources/logback.xml). Nothing is written to disk.

| Level | Logged |
|---|---|
| `INFO` | A batch of trade events was applied |
| `WARN` | A batch or request was rejected, with the reason |
| `ERROR` | An unexpected failure, with its stack trace |
| `DEBUG` | Each applied event with the resulting position, each touched position with its drilldown, and lookups that find nothing |

`com.positionbook` is at `DEBUG`. Change it to `INFO` to hide the per event lines.

## API

The contract is [position_book_swaggerv1.json](src/main/resources/swagger/json/position_book_swaggerv1.json). You can paste it into [Swagger Editor](https://editor.swagger.io) to browse it.

| Method and path | Purpose | Responses |
|---|---|---|
| `POST /api/v1/trade-events` | Apply a list of 1 to 1,000 events | 200, 400, 409, 415, 500 |
| `GET /api/v1/positions/{account}/{security}` | Get one position and its events | 200, 400, 404, 500 |

Example request body:

```json
[
  { "id": 21, "action": "BUY",    "account": "ACC1", "security": "SEC1", "quantity": 100 },
  { "id": 21, "action": "CANCEL", "account": "ACC1", "security": "SEC1", "quantity": 0 },
  { "id": 22, "action": "BUY",    "account": "ACC1", "security": "SEC1", "quantity": 5 }
]
```

After these events, the position for `ACC1` / `SEC1` is 5. A successful request returns `200` with every position the request touched, each with its events.

Errors use the [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem format (`application/problem+json`):

```json
{ "title": "Conflict", "status": 409, "detail": "Trade id 21 has already been used", "instance": "/api/v1/trade-events" }
```

Validation failures also list each problem in `errors`, for example `events[0].action: must be BUY, SELL or CANCEL`.

## Rules and assumptions

- Events in one request are applied in order. If one fails, none are applied.
- The problem statement does not define a response for processing events. It returns the touched positions and their events, like the output in the sample streams.
- A cancel with no matching trade is rejected.
- A trade ID cannot be reused, and a trade cannot be cancelled twice.
- Selling more than is held is allowed, so a position can be negative (a short position).
- BUY and SELL need a quantity of 1 or more. A CANCEL uses only the trade ID; its account, security and quantity are ignored.
- Account and security identifiers are case sensitive.

## Project layout

```
src/main/java/com/positionbook/
  controller/             HTTP endpoints and input validation
  mapper/                 converts between API classes and the domain model
  service/                coordinates a request: locking and logging
  service/processing/     business rules, one handler per kind of event
  repository/             in memory storage
  model/                  domain records
  exception/              errors and how they become responses
src/main/resources/
  application.properties  settings
  logback.xml             log format and levels
  swagger/json/           API contract
target/generated-sources/ request and response classes, generated on each build
```

A request flows from controller to service to handler to repository. The model depends on neither HTTP nor storage.

To change a request or response class, edit the Swagger file and rebuild. Do not edit the generated code.

## Build steps

| # | Step | What it covers | Status |
|---|---|---|---|
| 1 | Archetype generation | Spring Boot 4.2, Java 21, Maven project from Spring Initializr | Done |
| 2 | Swagger file | OpenAPI 3.0 contract for both endpoints and their errors | Done |
| 3 | POJO generation | `openapi-generator-maven-plugin` creates the `*Dto` classes from the contract | Done |
| 4 | API design | Controller and service interface | Done |
| 5 | Business logic | In memory position book | Done |
| 6 | Error handling | Error responses in the contract's format | Done |
| 7 | Unit test cases | Controller, service and the sample event streams | Done |
| 8 | Test coverage | Measure coverage and close gaps | Done |
| 9 | Logging | Logs that show what the application is doing | Done |
| 10 | Bottlenecks | Performance review | Done |
| 11 | Leak finding | Memory and resource review | Next |
