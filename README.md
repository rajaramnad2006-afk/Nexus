# NEXUS

NEXUS is an AI-powered workflow automation platform. Describe a workflow in everyday English, and NEXUS creates a workflow that can be checked, saved, activated, and run automatically.

It runs workflow steps in the background, retries failed jobs, and shows activity and results in a live dashboard.

## What is included

- Plain-English workflow generation
- Workflow validation and execution
- Automatic retries and cancellation
- Live execution updates
- User registration and login
- Notifications and analytics
- Optional RabbitMQ queue support
- Optional Redis analytics support
- Docker setup and GitHub Actions

## Technology

- Java 25 and Spring Boot
- Spring Security with JWT
- JPA and Flyway
- MySQL 8.4
- Spring AI
- RabbitMQ and Redis, when enabled
- WebSocket
- React
- Docker
- Prometheus and Grafana

## Before you start

Make sure the following are installed:

- Java 25
- Maven
- Node.js and npm
- Git
- MySQL 8.4
- Docker, only if you plan to use containers

The project works as both a local application and a Docker-based application.

## Run it locally

On Fedora, install the required tools:

```bash
sudo dnf install java-25-openjdk-devel maven nodejs npm git openssl
```

Check the Java and Maven versions:

```bash
java -version
mvn -version
```

Start MySQL:

```bash
sudo systemctl start mysqld
```

Create the local environment file and database user:

```bash
./setup.sh
```

Start the backend:

```bash
cd backend
mvn test
mvn spring-boot:run
```

In a second terminal, start the frontend:

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

A basic demo is:

1. Register a new account.
2. Open **Workflows**.
3. Create and save a workflow.
4. Activate the workflow.
5. Send an event.
6. Watch the execution under **Executions** and check **Notifications**.

## Use an AI provider

An AI provider is optional. Without an API key, NEXUS uses its built-in keyword-based planner and classifier.

To use OpenAI or an OpenAI-compatible service, add these values to `.env`:

```env
AI_PROVIDER=openai
AI_API_KEY=<your-api-key>
AI_BASE_URL=<provider-api-url>
AI_MODEL=<model-name>
```

You can leave `AI_PROVIDER` unset or set it to `none` to use the built-in fallback.

## Run with Docker

Create the environment file first:

```bash
./setup.sh
```

Or copy `.env.example` to `.env` and update the database passwords.

Start the application:

```bash
docker compose up --build
```

Open `http://localhost:8080`.

Optional RabbitMQ support:

```bash
PROFILES=rabbit docker compose --profile rabbit up --build
```

Optional Redis support:

```bash
PROFILES=redis docker compose --profile redis up --build
```

Optional monitoring:

```bash
METRICS_PUBLIC=true docker compose --profile monitoring up --build
```

Grafana is available at `http://localhost:3000`. Add a Prometheus data source with this URL:

```text
http://prometheus:9090
```

If the computer has limited memory, run only one optional profile at a time.

## Verification status

Please check the following before using NEXUS in production:

| Area | Status |
|---|---|
| Core workflow engine, validation, retry, and rate limiting | Tested with the available test setup |
| SQL schema and database fields | Checked against MariaDB 10.11 |
| React interface | Builds and has been checked with a mocked API |
| Complete Spring Boot application | Not yet compiled or run in this delivery |
| Docker, RabbitMQ, Redis, real AI providers, and cloud deployment | Not yet fully verified |

Run `mvn test` in the backend before deployment. Fix any test or build errors before continuing.

## Project structure

NEXUS uses a modular structure:

| Package | Purpose |
|---|---|
| `core` | Workflow engine, validation, retries, and fallback logic |
| `user` | Registration, login, users, and JWT authentication |
| `config` | Shared application settings and security configuration |
| `workflow` | Creating, updating, activating, and running workflows |
| `execution` | Job processing, retries, cancellation, and monitoring |
| `ai` | AI workflow planning and classification |
| `event` | Incoming events that trigger workflows |
| `complaint` | Complaint API and event creation |
| `notification` | User notifications and live WebSocket updates |
| `analytics` | Dashboard information and statistics |

## Main API areas

- `/api/auth/*` - registration, login, and profile
- `/api/workflows` - workflow management and activation
- `/api/executions` - execution status, retry, cancellation, and advice
- `/api/ai/*` - workflow generation and analysis
- `/api/events` - application events
- `/api/complaints` - complaint submission
- `/api/notifications` - notification management
- `/api/analytics` - dashboard statistics
- `/api/admin/users` - admin user management
- `/ws` - live WebSocket updates

A Postman collection is available in `postman/`.

## How a workflow runs

1. A complaint or event is sent to the API.
2. NEXUS saves the event.
3. Matching workflows receive pending executions.
4. A local worker or RabbitMQ queue processes the execution.
5. The workflow engine performs each step.
6. NEXUS records logs and results.
7. The dashboard and notification system show the outcome.

## Deploy with Render and TiDB Cloud

Free services and their limits can change. Check the current terms before signing up.

1. Create a TiDB Cloud Starter database.
2. Run `CREATE DATABASE nexus;` in the SQL editor.
3. Create a Render Web Service from this repository and select Docker.
4. Add these environment variables:

```env
DB_URL=jdbc:mysql://<host>:4000/nexus?sslMode=VERIFY_IDENTITY&serverTimezone=UTC
DB_USERNAME=<database-user>
DB_PASSWORD=<database-password>
JWT_SECRET=<output-of-openssl-rand--hex-32>
AI_PROVIDER=none
ADMIN_EMAIL=<your-email>
ADMIN_PASSWORD=<strong-password>
```

Generate a JWT secret with:

```bash
openssl rand -hex 32
```

Use `/actuator/health` as the health check path.

A free hosting instance may sleep when it is unused. Open it a few minutes before a demo.

## Known limitations

- NEXUS currently expects one application instance. Rate limits, WebSocket sessions, and restart recovery use in-memory state.
- Email notifications can be sent more than once if the application stops between sending and recording success.
- Failed queue messages stay in the dead-letter queue until they are inspected or retried.
- The JWT is stored in `sessionStorage`; there are no refresh tokens or password-reset flows.
- Some endpoints return flat entities instead of DTOs.
