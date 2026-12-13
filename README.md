# Sun Drive EMS

Spring Boot inventory and sales management application for a technology store: products,
users with roles, sales with stock control and an administrative dashboard.

## Features

**Authentication and roles**

- Login with email and password, and logout (Spring Security, passwords stored as BCrypt hashes).
- Two roles: `ADMIN` and `VENDEDOR` (stored as the role "Seller"). The sidebar only shows what
  each role may use, and the server enforces the same rules (forbidden pages answer 403).

| Feature | ADMIN | VENDEDOR |
| --- | :---: | :---: |
| Dashboard, KPIs and charts | yes | |
| Manage users (create, edit, role, activate/inactivate) | yes | |
| Create and edit products, change product status | yes | |
| Browse and search the inventory | yes | yes |
| Register sales | | yes |
| Sales history and sale detail | all sales | own sales |
| Cancel ("anular") a sale | yes | |

**Products**

- Create and edit products with a photo (uploaded to ImgBB).
- Status Active/Inactive; inactive products cannot be sold.
- Inventory list with stock, price and status, searchable by name, brand, category or code.
- `AGOTADO` badge when stock is 0 and a low-stock alert when stock is 5 or fewer.

**Sales**

- Register a sale with several products and quantities; the logged-in user is the seller.
- Stock is validated for every line before anything is saved, the total is computed from the
  current prices, and stock is deducted in the same transaction.
- Cancelling a sale keeps it in the history, marks it as cancelled and returns its units to stock.
- History and detail views with unit prices, subtotals and total.

**Dashboard (ADMIN)**

- KPIs: total sold, number of sales (and cancelled ones), low-stock products.
- Charts: monthly sales for the last 12 months and top-selling products (Chart.js).
- Low-stock alerts and recent sales. Cancelled sales are excluded from all figures.

**Other**

- Friendly 403, 404 and 500 error pages in the application's style.

## Requirements

- Java 17 or newer
- PostgreSQL (not needed for the `dev` profile or the tests)
- Maven Wrapper included in the project

## Configuration

The application reads its settings from environment variables (or a local `.env` file, see
`.env.example`) and keeps local defaults for development.

| Variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/db_inventory` | JDBC URL of the database |
| `DB_USERNAME` | `user_java` | Database user |
| `DB_PASSWORD` | empty | Database password |
| `ADMIN_EMAIL` | none | Email of the first administrator |
| `ADMIN_PASSWORD` | none | Password of the first administrator |
| `IMGBB_API_KEY` | none | Key used to upload product photos |
| `PORT` | `8080` | HTTP port |

### First login

When the `usuarios` table is empty, the application creates an administrator at startup with
`ADMIN_EMAIL` and `ADMIN_PASSWORD`. If any user already exists, nothing is created. If the
variables are missing, a warning is logged and nobody can log in until they are set. Use a strong
password and never commit it; after the first login you can create the other users from
**Users**.

### Existing databases

- Older versions stored passwords as plain text. At startup the application hashes any
  plain-text password it finds, so those users keep logging in with the password they had.
  If a password is unknown, an administrator can set a new one from **Users > Edit**.
- Product statuses "Available" and "Out of Stock" from older versions are treated as Active;
  edit the product to switch it to the new Active/Inactive values.
- The roles initializer only creates "Admin" and "Seller". An old "Client" role is left in the
  table but gives no access.

## Run

With PostgreSQL:

```bash
./mvnw spring-boot:run
```

Without PostgreSQL, using the `dev` profile (in-memory H2 database with sample products; data is
lost when the app stops):

```bash
SPRING_PROFILES_ACTIVE=dev ADMIN_EMAIL=admin@example.com ADMIN_PASSWORD='choose-a-password' ./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The application starts on port `8080` unless `PORT` is set.

## Test

The tests run on an in-memory H2 database, so no PostgreSQL server is needed.

```bash
./mvnw verify
```

On Windows:

```powershell
.\mvnw.cmd verify
```

## Styles

The templates use a pre-compiled Tailwind CSS file (`src/main/resources/static/css/tailwind.css`)
that only contains the classes found in the templates. After adding new Tailwind classes to a
template, rebuild it:

```bash
npx tailwindcss@3 -i src/main/resources/static/css/tailwind-input.css \
    -o src/main/resources/static/css/tailwind.css --minify
```

## Deploy

The repository includes a multi-stage `Dockerfile` (Temurin 17) that builds the jar and runs it as
a non-root user:

```bash
docker build -t sun-drive-ems .
docker run -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://<host>:5432/<database> \
  -e DB_USERNAME=<user> -e DB_PASSWORD=<password> \
  -e ADMIN_EMAIL=<admin email> -e ADMIN_PASSWORD=<admin password> \
  -e IMGBB_API_KEY=<key> \
  sun-drive-ems
```

Required environment variables on the hosting platform:

- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`: the PostgreSQL database. The schema is created and
  updated automatically (`spring.jpa.hibernate.ddl-auto=update`).
- `ADMIN_EMAIL`, `ADMIN_PASSWORD`: the first administrator, used only while there are no users.
- `PORT`: the port to listen on. Most platforms set it automatically; it defaults to `8080`.
- `IMGBB_API_KEY`: optional, needed to upload product photos.

Store these values in the platform's secret settings, never in the repository.

### Deploy on Render + Neon (free)

The repository includes a Render Blueprint (`render.yaml`): one free Docker web service with a
health check on `/login`.

1. **Neon**: create a project (pick the AWS US West 2 / Oregon region, the same as the Render
   service). In **Connect**, copy the connection string. It looks like
   `postgresql://<user>:<password>@<host>/<database>?sslmode=require&channel_binding=require`.
2. Split it into the three database variables:
   - `DB_URL` = `jdbc:postgresql://<host>/<database>?sslmode=require`
     (put `jdbc:` in front and remove `<user>:<password>@`; the query string can stay as is).
   - `DB_USERNAME` = `<user>`
   - `DB_PASSWORD` = `<password>`
3. **Render**: **New > Blueprint**, connect the GitHub repository and pick the branch to deploy.
4. Fill in the variables Render asks for: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `ADMIN_EMAIL`,
   `ADMIN_PASSWORD` and `IMGBB_API_KEY` (optional). `PORT` and the JVM memory flags are already
   handled.
5. Click **Apply** and wait for the Docker build and the first start (several minutes on the free
   plan). Then open `https://<service>.onrender.com/login` and sign in with the admin credentials.

Free plan limits: the service sleeps after 15 minutes without traffic and the next request takes
about a minute to wake it up; Neon's free compute also suspends when idle and resumes on the next
query.
