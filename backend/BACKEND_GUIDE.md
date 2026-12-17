# Backend guide: what each part does, and how to run and test it

This guide walks through the Spring Boot backend component by component. It assumes you know the Spring basics (beans, dependency injection) and are just starting Maven and Spring Boot.

## 1. What the backend does

It's a REST API for a 365-day, one-question-a-day DSA plan.

- Users register and log in. The server returns a JWT.
- The server builds each user's 365-day schedule from their start date and the 312 questions in `questions.csv` (see `QUESTIONS.md` for how the list was chosen).
- Users mark days done, add notes, flag items for revision. The server stores that as "progress".
- The server answers: what's my roadmap, what should I do today, how am I doing.

Only two things live in the database: **users** and **progress**. The questions are read from the CSV at startup and the schedule is computed on the fly, never stored.

## 2. Spring Boot in one minute

Spring is the dependency-injection container you already know. Spring Boot adds:

| Boot feature | What it means here |
|---|---|
| Starters | One dependency such as `spring-boot-starter-web` brings a matched set of libraries (Tomcat, Jackson and so on). |
| Auto-configuration | Boot sees H2 or Postgres on the classpath and a `spring.datasource.url`, and creates the `DataSource` for you. |
| Embedded server | The app is a normal `java -jar`. Tomcat is inside it. |
| Externalised config | `application.yml` plus environment variables replace most config code. |

## 3. Maven and `pom.xml`

Maven is the build tool. `pom.xml` describes the project.

- `<parent>spring-boot-starter-parent</parent>` pins compatible versions for hundreds of libraries. That's why most dependencies have no `<version>`.
- `<properties>` sets Java 21 and the JWT library version.
- `<dependencies>` lists libraries:
  - `starter-web`: REST controllers and embedded Tomcat.
  - `starter-security`: authentication and authorization (we use it for JWT).
  - `starter-data-jpa`: database access through Hibernate.
  - `starter-validation`: annotations like `@NotBlank` and `@Min`.
  - `springdoc-openapi-starter-webmvc-ui`: generates the OpenAPI spec and Swagger UI from the controllers.
  - `jjwt-*`: creating and verifying JWTs.
  - `h2` and `postgresql` (scope `runtime`): the two database drivers. Needed to run, not to compile.
  - `starter-test` and `spring-security-test` (scope `test`): JUnit, AssertJ, MockMvc. Only for tests.
- `spring-boot-maven-plugin` builds the runnable "fat jar" and provides `mvn spring-boot:run`.
- `maven-surefire-plugin` runs the tests.
- Both plugins pass `-Dnet.bytebuddy.experimental=true`. This is only needed because the local machine has JDK 27, which Hibernate's Byte Buddy library doesn't officially know yet. On JDK 21 it does nothing.

## 4. Project layout

```
backend/
├── pom.xml
├── Dockerfile
├── scripts/verify_slugs.py            checks LeetCode slugs (needs internet)
└── src/
    ├── main/
    │   ├── java/com/dsatracker/
    │   │   ├── DsaTrackerApplication.java
    │   │   ├── config/        SecurityConfig, OpenApiConfig, DatabaseUrlEnvironmentPostProcessor
    │   │   ├── security/      JwtProperties, JwtService, JwtAuthFilter
    │   │   ├── user/          User, UserRepository
    │   │   ├── progress/      Progress, ProgressRepository, ProgressService
    │   │   ├── question/      Question, QuestionBank
    │   │   ├── schedule/      Schedule, TodayPlanner, StreakCalculator, PlanService, ...
    │   │   └── web/           controllers, DTOs, error handling
    │   └── resources/
    │       ├── application.yml
    │       ├── application-prod.yml
    │       ├── questions.csv
    │       └── META-INF/spring.factories
    └── test/java/com/dsatracker/  tests, mirroring the main packages
```

## 5. Component by component

### Entry point
- **`DsaTrackerApplication`**. `@SpringBootApplication` means three things: this is a config class, scan this package and its children for beans, and turn on auto-configuration. `@ConfigurationPropertiesScan` registers `JwtProperties`. It excludes `UserDetailsServiceAutoConfiguration` so Spring doesn't create a default user with a random password we don't use.

