# CraveDash Mobility Services
## Complete API Testing Manual
### Multi-Restaurant Food Ordering & Delivery Orchestration Engine

---

### 📋 Project & Course Metadata
| Field | Details |
| :--- | :--- |
| **Project ID** | `PS034` |
| **Team ID** | `PS34-S-03-02` |
| **Team Members** | **Om Prakhar** (Lead - 2400032679), **Mradul Dixit** (2400032680), **Abhinav Singh** (2400032681) |
| **Course** | `24SDCS03A – SOA Programming and Microservices` |
| **Testing Scope** | End-to-end Postman / REST client testing sequence, sample inputs, expected outputs, JWT security tests, CRUD tests, Feign workflow verification, error handling, database verification, and Eureka checks. |

---

## 🚀 Quick Start

### One-Click Launch
```powershell
# From project root in PowerShell
.\run-all.ps1
```

### Frontend Access
| URL | Description |
| :--- | :--- |
| `http://localhost:3000` | Frontend Web Portal (Python HTTP server) |
| `http://localhost:8761` | Eureka Discovery Dashboard |
| `http://localhost:8080` | API Gateway (all API calls go here) |

### Start Frontend Server
```powershell
python -m http.server 3000 --directory frontend
```

---

## 1. System Overview

```
                                  +-----------------------------------------+
                                  |     Netflix Eureka Discovery (:8761)    |
                                  +-----------------------------------------+
                                       ^            ^           ^         ^
                                       |            |           |         |
[Client / Postman / Browser] ---> [Spring Cloud API Gateway (:8080)]
                                  (Global JWT Filter + Dynamic Routing)
                                       |            |           |         |
                                       v            v           |         |
                              [Auth Service :8084]  |           |         |
                                                    v           |         |
                                    [Restaurant Service :8081]  |         |
                                            ^                   |         |
                                            | (OpenFeign)       |         |
                                            +------- [Order Service :8082]
                                                                |
                                                                | (OpenFeign)
                                                                v
                                                    [Payment Service :8083]
+-------------------------------------------------------------------------------------------------------+
|                  Central PostgreSQL Database [localhost:5432 / db: cravedash]                         |
+-------------------------------------------------------------------------------------------------------+
```

### Component Directory
| Component | Port | Purpose |
| :--- | :--- | :--- |
| **Eureka Server** | `8761` | Netflix Eureka service registry and dynamic discovery |
| **API Gateway** | `8080` | Spring Cloud Gateway – global JWT filter and load-balanced routing |
| **Auth Service** | `8084` | User identity, BCrypt password hashing, HMAC-SHA256 JWT generation |
| **Restaurant Service** | `8081` | Dynamic menus, real-time availability toggle, item validation |
| **Order Service** | `8082` | Distributed order lifecycle orchestration via OpenFeign clients |
| **Payment Service** | `8083` | Payment processing, transaction ledger, idempotency checks |
| **Delivery Time Span Service** | `8085` | Delivery ETA window calculation, peak-hour buffer & SLA tracking |

> **Recommended Testing Base URL**: `http://localhost:8080`

---

## 2. Database Configuration

| Host | Port | Database | Username | Password |
| :--- | :--- | :--- | :--- | :--- |
| `localhost` | `5432` | `cravedash` | `postgres` | `root` |

### Key Tables
| Table | Verification Query |
| :--- | :--- |
| `users` | `SELECT id, email, full_name, role FROM users;` |
| `restaurants` | `SELECT id, name, cuisine, rating, is_open FROM restaurants;` |
| `menu_items` | `SELECT id, restaurant_id, name, price, is_available FROM menu_items;` |
| `orders` | `SELECT id, order_number, status, total_amount, payment_transaction_ref FROM orders;` |
| `payment_transactions` | `SELECT id, order_id, user_id, amount, payment_method, status, transaction_reference FROM payment_transactions;` |
| `delivery_timespans` | `SELECT id, order_id, order_number, total_estimated_minutes, delivery_window, sla_status FROM delivery_timespans;` |

### Start PostgreSQL (Admin PowerShell)
```powershell
Get-Service *postgres*
Start-Service postgresql-x64-18
```

### Fresh-Data Reset (Optional)
```sql
TRUNCATE TABLE payment_transactions RESTART IDENTITY CASCADE;
TRUNCATE TABLE order_items RESTART IDENTITY CASCADE;
TRUNCATE TABLE orders RESTART IDENTITY CASCADE;
TRUNCATE TABLE menu_items RESTART IDENTITY CASCADE;
TRUNCATE TABLE restaurants RESTART IDENTITY CASCADE;
TRUNCATE TABLE users RESTART IDENTITY CASCADE;
```

