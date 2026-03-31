# InflaScope — Setup Guide
## How to fix and run your project

---

## STEP 1 — Copy files into your project

Copy the downloaded files into your IntelliJ project like this:

```
Inflation/                          ← your project root
│
├── pom.xml                         ← REPLACE your existing pom.xml with this one
│
└── src/
    └── main/
        ├── java/
        │   └── com/inflascope/
        │       ├── InflaScopeApplication.java       ← NEW (main entry point)
        │       ├── entity/
        │       │   ├── Country.java                 ← NEW
        │       │   ├── EconomicData.java            ← REPLACE
        │       │   └── Entities.java                ← NEW (ModelRun, Forecast, Scenario, Enums)
        │       ├── repository/
        │       │   └── Repositories.java            ← NEW (all repositories)
        │       └── dto/
        │           └── DTOs.java                    ← NEW (all DTOs)
        │
        └── resources/
            ├── application.properties               ← NEW (most important!)
            └── schema.sql                           ← NEW (auto-creates DB tables)
```

---

## STEP 2 — Install MySQL (if not already installed)

Download from: https://dev.mysql.com/downloads/installer/
- During install, choose "Developer Default"
- Set root password OR leave it blank
- Remember what you chose!

---

## STEP 3 — Update your password in application.properties

Open `src/main/resources/application.properties` and find this line:

```properties
spring.datasource.password=
```

- If you set a password → put it there:  `spring.datasource.password=yourpassword`
- If you left it blank  → leave it empty: `spring.datasource.password=`

---

## STEP 4 — Fix the IntelliJ "No target data source" error

1. Open **Database** panel (View → Tool Windows → Database)
2. Click **+** → Data Source → **MySQL**
3. Fill in:
   - Host: `localhost`
   - Port: `3306`
   - User: `root`
   - Password: (same as above)
   - Database: `inflascope`
4. Click **Test Connection** → should say "Successful"
5. Click **OK**

Now go to Run → Edit Configurations → click **+** next to "Target data source"
and select the MySQL source you just created.

---

## STEP 5 — Run the project

Right-click `InflaScopeApplication.java` → **Run**

Spring Boot will automatically:
✅ Create the `inflascope` database
✅ Create all 6 tables
✅ Insert the 12 seed countries
✅ Start the API on http://localhost:8080

---

## STEP 6 — Open the frontend

Just open `inflation_predictor.html` in your browser — it works standalone
and doesn't need the backend to display charts and simulations.

To connect it to the live backend API, update the fetch URLs in the HTML
from mock data to: `http://localhost:8080/api/...`

---

## API Endpoints

| Method | URL | Description |
|--------|-----|-------------|
| POST | /api/model/train | Train the regression model |
| GET  | /api/model/metrics/{runId} | Get model metrics |
| POST | /api/forecast/generate | Generate CPI forecast |
| POST | /api/forecast/scenario | Run scenario simulation |
| GET  | /api/forecast/history/{countryId} | Get forecast history |
| POST | /api/data/upload | Upload CSV dataset |
| GET  | /api/data/{countryId} | Get economic data |

---

## If you still get errors

**Error: Communications link failure**
→ MySQL is not running. Open Services (Task Manager → Services) and start MySQL80.

**Error: Access denied for user 'root'**
→ Wrong password in application.properties

**Error: Unknown database 'inflascope'**
→ The schema.sql didn't run. Open MySQL Workbench and run:
   `CREATE DATABASE inflascope;`

**Error: Table doesn't exist**
→ Change `spring.jpa.hibernate.ddl-auto=update` to `create` for one run,
   then change back to `update`.
