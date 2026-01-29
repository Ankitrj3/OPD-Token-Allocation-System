# OPD Token Allocation Engine

A Spring Boot-based backend system for managing Out-Patient Department (OPD) token allocations, doctor schedules, and patient queues.

## Features
- **Doctor Management:** Track doctors and their availability.
- **Time Slot Management:** Flexible scheduling with delay handling.
- **Dynamic Token Allocation:** Smart queuing with support for Mobile, Web, and Kiosk bookings.
- **Emergency Handling:** Immediate insertion of emergency cases into the queue.
- **Real-time Queue Status:** Monitor current position and wait times.
- **Simulation Engine:** One-click simulation of a full OPD day.

## Tech Stack
- Java 17
- Spring Boot 3.x
- Spring Data JPA
- H2 Database (File-based)
- Lombok

## Quick Start
1. Clone the repository.
2. Build and run:
   ```bash
   mvn spring-boot:run
   ```
3. The server will start on `http://localhost:8080`.

## Testing with Postman
We have provided a pre-configured Postman collection to test all features.

1. **Import Collection:** Import `OPD_Token_Engine.postman_collection.json` into Postman.
2. **Run Simulation:** The easiest way to see the system in action is to call the Simulation endpoint:
   - `POST /api/simulation/run`
3. **Manual Testing:** For detailed manual testing steps, refer to [POSTMAN_TESTING.md](./POSTMAN_TESTING.md).

## Database Access
You can access the H2 console at `http://localhost:8080/h2-console` with:
- **JDBC URL:** `jdbc:h2:file:./data/opddb`
- **User:** `sa`
- **Password:** (leave empty)

## API Documentation
Refer to [POSTMAN_TESTING.md](./POSTMAN_TESTING.md) for a list of all available endpoints and example payloads.
