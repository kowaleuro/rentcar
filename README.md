# Car Rental – Technical Assessment

A simulated car rental system written in Java 21 with Spring Boot 4. A customer can reserve a car of a given type (Sedan, SUV or Van), starting at a chosen date and time, for a whole number of days. The number of cars of each type is limited, and the system makes sure no car is booked twice for the same period, including when many requests arrive at the same moment.

| Requirement | Where it is met |
|---|---|
| Reserve a car of a given type at a date and time for N days | `RentalService.reserve` → `POST /api/reserve` |
| 3 car types: Sedan, SUV, Van | `CarType` enum |
| The number of cars of each type is limited | `rental.fleet.capacity.*` in `application.properties`, seeded by `FleetConfig` |
| Unit tests prove the requirements | `RentalServiceTest`, `RentalServiceConcurrencyTest`, `CarLockRegistryTest`, `ReservationControllerTest` |

---

## Running it

You need JDK 21 or newer. Everything else comes through the Maven wrapper. Run these from the repository root:

```bash
./mvnw spring-boot:run
```

The API is served at `http://localhost:8080/api`. The H2 database lives in memory and is rebuilt on every start, with the fleet and two customers (`1` = John, `2` = Emma) seeded from `application.properties`.

Run the tests:

```bash
./mvnw test
```

All 30 tests pass. [`curl-tests.sh`](curl-tests.sh) runs 16 manual checks against a running app (restart the app before running it again, since the bookings stay in the database).

### API

| Method | Path | Purpose | Responses |
|---|---|---|---|
| `POST` | `/api/reserve` | Book a car of a type | `201` + `Location` header, `400` bad input or start in the past, `404` unknown customer, `409` no car of that type is free |
| `GET` | `/api/cars/available?type=SUV&startTime=2027-03-01T10:00:00&days=5` | List cars of a type that are free for the period | `200`, `400` bad input |

```json
POST /api/reserve
{ "customerId": 1, "type": "SUV", "startTime": "2027-03-01T10:00:00", "days": 5 }
```
---

## How the solution works

### Domain model

```
Customer 1 ──── * Reservation * ──── 1 Car
                 (start, days, end)       (type: SEDAN | SUV | VAN)
```

- **Car**: one row per physical car. The limit per type is simply how many `Car` rows of that type exist, so `FleetConfig` is the only place the limit is set. `FleetProperties` refuses to start the app if a type is missing or negative.
- **Reservation**: links a customer to one car for a period. It stores `endTime = start + days` so the overlap check is a single comparison in the database.
- **Customer**: just an id and a name.

### Booking by type, not by car

The customer asks for a *type*; the system picks the car. `RentalService.reserve`:

1. Rejects a start time before "now" (`IllegalTimeException` → 400). "Now" comes from an injected `Clock`, so tests use a fixed time.
2. Loads every car of the requested type and the customer (`ObjectNotFoundException` → 404).
3. Walks the cars in turn. For each one it tries to take that car's lock; if it gets it, it checks whether the car is free for the period and, if so, saves the reservation.
4. If no car could be booked, throws `NoCarAvailableException` → 409.

### The overlap rule

A rental occupies the half-open interval **`[start, start + days)`**. Two rentals clash when

```
existing.end > new.start  AND  existing.start < new.end
```

which is the derived query `existsByCarAndEndTimeAfterAndStartTimeBefore`. Because the interval is half-open, a booking that starts exactly when the previous one ends is allowed (back-to-back rentals).

### Concurrency: the part with the most effort

Checking "is the car free?" and then saving is a classic check-then-act race: two requests can both see the car as free and both save. This is prevented with a **lock per car** (`CarLockRegistry`, a `ConcurrentHashMap<Long, ReentrantLock>`).

```
RentalService.reserve            (no transaction)
  └─ for each car of the type:
       tryLock(car)              ← skip the car if another request holds it
       try {
         RentalHandler.writeIfAvailable   (@Transactional, separate bean)
           ├─ overlap check
           └─ save reservation
         ── transaction COMMITS here ──
       } finally {
         unlock(car)             ← released only after the commit
       }
```

Two decisions here matter:

- **The lock is held until after the commit.** If the lock lived inside the `@Transactional` method, it would be released before the commit, and a second request could read the database before the first reservation is visible. So `reserve` is deliberately *not* transactional; it takes the lock and then calls `RentalHandler`, a separate bean so that Spring's transactional proxy is applied (without handler @Transactional wouldn't allow the lock to work properly. We need completly new bean), and unlocks in `finally` once that call has returned and committed.
- **One lock per car, not per type or global.** Requests for different cars, and therefore different types, never wait for each other. `tryLock()` does not block: if a car is busy, the request moves on to the next car of the type instead of queuing behind it.

`RentalServiceConcurrencyTest` fires 8–30 threads at the same instant (held behind a `CountDownLatch`), over 19 rounds, and checks that the number of successful bookings equals exactly the number of cars of the type, that no car id repeats, and that the other threads get `NoCarAvailableException`.

### Tests

