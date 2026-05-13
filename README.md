# 💳 Payment Gateway System

A production-grade, end-to-end **Payment Gateway System** built with **Spring Boot 3**, featuring JWT authentication, wallet management, payment processing, peer transfers, refunds, and an admin dashboard — all documented via Swagger UI.

---

## 🧱 Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.2 |
| Security | Spring Security + JWT (JJWT) |
| Database | H2 (dev) / MySQL (prod) |
| ORM | Spring Data JPA / Hibernate |
| API Docs | SpringDoc OpenAPI 3 (Swagger UI) |
| Build | Maven |
| Testing | JUnit 5, MockMvc |

---

## ✨ Features

- 🔐 **JWT Authentication** — Register, Login, Refresh Token
- 💼 **Wallet Management** — Auto-created wallet per user with balance tracking
- 💳 **Payment Methods** — Credit/Debit cards, Bank transfer, UPI, Wallet
- 💸 **Payment Processing** — Real-time payment with gateway simulation (95% success rate)
- 🔄 **Peer Transfers** — Send money to other users by username or email
- 📥 **Wallet Top-Up** — Load balance via saved payment methods
- ↩️ **Refunds** — Full or partial refunds on completed transactions
- 📊 **Transaction History** — Paginated history with filtering
- 🛡️ **Admin Panel** — Dashboard metrics, user management, all transactions
- ⏰ **Scheduled Jobs** — Auto-expire stale transactions
- 🔒 **Security** — Optimistic locking, card masking, fee calculation, input validation

---

## 🚀 Getting Started

### Prerequisites
- Java 17+
- Maven 3.8+
- (Optional) MySQL 8+ for production

### 1. Clone the repository
```bash
git clone https://github.com/YOUR_USERNAME/payment-gateway.git
cd payment-gateway
```

### 2. Configure the application
```bash
cp application.properties.example src/main/resources/application.properties
# Edit application.properties if needed (H2 in-memory works out-of-the-box)
```

### 3. Run the application
```bash
mvn spring-boot:run
```

### 4. Access the API
| Resource | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| H2 Console | http://localhost:8080/h2-console |
| API Docs | http://localhost:8080/api-docs |

---

## 🔑 Default Credentials (seeded on startup)

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `Admin@1234` |
| User | `demo_user` | `Demo@1234` |

---

## 📡 API Endpoints

### Authentication
```
POST /api/v1/auth/register      Register new user
POST /api/v1/auth/login         Login → returns JWT tokens
POST /api/v1/auth/refresh       Refresh access token
```

### Wallet
```
GET  /api/v1/wallet/balance                     Get wallet balance
GET  /api/v1/wallet/payment-methods             List payment methods
POST /api/v1/wallet/payment-methods             Add payment method
PATCH /api/v1/wallet/payment-methods/{id}/set-default   Set default
DELETE /api/v1/wallet/payment-methods/{id}      Remove payment method
```

### Payments
```
POST /api/v1/payments/pay           Process a payment
POST /api/v1/payments/topup         Top-up wallet
POST /api/v1/payments/transfer      Transfer to another user
POST /api/v1/payments/refund        Refund a transaction
GET  /api/v1/payments/history       Transaction history (paginated)
GET  /api/v1/payments/history/{ref} Transaction detail
```

### Admin (ROLE_ADMIN only)
```
GET  /api/v1/admin/dashboard                        Platform metrics
GET  /api/v1/admin/users                            All users
GET  /api/v1/admin/users/{id}/transactions          User's transactions
PATCH /api/v1/admin/users/{id}/toggle-active        Activate / Deactivate user
```

---

## 🔐 How to Authenticate (Swagger)

1. Open **Swagger UI** → `http://localhost:8080/swagger-ui.html`
2. Call `POST /api/v1/auth/login` with credentials
3. Copy the `accessToken` from the response
4. Click **Authorize** 🔓 at the top of Swagger → paste `<token>` (no "Bearer" prefix)
5. All secured endpoints are now accessible

---

## 🗃️ Production Setup (MySQL)

1. Create database:
```sql
CREATE DATABASE payment_gateway_db;
```

2. Set environment variables or edit `application-mysql.properties`:
```bash
export DB_USERNAME=your_db_user
export DB_PASSWORD=your_db_password
export JWT_SECRET=your_256_bit_secret_key
```

3. Run with MySQL profile:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

---

## 🧪 Running Tests

```bash
mvn test
```

---

## 📁 Project Structure

```
src/main/java/com/paymentgateway/
├── config/             SecurityConfig, OpenApiConfig, DataInitializer
├── controller/         AuthController, PaymentController, WalletController, AdminController
├── dto/                AuthDto, PaymentDto, WalletDto, ApiResponse
├── exception/          GlobalExceptionHandler, PaymentGatewayException
├── model/              User, Transaction, PaymentMethod, Wallet
├── repository/         JPA Repositories with custom queries
├── security/           JwtTokenProvider, JwtAuthenticationFilter
├── service/            AuthService, PaymentService, WalletService, UserDetailsServiceImpl
└── util/               PaymentUtils (masking, fee calc, ref generation)
```

---

## 📜 License

MIT — free to use, modify and distribute.

---

> Built as a showcase of enterprise-grade Spring Boot development practices.
