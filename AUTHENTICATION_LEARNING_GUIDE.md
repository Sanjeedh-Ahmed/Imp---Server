# ResortOps — Authentication Learning Guide

A walk-through of how authentication works in this project, written so you can
**study the code and understand the full path from an HTTP request to the
database**. Every section points at the real classes that implement it.

> Phase 3 scope: **identity only** — register, login, password hashing, JWT,
> secured endpoints, and "who is the current user". **Roles/permissions
> (ADMIN/MANAGER/TECHNICIAN/STAFF) are intentionally NOT here** — that is a
> later phase. Right now every authenticated user is simply "logged in".

## Map of the code

```
com.example.IMP
├── auth
│   ├── controller/AuthController.java        # POST /api/auth/register, /login
│   ├── service/AuthService.java              # register + login logic
│   ├── dto/                                  # RegisterRequest, LoginRequest, LoginResponse
│   ├── jwt
│   │   ├── JwtUtil.java                       # create + verify tokens
│   │   └── JwtAuthenticationFilter.java       # reads token on every request
│   └── security
│       ├── UserPrincipal.java                 # User adapted to Spring's UserDetails
│       ├── CustomUserDetailsService.java      # loads a user by email
│       ├── CurrentUserService.java            # "who is calling this request?"
│       └── JwtAuthenticationEntryPoint.java   # returns 401 JSON
├── config/SecurityConfig.java                # the security rules + filter wiring
├── user/entity/User.java                     # now has passwordHash
└── exception/                                # InvalidCredentialsException + handler
```

---

## 1. Why passwords are hashed

### Plain text — the thing we must never do
If the database stored `password = "hunter2"`, then **anyone** who reads the
database (a leaked backup, a curious DBA, an attacker with SQL access) instantly
knows every user's password. People reuse passwords, so that one leak
compromises their email, bank, everything. Storing raw passwords is the single
most damaging mistake an auth system can make.

### Hashing — a one-way fingerprint
A *cryptographic hash* turns an input into a fixed-size fingerprint, and it is
**one-way**: easy to compute forward (`password → hash`), practically impossible
to reverse (`hash → password`).

```
"hunter2"  ──hash──▶  "$2a$10$Q9....e7K"      (easy)
"$2a$10$Q9....e7K"  ──?──▶  "hunter2"          (infeasible)
```

So we store only the hash. To check a login we hash the *incoming* password the
same way and compare fingerprints — we never need the original back.

### BCrypt — a hash built for passwords
Fast hashes (SHA-256) are the wrong tool for passwords: an attacker can try
billions of guesses per second. **BCrypt** is deliberately **slow** and has a
tunable *work factor* (cost). In this project we use Spring's
`BCryptPasswordEncoder` with its default cost (10 → 2¹⁰ internal rounds). If
hardware gets faster, you raise the cost; attackers' brute-force gets
proportionally harder while a single legitimate login stays ~tens of
milliseconds.

### Salt — defeats precomputation
A **salt** is random data mixed into each hash. BCrypt generates a *unique salt
per password* and stores it inside the hash string itself:

```
$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy
└┬┘└┬┘ └───────────┬──────────┘└───────────┬──────────────┘
 │   │             salt (22 chars)          hash
 │   └─ cost = 10
 └───── algorithm version (BCrypt)
```

Because the salt differs every time, **two users with the same password get
different hashes**, and attackers can't use precomputed "rainbow tables" — they'd
have to brute-force each password individually. You don't manage the salt
yourself; BCrypt embeds and re-reads it automatically during `matches()`.

**In this project:** hashing happens in
[`AuthService.register()`](src/main/java/com/example/IMP/auth/service/AuthService.java)
via `passwordEncoder.encode(...)`; the `PasswordEncoder` bean is defined in
[`SecurityConfig`](src/main/java/com/example/IMP/config/SecurityConfig.java).

---

## 2. Registration flow

```
User Registration ──▶ Password Hashing ──▶ Database Storage
```