---

## 3. Health Check URLs

| Service | Direct URL | Via Gateway |
| :--- | :--- | :--- |
| **Eureka** | `http://localhost:8761` | — |
| **API Gateway** | `http://localhost:8080/actuator/health` | same |
| **Auth** | `http://localhost:8084/actuator/health` | `http://localhost:8080/api/v1/auth/health` |
| **Restaurant** | `http://localhost:8081/actuator/health` | `http://localhost:8080/api/v1/restaurants/health` |
| **Order** | `http://localhost:8082/actuator/health` | `http://localhost:8080/api/v1/orders/health` |
| **Payment** | `http://localhost:8083/actuator/health` | `http://localhost:8080/api/v1/payments/health` |
| **Delivery Time Span** | `http://localhost:8085/actuator/health` | `http://localhost:8080/api/v1/delivery-timespan/health` |

Expected response:
```json
{ "status": "UP", "service": "<service-name>" }
```

---

## 4. Authentication API

### 4.1 Register — `POST http://localhost:8080/api/v1/auth/register`
JWT Required: ❌ | Valid Roles: `CONSUMER`, `RESTAURANT_OWNER`, `DELIVERY_PARTNER`, `ADMIN`

**Request Body:**
```json
{
  "email": "om@example.com",
  "password": "secret123",
  "fullName": "Om Prakhar",
  "phoneNumber": "9876543210",
  "role": "CONSUMER"
}
```

**Response `201 Created`:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400000,
  "user": {
    "id": 1,
    "email": "om@example.com",
    "fullName": "Om Prakhar",
    "phoneNumber": "9876543210",
    "role": "CONSUMER"
  }
}
```

**Error – duplicate email – `400 Bad Request`:**
```json
{ "error": "User with email om@example.com already exists" }
```

---

### 4.2 Login — `POST http://localhost:8080/api/v1/auth/login`
JWT Required: ❌

**Request Body:**
```json
{ "email": "om@example.com", "password": "secret123" }
```

**Response `200 OK`:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400000,
  "user": { "id": 1, "email": "om@example.com", "role": "CONSUMER" }
}
```

> Copy the token. Use in all secured requests:
> `Authorization: Bearer <YOUR_JWT_TOKEN>`
> JWT validity: **24 hours**.

**Error – wrong credentials – `401 Unauthorized`:**
```json
{ "error": "Invalid email or password" }
```

---

### 4.3 Validate Token — `POST http://localhost:8080/api/v1/auth/validate`
JWT Required: ❌

```json
{ "token": "eyJhbGciOiJIUzI1NiJ9..." }
```

**Response `200 OK`:**
```json
{
  "valid": true,
  "subject": "om@example.com",
  "userId": 1,
  "role": "CONSUMER",
  "fullName": "Om Prakhar"
}
```

**Invalid/Expired – `401`:**
```json
{ "valid": false, "error": "JWT Token verification failed" }
```

---

### 4.4 Get Profile — `GET http://localhost:8080/api/v1/auth/profile?email=om@example.com`
JWT Required: ✅

**Response `200 OK`:**
```json
{ "id": 1, "email": "om@example.com", "fullName": "Om Prakhar", "role": "CONSUMER" }
```

---

### 4.5 List All Users — `GET http://localhost:8080/api/v1/auth/users`
JWT Required: ✅

---

## 5. JWT Security Tests

| Scenario | Request | Expected |
| :--- | :--- | :--- |
| Missing JWT | `GET /api/v1/orders` (no header) | `401 Unauthorized` |
| Invalid JWT | `Bearer invalid.token.xyz` | `401 Unauthorized` |
| Valid JWT | Any secured route | `200 OK` |
| Public route | `GET /api/v1/restaurants` (no token) | `200 OK` |
| Health routes | `GET /api/v1/*/health` | `200 OK` |

> Gateway propagates downstream headers:
> `X-User-Id` | `X-User-Email` | `X-User-Role` | `X-User-Name`

---

## 6. Restaurant Service

### 6.1 Get All Restaurants — `GET http://localhost:8080/api/v1/restaurants`
JWT Required: ❌ (public) | Optional: `?cuisine=Indian`

**Response `200 OK`:**
```json
[
  {
    "id": 1,
    "name": "Gourmet Smash & Grills",
    "cuisine": "American Gourmet",
    "rating": 4.8,
    "deliveryTimeMinutes": 25,
    "address": "42 Artisan Lane, Tech District",
    "isOpen": true
  }
]
```

