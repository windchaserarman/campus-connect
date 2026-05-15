# CampusConnect — Smart Club & Event Management Platform

Full-stack campus events platform: **HTML/CSS/vanilla JS** frontend, **Spring Boot 3** + **JWT** + **MySQL** backend, **Razorpay test** payments, **ZXing** QR tickets, **Docker Compose** stack with **nginx** API proxy on port **3000**.

## Quick start (Docker — recommended)

1. Install [Docker Desktop](https://www.docker.com/products/docker-desktop/).
2. Add Razorpay **test** keys to `backend/src/main/resources/application.yml` (or override with env `RAZORPAY_KEY` / `RAZORPAY_SECRET` in `docker-compose.yml`).
3. From the repo root:

```bash
docker-compose up --build
```

| Service    | URL |
|-----------|-----|
| Frontend  | http://localhost:3000 |
| Backend   | http://localhost:8080 (also proxied as http://localhost:3000/api/...) |
| MySQL     | localhost:3306 |
| phpMyAdmin| http://localhost:8081 |

The frontend container uses `frontend/nginx.conf` to proxy `/api/*` to the `backend` service so the browser stays **same-origin** (no CORS issues).

**Dev password reset:** compose sets `CAMPUSCONNECT_EXPOSE_RESET_TOKEN_FOR_DEV=true` so `POST /api/auth/forgot-password` may include `devResetToken` in JSON for local testing only. **Disable in production.**

## Seeded accounts (`database/init.sql`)

| Email | Password | Role |
|-------|----------|------|
| admin@campusconnect.com | password | ADMIN |
| student@campusconnect.com | password | STUDENT |
| club@campusconnect.com | password | CLUB (club **APPROVED**) |

## Local development without Docker frontend proxy

- Profile **`local`** (default in `application.yml`) uses MySQL at `localhost:3306` (user `root` / `rootpassword` — adjust to match your machine).
- Run backend: `cd backend && mvn spring-boot:run`
- Serve the `frontend/` folder on any static port; set `window.CC_API_BASE = 'http://localhost:8080'` before `api.js` if you are **not** on port 3000 with a proxy.

## Role dashboards (HTML)

- **Student:** `pages/student/dashboard.html`, `bookings.html`, browse `pages/events.html`, `pages/ticket.html`, `pages/profile.html`
- **Club:** `pages/club/dashboard.html`, `events-manage.html`, `event-form.html`, `attendees.html`, `scanner.html` (camera + ZXing), `analytics.html`
- **Admin:** `pages/admin/dashboard.html`, `users.html`, `clubs.html`

## API overview

- **Auth:** `POST /api/auth/register|login|forgot-password|reset-password`, `GET /api/auth/me`
- **Public events:** `GET /api/public/events` (filters: `category`, `clubId`, `from`, `to`, `freeOnly`, `eventStatus`, `search`), `GET /api/public/events/{id}`, `GET /api/public/event-categories`
- **Tickets / scan:** `POST /api/tickets/book`, `GET /api/tickets/my-tickets`, `POST /api/tickets/verify-scan` (CLUB/ADMIN), downloads under `/api/tickets/{id}/download`
- **Payments (Razorpay):** `POST /api/payments/create-order`, `POST /api/payments/verify`, `POST /api/payments/complete-booking`, `GET /api/payments/my-transactions`, `GET /api/payments/invoice/{paymentId}`
- **Student portal:** `GET /api/student/dashboard/summary`, `PUT /api/student/tickets/{id}/cancel`
- **Club portal:** `/api/club/me`, `/api/club/dashboard/summary`, CRUD `/api/club/events`, attendees + CSV export, logo PATCH, event images POST
- **Admin portal:** `/api/admin/dashboard/summary`, users, clubs approve/reject, events list/moderate/cancel, scans & payments pages, audit log page
- **Profile & notifications:** `/api/profile`, `/api/notifications`

## CI

GitHub Actions workflow `.github/workflows/ci.yml` builds the backend, runs tests, and builds Compose images.

## Important backend files

- `SecurityConfig.java` — JWT, public routes, role paths (`/api/student/**`, `/api/club/**`, `/api/admin/**`), CORS with `allowedOriginPatterns("*")`.
- `JwtAuthenticationFilter.java` — Bearer token parsing.
- `TicketService.java` — seat limits, paid/free booking, notifications, cancel.
- `PaymentService.java` — Razorpay order + HMAC verify + invoice JSON.
- `ScanVerificationService.java` — one-time QR verification, scan logs.
- `ClubOrganizerService.java` / `AdminPlatformService.java` — role dashboards data.

## License

Use and modify for your campus / coursework as needed.
