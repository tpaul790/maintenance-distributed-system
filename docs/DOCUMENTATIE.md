# Documentația Proiectului: Distributed Maintenance Management System (`maintenance-distributed-system`)

**Sistem distribuit bazat pe microservicii pentru administrarea asociațiilor de proprietari, gestionarea locatarilor, citirea contoarelor de apă și facturarea lunară a întreținerii.**

---

## Cuprins

1. [Prezentare Generală și Cerințe Minimale (`docs`)](#1-prezentare-generală-și-cerințe-minimale-docs)
2. [Arhitectura Sistemului](#2-arhitectura-sistemului)
   - [2.1. Topologia Containerelor și Rolul Microserviciilor](#21-topologia-containerelor-și-rolul-microserviciilor)
   - [2.2. Diagrama Generală a Arhitecturii](#22-diagrama-generală-a-arhitecturii)
   - [2.3. Schema Bazei de Date și Ownership-ul Tabelelor](#23-schema-bazei-de-date-și-ownership-ul-tabelelor)
   - [2.4. Fluxurile End-to-End (Autentificare, Utilități, Înrolare)](#24-fluxurile-end-to-end-autentificare-utilități-înrolare)
   - [2.5. Arhitectura Internă a `utility-service` și Ciclul de Viață al Facturilor](#25-arhitectura-internă-a-utility-service-și-ciclul-de-viață-al-facturilor)
3. [Precizarea Intrărilor și Explicarea Ieșirilor](#3-precizarea-intrărilor-și-explicarea-ieșirilor)
   - [3.1. Convenții Generale (Autentificare, Headere, Erori)](#31-convenții-generale-autentificare-headere-erori)
   - [3.2. Intrări și Ieșiri: `auth-service`](#32-intrări-și-ieșiri-auth-service)
   - [3.3. Intrări și Ieșiri: `tenant-service`](#33-intrări-și-ieșiri-tenant-service)
   - [3.4. Intrări și Ieșiri: `utility-service`](#34-intrări-și-ieșiri-utility-service)
   - [3.5. Formula de Calcul și Regulile de Validare](#35-formula-de-calcul-și-regulile-de-validare)
4. [Capturi Semnificative (Execuție API, Chitanță & UI)](#4-capturi-semnificative-execuție-api-chitanță--ui)
   - [4.1. Capturi API și Răspunsuri Reale (`curl` / JSON)](#41-capturi-api-și-răspunsuri-reale-curl--json)
   - [4.2. Captură Chitanță Generată (`.txt`)](#42-captură-chitanță-generată-txt)
   - [4.3. Capturi de Ecran UI (`frontend`)](#43-capturi-de-ecran-ui-frontend)
5. [Descrierea Implementării până la Nivel de Funcționalitate a Fiecărei Metode](#5-descrierea-implementării-până-la-nivel-de-funcționalitate-a-fiecărei-metode)
   - [5.1. Microserviciul `api-gateway`](#51-microserviciul-api-gateway)
   - [5.2. Microserviciul `auth-service`](#52-microserviciul-auth-service)
   - [5.3. Microserviciul `tenant-service`](#53-microserviciul-tenant-service)
   - [5.4. Microserviciul `utility-service`](#54-microserviciul-utility-service)
   - [5.5. Aplicația Web `frontend`](#55-aplicația-web-frontend)
   - [5.6. Suita de Teste Unitare](#56-suita-de-teste-unitare)
6. [Structura de Directoare, Fișierele și Sursele Comentate](#6-structura-de-directoare-fișierele-și-sursele-comentate)
   - [6.1. Arborele Complet de Directoare și Fișiere](#61-arborele-complet-de-directoare-și-fișiere)
   - [6.2. Surse Reprezentative Comentate](#62-surse-reprezentative-comentate)
7. [Arhivele și Dependențele Folosite în Aplicație](#7-arhivele-și-dependențele-folosite-în-aplicație)

---

## 1. Prezentare Generală și Cerințe Minimale (`docs`)

### 1.1. Scopul Aplicației și Domeniul Funcțional

`maintenance-distributed-system` este o platformă web distribuită destinată administrării asociațiilor de proprietari. Aplicația separă responsabilitățile în microservicii distincte orchestrate în containere Docker:

- **Administratori (`ADMIN`)**: gestionează blocul propriu (`buildings`), scările (`entrances`), apartamentele (`apartments`), înrolează sau evacuează locatari (`TENANT`) prin creare/asociere automată de conturi, vizualizează toate citirile de contoare din blocul administrat, rulează calculul lunar al întreținerii cu tarife personalizabile, publică facturile și pot șterge facturi aflate în starea `Draft`.
- **Locatari (`TENANT`)**: își gestionează profilul și parola, vizualizează apartamentele asociate contului lor, transmit/editează/șterg citirile lunare de apă rece și apă caldă (`index_logs`) atâta timp cât factura lunii nu a fost publicată și vizualizează/descarcă facturile publicate (`bills`) în format text (`.txt`).

### 1.2. Tehnologii Utilizate

| Componentă | Tehnologie / Versiune |
| :--- | :--- |
| Limbaj backend & Runtime | Java 21 (`eclipse-temurin:21-jre-alpine`) |
| Framework backend | Spring Boot `3.5.7` (Web, Security, Data JPA, Validation, Actuator) |
| API Gateway | Spring Cloud Gateway Server MVC (`spring-cloud-dependencies 2025.0.0`) |
| Securitate & Token-uri | JWT semnat HMAC-SHA256 (`jjwt 0.12.6`), parole BCrypt (`BCryptPasswordEncoder`) |
| Bază de date & Migrări | PostgreSQL `16-alpine` + Liquibase `4.29` (`5` changelog-uri) |
| Frontend SPA | React `18.3.1`, TypeScript `5.6.3`, Vite `5.4.11`, Tailwind CSS `3.4.16`, Axios `1.7.9` |
| Build & Containerizare | Maven `3.9`, Node `20-alpine`, Docker & Docker Compose |

### 1.3. Cerințe de Sistem, Configurare și Rulare

#### Cerințe minime
- **Docker** și **Docker Compose v2** (pentru rularea completă a celor 7 containere);
- *(Opțional, pentru dezvoltare/testare locală fără Docker)*: **JDK 21**, **Maven 3.9+**, **Node.js 20+**.

#### Variabile de mediu (`.env` / `docker-compose.yml`)

Fișierul [`.env.example`](../.env.example) și [`docker-compose.yml`](../docker-compose.yml) definesc parametrii de configurare cu valori implicite pentru mediul local:

| Variabilă | Valoare implicită | Utilizată de | Rol |
| :--- | :--- | :--- | :--- |
| `POSTGRES_DB` | `maintenance_db` | `postgres`, `liquibase`, servicii backend | Numele bazei de date |
| `POSTGRES_USER` | `postgres` | `postgres`, `liquibase`, servicii backend | Utilizator PostgreSQL |
| `POSTGRES_PASSWORD` | `postgres` | `postgres`, `liquibase`, servicii backend | Parolă PostgreSQL |
| `JWT_SECRET` | `change-me-please-use-a-long-random-secret-at-least-32-chars` | `auth-service`, `api-gateway`, `utility-service` | Cheie HMAC-SHA256 (minim 256 biți / 32 caractere) |
| `JWT_EXPIRATION_MINUTES` | `480` | `auth-service` | Durata de viață a token-ului JWT (8 ore) |
| `FRONTEND_URL` | `http://localhost:3000` | `api-gateway` | Origine permisă în CORS și destinație redirect `302` |
| `VITE_API_URL` | `http://localhost:8080` | `frontend` (la build) | URL-ul de bază al gateway-ului |
| `AUTH_SERVICE_URL` | `http://auth-service:8081` | `api-gateway`, `tenant-service` | URL intern pentru `auth-service` |
| `TENANT_SERVICE_URL` | `http://tenant-service:8082` | `api-gateway` | URL intern pentru `tenant-service` |
| `UTILITY_SERVICE_URL` | `http://utility-service:8083` | `api-gateway` | URL intern pentru `utility-service` |

#### Comenzi de pornire, oprire și testare

```bash
# 1. (Opțional) Copiere fișier de configurare
cp .env.example .env

# 2. Construire și pornire a întregului sistem distribuit
docker compose up --build

# 3. Oprire și ștergere volum bază de date (reset complet la starea seed)
docker compose down -v

# 4. Rulare teste unitare per microserviciu (local cu Maven)
cd auth-service && mvn test
cd ../tenant-service && ./mvnw test
cd ../utility-service && mvn test
```

#### Puncte de acces și conturi inițiale (Liquibase Seed)

- **Aplicație Web (`frontend`)**: `http://localhost:3000`
- **API Gateway (`api-gateway`)**: `http://localhost:8080`
- **Utility Service direct (`utility-service`)**: `http://localhost:8083`
- **PostgreSQL (`postgres`)**: `localhost:5432` (baza `maintenance_db`)

Utilizatorii inițiali inserați de [`002-seed-initial-data.yaml`](../liquibase/changelog/002-seed-initial-data.yaml):

| Email | Parolă | Rol | Date inițiale asociate |
| :--- | :--- | :--- | :--- |
| `admin@asociatie.ro` | `Admin123!` | `ADMIN` | Administrează blocul `Str. Teilor nr. 17, Bl. C4, Cluj-Napoca 400123` (`Entrance A`, `Entrance B`, 3 apartamente) |
| `locatar@asociatie.ro` | `Locatar123!` | `TENANT` | Titular al apartamentului `1` din `Entrance A` (`52.5 m²`, `2` persoane) |

---

## 2. Arhitectura Sistemului

### 2.1. Topologia Containerelor și Rolul Microserviciilor

Sistemul rulează pe rețeaua Docker bridge `maintenance-net` și este alcătuit din **7 containere**:

1. **`frontend`** (`maintenance-frontend`, port `3000`): SPA React servit prin `vite preview`. Trimite toate cererile HTTP către `api-gateway` folosind Axios cu `withCredentials: true`, astfel încât cookie-ul `jwt_token` să fie inclus automat.
2. **`api-gateway`** (`maintenance-api-gateway`, port `8080`): Punct unic de intrare extern în sistem. Configurează CORS pentru `FRONTEND_URL`, validează cookie-ul `jwt_token` în `JwtCookieAuthenticationFilter`, aplică politicile declarative de roluri din `RoutePolicies` (`/api/tenants/**` → `@AdminOnly`, `/api/utilities/**` → `@RequireRoles({ADMIN, TENANT})`, `/api/auth/**` → public) și propagă identitatea de încredere prin header-ul `X-User-Id` (ștergând orice `X-User-Id` falsificat venit de la client).
3. **`auth-service`** (`maintenance-auth-service`, port intern `8081`): Gestionează autentificarea (`POST /api/auth/login`, `POST /api/auth/logout`), profilul utilizatorului logat (`/api/auth/me`, `/api/auth/me/password`) și endpoint-ul intern `POST /internal/users/tenants` apelat de `tenant-service` la înrolarea locatarilor. Emite JWT-uri HMAC-SHA256 și verifică parolele cu BCrypt.
4. **`tenant-service`** (`maintenance-tenant-service`, port intern `8082`): Gestionează blocul administratorului, scările și apartamentele (inclusiv filtrarea după statusul de asignare și înrolarea/evacuarea locatarilor). Se bazează pe header-ul `X-User-Id` injectat de `api-gateway` și apelează sincron `auth-service` prin `RestClient` (`AuthClient`) atunci când asignează un locatar unui apartament.
5. **`utility-service`** (`maintenance-utility-service`, port `8083`, expus și pe host `8083:8083`): Gestionează citirile lunare de contoare (`index_logs`) și calculul, publicarea, listarea, ștergerea și descărcarea facturilor (`bills`). Aplică **defense-in-depth**: re-validează independent JWT-ul (din cookie-ul `jwt_token` sau din header-ul `Authorization: Bearer`) și aplică izolarea multi-tenant atât pentru locatari (`user.id()`), cât și pentru administratori (`building.admin_id`).
6. **`postgres`** (`maintenance-postgres`, port `5432`): Instanță PostgreSQL 16 Alpine cu volum persistent `postgres_data`. Implementează modelul **Shared Database** cu separare logică a ownership-ului pe tabele.
7. **`liquibase`** (`maintenance-liquibase`, container one-shot `restart: "no"`): Rulează migrările Liquibase (`001`–`005`) imediat ce `postgres` devine `healthy`. Toate cele trei microservicii de date au `depends_on: liquibase: condition: service_completed_successfully` și `spring.jpa.hibernate.ddl-auto: none`.

### 2.2. Diagrama Generală a Arhitecturii

```mermaid
flowchart TB
    Browser["Browser / Client HTTP (Postman, curl)"]

    subgraph Docker["Retea Docker: maintenance-net"]
        FE["frontend\nReact 18 + Vite + TS\nPort: 3000"]
        GW["api-gateway\nSpring Cloud Gateway MVC\nPort: 8080"]
        AUTH["auth-service\nSpring Boot 3.5.7\nPort intern: 8081"]
        TENANT["tenant-service\nSpring Boot 3.5.7\nPort intern: 8082"]
        UTIL["utility-service\nSpring Boot 3.5.7\nPort: 8083"]
        LIQ["liquibase 4.29\nMigrari one-shot (001..005)"]
        PG[("postgres\nPostgreSQL 16 Alpine\nmaintenance_db:5432")]
    end

    Browser -->|"HTTP :3000"| FE
    Browser -->|"REST /api/** + Cookie jwt_token :8080"| GW
    Browser -.->|"REST direct + Bearer / Cookie :8083"| UTIL
    FE -->|"VITE_API_URL=http://localhost:8080"| GW

    GW -->|"/api/auth/** (Public / Cookie la /me)"| AUTH
    GW -->|"/api/tenants/** (ADMIN + X-User-Id)"| TENANT
    GW -->|"/api/utilities/** (ADMIN/TENANT + X-User-Id + JWT)"| UTIL

    TENANT -->|"POST /internal/users/tenants (RestClient)"| AUTH

    LIQ -->|"Aplica changelog-master la pornire"| PG
    AUTH -->|"RW: users"| PG
    TENANT -->|"RW: buildings, entrances, apartments\nRO: users (UserRef)"| PG
    UTIL -->|"RW: index_logs, bills\nRO: buildings, entrances, apartments, users (*Ref)"| PG
```

### 2.3. Schema Bazei de Date și Ownership-ul Tabelelor

Schema rezultă din executarea secvențială a celor 5 changelog-uri Liquibase din [`db.changelog-master.yaml`](../liquibase/changelog/db.changelog-master.yaml):
1. [`001-create-schema.yaml`](../liquibase/changelog/001-create-schema.yaml) — creează tabelele `users`, `scari`, `apartments`, `index_logs`, `bills` + constrângeri și indecși;
2. [`002-seed-initial-data.yaml`](../liquibase/changelog/002-seed-initial-data.yaml) — inserează utilizatorii, scările și apartamentele inițiale;
3. [`003-create-buildings.yaml`](../liquibase/changelog/003-create-buildings.yaml) — adaugă tabelul `buildings`, blochează `admin_id -> users(id)` și leagă `scari.building_id -> buildings(id)`;
4. [`004-rename-to-english.yaml`](../liquibase/changelog/004-rename-to-english.yaml) — redenumește tabelele/coloanele din română în engleză (`scari` → `entrances`, `suprafata_utila` → `usable_area`, `status_trimisa` → `published`, etc.);
5. [`005-add-user-names.yaml`](../liquibase/changelog/005-add-user-names.yaml) — adaugă coloanele `first_name` și `last_name` în tabela `users`.

```mermaid
erDiagram
    users {
        UUID id PK
        VARCHAR email UK "NOT NULL"
        VARCHAR password_hash "NOT NULL (BCrypt)"
        VARCHAR role "NOT NULL (ADMIN | TENANT)"
        VARCHAR first_name "VARCHAR(100), NULLABLE"
        VARCHAR last_name "VARCHAR(100), NULLABLE"
    }

    buildings {
        UUID id PK
        VARCHAR address "NOT NULL"
        UUID admin_id FK "NOT NULL -> users.id"
    }

    entrances {
        UUID id PK
        VARCHAR name "NOT NULL"
        UUID building_id FK "NOT NULL -> buildings.id"
    }

    apartments {
        UUID id PK
        UUID entrance_id FK "NOT NULL -> entrances.id"
        VARCHAR apartment_number "NOT NULL"
        DOUBLE usable_area "NOT NULL"
        INTEGER persons_count "NOT NULL"
        UUID user_id FK "NULLABLE -> users.id"
    }

    index_logs {
        UUID id PK
        UUID apartment_id FK "NOT NULL -> apartments.id"
        DOUBLE cold_water_index "NOT NULL"
        DOUBLE hot_water_index "NOT NULL"
        DATE submitted_on "NOT NULL"
    }

    bills {
        UUID id PK
        UUID apartment_id FK "NOT NULL -> apartments.id"
        DOUBLE total_amount "NOT NULL"
        DATE billing_month "NOT NULL (ziua 1 a lunii)"
        BOOLEAN published "NOT NULL (default false)"
    }

    users ||--o{ buildings : "admin_id administreaza"
    buildings ||--o{ entrances : "building_id contine"
    entrances ||--o{ apartments : "entrance_id contine"
    users ||--o{ apartments : "user_id locuieste"
    apartments ||--o{ index_logs : "apartment_id inregistreaza"
    apartments ||--o{ bills : "apartment_id genereaza"
```

| Tabel | Serviciu Deținător (Read/Write) | Servicii cu Acces Read-Only | Clase `*Ref` în `utility-service` / `tenant-service` |
| :--- | :--- | :--- | :--- |
| `users` | `auth-service` (`User`) | `tenant-service`, `utility-service` | `tenant.entity.UserRef`, `utility.entity.UserRef` |
| `buildings` | `tenant-service` (`Building`) | `utility-service` | `utility.entity.BuildingRef` |
| `entrances` | `tenant-service` (`Entrance`) | `utility-service` | `utility.entity.EntranceRef` |
| `apartments` | `tenant-service` (`Apartment`) | `utility-service` | `utility.entity.ApartmentRef` |
| `index_logs` | `utility-service` (`IndexLog`) | — | — |
| `bills` | `utility-service` (`Bill`) | — | — |

### 2.4. Fluxurile End-to-End (Autentificare, Utilități, Înrolare)

```mermaid
sequenceDiagram
    actor U as Utilizator (SPA)
    participant GW as api-gateway (:8080)
    participant AUTH as auth-service (:8081)
    participant TEN as tenant-service (:8082)
    participant UTIL as utility-service (:8083)
    participant DB as PostgreSQL

    Note over U,DB: Flux 1: Autentificare
    U->>GW: POST /api/auth/login {email, password}
    GW->>AUTH: Proxy POST /api/auth/login
    AUTH->>DB: SELECT * FROM users WHERE lower(email) = ?
    DB-->>AUTH: User (passwordHash, role, id)
    AUTH->>AUTH: BCrypt matches + generare JWT (sub, role, userId)
    AUTH-->>GW: 200 OK + Set-Cookie: jwt_token=... + LoginResponse
    GW-->>U: 200 OK + Cookie jwt_token

    Note over U,DB: Flux 2: Inrolare locatar in apartament (ADMIN)
    U->>GW: PUT /api/tenants/apartments/{id}/tenant {email}
    GW->>GW: Valideaza JWT + @AdminOnly + injecteaza X-User-Id
    GW->>TEN: Proxy PUT + X-User-Id (adminId)
    TEN->>DB: Verifica building/apartment si ca user_id IS NULL
    TEN->>AUTH: POST /internal/users/tenants {email}
    AUTH->>DB: Cauta user sau creeaza TENANT nou cu parola random BCrypt
    AUTH-->>TEN: 200 OK {id, email}
    TEN->>DB: UPDATE apartments SET user_id = tenantId WHERE id = ?
    TEN-->>GW: 200 OK ApartmentResponse
    GW-->>U: 200 OK ApartmentResponse

    Note over U,DB: Flux 3: Cerere catre utility-service (ADMIN / TENANT)
    U->>GW: GET /api/utilities/bills (Cookie: jwt_token=...)
    GW->>GW: Valideaza JWT + @RequireRoles({ADMIN, TENANT}) + X-User-Id
    GW->>UTIL: Proxy GET /api/utilities/bills + Cookie + X-User-Id
    UTIL->>UTIL: JwtAuthenticationFilter re-valideaza JWT (Cookie sau Bearer)
    UTIL->>DB: SELECT bills JOIN apartments/entrances/buildings/users (scoped pe rol)
    DB-->>UTIL: List<Bill>
    UTIL-->>GW: 200 OK List<BillDto>
    GW-->>U: 200 OK List<BillDto>
```

### 2.5. Arhitectura Internă a `utility-service` și Ciclul de Viață al Facturilor

#### Arhitectura stratificată internă a `utility-service`

```mermaid
flowchart TB
    subgraph Security["Securitate & Config"]
        SC["SecurityConfig"]
        JAF["JwtAuthenticationFilter"]
        JV["JwtValidator"]
        AU["AuthenticatedUser"]
        AP["AppProperties"]
    end

    subgraph Web["Web / REST & Erori"]
        HC["HealthController"]
        AC["ApartmentController"]
        ILC["IndexLogController"]
        BC["BillController"]
        GEH["GlobalExceptionHandler"]
    end

    subgraph Service["Servicii de Aplicatie"]
        AG["AccessGuard"]
        ILS["IndexLogService"]
        BS["BillService"]
    end

    subgraph Domain["Domeniu Pur (Java fara Spring)"]
        RH["ReadingHistory"]
        CALC["BillCalculator"]
        TAR["Tariffs"]
        WU["WaterUsage"]
        FMT["BillReceiptFormatter"]
    end

    subgraph Repo["Persistenta & Specificatii"]
        AR["ApartmentRepository"]
        ILR["IndexLogRepository + IndexLogFilter"]
        BR["BillRepository + BillFilter"]
    end

    subgraph Entities["Entitati JPA"]
        IL["IndexLog (RW)"]
        BILL["Bill (RW)"]
        AREF["ApartmentRef (RO)"]
        EREF["EntranceRef (RO)"]
        BREF["BuildingRef (RO)"]
        UREF["UserRef (RO)"]
    end

    SC --> JAF --> JV --> AU
    AP --> SC
    AP --> JV

    AC --> AG
    ILC --> ILS
    BC --> BS
    Web -.->|"Exceptii @RestControllerAdvice"| GEH

    ILS --> AG
    ILS --> RH
    ILS --> ILR
    ILS --> BR

    BS --> AG
    BS --> RH
    BS --> CALC
    BS --> TAR
    BS --> WU
    BS --> FMT
    BS --> ILR
    BS --> BR

    AG --> AR
    AR --> AREF
    ILR --> IL
    BR --> BILL
    AREF --> EREF
    EREF --> BREF
    AREF --> UREF
```

#### Ciclul de viață al facturilor (`bills`)

```mermaid
stateDiagram-v2
    [*] --> Inexistent
    Inexistent --> Draft : "POST /api/utilities/bills/calculate\n(published = false)"
    Draft --> Draft : "POST /api/utilities/bills/calculate\n(recalculateDrafts != false)\nEdit/Delete IndexLog permis"
    Draft --> [*] : "DELETE /api/utilities/bills/{id}\n(doar ADMIN)"
    Draft --> Published : "POST /api/utilities/bills/publish sau\nPATCH /api/utilities/bills/{id}/publish"
    Published --> Published : "Calculate omite (skipped++)\nDelete -> 409 Conflict\nEdit/Delete/Insert IndexLog -> 409 Conflict"
```

---

## 3. Precizarea Intrărilor și Explicarea Ieșirilor

### 3.1. Convenții Generale (Autentificare, Headere, Erori)

- **Transmiterea autentificării**:
  - Prin `api-gateway` (`:8080`): cookie-ul `jwt_token=<JWT>` (citit de `JwtCookieAuthenticationFilter`).
  - Direct pe `utility-service` (`:8083`): cookie-ul `jwt_token=<JWT>` **sau** header-ul `Authorization: Bearer <JWT>`.
  - Header intern `X-User-Id`: injectat exclusiv de `api-gateway` (`IdentityHeaders.forward()`) din claim-ul `userId` al JWT-ului după ștergerea oricărei valori trimise de client. `tenant-service` cere acest header obligatoriu.
- **Formatul JSON unitar pentru erori** (respectat de toate serviciile):
  ```json
  {
    "status": 400,
    "error": "Bad Request",
    "message": "Descrierea erorii"
  }
  ```
  (`DownstreamExceptionHandler` din `api-gateway` adaugă și câmpul `"path"` la `503 Service Unavailable`).
- **Coduri HTTP principale**:
  - `200 OK`, `201 Created`, `204 No Content` — succes;
  - `302 Found` — redirect către `FRONTEND_URL/login` doar pentru navigări browser (`Accept: text/html`) neautentificate pe rute non-`/api/**`;
  - `400 Bad Request` — validare eșuată, JSON malformat, UUID/dată invalidă, index descrescător;
  - `401 Unauthorized` — JWT lipsă, expirat sau cu semnătură invalidă (sau lipsă `X-User-Id` în `tenant-service`);
  - `403 Forbidden` — rol insuficient (`TENANT` pe `/api/tenants/**` sau pe acțiuni admin din `utility-service`) ori acces la apartament străin;
  - `404 Not Found` — resursă inexistentă (sau factură `Draft` ascunsă intenționat față de `TENANT` în `utility-service`);
  - `409 Conflict` — duplicat (scară/apartament/index în aceeași lună), apartament ocupat, email de `ADMIN` la înrolare, modificare/ștergere pe factură publicată;
  - `502 Bad Gateway` — `tenant-service` nu poate contacta `auth-service` la înrolare;
  - `503 Service Unavailable` — `api-gateway` nu poate contacta un microserviciu downstream.

### 3.2. Intrări și Ieșiri: `auth-service`

| Endpoint | Acces | Intrare (Headers / Params / Body JSON) | Ieșire (Status & Payload) |
| :--- | :--- | :--- | :--- |
| `POST /api/auth/login` | Public | `LoginRequest`: `{"email": String @NotBlank @Email, "password": String @NotBlank}` | `200 OK` + header `Set-Cookie: jwt_token=...; Path=/; Max-Age=28800; SameSite=Lax` + `{"token", "email", "role"}` (`401` dacă credențialele sunt invalide) |
| `POST /api/auth/logout` | Public | Fără body | `204 No Content` + `Set-Cookie: jwt_token=; Max-Age=0` |
| `GET /api/auth/me` | Autentificat (`jwt_token` cookie) | Cookie `jwt_token` | `200 OK` `UserResponse`: `{"id", "email", "role", "firstName", "lastName"}` (`401` dacă lipsește/invalid) |
| `PUT /api/auth/me` | Autentificat (`jwt_token` cookie) | Cookie `jwt_token` + `UpdateUserRequest`: `{"firstName": @NotBlank @Size(max=100), "lastName": @NotBlank @Size(max=100)}` | `200 OK` `UserResponse` actualizat |
| `PUT /api/auth/me/password` | Autentificat (`jwt_token` cookie) | Cookie `jwt_token` + `UpdatePasswordRequest`: `{"currentPassword": @NotBlank, "newPassword": @NotBlank @Size(min=8, max=72)}` | `204 No Content` (`400` dacă parola curentă e greșită, identică cu cea nouă sau >72 bytes UTF-8) |
| `POST /internal/users/tenants` | Intern (`tenant-service`) | `TenantAccountRequest`: `{"email": String @NotBlank @Email}` | `200 OK` `{"id": UUID, "email": String}` (`409` dacă email-ul aparține unui `ADMIN`) |

### 3.3. Intrări și Ieșiri: `tenant-service`

Toate rutele `/api/tenants/**` sunt permise exclusiv rolului `ADMIN` (`@AdminOnly` în `api-gateway`) și primesc `X-User-Id: <adminUuid>`.

| Endpoint | Intrare (Params / Body JSON) | Ieșire (Status & Payload) |
| :--- | :--- | :--- |
| `GET /api/tenants/buildings/overview` | `X-User-Id` | `200 OK` `{"id": UUID, "address": String}` (`404` dacă adminul nu are bloc) |
| `PUT /api/tenants/buildings/overview` | `UpdateBuildingRequest`: `{"address": @NotBlank @Size(max=255)}` | `200 OK` `{"id", "address"}` |
| `GET /api/tenants/buildings/entrances` | `X-User-Id` | `200 OK` `List<EntranceResponse>`: `[{"id", "name"}]` |
| `POST /api/tenants/buildings/entrances` | `EntranceRequest`: `{"name": @NotBlank @Size(max=100)}` | `201 Created` `{"id", "name"}` (`409` duplicat case-insensitive) |
| `PUT /api/tenants/buildings/entrances/{id}` | Path `{id}` + `EntranceRequest` | `200 OK` `{"id", "name"}` (`404` / `409`) |
| `DELETE /api/tenants/buildings/entrances/{id}` | Path `{id}` | `204 No Content` (`409` dacă scara mai are apartamente) |
| `GET /api/tenants/apartments` | Query `entranceId` (UUID, obligatoriu), `assignmentStatus` (`ASSIGNED` \| `UNASSIGNED` \| `ANY`, default `ANY`) | `200 OK` `List<ApartmentResponse>`: `[{"id", "entranceId", "number", "usableArea", "occupants", "tenant": {"id","firstName","lastName","email","role"} \| null}]` |
| `GET /api/tenants/apartments/{id}` | Path `{id}` | `200 OK` `ApartmentOverviewResponse` (include obiectul `entrance` complet) |
| `POST /api/tenants/apartments` | `CreateApartmentRequest`: `{"entranceId", "number", "usableArea" (>0), "occupants" (>=0)}` | `201 Created` `ApartmentResponse` (`409` număr duplicat în scară) |
| `PUT /api/tenants/apartments/{id}` | Path `{id}` + `UpdateApartmentRequest` (`number`, `usableArea`, `occupants`) | `200 OK` `ApartmentResponse` (`404` / `409`) |
| `DELETE /api/tenants/apartments/{id}` | Path `{id}` | `204 No Content` (`409` dacă există `index_logs`/`bills` care îl referă) |
| `PUT /api/tenants/apartments/{id}/tenant` | Path `{id}` + `AssignTenantRequest`: `{"email": @NotBlank @Email}` | `200 OK` `ApartmentResponse` cu `tenant` populat (`409` ocupat / email ADMIN; `502` dacă `auth-service` nu răspunde) |
| `DELETE /api/tenants/apartments/{id}/tenant` | Path `{id}` | `200 OK` `ApartmentResponse` cu `tenant: null` |

### 3.4. Intrări și Ieșiri: `utility-service`

| Endpoint | Acces | Intrare (Query / Path / Body) | Ieșire (Status & Payload) |
| :--- | :--- | :--- | :--- |
| `GET /api/utilities/health` | Public | — | `200 OK` `{"status": "UP", "service": "utility-service"}` |
| `GET /actuator/health` | Public | — | `200 OK` Spring Boot Actuator health JSON |
| `GET /api/utilities/apartments` | `ADMIN`, `TENANT` | JWT | `200 OK` `List<ApartmentDto>` (`ADMIN`: apartamentele din blocul său; `TENANT`: doar apartamentele sale) |
| `GET /api/utilities/index-logs` | `ADMIN`, `TENANT` | Query opțional `?apartmentId=<UUID>&month=<YYYY-MM>` | `200 OK` `List<IndexLogDto>` ordonate descrescător după `submittedOn` (`400` lună invalidă, `403` apartament străin) |
| `POST /api/utilities/index-logs` | `ADMIN`, `TENANT` | `IndexLogRequest`: `{"apartmentId": UUID @NotNull, "coldWaterIndex": Double >= 0, "hotWaterIndex": Double >= 0, "submittedOn": LocalDate (opțional, default azi)}` | `201 Created` `IndexLogDto` (`400` index < anterior, `403` fără acces, `404` apt lipsă, `409` duplicat în lună sau factură publicată) |
| `PUT /api/utilities/index-logs/{id}` | `ADMIN`, `TENANT` | Path `{id}` + `IndexLogRequest` | `200 OK` `IndexLogDto` (aceleași validări + verificare publicare și pe luna veche, și pe cea nouă) |
| `DELETE /api/utilities/index-logs/{id}` | `ADMIN`, `TENANT` | Path `{id}` | `204 No Content` (`409` dacă factura lunii e publicată) |
| `GET /api/utilities/bills` | `ADMIN`, `TENANT` | Query opțional `?apartmentId=<UUID>&month=<YYYY-MM>&published=<bool>` | `200 OK` `List<BillDto>` (pentru `TENANT`, `published` este forțat `true`) |
| `GET /api/utilities/bills/{id}` | `ADMIN`, `TENANT` | Path `{id}` | `200 OK` `BillDto` (`404` dacă nu aparține blocului/userului sau e `Draft` pentru `TENANT`) |
| `GET /api/utilities/bills/{id}/download` | `ADMIN`, `TENANT` | Path `{id}` | `200 OK` fișier `text/plain; charset=UTF-8` + `Content-Disposition: attachment; filename="bill-<Entrance>-Apt<Nr>-<YYYY-MM>.txt"` |
| `POST /api/utilities/bills/calculate` | `ADMIN` only | `CalculateBillsRequest`: `{"month": "YYYY-MM", "coldWaterPrice"?: >=0, "hotWaterPrice"?: >=0, "personFee"?: >=0, "areaFee"?: >=0, "recalculateDrafts"?: Boolean}` | `200 OK` `CalculateBillsResponse`: `{"month", "created", "updated", "skipped", "missingReadings", "bills": [...]}` |
| `POST /api/utilities/bills/publish` | `ADMIN` only | `PublishBillsRequest`: `{"month": "YYYY-MM"}` | `200 OK` `PublishBillsResponse`: `{"month", "published", "bills": [...]}` |
| `PATCH /api/utilities/bills/{id}/publish` | `ADMIN` only | Path `{id}` | `200 OK` `BillDto` cu `published: true` |
| `DELETE /api/utilities/bills/{id}` | `ADMIN` only | Path `{id}` | `204 No Content` (`409` dacă factura este deja publicată) |

### 3.5. Formula de Calcul și Regulile de Validare

Pentru luna țintă `YYYY-MM`, `utility-service` calculează fiecare factură astfel:

1. **Consum apă rece / caldă**:
   - Caută ultima citire (`IndexLog`) din luna `YYYY-MM`.
   - Dacă există, caută ultima citire strict înainte de ziua `1` a lunii `YYYY-MM`.
   - Dacă există citire anterioară: `consum = max(0.0, index_curent - index_anterior)`.
   - Dacă **nu** există citire anterioară (prima lună): `consum = index_curent`.
   - Dacă **nu** există citire în luna `YYYY-MM`: `consum = 0.0` (iar `missingReadings` crește cu `1`).
2. **Tarife implicite** (`Tariffs.DEFAULTS` când lipsesc din `CalculateBillsRequest`):
   - `coldWaterPrice = 12.50 RON/m³`
   - `hotWaterPrice = 28.00 RON/m³`
   - `personFee = 35.00 RON/persoană`
   - `areaFee = 2.50 RON/m²`
3. **Formula finală** (rotunjită la 2 zecimale: `Math.round(raw * 100.0) / 100.0`):
   $$\text{total\_amount} = \text{consumRece} \times p_{\text{rece}} + \text{consumCalda} \times p_{\text{calda}} + \text{personsCount} \times p_{\text{pers}} + \text{usableArea} \times p_{\text{mp}}$$
   *Exemplu numeric* (`Apt. 1`, `52.5 m²`, `2` persoane, consum `4.0 m³` rece, `2.0 m³` caldă, tarife implicite):
   $$4.0 \times 12.50 + 2.0 \times 28.00 + 2 \times 35.00 + 52.5 \times 2.50 = 50 + 56 + 70 + 131.25 = 307.25\text{ RON}$$

---

## 4. Capturi Semnificative (Execuție API, Chitanță & UI)

### 4.1. Capturi API și Răspunsuri Reale (`curl` / JSON)

#### 1. Autentificare prin Gateway (`POST /api/auth/login`)

```bash
curl -i -c cookies.txt -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@asociatie.ro","password":"Admin123!"}'
```

```http
HTTP/1.1 200 OK
Set-Cookie: jwt_token=eyJhbGciOiJIUzI1NiJ9...; Path=/; Max-Age=28800; SameSite=Lax
Content-Type: application/json

{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "email": "admin@asociatie.ro",
  "role": "ADMIN"
}
```

#### 2. Înrolare locatar nou pe un apartament (`PUT /api/tenants/apartments/{id}/tenant`)

```bash
curl -s -b cookies.txt -X PUT \
  http://localhost:8080/api/tenants/apartments/a0000000-0000-4000-8000-000000000002/tenant \
  -H "Content-Type: application/json" \
  -d '{"email":"nou.locatar@asociatie.ro"}'
```

```json
{
  "id": "a0000000-0000-4000-8000-000000000002",
  "entranceId": "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
  "number": "2",
  "usableArea": 65.0,
  "occupants": 3,
  "tenant": {
    "id": "d8f1c2e4-...",
    "firstName": null,
    "lastName": null,
    "email": "nou.locatar@asociatie.ro",
    "role": "TENANT"
  }
}
```
*(În paralel, `auth-service` loghează parola temporară de 8 caractere generată cu `SecureRandom` și mascată: `(temp) - onboarded no********r@********** / <parola_8_caractere>`.)*

#### 3. Transmitere citire contor (`POST /api/utilities/index-logs`) & Eroare de conflict (`409`)

```bash
curl -s -b cookies.txt -X POST http://localhost:8080/api/utilities/index-logs \
  -H "Content-Type: application/json" \
  -d '{
    "apartmentId": "a0000000-0000-4000-8000-000000000001",
    "coldWaterIndex": 14.0,
    "hotWaterIndex": 7.0,
    "submittedOn": "2026-11-15"
  }'
```

```json
{
  "id": "e12a3b4c-...",
  "apartmentId": "a0000000-0000-4000-8000-000000000001",
  "entranceId": "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
  "entranceName": "Entrance A",
  "apartmentNumber": "1",
  "userId": "22222222-2222-4222-8222-222222222222",
  "tenantEmail": "locatar@asociatie.ro",
  "coldWaterIndex": 14.0,
  "hotWaterIndex": 7.0,
  "submittedOn": "2026-11-15"
}
```

Dacă se încearcă o a doua citire în aceeași lună pentru același apartament, `IndexLogService` răspunde:

```json
{
  "status": 409,
  "error": "Conflict",
  "message": "An index reading already exists for this apartment in 2026-11"
}
```

#### 4. Calcul lunar al facturilor (`POST /api/utilities/bills/calculate`)

```bash
curl -s -b cookies.txt -X POST http://localhost:8080/api/utilities/bills/calculate \
  -H "Content-Type: application/json" \
  -d '{"month": "2026-11"}'
```

```json
{
  "month": "2026-11",
  "created": 3,
  "updated": 0,
  "skipped": 0,
  "missingReadings": 2,
  "bills": [
    {
      "id": "9b1deb4d-...",
      "apartmentId": "a0000000-0000-4000-8000-000000000001",
      "entranceId": "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
      "entranceName": "Entrance A",
      "apartmentNumber": "1",
      "userId": "22222222-2222-4222-8222-222222222222",
      "tenantEmail": "locatar@asociatie.ro",
      "totalAmount": 307.25,
      "billingMonth": "2026-11-01",
      "month": "2026-11",
      "published": false
    }
  ]
}
```

#### 5. Publicare facturi (`POST /api/utilities/bills/publish`) & Protecție roluri

```bash
curl -s -b cookies.txt -X POST http://localhost:8080/api/utilities/bills/publish \
  -H "Content-Type: application/json" \
  -d '{"month": "2026-11"}'
```

```json
{
  "month": "2026-11",
  "published": 3,
  "bills": [ ... ]
}
```

Un apel efectuat cu cookie-ul de `TENANT` către o rută de administrare (`/api/tenants/buildings/overview`) este blocat la nivel de `api-gateway` de `RoleGuardFilter`:

```json
{
  "status": 403,
  "error": "Forbidden",
  "message": "Insufficient role for this resource"
}
```

### 4.2. Captură Chitanță Generată (`.txt`)

Apelul `GET /api/utilities/bills/{id}/download` generează prin `BillReceiptFormatter` un fișier UTF-8 cu numele `bill-Entrance-A-Apt1-2026-11.txt` și conținutul exact:

```text
============================================================
                 MAINTENANCE BILL
============================================================
Bill ID          : 9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d
Billing month    : 2026-11 (2026-11-01)
Status           : PUBLISHED
------------------------------------------------------------
Entrance         : Entrance A
Apartment        : 1
Tenant           : locatar@asociatie.ro
Usable area      : 52.50 sqm
Persons          : 2
------------------------------------------------------------
Current index (2026-11-15): Cold water 14.00 | Hot water 7.00
Previous index (2026-10-15): Cold water 10.00 | Hot water 5.00
------------------------------------------------------------
TOTAL DUE        : 307.25 RON
============================================================
```

### 4.3. Capturi de Ecran UI (`frontend`)

Pentru documentația vizuală finală (după pornirea aplicației cu `docker compose up --build` și accesarea `http://localhost:3000`), se recomandă salvarea capturilor de ecran în folderul `docs/screenshots/` conform tabelului de mai jos:

| Nr. | Fișier recomandat | Rută UI | Ce demonstrează captura |
| :--- | :--- | :--- | :--- |
| 1 | `docs/screenshots/01-login.png` | `/login` | Formularul de autentificare + selecție/login `ADMIN` / `TENANT` |
| 2 | `docs/screenshots/02-admin-overview.png` | `/manage` | Tab-urile de administrare, adresa blocului și editarea ei |
| 3 | `docs/screenshots/03-admin-entrances.png` | `/manage/entrances` | Listarea, adăugarea și redenumirea scărilor (`Entrance A`, `Entrance B`) |
| 4 | `docs/screenshots/04-admin-apartments.png` | `/manage/apartments` | Tabelul apartamentelor cu filtrul `ASSIGNED` / `UNASSIGNED` / `ANY` |
| 5 | `docs/screenshots/05-admin-enrollment.png` | `/manage/enrollment` | Înrolarea unui locatar prin email și evacuarea unui locatar existent |
| 6 | `docs/screenshots/06-admin-utilities.png` | `/manage/utilities` | Formularul de calcul lunar (tarife editabile) + buton `Publish Drafts` + tabel facturi `Draft`/`Published` |
| 7 | `docs/screenshots/07-tenant-utilities.png` | `/utilities` | Cardul „My Apartments”, transmiterea indexului de apă și descărcarea facturii publicate |
| 8 | `docs/screenshots/08-account-profile.png` | `/account` | Editarea numelui/prenumelui (`firstName`, `lastName`) și schimbarea parolei |

---

## 5. Descrierea Implementării până la Nivel de Funcționalitate a Fiecărei Metode

### 5.1. Microserviciul `api-gateway`

| Clasă | Metodă | Rol și funcționare detaliată |
| :--- | :--- | :--- |
| `ApiGatewayApplication` | `main(String[] args)` | Pornește aplicația Spring Boot cu `@ConfigurationPropertiesScan` pentru `GatewayProperties`. |
| `GatewayProperties` | *(record)* | Leagă proprietățile `gateway.*`: `Routes(authServiceUrl, tenantServiceUrl, utilityServiceUrl)`, `frontendUrl`, `Jwt(secret, cookieName)`. |
| `GatewayRoutesConfig` | `authRoute(GatewayProperties)` | Definește ruta `/api/auth/**` către `auth-service` (fără guard de rol, permițând login/logout). |
| `GatewayRoutesConfig` | `tenantRoute(GatewayProperties, RoleGuardFilter)` | Mapează `/api/tenants/**` către `tenant-service`; aplică `IdentityHeaders.forward()` și `guard.forPolicy("tenantService")` (`@AdminOnly`). |
| `GatewayRoutesConfig` | `utilityRoute(GatewayProperties, RoleGuardFilter)` | Mapează `/api/utilities/**` către `utility-service`; aplică `IdentityHeaders.forward()` și `guard.forPolicy("utilityService")` (`ADMIN` sau `TENANT`). |
| `RoutePolicies` | `tenantService()`, `utilityService()` | Metode marker adnotate declarativ cu `@AdminOnly` respectiv `@RequireRoles({Role.ADMIN, Role.TENANT})`, inspectate prin reflecție de `RoleGuardFilter`. |
| `RoleGuardFilter` | `forPolicy(String policyMethod)` | Caută metoda din `RoutePolicies`, extrage rolurile prin `resolveRoles` și construiește un `HandlerFilterFunction` ce apelează `RoleAuthorizationService.validateRoles`; la `AccessDeniedException` întoarce JSON `403`. |
| `RoleGuardFilter` | `resolveRoles(Method)` | Citește `@AdminOnly` (`[ADMIN]`) sau `@RequireRoles` din reflecție; aruncă `IllegalStateException` dacă lipsește adnotarea. |
| `IdentityHeaders` | `forward()` | Îndepărtează orice header `X-User-Id` primit de la client (anti-spoofing) și setează `X-User-Id` din `auth.getDetails()` (UUID-ul utilizatorului din JWT). |
| `SecurityConfig` | `securityFilterChain(HttpSecurity, JwtValidator)` | Configurează sesiuni `STATELESS`, CORS, CSRF dezactivat, permite `OPTIONS /**`, `/api/auth/**`, `/actuator/health/**` și cere autentificare pentru restul rutelor; înregistrează `JwtCookieAuthenticationFilter` înainte de `AnonymousAuthenticationFilter`. |
| `SecurityConfig` | `corsConfigurationSource()` | Permite originea `frontendUrl`, metodele `GET, POST, PUT, PATCH, DELETE, OPTIONS`, toate headerele și `allowCredentials = true`. |
| `SecurityConfig` | `authenticationEntryPoint()`, `accessDeniedHandler()`, `isBrowserNavigation()`, `writeJson()` | La cereri neautentificate, redirecționează `302` către `frontendUrl/login` dacă clientul cere `text/html` pe o rută non-`/api/`, altfel întoarce JSON `401` (sau `403` la acces refuzat). |
| `JwtCookieAuthenticationFilter` | `doFilterInternal(...)`, `extractToken(...)`, `authenticate(Claims)` | Extrage cookie-ul `jwt_token`, îl validează prin `JwtValidator.parse`, construiește `UsernamePasswordAuthenticationToken` cu `ROLE_<role>`, salvează `userId` în `details` și continuă lanțul de filtre. |
| `JwtValidator` | `parse(String token)` | Verifică semnătura HMAC-SHA (`Keys.hmacShaKeyFor`) și expirarea cu `jjwt`; întoarce `Optional<Claims>` sau `Optional.empty()` la orice eroare. |
| `RoleAuthorizationService` | `validateTenantServiceAccess(...)`, `validateUtilityServiceAccess(...)`, `validateRoles(...)` | Verifică dacă `Authentication` este autentificat și conține cel puțin o autoritate `ROLE_<role>` din cele permise; altfel aruncă `AccessDeniedException`. |
| `DownstreamExceptionHandler` | `downstreamUnavailable(...)` | Prinde `ResourceAccessException` și `IOException` la comunicarea proxy și returnează `503 Service Unavailable` cu `"Downstream microservice is not yet deployed"`. |

---

### 5.2. Microserviciul `auth-service`

| Clasă | Metodă | Rol și funcționare detaliată |
| :--- | :--- | :--- |
| `AuthServiceApplication` | `main(String[] args)` | Pornește aplicația Spring Boot cu `@ConfigurationPropertiesScan`. |
| `AppProperties` | *(record)* | Mapează `app.jwt(secret, expirationMinutes)` și `app.cookie(name)`. |
| `SecurityConfig` | `passwordEncoder()`, `filterChain(HttpSecurity)` | Furnizează `BCryptPasswordEncoder`; configurează lanț `STATELESS` cu `permitAll()` (controlul pe `/api/auth/me` este realizat explicit din JWT în `UserController`). |
| `AuthController` | `login(LoginRequest)` | Autentifică prin `AuthService.authenticate`, generează JWT cu `JwtService.generateToken`, atașează cookie-ul `jwt_token` (`SameSite=Lax`, non-HttpOnly) și întoarce `LoginResponse(token, email, role)`. |
| `AuthController` | `logout()` | Setează un cookie `jwt_token` gol cu `Max-Age=0` și răspunde `204 No Content`. |
| `UserController` | `me(token)`, `update(token, UpdateUserRequest)`, `updatePassword(token, UpdatePasswordRequest)`, `currentUserId(token)` | Extrage `userId` din cookie-ul `jwt_token` prin `currentUserId` (altfel `401 UnauthenticatedException`), citește profilul, actualizează `firstName`/`lastName` sau schimbă parola. |
| `InternalUserController` | `findOrCreateTenant(TenantAccountRequest)` | Endpoint intern (`/internal/users/tenants`) care deleagă la `TenantAccountService` și întoarce `TenantAccountResponse(id, email)`. |
| `AuthService` | `authenticate(LoginRequest)` | Caută utilizatorul case-insensitive după email; dacă lipsește, rulează totuși `passwordEncoder.matches(password, DUMMY_HASH)` pentru a preveni atacurile de tip *timing / user enumeration*, apoi verifică parola reală. |
| `UserService` | `getUser(UUID)`, `update(UUID, UpdateUserRequest)`, `updatePassword(UUID, UpdatePasswordRequest)` | Încarcă userul (`UnauthenticatedException` dacă lipsește), face `trim()` pe nume/prenume, respectiv validează parola veche, diferența față de parola nouă și limita BCrypt de `72` bytes UTF-8 înainte de `encode()`. |
| `TenantAccountService` | `findOrCreateTenant(String rawEmail)`, `generatePassword()`, `maskEmail(String)` | Normalizează email-ul; dacă există și are rol `ADMIN`, aruncă `NotATenantException` (`409`); dacă nu există, generează o parolă aleatorie de 8 caractere cu `SecureRandom`, salvează un nou `User(TENANT)` și loghează mascat contul creat. |
| `JwtService` | `generateToken(User)`, `parseUserId(String)`, `getExpiration()` | Construiește JWT semnat HMAC-SHA256 cu `sub=email`, `role`, `userId`, `iat`, `exp`; `parseUserId` extrage `UUID`-ul din claim-ul `userId` în siguranță. |
| `UserRepository` | `findByEmailIgnoreCase(String email)` | Interogare derivată Spring Data JPA pentru căutarea utilizatorului ignorând majusculele. |
| `GlobalExceptionHandler` | `unauthorized`, `notATenant`, `invalidPassword`, `invalidBody` | Mapează excepțiile de autentificare/validare la `401`, `409` și `400` în format JSON uniform. |

---

### 5.3. Microserviciul `tenant-service`

| Clasă | Metodă | Rol și funcționare detaliată |
| :--- | :--- | :--- |
| `TenantServiceApplication` | `main(String[] args)` | Pornește microserviciul Spring Boot pe portul `8082`. |
| `AuthClient` | `findOrCreateTenant(String email)` | Apelează sincron `POST /internal/users/tenants` pe `auth-service` folosind `RestClient`; traduce `409` în `TenantEmailConflictException`, iar erorile de rețea/corp null în `AuthServiceUnavailableException` (`502`). |
| `BuildingController` | `overview`, `updateOverview`, `entrances`, `createEntrance`, `renameEntrance`, `deleteEntrance` | Citește `X-User-Id` (`adminId`) și expune operațiile pe blocul și scările administratorului. |
| `ApartmentController` | `listByEntrance`, `overview`, `create`, `update`, `delete`, `assignTenant`, `evictTenant` | Expune listarea apartamentelor unei scări (filtrate cu `AssignmentStatus`: `ASSIGNED`, `UNASSIGNED`, `ANY`), CRUD apartamente și înrolarea/evacuarea locatarilor. |
| `BuildingService` | `getBuildingByAdminId`, `updateAddress`, `getEntrances`, `createEntrance`, `renameEntrance`, `deleteEntrance` | Găsește blocul administrat de `adminId` (`404 NoBuildingForAdminException` dacă nu există) și deleagă operațiile pe scări către `EntranceService`. |
| `EntranceService` | `listBuildingEntrances`, `getBuildingEntrance`, `create`, `rename`, `delete` | Garantează unicitatea numelui de scară în bloc (case-insensitive, `409 DuplicateEntranceException`) și blochează ștergerea dacă există apartamente în scară (`409 EntranceNotEmptyException`). |
| `ApartmentService` | `overview`, `listByEntrance`, `create`, `update`, `delete`, `assignTenant`, `evictTenant`, `getBuildingApartment`, `toOverview` | Validează apartenența la blocul administratorului; previne duplicatele de număr în aceeași scară (`409`); la `assignTenant` verifică să fie liber (`409 ApartmentOccupiedException`), obține `tenantId` prin `AuthClient` și leagă `UserRef`; la `evictTenant` setează `user = null`. |
| `ApartmentRepository` | `existsByEntranceIdAndNumber`, `existsByEntranceIdAndNumberAndIdNot`, `existsByEntranceId`, `findByEntranceId`, `findByIdAndBuildingId`, `findUserById` | Interogări JPA/JPQL cu `LEFT JOIN FETCH a.user`, filtrare după `includeAssigned`/`includeUnassigned` și sortare naturală după lungimea și valoarea numărului de apartament. |
| `BuildingRepository` | `findByAdminId(UUID)` | Returnează blocul administrat de un admin. |
| `EntranceRepository` | `findByBuildingId`, `existsByBuildingIdAndNameIgnoreCase`, `existsByBuildingIdAndNameIgnoreCaseAndIdNot` | Interogări ordonate și verificări de unicitate pe scară. |
| `GlobalExceptionHandler` | `notFound`, `conflict`, `authUnavailable`, `integrityViolation`, `invalidBody`, `unreadableBody`, `missingIdentity`, `missingParameter`, `badArgument` | Traduce excepțiile de domeniu și Spring MVC în `404`, `409`, `502`, `400` și `401` (când lipsește header-ul `X-User-Id`). |

---

### 5.4. Microserviciul `utility-service`

#### A. Configurație și Securitate

| Clasă | Metodă | Rol și funcționare detaliată |
| :--- | :--- | :--- |
| `UtilityServiceApplication` | `main(String[] args)` | Pornește aplicația Spring Boot cu `@ConfigurationPropertiesScan`. |
| `AppProperties` | *(record)* | Mapează `app.jwt(secret, cookieName)`. |
| `SecurityConfig` | `filterChain(HttpSecurity, JwtValidator)` | Dezactivează CSRF, impune `STATELESS`, lasă publice `/actuator/health/**` și `/api/utilities/health`, protejează `/api/utilities/**`, configurează JSON `401`/`403` și inserează `JwtAuthenticationFilter`. |
| `SecurityConfig` | `writeJson(HttpServletResponse, int, String, String)` | Scrie răspunsul de eroare JSON `{status, error, message}` direct pe `OutputStream`. |
| `JwtAuthenticationFilter` | `doFilterInternal(...)` | Extrage token-ul prin `extractToken`, îl parsează prin `JwtValidator.parse`, autentifică în `SecurityContextHolder` și apelează `chain.doFilter`. |
| `JwtAuthenticationFilter` | `extractToken(HttpServletRequest)` | Caută întâi cookie-ul `jwt_token`; dacă lipsește sau e gol, caută header-ul `Authorization: Bearer <token>`. |
| `JwtAuthenticationFilter` | `authenticate(AuthenticatedUser)` | Creează `UsernamePasswordAuthenticationToken` având principal-ul `AuthenticatedUser` și autoritatea `ROLE_<role>`. |
| `JwtValidator` | `parse(String token)` | Validează semnătura HMAC-SHA256 și expirarea; extrage `sub` (email), `role` (`Role.valueOf`) și `userId` (`UUID.fromString`), returnând `Optional<AuthenticatedUser>`. |
| `AuthenticatedUser` | `isAdmin()` | `record(UUID id, String email, Role role)`; returnează `role == Role.ADMIN`. |

#### B. Controllere REST

| Clasă | Metodă | Rol și funcționare detaliată |
| :--- | :--- | :--- |
| `HealthController` | `health()` | Răspunde `GET /api/utilities/health` cu `{"status":"UP","service":"utility-service"}`. |
| `ApartmentController` | `list(@AuthenticationPrincipal AuthenticatedUser)` | Deleagă la `AccessGuard.listApartments(user)` și returnează apartamentele vizibile. |
| `IndexLogController` | `list(user, apartmentId, month)` | Listează citirile filtrate opțional după `apartmentId` și `month`. |
| `IndexLogController` | `create(user, @Valid IndexLogRequest)` | Creează o citire nouă și returnează `201 Created` cu `IndexLogDto`. |
| `IndexLogController` | `update(user, id, @Valid IndexLogRequest)` | Actualizează o citire existentă și returnează `200 OK` cu `IndexLogDto`. |
| `IndexLogController` | `delete(user, id)` | Șterge o citire și returnează `204 No Content`. |
| `BillController` | `list(user, apartmentId, month, published)` | Listează facturile vizibile cu filtre opționale. |
| `BillController` | `get(user, id)` | Returnează detaliile unei facturi (`BillDto`). |
| `BillController` | `download(user, id)` | Obține `DownloadableBill` de la `BillService.download` și întoarce `ResponseEntity<byte[]>` UTF-8 cu `Content-Disposition: attachment`. |
| `BillController` | `calculate(user, @Valid CalculateBillsRequest)` | Calculează/recalculează facturile draft ale lunii (`ADMIN`). |
| `BillController` | `publishMonth(user, @Valid PublishBillsRequest)` | Publică toate draft-urile unei luni (`ADMIN`). |
| `BillController` | `publishOne(user, id)` | Publică o singură factură (`ADMIN`). |
| `BillController` | `delete(user, id)` | Șterge o factură draft (`ADMIN`) și returnează `204 No Content`. |

#### C. Stratul de Servicii (`service/`)

| Clasă | Metodă | Rol și funcționare detaliată |
| :--- | :--- | :--- |
| `AccessGuard` | `listApartments(user)` | Convertește `visibleApartments(user)` în `List<ApartmentDto>`. |
| `AccessGuard` | `visibleApartments(user)` | Pentru `ADMIN` aduce apartamentele din blocurile administrate de `user.id()` (`findByEntranceBuildingAdminId`); pentru `TENANT` aduce doar apartamentele cu `user_id = user.id()`, sortate după `(entrance.name, apartmentNumber)`. |
| `AccessGuard` | `loadApartment(user, apartmentId)` | Încarcă `ApartmentRef` (`404` dacă nu există) și apelează `assertOwns`. |
| `AccessGuard` | `assertOwns(user, apt)` | Aruncă `ForbiddenException` (`403`) dacă `canAccess(user, apt)` este `false`. |
| `AccessGuard` | `canAccess(user, apt)` | Pentru `ADMIN`: verifică `user.id().equals(apt.getEntrance().getBuilding().getAdminId())`; pentru `TENANT`: verifică `apt.getUser() != null && user.id().equals(apt.getUser().getId())`. |
| `AccessGuard` | `requireAdmin(user)` | Aruncă `ForbiddenException` (`403`) dacă `!user.isAdmin()`. |
| `AccessGuard` | `parseMonth(raw)` | Parsează `YearMonth.parse(raw.trim())`; la `DateTimeParseException` aruncă `BadRequestException` (`400`). |
| `AccessGuard` | `parseOptionalMonth(raw)` | Întoarce `null` pentru string gol/null, altfel apelează `parseMonth`. |
| `IndexLogService` | `list(user, apartmentId, month)` | Dacă `apartmentId != null`, verifică accesul cu `guard.loadApartment`; construiește `IndexLogFilter` cu `ownerId` (pt. `TENANT`) sau `adminId` (pt. `ADMIN`) și sortează descrescător după `submittedOn`. |
| `IndexLogService` | `create(user, req)` | Încarcă și validează accesul pe `req.apartmentId()`, folosește `LocalDate.now()` dacă `submittedOn` este `null`, apelează `validateReading` și salvează `IndexLog`. |
| `IndexLogService` | `update(user, id, req)` | Încarcă citirea (`404` dacă lipsește), verifică accesul pe apartamentul vechi și pe cel țintă, verifică `ensureUnpublished` pe apartamentul/luna veche, rulează `validateReading` (cu `ignoreId = id`) și persistă modificările. |
| `IndexLogService` | `delete(user, id)` | Încarcă citirea, verifică accesul, verifică `ensureUnpublished` pentru luna citirii, șterge și face `flush()`. |
| `IndexLogService` | `loadLog(id)` | Caută citirea în `IndexLogRepository` sau aruncă `ResourceNotFoundException` (`404`). |
| `IndexLogService` | `validateReading(apartmentId, date, req, ignoreId)` | Verifică `ensureUnpublished` pe luna noii date; construiește `ReadingHistory`; respinge duplicatul din aceeași lună (`409 ConflictException`) și valorile mai mici decât citirea anterioară (`400 BadRequestException`). |
| `IndexLogService` | `ensureUnpublished(apartmentId, ym, action)` | Caută factura lunii (`ym.atDay(1)`) și aruncă `ConflictException` (`409`) dacă `Bill.isPublished()` este `true`. |
| `BillService` | `list(user, apartmentId, month, published)` | Verifică accesul dacă `apartmentId` e dat; pentru `TENANT` forțează `ownerId = user.id()` și `published = Boolean.TRUE`, iar pentru `ADMIN` filtrează după `adminId = user.id()`. |
| `BillService` | `get(user, id)` | Întoarce `BillDto.from(loadVisibleBill(user, id))`. |
| `BillService` | `calculate(user, req)` | Necesită `ADMIN`; parsează `month` (`monthStart = ym.atDay(1)`), rezolvă tarifele `Tariffs.from(req)`, parcurge `guard.visibleApartments(user)`, calculează consumul prin `ReadingHistory.waterUsageIn(ym)` (sau `WaterUsage.ZERO` incrementând `missingReadings`), calculează suma prin `BillCalculator.compute` și creează draft nou / actualizează draft existent (dacă `recalculateDrafts != false`) / sare peste facturile publicate. |
| `BillService` | `publishMonth(user, req)` | Necesită `ADMIN`; încarcă `bills.findDrafts(ym.atDay(1), user.id())`, apelează `Bill::publish` pe fiecare, salvează batch cu `saveAll` și întoarce `PublishBillsResponse`. |
| `BillService` | `publishOne(user, id)` | Necesită `ADMIN`; încarcă prin `loadManagedBill`, apelează `bill.publish()` (idempotent) și salvează. |
| `BillService` | `delete(user, id)` | Necesită `ADMIN`; încarcă prin `loadManagedBill`, aruncă `409 ConflictException` dacă `bill.isPublished()`, altfel șterge și face `flush()`. |
| `BillService` | `download(user, id)` | Încarcă prin `loadVisibleBill`, construiește `ReadingHistory` al apartamentului și formatează chitanța prin `BillReceiptFormatter.format`. |
| `BillService` | `loadBill(id)`, `loadManagedBill(user, id)`, `loadVisibleBill(user, id)` | Încarcă factura (`404`), verifică apartenența la blocul adminului / apartamentul locatarului (`404` dacă nu are acces, pentru a nu divulga existența) și ascunde draft-urile de `TENANT` cu `404`. |

#### D. Stratul de Domeniu Pur (`domain/`)

| Clasă | Metodă | Rol și funcționare detaliată |
| :--- | :--- | :--- |
| `ReadingHistory` | `ReadingHistory(List<IndexLog>)` | Sortează citirile cronologic crescător după `submittedOn`. |
| `ReadingHistory` | `hasReadingIn(YearMonth, UUID ignoreId)` | Verifică dacă există o citire (diferită de `ignoreId`) în luna dată. |
| `ReadingHistory` | `latestIn(YearMonth)` | Returnează ultima citire din luna specificată (`Optional<IndexLog>`). |
| `ReadingHistory` | `latestBefore(LocalDate, UUID ignoreId)` | Returnează cea mai recentă citire strict anterioară datei `date` (ignorând `ignoreId`). |
| `ReadingHistory` | `assertNotBelowPrevious(LocalDate, double cold, double hot, UUID ignoreId)` | Aruncă `BadRequestException` dacă `cold` sau `hot` este mai mic decât indexul din `latestBefore`. |
| `ReadingHistory` | `waterUsageIn(YearMonth)` | Calculează `WaterUsage(cold, hot)` ca diferență față de `latestBefore(month.atDay(1), current.getId())` (cu `Math.max(0.0, ...)`), sau folosește citirea curentă dacă nu există precedent; întoarce `Optional.empty()` dacă nu există citire în lună. |
| `ReadingHistory` | `notIgnored(IndexLog, UUID ignoreId)` | Helper static care exclude citirea cu ID-ul `ignoreId` (util la `PUT`). |
| `BillCalculator` | `compute(ApartmentRef, WaterUsage, Tariffs)` | Aplică formula de calcul și rotunjește rezultatul la 2 zecimale (`Math.round(raw * 100.0) / 100.0`). |
| `Tariffs` | `from(CalculateBillsRequest)` | Construiește un `Tariffs` folosind valorile din request sau `Tariffs.DEFAULTS` (`12.50`, `28.00`, `35.00`, `2.50`) pentru câmpurile `null`. |
| `BillReceiptFormatter` | `format(Bill, ReadingHistory)` | Generează numele sanitizat `bill-<entrance>-Apt<nr>-<YYYY-MM>.txt` și construiește textul formatat al facturii cu ID, status, apartament, locatar, citire curentă/anterioară și total în `RON`. |

#### E. Repository-uri, Filtre, Entități, DTO-uri și Excepții

- **Repository-uri**:
  - `ApartmentRepository`: `findById(UUID)`, `findByUserId(UUID, Sort)`, `findByEntranceBuildingAdminId(UUID, Sort)` — toate cu `@EntityGraph(attributePaths = {"entrance", "entrance.building", "user"})`.
  - `IndexLogRepository`: `findById(UUID)`, `findAll(Specification<IndexLog>, Sort)` (cu `@EntityGraph`), `findByApartmentId(UUID)`.
  - `BillRepository`: `findById(UUID)`, `findAll(Specification<Bill>, Sort)` (cu `@EntityGraph`), `findForMonth(UUID, LocalDate)`, `findDrafts(LocalDate, UUID adminId)` (cu `@EntityGraph` și filtru JPQL pe `building.adminId`).
- **Filtre Criteria API**:
  - `IndexLogFilter.toSpecification()`: combină dinamic predicatele pentru `apartmentId`, `ownerId`, `adminId` și `submittedOn BETWEEN month.atDay(1) AND month.atEndOfMonth()`.
  - `BillFilter.toSpecification()`: combină dinamic predicatele pentru `apartmentId`, `ownerId`, `adminId`, `billingMonth = month.atDay(1)` și `published`.
- **Entități JPA**:
  - `Bill` (`getId`, `getApartment`, `getTotalAmount`, `setTotalAmount`, `getBillingMonth`, `isPublished`, `publish`);
  - `IndexLog` (`getId`, `getApartment`, `setApartment`, `getColdWaterIndex`, `setColdWaterIndex`, `getHotWaterIndex`, `setHotWaterIndex`, `getSubmittedOn`, `setSubmittedOn`);
  - Entități read-only: `ApartmentRef`, `EntranceRef`, `BuildingRef`, `UserRef` (doar constructori + getteri) și enum `Role`.
- **DTO-uri**: `ApartmentDto.from`, `IndexLogDto.from`, `BillDto.from` (mapări statice din entități), `IndexLogRequest`, `CalculateBillsRequest`, `CalculateBillsResponse`, `PublishBillsRequest`, `PublishBillsResponse`.
- **Excepții (`GlobalExceptionHandler`)**: `apiError(ApiException)` (`400`, `403`, `404`, `409`), `invalidBody(MethodArgumentNotValidException)` (`400`), `malformedBody(HttpMessageNotReadableException)` (`400`), `invalidParameter(MethodArgumentTypeMismatchException)` (`400`), `constraintViolation(DataIntegrityViolationException)` (`409`), `error(HttpStatus, String)`.

---

### 5.5. Aplicația Web `frontend`

| Fișier | Funcții / Componente | Rol și funcționare detaliată |
| :--- | :--- | :--- |
| `src/App.tsx` | `Home()`, `UtilitiesRoute()`, `App()` | Definește rutele React Router: `/login`, `/` (redirecționează `ADMIN` la `/manage`, `TENANT` la `/utilities`), `/account`, `/utilities`, `/manage/*` (`entrances`, `apartments`, `apartments/:id`, `enrollment`, `utilities`, `session`). |
| `src/components/Required.tsx` | `Required({auth, role, children})` | Guard de rutare pe client: verifică `getSession()`, redirecționează la `/login` dacă lipsește sesiunea sau la `/` dacă rolul nu corespunde. |
| `src/lib/auth.ts` | `login`, `decodePayload`, `getSession`, `logout` | Apelează `/api/auth/login`, stochează cookie-ul `jwt_token`, decodează payload-ul Base64Url pentru afișare UI (verificând `exp`) și curăță cookie-ul la `logout`. |
| `src/api/client.ts` | `api` | Instanță Axios configurată cu `baseURL = VITE_API_URL` (`http://localhost:8080`) și `withCredentials: true`. |
| `src/api/users.ts` | `displayName`, `getCurrentUser`, `updateCurrentUser`, `updatePassword` | Gestionează profilul și parola utilizatorului curent prin `/api/auth/me`. |
| `src/api/buildings.ts` | `getBuildingOverview`, `updateBuildingAddress`, `listEntrances`, `createEntrance`, `renameEntrance`, `deleteEntrance`, `listApartments`, `createApartment`, `updateApartment`, `deleteApartment`, `getApartmentOverview`, `assignTenant`, `removeTenant`, `errorStatus`, `errorMessage` | Client complet pentru `tenant-service` (`/api/tenants/**`). |
| `src/api/utilities.ts` | `getUtilityHealth`, `listUtilityApartments`, `listIndexLogs`, `createIndexLog`, `updateIndexLog`, `deleteIndexLog`, `listBills`, `calculateBills`, `publishMonthBills`, `publishBill`, `deleteBill`, `downloadBill`, `extractApiError` | Client complet pentru `utility-service` (`/api/utilities/**`); `downloadBill` descarcă blob-ul și extrage numele fișierului din `Content-Disposition`. |
| `src/pages/UtilityBillingPage.tsx` | `UtilityBillingPage({embedded})` | Pagină comună (standalone pentru `TENANT` la `/utilities`, embedded în `/manage/utilities` pentru `ADMIN`) cu carduri de sumar, filtre și tab-urile `IndexLogsTab` și `BillsTab`. |
| `src/components/utilities/IndexLogsTab.tsx` | `openCreate`, `openEdit`, `handleSubmit`, `handleDelete`, `resetForm` | Tabel și formular pentru citiri de apă (creare/editare/ștergere cu confirmare și filtrare). |
| `src/components/utilities/BillsTab.tsx` | `handleCalculate`, `handlePublishMonth`, `handlePublishOne`, `handleDelete`, `handleDownload` | Calculator tarife + publicare în bloc (pt. `ADMIN`) și tabel facturi cu descărcare `.txt`, publicare individuală și ștergere draft. |

---

### 5.6. Suita de Teste Unitare

| Microserviciu | Clasă de test | Ce verifică |
| :--- | :--- | :--- |
| `auth-service` | `TenantAccountServiceTest` | Returnare locatar existent fără salvare duplicată, respingere email `ADMIN` (`NotATenantException`), creare locatar cu parolă hash-uită de 8 caractere, alfabet parolă, mascare email. |
| `tenant-service` | `ApartmentServiceTest` | Asignare locatar pe apartament vacant, respingere apartament ocupat (`ApartmentOccupiedException`), respingere apartament din alt bloc (`ApartmentNotFoundException`), evacuare (`evictTenant`). |
| `utility-service` | `BillCalculatorTest` | Calcul cu tarife implicite (`307.25`) și tarife personalizate (`69.44`) + rotunjire la 2 zecimale. |
| `utility-service` | `ReadingHistoryTest` | Consum la prima lună vs delta lunară, detecție duplicat cu `ignoreId`, respingere index mai mic decât citirea anterioară. |
| `utility-service` | `JwtValidatorTest` | Parsare JWT valid în `AuthenticatedUser` și respingere token cu semnătură greșită, expirat sau malformat. |
| `utility-service` | `BillServiceTest` | Calcul mixt (`created`, `updated`, `skipped`, `missingReadings`), blocare acțiuni admin pentru `TENANT`, filtrare cu `Specification`, respingere ștergere factură publicată (`409`), ascundere draft la `download` (`404`). |
| `utility-service` | `IndexLogServiceTest` | Transmitere citire proprie, `403` pe apartament străin, `409` pe duplicat în lună sau factură publicată, `400` pe index descrescător, filtrare prin `Specification`. |

---

## 6. Structura de Directoare, Fișierele și Sursele Comentate

### 6.1. Arborele Complet de Directoare și Fișiere

```text
maintenance-distributed-system/
├── .env.example                          # Template variabile de mediu (DB, JWT, URL-uri)
├── .gitignore                            # Excluderi Git (target, node_modules, .env etc.)
├── README.md                             # Instrucțiuni rapide de pornire a proiectului
├── docker-compose.yml                    # Orchestrare 7 containere + rețea + volum Postgres
├── docs/
│   └── DOCUMENTATIE.md                   # Documentația completă a proiectului
├── liquibase/
│   └── changelog/
│       ├── db.changelog-master.yaml      # Master changelog (include 001..005)
│       ├── 001-create-schema.yaml        # Tabele inițiale, PK, FK, CHECK, indecși
│       ├── 002-seed-initial-data.yaml    # Date seed: admin, locatar, scări, apartamente
│       ├── 003-create-buildings.yaml     # Tabel buildings + legătură cu scările
│       ├── 004-rename-to-english.yaml    # Redenumire tabele/coloane RO -> EN
│       └── 005-add-user-names.yaml       # Adăugare coloane first_name, last_name pe users
├── api-gateway/
│   ├── Dockerfile                        # Multi-stage Maven + Temurin 21 JRE Alpine
│   ├── pom.xml                           # Dependențe Spring Cloud Gateway MVC + Security + JJWT
│   └── src/main/
│       ├── resources/application.yml     # Port 8080, URL-uri servicii, secret JWT, Actuator
│       └── java/com/maintenance/gateway/
│           ├── ApiGatewayApplication.java
│           ├── config/GatewayProperties.java
│           ├── exception/DownstreamExceptionHandler.java
│           ├── route/{GatewayRoutesConfig,IdentityHeaders,RoleGuardFilter,RoutePolicies}.java
│           └── security/{AdminOnly,JwtCookieAuthenticationFilter,JwtValidator,RequireRoles,Role,RoleAuthorizationService,SecurityConfig}.java
├── auth-service/
│   ├── Dockerfile
│   ├── pom.xml                           # Web, Security, Data JPA, Validation, Actuator, Postgres, JJWT
│   └── src/
│       ├── main/resources/application.yml
│       ├── main/java/com/maintenance/auth/
│       │   ├── AuthServiceApplication.java
│       │   ├── config/{AppProperties,SecurityConfig}.java
│       │   ├── controller/{AuthController,InternalUserController,UserController}.java
│       │   ├── dto/{LoginRequest,LoginResponse,TenantAccountRequest,TenantAccountResponse,UpdatePasswordRequest,UpdateUserRequest,UserResponse}.java
│       │   ├── entity/{Role,User}.java
│       │   ├── exception/{GlobalExceptionHandler,InvalidCredentialsException,InvalidPasswordException,NotATenantException,UnauthenticatedException}.java
│       │   ├── repository/UserRepository.java
│       │   ├── security/JwtService.java
│       │   └── service/{AuthService,TenantAccountService,UserService}.java
│       └── test/java/com/maintenance/auth/service/TenantAccountServiceTest.java
├── tenant-service/
│   ├── Dockerfile
│   ├── pom.xml                           # Web, Data JPA, Validation, Actuator, Postgres
│   ├── mvnw / mvnw.cmd                   # Maven Wrapper
│   └── src/
│       ├── main/resources/application.yml
│       ├── main/java/com/maintenance/tenant/
│       │   ├── TenantServiceApplication.java
│       │   ├── client/AuthClient.java
│       │   ├── controller/{ApartmentController,BuildingController}.java
│       │   ├── dto/{ApartmentOverviewResponse,ApartmentResponse,AssignTenantRequest,AssignmentStatus,BuildingOverviewResponse,CreateApartmentRequest,EntranceRequest,EntranceResponse,TenantResponse,UpdateApartmentRequest,UpdateBuildingRequest}.java
│       │   ├── entity/{Apartment,Building,Entrance,UserRef}.java
│       │   ├── exception/{ApartmentNotFoundException,ApartmentOccupiedException,AuthServiceUnavailableException,DuplicateApartmentException,DuplicateEntranceException,EntranceNotEmptyException,EntranceNotFoundException,GlobalExceptionHandler,NoBuildingForAdminException,TenantEmailConflictException}.java
│       │   ├── repository/{ApartmentRepository,BuildingRepository,EntranceRepository}.java
│       │   └── service/{ApartmentService,BuildingService,EntranceService}.java
│       └── test/java/com/maintenance/tenant/service/ApartmentServiceTest.java
├── utility-service/
│   ├── Dockerfile
│   ├── README.md
│   ├── pom.xml                           # Web, Security, Data JPA, Validation, Actuator, Postgres, JJWT
│   └── src/
│       ├── main/resources/application.yml
│       ├── main/java/com/maintenance/utility/
│       │   ├── UtilityServiceApplication.java
│       │   ├── config/{AppProperties,SecurityConfig}.java
│       │   ├── controller/{ApartmentController,BillController,HealthController,IndexLogController}.java
│       │   ├── domain/{BillCalculator,BillReceiptFormatter,ReadingHistory,Tariffs,WaterUsage}.java
│       │   ├── dto/{ApartmentDto,BillDto,CalculateBillsRequest,CalculateBillsResponse,IndexLogDto,IndexLogRequest,PublishBillsRequest,PublishBillsResponse}.java
│       │   ├── entity/{ApartmentRef,Bill,BuildingRef,EntranceRef,IndexLog,Role,UserRef}.java
│       │   ├── exception/{ApiException,BadRequestException,ConflictException,ForbiddenException,GlobalExceptionHandler,ResourceNotFoundException}.java
│       │   ├── repository/{ApartmentRepository,BillFilter,BillRepository,IndexLogFilter,IndexLogRepository}.java
│       │   ├── security/{AuthenticatedUser,JwtAuthenticationFilter,JwtValidator}.java
│       │   └── service/{AccessGuard,BillService,IndexLogService}.java
│       └── test/java/com/maintenance/utility/
│           ├── domain/{BillCalculatorTest,ReadingHistoryTest}.java
│           ├── security/JwtValidatorTest.java
│           └── service/{BillServiceTest,IndexLogServiceTest}.java
└── frontend/
    ├── Dockerfile                        # Node 20 Alpine: npm run build + vite preview :3000
    ├── index.html
    ├── package.json / package-lock.json
    ├── postcss.config.js / tailwind.config.js / tsconfig.json / vite.config.ts
    └── src/
        ├── App.tsx / main.tsx / index.css / vite-env.d.ts
        ├── api/{buildings,client,users,utilities}.ts
        ├── lib/auth.ts
        ├── components/{AccountLink,AdminTabs,MonthPicker,Notice,PersonBadge,Required,SessionStatus}.tsx
        ├── components/utilities/{ApartmentUtilities,BillsTab,IndexLogsTab,TenantApartmentsCard}.tsx
        └── pages/
            ├── {AccountPage,LoginPage,UtilityBillingPage}.tsx
            └── admin/{AdminOverview,ApartmentDetails,Apartments,Enrollment,Entrances,Overview,Utilities}.tsx
```

### 6.2. Surse Reprezentative Comentate

#### 1. Extragerea și validarea dublă a JWT-ului (`JwtAuthenticationFilter.java` + `JwtValidator.java`)

```java
// utility-service: extrage token-ul JWT din cookie-ul jwt_token (folosit de SPA)
// sau din header-ul Authorization: Bearer <token> (folosit de clienți REST direcți).
private Optional<String> extractToken(HttpServletRequest request) {
    Cookie[] cookies = request.getCookies();
    if (cookies != null) {
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName()) && !cookie.getValue().isBlank()) {
                return Optional.of(cookie.getValue());
            }
        }
    }
    String header = request.getHeader(HttpHeaders.AUTHORIZATION);
    if (header != null && header.startsWith("Bearer ")) {
        String token = header.substring(7).trim();
        if (!token.isEmpty()) {
            return Optional.of(token);
        }
    }
    return Optional.empty();
}

// JwtValidator.parse(): verifică semnătura HMAC-SHA256 și expirarea,
// apoi construiește principal-ul AuthenticatedUser injectat în controllere.
public Optional<AuthenticatedUser> parse(String token) {
    try {
        Claims claims = Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token).getPayload();
        String email = claims.getSubject();
        String roleName = claims.get("role", String.class);
        String userId = claims.get("userId", String.class);
        if (email == null || email.isBlank() || roleName == null || userId == null) {
            return Optional.empty();
        }
        return Optional.of(new AuthenticatedUser(UUID.fromString(userId), email, Role.valueOf(roleName)));
    } catch (JwtException | IllegalArgumentException e) {
        return Optional.empty();
    }
}
```

#### 2. Rutare și propagare sigură a identității în `api-gateway` (`GatewayRoutesConfig.java` + `IdentityHeaders.java`)

```java
// GatewayRoutesConfig: leagă /api/utilities/** de utility-service,
// curăță și re-injectează X-User-Id, și aplică politica @RequireRoles({ADMIN, TENANT}).
@Bean
RouterFunction<ServerResponse> utilityRoute(GatewayProperties props, RoleGuardFilter guard) {
    return route("utility-service")
            .route(path("/api/utilities/**"), http())
            .before(uri(props.routes().utilityServiceUrl()))
            .before(IdentityHeaders.forward())
            .filter(guard.forPolicy("utilityService"))
            .build();
}

// IdentityHeaders.forward(): previne spoofing-ul eliminând orice X-User-Id trimis de client
// și setând UUID-ul extras din JWT-ul verificat de gateway.
public static Function<ServerRequest, ServerRequest> forward() {
    return request -> {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Object userId = auth != null ? auth.getDetails() : null;
        return ServerRequest.from(request)
                .headers(h -> {
                    h.remove(USER_ID);
                    if (userId instanceof String id) {
                        h.set(USER_ID, id);
                    }
                })
                .build();
    };
}
```

#### 3. Calculul consumului de apă și al facturii (`ReadingHistory.java` + `BillCalculator.java`)

```java
// ReadingHistory.waterUsageIn(): calculează delta dintre citirea lunii curente
// și ultima citire strict anterioară zilei 1 a acelei luni.
public Optional<WaterUsage> waterUsageIn(YearMonth month) {
    Optional<IndexLog> currentOpt = latestIn(month);
    if (currentOpt.isEmpty()) {
        return Optional.empty(); // Nicio citire în lună -> BillService folosește WaterUsage.ZERO
    }
    IndexLog current = currentOpt.get();
    Optional<IndexLog> previous = latestBefore(month.atDay(1), current.getId());

    // Dacă nu există citire anterioară (prima lună), consumul este chiar indexul curent.
    double cold = previous.map(p -> Math.max(0.0, current.getColdWaterIndex() - p.getColdWaterIndex()))
            .orElse(current.getColdWaterIndex());
    double hot = previous.map(p -> Math.max(0.0, current.getHotWaterIndex() - p.getHotWaterIndex()))
            .orElse(current.getHotWaterIndex());
    return Optional.of(new WaterUsage(cold, hot));
}

// BillCalculator.compute(): aplică tarifele pe consum, persoane și suprafață și rotunjește la 2 zecimale.
public double compute(ApartmentRef apt, WaterUsage usage, Tariffs rates) {
    double raw = usage.cold() * rates.coldWater()
            + usage.hot() * rates.hotWater()
            + apt.getPersonsCount() * rates.perPerson()
            + apt.getUsableArea() * rates.perSqm();
    return Math.round(raw * 100.0) / 100.0;
}
```

#### 4. Filtrare dinamică cu Criteria API & `@EntityGraph` (`BillFilter.java` + `BillRepository.java`)

```java
// BillFilter: construiește dinamic predicatul WHERE în funcție de criteriile non-null.
public Specification<Bill> toSpecification() {
    return (root, query, cb) -> {
        Path<ApartmentRef> apartment = root.get("apartment");
        List<Predicate> conditions = new ArrayList<>();

        if (apartmentId != null) conditions.add(cb.equal(apartment.get("id"), apartmentId));
        if (ownerId != null)     conditions.add(cb.equal(apartment.get("user").get("id"), ownerId));
        if (adminId != null)     conditions.add(cb.equal(apartment.get("entrance").get("building").get("adminId"), adminId));
        if (month != null)       conditions.add(cb.equal(root.get("billingMonth"), month.atDay(1)));
        if (published != null)   conditions.add(cb.equal(root.get("published"), published));

        return cb.and(conditions.toArray(Predicate[]::new));
    };
}

// BillRepository: @EntityGraph încarcă relațiile LAZY într-un singur JOIN SQL (elimină N+1).
@Override
@EntityGraph(attributePaths = {"apartment", "apartment.entrance", "apartment.entrance.building", "apartment.user"})
List<Bill> findAll(Specification<Bill> filter, Sort sort);
```

#### 5. Comunicare sincronă inter-servicii la înrolare (`AuthClient.java`)

```java
// tenant-service -> auth-service: obține UUID-ul contului TENANT sau creează unul nou.
public UUID findOrCreateTenant(String email) {
    try {
        TenantAccount account = restClient.post()
                .uri("/internal/users/tenants")
                .body(Map.of("email", email))
                .retrieve()
                .onStatus(status -> status.value() == HttpStatus.CONFLICT.value(), (req, res) -> {
                    throw new TenantEmailConflictException(); // Email-ul aparține unui ADMIN
                })
                .body(TenantAccount.class);
        if (account == null || account.id() == null) {
            throw new AuthServiceUnavailableException();
        }
        return account.id();
    } catch (RestClientException ex) {
        throw new AuthServiceUnavailableException(); // Tradus în 502 Bad Gateway
    }
}
```

---

## 7. Arhivele și Dependențele Folosite în Aplicație

### 7.1. Arhivele Executabile (`.jar`) Generate de Proiect

Fiecare microserviciu backend este împachetat prin `spring-boot-maven-plugin` într-un **fat JAR** executabil (conținând codul compilat, Tomcat integrat și toate bibliotecile `.jar` dependente):

| Microserviciu | Arhivă generată (`target/`) | Copiată în container ca |
| :--- | :--- | :--- |
| `api-gateway` | `api-gateway-1.0.0.jar` | `/app/app.jar` |
| `auth-service` | `auth-service-1.0.0.jar` | `/app/app.jar` |
| `tenant-service` | `tenant-service-1.0.0.jar` | `/app/app.jar` |
| `utility-service` | `utility-service-1.0.0.jar` | `/app/app.jar` |

### 7.2. Arhivele și Bibliotecile Maven (`.jar`) Backend

Toate serviciile moștenesc `org.springframework.boot:spring-boot-starter-parent:3.5.7` (Java `21`), iar `api-gateway` importă BOM-ul `org.springframework.cloud:spring-cloud-dependencies:2025.0.0`.

| Grup & Artefact (`groupId:artifactId`) | Versiune | Scope | Folosit în | Rol în aplicație |
| :--- | :--- | :--- | :--- | :--- |
| `org.springframework.boot:spring-boot-starter-web` | `3.5.7` | `compile` | `auth`, `tenant`, `utility` | Spring MVC, Tomcat integrat, serializare Jackson JSON |
| `org.springframework.cloud:spring-cloud-starter-gateway-mvc` | `2025.0.0` | `compile` | `api-gateway` | Rutare proxy HTTP bazată pe `RouterFunction` / Spring MVC |
| `org.springframework.boot:spring-boot-starter-security` | `3.5.7` | `compile` | `api-gateway`, `auth`, `utility` | Lanț de filtre securitate, `BCryptPasswordEncoder`, `SecurityContext` |
| `org.springframework.boot:spring-boot-starter-data-jpa` | `3.5.7` | `compile` | `auth`, `tenant`, `utility` | Spring Data JPA, Hibernate ORM, `@EntityGraph`, `Specification` |
| `org.springframework.boot:spring-boot-starter-validation` | `3.5.7` | `compile` | `auth`, `tenant`, `utility` | Jakarta Bean Validation (`@Valid`, `@NotNull`, `@DecimalMin`, `@Pattern`) |
| `org.springframework.boot:spring-boot-starter-actuator` | `3.5.7` | `compile` | toate 4 | Endpoint-ul `/actuator/health` pentru monitorizare |
| `org.postgresql:postgresql` | *(managed 3.5.7)* | `runtime` | `auth`, `tenant`, `utility` | Driver JDBC PostgreSQL |
| `io.jsonwebtoken:jjwt-api` | `0.12.6` | `compile` | `api-gateway`, `auth`, `utility` | API pentru creare și parsare JWT |
| `io.jsonwebtoken:jjwt-impl` | `0.12.6` | `runtime` | `api-gateway`, `auth`, `utility` | Implementare internă JJWT (semnare/verificare HMAC-SHA256) |
| `io.jsonwebtoken:jjwt-jackson` | `0.12.6` | `runtime` | `api-gateway`, `auth`, `utility` | Serializare/deserializare claims JWT via Jackson |
| `org.springframework.boot:spring-boot-starter-test` | `3.5.7` | `test` | `auth`, `tenant`, `utility` | JUnit 5, Mockito, AssertJ pentru testele unitare |

### 7.3. Pachetele npm (`frontend/package.json`)

| Pachet | Versiune | Tip | Rol |
| :--- | :--- | :--- | :--- |
| `react` & `react-dom` | `^18.3.1` | `dependency` | Randare interfață SPA |
| `react-router-dom` | `^6.28.0` | `dependency` | Rutare client-side (`/login`, `/utilities`, `/manage/*`, `/account`) |
| `axios` | `^1.7.9` | `dependency` | Client HTTP cu `withCredentials: true` și descărcare `blob` |
| `js-cookie` | `^3.0.5` | `dependency` | Citire/scriere/ștergere cookie `jwt_token` |
| `vite` + `@vitejs/plugin-react` | `^5.4.11` / `^4.3.4` | `devDependency` | Bundler și server `vite preview` |
| `typescript` | `~5.6.3` | `devDependency` | Verificare statică a tipurilor |
| `tailwindcss` + `postcss` + `autoprefixer` | `^3.4.16` | `devDependency` | Stilizare utility-first |

### 7.4. Imaginile Docker Utilizate

| Imagine Docker | Rol |
| :--- | :--- |
| `postgres:16-alpine` | Baza de date relațională PostgreSQL |
| `liquibase/liquibase:4.29` | Aplicarea automată a migrărilor YAML la pornire |
| `maven:3.9-eclipse-temurin-21` | Compilarea și împachetarea `.jar`-urilor în stagiul `builder` |
| `eclipse-temurin:21-jre-alpine` | Runtime JRE ușor pentru rularea microserviciilor (utilizator non-root `app`) |
| `node:20-alpine` | Build React/Vite și rulare `vite preview` pe portul `3000` |
