<div align="center">

# 🍔 CraveDash — Microservices Food Ordering & Delivery Engine
# 🍔 CraveDash — Distributed Food Ordering & Delivery Microservices Engine

**PS034 · 24SDCS03A — SOA Programming & Microservices**  
*A distributed, Spring Cloud microservices platform for multi-restaurant food ordering, payment processing, and real-time delivery orchestration.*
**A production-style Spring Cloud microservices platform for multi-restaurant food ordering, JWT-secured role-based workflows, payment processing, and real-time delivery orchestration.**

![Java](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.3.4-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring_Cloud-2023.0.3-6DB33F?style=for-the-badge&logo=spring&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-316192?style=for-the-badge&logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![AWS](https://img.shields.io/badge/AWS-ECS%20%7C%20RDS%20%7C%20ALB-FF9900?style=for-the-badge&logo=amazonwebservices&logoColor=white)

</div>

---

## 🏗️ Architecture
## ✨ Key Engineering Highlights
- **Microservices Architecture:** 7 independently deployable Spring Boot 3.3.4 services orchestrated via **Netflix Eureka** service discovery and **Spring Cloud Gateway** (`:8080`).
- **Security & RBAC:** Stateless **JWT (`jjwt 0.11.5`)** authentication in `auth-service` enforcing 4 distinct roles: `CONSUMER`, `RESTAURANT_OWNER`, `DELIVERY_PARTNER`, and `ADMIN`.
- **Order State Machine:** End-to-end order lifecycle (`PENDING_CONFIRMATION` → `PREPARING` / `REJECTED` → `PICKED_UP` → `DELIVERED`) coordinated across `order-service`, `restaurant-service`, `payment-service`, and `delivery-timespan-service`.
- **Cloud & Container Ready:** Containerized with **Docker Compose** and provisioned for **AWS (ALB, ECS, RDS PostgreSQL)** via **Terraform** IaC.

---

## 🏗️ System Architecture

```mermaid
flowchart LR
    Client["Web / API Client"] --> GW["API Gateway (:8080)"]
    GW --> Eureka["Eureka Discovery (:8761)"]
    GW --> Auth["auth-service (JWT + RBAC)"]
    GW --> Rest["restaurant-service"]
    GW --> Order["order-service"]
    GW --> Pay["payment-service"]
    GW --> Del["delivery-timespan-service"]
```

---

## 🧩 Microservices Overview
## 🧩 Microservices & Responsibilities

| Module | Role | Responsibility |
| Service | Role | Core Responsibilities |
| :--- | :--- | :--- |
| **`eureka-server`** | Service Registry | Netflix Eureka service discovery for all backend microservices |
| **`api-gateway`** | Edge Router | Spring Cloud Gateway routing, CORS, and centralized entry point |
| **`auth-service`** | Identity & Access | User registration, login, and JWT (`jjwt 0.11.5`) role-based access (`CONSUMER`, `RESTAURANT_OWNER`, `DELIVERY_PARTNER`, `ADMIN`) |
| **`restaurant-service`** | Catalog & Menus | Restaurant listings, menu management, and availability |
| **`order-service`** | Order Lifecycle | Order creation, status transitions (`PENDING_CONFIRMATION` → `PREPARING` → `PICKED_UP` → `DELIVERED`) |
| **`payment-service`** | Transactions | Payment processing and transaction verification |
| **`delivery-timespan-service`** | Logistics | Delivery time estimation, pickup queue, and active delivery tracking |
| **`eureka-server`** | Service Registry | Dynamic service registration and discovery (`:8761`) |
| **`api-gateway`** | Edge Router | Centralized routing (`:8080`), CORS, and gateway filtering |
| **`auth-service`** | Identity & Access | Registration, login, JWT issuance, and 4-role RBAC |
| **`restaurant-service`** | Catalog & Menus | Restaurant onboarding, menu CRUD, and item availability |
| **`order-service`** | Order Orchestration | Cart checkout, order creation, and status state machine |
| **`payment-service`** | Payments | Payment validation and transaction status tracking |
| **`delivery-timespan-service`** | Logistics | Delivery ETA calculation, pickup queue, and active deliveries |

---

## 🚀 Quickstart

### 1. Build all 7 modules
### Build all 7 modules
```bash
mvn clean package -DskipTests
```

### 2. Run locally (PowerShell)
### Run locally (PowerShell)
```powershell
.\run-all.ps1
```

### 3. Run with Docker Compose
### Run with Docker Compose
```bash
docker compose up --build
```

---

## 📄 Resume-Ready Project Bullets
- **Architected a 7-service Spring Boot 3.3.4 / Spring Cloud microservices platform (CraveDash)** with Netflix Eureka service discovery, Spring Cloud API Gateway, and PostgreSQL persistence.
- **Implemented stateless JWT authentication and 4-role RBAC** (`CONSUMER`, `RESTAURANT_OWNER`, `DELIVERY_PARTNER`, `ADMIN`) to secure cross-service order, menu, payment, and delivery workflows.
- **Containerized and provisioned cloud infrastructure** using Docker Compose and Terraform (AWS ALB, ECS, RDS PostgreSQL) for reproducible local and cloud deployments.

---

## 👥 Team
- **Om Prakhar**
- **Mradul Dixit**
- **Abhinav Singh**
- **Om Prakhar** · **Mradul Dixit** · **Abhinav Singh**
