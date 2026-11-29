# Setup

## Prerequisites

- JDK 21
- Maven 3.9+
- Node.js 20.19+
- MariaDB or MySQL running on `localhost:3306`

## 1. Database

Create the database:

```powershell
mysql -uroot -proot -e "CREATE DATABASE IF NOT EXISTS cse513b_project CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

Run the scripts in order:

```powershell
Get-Content docs/database/create_001_tables.sql -Raw | mysql -uroot -proot cse513b_project
Get-Content docs/database/alter_001_constraints.sql -Raw | mysql -uroot -proot cse513b_project
Get-Content docs/database/insert_001_seed.sql -Raw | mysql -uroot -proot cse513b_project
```

The application uses these environment variables when connecting:

- `DB_URL` - default `jdbc:mariadb://localhost:3306/cse513b_project`
- `DB_USERNAME` - default `root`
- `DB_PASSWORD` - default `root`

## 2. Google OAuth

Create a Google OAuth client of type **Web application** in Google Cloud Console.

Add these authorized JavaScript origins:

- `http://localhost:5173`
- `http://localhost:8080`

No redirect URI is needed. The frontend uses Google Identity Services and sends the ID token to the backend, which verifies the token and issues its own short-lived JWT.

Set the same client ID for both sides.

For the frontend, create `src/web/.env.local`:

```text
VITE_GOOGLE_CLIENT_ID=your-client-id.apps.googleusercontent.com
```

For the backend, set the environment variable before starting Spring Boot:

```powershell
$env:GOOGLE_CLIENT_ID="your-client-id.apps.googleusercontent.com"
$env:ADMIN_EMAIL="your-admin-google-account@gmail.com"
$env:DEMO_STUDENT_EMAIL="your-student-google-account@gmail.com"
```

The two Google accounts must be different. The admin account is matched by `ADMIN_EMAIL`. A normal user is matched against the email stored in the `students` table.

## 3. Run locally

Terminal 1, backend:

```powershell
mvn spring-boot:run
```

Terminal 2, frontend:

```powershell
cd src/web
npm install
npm run dev
```

Open `http://localhost:5173`.

## 4. Single-server build

The React build writes into `src/main/resources/static`:

```powershell
cd src/web
npm run build
cd ../..
mvn spring-boot:run
```

Open `http://localhost:8080`.

## 5. Test accounts

Google OAuth is the only sign-in path. There is no backdoor login in the application.

The admin account is determined by `ADMIN_EMAIL`, not by a database row. A student signs in
only if their Google email is stored in the `students` table.

For the demo these accounts are used:

| Role | Google account |
| --- | --- |
| Admin | `aradhya.chakrabarti@gmail.com` |
| Student | `searemind@gmail.com` |

Both accounts must also be listed under **Test users** on the OAuth consent screen while the
app's publishing status is **Testing**. `docs/database/insert_001_seed.sql` already contains
these student emails; alternatively the admin can create or edit students from the portal.

## 6. Tests

Backend:

```powershell
mvn test
```

Frontend:

```powershell
cd src/web
npm test
```

The backend tests cover student bill access, instalment payments, overpayment, validation, role restrictions, admin CRUD for students, bills, assignments and payments, and auth responses. The frontend tests cover the API client, Google sign-in exchange, student payments, payment errors and the admin forms.

## 7. Main API

| Method | Path | Role |
| --- | --- | --- |
| POST | `/api/auth/google` | public |
| GET | `/api/auth/me` | authenticated |
| GET | `/api/student/bills` | student |
| GET | `/api/student/payments` | student |
| POST | `/api/student/payments` | student |
| GET | `/api/admin/users` | admin |
| POST | `/api/admin/users` | admin |
| PUT | `/api/admin/users/{id}` | admin |
| DELETE | `/api/admin/users/{id}` | admin |
| GET | `/api/admin/bills` | admin |
| POST | `/api/admin/bills` | admin |
| PUT | `/api/admin/bills/{id}` | admin |
| DELETE | `/api/admin/bills/{id}` | admin |
| POST | `/api/admin/bills/{id}/assign` | admin |
| DELETE | `/api/admin/bills/{id}/assignments/{studentId}` | admin |
| GET | `/api/admin/payments` | admin |
| PUT | `/api/admin/payments/{id}` | admin |
| DELETE | `/api/admin/payments/{id}` | admin |
