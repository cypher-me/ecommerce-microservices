# E-Commerce Backend — Microservices Architecture

> A production-grade e-commerce REST API built with **Spring Boot 4.0.5**, **Java 25**, and **Spring Cloud**. Decomposed into independent microservices with service discovery, centralised configuration, API gateway routing, and Resilience4j fault tolerance.

---

## Table of Contents

- [Architecture Overview](#architecture-overview)
- [Technology Stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [Project Structure](#project-structure)
- [Quick Start](#quick-start)
  - [Running with Docker Compose](#running-with-docker-compose)
  - [Running Locally (Manual)](#running-locally-manual)
- [Service Port Reference](#service-port-reference)
- [Configuration](#configuration)
- [API Documentation](#api-documentation)
  - [Authentication](#authentication-endpoints)
  - [Users](#user-endpoints)
  - [Products](#product-endpoints)
  - [Orders](#order-endpoints)
  - [Payments](#payment-endpoints)
- [Authentication Flow](#authentication-flow)
- [Inter-Service Communication](#inter-service-communication)
- [Resilience Patterns](#resilience-patterns)
- [Database Schema](#database-schema)
- [Environment Variables](#environment-variables)
- [Troubleshooting](#troubleshooting)

---

## Architecture Overview

```
Client
  │
  ▼
┌─────────────────────────────────────┐
│         API Gateway (:8080)         │  ← JWT validation, routing, CORS
└──────┬────────┬─────────┬───────────┘
       │        │         │         │
       ▼        ▼         ▼         ▼
  User Svc  Product Svc  Order Svc  Payment Svc
   (:8081)   (:8082)     (:8083)    (:8084)
       │        │         │    │         │
    MySQL   PostgreSQL  PostgreSQL  MySQL
  users_db products_db orders_db payments_db

Infrastructure:
  Eureka Server (:8761)  — service registry
  Config Server (:8888)  — centralised config (git-backed)
```

All requests pass through the API Gateway. JWT tokens are validated at the gateway level and user context (`X-User-Id`, `X-User-Email`, `X-User-Role`) is forwarded downstream as headers. Services trust these headers — they never re-validate tokens themselves.

---

## Technology Stack

| Component            | Technology                          |
|----------------------|-------------------------------------|
| Language             | Java 25                             |
| Framework            | Spring Boot 4.0.5                   |
| Service Discovery    | Spring Cloud Netflix Eureka         |
| API Gateway          | Spring Cloud Gateway                |
| Config Management    | Spring Cloud Config Server          |
| Fault Tolerance      | Resilience4j (CB, Retry, Rate Limit)|
| ORM                  | Spring Data JPA / Hibernate         |
| Databases            | MySQL 8.0, PostgreSQL 16            |
| Authentication       | JWT (JJWT 0.12.6)                   |
| Validation           | Jakarta Bean Validation             |
| Build Tool           | Maven 3.9+                          |
| Containerisation     | Docker / Docker Compose             |

---

## Prerequisites

Ensure the following are installed before running the project:

| Tool           | Minimum Version | Check Command          |
|----------------|-----------------|------------------------|
| Java JDK       | 25              | `java -version`        |
| Maven          | 3.9.x           | `mvn -version`         |
| Docker         | 24.x            | `docker -version`      |
| Docker Compose | 2.x             | `docker compose version`|
| MySQL          | 8.0 (if local)  | `mysql --version`      |
| PostgreSQL     | 16 (if local)   | `psql --version`       |

---

## Project Structure

```
ecommerce-microservices/
│
├── eureka-server/                  # Service discovery (Netflix Eureka)
│   └── src/main/java/com/cypher/eureka/
│       ├── EurekaServerApplication.java
│       └── SecurityConfig.java
│
├── config-server/                  # Centralised configuration
│   └── src/main/resources/
│       ├── application.yml
│       └── configs/                # Per-service config files
│           ├── user-service.yml
│           ├── product-service.yml
│           ├── order-service.yml
│           └── payment-service.yml
│
├── api-gateway/                    # Single entry point, JWT filter
│   └── src/main/java/com/cypher/gateway/
│       ├── ApiGatewayApplication.java
│       └── filter/
│           ├── JwtAuthenticationFilter.java
│           └── RequestLoggingFilter.java
│
├── user-service/                   # Auth, registration, profiles
│   └── src/main/java/com/cypher/user/
│       ├── controller/             # AuthController, UserController
│       ├── service/                # UserService
│       ├── repository/             # UserRepository
│       ├── entity/                 # User
│       ├── dto/                    # Request/Response DTOs
│       ├── security/               # JwtService
│       ├── config/                 # SecurityConfig
│       └── exception/              # GlobalExceptionHandler
│
├── product-service/                # Catalog management
│   └── src/main/java/com/cypher/product/
│       ├── controller/             # ProductController
│       ├── service/                # ProductService
│       ├── repository/             # ProductRepository
│       ├── entity/                 # Product
│       └── dto/
│
├── order-service/                  # Order lifecycle + orchestration
│   └── src/main/java/com/cypher/order/
│       ├── controller/             # OrderController
│       ├── service/                # OrderService
│       ├── client/                 # ProductClient, PaymentClient (Resilience4j)
│       ├── entity/                 # Order, OrderItem
│       └── dto/
│
├── payment-service/                # Payment processing
│   └── src/main/java/com/cypher/payment/
│       ├── controller/             # PaymentController
│       ├── service/                # PaymentService
│       ├── entity/                 # Payment
│       └── dto/
│
├── docker/
│   ├── mysql/init.sql
│   └── postgres/init.sql
│
├── docker-compose.yml
└── pom.xml                         # Parent POM
```

---

## Quick Start

### Running with Docker Compose

This is the recommended way to run the full stack. Docker Compose starts all databases and services in the correct order.

```bash
# 1. Clone the repository
git clone https://github.com/cypher-me/ecommerce-microservices.git
cd ecommerce-microservices

# 2. Build and start all services
docker compose up --build

# 3. Verify all services are up
docker compose ps
```

Services take approximately 60–90 seconds to fully register with Eureka. Check the Eureka dashboard at `http://localhost:8761` (credentials: `admin` / `admin123`) to confirm all services are registered before making API calls.

To stop all services:
```bash
docker compose down

# To also remove volumes (wipes all data):
docker compose down -v
```

---

### Running Locally (Manual)

Run each service individually for development. Services must be started in this order:

#### Step 1 — Start Databases

```bash
# MySQL (users_db, payments_db)
docker run -d --name ecommerce-mysql \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=users_db \
  -p 3306:3306 mysql:8.0

# PostgreSQL (products_db, orders_db)
docker run -d --name ecommerce-postgres \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -e POSTGRES_DB=products_db \
  -p 5432:5432 postgres:16-alpine

# Create the second postgres database
docker exec ecommerce-postgres psql -U postgres -c "CREATE DATABASE orders_db;"
```

#### Step 2 — Start Eureka Server

```bash
cd eureka-server
mvn spring-boot:run
# Wait for: "Started EurekaServerApplication"
# Dashboard: http://localhost:8761
```

#### Step 3 — Start Config Server

```bash
cd config-server
mvn spring-boot:run
# Wait for: "Started ConfigServerApplication"
# Test: http://localhost:8888/user-service/default
```

#### Step 4 — Start Business Services

Open four separate terminal windows:

```bash
# Terminal 1 — User Service
cd user-service && mvn spring-boot:run

# Terminal 2 — Product Service
cd product-service && mvn spring-boot:run

# Terminal 3 — Payment Service
cd payment-service && mvn spring-boot:run

# Terminal 4 — Order Service (start last — depends on product + payment)
cd order-service && mvn spring-boot:run
```

#### Step 5 — Start API Gateway

```bash
cd api-gateway
mvn spring-boot:run
# All traffic now routed through: http://localhost:8080
```

---

## Service Port Reference

| Service          | Port | URL                           | Auth Required |
|------------------|------|-------------------------------|---------------|
| API Gateway      | 8080 | http://localhost:8080         | No (entry point) |
| Eureka Server    | 8761 | http://localhost:8761         | admin/admin123 |
| Config Server    | 8888 | http://localhost:8888         | No |
| User Service     | 8081 | http://localhost:8081         | — (internal) |
| Product Service  | 8082 | http://localhost:8082         | — (internal) |
| Order Service    | 8083 | http://localhost:8083         | — (internal) |
| Payment Service  | 8084 | http://localhost:8084         | — (internal) |

> **Important:** In production use, only the API Gateway port (8080) should be exposed. All other ports are internal and should be closed to external traffic.

---

## Configuration

### JWT Secret

The default JWT secret is defined in `api-gateway/src/main/resources/application.yml` and mirrored across services. For production, override with an environment variable:

```bash
export APP_JWT_SECRET=your-256-bit-secret-here
```

### Database URLs

Override database connections via environment variables:

```bash
# User / Payment service (MySQL)
export SPRING_DATASOURCE_URL=jdbc:mysql://your-host:3306/users_db
export SPRING_DATASOURCE_USERNAME=your-user
export SPRING_DATASOURCE_PASSWORD=your-password

# Product / Order service (PostgreSQL)
export SPRING_DATASOURCE_URL=jdbc:postgresql://your-host:5432/products_db
```

### Config Server

The Config Server uses the `native` profile by default, serving config files from `src/main/resources/configs/`. To use a Git-backed repository instead:

```yaml
# config-server/src/main/resources/application.yml
spring:
  profiles:
    active: git
  cloud:
    config:
      server:
        git:
          uri: https://github.com/your-org/config-repo
          clone-on-start: true
```

---

## API Documentation

All endpoints are routed through the API Gateway at `http://localhost:8080`. Include the `Authorization: Bearer <token>` header for authenticated endpoints.

### Standard Error Response

All error responses follow this format:

```json
{
  "status": 404,
  "message": "User not found with id: 99",
  "timestamp": "2025-05-10T14:32:11.231",
  "errors": null
}
```

For validation errors, the `errors` field contains field-level messages:

```json
{
  "status": 400,
  "message": "Validation failed",
  "timestamp": "2025-05-10T14:32:11.231",
  "errors": {
    "email": "Email must be valid",
    "password": "Password must be at least 8 characters"
  }
}
```

---

### Authentication Endpoints

Base path: `/api/v1/auth` — **No authentication required**

---

#### `POST /api/v1/auth/register`

Register a new customer account.

**Request Body:**

```json
{
  "firstName": "Jane",
  "lastName": "Doe",
  "email": "jane.doe@example.com",
  "password": "SecurePass123"
}
```

| Field       | Type   | Required | Constraints                  |
|-------------|--------|----------|------------------------------|
| firstName   | string | Yes      | 2–50 characters              |
| lastName    | string | Yes      | 2–50 characters              |
| email       | string | Yes      | Must be valid email, unique  |
| password    | string | Yes      | Minimum 8 characters         |

**Response `201 Created`:**

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400000,
  "user": {
    "id": 1,
    "firstName": "Jane",
    "lastName": "Doe",
    "email": "jane.doe@example.com",
    "role": "CUSTOMER",
    "enabled": true,
    "createdAt": "2025-05-10T14:00:00"
  }
}
```

| Status | Meaning                        |
|--------|--------------------------------|
| 201    | Account created, token issued  |
| 400    | Validation failed              |
| 409    | Email already registered       |

---

#### `POST /api/v1/auth/login`

Authenticate and receive a JWT token.

**Request Body:**

```json
{
  "email": "jane.doe@example.com",
  "password": "SecurePass123"
}
```

**Response `200 OK`:** Same structure as register response.

| Status | Meaning                       |
|--------|-------------------------------|
| 200    | Login successful              |
| 400    | Validation failed             |
| 401    | Invalid email or password     |

---

### User Endpoints

Base path: `/api/v1/users` — **Authentication required**

---

#### `GET /api/v1/users/me`

Get the authenticated user's profile.

**Headers:** `Authorization: Bearer <token>`

**Response `200 OK`:**

```json
{
  "id": 1,
  "firstName": "Jane",
  "lastName": "Doe",
  "email": "jane.doe@example.com",
  "role": "CUSTOMER",
  "enabled": true,
  "createdAt": "2025-05-10T14:00:00"
}
```

---

#### `PUT /api/v1/users/me`

Update the authenticated user's profile.

**Request Body:**

```json
{
  "firstName": "Janet",
  "lastName": "Smith"
}
```

| Field     | Type   | Required | Constraints     |
|-----------|--------|----------|-----------------|
| firstName | string | No       | 2–50 characters |
| lastName  | string | No       | 2–50 characters |

**Response `200 OK`:** Updated user object.

---

#### `GET /api/v1/users` _(Admin only)_

List all registered users.

**Response `200 OK`:** Array of user objects.

| Status | Meaning            |
|--------|--------------------|
| 200    | Success            |
| 403    | Not an admin       |

---

#### `GET /api/v1/users/{id}` _(Admin only)_

Get a specific user by ID.

---

#### `DELETE /api/v1/users/{id}` _(Admin only)_

Soft-delete a user (sets `enabled = false`).

**Response `204 No Content`**

---

### Product Endpoints

Base path: `/api/v1/products`

---

#### `GET /api/v1/products` _(Public)_

List all active products with pagination.

**Query Parameters:**

| Parameter | Type    | Default    | Description                           |
|-----------|---------|------------|---------------------------------------|
| page      | integer | 0          | Page number (zero-based)              |
| size      | integer | 20         | Items per page                        |
| sortBy    | string  | createdAt  | Sort field: `price`, `name`, `createdAt` |

**Response `200 OK`:**

```json
{
  "content": [
    {
      "id": 1,
      "name": "Wireless Headphones Pro",
      "description": "Noise-cancelling over-ear headphones",
      "price": 149.99,
      "stockQuantity": 50,
      "category": "Electronics",
      "sku": "WHP-001",
      "imageUrl": "https://example.com/images/whp-001.jpg",
      "status": "ACTIVE",
      "createdAt": "2025-05-01T10:00:00",
      "updatedAt": "2025-05-01T10:00:00"
    }
  ],
  "totalElements": 1,
  "totalPages": 1,
  "size": 20,
  "number": 0
}
```

---

#### `GET /api/v1/products/{id}` _(Public)_

Get a single product by ID.

**Response `200 OK`:** Product object.
**Response `404`:** Product not found.

---

#### `GET /api/v1/products/category/{category}` _(Public)_

Filter products by category with pagination.

**Path Parameter:** `category` — e.g., `Electronics`, `Clothing`, `Books`

**Query Parameters:** `page`, `size` (same as list endpoint)

---

#### `GET /api/v1/products/search` _(Public)_

Full-text search across product name, description, and category.

**Query Parameters:**

| Parameter | Type   | Required | Description          |
|-----------|--------|----------|----------------------|
| query     | string | Yes      | Search term          |
| page      | integer| No       | Default: 0           |
| size      | integer| No       | Default: 20          |

**Example:** `GET /api/v1/products/search?query=wireless&page=0&size=10`

---

#### `POST /api/v1/products` _(Admin / Seller)_

Create a new product.

**Headers:** `Authorization: Bearer <token>`

**Request Body:**

```json
{
  "name": "Wireless Headphones Pro",
  "description": "Active noise cancellation, 30hr battery life",
  "price": 149.99,
  "stockQuantity": 100,
  "category": "Electronics",
  "sku": "WHP-001",
  "imageUrl": "https://example.com/images/whp-001.jpg"
}
```

| Field         | Type    | Required | Constraints                    |
|---------------|---------|----------|--------------------------------|
| name          | string  | Yes      | 2–255 characters               |
| description   | string  | No       | Free text                      |
| price         | decimal | Yes      | Greater than 0                 |
| stockQuantity | integer | Yes      | 0 or greater                   |
| category      | string  | Yes      | Non-empty string               |
| sku           | string  | No       | Must be unique if provided     |
| imageUrl      | string  | No       | URL string                     |

**Response `201 Created`:** Created product object.

| Status | Meaning                         |
|--------|---------------------------------|
| 201    | Product created                 |
| 400    | Validation error                |
| 403    | Not ADMIN or SELLER             |
| 409    | SKU already exists              |

---

#### `PUT /api/v1/products/{id}` _(Admin / Seller)_

Update an existing product. All fields are optional — only supplied fields are updated.

**Request Body:** Any subset of `CreateProductRequest` fields plus `status` (`ACTIVE`, `INACTIVE`, `OUT_OF_STOCK`).

**Response `200 OK`:** Updated product object.

---

#### `DELETE /api/v1/products/{id}` _(Admin only)_

Soft-delete a product (sets `status = INACTIVE`).

**Response `204 No Content`**

---

#### `PATCH /api/v1/products/{id}/stock` _(Admin / Seller)_

Adjust stock quantity by a delta value (positive to add, negative to deduct).

**Query Parameters:**

| Parameter | Type    | Required | Description                          |
|-----------|---------|----------|--------------------------------------|
| quantity  | integer | Yes      | Delta: `+10` adds, `-5` deducts      |

**Example:** `PATCH /api/v1/products/1/stock?quantity=-5`

**Response `200 OK`:** Updated product with new stock quantity.

| Status | Meaning                      |
|--------|------------------------------|
| 400    | Would result in negative stock |
| 403    | Not ADMIN or SELLER          |

---

### Order Endpoints

Base path: `/api/v1/orders` — **Authentication required**

---

#### `POST /api/v1/orders`

Place a new order. This endpoint orchestrates:
1. Fetches product details from Product Service
2. Validates stock availability
3. Deducts stock from Product Service
4. Initiates payment via Payment Service
5. Saves order and returns confirmation

**Request Body:**

```json
{
  "items": [
    {
      "productId": 1,
      "quantity": 2
    },
    {
      "productId": 3,
      "quantity": 1
    }
  ],
  "shippingAddress": "123 Main Street, Nairobi, Kenya"
}
```

| Field           | Type    | Required | Constraints              |
|-----------------|---------|----------|--------------------------|
| items           | array   | Yes      | At least 1 item          |
| items[].productId | integer | Yes  | Must be an existing product ID |
| items[].quantity  | integer | Yes  | Must be positive          |
| shippingAddress | string  | Yes      | Non-empty string         |

**Response `201 Created`:**

```json
{
  "id": 1,
  "orderNumber": "ORD-20250515143022-A3F9B2",
  "userId": 1,
  "status": "CONFIRMED",
  "totalAmount": 449.97,
  "shippingAddress": "123 Main Street, Nairobi, Kenya",
  "paymentId": "PAY-A1B2C3D4E5F6",
  "items": [
    {
      "id": 1,
      "productId": 1,
      "productName": "Wireless Headphones Pro",
      "unitPrice": 149.99,
      "quantity": 2,
      "subtotal": 299.98
    },
    {
      "id": 2,
      "productId": 3,
      "productName": "USB-C Hub 7-in-1",
      "unitPrice": 49.99,
      "quantity": 3,
      "subtotal": 149.97
    }
  ],
  "createdAt": "2025-05-15T14:30:22",
  "updatedAt": "2025-05-15T14:30:23"
}
```

| Status | Meaning                          |
|--------|----------------------------------|
| 201    | Order placed and payment initiated |
| 400    | Product unavailable or insufficient stock |
| 503    | Product or Payment service unavailable |

---

#### `GET /api/v1/orders`

Get orders for the authenticated user. Admins see all orders.

**Query Parameters:** `page` (default: 0), `size` (default: 10)

**Response `200 OK`:** Paginated list of order objects.

---

#### `GET /api/v1/orders/{id}`

Get a specific order by database ID. Customers can only view their own orders.

**Response `200 OK`:** Order object.
**Response `404`:** Order not found or does not belong to user.

---

#### `GET /api/v1/orders/number/{orderNumber}`

Get an order by its human-readable order number (e.g., `ORD-20250515143022-A3F9B2`).

**Response `200 OK`:** Order object.

---

#### `POST /api/v1/orders/{id}/cancel`

Cancel a pending or confirmed order. Stock is automatically restored. Cannot cancel `SHIPPED` or `DELIVERED` orders.

**Response `200 OK`:** Updated order with `status: "CANCELLED"`.

| Status | Meaning                                   |
|--------|-------------------------------------------|
| 200    | Order cancelled, stock restored           |
| 404    | Order not found                           |
| 409    | Cannot cancel order in current status     |

---

#### `PATCH /api/v1/orders/{id}/status` _(Admin only)_

Manually update an order's status (for fulfilment workflows).

**Query Parameters:**

| Parameter | Type   | Required | Valid Values                                              |
|-----------|--------|----------|-----------------------------------------------------------|
| status    | string | Yes      | `PENDING`, `CONFIRMED`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `CANCELLED`, `REFUNDED` |

**Example:** `PATCH /api/v1/orders/5/status?status=SHIPPED`

**Response `200 OK`:** Updated order.

---

### Payment Endpoints

Base path: `/api/v1/payments` — **Authentication required**

---

#### `POST /api/v1/payments`

Initiate a payment for an order. This is normally called internally by the Order Service, but can also be called directly.

**Request Body:**

```json
{
  "orderNumber": "ORD-20250515143022-A3F9B2",
  "amount": 449.97,
  "currency": "USD",
  "method": "CARD"
}
```

| Field       | Type    | Required | Valid Values                                  |
|-------------|---------|----------|-----------------------------------------------|
| orderNumber | string  | Yes      | Valid order number                            |
| amount      | decimal | Yes      | Greater than 0.01                             |
| currency    | string  | Yes      | ISO 4217 code (e.g., `USD`, `EUR`, `KES`)    |
| method      | string  | No       | `CARD`, `BANK_TRANSFER`, `WALLET`, `CASH_ON_DELIVERY` |

**Response `201 Created`:**

```json
{
  "id": 1,
  "paymentId": "PAY-A1B2C3D4E5F6",
  "orderNumber": "ORD-20250515143022-A3F9B2",
  "userId": 1,
  "amount": 449.97,
  "currency": "USD",
  "status": "COMPLETED",
  "method": "CARD",
  "transactionReference": "TXN-9F8E7D6C5B4A",
  "failureReason": null,
  "createdAt": "2025-05-15T14:30:22",
  "processedAt": "2025-05-15T14:30:22"
}
```

Payment statuses: `PENDING` → `PROCESSING` → `COMPLETED` or `FAILED`

| Status | Meaning                              |
|--------|--------------------------------------|
| 201    | Payment processed                    |
| 400    | Validation error                     |
| 409    | Payment already completed for order  |
| 429    | Rate limit exceeded (10 req/sec)     |

---

#### `GET /api/v1/payments/{paymentId}`

Get a payment by its payment ID (e.g., `PAY-A1B2C3D4E5F6`). Customers can only view their own payments.

**Response `200 OK`:** Payment object.

---

#### `GET /api/v1/payments/order/{orderNumber}`

Look up the payment for a specific order number.

**Response `200 OK`:** Payment object.

---

#### `GET /api/v1/payments/my`

Get the authenticated user's payment history.

**Query Parameters:** `page` (default: 0), `size` (default: 10)

**Response `200 OK`:** Paginated list of payment objects.

---

#### `GET /api/v1/payments` _(Admin only)_

Get all payments across all users.

**Query Parameters:** `page` (default: 0), `size` (default: 20)

**Response `200 OK`:** Paginated list of payment objects.

---

#### `POST /api/v1/payments/{paymentId}/refund`

Refund a completed payment. Only `COMPLETED` payments can be refunded.

**Response `200 OK`:** Updated payment with `status: "REFUNDED"`.

| Status | Meaning                             |
|--------|-------------------------------------|
| 200    | Refund processed                    |
| 404    | Payment not found                   |
| 409    | Payment is not in COMPLETED status  |

---

## Authentication Flow

```
1. Client calls POST /api/v1/auth/register or /api/v1/auth/login
2. User Service validates credentials, generates a signed JWT
3. JWT payload contains: { sub: userId, email, role, iat, exp }
4. Client stores token and includes it in subsequent requests:
   Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
5. API Gateway intercepts every request:
   - Public paths (login, register) → forwarded directly
   - Protected paths → JWT extracted and validated
   - On success → X-User-Id, X-User-Email, X-User-Role headers added
   - On failure → 401 Unauthorized returned immediately
6. Downstream services read X-User-* headers — never re-validate token
```

---

## Inter-Service Communication

Order Service is the only service that calls other services. It uses `RestTemplate` with `@LoadBalanced` (backed by Eureka) for client-side load balancing:

```
Order Service
├── → ProductClient  →  Product Service  (GET /api/v1/products/{id})
│                                        (PATCH /api/v1/products/{id}/stock)
└── → PaymentClient  →  Payment Service  (POST /api/v1/payments)
```

Service URLs use logical names (`http://product-service`) which Eureka resolves to actual IP addresses at runtime. This means services can be moved, scaled, or replaced without any configuration change.

---

## Resilience Patterns

### Circuit Breaker (Order → Product / Payment)

Configured with Resilience4j. If Product Service or Payment Service fails repeatedly, the circuit opens and calls are short-circuited with a meaningful fallback error — preventing cascading failures.

```yaml
resilience4j:
  circuitbreaker:
    instances:
      product-service:
        sliding-window-size: 10          # Track last 10 calls
        failure-rate-threshold: 50       # Open if 50%+ fail
        wait-duration-in-open-state: 10000  # Stay open 10 seconds
        permitted-number-of-calls-in-half-open-state: 3
```

Circuit states: `CLOSED` (normal) → `OPEN` (failing, short-circuit) → `HALF_OPEN` (testing recovery) → `CLOSED`

### Retry

Failed calls to Product and Payment services are automatically retried up to 3 times with a 1-second delay before the circuit breaker considers them a failure.

```yaml
resilience4j:
  retry:
    instances:
      product-service:
        max-attempts: 3
        wait-duration: 1000
```

### Rate Limiter (Payment Service)

Payment initiation is rate-limited to 10 requests per second per instance to prevent abuse and protect the payment gateway.

```yaml
resilience4j:
  ratelimiter:
    instances:
      payment-initiate:
        limit-for-period: 10
        limit-refresh-period: 1s
        timeout-duration: 3s
```

---

## Database Schema

### users_db (MySQL)

```sql
CREATE TABLE users (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    first_name   VARCHAR(50)  NOT NULL,
    last_name    VARCHAR(50)  NOT NULL,
    email        VARCHAR(255) NOT NULL UNIQUE,
    password     VARCHAR(255) NOT NULL,
    role         ENUM('CUSTOMER','ADMIN','SELLER') NOT NULL DEFAULT 'CUSTOMER',
    enabled      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at   DATETIME NOT NULL,
    updated_at   DATETIME NOT NULL
);
```

### products_db (PostgreSQL)

```sql
CREATE TABLE products (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(255) NOT NULL,
    description    TEXT,
    price          NUMERIC(10,2) NOT NULL,
    stock_quantity INTEGER NOT NULL,
    category       VARCHAR(255) NOT NULL,
    sku            VARCHAR(255) UNIQUE,
    image_url      VARCHAR(512),
    status         VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at     TIMESTAMP NOT NULL,
    updated_at     TIMESTAMP NOT NULL
);
```

### orders_db (PostgreSQL)

```sql
CREATE TABLE orders (
    id               BIGSERIAL PRIMARY KEY,
    order_number     VARCHAR(50) NOT NULL UNIQUE,
    user_id          BIGINT NOT NULL,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    total_amount     NUMERIC(10,2) NOT NULL,
    shipping_address TEXT,
    payment_id       VARCHAR(50),
    created_at       TIMESTAMP NOT NULL,
    updated_at       TIMESTAMP NOT NULL
);

CREATE TABLE order_items (
    id           BIGSERIAL PRIMARY KEY,
    order_id     BIGINT NOT NULL REFERENCES orders(id),
    product_id   BIGINT NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    unit_price   NUMERIC(10,2) NOT NULL,
    quantity     INTEGER NOT NULL,
    subtotal     NUMERIC(10,2) NOT NULL
);
```

### payments_db (MySQL)

```sql
CREATE TABLE payments (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_id            VARCHAR(50) NOT NULL UNIQUE,
    order_number          VARCHAR(50) NOT NULL,
    user_id               BIGINT NOT NULL,
    amount                DECIMAL(10,2) NOT NULL,
    currency              CHAR(3) NOT NULL DEFAULT 'USD',
    status                ENUM('PENDING','PROCESSING','COMPLETED','FAILED','REFUNDED','CANCELLED') NOT NULL,
    method                ENUM('CARD','BANK_TRANSFER','WALLET','CASH_ON_DELIVERY') NOT NULL,
    transaction_reference VARCHAR(50),
    failure_reason        VARCHAR(255),
    created_at            DATETIME NOT NULL,
    updated_at            DATETIME NOT NULL,
    processed_at          DATETIME
);
```

All tables are auto-created by Hibernate on first startup (`spring.jpa.hibernate.ddl-auto: update`).

---

## Environment Variables

| Variable                              | Default                          | Description                          |
|---------------------------------------|----------------------------------|--------------------------------------|
| `APP_JWT_SECRET`                      | (hardcoded dev secret)           | JWT signing key — **change in prod** |
| `SPRING_DATASOURCE_URL`               | localhost connection strings     | Database JDBC URL                    |
| `SPRING_DATASOURCE_USERNAME`          | root / postgres                  | DB username                          |
| `SPRING_DATASOURCE_PASSWORD`          | root / postgres                  | DB password                          |
| `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE`| http://admin:admin123@localhost:8761/eureka/ | Eureka server address |
| `SPRING_CONFIG_IMPORT`                | optional:configserver:http://localhost:8888 | Config server URL     |
| `SERVICES_PRODUCT-SERVICE_URL`        | http://product-service           | Product service base URL (order-service) |
| `SERVICES_PAYMENT-SERVICE_URL`        | http://payment-service           | Payment service base URL (order-service) |

---

## Troubleshooting

### Services fail to register with Eureka

Eureka takes up to 30 seconds to propagate registrations. Wait and check `http://localhost:8761`.

If services still don't appear, verify the Eureka URL in each service's `application.yml` matches the actual Eureka host/port.

### `Connection refused` on startup

Ensure databases are fully started before services. With Docker Compose, health checks enforce this. When running locally, wait for `mysqladmin ping` or `pg_isready` to succeed before launching services.

### Order service returns 503

The Order Service depends on Product Service and Payment Service. If either is down, the circuit breaker opens and returns 503. Check:

```bash
# Circuit breaker status
curl http://localhost:8083/actuator/health | jq .components.circuitBreakers
```

### Config Server not serving configs

Config Server must start after Eureka but before other services. If a service fails to fetch config, it uses its local `application.yml` as fallback (because of `optional:` prefix in `spring.config.import`).

### JWT token rejected at gateway

Ensure the `app.jwt.secret` value is identical across API Gateway and User Service. Tokens signed with one key cannot be verified with another.

### `Table 'xyz' doesn't exist`

Hibernate auto-creates tables on first startup. If you see this error, the application likely connected to the database before the schema was created. Restart the affected service — the table will be created on the second attempt.

---

## Contributing

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/your-feature-name`
3. Commit your changes: `git commit -m "feat: add your feature"`
4. Push to branch: `git push origin feature/your-feature-name`
5. Open a Pull Request

---

## License

This project is licensed under the MIT License.

---

## Health & Monitoring

Each service exposes Spring Boot Actuator endpoints:

| Endpoint | Description |
|---|---|
| `GET /actuator/health` | Service health + circuit breaker state |
| `GET /actuator/info` | Build and version info |
| `GET /actuator/metrics` | Micrometer metrics |
| `GET /actuator/circuitbreakers` | Resilience4j CB state (order-service only) |

Access these directly on the service port or through the gateway at `/api/v1/<service>/actuator/health`.

> For production observability, integrate with Prometheus + Grafana or send traces to Zipkin via Spring Cloud Sleuth.
