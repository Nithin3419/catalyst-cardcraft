# CardCraft - Digital Credit Card Onboarding System

CardCraft lets a customer apply for a credit card online. It scores the application, decides on a card and credit limit, issues the card with a first-time PIN, and lets the customer log in and set their own PIN.

The [team contract](docs/CONTRACT.md) defines the APIs, database tables, Kafka messages, validation rules and error format. Check it before you change anything another service uses.

## Team: The Catalyst

| Member | Area | Branch |
| --- | --- | --- |
| Nithin3419 (team lead) | Platform: gateway, database, Kafka, Docker | `feature/platform` |
| SravanthiSamurothu | Application and rating services | `feature/application-rating` |
| Jsahasra06 | Card and PIN services | `feature/card-pin` |
| jahnavig20 | Frontend | `feature/frontend` |

## Architecture

```mermaid
flowchart LR
    UI["frontend :5173"] --> GW["gateway :8080"]
    GW --> APP["application-service :8081"]
    GW --> CARD["card-service :8083"]
    GW --> PIN["pin-service :8084"]
    APP -- application-submitted --> RATE["rating-service :8082"]
    RATE -- score-calculated --> CARD
    CARD -- card-decided --> APP
```

The arrows between services are Kafka topics. Services share one PostgreSQL database, `catalyst`.

| Folder | Purpose | Port | Java package |
| --- | --- | --- | --- |
| `gateway` | Single entry point for all APIs | 8080 | `com.catalyst.gateway` |
| `application-service` | Accepts applications and reports their status | 8081 | `com.catalyst.application` |
| `rating-service` | Calculates the credit score | 8082 | `com.catalyst.rating` |
| `card-service` | Decides the card and limit, issues the card | 8083 | `com.catalyst.card` |
| `pin-service` | First login and PIN change | 8084 | `com.catalyst.pin` |
| `frontend` | React (Vite) web app | 5173 | - |
| `db` | Database schema (`init.sql`) | 5432 (PostgreSQL) | - |
| `docs` | Team contract | - | - |

Kafka is at `localhost:9092` from your laptop and `kafka:29092` between containers.

## Run steps

**Status:** PostgreSQL, Kafka and the gateway are ready. The other services and the frontend will work once their code is merged.

You need JDK 17 or later (Maven must keep the Java release at 17), Maven, Node.js and Docker with Docker Compose.

1. Clone the repo:

   ```bash
   git clone https://github.com/Nithin3419/catalyst-cardcraft.git
   cd catalyst-cardcraft
   ```

2. Create your local settings, then replace every `change_me` value in `.env`:

   ```bash
   cp .env.example .env
   ```

   Docker Compose reads `.env` automatically. Spring Boot does not, so set the same variables in your IDE run configuration or terminal before starting a service.

3. Start PostgreSQL and Kafka from the repo root:

   ```bash
   docker compose up -d --wait
   ```

   Check the database, using the `DB_USER` value from your `.env`. This should list five tables:

   ```bash
   docker compose exec postgres psql -U YOUR_DB_USER -d catalyst -c "\dt"
   ```

   Check Kafka. Both containers should show `healthy`:

   ```bash
   docker compose ps
   ```

   `docker compose down` stops both and keeps your data. PostgreSQL runs `db/init.sql` and reads `DB_USER` and `DB_PASSWORD` only when its data volume is empty. After changing any of them, run `docker compose down -v` and start again. **This deletes all local database and Kafka data.**

4. Start the gateway and each backend service in its own terminal, from its own folder:

   ```bash
   mvn spring-boot:run
   ```

   The gateway needs no settings on a laptop. It sends requests to:

   | Path | Service | Variable to change its address |
   | --- | --- | --- |
   | `/applications/**` | application-service | `APPLICATION_SERVICE_URL` |
   | `/cards/by-application/**` | card-service | `CARD_SERVICE_URL` |
   | `/auth/**` and `/cards/pin` | pin-service | `PIN_SERVICE_URL` |

   If a service is not running, the gateway answers with status 503 and names the service. The gateway handles CORS for http://localhost:5173, so the services should not add their own.

5. Start the frontend from the `frontend` folder, then open http://localhost:5173:

   ```bash
   npm install
   npm run dev
   ```

## Working together

- Work on your own feature branch and open a pull request to `main`.
- Never commit `.env`, passwords or secrets.
- Agree on contract changes with the team before you write the code.