`POST /api/auth/register` with `{ firstName, lastName, email, password }`.

1. **Controller** — [`AuthController.register()`](src/main/java/com/example/IMP/auth/controller/AuthController.java)
   receives a `@Valid RegisterRequest`. `@NotBlank`/`@Email` validation runs
   first; a blank password or bad email → `400` before any logic.
2. **Uniqueness** — [`AuthService.register()`](src/main/java/com/example/IMP/auth/service/AuthService.java)
   calls `userRepository.existsByEmail(...)`; a duplicate → `409 Conflict`.
3. **Hash** — `passwordHash = passwordEncoder.encode(request.getPassword())`.
   The raw password exists only as a local method argument and is **never**
   stored or logged.
4. **Store** — a `User` is built with `passwordHash` (not the raw password) and
   saved. The DB column is `Users.PASSWORD_HASH`.
5. **Response** — `201 Created` with a `UserResponse`
   ([`UserResponse`](src/main/java/com/example/IMP/user/dto/UserResponse.java)),
   which has **no password field** — the hash never leaves the server.

```mermaid
sequenceDiagram
    participant C as Client
    participant Ctrl as AuthController
    participant Svc as AuthService
    participant Enc as BCryptPasswordEncoder
    participant Repo as UserRepository
    participant DB as MySQL (Users)

    C->>Ctrl: POST /api/auth/register {email, password,...}
    Ctrl->>Ctrl: @Valid (NotBlank/Email)
    Ctrl->>Svc: register(request)
    Svc->>Repo: existsByEmail(email)?
    Repo-->>Svc: false
    Svc->>Enc: encode("hunter2")
    Enc-->>Svc: "$2a$10$..."
    Svc->>Repo: save(User{passwordHash="$2a$10$..."})
    Repo->>DB: INSERT (PASSWORD_HASH only)
    Svc-->>Ctrl: UserResponse (no password)
    Ctrl-->>C: 201 Created
```

---

## 3. Login flow

```
Email ──▶ Password Verification ──▶ JWT Generation
```

`POST /api/auth/login` with `{ email, password }`.

1. **Find by email** — [`AuthService.login()`](src/main/java/com/example/IMP/auth/service/AuthService.java)
   → `userRepository.findByEmail(...)`. Missing → `InvalidCredentialsException`.
2. **Verify** — `passwordEncoder.matches(rawPassword, user.getPasswordHash())`.
   BCrypt re-hashes the input *with the salt embedded in the stored hash* and
   compares. No match → `InvalidCredentialsException`.
3. **Active check** — a soft-deleted (`isActive = false`) user is rejected.
4. **Generate JWT** — [`JwtUtil.generateToken(userId, email)`](src/main/java/com/example/IMP/auth/jwt/JwtUtil.java).
5. **Return** — `200 OK` with `{ token, userId, email }`
   ([`LoginResponse`](src/main/java/com/example/IMP/auth/dto/LoginResponse.java)).

Every failure path returns the **same** generic message ("Invalid email or
password"), mapped to `401` by
[`GlobalExceptionHandler`](src/main/java/com/example/IMP/exception/GlobalExceptionHandler.java),
so an attacker can't tell whether an email exists (no *user enumeration*).

```mermaid
sequenceDiagram
    participant C as Client
    participant Ctrl as AuthController
    participant Svc as AuthService
    participant Repo as UserRepository
    participant Enc as BCryptPasswordEncoder
    participant Jwt as JwtUtil

    C->>Ctrl: POST /api/auth/login {email, password}
    Ctrl->>Svc: login(request)
    Svc->>Repo: findByEmail(email)
    Repo-->>Svc: User (with passwordHash)
    Svc->>Enc: matches("hunter2", "$2a$10$...")
    Enc-->>Svc: true
    Svc->>Jwt: generateToken(userId, email)
    Jwt-->>Svc: "eyJhbGciOi..."
    Svc-->>Ctrl: LoginResponse{token,userId,email}
    Ctrl-->>C: 200 OK + token
    Note over C: client stores token,<br/>sends it on every later request
```

---

## 4. JWT internals

A JWT is three Base64URL parts joined by dots: `header.payload.signature`.

```
eyJhbGciOiJIUzI1NiJ9 . eyJzdWIiOiJqb2huQHRlc3QuY29tIiwidXNlcklkIjoxLi4ufQ . 3x9...Kf
└──── header ────────┘ └──────────────── payload ───────────────────────┘ └─ signature ─┘
```

### Header
Metadata: the algorithm. Here `{"alg":"HS256"}` — HMAC with SHA-256.

### Payload (claims)
The data. This project's tokens carry (see `generateToken` in
[`JwtUtil`](src/main/java/com/example/IMP/auth/jwt/JwtUtil.java)):

