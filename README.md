# E-Commerce Microservices Lab (Java 8)

Educational starter project with four business services:
- user-service (8081)
- order-service (8082)
- payment-service (8083)
- notification-service (8084)

Infrastructure:
- discovery-server / Eureka (8761)
- api-gateway (8080)
- Kafka (9092)
- Separate PostgreSQL database per data-owning service (userdb, orderdb, paymentdb)

## Requirements
- JDK 8
- Maven 3.6+
- Docker Desktop (for PostgreSQL and Kafka)
- Node.js 22.12+ and npm (for the React UI)
- Ports 5432, 8080-8084, 8761 and 9092 available

## Start locally

1. Start PostgreSQL and Kafka:
   `docker compose up -d`

   PostgreSQL uses `postgres` / `jack` locally. Set `DB_USERNAME` and `DB_PASSWORD`
   to override the credentials when starting services outside the local lab.

2. Build all modules:
   `mvn clean package -DskipTests`

3. Start each application in a separate terminal, from the project root:
   - `mvn -pl discovery-server spring-boot:run`
   - `mvn -pl user-service spring-boot:run`
   - `mvn -pl payment-service spring-boot:run`
   - `mvn -pl notification-service spring-boot:run`
   - `mvn -pl order-service spring-boot:run`
   - `mvn -pl api-gateway spring-boot:run`

Start discovery-server and Kafka first. Then start the business services and gateway.
Eureka dashboard: http://localhost:8761

4. Start the React customer UI in another terminal:
   `cd frontend`
   `npm install`
   `npm run dev`

Open http://localhost:5173. Create an account with an email and password of at
least 8 characters, then sign in and place an order. Orders are scoped to the
signed-in account; the order workflow requests payment and shows its confirmation.
For local development, services share a development-only JWT signing secret by
default. Before production, set the same private `JWT_SECRET` (at least 32
characters) for every service and the gateway, for example in PowerShell:
`$env:JWT_SECRET = "<your random value of at least 32 characters>"`. Never use
the default development secret in production.

## API examples

Register through the gateway:
`curl -X POST http://localhost:8080/user-service/auth/register -H "Content-Type: application/json" -d "{\"name\":\"Asha\",\"email\":\"asha@example.com\",\"password\":\"change-me-123\"}"`

Use the returned token to place an order:
`curl -X POST http://localhost:8080/order-service/orders -H "Authorization: Bearer <token>" -H "Content-Type: application/json" -d "{\"amount\":499.0}"`

List your orders:
`curl http://localhost:8080/order-service/orders -H "Authorization: Bearer <token>"`

Read notifications/events:
`curl http://localhost:8080/notification-service/notifications -H "Authorization: Bearer <token>"`

Gateway discovery routes (after services register):
- `http://localhost:8080/user-service/users`
- `http://localhost:8080/order-service/orders`
- `http://localhost:8080/payment-service/payments`
- `http://localhost:8080/notification-service/notifications`

## What this starter demonstrates
- API Gateway and service discovery
- Separate service-owned PostgreSQL databases
- Synchronous REST calls from Order to User and Payment
- Kafka event from Order to Notification
- A simplified Saga-like order workflow with failure status
- Password-hashed accounts and 24-hour signed bearer tokens

## Important learning limitations
This is a teaching starter, not production-ready. The payment endpoint currently records a payment request; it does not charge a real payment method. The Saga compensation is a status update, not a real refund. The Kafka event publication is not transactional with the order database; implement the Transactional Outbox exercise before relying on it in production. Add token refresh/revocation, rate limiting, idempotency, robust error handling, deadlines, retries, circuit breakers, tracing, and integration tests as follow-up exercises.
