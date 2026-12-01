# URL Shortener audit report

## Scope

Reviewed the Spring Boot backend, JPA entity/repository/service, REST controllers,
URL normalization/parser utilities, exception handling, rate-limit filter, tests,
and the Vue frontend API/store integration.

## Changes made in this working copy

1. **Expiration-safe click increments**
   - The repository update now increments only when `expiration_time IS NULL OR expiration_time > :now`.
   - The service treats the database update count as authoritative. If the record exists but the update affects zero rows, the redirect returns HTTP 410.
   - This closes the race where a URL could expire after the Java-side check but before the database update.

2. **Expiration boundary**
   - A URL is expired when `expirationTime <= now`, not only when it is strictly before `now`.

3. **Duplicate destination semantics**
   - Active destination reuse now requires the requested expiration timestamp to match the existing record's expiration timestamp.
   - A non-expiring request will not silently reuse a link that expires later, and a request with a different expiry will not inherit another link's expiry.
   - Distinct expiration policies can therefore have distinct short codes.

4. **URL port validation**
   - Rejects port zero and ports above 65535.

5. **Operational logging**
   - Adds INFO logs for created/reused links and DEBUG logs for redirect click tracking.
   - Does not log full destination URLs or their query parameters.

6. **Regression tests**
   - Added tests for expired-link click handling and differing expiration policies.

## Findings still requiring attention

### High priority

- **Concurrent duplicate destination creation:** the active-long-URL lookup is not protected by a database constraint/lock. Two application instances can create duplicate rows for the same normalized destination and expiry at the same time. A portable database strategy is needed if strict uniqueness is required across instances.
- **Generated short-code collision under concurrency:** the unique database constraint prevents duplicate codes, but a collision between the pre-check and insert can still fail the request. The current service returns a conflict rather than retrying in a fresh transaction.
- **Rate limiting is process-local:** the current in-memory fixed-window map does not coordinate across multiple application instances and resets on restart. Use a shared limiter (for example Redis or an API gateway) for multi-instance deployments.
- **Proxy/client IP handling:** `getRemoteAddr()` may identify the reverse proxy rather than the actual client. Do not blindly trust `X-Forwarded-For`; configure trusted proxies before using forwarded client addresses.

### Medium priority

- The H2 console is enabled in the default application properties. Keep it restricted to local development and disable it in deployed environments.
- `spring.jpa.hibernate.ddl-auto=update` is convenient for local development but should be replaced with versioned migrations (Flyway or Liquibase) for production.
- Click counts represent redirect requests reaching the application, not necessarily human visits or completed page loads. Bots, previews and prefetchers can inflate counts.
- The rate limiter only covers `POST /api/urls`; decide whether stats lookups and redirects also need protection.
- Add correlation/request IDs and metrics for create, redirect, expiration, rate-limit and database outcomes.
- Consider a configurable maximum lifetime for links if the product requires one.
- Consider abuse reporting and malicious-domain controls. Do not fetch submitted URLs server-side to validate them; that introduces SSRF risk.

## Verification status

Verified with `.\mvnw.cmd test`: 39 tests pass, including the new
`doesNotCountClicksForExpiredLinks` and
`doesNotReuseAnActiveLinkWithADifferentExpirationPolicy` cases, the
concurrent-click test, and the MockMvc status-code suite.

The frontend was not changed. Run its normal package scripts after installing dependencies:

```bash
cd frontend
npm ci
npm run build
```

## Important deployment note

The archive contains H2 in-memory configuration. Data is lost when the application stops. This is suitable for local learning, not durable production storage.
