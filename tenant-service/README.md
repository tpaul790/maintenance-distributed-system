# tenant-service

Tenant Management Service (port **8082**) — manages building staircases (`scari`), `apartments`, and `TENANT` user accounts (`users` with role `TENANT`).

All endpoints under `/api/tenants/**` are exposed through `api-gateway` and require the `ADMIN` role (`@AdminOnly`). Database schema is managed by Liquibase (`ddl-auto: none`).

## Endpoints

### Health
- `GET /api/tenants/health` — service health payload (`{"status":"UP","service":"tenant-service"}`)
- `GET /actuator/health` — Spring Boot Actuator health endpoint

### Scări (`/api/tenants/scari`)
- `GET /api/tenants/scari` — list all staircases sorted by name, including apartment count
- `GET /api/tenants/scari/{id}` — get a staircase by ID
- `GET /api/tenants/scari/{id}/apartments` — list apartments belonging to a staircase
- `POST /api/tenants/scari` — create a staircase (`{ "denumire": "..." }`)
- `PUT /api/tenants/scari/{id}` — update a staircase name
- `DELETE /api/tenants/scari/{id}` — delete an empty staircase (returns `409` if it still has apartments)

### Apartments (`/api/tenants/apartments`)
- `GET /api/tenants/apartments` — list apartments, optionally filtered by `?scaraId=...` and/or `?userId=...`
- `GET /api/tenants/apartments/{id}` — get an apartment by ID
- `POST /api/tenants/apartments` — create an apartment (`scaraId`, `numarApartament`, `suprafataUtila`, `numarPersoane`, optional `userId`)
- `PUT /api/tenants/apartments/{id}` — update an apartment
- `PATCH /api/tenants/apartments/{id}/tenant` — assign or unassign a tenant (`{ "userId": "<uuid>" | null }`)
- `DELETE /api/tenants/apartments/{id}` — delete an apartment

### Tenants (`/api/tenants`)
- `GET /api/tenants` — list all `TENANT` accounts along with their assigned apartments
- `GET /api/tenants/{id}` — get a `TENANT` account by ID
- `POST /api/tenants` — create a `TENANT` account (`{ "email": "...", "password": "..." }`, password stored with BCrypt)
- `PUT /api/tenants/{id}` — update a `TENANT` account's email and optionally password
- `DELETE /api/tenants/{id}` — delete an unassigned `TENANT` account (returns `409` if assigned to an apartment)
