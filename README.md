<<<<<<< HEAD
# TerraWatch Disaster Management System (Spring Boot 3 + Thymeleaf + MySQL 8.4)

Full-stack MVC disaster management application integrating Google Maps Satellite imagery, server-side Geocoding & Routes APIs, unregistered village detection, instant local authority alerting, and real-time WebSocket (STOMP) rescue team dispatch.

## Architecture

- **Frontend**: HTML5, CSS3, Vanilla JavaScript, Bootstrap 5, Thymeleaf template engine (no React, Angular, or Vue)
- **Backend**: Java 17+, Spring Boot 3.3.5, Spring MVC, Spring Data JPA, Hibernate, Spring Security 6, Spring WebSocket (STOMP)
- **Database**: MySQL 8.4 (`sql/schema-mysql84.sql`)
- **Layers**: Controller (`controller/`), Service (`service/`), Repository (`repository/`), Entity (`entity/`), DTO (`dto/`), Thymeleaf Views (`resources/templates/`)

## Prerequisites

- JDK 17+
- Maven 3.9+
- MySQL 8.4 running locally or in cloud
- Google Maps Platform API key with **Maps JavaScript API**, **Geocoding API**, and **Routes API** enabled

## Setup & Run

1. Initialize MySQL 8.4 schema:
   ```bash
   mysql -u root -p < sql/schema-mysql84.sql
   ```
2. Export environment variables (never commit secrets):
   ```bash
   export MYSQL_HOST=localhost
   export MYSQL_PORT=3306
   export MYSQL_DB=terrawatch_dms
   export MYSQL_USER=terrawatch_app
   export MYSQL_PASSWORD="your-strong-password"
   export GOOGLE_MAPS_API_KEY="your-restricted-maps-api-key"
   export GOOGLE_MAPS_MAP_ID="DEMO_MAP_ID"
   export BOOTSTRAP_ADMIN_EMAIL="admin@example.org"
   export BOOTSTRAP_ADMIN_PASSWORD="change-me-strong-password"
   ```
3. Build and start:
   ```bash
   mvn spring-boot:run
   ```
4. Open `http://localhost:8080`.

## Google Maps Compliance Notes

- Usage of Google Maps Platform APIs may incur costs on your Google Cloud billing account.
- Restrict your API key to HTTP referrers and required APIs (`Maps JavaScript API`, `Geocoding API`, `Routes API`).
- This system assists human coordinators and must not be used as an autonomous or sole life-safety emergency routing system. Field dispatchers must verify routes with local authorities.
=======
# Terra-watch
TerraWatch is an intelligent disaster response and humanitarian logistics platform built with Java Spring Boot and MySQL. It supports disaster monitoring, village detection, incident management, rescue team dispatch, interactive mapping, and coordinated emergency response.

Final URL : https://terrawatch-disaster-response.ai.studio/
>>>>>>> 4ef9750db949b63612d4cc27ebd6cb25321669f0
