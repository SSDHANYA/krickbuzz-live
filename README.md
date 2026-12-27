# Krickbuzz Live

A real-time cricket match centre with AI.

Live: https://krickbuzz-live-7xje.onrender.com

## Stack
Java 21, Spring Boot, WebSocket, JPA, PostgreSQL (H2 locally), plain HTML/JS, Docker, Render, Groq (`openai/gpt-oss-20b`).

## Run locally
    .\mvnw.cmd spring-boot:run      (Windows)
    ./mvnw spring-boot:run          (Mac/Linux)
Open http://localhost:8080. Without variables it uses H2 and works without AI.

## Environment
See `.env.example`.

## Test login
Fan: `fan9@test.com` / `test1234` (or sign up). The admin account is created at startup from `ADMIN_EMAIL` and `ADMIN_PASSWORD`; the password is not published.

## Feature status
| Item | Status |
|---|---|
| M1 Auth and roles | Partial: sign up, login and roles work; admin simulate is not deployed |
| M2 Live feed | Partial: sequence numbers and scoreboard work, balls are kept in memory |
| M3 Realtime and catch-up | Done (single instance) |
| M4 Predictions and leaderboard | Done |
| M5 Chat, rate limit, moderation | Done. Chat history is stored but not reloaded on the page |
| M6 AI | Ask the match done. Commentary: rate limited, so some balls get a plain line |
| M7 Product quality | Partial: mobile layout and basic accessibility |
| G1 Redis, G2 summary | Not built |

## AI usage log
- Claude: wrote most of the code and helped debug setup, build and deployment errors. I set up the project, ran and tested it, and deployed it.
- Groq inside the app: chat moderation, question classification, commentary.
