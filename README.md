# Pivotal Microservices Architecture (Order Management Demo)

A small, event-driven order management demo. Three browser front ends talk to a Spring Boot REST/WebSocket API, which exchanges order commands and status updates with a back-end service over RabbitMQ. The back-end service ("IFA") owns the order state. The API keeps a read cache and pushes every change to connected browsers in real time.

The project was originally written for Pivotal Cloud Foundry (Pivotal Web Services) and can run either on Cloud Foundry or entirely on your local machine.

![Architecture](Architecture.png)

## Features

- Create, advance (increment status) and delete orders
- Live order updates in the browser via WebSocket (STOMP over SockJS), no polling
- Order progress is shown in percent across seven status steps (`EINGEGANGEN` ... `EMPFANGEN`)
- Three UIs for different roles:
  - **GUI-IFA**: production/back-office view to create and advance orders
  - **GUI-Customer**: customer view to look up an order by its ID
  - **GUI-Retailer**: retailer/dealer list view of all orders
- **GUI-ALL**: a static page that shows GUI-IFA and GUI-Customer side by side
- A mock implementation of the back-end service (MS_IFA_MOCK) for running the system without the real back end

## Architecture

```
 Browser UIs                 MS_IFA_API (Spring Boot)                 RabbitMQ                MS_IFA_MOCK (Spring Boot)
 ───────────                 ────────────────────────                 ────────                ─────────────────────────
 GUI-IFA      ──REST──▶   RESTAPI  ──sendMessage──▶  bestellCommandQueue  ──▶  Communicator  (state + logic)
 GUI-Customer ──REST──▶   (cache)                                                    │
 GUI-Retailer ◀─WebSocket  Communicator ◀────────  bestellStatusQueue  ◀────────────┘  (JSON of the order)
              (/orderStatus, /getOrderUpdate)
```

Flow of an order change:

1. A UI calls the REST API, for example `GET /incrementStatus?id=ABCDEF`.
2. The API removes the cached order and sends a command (`incrementStatus=ABCDEF`) to `bestellCommandQueue`.
3. MS_IFA_MOCK consumes the command, updates the order and publishes its JSON to `bestellStatusQueue`.
4. The API consumes the status message, updates its cache and pushes the full order list to `/getOrderUpdate` over WebSocket.
5. The REST call returns the updated order (the API waits up to about 2 seconds for it).

## Project structure

| Path | Description |
| --- | --- |
| `MS_IFA_API/` | Spring Boot API: REST endpoints, WebSocket/STOMP broker, RabbitMQ client, in-memory order cache |
| `MS_IFA_API/src/test/` | JUnit 4 tests for the order model and its JSON output |
| `MS_IFA_MOCK/` | Spring Boot back-end service: owns order state and processes commands from the queue |
| `MS_IFA_MOCK/src/main/java/ifaMock/OrderCommand.java` | Parser for the command text sent by the API (`newOrder`, `incrementStatus=<id>`, `getOrder=<id>`, `deleteOrder=<id>`) |
| `MS_IFA_MOCK/src/test/` | JUnit 4 tests for the command parser and the order model |
| `.github/workflows/ci.yml` | GitHub Actions workflow: builds and tests both Spring Boot services on JDK 8 |
| `Frontend/GUI-IFA/` | AngularJS 1.x UI (webpack 1, Babel) for creating and advancing orders |
| `Frontend/GUI-Customer/` | React 15 UI (webpack 1, Babel) for the customer's order lookup |
| `Frontend/GUI-Retailer/` | Angular 2 UI (TypeScript, webpack, lite-server) for the order list |
| `Frontend/GUI-ALL/` | Static HTML page that embeds GUI-IFA and GUI-Customer in iframes |
| `Architecture.png`, `architecture.zargo` | Architecture diagram and its source (ArgoUML project) |

Each Java service has a `manifest.yml` for Cloud Foundry. The `dist/` folders of the front ends contain built bundles and a `manifest.yml`.

## Technology stack

**Back end**

