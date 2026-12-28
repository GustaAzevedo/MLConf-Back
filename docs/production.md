# Production checklist

Nothing goes to the internet before every item is checked.

## Before the first deploy

- [ ] CI is green in both repositories: tests, OSV-Scanner and Gitleaks.
- [ ] `.env` was created on the server, with passwords that exist nowhere else.
- [ ] A proxy with HTTPS, such as Traefik or Caddy, is the only way in. It removes any `X-Forwarded-For` that visitors send.
- [ ] The system starts with both files, which turn on the secure cookie and turn off the API documentation:

  ```bash
  docker compose -f docker-compose.yml -f docker-compose.production.yml up -d --build --wait db api app
  ```

- [ ] The server firewall opens only ports 80 and 443, plus SSH by key.
- [ ] CrowdSec or Fail2ban reads the proxy log and the lines `event=visitor-blocked` and `event=login-failed` of the API.
- [ ] A daily `pg_dump` leaves the server, and one restore was tested.
- [ ] Each person has an account of their own. Nobody shares `manager`.

## After each deploy

- [ ] `/.env` and `/api/actuator/health` answer 404, and `/api/v3/api-docs` answers 401 without a login.
- [ ] Six wrong passwords in a row end in `429`.
- [ ] The `Strict-Transport-Security` header is present.

## When it grows

| Sign | Change |
|---|---|
| More than one API instance | Move the request counters and the sessions to a shared store, such as Redis |
| Lists above 10,000 packages | Import in the background and show the progress |
| Warehouses without a stable connection | Keep the scans in the browser and send them later |
