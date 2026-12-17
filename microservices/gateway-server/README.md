# Local gateway BFF

Start IAM on port 9000, the frontend on port 3000, and the gateway on port 9999.
Start the business service on port 8082 and ensure it is healthy in Consul to
use `/api/demo` through the gateway. This route preserves the backend path.
The catch-all frontend route forwards `/` and `/favicon.ico` to port 3000;
connection-refused errors for those paths mean the frontend is unavailable.
Restart IAM after adding the BFF initializer so it inserts `front-bff-client`.
Open http://localhost:9999/oauth2/authorization/front-bff-client to sign in.
Use localhost consistently: the registered callback is
`http://localhost:9999/login/oauth2/code/front-bff-client`.

Set `BFF_CLIENT_SECRET` to the same value for IAM and the gateway before first
startup. The fallback `dev-bff-secret-change-me` is for local development.
The initializer preserves existing registrations; changing the environment
does not rotate a secret already stored in the database.

The gateway uses Authorization Code with PKCE and client-secret authentication.
Its `GATEWAY_SESSION` cookie is separate from IAM's session cookie. Access the
frontend through port 9999 so browser requests share the gateway origin.
Only `/my-orders/**` relays the access token, and that route removes the browser
cookie before forwarding. `/jph/**` does not relay tokens to the third party.
Login requests include `api.read` and `api.write` to satisfy the order service's
scope checks and IAM's existing audience rule.

CSRF protection remains enabled. Browser POST/PUT/PATCH/DELETE requests need
Spring Security's CSRF token; the frontend must integrate token retrieval and
submission before these operations will work through a session.
Actuator health is public for Consul; other routes require authentication.
The Consul container must resolve `host.docker.internal` to the host for its
configured health check to succeed.