---

### 6.2 Get Restaurant by ID — `GET http://localhost:8080/api/v1/restaurants/1`
JWT Required: ❌ | `404 Not Found` if not exists.

---

### 6.3 Get Restaurant Menu — `GET http://localhost:8080/api/v1/restaurants/1/menu`
JWT Required: ❌ | Optional: `?onlyAvailable=true`

**Response `200 OK`:**
```json
[
  {
    "id": 1,
    "restaurantId": 1,
    "name": "Truffle Smash Burger",
    "description": "Double smashed prime beef with black truffle aioli",
    "price": 14.99,
    "category": "Burgers",
    "isAvailable": true,
    "preparationTimeMinutes": 15
  }
]
```

---

### 6.4 Add Menu Item — `POST http://localhost:8080/api/v1/restaurants/1/items`
JWT Required: ✅

**Request Body:**
```json
{
  "restaurantId": 1,
  "name": "Paneer Butter Masala",
  "description": "Rich creamy curry with cottage cheese cubes",
  "price": 250.00,
  "category": "Main Course",
  "isAvailable": true,
  "preparationTimeMinutes": 15
}
```

**Response `201 Created`:**
```json
{
  "id": 17,
  "restaurantId": 1,
  "name": "Paneer Butter Masala",
  "price": 250.00,
  "category": "Main Course",
  "isAvailable": true,
  "preparationTimeMinutes": 15
}
```

---

### 6.5 Toggle Availability — `PUT http://localhost:8080/api/v1/restaurants/1/items/17/availability`
JWT Required: ✅

```json
{ "available": false }
```

**Response `200 OK`:**
```json
{ "id": 17, "name": "Paneer Butter Masala", "isAvailable": false }
```

**Error – missing field – `400 Bad Request`:**
```json
{ "error": "Property 'available' is required" }
```

---

### 6.6 Feign Validate Items — `POST http://localhost:8080/api/v1/restaurants/validate-items`
JWT Required: ✅ (Internal endpoint used by Order Service)

```json
{
  "restaurantId": 1,
  "items": [ { "menuItemId": 1, "quantity": 2 } ]
}
```

**Response `200 OK`:**
```json
{
  "valid": true,
  "restaurantName": "Gourmet Smash & Grills",
  "calculatedTotal": 29.98,
  "items": [
    { "menuItemId": 1, "name": "Truffle Smash Burger", "unitPrice": 14.99, "quantity": 2, "subtotal": 29.98 }
  ],
  "errorMessages": []
}
```

---

## 7. Order Service + Feign Saga Flow

```
[Client] → [Order Service :8082]
               |
               |── (Feign 1) POST /restaurants/validate-items ──► [Restaurant Service :8081]
               |                                                    Validates items, prices, stock
               |
               |── (Feign 2) POST /payments/process ─────────────► [Payment Service :8083]
               |                                                    Processes payment authorization
               |
               └──► Order status: CONFIRMED → persisted to PostgreSQL
```

### 7.1 Place Order — `POST http://localhost:8080/api/v1/orders`
JWT Required: ✅ | Payment Methods: `UPI`, `CARD`, `CASH`, `WALLET`

**Request Body:**
```json
{
  "restaurantId": 1,
  "userId": 1,
  "customerName": "Om Prakhar",
  "customerEmail": "om@example.com",
  "deliveryAddress": "B-204, Ashoka Apartments, Delhi",
  "paymentMethod": "UPI",
  "items": [
    { "menuItemId": 1, "quantity": 2 }
  ]
}
```

**Response `201 Created`:**
```json
{
  "id": 1,
  "orderNumber": "CRV-40412B59",
  "userId": 1,
  "customerName": "Om Prakhar",
  "restaurantId": 1,
  "restaurantName": "Gourmet Smash & Grills",
  "totalAmount": 29.98,
  "status": "CONFIRMED",
  "deliveryAddress": "B-204, Ashoka Apartments, Delhi",
  "paymentTransactionRef": "TXN-CRV-40412B59",
  "items": [
    { "menuItemId": 1, "itemName": "Truffle Smash Burger", "unitPrice": 14.99, "quantity": 2, "subtotal": 29.98 }
  ],
  "createdAt": "2026-09-24T07:41:10"
}
```

**Error – Item Out of Stock – `400 Bad Request`:**
```json
{ "error": "Order validation failed: Item 'Paneer Butter Masala' is currently OUT OF STOCK." }
```

---

### 7.2 Get All Orders — `GET http://localhost:8080/api/v1/orders`
JWT Required: ✅ | Returns array of orders.

