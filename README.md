# NEXUS - AI-Powered Workflow Automation Platform

Describe an automation in plain English; NEXUS turns it into a validated workflow, runs it in the
background, retries failures and shows the results live.

**Stack:** Java 25, Spring Boot 4.1, Spring Security (JWT), JPA, Flyway, MySQL 8.4, Spring AI,
RabbitMQ (optional), Redis (optional), WebSocket, React, Docker, GitHub Actions, Prometheus.

## Verification status (read first)
| Part | Checked before delivery? |
|---|---|
| Core engine, validator, retry, rate limiter | Yes: compiled on JDK 21, 8 tests passed (via minimal JUnit stand-ins) |
| SQL schema and entity column names | Yes: loaded into MariaDB 10.11 |
| React UI | Yes: builds, pages load against a mocked API |
| Spring Boot application | **No**: not compiled or run (Maven Central was unreachable) |
| Docker, CI, RabbitMQ, Redis, real LLM, cloud deploy | **No** |

So run `mvn test` first. Fix any error before deploying.

## 1. Run on your laptop (Fedora)
```bash
sudo dnf install java-25-openjdk-devel maven nodejs npm git openssl
java -version && mvn -version      # both must show Java 25
sudo systemctl start mysqld        # your MySQL 8.4

./setup.sh                         # creates .env and the MySQL user
cd backend && mvn test             # unit tests + full API flow on in-memory H2
mvn spring-boot:run                # API on :8080 (the UI is the next step)
```
Second terminal:
```bash
cd frontend && npm install && npm run dev     # open http://localhost:5173
```

Demo: register -> Workflows -> Save -> Activate -> Send event -> see Executions and Notifications.

## 2. Use a real LLM (optional)
In `.env`: `AI_PROVIDER=openai`, `AI_API_KEY=<key>`. The defaults point to Groq; check its current free
limits and model names first. Any OpenAI-compatible API works through `AI_BASE_URL` and `AI_MODEL`.
Without a key, a keyword-based classifier and planner are used. That mode is **not AI**.

## 3. Docker (instead of local Java and MySQL)
```bash
./setup.sh   # or copy .env.example to .env and edit it
docker compose up --build                                         # http://localhost:8080
PROFILES=rabbit docker compose --profile rabbit up --build        # queue + Dead Letter Queue
PROFILES=redis docker compose --profile redis up --build          # analytics cache
METRICS_PUBLIC=true docker compose --profile monitoring up        # Grafana on :3000
```
Without local MySQL, skip `setup.sh`, copy `.env.example` and set your own passwords.
In Grafana add a Prometheus data source with URL `http://prometheus:9090`.
On 8 GB RAM, run one extra at a time.

## 4. Push to GitHub
```bash
git init && git add . && git status        # .env must NOT be listed
git commit -m "NEXUS: initial version"
git branch -M main
git remote add origin https://github.com/<you>/nexus.git
git push -u origin main
```
Open the **Actions** tab: it builds and tests on Java 25.

## 5. Deploy (Render + TiDB Cloud Starter)
Both have had free tiers; check current limits and card requirements before signing up.
1. TiDB Cloud: create a Starter instance (MySQL compatible). In its SQL editor run `CREATE DATABASE nexus;`
2. Render: New -> Web Service -> your GitHub repo -> runtime **Docker**.
3. Environment variables:
```
DB_URL=jdbc:mysql://<host>:4000/nexus?sslMode=VERIFY_IDENTITY&serverTimezone=UTC
DB_USERNAME=<prefix.user>
DB_PASSWORD=<password>
JWT_SECRET=<output of: openssl rand -hex 32>
AI_PROVIDER=none            (or openai, plus AI_API_KEY)
ADMIN_EMAIL=<your email>
ADMIN_PASSWORD=<strong password>
```
4. Health check path: `/actuator/health`.

A free instance sleeps when idle and has little memory, so open it a few minutes before showing it.
TiDB is MySQL compatible, not MySQL; if a migration fails there, use any hosted MySQL 8.

## Architecture
Modular monolith, packages under `com.nexus`:

| Package | Job |
|---|---|
| `core` | Pure Java: engine, validator, retry policy, rule-based fallback |
| `user`, `config` | Register, login, JWT, roles, rate limiting |
| `workflow` | CRUD, ownership, activation |
| `execution` | Runner, dispatchers, retry, cancel, monitoring and recovery |
| `ai` | Planner and classification through Spring AI |
| `event`, `complaint` | Incoming events that trigger workflows |
| `notification`, `analytics` | Dashboard, email, WebSocket, statistics |

Flow: `POST /api/complaints` -> event saved -> PENDING execution per matching workflow -> after commit,
dispatched to a thread pool or RabbitMQ -> worker claims it -> engine runs steps -> logs, record,
notification -> live update.

**Agents:** Planner and Classification use the LLM; Recovery uses LLM tool calling with read-only tools.
The Execution and Monitoring "agents" are ordinary deterministic Java, on purpose.

## API
`/api/auth/{register,login,profile}`, `/api/workflows` (CRUD, `/{id}/activate|deactivate|execute`),
`/api/executions` (`/{id}`, `/{id}/retry|cancel|advice`), `/api/ai/{generate-workflow,analyse}`,
`/api/events`, `/api/complaints`, `/api/notifications` (`/{id}/read`), `/api/analytics`,
`/api/admin/users` (ADMIN). WebSocket: `/ws`. Postman collection: `postman/`.

## Known limits
- One application instance only (in-memory rate limit, WebSocket sessions, restart recovery).
- Email is at-least-once: a crash right after sending can send it twice. It goes to the workflow owner.
- A failed message in the DLQ stays there for inspection; replay is done with the Retry button/API.
- The JWT is kept in sessionStorage and there are no refresh tokens or password reset.
- Log, event, notification and complaint endpoints return flat entities; the others use DTOs.
