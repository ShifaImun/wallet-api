# Wallet API

A small Java and Spring Boot service for accounts, deposits and transfers. The goal: a transfer never loses, creates or duplicates money, even with retries and many requests at once.

**Stack:** Java 17, Spring Boot 4, PostgreSQL, Flyway, JPA, JUnit, Testcontainers, Docker

## How it stays correct
- **Whole cents:** amounts are stored as whole minor units, never as decimals.
- **One transaction:** both balances, the transfer and its two ledger entries are saved together or not at all.
- **Row locks in a fixed order:** two transfers can't spend the same money or deadlock each other.
- **Idempotency key:** retrying a transfer with the same key returns the first result.
- **Database checks:** PostgreSQL also refuses a negative balance or a repeated key.

## Endpoints
| Method | Path | Purpose |
|---|---|---|
| POST | `/accounts` | Open an account |
| GET | `/accounts/{id}` | See the balance |
| POST | `/accounts/{id}/deposits` | Add money |
| GET | `/accounts/{id}/transactions` | Last 50 balance changes |
| POST | `/transfers` | Move money (needs an `Idempotency-Key` header) |

## Run it
```bash
docker compose up -d --wait
./mvnw spring-boot:run
```

## Test it
```bash
./test.sh
```

## Known limits
- No login or permissions.
- Deposits have no idempotency key, so a retried deposit counts twice.
- No currency conversion.
