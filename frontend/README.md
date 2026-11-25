# SmartLeave frontend

SmartLeave is a React and Vite leave-management interface connected to the existing Spring Boot API.

## Run locally

1. Start the backend and its configured database.
2. From this directory, install frontend packages and start Vite:

   ```powershell
   npm install
   npm run dev
   ```

3. Open the local URL printed by Vite (by default, `http://localhost:5173`) and sign in with an account initialized by the backend.

The frontend calls `http://localhost:8080/api` by default. To use a different backend API base URL, set `VITE_API_BASE_URL` before starting Vite. For example, in PowerShell:

```powershell
$env:VITE_API_BASE_URL = "http://localhost:8080/api"
npm run dev
```

The backend must allow the frontend's origin through its existing CORS configuration. Do not put database credentials or JWT signing secrets in frontend environment variables; frontend variables are included in browser-visible code.

## Features

- Employee registration (always creates an employee account) and login.
- Employee dashboard with live leave balances and request totals.
- Employee registration and login with role-specific dashboards.
- Leave application and personal request history with filters.
- Manager dashboard with pending approvals and team overview.
- Employee directory for managers.
- Role-specific navigation and logout.

Only the bearer token and the minimal login response are kept in `sessionStorage` for the browser session. The password is not stored. A 401 response clears the session and returns the user to login.
