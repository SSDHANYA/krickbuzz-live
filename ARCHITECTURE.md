# Architecture

```mermaid
flowchart LR
  Page[Web page] -->|REST| API[Spring Boot]
  Sim[Ball simulator] -->|event| Hub[WebSocket hub]
  Hub -->|balls, chat, commentary| Page
  API --> DB[(PostgreSQL)]
  API --> Groq[Groq LLM]
  Sim --> Mem[(Balls in memory)]
```

## Data model
- users: email, password hash, name, role, token
- predictions: user, cycle, innings, over, bucket, points
- chat_messages: name, text
- Ball (memory): seq, cycle, innings, over, ball, batter, bowler, runs, extras, legal, wicket

## Trade-offs
- Balls in memory: simple and fast, but lost on restart. Next step: store them in PostgreSQL.
- Single instance: no Redis pub/sub.
- Catch-up: the hub tracks the last seq sent to each fan, so no ball is repeated.
- AI never calculates: it only picks the question type; Java computes the numbers.
- Free AI limits: commentary calls are spaced out and capped, with a plain fallback line.
