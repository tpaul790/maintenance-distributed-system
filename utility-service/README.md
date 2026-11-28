# utility-service

Utility & Billing Service (port **8083**) — manages monthly water meter readings (`index_logs`) and maintenance bill calculation, publishing, and downloads (`bills`).

All `/api/utilities/**` endpoints are routed through `api-gateway` (`ADMIN` and `TENANT`). In addition, `utility-service` validates the `jwt_token` JWT using the shared `JWT_SECRET` so:
- **`TENANT`** users can only read/submit/edit/delete readings for their own apartments (`apartments.user_id`) and can only view/download **published** (`status_trimisa = true`) bills for their own apartments.
- **`ADMIN`** users can inspect all apartments/readings, run monthly bill calculation, publish draft bills, and delete draft bills.

Database schema is managed by Liquibase (`ddl-auto: none`).

## Bill Calculation Formula

For a target billing month (`YYYY-MM`):
1. Water consumption is the reading recorded inside that month minus the latest reading strictly before the 1st of that month (if no prior reading exists, the current reading is used as consumption; if no reading exists for the month, water consumption is `0`).
2. Total amount (rounded to 2 decimals):
   `valoare_totala = consumApaRece * pretApaRece + consumApaCalda * pretApaCalda + numarPersoane * taxaPersoana + suprafataUtila * taxaSuprafata`
   Default tariffs when omitted: `pretApaRece = 12.50`, `pretApaCalda = 28.00`, `taxaPersoana = 35.00`, `taxaSuprafata = 2.50`.
3. Newly calculated bills are saved as drafts (`status_trimisa = false`) and skipped if already published (`status_trimisa = true`).

## Endpoints

- `GET /api/utilities/health` — returns `{"status":"UP","service":"utility-service"}`
- `GET /actuator/health` — Spring Boot Actuator health endpoint
- `GET /api/utilities/apartments` — list apartments visible to the current user
- `GET /api/utilities/index-logs` — list meter readings (`?apartmentId=...`, `?month=YYYY-MM`)
- `POST /api/utilities/index-logs` — submit a reading (one per apartment per month, non-decreasing, blocked if month's bill is published)
- `PUT /api/utilities/index-logs/{id}` — update a reading
- `DELETE /api/utilities/index-logs/{id}` — delete a reading
- `GET /api/utilities/bills` — list bills (`?apartmentId=...`, `?month=YYYY-MM`, `?statusTrimisa=true|false`)
- `GET /api/utilities/bills/{id}` — get a bill by ID
- `GET /api/utilities/bills/{id}/download` — download a formatted UTF-8 text invoice (`.txt`)
- `POST /api/utilities/bills/calculate` — **ADMIN only**: calculate/recalculate draft bills for `{ "month": "YYYY-MM", ... }`
- `POST /api/utilities/bills/publish` — **ADMIN only**: publish all draft bills for `{ "month": "YYYY-MM" }`
- `PATCH /api/utilities/bills/{id}/publish` — **ADMIN only**: publish a single draft bill
- `DELETE /api/utilities/bills/{id}` — **ADMIN only**: delete a draft bill (`409` if already published)
