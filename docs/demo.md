# eKosPay API Demo

Register an owner, add a boarding house, and create a room. Then submit the same room number for the same property to see how the API handles duplicates.

## Start the development API

Follow the [README setup instructions](../README.md#neon-setup) and point both database URLs in `.env.local` at the same development database. Apply the migrations and start the API from the repository root.

```bash
npm run db:migrate
npm start
```

Open a second terminal and confirm the API reports `UP` and the expected development database name. The demo creates one owner, one property, and one room in that database.

```bash
curl -fsS http://localhost:8080/api/v1/health/database
```

## 1. Register an owner

```bash
curl -sS -i http://localhost:8080/api/v1/owners \
  -H 'Content-Type: application/json' \
  --data "{\"firstName\":\"Demo\",\"email\":\"demo-owner-$(uuidgen)@example.com\",\"phoneNumber\":\"+628123456789\"}"
```

Expect `201 Created`. Copy the response's `id` into the next command.

### Optional: look up a demo owner

On a local API with synthetic test data only, start the backend with
`SPRING_PROFILES_ACTIVE=dev EKOSPAY_OWNER_LOOKUP_ENABLED=true npm start`.
The endpoint is off by default and is not an authentication mechanism.

```bash
curl -sS -i http://localhost:8080/api/v1/owners/lookup \
  -H 'Content-Type: application/json' \
  --data '{"email":"owner@example.com"}'
```

Use the email of an existing demo owner. Expect `200 OK` with the owner
profile, `400 Bad Request` for invalid input, or `404 Not Found` if absent.
For live verification against a disposable test database, run
`OwnerRegistrationE2ETest` as described in the README and add
`-Dekospay.owner-lookup.e2e=true` with lookup enabled on the test API.

## 2. Register a property

```bash
OWNER_ID='paste-owner-id-here'
curl -sS -i "http://localhost:8080/api/v1/properties?ownerId=${OWNER_ID}" \
  -H 'Content-Type: application/json' \
  --data '{"name":"Demo Melati","address":"Jl. Melati 12A","province":"West Java","city":"Depok","postalCode":"16415"}'
```

Expect `201 Created`. The response includes the database defaults `BOARDING_HOUSE`, `Asia/Jakarta`, and `IDR`. Copy the property's `id` into the next command.

With the `dev` or `test` Spring profile active, list the owner's properties
with `GET /api/v1/properties?ownerId={ownerId}` or fetch one with
`GET /api/v1/properties/{propertyId}`. These reads have no feature flag and
must not be exposed publicly until authorization is implemented.
For live E2E on a disposable test API, run `PropertyRegistrationE2ETest` with
`-Dekospay.e2e=true -Dekospay.property-reads.e2e=true` and an existing test owner.

## 3. Add a room

```bash
PROPERTY_ID='paste-property-id-here'
curl -sS -i "http://localhost:8080/api/v1/rooms?propertyId=${PROPERTY_ID}" \
  -H 'Content-Type: application/json' \
  --data '{"rooms":[{"roomNumber":"101","baseMonthlyRate":1500000}]}'
```

Expect `201 Created` and an array containing one room with status `VACANT`.

With the `dev` or `test` Spring profile active, use
`GET /api/v1/rooms?propertyId={propertyId}` to list rooms, or
`GET /api/v1/rooms/{roomId}` to get one by its UUID. These reads have no feature
flag and must not be exposed publicly until authorization is implemented.
For live E2E against a disposable test API, run `RoomRegistrationE2ETest` with
`-Dekospay.e2e=true -Dekospay.room-reads.e2e=true` and an existing test property.

## 4. Retry the same room number

Repeat step 3 with the same property ID and room number. Expect `409 Conflict`. PostgreSQL enforces uniqueness on `(property_id, room_number)`, so room `101` can still be registered under a different property.