### Configuration
- **`application.yml`** is the default ("local") profile. It sets the port (`PORT` env var or 8080), an H2 file database at `./data/dsa-tracker`, `ddl-auto: update` (Hibernate creates and alters tables to match the entities) and the `app.*` settings.
- **`application-prod.yml`** loads on top when the `prod` profile is active (the Dockerfile sets it). It switches on `require-secret`, so the app refuses to start without `JWT_SECRET`.
- **`DatabaseUrlEnvironmentPostProcessor`** (registered in `META-INF/spring.factories`). Hosts like Render and Neon give you `DATABASE_URL=postgres://user:pass@host/db`, but JDBC needs `jdbc:postgresql://host:5432/db` plus separate username and password. This class runs very early at startup and translates one into the other. It does nothing if `SPRING_DATASOURCE_URL` is set.
- **`SecurityConfig`** has three `@Bean` methods:
  - the **filter chain**: stateless (no sessions), CSRF off (we use Bearer tokens, not cookies), `/api/auth/**` and `/api/health` are public, everything else needs authentication, and unauthenticated requests get a plain 401.
  - the **password encoder** (BCrypt).
  - the **CORS config**, which allows the origin(s) in `FRONTEND_URL` so the browser lets the React app call the API.

- **`OpenApiConfig`** gives the generated API spec its title and declares the Bearer-token scheme, which is what creates the **Authorize** button in Swagger UI. Controllers add `@Tag` (grouping), `@Operation` (one-line summaries) and `@SecurityRequirements` (marks public endpoints).

### Security (JWT)
- **`JwtProperties`** is a record bound to `app.jwt.*` in `application.yml`.
- **`JwtService`** issues a token (subject = user id, 30-day expiry, HMAC-signed) and parses one back to a user id, returning null if it's invalid or expired. It fails fast if the secret is missing in prod or shorter than 32 characters.
- **`JwtAuthFilter`** runs on every request. If there's an `Authorization: Bearer <token>` header with a valid token, it puts the user id into the security context. Controllers then receive it via `@AuthenticationPrincipal Long userId`.

### Database layer
- **`User`** (`@Entity`, table `users`): id, email (unique), passwordHash, name, startDate.
- **`Progress`** (`@Entity`, table `progress`): user, `itemKey` (`Q12` or `R3`), `completedOn`, notes, `timeMinutes`, `needsRevision`. There's a unique constraint on (user, itemKey). A row with `completedOn` set means done.
- **`UserRepository`, `ProgressRepository`** are interfaces extending `JpaRepository`. There's no implementation. Spring Data generates it at startup and turns method names like `findByUserIdAndItemKey` into SQL.

### Questions
- **`Question`** is a record for one CSV row, plus a helper that builds the LeetCode URL.
- **`QuestionBank`** is a `@Component`, so it's created once at startup. It reads `questions.csv`, validates the header and that `order` runs 1, 2, 3 and so on, and numbers the phases in order of appearance. It has a small CSV parser so quoted commas work (`"Pow(x, n)"`).

### Schedule logic (`schedule/`, plain Java)
Most of the real logic is here, with no Spring and no database, so it's easy to test.

