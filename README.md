# Enterprise Software Development Mini Project

Academic ERP, use case 6.1 (Student Fee Payment), MT2026012.

## Stack

Spring Boot 3.5, Spring Data JPA, Spring Security, MySQL (MariaDB), React 19 and Vite.

## Setup

1. Create the database and run the scripts:

```powershell
mysql -uroot -proot -e "CREATE DATABASE IF NOT EXISTS cse513b_project CHARACTER SET utf8mb4;"
Get-Content docs/database/create_001_tables.sql -Raw | mysql -uroot -proot cse513b_project
Get-Content docs/database/alter_001_constraints.sql -Raw | mysql -uroot -proot cse513b_project
Get-Content docs/database/insert_001_seed.sql -Raw | mysql -uroot -proot cse513b_project
```

2. Create a Google OAuth web client, then set the client id on both sides:

- `src/web/.env.local` with `VITE_GOOGLE_CLIENT_ID=...`
- `GOOGLE_CLIENT_ID` in the shell before starting the backend
- `ADMIN_EMAIL` in the shell, used once to seed the first admin account

3. Run the backend and the frontend:

```powershell
mvn spring-boot:run
```

```powershell
cd src/web
npm install
npm run dev
```

Backend: `http://localhost:8080`
Frontend: `http://localhost:5173`

For a single-server build, run `npm run build` in `src/web` and open `http://localhost:8080`.

## Report

- `report/report.pdf` with source in `report/report.tex`
- `report/database-design.pdf` with source in `report/database-design.tex`
- diagrams in `docs/uml`, screenshots in `docs/screenshots`

## Report pages

![Page 1](report/pages/page-01.png)
![Page 2](report/pages/page-02.png)
![Page 3](report/pages/page-03.png)
![Page 4](report/pages/page-04.png)
![Page 5](report/pages/page-05.png)
![Page 6](report/pages/page-06.png)
![Page 7](report/pages/page-07.png)
![Page 8](report/pages/page-08.png)
![Page 9](report/pages/page-09.png)
