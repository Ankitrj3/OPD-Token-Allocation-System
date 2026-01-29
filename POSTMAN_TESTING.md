# OPD Token Allocation System - Postman Testing Guide

This guide explains how to test the OPD Token Allocation System API using Postman.

## Getting Started

### 1. Prerequisites
- **Java 17** or higher installed.
- **Postman** installed.
- The backend server running on `http://localhost:8080`.

### 2. Run the Application
In your terminal, navigate to the project root and run:
```bash
mvn spring-boot:run
```

## Importing the Postman Collection

1. Open Postman.
2. Click on the **Import** button (top left).
3. Drag and drop the file `OPD_Token_Engine.postman_collection.json` from the project root.
4. You will see a new collection named **OPD Token Engine**.
5. **Note:** The collection uses a variable `{{baseUrl}}` set to `http://localhost:8080/api`. You can check this in the collection's **Variables** tab.

## API Endpoints Overview

The API is organized into four main categories:

### 1. Simulation (Quickest way to test)
The simulation endpoint sets up a complete OPD scenario with doctors, slots, and patients.

- **Run Full Simulation**
  - **Method:** `POST`
  - **URL:** `http://localhost:8080/api/simulation/run`
  - **Description:** Automatically populates the database and performs various operations (bookings, cancellations, emergencies).

### 2. Doctors
- **Create Doctor:** `POST /api/doctors`
- **Get All Doctors:** `GET /api/doctors`
- **Update Availability:** `PATCH /api/doctors/{id}/availability?available=true`

### 3. Time Slots
- **Create Slot:** `POST /api/slots`
- **Get Slots by Date:** `GET /api/slots/date/2024-01-29`
- **Mark Delay:** `PATCH /api/slots/{id}/delay?minutes=15`

### 4. Tokens (Booking & Queue)
- **Book Token:** `POST /api/tokens/book`
- **Book Emergency:** `POST /api/tokens/emergency`
- **Call Next Patient:** `POST /api/tokens/slot/{slotId}/call-next`
- **Complete Consultation:** `PATCH /api/tokens/{id}/complete`

---

## Example Test Workflow

If you want to test manually without the full simulation, follow these steps in order:

### Step 1: Create a Doctor
**URL:** `POST http://localhost:8080/api/doctors`
**Body (JSON):**
```json
{
    "name": "Dr. Smith",
    "specialization": "Cardiology",
    "maxPatientsPerSlot": 10
}
```

### Step 2: Create a Time Slot
**URL:** `POST http://localhost:8080/api/slots`
**Body (JSON):**
```json
{
    "doctorId": 1,
    "date": "2024-01-29",
    "startTime": "09:00:00",
    "endTime": "10:00:00",
    "capacity": 5
}
```

### Step 3: Book a Token
**URL:** `POST http://localhost:8080/api/tokens/book`
**Body (JSON):**
```json
{
    "patientName": "John Doe",
    "patientPhone": "1234567890",
    "slotId": 1,
    "source": "MOBILE_APP"
}
```

### Step 4: Call the Patient
**URL:** `POST http://localhost:8080/api/tokens/slot/1/call-next`

---

## Troubleshooting
- **404 Not Found:** Ensure the server is running and you are using the correct port (`8080`).
- **400 Bad Request:** Check if the JSON body is valid and all required fields are present.
- **H2 Console:** You can view the database state at `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/opddb`).
