# RICE — AI-Powered Product Task Prioritizer

A secure Spring Boot REST API that takes raw meeting transcripts, uses **Google Gemini (via Spring AI)** to extract a structured product task with RICE estimates, calculates the RICE priority score, and automatically ranks pending tasks in PostgreSQL.

---

## Tech Stack

- **Java 25** & **Spring Boot 4.2.1**
- **Spring AI 2.1.1** (`ChatClient` with Google GenAI / Gemini)
- **Spring Security** with stateless **JWT** authentication (`jjwt`)
- **Spring Data JPA / Hibernate** with **PostgreSQL (Neon)**
- **Lombok** & **Jackson**

---

## Project Setup

### 1. Environment Variables
Configure the following variables before running the application:

| Variable | Description | Default |
|---|---|---|
| `GEMINI_API_KEY` | Your Google Gemini Developer API key | *(required)* |
| `JWT_SECRET` | Secret key for signing JWTs (at least 32 characters) | dev placeholder |

### 2. Application Properties
`src/main/resources/application.properties` is excluded via `.gitignore` to protect credentials. Copy the template to get started:

```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

Then fill in your PostgreSQL connection string (Neon) and ensure your Gemini key is set.

> **Neon pooler note:** If you use a `-pooler` connection URL and change database schemas during development, append `&prepareThreshold=0` to `spring.datasource.url` to avoid stale prepared-statement plan errors.

### 3. Run the Application

```bash
./mvnw spring-boot:run
```

The server starts on `http://localhost:8080`.

---

## Authentication

All task endpoints require a valid JWT passed in the `Authorization` header:

```text
Authorization: Bearer <your-jwt-token>
```

---

## API Endpoints

### `POST /extract`
Extracts **one** primary product task from a meeting transcript using Gemini via Spring AI's `ChatClient` (mapped directly to `ExtractedTaskDto` with `.entity(...)`), calculates its RICE score, saves it as `PENDING`, re-ranks all `PENDING` tasks, and returns the saved task (`201 Created`).

**Request Body:**
```json
{
  "rawText": "PM: Users are dropping off on mobile checkout because typing card details takes too long. Designer: Adding UPI and Google Pay lets users pay in seconds. Analytics: Around 5000 users per quarter hit checkout, impact is 2 out of 3. Eng: Roughly 2 person-months. PM: Confidence is 80%."
}
```

**Response (`201 Created`):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "Add UPI and Google Pay to mobile checkout",
  "problem": "Users are dropping off on mobile checkout due to slow card entry.",
  "solution": "Integrate UPI and Google Pay payment options.",
  "reach": 5000,
  "impact": 2.0,
  "confidence": 0.8,
  "effort": 2.0,
  "score": 4000.0,
  "rank": 1,
  "status": "PENDING"
}
```

### `GET /tasks`
Returns **only `PENDING` tasks**, ordered by `rank` ascending (`1, 2, 3...`).

### `PUT /tasks/{id}`
Updates one or more fields on an existing task (partial updates supported), recalculates its RICE score, and re-ranks all tasks.

**Example — mark a task as done:**
```json
{
  "status": "DONE"
}
```
The task's `rank` is set to `0`, and remaining `PENDING` tasks shift up automatically.

### `DELETE /tasks/{id}`
Deletes a task (`204 No Content`) and re-ranks the remaining `PENDING` tasks.

---

## RICE Score & Ranking Logic

$$\text{Score} = \frac{\text{Reach} \times \text{Impact} \times \text{Confidence}}{\text{Effort}}$$

- **`effort` guard:** If Gemini returns `effort <= 0`, it defaults to `1.0` to prevent divide-by-zero errors.
- **Rounding:** Scores are rounded to 2 decimal places.
- **`PENDING` tasks:** Sorted by `score` descending using `Double.compare(b.getScore(), a.getScore())` and assigned ranks `1..N`.
- **`DONE` tasks:** Excluded from `GET /tasks` and assigned `rank = 0`.
- **Automatic re-ranking:** Runs after every `POST /extract`, `PUT /tasks/{id}`, and `DELETE /tasks/{id}`.

---

## Database Schema Notes

- `User` and `Task` entities use **`UUID`** primary keys (`GenerationType.UUID`).
- Each `Task` references its creator via a `ManyToOne` foreign key (`created_by_id`).

---

## Future Improvements

- **Input validation:** Add strict Bean Validation constraints across all request DTOs (such as `@Min`, `@Max`, `@Positive`, and allowed enum/impact values on `UpdateTaskRequest`, plus length limits on `rawText`) so invalid RICE scores or malformed payloads are rejected before hitting the database or Gemini.
- **Specific error handling:** Implement a centralized `@RestControllerAdvice` global exception handler that returns structured, consistent JSON error responses with specific HTTP status codes for validation failures (`400`), authentication/authorization issues (`401`/`403`), missing tasks (`404`), malformed Gemini JSON, and upstream API timeouts/failures (`502`/`504`).
- **Eliminate full-table re-ranking (`O(N)` DB writes):** Currently `rerankTasks()` loads every task and saves them all back on every insert, update, or delete. At scale, this can be replaced with dynamic ranking at read time using a PostgreSQL window function (`ROW_NUMBER() OVER (ORDER BY score DESC)`) combined with an index on `(status, score DESC)`, or by computing rank in SQL directly.
- **Pagination & filtering on `GET /tasks`:** Add `Pageable` support (`page`, `size`) to `GET /tasks` so the API doesn't return unbounded lists as the backlog grows.
- **Async LLM extraction & queueing:** Move Gemini API calls off the request thread using a message queue (e.g., RabbitMQ/Kafka) or `@Async` job processing with a status endpoint (`PROCESSING` -> `COMPLETED`) so traffic spikes or slow LLM responses don't exhaust connections.
- **Caching & rate limiting:** Cache read-heavy `GET /tasks` responses in Redis (invalidated on write) and add per-user rate limiting on `POST /extract` to control Gemini API costs and protect throughput.