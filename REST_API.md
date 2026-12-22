# TerraWatch RESTful API Reference

Base URL (Spring Boot): `http://localhost:8080`
Base URL (Live Preview): `http://localhost:3000`

All mutating requests in Spring Security include the `X-XSRF-TOKEN` cookie/header when using browser sessions (or `Authorization: Bearer <token>` on the live Express preview).

## Health & Authentication REST APIs

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `GET` | `/api/health` | Public | Health check with counts and admin slot status. |
| `GET` | `/api/auth/status` | Public | Returns `adminCount`, `maxAdminUsers` (2), `adminSlotsRemaining`, and `staffCount`. |
| `GET` | `/api/auth/captcha` (or `/captcha`) | Public | Generates a single-use SVG CAPTCHA challenge (5-min TTL) for Admin login. |
| `POST` | `/api/auth/setup-admin` (or `/setup-admin`) | Public (max 2) | Registers an Administrator account (strict maximum of 2 `ROLE_ADMIN` accounts). |
| `POST` | `/api/auth/register-staff` (or `/staff/register`) | Public | Registers a `ROLE_RESCUER` staff account with a required unique mobile number. |
| `POST` | `/api/auth/staff/otp/request` (or `/staff/otp/request`) | Public | Issues a 6-digit single-use OTP (BCrypt hashed, 5-min TTL, 10s cooldown). |
| `POST` | `/api/auth/staff/otp/verify` (or `/staff/otp/verify`) | Public | Verifies the 6-digit OTP (max 5 attempts) and establishes an authenticated staff session. |

## Disaster Incidents

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `GET` | `/api/incidents` | Authenticated | List all disaster incidents ordered newest first. |
| `GET` | `/api/incidents/{id}` | Authenticated | Fetch a single incident by ID. |
| `POST` | `/api/incidents` | Authenticated | Report a new disaster incident, detect nearby unregistered villages, and broadcast alerts. |
| `PATCH` | `/api/incidents/{id}/status` | Authenticated | Update status (`OPEN`, `DISPATCHED`, `CONTAINED`, `RESOLVED`). |
| `DELETE` | `/api/incidents/{id}` | `ROLE_ADMIN` | Delete an incident record. |

## Unregistered Villages & Satellite Geocoding

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `GET` | `/api/villages` | Authenticated | List detected unregistered villages. |
| `GET` | `/api/villages/{id}` | Authenticated | Fetch a single detected village. |
| `POST` | `/api/villages/scan` | Authenticated | JSON body `{ "latitude", "longitude", "provisionalName", "estimatedHouseholds" }` or query params `?lat=&lng=&name=&households=`. |
| `PATCH` | `/api/villages/{id}/verify` | `ADMIN` / `AUTHORITY` | Mark an unregistered village as `VERIFIED`. |
| `PATCH` | `/api/villages/{id}/status` | `ADMIN` / `AUTHORITY` | Update status (`AUTHORITY_NOTIFIED`, `VERIFIED`, `REGISTERED`). |
| `GET` | `/api/maps/reverse-geocode?lat=&lng=` | Authenticated | Reverse-geocode coordinates via Google Geocoding API. |

## Local Authority Alerts

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `GET` | `/api/alerts` | Authenticated | List the latest 50 authority alerts. |
| `GET` | `/api/alerts/unread` | Authenticated | List unacknowledged alerts. |
| `POST` | `/api/alerts/{id}/acknowledge` | Authenticated | Acknowledge an alert with coordinator timestamp and user. |

## Rescue Teams & Dispatch

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `GET` | `/api/teams` | Authenticated | List rescue teams and live availability status. |
| `PATCH` | `/api/teams/{id}/status` | Authenticated | Update rescue unit status (`AVAILABLE`, `EN_ROUTE`, `ON_SITE`, `OFF_DUTY`). |
| `GET` | `/api/dispatch` | Authenticated | List all rescue dispatch assignments. |
| `POST` | `/api/dispatch` | `ADMIN` / `AUTHORITY` | Dispatch a rescue unit with Google Routes API traffic-aware ETA and polyline. |
| `PATCH` | `/api/dispatch/{id}/status` | Authenticated | Advance assignment status (`DISPATCHED`, `EN_ROUTE`, `ON_SITE`, `COMPLETED`, `CANCELLED`). |

## Staff Operations & Field Reports

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `GET` | `/api/staff/roster` | Authenticated | List active field staff roster with masked/non-secret metadata and duty status. |
| `POST` | `/api/staff/shift` | Authenticated | Check in or switch duty status (`ON_DUTY`, `EN_ROUTE`, `ON_SITE`, `OFF_DUTY`). |
| `GET` | `/api/field-reports` | Authenticated | List submitted field SITREPs newest first. |
| `POST` | `/api/field-reports` | Authenticated | Submit a new field situation report (SITREP). |

## Real-Time Notifications (WebSocket)

- **Spring Boot STOMP endpoint**: `/ws`
- **Live preview WebSocket**: `ws://localhost:3000/ws` (`alert:created`, `incident:created`, `village:detected`, `dispatch:created`, `team:updated`, `report:created`, `staff:updated`)
