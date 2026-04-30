# Running The Project

This project has two parts:

- Spring Boot backend
- React frontend

## Prerequisites

- Java 21
- Node.js with npm
- SQL Server running locally

## 1. Create the Database

Run the SQL script:

```sql
database/drdb-schema.sql
```

This creates the `DRDB` database and all required tables.

## 2. Configure Local Database Access

Each collaborator should create a local `db.properties` file in the project root.

Start from:

```text
db.properties.example
```

Required fields:

```properties
spring.datasource.url=jdbc:sqlserver://localhost:1433;databaseName=DRDB;trustServerCertificate=true
spring.datasource.username=sa
spring.datasource.password=YourPasswordHere
```

`db.properties` is gitignored, so everyone can keep their own credentials.

## 3. Configure Backend Port If 8080 Is Busy

By default, the backend uses port `8080`.

If that port is already in use, create a local `local.properties` file in the project root from:

```text
local.properties.example
```

Example:

```properties
server.port=8081
```

`local.properties` is also gitignored.

## 4. Configure Email Delivery

The default `local.properties.example` points mail delivery to a local SMTP capture server, not to a real mailbox.

### Option A: Local dev inbox

Before creating users, start the local SMTP capture service in a separate terminal:

```powershell
cd tools/dev-mail
npm install
npm start
```

That starts:

- SMTP listener: `localhost:1025`
- Inbox UI: `http://localhost:1080`

The default `local.properties` example is already configured to use that SMTP server.

### Option B: Direct delivery to Gmail

If you want newly created users to receive their temporary password in their real Gmail inbox, set `local.properties` to use Gmail SMTP with an app password:

```properties
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your-account@gmail.com
spring.mail.password=your-16-char-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
app.mail.from=${spring.mail.username}
```

Do not keep `app.mail.from=no-reply@drdb.local` when using Gmail SMTP.

## 5. Run The Backend

From the project root:

```powershell
.\mvnw.cmd spring-boot:run
```

Or run the main class:

```text
com.disasterresponse.DisasterResponseApplication
```

After startup, the backend will be available at:

- `http://localhost:8080` by default
- or whatever port you set in `local.properties`

## 6. Run The React App

Open a second terminal and go to the frontend folder:

```powershell
cd frontend
```

Install packages:

```powershell
npm install
```

Start the React development server:

```powershell
npm start
```

The React app will open at:

```text
http://localhost:3000
```

## 7. If Backend Is Not On Port 8080

React normally proxies API requests to `http://localhost:8080`.

If your backend runs on another port, create:

```text
frontend/.env.local
```

Start from:

```text
frontend/.env.local.example
```

Example:

```properties
REACT_APP_API_BASE_URL=http://localhost:8081/api
```

Then restart the React dev server.

## 8. First Login

The backend bootstraps an admin account on first run using values from:

```properties
app.bootstrap.admin.username=admin
app.bootstrap.admin.password=Admin@12345
```

These are currently defined in:

```text
backend/src/main/resources/application.properties
```

If the `Users` table is empty, that account is created automatically when the backend starts.

## Quick Start

Backend:

```powershell
.\mvnw.cmd spring-boot:run
```

Frontend:

```powershell
cd frontend
npm install
npm start
```
