# StudyMate

StudyMate is a student-powered learning library: students find and download shared material, contribute their own study resources, and request what is still missing.

## Technology

- Java 21, Spring Boot 3.4.5, Spring MVC and Spring Data JPA
- Spring Security with JWT authentication and BCrypt password hashing
- MySQL 8
- React 18 and Vite
- Maven and Docker Compose

## Current features

- Public resource discovery, search, details and file downloads
- Authenticated uploads with contributor ownership and manager moderation
- PDFs, PowerPoint, Word and EPUB files, plus links to externally hosted videos
- Resource categories for PDFs, question papers, presentations, books, courses and practice material
- Student resource requests, community upvotes and admin-managed request statuses
- Personal bookmarks and one-to-five-star resource ratings
- Authenticated resource reports and admin content moderation, including hide and restore
- Student registration/login and administrator endpoints
- Password reset links and admin action audit history
- MySQL persistence and local file storage; video files are not hosted by StudyMate

## Run with Docker Compose

From this folder:

```bash
docker compose up --build
```

- Frontend: http://localhost:5173
- API: http://localhost:8080/api
- MySQL: localhost:3307
- Development email inbox: http://localhost:8025

Files are first staged privately, checked against their detected content type, and scanned by the ClamAV service before they become available. If the scanner is unavailable, uploads fail closed. Files are stored in the `uploads` Docker volume. For any shared or production environment, replace the development database password and `JWT_SECRET` in `docker-compose.yml` with private values.

### Live development (no rebuild for source edits)

Use Docker Compose Watch for day-to-day development. Start the stack once with:

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up --build --watch
```

Frontend edits are synced into Vite for hot reload. Backend Java edits are synced, compiled, and picked up by Spring Boot DevTools. Changes to frontend dependencies rebuild the frontend service. Stop with `Ctrl+C`; after the first build, ordinary source changes do not need `docker compose up --build`.

### Windows one-click launcher

Run `StudyMate.exe` from this folder. It starts Docker Desktop from its normal system installation if it is not running, then starts StudyMate and opens it in your browser. Keep the console window open while using the app; closing it stops the services. Docker Desktop with Docker Compose and the .NET 9 runtime must be installed on the computer, but Docker does not need to be in this project folder. The project folder contains the StudyMate files and Compose configuration; Java and Node dependencies are installed in containers. The first run builds the containers and can take a few minutes; later source edits are picked up automatically. The launcher asks for the project folder if it is run from somewhere else, then remembers that location. Keep the accompanying `StudyMate.dll`, `StudyMate.deps.json` and `StudyMate.runtimeconfig.json` files beside `StudyMate.exe`.

## Run locally

Requirements: JDK 21, Maven 3.9+, Node.js 20+, npm and MySQL 8.

Create the database:

```sql
CREATE DATABASE studymate;
```

Start the backend from `backend/`:

```bash
mvn spring-boot:run
```

The local defaults use `root` / `rootpass` and `localhost:3307`, matching the StudyMate datasource configured in the backend IDE project. If your MySQL server uses other credentials or a different port, override them with `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`. Docker Compose exposes its MySQL service on host port 3307; the backend container reaches it internally at `mysql:3306`. Other settings can use `JWT_SECRET`, `UPLOAD_DIR` or `CORS_ORIGINS`.

Start the frontend from `frontend/`:

```bash
npm install
npm run dev
```

Vite proxies `/api` to `http://localhost:8080`.

## API overview

All endpoints are under `/api`.

### Authentication

- `POST /auth/register` — `{ "name", "email", "password" }`; creates an account and signs it in
- `POST /auth/login` — `{ "email", "password" }`
- `POST /auth/forgot-password` — `{ "email" }`; the response does not reveal whether an account exists
- `POST /auth/reset-password` — `{ "token", "password" }`; reset links expire after 30 minutes and invalidate existing sessions

### Resources

- `GET /resources?query=&course=&semester=&subject=&category=&type=` — public discovery
- `GET /resources/{id}` and `GET /resources/{id}/download` — public details and downloads
- `POST /resources` — authenticated multipart upload with `title`, `description`, `course`, `semester`, `subject`, `category`, `type`, and either `file` or `externalUrl` for `EXTERNAL_VIDEO`
- `GET /resources/my` and `GET /resources/bookmarks` — authenticated personal library
- `POST` / `DELETE /resources/{id}/bookmark` — save or remove a bookmark
- `POST /resources/{id}/report` — authenticated `{ "reason" }` report for review
- `PUT /resources/{id}/rating` — `{ "rating": 1..5 }`; `DELETE` removes your rating
- `DELETE /resources/{id}` — owner or administrator

Resource `type` values: `PDF`, `EXTERNAL_VIDEO`, `QUESTION_PAPER`, `PRESENTATION`, `BOOK`, `COURSE`, `PRACTICE_MATERIAL`.

### Resource requests

- `GET /resource-requests?query=` — public request board
- `POST /resource-requests` — authenticated request with `title`, `description`, `course`, `semester`, and `subject`
- `PUT` / `DELETE /resource-requests/{id}/upvote` — authenticated community vote
- `PATCH /resource-requests/{id}/status` — admin only; status values are `OPEN`, `IN_PROGRESS`, `FULFILLED`, `CANCELLED`

### Content moderation

- `GET /moderation/resources` — full resource list for admins
- `PATCH /moderation/resources/{id}/hide` and `PATCH /moderation/resources/{id}/restore` — hide or restore a resource
- `GET /moderation/reports`, `PATCH /moderation/reports/{id}/dismiss`, and `PATCH /moderation/reports/{id}/hide` — admin report review

### Administration

- `GET /admin/stats`
- `GET /admin/users`
- `PATCH /admin/users/{id}/role` with `{ "role": "STUDENT" | "ADMIN" }` — admin only
- `GET /admin/audit-log` — recent admin actions; admin only

New accounts are students by default. Admins can review reports, update request statuses, delete any resource, manage user roles, and hide or restore resources. Students can manage their own uploads. Admins cannot change their own role. Existing moderator accounts are converted to students at startup. Use MySQL to create the first admin:

```sql
UPDATE users SET role = 'ADMIN' WHERE email = 'your-email@example.com';
```

Log in again to receive a token with the updated role. Admins can then grant roles from the Management page.

## Configuration and deployment notes

Settings are in `backend/src/main/resources/application.yml`. Docker Compose sends development emails to Mailpit; open http://localhost:8025 to retrieve password reset links. For a deployed environment, configure `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_AUTH`, `SMTP_STARTTLS`, `MAIL_FROM`, and `APP_WEB_URL` for the mail provider. Upload scanning uses ClamAV; configure `CLAMAV_HOST`, `CLAMAV_PORT`, and optionally `CLAMAV_TIMEOUT_MS` to point at a reachable scanner. Uploads are rejected while scanning is unavailable. The schema currently uses Hibernate `ddl-auto: update` for this starter project. Before production, add managed schema migrations, move uploads to private object storage, enable HTTPS, replace development secrets, set rate limits, and configure email delivery monitoring.
