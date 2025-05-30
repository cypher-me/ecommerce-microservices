# Changelog

## [1.0.0] - 2025-05-30

### Added
- Eureka Server for service discovery
- Config Server with per-service native configuration
- API Gateway with JWT auth filter, CORS, and security headers
- User Service: registration, login, JWT issuance, profile management
- Product Service: catalog CRUD, search, stock management, pagination
- Order Service: checkout orchestration with stock reservation and payment initiation
- Payment Service: payment processing, refunds, rate limiting
- Resilience4j Circuit Breaker + Retry on order → product/payment calls
- Rate limiter on payment initiation (10 req/s)
- Docker Compose with health-check-ordered startup
- Multi-stage Dockerfiles for all services
- Comprehensive REST API documentation

### Architecture
- REST communication between services via load-balanced RestTemplate
- JWT forwarded as X-User-Id / X-User-Email / X-User-Role headers downstream
- Each service owns its own database (MySQL or PostgreSQL)
- Centralised configuration served by Config Server
