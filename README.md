# Home Repair Service Hub

Spring Boot REST API for customer profiles and their repair requests (Lab 02 and Lab 03).

## Setup

Needs Java 17 or later and PostgreSQL.

1. Create the database, owned by the user the app will connect as:

   ```sql
   CREATE DATABASE home_repair_service_hub OWNER admin;
   ```

2. Set these only if your values differ from the defaults:

   | Variable | Default |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://localhost:5432/home_repair_service_hub` |
   | `DB_USERNAME` | `admin` |
   | `DB_PASSWORD` | empty |

3. Run `./mvnw spring-boot:run`. The app starts on `http://localhost:8080` and Hibernate creates the tables.

Run the tests with `./mvnw test` (the database must be running).

## Endpoints

| HTTP | Profiles | Listings |
|---|---|---|
| POST | `/api/profiles` | `/api/listings` |
| GET | `/api/profiles?page=0&size=10` | `/api/listings?page=0&size=10` |
| GET | `/api/profiles/{id}` | `/api/listings/{id}` |
| PUT | `/api/profiles/{id}` | `/api/listings/{id}` |
| PATCH | `/api/profiles/{id}` | `/api/listings/{id}` |
| GET | `/api/profiles/search?tag=north-district` | `/api/listings/search?tag=plumbing` |
| GET | | `/api/listings/by-owner/{ownerId}` |

### Examples

```bash
curl -X POST localhost:8080/api/profiles -H 'Content-Type: application/json' \
  -d '{"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}'

curl -X POST localhost:8080/api/listings -H 'Content-Type: application/json' \
  -d '{"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"ownerId":1}'

curl 'localhost:8080/api/listings/search?tag=Plumbing'
curl localhost:8080/api/listings/by-owner/1

curl -X PATCH localhost:8080/api/listings/1 -H 'Content-Type: application/json' -d '{"title":"Leaking tap"}'
```

Error response:

```json
{"status": 400, "message": "Validation failed", "path": "/api/profiles/0", "errors": {"id": "must be greater than 0"}}
```

## DTO decisions

- Create, replace, patch and response each have their own DTO. Entities never leave the service.
- A listing refers to its customer through `ownerId`.
- Text is trimmed in the DTO setters, so length rules apply to the trimmed value.
- PUT needs every editable field.
- PATCH changes only the fields that are sent. An omitted field is kept, an explicit `null` is rejected with 400, `"tags": []` clears the tags, and `{}` changes nothing.
- An `id` in a request body is ignored.
- Emails are saved in lowercase, so the unique constraint in the database also ignores case.
- A page number so large that `page * size` passes 2147483647 returns 400, because the database query cannot use that offset.

## Verification

`home-repair-service-hub.postman_collection.json` covers both labs. Import it into Postman and run the whole collection in order on an empty database. It has no delete request, so a second run on the same data fails with 409 on the first request.

| Check | Result |
|---|---|
| Postman collection | 47 requests, 101 assertions, 0 failed |
| `./mvnw test` | 2 tests passed, including `catchAll` with a simulated exception |
| 12 simultaneous creates with the same email | one 201, eleven 409 |
| 25 listings over 3 pages | correct totals, ID order, no repeats |
| Restart | same records returned |
