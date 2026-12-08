# Enterprise Software Development Mini Project

Academic ERP, use case 6.1 (Student Fee Payment), MT2026012.

## Run

1. Create the database and run the scripts:

```powershell
mysql -uroot -proot -e "CREATE DATABASE IF NOT EXISTS cse513b_project CHARACTER SET utf8mb4;"
Get-Content docs/database/create_001_tables.sql -Raw | mysql -uroot -proot cse513b_project
Get-Content docs/database/alter_001_constraints.sql -Raw | mysql -uroot -proot cse513b_project
Get-Content docs/database/insert_001_seed.sql -Raw | mysql -uroot -proot cse513b_project
```

2. Set the Google OAuth client id and the first admin email, then start the backend:

```powershell
$env:GOOGLE_CLIENT_ID="your-client-id.apps.googleusercontent.com"
$env:ADMIN_EMAIL="your-admin-google-account@gmail.com"
mvn spring-boot:run
```

3. In `src/web`, add `VITE_GOOGLE_CLIENT_ID` with the same client id to `.env.local`, then start the frontend:

```powershell
npm install
npm run dev
```

Backend: `http://localhost:8080`
Frontend: `http://localhost:5173`

For a single server, run `npm run build` in `src/web` and open `http://localhost:8080`.

## Report

![Page 1](report/pages/page-01.png)
![Page 2](report/pages/page-02.png)
![Page 3](report/pages/page-03.png)
![Page 4](report/pages/page-04.png)
![Page 5](report/pages/page-05.png)
![Page 6](report/pages/page-06.png)
![Page 7](report/pages/page-07.png)
![Page 8](report/pages/page-08.png)
![Page 9](report/pages/page-09.png)
![Page 10](report/pages/page-10.png)
![Page 11](report/pages/page-11.png)
