# Position Book

REST API that processes trade events (BUY, SELL, CANCEL) and returns the real time position for a trading account and security. All data is held in memory.

## Status

The API contract and HTTP layer are in place. **The business logic is not written yet**, so valid requests currently return `500`. Invalid requests are already rejected with `400` or `415`.

## Run it

You need JDK 21 and Maven 3.9 or later.

```
mvn clean test          # generate classes, compile, test
mvn spring-boot:run     # start on http://localhost:8080
```

## Health and metrics

Spring Boot Actuator runs on the same port. Only these two endpoints are exposed:

- `http://localhost:8080/actuator/health`
- `http://localhost:8080/actuator/metrics`

They have no authentication.

## API

The contract is [position_book_swaggerv1.json](src/main/resources/swagger/json/position_book_swaggerv1.json). You can paste it into [Swagger Editor](https://editor.swagger.io) to browse it.

| Method and path | Purpose | Responses |
|---|---|---|
| `POST /api/v1/trade-events` | Apply a list of 1 to 1,000 events | 204, 400, 409, 415, 500 |
| `GET /api/v1/positions/{account}/{security}` | Get one position and its events | 200, 400, 404, 500 |

Example request body:

```json
[
  { "id": 21, "action": "BUY",    "account": "ACC1", "security": "SEC1", "quantity": 100 },
  { "id": 21, "action": "CANCEL", "account": "ACC1", "security": "SEC1", "quantity": 0 },
  { "id": 22, "action": "BUY",    "account": "ACC1", "security": "SEC1", "quantity": 5 }
]
```

After these events, the position for `ACC1` / `SEC1` is 5.

The error bodies described in the contract are not implemented yet. Errors currently use Spring Boot's default format.

## Rules and assumptions

These are defined by the contract and will be enforced by the business logic.

- Events in one request are applied in order. If one fails, none are applied.
- A cancel with no matching trade is rejected.
- A trade ID cannot be reused, and a trade cannot be cancelled twice.
- Selling more than is held is allowed, so a position can be negative (a short position).
- BUY and SELL need a quantity of 1 or more. The quantity of a CANCEL is ignored.
- Account and security identifiers are case sensitive.

## Project layout

```
src/main/java/com/positionbook/
  PositionBookApplication.java    application entry point
  controller/                     HTTP endpoints and input validation
  service/                        position book logic
src/main/resources/
  application.properties          settings
  swagger/json/                   API contract
target/generated-sources/         request and response classes, generated on each build
```

To change a request or response class, edit the Swagger file and rebuild. Do not edit the generated code.

## Build steps

| # | Step | What it covers | Status |
|---|---|---|---|
| 1 | Archetype generation | Spring Boot 4.2, Java 21, Maven project from Spring Initializr | Done |
| 2 | Swagger file | OpenAPI 3.0 contract for both endpoints and their errors | Done |
| 3 | POJO generation | `openapi-generator-maven-plugin` creates the `*Dto` classes from the contract | Done |
| 4 | API design | Controller and service interface | Done |
| 5 | Business logic | In memory position book | Next |
| 6 | Error handling | Error responses in the contract's format | To do |
| 7 | Unit test cases | Controller, service and the sample event streams | To do |
| 8 | Test coverage | Measure coverage and close gaps | To do |
| 9 | Logging | Logs that show what the application is doing | To do |
| 10 | Bottlenecks | Performance review | To do |
| 11 | Leak finding | Memory and resource review | To do |