| Test class | Type | What it proves |
|---|---|---|
| `RentalServiceTest` | `@SpringBootTest`, fixed clock | Type runs out → 409; different cars for overlapping bookings; overlap rejected; back-to-back allowed; past start rejected, "exactly now" accepted; unknown customer; availability query |
| `RentalServiceConcurrencyTest` | `@SpringBootTest`, multi-threaded | Parallel bookings never double-book and never exceed the fleet; types don't block each other |
| `CarLockRegistryTest` | Plain unit test | Lock semantics: re-entrant, exclusive across threads, independent per car, unlock without a lock throws |
| `ReservationControllerTest` | `@WebMvcTest`, mocked service | JSON binding, validation, `Location` header, status codes 201/400/404/409 |

### Assumptions

- The customer chooses a car **type**, not a specific car; the system assigns one.
- Rentals are whole days. A rental starting at 10:00 for 3 days ends at 10:00 three days later.
- There is no turnaround time (cleaning, refuelling) between rentals.
- A reservation may start exactly "now" but not before.
- All cars are at one location; the fleet is fixed for the lifetime of the app.

---

## Shortcomings and limitations

The assessment asked for explicitly not a production-ready system. The points below are the known gaps, roughly in order of how much they matter.

### 1. Locks are in memory, so only a single instance is safe

`CarLockRegistry` lives in one JVM. If two instances of the app run behind a load balancer, each has its own set of locks, and two requests for the same car on different instances can **both pass the check and double-book the car**. Nothing in the database stops this: there is no unique or exclusion constraint on overlapping reservations, so correctness rests entirely on the in-memory lock. The same applies to anything that writes to the `reservation` table without going through `RentalService`.

To scale out, the lock has to move to the shared database.

A distributed lock (Redis) would also work but adds another level of complication. This can be discussed with global scalling and it's mostly wasteful as car reservation are not like concert tickets, but there might be business need to discuss it (like a very popular viral car booking in case of events).

### 2. `tryLock` can give a false "no car available"

`reserve` skips a car whose lock is held by another request, without knowing what that request is doing. If request A is booking car 1 for **March** and request B wants a car for **June**, B skips car 1 even though it is free in June. If all the other cars of the type are also locked or booked at that moment, B gets a `409` although a car was available. This only happens under contention, and the client can retry, but the answer is not exact. Fixes: wait briefly with `tryLock(timeout)`, retry the skipped cars once at the end of the loop, or move to a database lock (see point 1).

### 3. No authentication or authorisation

There is no login and no security layer. The `customerId` is taken from the request body, so **anyone can book a car on behalf of any customer** and see which cars are free. A real system would identify the customer from a token (e.g. Spring Security with OAuth2/JWT) instead of trusting the body.

### 4. The database is in-memory

H2 runs in memory with `ddl-auto=create-drop`: every restart deletes all reservations and re-seeds the fleet and customers. There are no migrations (Flyway/Liquibase) and no indexes beyond primary and foreign keys. A real deployment needs a persistent database and an index on `reservation(car_id, start_time, end_time)`.

### 5. Missing features

- **No cancellation or modification** of a reservation, and no reservation status (active, cancelled, completed).
- **No way to read a reservation back.** The `201` response carries a `Location: /api/reserve/{id}` header, but no `GET` endpoint exists at that path.
- **No customer or fleet management API**: customers and cars come only from configuration at startup; the fleet cannot change at runtime.
- **No pricing, payment, locations, or turnaround time** between rentals.
- **No upper limit** on `days` or on how far ahead a booking can start.

### 6. Smaller design trade-offs

- **The availability endpoint is a snapshot.** `GET /api/cars/available` takes no locks, so a car it lists can be taken a moment later. That is acceptable for a read, since `reserve` re-checks under the lock, but the client must expect a `409` even after seeing a car as free.
- **N+1 queries.** Both the availability query and `reserve` run one overlap query per car. That is fine for a fleet of six; for a large fleet a single query ("cars of type X with no overlapping reservation") would be better.
- **Uneven car use.** Cars are always tried in the order the database returns them, so the first car gets most bookings and concurrent requests all compete for it first. Rotating or shuffling the order would spread both the load and the lock contention.
- **Times have no time zone.** `LocalDateTime` is used throughout and "now" is the server's default zone, so a client in another zone, or a booking that crosses a daylight-saving change, can be off by an hour.
- **JPA entities double as the domain model.** Simple and quick, but business rules (such as the overlap rule) live in a repository query rather than in a domain object that can be tested without a database.
- **The lock map is never cleaned up.** Harmless with a fixed fleet; with cars being added and removed it would slowly grow.
- **Service tests use the full Spring context and H2** rather than mocked repositories. That is slower than pure unit tests but proves the real overlap query and the real transaction and lock behaviour, which mocks could not.

---

## What I would do next

1. Move the double-booking guarantee into the database, so the app can run as several instances, and keep the concurrency tests as proof.
2. Add authentication, and take the customer from the JWT token instead of the request body.
3. Add `GET /api/reservations/{id}` and cancellation, with a reservation status.
4. Switch to a persistent database
5. Allow for dynamic fleet and customer definitions
