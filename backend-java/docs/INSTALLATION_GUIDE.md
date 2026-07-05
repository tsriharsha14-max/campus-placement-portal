# Installation Guide

## Prerequisites
- Java **17+**
- Maven **3.9+**
- MySQL **8.0+**
- Node.js **18+** + `yarn` or `npm`

---

## 1. Backend (Spring Boot)

```bash
git clone <this repo>
cd backend-java

# (Option A) create DB manually
mysql -uroot -p -e "CREATE DATABASE campus_placement CHARACTER SET utf8mb4;"

# (Option B) let the JDBC URL auto-create it (default in application.properties)

# Update credentials in src/main/resources/application.properties:
#   spring.datasource.username=root
#   spring.datasource.password=YOUR_PW

# Build & run
mvn spring-boot:run
# or
mvn clean package && java -jar target/campus-placement-portal.jar
```

Backend listens on `http://localhost:8080`.

Verify:
```bash
curl http://localhost:8080/api/health
# {"ok":true,"service":"campus-placement-portal"}
```

### Environment overrides
Any property can be overridden via environment variables (Spring convention). Examples:
```
SPRING_DATASOURCE_URL=jdbc:mysql://db:3306/campus_placement
SPRING_DATASOURCE_USERNAME=root
SPRING_DATASOURCE_PASSWORD=secret
APP_JWT_SECRET=<32-char-min-random-string>
APP_CORS_ALLOWED_ORIGINS=http://localhost:3000,https://myportal.edu
```

---

## 2. Frontend (React)

```bash
cd frontend
echo "REACT_APP_BACKEND_URL=http://localhost:8080" > .env

yarn install    # or npm install
yarn start      # opens http://localhost:3000
```

Sign in with the seeded admin (`admin@campus.edu` / `Admin@123`), or click **Register** to create a student.

---

## 3. Build for Production

Backend:
```bash
cd backend-java && mvn -B clean package -DskipTests
# ► target/campus-placement-portal.jar   (runnable Spring Boot fat-jar)
```

Frontend:
```bash
cd frontend && yarn build
# ► build/  (deploy behind Nginx / any static host)
```

Point the built frontend at your deployed Spring Boot backend by setting `REACT_APP_BACKEND_URL` at build time.

---

## 4. Troubleshooting

- **`Communications link failure`** — check MySQL is running, credentials correct, port 3306 open.
- **`Access denied for user`** — verify user/pw and that user has privileges on `campus_placement`.
- **`JWT signature does not match`** — `app.jwt.secret` was changed while old tokens are cached; sign in again.
- **CORS error** in the browser — add your frontend origin to `app.cors.allowed-origins`.
- **`Table 'campus_placement.users' doesn't exist`** — first boot didn’t create schema. Ensure `spring.jpa.hibernate.ddl-auto=update` and DB user has DDL rights.
