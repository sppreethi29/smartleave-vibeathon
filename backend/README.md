# SmartLeave backend

## Authentication setup

The backend requires `SMARTLEAVE_JWT_SECRET` at startup. Set it in the process environment or your IDE's run configuration; do not put it in source control or `application-local.properties`. It must be Base64 text that decodes to at least 32 random bytes. For example, PowerShell can generate a key for the current terminal session:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
$env:SMARTLEAVE_JWT_SECRET = [Convert]::ToBase64String($bytes)
```

Changing the key invalidates tokens signed with the previous key. Use a protected, stable secret in deployed environments.

## Development accounts

The development seeder is disabled unless `SMARTLEAVE_SEED_ENABLED=true` and only runs with the `local` profile. When enabled, set all these environment variables outside the repository:

- `SMARTLEAVE_SEED_MANAGER_EMAIL`
- `SMARTLEAVE_SEED_MANAGER_PASSWORD`
- `SMARTLEAVE_SEED_EMPLOYEE_ONE_EMAIL`
- `SMARTLEAVE_SEED_EMPLOYEE_ONE_PASSWORD`
- `SMARTLEAVE_SEED_EMPLOYEE_TWO_EMAIL`
- `SMARTLEAVE_SEED_EMPLOYEE_TWO_PASSWORD`

Use separate passwords of at least 12 characters. The seeder BCrypt-hashes them, creates one manager and two employee accounts, and does not replace existing password hashes. It also adds sample leave requests if none exist. Never enable seeding in production. Public registration at `POST /api/auth/register` always creates an `EMPLOYEE`.

## API usage

- `POST /api/auth/register` — create an employee account.
- `POST /api/auth/login` — exchange email and password for a one-hour JWT.
- Send the returned token as `Authorization: Bearer <token>` on protected requests.
- Managers can list employees and leave requests and approve/reject requests.
- Employees can read their own profile/balances at `GET /api/employees/me`, read their requests at `GET /api/leaves/mine`, and submit leave for themselves.

The default allowed browser origin is the Vite development server at `http://localhost:5173`. Configure `SMARTLEAVE_CORS_ALLOWED_ORIGINS` for other trusted frontend origins.
