# INVENTRA — Microservices Inventory & Sales Management System

INVENTRA is a Spring Cloud microservices platform featuring centralized service discovery, API Gateway routing, global CORS, and JWT authentication.

## Architecture & Modules

| Module | Service ID | Port | Description |
| :--- | :--- | :--- | :--- |
| `discovery-server` | `discovery-server` | `8761` | Netflix Eureka Service Registry |
| `gateway-service` | `gateway-service` | `8080` | Spring Cloud API Gateway (WebFlux + CORS + JWT Filter) |
| `services/auth-user-service` | `AUTH-USER-SERVICE` | — | Authentication, JWT issuance & employee management |
| `services/inventory-service` | `INVENTORY-SERVICE` | — | Product & stock management |
| `services/sales-service` | `SALES-SERVICE` | — | POS & sales transactions |
| `services/procurement-analytics-service` | `PROCUREMENT-ANALYTICS-SERVICE` | — | Procurement & analytics |
| `frontend` | — | `5500` | Web client (Live Server) |

## API Gateway Routes (`http://localhost:8080`)

| Route ID | Target Service | Path Predicates | Auth Required |
| :--- | :--- | :--- | :--- |
| `auth-route` | `lb://AUTH-USER-SERVICE` | `/api/auth/**`, `/api/employees/**` | Public for `/api/auth/login` & `/api/auth/register`; JWT for others |
| `inventory-route` | `lb://INVENTORY-SERVICE` | `/api/inventory/**` | JWT (`Authorization: Bearer <token>`) |
| `sales-route` | `lb://SALES-SERVICE` | `/api/sales/**` | JWT (`Authorization: Bearer <token>`) |
| `procurement-route` | `lb://PROCUREMENT-ANALYTICS-SERVICE` | `/api/procurement/**` | JWT (`Authorization: Bearer <token>`) |

## Prerequisites

- **Java 17** (or compatible JDK with Java 17 target)
- **Maven** (or the included `./mvnw` wrapper)
- **MySQL** (for backend services)

## Running Locally

1. **Start the Eureka Discovery Server first:**
   ```bash
   cd discovery-server
   ./mvnw spring-boot:run
- Spring Boot
- Spring Cloud Gateway
- React
- MySQL
- REST APIs
- Git & GitHub
- Postman

## Collaboration

All members must contribute through their assigned branches, GitHub Issues and Pull Requests.

Discord is used for team communication and discussions.

## Project Status

Initial project setup.
