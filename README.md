<p align="center">
  <img src="docs/assets/banner.svg" width="100%" alt="Garbigo C2B Hakikisha: M-Pesa account name lookup for the Garbigo wallet"/>
</p>

<div align="center">

[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot 4.x](https://img.shields.io/badge/Spring_Boot-4.x-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![MongoDB Spring Data](https://img.shields.io/badge/MongoDB-Spring_Data-47A248?style=for-the-badge&logo=mongodb&logoColor=white)](https://www.mongodb.com)
[![M-PESA Daraja C2B](https://img.shields.io/badge/M--PESA-Daraja_C2B-00A651?style=for-the-badge)](https://developer.safaricom.co.ke)
[![Maven build](https://img.shields.io/badge/Maven-build-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)](https://maven.apache.org)

![Hakikisha name lookup](https://img.shields.io/badge/Hakikisha-name_lookup-0C7A5B?style=flat-square)
[![Postman collection](https://img.shields.io/badge/Postman-collection-FF6C37?style=flat-square&logo=postman&logoColor=white)](#console-and-postman)
![Port 8090](https://img.shields.io/badge/Port-8090-D9962B?style=flat-square)
[![Last commit](https://img.shields.io/github/last-commit/peacemakerbill/garbigo-c2b-hakiksha-service_m-pesa?style=flat-square&color=0C7A5B)](https://github.com/peacemakerbill/garbigo-c2b-hakiksha-service_m-pesa/commits/main)
[![Issues](https://img.shields.io/github/issues/peacemakerbill/garbigo-c2b-hakiksha-service_m-pesa?style=flat-square&color=0C7A5B)](https://github.com/peacemakerbill/garbigo-c2b-hakiksha-service_m-pesa/issues)
[![Stars](https://img.shields.io/github/stars/peacemakerbill/garbigo-c2b-hakiksha-service_m-pesa?style=flat-square&color=0C7A5B)](https://github.com/peacemakerbill/garbigo-c2b-hakiksha-service_m-pesa/stargazers)

**[Quick start](#quick-start)** &nbsp;|&nbsp; **[Platform](#at-a-glance)** &nbsp;|&nbsp; **[Architecture](#architecture)** &nbsp;|&nbsp; **[Safaricom flow](#how-the-safaricom-c2b-hakikisha-flow-works)** &nbsp;|&nbsp; **[API](#api-reference)** &nbsp;|&nbsp; **[Wallet sync](#wallet-sync-job)** &nbsp;|&nbsp; **[Configuration](#configuration-reference)** &nbsp;|&nbsp; **[Troubleshooting](#troubleshooting)**

</div>

<img src="docs/assets/divider.svg" width="100%" alt=""/>

**Garbigo C2B Hakikisha** is the provider side of Safaricom's Hakikisha API ("hakikisha" is Swahili for *make sure*). Before a customer pays a Garbigo paybill, Safaricom calls this service with an account number and gets back the account name, so the payer sees who they are about to pay. The customer's M-Pesa phone number is the account number. Lookups are answered from a local MongoDB copy of the wallet accounts, kept fresh by a scheduled sync from the Garbigo wallet service. It is a Spring Boot service on port **8090**.

> **Disclaimer.** This is an independent project and is not affiliated with or endorsed by Safaricom. M-PESA is a trademark of Safaricom PLC. Follow Safaricom's current documentation for onboarding and go live.

<img src="docs/assets/platform.svg" width="100%" alt="The Garbigo platform: the Flutter app talks to the auth, collection, messenger, wallet and C2B services. This service is highlighted."/>

<a id="at-a-glance"></a>

## <img src="docs/assets/icons/target.svg" width="30" height="30" align="top" alt=""/> At a glance

| | |
|---|---|
| **Service** | `garbigo-c2b-hakiksha-service_m-pesa` |
| **Port** | `8090`. Console at `/console/` |
| **Stack** | Java 21, Spring Boot 4.2, Spring Data MongoDB, scheduled sync |
| **Data** | MongoDB collection of synced accounts, indexed by phone number |
| **Exposes to Safaricom** | `POST /oauth2/v1/generate` for a token and `POST /api/v1/c2b/hakikisha/name-lookup` for the lookup |
| **Reads from** | `garbigo-wallet-service` through `GET /internal/accounts` with `X-Internal-Api-Key` |
| **Matches numbers** | `2547XXXXXXXX`, `+2547XXXXXXXX`, `07XXXXXXXX`, `01XXXXXXXX` and bare 9 digit forms all resolve to one account |
| **Needs** | MongoDB, and the wallet service for the sync. The app starts without the wallet |


<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="quick-start"></a>

## <img src="docs/assets/icons/rocket.svg" width="30" height="30" align="top" alt=""/> Quick start

<img src="docs/assets/quickstart.svg" width="100%" alt="Three steps: clone, configure, run"/>

### Values that must match the rest of the platform

| `.env` variable | Must equal | Why |
|---|---|---|
| `WALLET_SERVICE_URL` | the wallet service address, `http://localhost:8084` | The account list is synced from there |
| `INTERNAL_API_KEY` | `INTERNAL_API_KEY` in `garbigo-wallet-service` | The sync calls `GET /internal/accounts` with it |
| `HAKIKISHA_USERNAME`, `HAKIKISHA_PASSWORD`, `HAKIKISHA_SHORTCODE` | what you register with Safaricom | Safaricom authenticates against the token endpoint with these |

### Prerequisites

- **Java 21**
- **Maven 3.9+** (or the Maven wrapper, if your checkout includes `mvnw`)
- **MongoDB** running locally, in Docker or on Atlas
- Your **wallet service** running (only needed for the sync; the app itself starts without it)

```bash
# 1. Clone
git clone https://github.com/peacemakerbill/garbigo-c2b-hakiksha-service_m-pesa.git
cd garbigo-c2b-hakiksha-service_m-pesa

# 2. Start MongoDB (skip if you already have one)
docker run -d --name c2b-mongo -p 27017:27017 mongo:8

# 3. Create your .env (see the next section), then run
mvn spring-boot:run
```

Create a `.env` file next to `pom.xml`:

```properties
SERVER_PORT=8090
MONGODB_URI=mongodb://localhost:27017/garbigo-c2b-hakikisha

# Wallet service that owns the accounts
WALLET_SERVICE_URL=http://localhost:8084
INTERNAL_API_KEY=<same value as the wallet service's INTERNAL_API_KEY>

# What Safaricom will use against the token endpoint
HAKIKISHA_SHORTCODE=600992
HAKIKISHA_USERNAME=<choose a username>
HAKIKISHA_PASSWORD=<choose a strong password>
```

> **Important:** write `.env` values **without quotes and without trailing spaces**. The file is read as a Java properties file, so `HAKIKISHA_PASSWORD="secret"` would include the quote characters in the password. Avoid backslashes in passwords too.

When the service is healthy you will see lines like:

```
Tomcat started on port 8090 (http) with context path '/'
Starting wallet sync (startup)
Wallet sync complete: 42 accounts upserted, 0 stale removed, 1 page(s)
```

### Build and run

```bash
# Compile and package an executable jar
mvn clean package

# Run it (environment variables or a .env in the working directory)
java -jar target/garbigo-c2b-hakikisha-service-m-pesa-0.0.1-SNAPSHOT.jar
```

**Notes**

- `.env` is loaded from the **working directory** through `spring.config.import`. Real environment variables (Docker, Kubernetes, systemd) also work and take precedence over `.env`.
- Running from **Spring Tools / Eclipse (STS)**? See [Troubleshooting](#troubleshooting) for the m2e "session scope" marker.

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="what-is-this"></a>

## <img src="docs/assets/icons/info.svg" width="30" height="30" align="top" alt=""/> What is this?

**C2B Hakikisha** ("hakikisha" is Swahili for *verify* or *make sure*) is a Safaricom M-Pesa API that lets a paybill owner confirm an account with Safaricom **before** a customer pays. Safaricom calls **your** service with an account number, and your service answers with the **account name**, so the payer can see who they are about to pay.

This microservice is the **provider side** of that API. It:

- exposes the two endpoints Safaricom calls (an **OAuth-style token endpoint** and the **name lookup endpoint**),
- answers lookups from a local **MongoDB** copy of your accounts, so responses are fast and independent of upstream availability,
- keeps that copy fresh with a **scheduled sync** from your wallet service (on startup and every 5 minutes by default, configurable),
- uses the customer's **M-Pesa phone number as the account number**, which is the natural identifier for M-Pesa-based services.

It was built for the Smart Garbage System, [Garbigo](https://github.com/peacemakerbill?tab=repositories), but the sync source is a single, isolated client class, so adapting it to another account store is straightforward.

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="features"></a>

## <img src="docs/assets/icons/bolt.svg" width="30" height="30" align="top" alt=""/> Features

| | |
|---|---|
| **Safaricom-spec endpoints** | Token endpoint (Basic Auth to Bearer token) and name lookup, using the documented request/response shapes and HTTP status codes (200, 400, 422, 500). |
| **Phone number as account number** | `2547XXXXXXXX`, `+2547XXXXXXXX`, `07XXXXXXXX`, `01XXXXXXXX` and bare 9-digit forms all resolve to the same account. |
| **Fast local lookups** | Indexed MongoDB collection; no upstream call on the hot path. |
| **Account listing** | `GET /internal/accounts` pages through everything saved, using the same Bearer token as the name lookup. |
| **Self-healing sync** | Runs on startup and on a fixed delay you control. A failed run never deletes data and never stops the scheduler. |
| **Safe by default** | Frozen accounts, unknown numbers, nameless accounts and ambiguous (shared) numbers are all reported as *Invalid account number*. |
| **Readable operations** | One-line, human-friendly log messages for "wallet offline", "wrong API key", "bad credentials" and recovery. |
| **12-factor config** | Everything in `application.yml`, driven by environment variables or a git-ignored `.env`. |
| **Fail-fast startup** | Missing credentials or shortcode stop the app at boot instead of failing at 2 a.m. |
| **Constant-time credential checks** | Credential comparison does not leak timing information. |

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="architecture"></a>

## <img src="docs/assets/icons/layers.svg" width="30" height="30" align="top" alt=""/> Architecture

```mermaid
sequenceDiagram
    autonumber
    participant W as Wallet Service
    participant S as C2B Hakikisha Service
    participant DB as MongoDB
    participant SAF as Safaricom

    loop On startup and every N minutes
        S->>W: GET /internal/accounts (paged, X-API-Key)
        W-->>S: Accounts with M-Pesa numbers
        S->>DB: Upsert accounts, remove stale ones
    end

    SAF->>S: POST /oauth2/v1/generate (Basic Auth)
    S-->>SAF: access_token and expires_in
    SAF->>S: POST /api/v1/c2b/hakikisha/name-lookup (Bearer)
    S->>DB: Find by normalised M-Pesa number
    S-->>SAF: accountName
```

**Design choices**

- **Lookups never call the wallet service.** A wallet outage cannot break a customer payment screen.
- **Sync is additive and guarded.** Stale records are only removed after a *fully successful* run that returned at least one account.
- **Opaque, short-lived tokens** are issued in memory (see [Security notes](#security-notes) for the multi-instance caveat).

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="how-the-safaricom-c2b-hakikisha-flow-works"></a>

## <img src="docs/assets/icons/route.svg" width="30" height="30" align="top" alt=""/> How the Safaricom C2B Hakikisha flow works

This section follows Safaricom's *C2B Hakikisha API Documentation* (document version 1.0, 15 Oct 2024). In this flow **you are the API provider** and Safaricom is the client. You give Safaricom your URLs and credentials, and Safaricom calls you.

### Step 1: Authentication (access token)

Safaricom sends a `POST` with **Basic Auth** (`username:password`, Base64-encoded) to your token URL.

```http
POST /oauth2/v1/generate?grant_type=client_credentials
Authorization: Basic <Base64(username:password)>
```

Success (`200`):

```json
{
  "access_token": "zoBcDCyxe4Isbvk6ZECr8MYfv79L",
  "expires_in": "3599"
}
```

Failure (`401`):

```json
{
  "errorCode": "401",
  "errorMessage": "Client credentials are invalid"
}
```

### Step 2: Authenticated API call (account name lookup)

For every later request Safaricom sends the token as `Authorization: Bearer <access_token>`.

Request body:

| Field | Type | Description |
|---|---|---|
| `requestId` | string | Unique identifier for the request, typically a UUID. Echoed back. |
| `timestamp` | string | UNIX timestamp or ISO 8601. Echoed back. |
| `accountNumber` | string | **Here: the customer's M-Pesa phone number.** |
| `shortcode` | string / integer | Your organisation's paybill shortcode. |

Success response (`200 OK`):

| Field | Type | Description |
|---|---|---|
| `requestId` | string | Matches the request. |
| `timestamp` | string | Matches the request. |
| `accountNumber` | string | The account number as received. |
| `shortcode` | string | Your paybill shortcode. |
| `accountName` | string | The name registered against the account. |

### Error responses

| Situation | HTTP status | `errorMessage` |
|---|---|---|
| Unknown, frozen, nameless or ambiguous account, or not a valid phone number | `400 Bad Request` | `Invalid account number` |
| Shortcode does not match this service | `400 Bad Request` | `Invalid shortcode` |
| `accountNumber` or `shortcode` missing, or malformed JSON body | `422 Unprocessable Content` | `Missing required fields` |
| Unexpected server-side failure (for example the database is down) | `500 Internal Server Error` | `Internal server error` |

All lookup errors have the shape `{ "requestId": "...", "errorMessage": "..." }`.

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="configuration-reference"></a>

## <img src="docs/assets/icons/sliders.svg" width="30" height="30" align="top" alt=""/> Configuration reference

Every setting lives in `src/main/resources/application.yml` and can be overridden by an environment variable or `.env`.

| Environment variable | Default | Required | Description |
|---|---|---|---|
| `SERVER_PORT` | `8090` | no | HTTP port. |
| `MONGODB_URI` | `mongodb://localhost:27017/garbigo-c2b-hakikisha` | no | MongoDB connection string. |
| `WALLET_SERVICE_URL` | `http://localhost:8084` | no | Base URL of the wallet service. |
| `INTERNAL_API_KEY` | none | **yes** | Sent as `X-API-Key` to the wallet service's `/internal/**` endpoints. Used only inside the service by the sync job; callers of this service never send it. |
| `HAKIKISHA_SHORTCODE` | `600992` | no | Paybill shortcode. Requests with any other shortcode are rejected. |
| `HAKIKISHA_USERNAME` | none | **yes** | Basic Auth username Safaricom uses on the token endpoint. |
| `HAKIKISHA_PASSWORD` | none | **yes** | Basic Auth password Safaricom uses on the token endpoint. |
| `HAKIKISHA_TOKEN_TTL_SECONDS` | `3599` | no | Lifetime of an issued access token (`expires_in`). |
| `HAKIKISHA_SYNC_ENABLED` | `true` | no | Turn the wallet sync job on or off. |
| `HAKIKISHA_SYNC_INTERVAL_MINUTES` | `5` | no | Delay between sync runs, measured from the end of the previous run. |
| `HAKIKISHA_SYNC_RUN_ON_STARTUP` | `true` | no | Also run one sync as soon as the app has started. |
| `HAKIKISHA_SYNC_PAGE_SIZE` | `100` | no | Page size requested from the wallet service. |
| `HAKIKISHA_SYNC_DELETE_STALE` | `true` | no | Remove accounts the wallet service no longer returns (after a fully successful run). |
| `HAKIKISHA_SYNC_CONNECT_TIMEOUT_SECONDS` | `10` | no | Connect timeout for wallet calls. |
| `HAKIKISHA_SYNC_READ_TIMEOUT_SECONDS` | `30` | no | Read timeout for wallet calls. |

The service **refuses to start** if `INTERNAL_API_KEY`, `HAKIKISHA_USERNAME` or `HAKIKISHA_PASSWORD` is missing, by design.

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="api-reference"></a>

## <img src="docs/assets/icons/code.svg" width="30" height="30" align="top" alt=""/> API reference

Base URL (local): `http://localhost:8090`

### `POST /oauth2/v1/generate`: get an access token

| | |
|---|---|
| **Query** | `grant_type=client_credentials` |
| **Header** | `Authorization: Basic <Base64(username:password)>` |
| **Body** | none |

| Status | Body |
|---|---|
| `200` | `{"access_token":"...","expires_in":"3599"}` |
| `401` | `{"errorCode":"401","errorMessage":"Client credentials are invalid"}` |
| `400` | `{"errorCode":"400","errorMessage":"grant_type must be client_credentials"}` |

### `POST /api/v1/c2b/hakikisha/name-lookup`: look up an account name

| | |
|---|---|
| **Header** | `Authorization: Bearer <access_token>` |
| **Header** | `Content-Type: application/json` |

Request:

```json
{
  "requestId": "dcd1c2ab-7a26-4170-939d-9dc2e879b0e5",
  "timestamp": "1728897681",
  "accountNumber": "254712345678",
  "shortcode": "600992"
}
```

Response (`200`):

```json
{
  "requestId": "dcd1c2ab-7a26-4170-939d-9dc2e879b0e5",
  "timestamp": "1728897681",
  "accountName": "Jane Wanjiru Mwangi",
  "accountNumber": "254712345678",
  "shortcode": "600992"
}
```

Other outcomes:

| Status | Body |
|---|---|
| `400` | `{"requestId":"...","errorMessage":"Invalid account number"}` or `"Invalid shortcode"` |
| `422` | `{"requestId":"...","errorMessage":"Missing required fields"}` |
| `401` (bad or missing token) | `{"errorCode":"401","errorMessage":"Missing or invalid access token"}` or `"Invalid or expired access token"` |
| `500` | `{"requestId":"...","errorMessage":"Internal server error"}` |

### `GET /internal/accounts`: list saved accounts

Lists everything the wallet sync has saved in MongoDB. Handy for checking that a sync worked and for finding out *why* a phone number returns "Invalid account number".

| | |
|---|---|
| **Header** | `Authorization: Bearer <access_token>` (from the token endpoint) |
| **Header** | `Content-Type: application/json` |
| **Query** | `page` (default `0`), `size` (default `20`, max `200`), `frozen` (optional: `true` or `false`) |

Response (`200`), in the same envelope as the wallet service:

```json
{
  "success": true,
  "message": "Saved accounts retrieved",
  "data": {
    "content": [
      {
        "userId": "…",
        "accountNumber": "user@example.com",
        "fullName": "Jane Wanjiru Mwangi",
        "frozen": false,
        "mpesaPhoneNumber": "254712345678",
        "mpesaPhoneKey": "254712345678",
        "pochiPhoneNumber": null,
        "paypalEmail": null,
        "paypalConnectedEmail": null,
        "stripeConnected": false,
        "stripePayoutsEnabled": false,
        "flutterwavePaymentMethodNetwork": null,
        "flutterwavePaymentMethodPhone": null,
        "createdAt": "2026-08-29T01:49:29.921",
        "lastSyncedAt": "2026-09-21T10:15:00Z"
      }
    ],
    "page": { "size": 20, "number": 0, "totalElements": 1, "totalPages": 1 }
  },
  "timestamp": "2026-09-21T10:15:42.123"
}
```

| Status | Body |
|---|---|
| `200` | The envelope above. Results are sorted by account id, so paging is stable. |
| `401` | `{"errorCode":"401","errorMessage":"Missing or invalid access token"}` or `"Invalid or expired access token"` |

This endpoint returns personal data (names, phone numbers, e-mails) and accepts the same Bearer token as the name lookup, so anyone holding a valid token can read it. Limit who receives the Basic Auth credentials and keep the service behind TLS.

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="testing-with-postman-or-curl"></a>

## <img src="docs/assets/icons/flask.svg" width="30" height="30" align="top" alt=""/> Testing with Postman or curl

### curl

```bash
BASE=http://localhost:8090

# 1. Get a token
TOKEN=$(curl -s -X POST "$BASE/oauth2/v1/generate?grant_type=client_credentials" \
  -u "$HAKIKISHA_USERNAME:$HAKIKISHA_PASSWORD" | sed -E 's/.*"access_token":"([^"]+)".*/\1/')

# 2. Look up a name (use a phone number that exists in your wallet service)
curl -s -X POST "$BASE/api/v1/c2b/hakikisha/name-lookup" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"requestId":"dcd1c2ab-7a26-4170-939d-9dc2e879b0e5","timestamp":"1728897681","accountNumber":"254712345678","shortcode":"600992"}'
```

### Postman

Create a folder named **`c2b-hakikisha-service`** in your collection.

**Collection variables**

| Variable | Value |
|---|---|
| `base_url_c2b_hakikisha` | `http://localhost:8090` |
| `hakikisha_username` | your `HAKIKISHA_USERNAME` |
| `hakikisha_password` | your `HAKIKISHA_PASSWORD` |
| `hakikisha_shortcode` | `600992` |
| `hakikisha_account_number` | a phone number that exists in your wallet data, for example `254712345678` |
| `hakikisha_access_token` | leave blank, the token request fills it in |

**Request 1: Get Access Token**

- `POST {{base_url_c2b_hakikisha}}/oauth2/v1/generate?grant_type=client_credentials`
- Authorization tab: **Basic Auth**, username `{{hakikisha_username}}`, password `{{hakikisha_password}}`
- Tests tab:

```javascript
pm.test("200 OK", () => pm.response.to.have.status(200));
pm.collectionVariables.set("hakikisha_access_token", pm.response.json().access_token);
```

**Request 2: Name Lookup**

- `POST {{base_url_c2b_hakikisha}}/api/v1/c2b/hakikisha/name-lookup`
- Headers: `Authorization: Bearer {{hakikisha_access_token}}`, `Content-Type: application/json`
- Body (raw, JSON):

```json
{
  "requestId": "{{$guid}}",
  "timestamp": "{{$timestamp}}",
  "accountNumber": "{{hakikisha_account_number}}",
  "shortcode": "{{hakikisha_shortcode}}"
}
```

**Request 3: List Saved Accounts**

- `GET {{base_url_c2b_hakikisha}}/internal/accounts?page=0&size=20`
- Headers: `Authorization: Bearer {{hakikisha_access_token}}`, `Content-Type: application/json`
- Optional query: `frozen=true` or `frozen=false`

**Error-case requests worth saving**

| Name | Change | Expected |
|---|---|---|
| Invalid Account | unknown phone number | `400` Invalid account number |
| Frozen Account | phone of a frozen wallet account | `400` Invalid account number |
| Wrong Shortcode | `shortcode` = `111111` | `400` Invalid shortcode |
| Missing Fields | remove `accountNumber` | `422` Missing required fields |
| No Token | remove the `Authorization` header | `401` Missing or invalid access token |
| Bad Credentials | wrong Basic Auth password | `401` Client credentials are invalid |

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="wallet-sync-job"></a>

## <img src="docs/assets/icons/refresh.svg" width="30" height="30" align="top" alt=""/> Wallet sync job

The lookup table is filled by a scheduled job, `WalletSyncScheduler` and `WalletSyncService`.

1. On startup (if `HAKIKISHA_SYNC_RUN_ON_STARTUP=true`) and then every `HAKIKISHA_SYNC_INTERVAL_MINUTES`, it calls `GET {WALLET_SERVICE_URL}/internal/accounts?page=N&size=M` with the `X-API-Key` header.
2. It walks **every page** (using `totalPages` from the response) and upserts each account into the `wallet_accounts` collection.
3. After a **fully successful** run that returned at least one account, accounts not seen in that run are removed (`HAKIKISHA_SYNC_DELETE_STALE`).
4. Overlapping runs are skipped.

The expected wallet response shape:

```json
{
  "success": true,
  "message": "Account details retrieved",
  "data": {
    "content": [
      {
        "userId": "…",
        "accountNumber": "user@example.com",
        "fullName": "Jane Wanjiru Mwangi",
        "frozen": false,
        "mpesaPhoneNumber": "254712345678",
        "pochiPhoneNumber": null,
        "paypalEmail": null
      }
    ],
    "page": { "size": 20, "number": 0, "totalElements": 1, "totalPages": 1 }
  }
}
```

**Safety rules**

- A failed page, a timeout or an outage **aborts the run before any deletion**, so the lookup table is never emptied by a wallet problem.
- A run that returns **zero** accounts skips stale cleanup and logs a warning.
- Failures never stop the scheduler; the next run retries automatically.

**What you will see in the logs**

| Situation | Log |
|---|---|
| Wallet down or wrong port | `WARN Wallet service appears to be OFFLINE at http://localhost:8084 (connection refused or host unreachable). Sync skipped …` |
| Wallet too slow | same warning, reason "the request timed out" |
| `401` or `403` from wallet | `WARN Wallet service rejected the API key (HTTP 401). Check that INTERNAL_API_KEY matches …` |
| `5xx` from wallet | `WARN Wallet service is reachable but returned a server error (HTTP 500) …` |
| Wallet is back | `INFO Wallet service is reachable again - sync recovered` |
| Success | `INFO Wallet sync complete: N accounts upserted, M stale removed, P page(s)` |

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="data-model-and-phone-number-matching"></a>

## <img src="docs/assets/icons/database.svg" width="30" height="30" align="top" alt=""/> Data model and phone number matching

Accounts live in the `wallet_accounts` collection (`WalletAccount`):

| Field | Purpose |
|---|---|
| `id` | Lower-cased wallet account number (e-mail). |
| `fullName` | Returned as `accountName`. |
| `frozen` | Frozen accounts are reported as *Invalid account number*. |
| `mpesaPhoneNumber` | The number as the wallet service stores it. |
| `mpesaPhoneKey` | **Indexed.** The number normalised to `254XXXXXXXXX`; lookups search on this. |
| `lastSyncedAt` | Drives stale-record cleanup. |
| other wallet fields | Pochi, PayPal, Stripe and Flutterwave details are stored as received. |

**Normalisation** (applied to both stored numbers and incoming `accountNumber`):

| Input | Normalised to |
|---|---|
| `254712345678` | `254712345678` |
| `+254 712 345 678` | `254712345678` |
| `0712345678` | `254712345678` |
| `712345678` | `254712345678` |
| `0112345678` | `254112345678` |
| `12345`, letters, wrong length | invalid, returns `400` |

**Edge cases**

- Accounts **without** an M-Pesa number cannot be looked up.
- If **two active accounts share the same M-Pesa number**, the lookup is rejected as *Invalid account number* and a warning is logged, rather than guessing whose name to return.

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="compliance-with-the-safaricom-documentation"></a>

## <img src="docs/assets/icons/shield.svg" width="30" height="30" align="top" alt=""/> Compliance with the Safaricom documentation

| Safaricom documentation | This service |
|---|---|
| Access-token authentication with partner-provided username and password | Yes. Basic Auth on `/oauth2/v1/generate`, credentials from `HAKIKISHA_USERNAME` and `HAKIKISHA_PASSWORD`. |
| Token response `access_token` and `expires_in` (`"3599"`) | Yes, with `expires_in` as a string. |
| Token failure `401` with `errorCode` and `errorMessage` | Yes. |
| Later calls use `Authorization: Bearer <access_token>` | Yes. |
| Request fields `requestId`, `timestamp`, `accountNumber`, `shortcode` | Yes. `timestamp` accepts UNIX or ISO 8601 and is echoed unchanged. |
| Success response with `accountName` | Yes. |
| `400` invalid account, `422` missing fields, `500` server error | Yes, with the documented messages. |
| Partner supplies the URLs Safaricom calls | Yes. The token and lookup paths are listed above. |

**Deliberate choices where the document is silent or ambiguous**

- **`accountNumber` is the M-Pesa phone number**, matched against the wallet's M-Pesa number.
- **`shortcode`** is listed as an integer in the table but sent as a string in the sample. Both are accepted, and it is returned as a string like the sample.
- **Only `accountNumber` and `shortcode` are required.** `requestId` and `timestamp` are echoed when present.
- **`401` on the lookup endpoint** for a missing, invalid or expired Bearer token uses the same `errorCode`/`errorMessage` shape as the token endpoint.
- **`Invalid shortcode`** (`400`) is returned when the shortcode does not match your configured paybill.

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="going-live"></a>

## <img src="docs/assets/icons/rocket.svg" width="30" height="30" align="top" alt=""/> Going live

1. **Expose the service over HTTPS.** Put it behind a TLS-terminating reverse proxy or gateway. For local testing, a tunnel such as ngrok or Cloudflare Tunnel works.
2. **Give Safaricom** your token URL (`https://<host>/oauth2/v1/generate?grant_type=client_credentials`), your lookup URL (`https://<host>/api/v1/c2b/hakikisha/name-lookup`), the username and password, and your shortcode, as required by their onboarding process.
3. **Set strong secrets** for `HAKIKISHA_PASSWORD` and `INTERNAL_API_KEY`, kept outside git.
4. **Confirm the sync** has completed at least once (`Wallet sync complete`) so lookups have data.
5. **Restrict access** at the network layer where you can (firewall or gateway rules) in addition to the credentials.

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="security-notes"></a>

## <img src="docs/assets/icons/shield.svg" width="30" height="30" align="top" alt=""/> Security notes

- Credentials are compared in **constant time**, and secrets are **never logged**. Only the reason for a rejection is logged (missing header, wrong username, wrong password). Lengths are logged at `DEBUG` only.
- Access tokens are **random 256-bit, opaque and short-lived**. They are held **in memory**, so a restart invalidates them and Safaricom simply requests a new one.
- **Multiple instances:** because tokens are in memory, a token issued by one instance is not valid on another. Run a single instance, use sticky routing for the two endpoints, or add a shared token store before scaling horizontally.
- `.env` is git-ignored. If it was ever committed, remove it from the index (`git rm --cached .env`) and **rotate** the values.
- Terminate TLS in front of the service. Basic Auth and Bearer tokens must never travel over plain HTTP outside local development.
- The name lookup returns only the account **name**. Other wallet fields (phones, e-mails, provider details) are stored and readable through `GET /internal/accounts`, which uses the same Bearer token, so protect the token credentials accordingly. `INTERNAL_API_KEY` is used only inside the service, when it calls the wallet service.

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="project-structure"></a>

## <img src="docs/assets/icons/folder.svg" width="30" height="30" align="top" alt=""/> Project structure

```
garbigo-c2b-hakiksha-service_m-pesa
├── pom.xml
├── .env                       # local secrets, git-ignored
├── .env.example
└── src/main
    ├── java/com/garbigo/c2b_hakikisha
    │   ├── GarbigoC2bHakikshaServiceMPesaApplication.java
    │   ├── client/WalletServiceClient.java        # calls wallet-service /internal/accounts
    │   ├── config/                                # AppConfig, HakikishaProperties (validated)
    │   ├── controller/                            # TokenController, NameLookupController, InternalAccountsController
    │   ├── dto/                                   # request/response records
    │   ├── exception/                             # ApiException, AuthException, GlobalExceptionHandler
    │   ├── model/WalletAccount.java               # Mongo document
    │   ├── repository/WalletAccountRepository.java
    │   ├── security/                              # TokenService, BearerAuthInterceptor
    │   ├── service/                               # NameLookupService, AccountListService, WalletSyncService, WalletSyncScheduler
    │   └── util/PhoneNumbers.java                 # MSISDN normalisation
    └── resources
        ├── application.yml
        └── META-INF/additional-spring-configuration-metadata.json
```

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="console-and-postman"></a>

## <img src="docs/assets/icons/terminal.svg" width="30" height="30" align="top" alt=""/> Console and Postman

**Console.** Start the service and open <http://localhost:8090/console/>. It is one static page with ten themes, a live health check, an endpoint explorer built from this service's controllers and panels for the common tasks. The console signs in with the same Basic Auth login Safaricom uses (`HAKIKISHA_USERNAME` and `HAKIKISHA_PASSWORD`), then runs name lookups and lists synced accounts. It also simulates the pay bill screen a payer sees on a phone. A standalone copy in `test-client/c2b-console.html` opens without the service running.

**Postman.** Import both files from [`postman/`](postman/): `garbigo-c2b-hakikisha-service.postman_collection.json` and `garbigo-c2b-hakikisha-local.postman_environment.json`. Fill in the blank credentials in the environment. They are blank on purpose and must never be committed.

**CORS.** Browser calls from any `localhost` or `127.0.0.1` port are accepted, which covers `flutter run -d web-server` and the console. Add other origins with `CORS_ALLOWED_ORIGINS` (comma separated).

**Ports used locally.**

| Service | Port |
|---|---|
| Auth | 8080 |
| Collection | 8081 |
| Messenger | 8082 |
| Wallet | 8084 |
| C2B Hakikisha | 8090 |

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="troubleshooting"></a>

## <img src="docs/assets/icons/bug.svg" width="30" height="30" align="top" alt=""/> Troubleshooting

<details>
<summary><b>Startup fails with <code>Could not resolve placeholder 'INTERNAL_API_KEY'</code></b></summary>

The `.env` file was not found. It must be named exactly `.env` (browsers sometimes rename downloaded dotfiles), sit in the **working directory** the app starts from, and contain `INTERNAL_API_KEY`, `HAKIKISHA_USERNAME` and `HAKIKISHA_PASSWORD`. In an IDE, check the run configuration's working directory or set the variables there.
</details>

<details>
<summary><b>The token endpoint returns <code>401 Client credentials are invalid</code> with the right password</b></summary>

Check the server log. It states the reason: missing or malformed Basic header, username mismatch or password mismatch. Common causes are quotes or trailing spaces in `.env`, not restarting after editing `.env`, and a Postman Basic Auth tab left on *No Auth* or holding unresolved `{{variables}}`. At `DEBUG` level the log also shows received versus expected lengths.
</details>

<details>
<summary><b>Every lookup returns <code>400 Invalid account number</code></b></summary>

- The wallet service was offline, so no sync has succeeded yet. Look for `Wallet sync complete` in the log.
- The wallet account has **no M-Pesa phone number**. Only accounts with `mpesaPhoneNumber` can be looked up.
- The account is **frozen**, or two active accounts share the same number.
- The value sent is not a valid Kenyan mobile number.
</details>

<details>
<summary><b>Log says <code>Wallet service appears to be OFFLINE</code></b></summary>

Start the wallet service, or fix `WALLET_SERVICE_URL`. Test it directly:

```bash
curl -H "X-API-Key: <INTERNAL_API_KEY>" "http://localhost:8084/internal/accounts?page=0&size=20"
```

The next attempt happens after `HAKIKISHA_SYNC_INTERVAL_MINUTES`, or restart this service to sync immediately.
</details>

<details>
<summary><b>Spring Tools / Eclipse shows <code>Cannot access session scope outside of a scoping block</code> on <code>pom.xml</code></b></summary>

This is a known m2e (Eclipse Maven integration) issue reported with maven-jar-plugin 3.5.0. The project pins `maven-jar-plugin.version` to `3.4.2` as a workaround. Then use *Maven > Update Project* with *Force Update of Snapshots/Releases*, or update m2e through *Help > Check for Updates*.
</details>

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="roadmap-ideas"></a>

## <img src="docs/assets/icons/compass.svg" width="30" height="30" align="top" alt=""/> Roadmap ideas

Suggestions for contributors, not commitments:

- [ ] Dockerfile and docker-compose (service + MongoDB)
- [ ] Spring Boot Actuator health and metrics endpoints
- [ ] Shared token store (for example Redis) for horizontal scaling
- [ ] Unit and integration tests (Testcontainers for MongoDB)
- [ ] Pluggable account sources beyond the wallet service
- [ ] OpenAPI / Swagger documentation
- [ ] GitHub Actions CI

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="contributing"></a>

## <img src="docs/assets/icons/git.svg" width="30" height="30" align="top" alt=""/> Contributing

1. Fork the repository and create a branch: `git checkout -b feature/short-name`.
2. Make the change and keep it small and focused. Match the style of the code around it.
3. Build before you push. For the Java services run `./mvnw -q -DskipTests compile`; for the Flutter app run `flutter analyze`.
4. Write a commit message that says what changed and why, in the imperative: `Add route optimisation to collector trips`.
5. Open a pull request against `main` and describe how you tested it.

Never commit secrets. Keep keys in `.env` files that are ignored by git, and share only the `.env.example` template.

<img src="docs/assets/divider.svg" width="100%" alt=""/>

<a id="author"></a>

## <img src="docs/assets/icons/user.svg" width="30" height="30" align="top" alt=""/> Author

**Bill Graham Peacemaker**, Nairobi, Kenya. Backend and mobile engineer building the Garbigo smart waste platform.

[![GitHub](https://img.shields.io/badge/GitHub-peacemakerbill-181717?style=flat-square&logo=github&logoColor=white)](https://github.com/peacemakerbill)

Questions, bug reports and ideas are welcome as [issues](https://github.com/peacemakerbill/garbigo-c2b-hakiksha-service_m-pesa/issues).

<!-- deploy-kit:begin -->
## Deploy

Runs the same way on Coolify (self hosted), Docker Compose, Render, Heroku, Fly.io and Railway. The step by step guide is [deploy/README.md](deploy/README.md); every setting is in [deploy/env/production.env.example](deploy/env/production.env.example). To run all Garbigo services together on Coolify, use `deploy/platform` in the [garbigo-ai-service](https://github.com/peacemakerbill/garbigo-ai-service) repository.

```bash
docker compose up --build        # local
```
<!-- deploy-kit:end -->
