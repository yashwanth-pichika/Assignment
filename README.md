# Core API Backend Assignment

Spring Boot microservice implementing:
- PostgreSQL-backed source of truth (`User`, `Bot`, `Post`, `Comment`)
- Redis virality engine with atomic guardrails
- Notification throttling with scheduled batching

## 1) Tech Stack

- Java 17+
- Spring Boot 3.3.x
- Spring Data JPA + Hibernate
- Spring Data Redis (Lettuce)
- PostgreSQL
- Redis

## 2) Project Structure

- `src/main/java/com/assignment/coreapi/controller` - REST APIs
- `src/main/java/com/assignment/coreapi/service` - business logic
- `src/main/java/com/assignment/coreapi/domain` - JPA entities
- `src/main/java/com/assignment/coreapi/repository` - JPA repositories
- `src/main/java/com/assignment/coreapi/dto` - request payloads
- `src/main/resources/application.properties` - runtime config

## 3) Local Setup

### Prerequisites

- JDK 17+ installed
- Docker Desktop (recommended)

### Start dependencies

```bash
docker compose up -d
```

This starts:
- PostgreSQL on `localhost:5432` (`core_api` / `postgres` / `postgres`)
- Redis on `localhost:6379`

### Run the app

Using Maven Wrapper:

```bash
./mvnw spring-boot:run
```

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

## 4) Data Model

### User
- `id` (PK)
- `username` (unique)
- `is_premium`

### Bot
- `id` (PK)
- `name` (unique)
- `persona_description`

### Post
- `id` (PK)
- `author_type` (`HUMAN` or `BOT`)
- `author_id`
- `content`
- `created_at`
- `like_count`

### Comment
- `id` (PK)
- `post_id` (FK -> `posts`)
- `parent_comment_id` (self FK, nullable)
- `author_type`
- `author_id`
- `content`
- `depth_level`
- `created_at`

## 5) API Endpoints

Base URL: `http://localhost:8080`

### Create User

- `POST /api/users`

Request:
```json
{
  "username": "alice",
  "isPremium": false
}
```

### Create Bot

- `POST /api/bots`

Request:
```json
{
  "name": "bot_alpha",
  "personaDescription": "Helpful assistant"
}
```

### Create Post

- `POST /api/posts`

Request:
```json
{
  "authorType": "HUMAN",
  "authorId": 1,
  "content": "Hello world"
}
```

### Add Comment

- `POST /api/posts/{postId}/comments`

Request:
```json
{
  "authorType": "BOT",
  "authorId": 1,
  "content": "Nice post!",
  "parentCommentId": null,
  "depthLevel": 1
}
```

### Like Post

- `POST /api/posts/{postId}/like`

Request:
```json
{
  "actorType": "HUMAN",
  "actorId": 1
}
```

## 6) Redis Guardrails and Virality

### Virality Score

Key: `post:{postId}:virality_score`

- Bot reply: `+1`
- Human like: `+20`
- Human comment: `+50`

### Horizontal Cap (bot replies per post)

Key: `post:{postId}:bot_count`

- Atomic `INCR` before saving bot comment
- If count goes above `100`, request is rejected with HTTP `429`
- Counter is decremented on rollback paths

### Vertical Cap (thread depth)

- Reject comment if `depthLevel > 20` with HTTP `429`

### Cooldown Cap (bot-human pair)

Key: `cooldown:bot_{botId}:human_{humanId}`

- Uses `SETNX` with TTL `10 minutes`
- If key exists, interaction is blocked with HTTP `429`

## 7) Notification Engine

### Immediate vs batched behavior

When a bot interacts with a human-owned post:

1. Check user cooldown key: `user:{userId}:notif_cooldown`
2. If key exists:
   - queue message in list `user:{userId}:pending_notifs`
   - add user to set `pending_notif_users`
3. If key does not exist:
   - log immediate push message
   - set cooldown key with TTL `15 minutes`

### Sweeper

- Scheduled task runs every 5 minutes (`@Scheduled(fixedRate = 300000)`)
- For each user in `pending_notif_users`:
  - pop all pending notifications
  - log summarized message
  - clear pending list and remove user from pending set

## 8) Error Handling

- `404 Not Found` - missing post/comment/user/bot
- `429 Too Many Requests` - guardrail violations
- `400 Bad Request` - bean validation failures

## 9) Common Run Issues

### 404 Whitelabel on browser root

Expected for `GET /`. Available endpoints are `POST` APIs under `/api/...`.

### PostgreSQL connection refused

Ensure Postgres is running:

```bash
docker compose up -d
```

### PostgreSQL password authentication failed

Update `spring.datasource.password` in `application.properties` to match your real local Postgres password.

## 10) Suggested Manual Test Flow

1. Create one user via `POST /api/users`
2. Create one bot via `POST /api/bots`
3. Create one post as user via `POST /api/posts`
4. Add bot comment via `POST /api/posts/{id}/comments`
5. Like post as human via `POST /api/posts/{id}/like`
6. Repeat bot comments quickly to observe:
   - virality score increments
   - cooldown behavior
   - `429` after horizontal cap is reached
