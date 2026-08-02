# Enterprise Auth

A secure enterprise-grade authentication and authorization system built with **Spring Boot** and **Spring Security**, featuring JWT authentication, refresh token rotation, and role-based access control.

## Features

- JWT Authentication
- Refresh Token Rotation
- Refresh Token Family Invalidation
- Role-Based Access Control (RBAC)
- BCrypt Password Hashing
- SHA-256 Refresh Token Storage
- Input Validation
- Spring Security 6
- H2 Database

## Tech Stack

- Java 17+
- Spring Boot 3
- Spring Security 6
- Maven
- H2 Database
- JWT

## Getting Started

```bash
git clone https://github.com/ermi21ad/enterprise-auth.git
cd enterprise-auth
mvn clean install
mvn spring-boot:run
```

Application runs at:

```text
http://localhost:8080
```

## Run Security Tests

```bash
chmod +x test_security.sh
./test_security.sh
```

## API Endpoints

| Method | Endpoint | Access |
|--------|----------|--------|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |
| POST | `/api/auth/refresh` | Authenticated |
| GET | `/api/test/user` | ROLE_USER |
| GET | `/api/test/admin` | ROLE_ADMIN |

## Security Highlights

- Stateless JWT Authentication
- Refresh Token Rotation
- Replay Attack Detection
- Token Family Revocation
- BCrypt Password Hashing
- SHA-256 Token Storage
- RBAC with `@PreAuthorize`

## Author

**Ermias Abebe**

- GitHub: https://github.com/ermi21ad
- Email:ermiasabebezewdie@gmail.com 
