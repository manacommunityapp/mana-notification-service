# mana-notification-service

Authoritative notification delivery, template rendering, channel preference, webhook status, and DLQ microservice extracted from `mana-community-notification`.

## Responsibilities & Boundaries
- **Owns**:
  - In-app notification inbox & WebSocket STOMP delivery (`/api/notifications/**`, `/ws/**`)
  - Email templates, SMS templates, visual themes (`V1__create_notification_tables.sql`)
  - Unified per-(community, user) notification channel preferences (`/api/v1/me/notification-preferences/channels`)
  - Domain event ingestion (`/api/notifications/events/message`, `/api/notifications/events`) authenticated via `X-Internal-Service-Key` (`ROLE_INTERNAL_SERVICE`) or `SUPER_ADMIN` JWT and deduplicated on `(event_id, event_type)` (`V2__domain_events_and_dlq.sql`)
  - Delivery logs, retry scheduling, webhook callbacks (`/api/notifications/webhooks/status` protected by HMAC/secret), and Dead-Letter Queue replay
- **Does NOT own**:
  - Community membership, business rules, passwords/sessions, or domain state transitions (those stay in `mana-community-service` / `mana-identity-service` and publish `DomainEventMessage` records via the transactional `domain_event_outbox`).

## Build & Verification
```powershell
.\mvnw.cmd test
```