---

### 7.3 Get Order by ID — `GET http://localhost:8080/api/v1/orders/1`
JWT Required: ✅ | `404 Not Found` if not exists.

---

### 7.4 Get Order Tracking — `GET http://localhost:8080/api/v1/orders/1/tracking`
JWT Required: ✅

**Response `200 OK`:**
```json
{
  "orderId": 1,
  "orderNumber": "CRV-40412B59",
  "status": "CONFIRMED",
  "estimatedDeliveryMinutes": 30,
  "trackingSteps": [
    "Order placed and confirmed",
    "Sent to kitchen for preparation",
    "Awaiting pickup by delivery partner",
    "Delivered to customer"
  ]
}
```

---

### 7.5 Orders by User / Restaurant
- `GET http://localhost:8080/api/v1/orders/user/1` | JWT: ✅
- `GET http://localhost:8080/api/v1/orders/restaurant/1` | JWT: ✅

---

### 7.6 Update Order Status — `PUT http://localhost:8080/api/v1/orders/1/status`
JWT Required: ✅

Valid values: `PENDING` → `CONFIRMED` → `PREPARING` → `OUT_FOR_DELIVERY` → `DELIVERED` | `CANCELLED` | `FAILED`

```json
{ "status": "DELIVERED" }
```

**Error – Invalid Status – `400 Bad Request`:**
```json
{ "error": "Invalid status value: FLYING" }
```

---

## 8. Payment Service

### 8.1 Process Payment — `POST http://localhost:8080/api/v1/payments/process`
JWT Required: ✅

**Request Body:**
```json
{
  "orderId": 1,
  "userId": 1,
  "amount": 500.00,
  "paymentMethod": "UPI",
  "paymentReferenceId": "MY-REF-001"
}
```

**Response `200 OK`:**
```json
{
  "success": true,
  "transactionReference": "MY-REF-001",
  "orderId": 1,
  "amount": 500.00,
  "status": "SUCCESS",
  "message": "Payment successfully authorized via UPI",
  "timestamp": "2026-09-24T07:41:10"
}
```

---

### 8.2 Idempotency Test
Submit exact same payload again (same `paymentReferenceId`):

**Response `200 OK` (No Double Charge):**
```json
{
  "success": true,
  "transactionReference": "MY-REF-001",
  "status": "SUCCESS",
  "message": "Idempotent response: transaction previously processed"
}
```

---

### 8.3 Get Payments by Order — `GET http://localhost:8080/api/v1/payments/order/1`
JWT Required: ✅

---

### 8.4 Get by Transaction Reference — `GET http://localhost:8080/api/v1/payments/transaction/TXN-CRV-40412B59`
JWT Required: ✅

---

## 8B. Delivery Time Span Service (Port 8085)

### 8B.1 Calculate & Save Delivery Time Span — `POST http://localhost:8080/api/v1/delivery-timespan/calculate`
JWT Required: ✅

**Request Body:**
```json
{
  "orderId": 101,
  "orderNumber": "CRV-101",
  "distanceKm": 3.2,
  "prepTimeMinutes": 12,
  "isPeakHour": false
}
```

**Response `201 Created`:**
```json
{
  "id": 1,
  "orderId": 101,
  "orderNumber": "CRV-101",
  "distanceKm": 3.2,
  "prepTimeMinutes": 12,
  "transitTimeMinutes": 12,
  "bufferMinutes": 5,
  "totalEstimatedMinutes": 29,
  "deliveryWindow": "20:48 - 20:58",
  "slaStatus": "ON_TIME"
}
```

### 8B.2 Get Time Span by Order ID — `GET http://localhost:8080/api/v1/delivery-timespan/order/101`
JWT Required: ✅

### 8B.3 Get All Delivery Time Spans — `GET http://localhost:8080/api/v1/delivery-timespan`
JWT Required: ✅

### 8B.4 Mark Delivered & Evaluate SLA — `PUT http://localhost:8080/api/v1/delivery-timespan/order/101/delivered`
JWT Required: ✅

---

## 9. Error Handling Tests

