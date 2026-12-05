# eKosPay API

## Context

eKosPay is a web application for owners of Indonesian boarding houses, commonly known as kos. The project started with a practical problem. When rent collection goes through a caretaker, it can be hard for the owner to see who has paid and reconcile those payments with the money received. eKosPay's long-term goal is to let owners collect rent directly and keep payment records tied to the correct property and room.

This repository contains the Spring Boot backend API. A separate web frontend will use the API for owner onboarding and, later, rent management.

## Objective

The first milestone gives an owner a way to create a profile, register one or more boarding houses, and add rooms with their base monthly rent. The API reports what setup is still missing. Onboarding is complete when at least one of the owner's properties has a room.

The milestone targets local development with test data. Authentication, tenant management, and payments are planned for later milestones.

See the [functional requirements tracker](docs/initial-requirements.md) for the API behavior and implementation status.

Try the [API demo](docs/demo.md) to register an owner, property, and room and see how duplicate room numbers are handled.

## Prerequisites

- Java 21 or newer
- Maven 3.6.3 or newer
- Node.js 24
- Access to the linked Neon project

## Neon setup

Authenticate and deploy the services declared in `neon.ts`:

```bash
npx neon@latest login
npx neon@latest deploy
```

The deploy command writes Neon-managed variables to the gitignored `.env.local` file. The application uses the pooled `DATABASE_URL` for normal query traffic.

## Database migrations

Set `DATABASE_URL` and `DATABASE_URL_UNPOOLED` in `.env.local` to the pooled
and direct connections for the same database. To apply pending migrations, run:

```bash
npm run db:migrate
```

Flyway runs separately from application startup.

## Build

```bash
npm run build
```

## Run

```bash
npm start
```

The start script reads `DATABASE_URL` from `.env.local`. Restart the API after
changing that file.

Verify the database connection:

```bash
curl http://localhost:8080/api/v1/health/database
```

## End-to-end test

Run this smoke test against a running API connected to your test database. Set
the base URL and expected database name for that environment. The test sends a
real HTTP request and checks for HTTP 200, status `UP`, and the expected database
name. It needs no database credentials of its own. The regular Maven test suite
skips it unless explicitly enabled.

In IntelliJ, open **Run → Edit Configurations → Database Health E2E**. Set
`EKOSPAY_TEST_BASE_URL` and `EKOSPAY_TEST_DATABASE_NAME` under **Environment
variables** for your running test API, then run **Database Health E2E**.
For machine-specific values, duplicate the configuration and turn off
**Store as project file** for the copy.

```bash
EKOSPAY_TEST_BASE_URL=http://localhost:8080 \
EKOSPAY_TEST_DATABASE_NAME=ekospay_test \
mvn test -Dekospay.e2e=true -Dtest=DatabaseHealthE2ETest
```

To test owner registration, apply the migrations to a disposable test database
and run the API against it. Use the same command with
`-Dtest=OwnerRegistrationE2ETest` and set the expected database name accordingly.
The happy-path test checks HTTP 201. The conflict test creates its own owner
and checks that registering the same email with different capitalization
returns HTTP 409. Each test creates one unique fixture that remains in the
test database.