- **`Schedule`**: given a start date, builds the 365 days. Sundays are revision days (`R1`, `R2`, …), and so is the one spare day at the end. Other days get `Q1`…`Q312` in order. `byItemKey` and `onDate` look days up. `statusOf` gives done, today, overdue or upcoming.
- **`ScheduledDay`, `DayType`, `DayStatus`**: the small types it uses.
- **`TodayPlanner`**: the "today's focus" rule. It takes the oldest incomplete question dated on or before today. If there is none, it takes today's question. Missed days therefore become catch-up. Revision days never count as overdue.
- **`TodayPlan`**: the result (focus, overdue queue, today's revision slot).
- **`StreakCalculator`**: current streak (a streak ending yesterday still counts, since today isn't over) and longest streak.
- **`PlanService`** (`@Service`): the one Spring-aware class here. It loads a user's progress rows, runs the logic above, and returns the response objects for `/roadmap`, `/today` and `/stats`. It also picks the revision candidates (flagged items plus anything finished in the last 7 days).

### Progress writes
- **`ProgressService`** handles `PUT /api/progress/{itemKey}`. It checks the key exists in this user's plan (404 if not), finds or creates the row, then applies the rules: `done=true` needs `completedOn`, `done=false` clears it, null fields mean "leave unchanged", and `timeMinutes: 0` clears the time. `@Transactional` makes it one database transaction.

### Web layer (`web/`)
- **`AuthController`**: `POST /api/auth/register` and `/login`. Emails are lowercased, passwords BCrypt-hashed, and both endpoints return `{token, user}`. A wrong login gives a generic message so it doesn't reveal which emails exist.
- **`MeController`**: `GET` and `PUT /api/me` (name and start date).
- **`PlanController`**: `GET /api/roadmap`, `/today`, `/stats` (all need `?today=YYYY-MM-DD`), `PUT /api/progress/{itemKey}`, and `GET /api/health`.
- **`CurrentUser`**: loads the `User` for the id from the token.
- **`Dtos`**: all request and response shapes as Java records, with validation annotations on the requests.
- **`ApiException`** and **`GlobalExceptionHandler`** (`@RestControllerAdvice`): every error becomes `{"error": "plain-language message"}`, with a `fields` map for validation errors.

## 6. How a request flows

`PUT /api/progress/Q1` with a JSON body:

1. Tomcat receives it.
2. `JwtAuthFilter` validates the token and stores the user id.
3. Spring Security checks the route needs authentication, and it passes.
4. `PlanController.upsert` runs. Jackson parses the JSON into `ProgressRequest` and `@Valid` checks it.
5. `ProgressService.upsert` applies the rules inside a transaction.
6. `ProgressRepository.save` writes the row (Hibernate generates the SQL).
7. The `DayDto` returned is serialized to JSON.
8. If anything threw, `GlobalExceptionHandler` turns it into a clean error response.

## 7. Prerequisites

- JDK 21 or newer (`java -version`)
- Maven 3.9 or newer (`mvn -v`)
- `curl` for trying the API

## 8. Run it locally

From the `backend` folder:

```bash
mvn spring-boot:run
```

The first run downloads dependencies, so it takes a minute. When you see `Started DsaTrackerApplication`, it's up at `http://localhost:8080`.

- Data is stored in `backend/data/` (an H2 file database). Stop the app and delete that folder to reset everything.
- You'll see a warning that no `JWT_SECRET` is set. That's expected locally.
- Change the port with `PORT=9000 mvn spring-boot:run`.

Alternatively, build the jar and run it:

```bash
mvn -DskipTests package
java -jar target/dsa-tracker.jar
```

### Try the API with curl

```bash
# 1. Health check (no token needed)
curl localhost:8080/api/health

# 2. Register. Copy the "token" value from the response.
curl -X POST localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Asha","email":"asha@example.com","password":"password123"}'

# 3. Put the token in a variable
TOKEN=paste-the-token-here

# 4. What should I do today? (send your local date)
curl "localhost:8080/api/today?today=2026-12-16" -H "Authorization: Bearer $TOKEN"

# 5. Mark Q1 done, with notes
curl -X PUT localhost:8080/api/progress/Q1 \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"done":true,"completedOn":"2026-12-16","notes":"used modulo","timeMinutes":10,"needsRevision":true}'

# 6. See the full roadmap, then your stats
curl "localhost:8080/api/roadmap?today=2026-12-16" -H "Authorization: Bearer $TOKEN"
curl "localhost:8080/api/stats?today=2026-12-17" -H "Authorization: Bearer $TOKEN"
```

Try the error paths too: omit `?today=`, use a wrong token, or `PUT /api/progress/Q999`.

### Swagger UI and the OpenAPI spec

Like FastAPI's `/docs`, but provided by the springdoc library. With the app running locally:

| URL | What |
|---|---|
| `http://localhost:8080/swagger-ui.html` | Interactive page: try every endpoint in the browser |
| `http://localhost:8080/v3/api-docs` | The OpenAPI spec as JSON |
| `http://localhost:8080/v3/api-docs.yaml` | The same spec as YAML (save as `openapi.yaml` to keep a copy) |

**Calling protected endpoints from Swagger UI**

1. Open **Auth → POST /api/auth/register**, click **Try it out**, then **Execute**.
2. Copy the `token` value from the response.
3. Click **Authorize** (top right), paste the token (no `Bearer ` prefix), confirm.
4. Open any endpoint, such as **Plan → GET /api/today**, set `today` to `2026-12-16`, and Execute.

The docs are disabled in the `prod` profile (`application-prod.yml`), so a deployed API doesn't expose them.

### Using Postman instead

Postman works the same way as curl and Swagger UI.

**Import everything at once**
1. Start the backend.
2. In Postman click **Import** (top left).
3. Paste `http://localhost:8080/v3/api-docs` and continue, or import a saved `openapi.yaml`/JSON file.
4. Choose to import it as a **Collection**. Every endpoint appears, grouped by tag (Auth, Account, Plan).

**Set the token once**
1. Run **POST /api/auth/register** (or `/login`) and copy the `token` from the response.
2. Open the collection, go to its **Authorization** tab, choose **Bearer Token** and paste the token.
3. Requests set to "Inherit auth from parent" now use it.
4. To refresh it automatically on login, add this in the login request's **Scripts → Post-response** tab:
   `pm.collectionVariables.set("token", pm.response.json().token);`
   and put `{{token}}` in the collection's Bearer Token field.

**Calling an endpoint**
- Fill in the `today` query param as `2026-12-16` for `/roadmap`, `/today` and `/stats`.
- For `PUT /api/progress/Q1`, use Body → raw → JSON, for example `{"done":true,"completedOn":"2026-12-16"}`.

**Common mistakes:** a 401 means the token is missing or expired, a 415 means the body isn't JSON, and a 400 mentioning `today` means the query param is missing.

### Environment variables

| Variable | Default | Purpose |
|---|---|---|
| `PORT` | `8080` | HTTP port |
| `JWT_SECRET` | dev secret (local only) | Signing key, 32 or more characters. Required in prod. |
| `FRONTEND_URL` | `http://localhost:5173` | Allowed CORS origin(s), comma-separated |
| `DATABASE_URL` | unset (uses H2) | Postgres URL like `postgres://user:pass@host/db` |
| `SPRING_DATASOURCE_URL`, `_USERNAME`, `_PASSWORD` | unset | Alternative to `DATABASE_URL` (JDBC form) |
| `SPRING_PROFILES_ACTIVE` | unset | Set to `prod` for production settings |

## 9. Test it

```bash
mvn test
```

All 47 tests should pass. Maven prints a lot of Spring log output. The last lines say `BUILD SUCCESS` or `BUILD FAILURE`. For a per-class summary:

```bash
for f in target/surefire-reports/*.txt; do sed -n '4p' "$f"; done
```

Run a single test class or method:

```bash
mvn -Dtest=ScheduleTest test
mvn -Dtest=TodayPlannerTest#missedDaysBecomeCatchUp_oldestFirst test
```

### What each test class covers

| Test class | Type | Checks |
|---|---|---|
| `QuestionBankTest` | plain JUnit | 312 rows, unique and well-formed slugs, orders 1 to 312, 17 topic sizes, Easy→Medium→Hard inside each topic, URLs (LeetCode and CSES) |
| `ScheduleTest` | plain JUnit | 365 days ending 2027-12-15, 52 Sundays plus one spare revision day (R53), Q1 to Q312 in order, works for every start weekday |
| `TodayPlannerTest` | plain JUnit | Catch-up of missed days, Sunday behaviour, before the start date, after the plan ends |
| `StreakCalculatorTest` | plain JUnit | Current and longest streaks, yesterday still counting, month and year boundaries |
| `RevisionCandidatesTest` | plain JUnit | Which items show on a revision day and in what order |
| `DatabaseUrlTest` | plain JUnit | Render and Neon `DATABASE_URL` translation |
| `ApiIntegrationTest` | `@SpringBootTest` | Starts the whole app with in-memory H2 and calls the real endpoints through `MockMvc`: auth, validation errors, roadmap, today, done and undo, stats, Sunday revision, changing the start date |

The plain JUnit tests run in milliseconds because they involve no Spring. The integration test takes a few seconds because it boots the application.

### Verify the LeetCode slugs

This needs internet and sends only the problem slugs to leetcode.com:

```bash
python3 scripts/verify_slugs.py
```

It prints any slug that doesn't resolve or whose title or difficulty doesn't match, and exits non-zero if there are problems.

## 10. Ways to learn by poking at it

1. **See the SQL.** Run with `mvn spring-boot:run -Dspring-boot.run.arguments=--spring.jpa.show-sql=true` and make requests. Watch what Hibernate generates.
2. **Break a rule and watch a test fail.** In `TodayPlanner`, change `get(0)` to `get(incomplete.size() - 1)`, then run `mvn test`. See which tests catch it.
3. **Add an endpoint.** For example `GET /api/me/summary`. Add a method in a controller, call a service, return a record.
4. **Change a business rule.** For example make revision look-back 14 days in `PlanService`, then update `RevisionCandidatesTest`.
5. **Follow one request in a debugger.** Set breakpoints in `JwtAuthFilter`, `PlanController` and `ProgressService`.

## 11. Docker (production image)

The `Dockerfile` builds with Maven in one stage and runs on a slim Java 21 runtime in the second. It has not been built or tested yet. When you have Docker:

```bash
docker build -t dsa-tracker-backend .
docker run -p 8080:8080 \
  -e JWT_SECRET="$(openssl rand -base64 48)" \
  -e FRONTEND_URL=http://localhost:5173 \
  -e DATABASE_URL='postgres://user:pass@host:5432/db' \
  dsa-tracker-backend
```

The image runs the `prod` profile, so it exits at startup if `JWT_SECRET` is missing or too short.

## 12. Troubleshooting

| Symptom | Likely cause |
|---|---|
| `Port 8080 was already in use` | Another process is on 8080. Use `PORT=9000` or stop it (`pkill -f dsa-tracker`). |
| `JWT_SECRET must be at least 32 characters` | Your secret is too short. |
| `JWT_SECRET is not set` and the app exits | The `prod` profile is active. Set `JWT_SECRET`. |
| Browser shows a CORS error | `FRONTEND_URL` doesn't match the frontend's origin exactly (scheme, host, port, no path). |
| 401 on every request | Missing or expired token. Check the header is `Authorization: Bearer <token>`. |
| 400 "Missing query parameter 'today'" | Add `?today=YYYY-MM-DD` to `/roadmap`, `/today` and `/stats`. |
| `release version 21 not supported` | Your JDK is older than 21. |
| Weird data after schema changes locally | Stop the app and delete `backend/data/`. |