| Request | HTTP Code | Error Body |
| :--- | :--- | :--- |
| `GET /api/v1/restaurants/99999` | `404 Not Found` | *(empty or 404)* |
| `GET /api/v1/orders/99999` | `404 Not Found` | *(empty or 404)* |
| `GET /api/v1/payments/transaction/INVALID` | `404 Not Found` | *(empty or 404)* |
| `GET /api/v1/auth/profile?email=nobody@x.com` | `404 Not Found` | `{"error": "User not found"}` |
| `PUT /api/v1/orders/1/status` `{"status":"FLYING"}` | `400 Bad Request` | `{"error": "Invalid status value: FLYING"}` |
| `PUT /availability` without `available` field | `400 Bad Request` | `{"error": "Property 'available' is required"}` |
| `GET /api/v1/orders` (no token) | `401 Unauthorized` | `{"error": "Missing or invalid Authorization header"}` |
| `GET /api/v1/orders` (bad token) | `401 Unauthorized` | `{"error": "Missing or invalid Authorization header"}` |

---

## 10. Eureka Discovery Verification

Open in browser: **http://localhost:8761**

| Service | Port | Expected Status |
| :--- | :--- | :--- |
| `API-GATEWAY` | `8080` | `UP` |
| `AUTH-SERVICE` | `8084` | `UP` |
| `RESTAURANT-SERVICE` | `8081` | `UP` |
| `ORDER-SERVICE` | `8082` | `UP` |
| `PAYMENT-SERVICE` | `8083` | `UP` |
| `DELIVERY-TIMESPAN-SERVICE` | `8085` | `UP` |

---

## 11. Full End-to-End Test Sequence

| Step | Action | Expected |
| :--- | :--- | :--- |
| 1 | `POST /auth/register` | `201` + JWT token |
| 2 | `POST /auth/login` | `200` + JWT token |
| 3 | `GET /restaurants` (no token) | `200` public catalog |
| 4 | `POST /restaurants/1/items` (with token) | `201` menu item created |
| 5 | `POST /orders` (Feign saga) | `201 CONFIRMED` + paymentRef |
| 6 | `GET /orders/1` | `200` order details |
| 7 | `GET /payments/order/1` | `200` payment SUCCESS |
| 8 | `PUT /orders/1/status` PREPARING→DELIVERED | `200` status updated |
| 9 | Mark item unavailable → `POST /orders` | `400 OUT OF STOCK` |
| 10 | Re-submit same paymentRef | `200` idempotent (no double charge) |
| 11 | `GET /orders/99999` | `404 Not Found` |
| 12 | `GET /orders` (no token) | `401 Unauthorized` |

---

## 12. Evaluation Checklist

- [x] Eureka Dashboard: all 5 services `UP`
- [x] Gateway `/actuator/health` → `200 UP`
- [x] Register user → `201` + JWT
- [x] Login → `200` + JWT
- [x] Token validate → claims returned (`userId`, `role`, `subject`)
- [x] Missing JWT → `401`
- [x] Invalid JWT → `401`
- [x] Public restaurants → `200` (no token)
- [x] Add menu item → `201 Created`
- [x] Get menu → `200 OK`
- [x] Toggle availability → stock state updated
- [x] Place order (Feign saga) → `201 CONFIRMED` + `paymentTransactionRef`
- [x] Feign: Restaurant validation called by Order Service
- [x] Feign: Payment processed by Order Service
- [x] Get order by ID → `200` with full details
- [x] Order tracking → `200` with progression steps
- [x] Orders by user / restaurant → `200`
- [x] Update order status → `DELIVERED`
- [x] Invalid status → `400 Bad Request`
- [x] Payment query → `200 SUCCESS`
- [x] Payment idempotency → cached response
- [x] Out-of-stock order → `400 Bad Request`
- [x] Non-existent IDs → `404 Not Found`
- [x] Database: orders & payments in PostgreSQL `cravedash`

---

## 13. REST Client File

Use the included `cravedash-api-tests.http` file with VS Code REST Client extension:

```
Extension: humao.rest-client (VS Code)
File:      cravedash-api-tests.http
```

**Usage:**
1. Open `cravedash-api-tests.http` in VS Code
2. Run `[0.x]` health checks → verify all services UP
3. Run `[1.4]` Login → copy `token` from response
4. Paste token at top of file: `@token = eyJ...`
5. Run all sections in order: Auth → Restaurant → Order → Payment → E2E → Errors

---

## 14. Project Files Reference

| File | Purpose |
| :--- | :--- |
| `run-all.ps1` | One-click launch all 6 microservices |
| `cravedash-api-tests.http` | VS Code REST Client — all API tests |
| `CraveDash_Postman_Collection.json` | Postman collection — 43 pre-built tests |
| `DEMO_GUIDE.md` | Professor evaluation talking points |
| `live-demo.bat` | Interactive console demo |
| `frontend/index.html` | Web portal → `http://localhost:3000` |
| `docs/CRAVEDASH_COMPLETE_API_TESTING_MANUAL.md` | This file (docs copy) |