| Claim   | Meaning                              |
|---------|--------------------------------------|
| `sub`   | subject = the user's **email**       |
| `userId`| the user's id                        |
| `email` | the user's email (explicit claim too)|
| `iat`   | issued-at timestamp                  |
| `exp`   | expiry = issued-at + 24h             |

⚠️ The payload is **encoded, not encrypted** — anyone can Base64-decode and read
it. That's fine: it contains no secrets. Never put a password or sensitive data
in a JWT.

### Signature
`HMAC_SHA256( base64(header) + "." + base64(payload), secretKey )`.

The signature is what makes the token **trustworthy**. Only our server knows the
secret key, so only our server can produce a valid signature. If anyone changes
a single character of the payload (e.g. bumps `userId` to an admin's), the
signature no longer matches and verification fails. The signature proves
*integrity* (untampered) and *authenticity* (issued by us).

### How it's generated here
[`JwtUtil`](src/main/java/com/example/IMP/auth/jwt/JwtUtil.java) (JJWT 0.12.x):

```java
return Jwts.builder()
    .subject(email)
    .claim("userId", userId)
    .claim("email", email)
    .issuedAt(new Date(now))
    .expiration(new Date(now + expirationMs))   // 24h, from jwt.expiration-ms
    .signWith(key)                               // HS256, key from jwt.secret
    .compact();
```

The `key` is built once in the constructor from the configured secret:
`Keys.hmacShaKeyFor(secret.getBytes(UTF_8))`. The secret comes from
`application.properties` (`jwt.secret`, overridable via the `JWT_SECRET`
env var) — **never hardcoded in a `.java` file**.

---

## 5. Request flow (a protected endpoint)

```
Incoming Request ──▶ JWT Filter ──▶ Security Context ──▶ Controller
```

Example: `GET /api/v1/assets` with header `Authorization: Bearer <token>`.

1. **JWT Filter** —
   [`JwtAuthenticationFilter`](src/main/java/com/example/IMP/auth/jwt/JwtAuthenticationFilter.java)
   (a `OncePerRequestFilter`, registered before Spring's
   `UsernamePasswordAuthenticationFilter` in
   [`SecurityConfig`](src/main/java/com/example/IMP/config/SecurityConfig.java)):
   reads the `Authorization` header, strips `Bearer `, and calls
   `jwtUtil.parseClaims(token)` which **verifies signature + expiration**.
2. **Load user** — from the token's `sub` (email) it calls
   [`CustomUserDetailsService`](src/main/java/com/example/IMP/auth/security/CustomUserDetailsService.java)
   → a [`UserPrincipal`](src/main/java/com/example/IMP/auth/security/UserPrincipal.java).
3. **Populate Security Context** — it builds a
   `UsernamePasswordAuthenticationToken(principal, null, authorities)` and sets
   it on `SecurityContextHolder`. The request is now "authenticated".
4. **Authorization** — `anyRequest().authenticated()` is satisfied, so the
   request proceeds to the **controller**.

If the token is **missing/invalid/expired**, the context stays empty; Spring
Security blocks the request and
[`JwtAuthenticationEntryPoint`](src/main/java/com/example/IMP/auth/security/JwtAuthenticationEntryPoint.java)
returns **`401`** (with "Token has expired" / "Invalid authentication token"
when the filter recorded a reason).

```mermaid
sequenceDiagram
    participant C as Client
    participant F as JwtAuthenticationFilter
    participant J as JwtUtil
    participant UDS as CustomUserDetailsService
    participant SC as SecurityContext
    participant Ctrl as AssetController
    participant EP as JwtAuthenticationEntryPoint

    C->>F: GET /api/v1/assets  (Bearer token)
    alt token valid
        F->>J: parseClaims(token) — verify sig + exp
        J-->>F: claims (sub=email)
        F->>UDS: loadUserByUsername(email)
        UDS-->>F: UserPrincipal
        F->>SC: setAuthentication(principal)
        F->>Ctrl: continue chain
        Ctrl-->>C: 200 OK
    else token missing/invalid/expired
        F->>F: record reason (if any), no auth set
        F->>EP: (Spring) request unauthenticated
        EP-->>C: 401 Unauthorized (JSON)
    end
```

---

## 6. Current user retrieval

Once the filter has populated the context, **any** server code can ask "who is
calling?" without trusting the request body. That's the job of
[`CurrentUserService`](src/main/java/com/example/IMP/auth/security/CurrentUserService.java):

```java
public User getCurrentUser() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null
        || !authentication.isAuthenticated()
        || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
        throw new IllegalStateException("No authenticated user found in the security context");
    }
    return principal.getUser();
}
```

`SecurityContextHolder` is a thread-local holding the `Authentication` the
filter set. Its `principal` is the `UserPrincipal` we created, which wraps the
real `User` entity.

**This is how ownership is assigned automatically.** The client no longer sends
`createdById`; the services read it from the JWT:

```java
// AssetService.create(...)
Asset asset = Asset.builder()
    .name(request.getName())
    // ...
    .createdBy(currentUserService.getCurrentUser())   // ← from the token, not the body
    .build();
```

[`IncidentService`](src/main/java/com/example/IMP/module/service/IncidentService.java)
does the same. A forged `createdById` in the body is simply ignored — it no
longer exists on the request DTOs.

---

## 7. Security considerations

- **Why passwords aren't reversible.** We store a one-way BCrypt hash, not the
  password (not even encrypted, which *would* be reversible with the key). Even
  with full database access, an attacker cannot read passwords back — they can
  only attempt slow brute-force guesses against each salted hash.
- **Why BCrypt uses a salt.** A per-password random salt means identical
  passwords produce different hashes, which defeats precomputed rainbow tables
  and forces an attacker to crack each account separately. The salt is stored
  inside the hash, so `matches()` can re-apply it.
- **Why JWTs expire.** A token is a bearer credential: whoever holds it is
  trusted. If one leaks, the 24h `exp` bounds the damage window — after that the
  signature check fails (`ExpiredJwtException`) and the user must log in again.
  (Because the server is stateless, expiry is the primary built-in revocation;
  immediate revocation needs a denylist/short-lived-token+refresh design, a
  future enhancement.)
- **Why the Authorization header is used.** Credentials belong in the
  `Authorization: Bearer <token>` header, not the URL — URLs get logged in
  servers, proxies, and browser history, which would leak the token. The header
  also keeps auth orthogonal to the request body/params. Combined with
  stateless sessions (`SessionCreationPolicy.STATELESS`), the server keeps no
  session state; the token *is* the session.

Also applied here: generic login errors (no user enumeration), CSRF disabled
(safe for a stateless, header-token API — there's no auth cookie for a browser
to send automatically), and the signing secret read from configuration/env
rather than source.

---

## 8. Project class responsibilities

| Class | Purpose | Responsibility / flow |
|-------|---------|-----------------------|
| [`SecurityConfig`](src/main/java/com/example/IMP/config/SecurityConfig.java) | The security policy | Declares the `PasswordEncoder` (BCrypt) bean; builds the `SecurityFilterChain`: CORS on, CSRF off, **stateless** sessions, `/api/auth/**` public + everything else authenticated, 401 entry point, and registers `JwtAuthenticationFilter` before `UsernamePasswordAuthenticationFilter`. |
| [`JwtUtil`](src/main/java/com/example/IMP/auth/jwt/JwtUtil.java) | Token factory + verifier | `generateToken(userId, email)` signs a 24h HS256 token; `parseClaims(token)` verifies signature + expiration and returns claims. Owns the signing key built from `jwt.secret`. |
| [`JwtAuthenticationFilter`](src/main/java/com/example/IMP/auth/jwt/JwtAuthenticationFilter.java) | Per-request gatekeeper | Runs once per request: reads `Authorization: Bearer`, verifies via `JwtUtil`, loads the user, and populates the `SecurityContext`. Records a reason on a request attribute for bad/expired tokens. No header → passes through anonymously. |
| [`AuthController`](src/main/java/com/example/IMP/auth/controller/AuthController.java) | HTTP entry points | Exposes `POST /api/auth/register` and `POST /api/auth/login`; validates input; delegates to `AuthService`. |
| [`AuthService`](src/main/java/com/example/IMP/auth/service/AuthService.java) | Auth business logic | `register`: enforce unique email, **BCrypt-hash** the password, save. `login`: find by email, **`matches()`** the password, check active, issue JWT. |
| [`CustomUserDetailsService`](src/main/java/com/example/IMP/auth/security/CustomUserDetailsService.java) | Spring Security ↔ our user store (the **`UserDetailsService` implementation**) | `loadUserByUsername(email)` → finds the `User` → wraps it in a `UserPrincipal`; throws `UsernameNotFoundException` if absent. Used by the filter to rebuild the principal from a token. |
| [`UserPrincipal`](src/main/java/com/example/IMP/auth/security/UserPrincipal.java) | `UserDetails` adapter | Presents a `User` to Spring Security (username = email, password = hash, `enabled` = isActive). Authorities are **empty** (no roles yet). Carries the underlying `User`. |
| [`CurrentUserService`](src/main/java/com/example/IMP/auth/security/CurrentUserService.java) | "Who is calling?" | Reads the authenticated `UserPrincipal` from `SecurityContextHolder` and returns the `User` / its id. Source of automatic `createdBy` ownership. |
| [`JwtAuthenticationEntryPoint`](src/main/java/com/example/IMP/auth/security/JwtAuthenticationEntryPoint.java) | 401 responder | When an unauthenticated request hits a protected endpoint, writes a `401` JSON body (surfacing the filter's reason, e.g. "Token has expired"). |
| [`InvalidCredentialsException`](src/main/java/com/example/IMP/exception/InvalidCredentialsException.java) + [`GlobalExceptionHandler`](src/main/java/com/example/IMP/exception/GlobalExceptionHandler.java) | Login failure handling | Login failures throw this; the handler maps it to `401` with a generic message. |

---

## Appendix: try it end-to-end

```bash
# 1. Register
curl -i -X POST http://localhost:8080/maintenance/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"John","lastName":"Doe","email":"john@test.com","password":"hunter2"}'

# 2. Login → copy the "token" from the response
curl -s -X POST http://localhost:8080/maintenance/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"john@test.com","password":"hunter2"}'
# → {"token":"eyJhbGciOi...","userId":1,"email":"john@test.com"}

# 3. Protected call WITHOUT a token → 401
curl -i http://localhost:8080/maintenance/api/v1/assets

# 4. Protected call WITH the token → 200, and the created asset's
#    "creator" is set automatically from the token (no createdById sent)
TOKEN=eyJhbGciOi...
curl -i -X POST http://localhost:8080/maintenance/api/v1/assets \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Lobby AC Unit","status":"ACTIVE"}'
```

### Configuration reference (`application.properties`)

```properties
jwt.secret=${JWT_SECRET:resortops-local-dev-secret-change-me-please-0123456789abcdef}
jwt.expiration-ms=86400000   # 24 hours
```

Set a strong `JWT_SECRET` env var in any real deployment; the in-file value is a
dev-only default.
