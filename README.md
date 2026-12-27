# spring-security-pdp

A small notes REST API on Spring Boot 3.5 and Java 21, secured with Spring Security 6, JWT and two roles.

## Run

```bash
./mvnw spring-boot:run
./mvnw test
```

Both commands need `JAVA_HOME` pointing to Java 21. The API is served at `http://localhost:8080/api`.

The database is in-memory H2, so data is recreated on every start:

| Username | Password | Role |
|---|---|---|
| `admin` | `admin` | `ADMIN` |
| `oleh`, `iryna`, `taras` | `password123` | `USER`, two notes each |

These are demo credentials for local use only.

The RSA key pair is generated on the first start and stored in `keys/jwt.jwk`, which is not committed. Tokens therefore stay valid after a restart until they expire (30 minutes).

## Endpoints

| Method and path | Access |
|---|---|
| `POST /auth/register` | everyone, always creates a `USER` |
| `POST /auth/login` | everyone, returns a token |
| `GET /notes` | authenticated: `USER` sees own notes, `ADMIN` sees all |
| `POST /notes` | authenticated |
| `GET`, `PUT`, `DELETE /notes/{id}` | owner or `ADMIN` |
| `GET /admin/users` | `ADMIN` |

## How security works

**Login.** `AuthenticationManager` loads the user through `UserDetailsService` and checks the password with `BCryptPasswordEncoder`. `AuthService` then issues an RS256 token with `sub`, `roles`, `iat` and `exp`.

**A request with a token.**

1. `BearerTokenAuthenticationFilter` takes the token from `Authorization: Bearer`.
2. `JwtDecoder` checks the signature and expiry.
3. `JwtAuthenticationConverter` turns the `roles` claim into `ROLE_*` authorities.
4. The result is stored in `SecurityContext` for this request only. There is no HTTP session.
5. `AuthorizationFilter` requires authentication for everything except `/auth/**` and `/error`.
6. `@PreAuthorize` checks the role on `/admin/users`.
7. `NoteService` checks note ownership.

`UserDetailsService` is used only at login. A token is trusted until it expires, so a role change takes effect only after the next login.

CSRF protection is disabled because the token is sent in a header that the browser does not attach on its own.