# 🛡️ StudGuard — Student Grievance Management System

A full-stack web application for managing student complaints across multiple colleges. Built with **Spring Boot** (backend) and **Angular** (frontend).

---

## 📁 Project Structure

```
studguard-project/
├── studguard-backend/      # Spring Boot REST API
├── studguard-frontend/     # Angular SPA
└── database/               # SQL schema
```

---

## ⚙️ Tech Stack

| Layer     | Technology                        |
|-----------|-----------------------------------|
| Frontend  | Angular 16, TypeScript, CSS       |
| Backend   | Spring Boot 3, Java 17, JWT Auth  |
| Database  | MySQL 8                           |
| Security  | Spring Security + JWT             |

---

## 🚀 Getting Started

### Prerequisites
- Java 17+
- Node.js 18+ and npm
- MySQL 8+
- Maven 3.8+

---

### 1. Database Setup

```sql
CREATE DATABASE studguard;
```

Then run the schema:
```bash
mysql -u root -p studguard < database/schema.sql
```

---

### 2. Backend Setup

```bash
cd studguard-backend
```

Copy the example config and fill in your credentials:
```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

Edit `application.properties` with your DB credentials and JWT secret, then run:
```bash
mvn spring-boot:run
```

Backend runs at: `http://localhost:9192`

---

### 3. Frontend Setup

```bash
cd studguard-frontend
npm install
ng serve
```

Frontend runs at: `http://localhost:4200`

---

## 👥 Roles

| Role          | Description                                      |
|---------------|--------------------------------------------------|
| Student       | Submit and track complaints                      |
| Faculty       | View assigned complaints, update status          |
| College Admin | Manage all complaints, assign to faculty         |
| Super Admin   | Full platform access, manage colleges and tokens |

---

## 🔐 Authentication

JWT-based authentication. Tokens are issued on login and must be included in the `Authorization: Bearer <token>` header for protected endpoints.

Faculty and Admin accounts require an access token provided by a Super Admin during registration.

---

## 📡 API Base URL

```
http://localhost:9192/api
```

Key endpoints:
- `POST /api/auth/register` — Register a new user
- `POST /api/auth/login` — Login and receive JWT
- `GET /api/complaints` — List complaints (role-filtered)
- `POST /api/complaints` — Submit a new complaint
- `GET /api/notifications` — Get user notifications

---

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/your-feature`
3. Commit your changes: `git commit -m "Add your feature"`
4. Push and open a Pull Request

---

## 📄 License

MIT License
