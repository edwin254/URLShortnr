# URL Shortener

A small, local-first URL shortener: a Spring Boot 4 REST API with a Vue 3 + Pinia interface.

- Paste a long URL and get a short code.
- Copy the short link and open it.
- Look up any short link to read its click count.
- Recent links are kept in the browser.

## Requirements

- Java 17+
- Node.js 20.19+ or 22.12+
- Maven (the included `mvnw` wrapper works)

## Run the backend

```powershell
.\mvnw.cmd spring-boot:run
```

The API starts on `http://localhost:8080`. It uses an in-memory H2 database, so link data resets when the process stops.

H2 console: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:urlshortener`, user `sa`, empty password).

## Run the interface

```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api` and `/r` to the backend on port 8080.

For a production build:

```powershell
cd frontend
npm run build
```

Serve the generated `frontend/dist` folder, or point the interface at a different API origin with `VITE_API_BASE`. If the interface and API are on different origins, add the interface origin to `src/main/java/com/urlshortener/config/WebConfig.java`.

## API

### Create a short link

```http
POST /api/urls
Content-Type: application/json

{
  "longUrl": "https://example.com/a/very/long/path",
  "customShortCode": "launch",
  "expirationTime": "2027-01-01T12:00:00Z"
}
```

`customShortCode` and `expirationTime` are optional. Expiration times are
ISO-8601 instants in UTC. A new link returns `201 Created`; submitting a
destination that already has an active link returns `200 OK` with the existing
link.

```json
{
  "id": 1,
  "longUrl": "https://example.com/a/very/long/path",
  "shortUrl": "launch",
  "noOfClicks": 0,
  "expirationTime": "2027-01-01T12:00:00Z",
  "expired": false
}
```

### Validation and status codes

Destination URLs must be absolute `http` or `https` URLs with a host and at
most 2,048 characters. Embedded usernames and passwords are rejected. The
scheme and host are lowercased, the default port is removed, and an empty path
becomes `/`, so equivalent spellings share one short link.

| Scenario | Status |
| --- | --- |
| Empty or malformed request body | `400 Bad Request` |
| Invalid or unsupported URL | `400 Bad Request` |
| Invalid or missing `shortUrl` lookup parameter | `400 Bad Request` |
| Unknown short code | `404 Not Found` |
| Expired short link | `410 Gone` |
| Duplicate active destination | `200 OK` with the existing link |
| Taken custom short code | `409 Conflict` |
| Too many link creations from one IP | `429 Too Many Requests` |
| Database unavailable | `503 Service Unavailable` |
| Unexpected server error | `500 Internal Server Error` |

Errors use the same JSON shape: `{"status": 400, "message": "..."}`.

Link creation is limited to 30 requests per minute per client IP by default.
Change the limit with `app.rate-limit.requests-per-minute` in
`src/main/resources/application.properties`.

### Read one link

```http
GET /api/urls/{shortCode}
```

### Read click statistics

```http
GET /api/urls/stats?shortUrl={code-or-short-link}
```

The `shortUrl` parameter matches all of these shapes:

- `launch`
- `/r/launch`
- `/api/urls/r/launch`
- `http://localhost:8080/api/urls/launch`
- `http://localhost:5173/r/launch?utm=chat`

```json
{
  "shortCode": "launch",
  "longUrl": "https://example.com/a/very/long/path",
  "clicks": 12,
  "expirationTime": null,
  "expired": false
}
```

### Redirect

```http
GET /r/{shortCode}
GET /api/urls/r/{shortCode}
```

Both increment the click count and return `302 Found` to the original destination. Expired links return `410 Gone`; unknown codes return `404 Not Found`.

## Project layout

```
src/main/java/com/urlshortener   Spring Boot API
frontend/                        Vue 3 + Pinia + Vite interface
```

## Design notes

The original product sketch lives below.

---

//Design URlShortener
// Long URL matched to shortened Url
// Time Limit for now unlimited
// URl should be unique
//URL should be trackable