- Java 8 (`java.version` 1.8), Maven
- Spring Boot 1.4.0.RELEASE (web, WebSocket, AMQP)
- Spring AMQP / RabbitMQ
- Spring Cloud Connectors 1.1.0 (service binding on Cloud Foundry)
- Jackson for JSON (version managed by the Spring Boot parent)
- JUnit 4 and Spring Test for unit tests (`spring-boot-starter-test`, test scope)
- GitHub Actions for CI

**Front end**

- webpack 1, Babel, npm
- GUI-IFA: AngularJS 1.5, angular-ui-bootstrap
- GUI-Customer: React 15, react-bootstrap
- GUI-Retailer: Angular 2, TypeScript, ng-bootstrap
- SockJS and stomp.js for WebSocket messaging (loaded from CDNs)

## Prerequisites

- JDK 8 (the project is set up for Java 8; Spring Boot 1.4 is old, so newer JDKs may need extra checks)
- Maven 3
- Node.js and npm (for the front ends)
- A RabbitMQ broker. Install it locally, for example with `brew install rabbitmq`, or use a Cloud Foundry RabbitMQ service

## Running locally

### 1. Start RabbitMQ

Start a broker on `localhost:5672` with the default `guest`/`guest` account, or configure the connection as described under [Configuration](#configuration).

### 2. Start the back-end services

Both services listen on port 8080 by default. Give one of them a different port with the `port` system property. The API is the one the front ends call:

```bash
# Order API (REST + WebSocket) on port 8080
cd MS_IFA_API
mvn clean package
java -jar target/*.jar

# Mock back-end service on port 8081 (in a second terminal)
cd MS_IFA_MOCK
mvn clean package
java -Dport=8081 -jar target/*.jar
```

Both services must run at the same time. Orders are created and advanced by the back end, so the API shows nothing useful without it.

### 3. Point the front ends at the API

The front ends have the API address hard-coded. By default it points to the cloud demo:

- `Frontend/GUI-IFA/services/serverConnection.js`
- `Frontend/GUI-Customer/services/ServerConnection.js`
- `Frontend/GUI-Retailer/services/serverConnection.ts`

For local use, replace `this.URI = "http://IFAAPI.cfapps.io:80"` with `this.URI = "http://localhost:8080"` in each file (the value is commented in each file). Use the port of the API you started.

### 4. Start the front ends

```bash
# GUI-IFA on http://localhost:8123
cd Frontend/GUI-IFA
npm install
npm start

# GUI-Customer on http://localhost:8124
cd Frontend/GUI-Customer
npm install
npm start

# GUI-Retailer (Angular 2, served with lite-server)
cd Frontend/GUI-Retailer
npm install        # runs `typings install`
npm start          # compiles TypeScript and starts lite-server
```

`npm start` in GUI-IFA and GUI-Customer starts webpack-dev-server with hot reload. To build the production bundle without a server, run `npm run build` (writes `bundle.js` or `dist/bundle.js`). Opening `Frontend/GUI-ALL/index.html` shows GUI-IFA and GUI-Customer together, so both dev servers must be running.

## Tests and CI

Both Spring Boot services have unit tests under `src/test/java`. They cover the pure logic and need no RabbitMQ broker:

- **MS_IFA_MOCK**: command parsing (`OrderCommandTest`), order IDs, status transitions and progress values (`BestellungTest`)
- **MS_IFA_API**: order IDs and progress values (`BestellungTest`), and the sorted JSON list that is sent to the browsers (`BestellungJsonTest`)

Run them locally with JDK 8 and Maven 3:

```bash
cd MS_IFA_API  && mvn verify
cd MS_IFA_MOCK && mvn verify
```

`mvn verify` compiles the code, runs the tests and packages the jar. The GitHub Actions workflow in `.github/workflows/ci.yml` runs the same command for both services on every push and pull request.

The front ends are not part of the CI workflow. Their toolchain (webpack 1, Angular 2 with `typings`) is old and needs a legacy Node.js setup to build.

## REST API

The endpoints are plain request mappings (the front ends and the examples use GET) and allow cross-origin calls from any origin (`@CrossOrigin(origins = "*")`).

| Endpoint | Parameters | Result |
| --- | --- | --- |
| `/newOrder` | none | Creates an order (the new order appears through the WebSocket update) |
| `/getAll` | none | JSON array of all orders in the cache |
| `/getStatus` | `id` | The order with this ID, or an empty response if it is not found within about 2 s |
| `/incrementStatus` | `id` | Advances the order to the next status and returns it |
| `/deleteOrder` | `id` | Deletes the order |

WebSocket: connect to the SockJS endpoint `/orderStatus` and subscribe to `/getOrderUpdate`. Each message contains the JSON list of all orders.

An order looks like this:

```json
{ "id": "ABCDEF", "currentStatus": "VORBEREITUNG", "percentage": 28 }
```

## Configuration

### Back end (both services)

| Setting | Default | Purpose |
| --- | --- | --- |
| `port` (system property or env var) | `8080` | HTTP port, read from `application.properties` as `server.port=${port:8080}` |
| `spring.rabbitmq.host` | `localhost` | RabbitMQ host for local runs. Spring Boot maps the env var `SPRING_RABBITMQ_HOST` to it |
| `spring.rabbitmq.port` | `5672` | RabbitMQ port (`SPRING_RABBITMQ_PORT`) |
| `spring.rabbitmq.username` / `password` | `guest` / `guest` | RabbitMQ credentials (`SPRING_RABBITMQ_USERNAME` / `SPRING_RABBITMQ_PASSWORD`). Set these with environment variables, not in the repository |

On Cloud Foundry, the services take the RabbitMQ connection from a bound service instance named `IFACommunication` instead. The platform is detected automatically (`@ConditionalOnCloudPlatform`), so the `spring.rabbitmq.*` settings are not used there.

Both services use two queues:

| Queue | Direction | Content |
| --- | --- | --- |
| `bestellCommandQueue` | API to MS_IFA_MOCK | Commands: `newOrder`, `incrementStatus=<id>`, `getOrder=<id>`, `deleteOrder=<id>` |
| `bestellStatusQueue` | MS_IFA_MOCK to API | JSON of an updated order |

### Front ends

The API address is set in the service file of each front end (see [Running locally](#3-point-the-front-ends-at-the-api)). There are no environment variables for the front ends.

## Deploying to Cloud Foundry

1. Bind a RabbitMQ service instance to each back-end application and name it `IFACommunication`.
2. Adapt the organisation, space, host and application names. The `cf-maven-plugin` section in `MS_IFA_API/pom.xml` and `MS_IFA_MOCK/pom.xml`, and the `manifest.yml` files, contain names from the original deployment.
3. Build and push the back end:

   ```bash
   cf login
   cd MS_IFA_API  && mvn clean package cf:push
   cd ../MS_IFA_MOCK && mvn clean package cf:push
   ```

4. Build a front end with `npm run build` and push its `dist/` folder with `cf push` (each `dist/` folder contains a `manifest.yml`).
5. Point the front ends at the URL of your deployed API before building them.

The `cf-maven-plugin` in the POMs is configured for the original Pivotal Web Services setup and may need changes for your environment.

## Known limitations

- **No persistence.** Orders live in memory in both services. A restart loses all orders, and the API cache is repopulated only by new messages from the back end.
- **Single-instance design.** The state is not shared between instances. Scaling out needs a shared store.
- **No authentication or authorisation.** Any client can create, advance or delete orders. CORS and WebSocket origins are open (`*`).
- **Outdated versions.** Spring Boot 1.4.0, webpack 1, AngularJS 1.5 and Angular 2 are old and no longer maintained. Upgrading is a larger task. The explicit Jackson 2.6.3 pin in the POMs was removed, so Jackson now uses the version managed by Spring Boot.
- **Hard-coded API address** in each front end (see above).
- **Front-end bundles are committed.** `bundle.js` and `dist/` files are checked in. Rebuild them after changing front-end code.
- **Test coverage is limited to the core logic.** The RabbitMQ listeners, REST endpoints and front ends have no automated tests yet. Only the back ends are built in CI.
- **Progress formula is duplicated.** `Bestellung` exists in both services with the same `percentageFor` formula. A change has to be made in both places.

## License

No license file is included in this repository. The front end `package.json` files declare `ISC`, but without a license file the code is not licensed for reuse. Add a `LICENSE` file if you want to publish the project under specific terms.
