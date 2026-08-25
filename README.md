# Salesforce CRUD Console — CloudVandana Assignment #1

A full-stack web app that performs CRUD on Salesforce **Account, Opportunity, Lead, Contact,
and Case** objects, authenticated via **OAuth 2.0 (Authorization Code flow)** against a
Salesforce **External Client App**. Objects and fields are chosen dynamically from a dropdown
(5–8 fields per object, pulled live from each object's `describe()`), and records load
20 at a time with infinite scroll.

- **Backend:** Java 17 + Spring Boot 3 (holds the OAuth tokens server-side in an `HttpSession`,
  proxies all CRUD calls to the Salesforce REST API via `RestTemplate`)
- **Frontend:** React (login button, object dropdown, dynamic table + form, infinite scroll)

---

## What you still need to do yourself

I can't create your Salesforce org, register the External Client App, or push to your GitHub —
those need your own accounts. Everything else (all the code) is done. Here's exactly what's
left, in order:

### 1. Create a Salesforce Developer Org
Go to https://developer.salesforce.com/signup and sign up (it's free). Verify your email and
log in to the org.

### 2. Create an External Client App
1. In Salesforce, go to **Setup** → search **"External Client Apps"** → **New External Client App**.
2. Fill in Name (e.g. `CRUD Console`), API name, and your email.
3. Under **API (Enable OAuth Settings)**, check **Enable OAuth**.
4. Set **Callback URL** to `http://localhost:8080/auth/callback` for local testing (you'll add
   your production callback URL here too once deployed, one per line).
5. Under **Selected OAuth Scopes**, add:
   - `Manage user data via APIs (api)`
   - `Perform requests at any time (refresh_token, offline_access)`
6. Save. It can take ~10 minutes for the app to become active.
7. Go to the app's **Manage Consumer Details** to reveal the **Consumer Key** and
   **Consumer Secret** — you'll paste these into `backend/.env`.

### 3. Configure environment variables
```bash
cd backend
cp .env.example .env
# then edit .env and fill in SF_CLIENT_ID and SF_CLIENT_SECRET

cd ../frontend
cp .env.example .env
```
Spring Boot reads `SF_CLIENT_ID` etc. from real environment variables (via `${SF_CLIENT_ID}`
placeholders in `application.yml`), not from `.env` directly. Either export them before running,
or set them as run-configuration environment variables in your IDE (IntelliJ/Eclipse/VS Code).
```bash
export $(grep -v '^#' backend/.env | xargs)   # quick way to load .env into your shell (Linux/macOS)
```

### 4. Run it locally
**Prerequisites:** JDK 17+ and Maven (or use the included `./mvnw` wrapper — see note below),
plus Node.js 18+ for the frontend.

```bash
# terminal 1 — backend (http://localhost:8080)
cd backend
export $(grep -v '^#' .env | xargs)
mvn spring-boot:run

# terminal 2 — frontend (http://localhost:3000)
cd frontend
npm install
npm start
```
Open http://localhost:3000, click **Log in with Salesforce**, approve access, and you'll land
back on the app fully authenticated.

> **Note:** this project doesn't ship the Maven wrapper (`mvnw`/`mvnw.cmd`) or `.mvn/` folder
> to keep the zip small. If you don't have Maven installed locally, run
> `mvn -N io.takari:maven:wrapper` once inside `backend/` (with internet access) to generate
> the wrapper, or just install Maven (`sudo apt install maven` / `brew install maven`).

### 5. Push to GitHub
```bash
cd cloudvandana-crud
git init
git add .
git commit -m "Salesforce CRUD console — CloudVandana Assignment #1"
git branch -M main
git remote add origin https://github.com/<your-username>/<your-repo>.git
git push -u origin main
```

### 6. Deploy (free tiers)
**Backend → Render (or Railway):**
1. New Web Service → connect your GitHub repo → root directory `backend`.
2. Environment: **Java**. Build command: `mvn clean package -DskipTests` ·
   Start command: `java -jar target/crud-backend.jar`.
3. Add the same env vars from `backend/.env` in Render's dashboard, but set
   `SF_REDIRECT_URI` to `https://<your-render-app>.onrender.com/auth/callback`,
   `FRONTEND_URL` to your deployed frontend URL, `COOKIE_SECURE=true`, and
   `COOKIE_SAME_SITE=none` (cross-site cookies need both, since the frontend and backend
   will be on different domains).

**Frontend → Vercel (or Netlify):**
1. New Project → import the repo → root directory `frontend`.
2. Framework preset: Create React App.
3. Add env var `REACT_APP_API_BASE_URL=https://<your-render-app>.onrender.com`.
4. Deploy.

**Then go back to Salesforce** and add both the Render callback URL
(`https://<your-render-app>.onrender.com/auth/callback`) to the External Client App's
Callback URLs, and update `SF_REDIRECT_URI` in Render's env vars to match exactly.

Once redeployed with the new URLs, send `careers@cloudvandana.com` the deployed frontend link
+ the GitHub repo link + your updated resume, per the assignment's submission guidelines.

---

## Project structure
```
cloudvandana-crud/
├── backend/                    # Spring Boot 3 (Java 17)
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/cloudvandana/crud/
│       │   ├── CrudBackendApplication.java
│       │   ├── config/
│       │   │   ├── SalesforceProperties.java   # binds salesforce.* from application.yml
│       │   │   ├── RestTemplateConfig.java     # Apache HttpClient 5 (RestTemplate needs it for PATCH)
│       │   │   └── WebConfig.java              # CORS with credentials for the React origin
│       │   ├── controller/
│       │   │   ├── AuthController.java         # OAuth 2.0 login/callback/logout/status
│       │   │   ├── RecordController.java       # CRUD + describe + pagination endpoints
│       │   │   └── HealthController.java
│       │   ├── service/
│       │   │   ├── SalesforceService.java      # RestTemplate wrapper around the SF REST API
│       │   │   ├── SalesforceSession.java      # token holder stored in HttpSession
│       │   │   └── ObjectRegistry.java         # whitelisted fields per object (5–8 fields)
│       │   ├── dto/FieldDto.java
│       │   └── exception/                      # ApiException + @RestControllerAdvice handler
│       └── resources/application.yml
└── frontend/                   # React
    ├── src/
    │   ├── App.js               # top-level state, object dropdown, page logic
    │   ├── api.js                # fetch wrapper (withCredentials for session cookie)
    │   └── components/
    │       ├── RecordTable.js    # table + IntersectionObserver infinite scroll
    │       └── RecordForm.js     # create/edit modal, renders inputs by field type
    └── package.json
```

## How each requirement is met
| Requirement | Where |
|---|---|
| Login button → Salesforce | `App.js` login screen → `GET /auth/login` → Salesforce OAuth authorize URL |
| OAuth 2.0 via External Client App | `AuthController.java` — authorization code exchanged for access/refresh token, stored server-side in `HttpSession` (never exposed to the browser) |
| Dropdown: Account/Opportunity/Lead/Contact/Case | `App.js` toolbar, populated from `GET /api/objects` |
| Dynamic field display (5–10 fields) | `ObjectRegistry.java` whitelist ∩ live `describe()` in `GET /api/objects/{name}/fields` |
| View/create/edit/delete | `RecordTable.js` (view/edit/delete buttons) + `RecordForm.js` (create/edit modal) → `RecordController.java` |
| Pagination: 20 at a time, load more on scroll | `RecordTable.js` `IntersectionObserver` sentinel row → `GET /api/objects/{name}/records?offset=&limit=20` (SOQL `LIMIT`/`OFFSET`) |
| Deployed on a free server | See deployment steps above |

## Notes / known trade-offs
- Sessions are the default Spring in-memory `HttpSession` store, which is fine for an
  assignment demo but would need a shared store (Redis via Spring Session) for multi-instance
  production deployments.
- `RestTemplate` is used for simplicity/readability in an assignment context; a production
  Spring app would likely reach for `WebClient` (reactive) or a generated Salesforce SDK client.
- Field edit permissions (`createable`/`updateable`) are respected — read-only fields render
  disabled in the form rather than being silently dropped.
- Errors from Salesforce (validation rules, required fields, etc.) are caught by
  `GlobalExceptionHandler` and surfaced in the form rather than swallowed.
