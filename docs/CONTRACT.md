# CardCraft Team Contract (Team The Catalyst)

STACK: Java 17, Spring Boot 3, Maven, PostgreSQL, Kafka, React (Vite), Docker Compose, Bean Validation, springdoc Swagger, JUnit 5 + Mockito. Use Java 8+ functional style where suitable.
My laptop has JDK 21: keep the Java release set to 17 in Maven.

REPO FOLDERS: gateway, application-service, rating-service, card-service, pin-service, frontend, db, docs
PACKAGES: com.catalyst.<application|rating|card|pin|gateway>
PORTS: gateway 8080, application 8081, rating 8082, card 8083, pin 8084, frontend 5173, postgres 5432, kafka 9092 (from laptop), kafka:29092 (between containers)
ENV VARIABLES: DB_URL, DB_USER, DB_PASSWORD, KAFKA_BOOTSTRAP, JWT_SECRET

DATABASE (one PostgreSQL db "catalyst", schema in db/init.sql, Hibernate ddl-auto=none):
customers(id bigserial PK, full_name, email, phone, document_type, document_number unique)
applications(id bigserial PK, customer_id FK, employer_name, annual_salary numeric, existing_card_count int, status, score int, card_type, credit_limit numeric, created_at)
credit_scores(document_number PK, score int, updated_at)
cards(id bigserial PK, application_id unique, card_number unique, card_type, credit_limit numeric, document_number, pin_hash, temp_pin, first_login_done boolean default false)
audit_log(id bigserial PK, card_id, action, created_at)

APIs (all through the gateway):
POST /applications
  {fullName,email,phone,documentType,documentNumber,employerName,annualSalary,existingCardCount}
  -> 201 {applicationId,status:"PENDING"}
GET /applications/{id} -> {applicationId,status,score,cardType,creditLimit}
GET /cards/by-application/{applicationId} -> {cardNumber,firstTimePin}
  firstTimePin is returned once, then temp_pin is cleared (later null, card number masked)
POST /auth/first-login {cardNumber,firstTimePin,documentNumber} -> {token}
PUT /cards/pin (Authorization: Bearer token) {newPin,confirmPin} -> {message}

VALUES: status = PENDING, APPROVED, DOCUMENTS_REQUIRED. documentType = PASSPORT, NATIONAL_ID, DRIVING_LICENSE. cardType = PLATINUM, GOLD, VISA or null.
VALIDATION: all request fields required; valid email; phone 10 digits; documentNumber 6-20 letters/digits; salary > 0; existingCardCount >= 0; card number 16 digits; PINs 4 digits.

KAFKA (messages are JSON sent as plain Strings):
application-submitted {applicationId,documentNumber,annualSalary,existingCardCount}
score-calculated {applicationId,documentNumber,score}
card-decided {applicationId,score,status,cardType,creditLimit}

ERRORS (every API):
{timestamp,status,code,message,fieldErrors:[{field,message}]}

## Shared decisions

- SPRING BOOT: every backend service uses version 3.5.16. Do not use Spring Boot 4.
- CORS: only the gateway handles CORS, and it allows http://localhost:5173. Services must not add @CrossOrigin or their own CORS configuration.
- JWT: pin-service creates the token on POST /auth/first-login and must verify it on PUT /cards/pin. The gateway passes the Authorization header through without checking it.
- ERROR CODES: "code" is the HTTP status name in capitals with underscores, and "status" is its number. Examples: 400 BAD_REQUEST, 401 UNAUTHORIZED, 404 NOT_FOUND, 503 SERVICE_UNAVAILABLE. "fieldErrors" is an empty list when no field is at fault.
- FIRST LOGIN LIMIT: after 3 failed attempts on a card within 15 minutes, POST /auth/first-login returns 429 with code TOO_MANY_REQUESTS. pin-service records each failure in audit_log with action FIRST_LOGIN_FAILED, and that record must be saved even though the request fails. No schema change is needed.
  - The first 3 failures return the normal error. The next attempt within the 15 minutes returns 429, even if its details are correct.
  - Blocked attempts (429) are not recorded as FIRST_LOGIN_FAILED, so retrying does not extend the block.
  - An unknown card number has no card_id to count against, so it returns the normal error and has no limit.
