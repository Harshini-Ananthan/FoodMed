# FoodMed — Phases 1–4

FoodMed lets users manage a personal allergy profile, check manual or OCR-reviewed ingredient lists, and revisit their own results. Spring Boot stores accounts, selections, scan history, and a curated ingredient dictionary in MySQL. Administrators can view account and scan counts and manage ingredient terms.

## Project structure

```text
FoodMed/
├── .gitignore
├── README.md
├── backend/
│   ├── database.sql
│   ├── pom.xml
│   ├── smoke-test.ps1
│   ├── smoke-test-phase2.ps1
│   ├── smoke-test-phase3.ps1
│   ├── smoke-test-phase4.ps1
│   ├── start-local.ps1
│   └── src/main/
│       ├── java/com/example/foodmed/
│       │   ├── FoodMedApplication.java
│       │   ├── config/
│       │   │   └── SecurityConfig.java
│       │   ├── controller/
│       │   │   ├── AdminController.java
│       │   │   ├── AllergyController.java
│       │   │   ├── ApiErrors.java
│       │   │   ├── AuthController.java
│       │   │   ├── IngredientController.java
│       │   │   ├── OcrController.java
│       │   │   └── ScanHistoryController.java
│       │   ├── dto/
│       │   │   ├── AdminDtos.java
│       │   │   ├── AllergyDto.java
│       │   │   ├── AuthDtos.java
│       │   │   ├── IngredientAnalysis.java
│       │   │   ├── OcrResult.java
│       │   │   ├── PageResult.java
│       │   │   └── ScanDtos.java
│       │   ├── entity/
│       │   │   ├── Allergy.java
│       │   │   ├── AllergenTerm.java
│       │   │   ├── ScanRecord.java
│       │   │   ├── User.java
│       │   │   └── UserAllergy.java
│       │   ├── repository/
│       │   │   ├── AllergyRepository.java
│       │   │   ├── AllergenTermRepository.java
│       │   │   ├── ScanRecordRepository.java
│       │   │   ├── UserAllergyRepository.java
│       │   │   └── UserRepository.java
│       │   └── service/
│       │       ├── AdminService.java
│       │       ├── AllergyService.java
│       │       ├── AuthService.java
│       │       ├── IngredientAnalysisService.java
│       │       ├── OcrService.java
│       │       └── ScanHistoryService.java
│       └── resources/
│           ├── application.properties
│           └── data.sql
└── frontend/
    ├── index.html
    ├── package.json
    ├── package-lock.json
    ├── public/
    │   ├── allergy-hero.png
    │   ├── auth-food-label.png
    │   └── favicon.svg
    ├── vite.config.js
    └── src/
        ├── AnalysisFeedback.jsx
        ├── api.js
        ├── App.jsx
        ├── AuthLayout.jsx
        ├── auth.css
        ├── Icon.jsx
        ├── main.jsx
        ├── Pagination.jsx
        ├── styles.css
        └── pages/
            ├── AdminDashboard.jsx
            ├── AllergyProfile.jsx
            ├── AuthPage.jsx
            ├── Dashboard.jsx
            ├── FoodLabelScanner.jsx
            ├── IngredientAnalysis.jsx
            └── ScanHistory.jsx
```

## Setup

Install a JDK supported by Spring Boot 3.5 (Java 17 through 25), Maven 3.6.3+, MySQL 8, and Node.js 20.19+ on the 20.x line or 22.12+. These examples use PowerShell 7. If Maven picks up an older Java installation, set `JAVA_HOME` to the JDK directory and check `mvn -version`.

### MySQL

Start your MySQL server. From the project root, connect as a local MySQL administrator and run the setup file.

```powershell
mysql -u root -p -e "source backend/database.sql"
mysql -u root -p
```

In the MySQL prompt, create a development account and grant it access to the FoodMed schema. Use your own password in place of the example.

```sql
CREATE USER 'foodmed'@'localhost' IDENTIFIED BY 'replace-with-your-password';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON foodmed_db.* TO 'foodmed'@'localhost';
```

Hibernate creates or updates the application tables on startup. `allergen_terms` stores a display term, a unique normalized term, and a foreign key to `allergies.id`. The seed script maps 54 default terms to the eight existing allergens by name on the first Phase 4 startup. A row in `foodmed_migrations` marks the seed as applied so subsequent restarts keep admin edits and deletions.

Phase 4 adds `scan_history`. Each row has a primary key, a foreign key to `users.id`, ingredient text, status, source, a JSON snapshot of matches, the result warning, and a scan timestamp. The owner/date/ID index supports newest-first history browsing. Existing accounts, allergy profiles, and terms are reused. Results from before Phase 4 have no history record.

### Backend

From the project root, open PowerShell and run:

```powershell
$env:FOODMED_DB_USER = 'foodmed'
$env:FOODMED_DB_PASSWORD = Read-Host 'MySQL password' -MaskInput
$env:FOODMED_JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
cd backend
mvn spring-boot:run
```

The backend listens at `http://localhost:8080`. Set `FOODMED_DB_URL` in the same shell to override the default JDBC URL `jdbc:mysql://localhost:3306/foodmed_db`. Keep the JWT secret stable across restarts if you want existing tokens to remain valid.

If this workspace already has the dedicated database under `.foodmed-local/`, start that setup from the project root with `pwsh -NoProfile -File backend/start-local.ps1`. The launcher uses port 33318 and reads the credentials saved for that instance. Use the manual setup above for a fresh checkout or to connect to your own MySQL installation.

For a fresh build with the local launcher, stop the running backend before running `mvn -f backend/pom.xml package`. Windows may lock the running JAR.

### Create a demo administrator

Register a separate account using the app. In the MySQL instance used by FoodMed, run the following as a database operator. Replace the example email with your registered demo email.

For the workspace's dedicated database, connect to `127.0.0.1:33318` as `foodmed` using the database password saved in the ignored `.foodmed-local/settings.json` file.

```sql
UPDATE foodmed_db.users SET role = 'ADMIN'
WHERE email = 'demo-admin@example.com' AND role = 'USER';
```

Sign out and sign in again to show the Admin link. Public registration creates regular users. The API checks the current database role on every admin request. Changing the account back to `USER` revokes admin access for existing JWTs.

### Tesseract OCR on Windows

1. Install the Windows 64-bit Tesseract 5 package and keep the English (`eng`) language data selected. [Windows installer](https://github.com/UB-Mannheim/tesseract/wiki)
2. Find `tesseract.exe` in the directory selected during installation. If the executable is on PATH, PowerShell can find it with `(Get-Command tesseract).Source`.
3. In the backend terminal, verify the executable and language before starting Spring Boot.

```powershell
$env:FOODMED_TESSERACT_PATH = Read-Host 'Full path to tesseract.exe'
& $env:FOODMED_TESSERACT_PATH --version
& $env:FOODMED_TESSERACT_PATH --list-langs
```

The language list should include `eng`. The `foodmed.ocr.tesseract-path` setting in `backend/src/main/resources/application.properties` reads `FOODMED_TESSERACT_PATH` and defaults to `tesseract` on PATH. The local launcher also recognizes `.foodmed-local/Tesseract-OCR/tesseract.exe` when the environment variable is unset. Restart the backend after changing the path. A missing OCR executable leaves login and manual ingredient analysis available.

### Frontend

In a second terminal at the project root, run:

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

Open [FoodMed](http://localhost:5173). On macOS or Linux, use `npm` in place of `npm.cmd`. If you use a different API URL, set `VITE_API_URL` before starting Vite and include the `/api` suffix. If the browser serves the app from a different origin, set `FOODMED_FRONTEND_ORIGIN` on the backend to that origin.

If registration reports that it cannot reach the API, open [the allergen endpoint](http://localhost:8080/api/allergies). A running backend returns eight allergens. If the connection is refused, check the Spring Boot terminal for startup errors. Confirm that MySQL is running and that the database password and JWT secret are set in the terminal that starts Maven.

## API

Use JSON for registration and login. For profile endpoints, send the token in the `Authorization: Bearer <token>` header. The token expires after one hour. The frontend uses browser session storage by default. Selecting **Remember Me** saves the same time-limited session in local storage. Logging out clears either storage location.

| Method and path | Access | Input | Success |
| --- | --- | --- | --- |
| `POST /api/auth/register` | Public | `name`, `email`, `password` | `201` with account details |
| `POST /api/auth/login` | Public | `email`, `password` | `200` with `{token, user}` |
| `GET /api/allergies` | Public | None | `200` with the allergen catalog |
| `GET /api/user/allergies` | Bearer token | None | `200` with selected allergens |
| `POST /api/user/allergies/{allergyId}` | Bearer token | Positive allergy ID in path | `201` with the added allergen |
| `DELETE /api/user/allergies/{allergyId}` | Bearer token | Positive allergy ID in path | `204` |
| `POST /api/ingredients/analyze` | Bearer token | JSON with `ingredients` and optional `source` | `200` with analysis result and `scanId` when saved |
| `POST /api/ingredients/scan` | Bearer token | Multipart image in the `file` field | `200` with extracted text for review |
| `GET /api/user/scans` | Bearer token | Optional `page` and `size` | `200` with own scan summaries |
| `GET /api/user/scans/{id}` | Bearer token | Scan ID | `200` with full owned scan |
| `DELETE /api/user/scans/{id}` | Bearer token | Scan ID | `204` |
| `GET /api/admin/overview` | ADMIN | None | `200` with `totalUsers` and `totalScans` |
| `GET /api/admin/users` | ADMIN | Optional `page` and `size` | `200` with registered user IDs, names, and roles |
| `GET /api/admin/terms` | ADMIN | Optional `page` and `size` | `200` with terms and allergen mappings |
| `POST /api/admin/terms` | ADMIN | JSON with `term` and `allergyId` | `201` with created term |
| `PUT /api/admin/terms/{id}` | ADMIN | Term ID and JSON with `term` and `allergyId` | `200` with updated term |
| `DELETE /api/admin/terms/{id}` | ADMIN | Term ID | `204` |

Account responses contain `id`, `name`, `email`, and `role`. An allergen contains `id`, `name`, and `description`. Registration accepts passwords of at least eight characters and at most 72 UTF-8 bytes. Emails are stored in lowercase. The backend derives the profile owner from the signed token.

Validation errors return `400` with a message and, for invalid form fields, a `fields` object. Invalid credentials and missing or invalid profile tokens return `401`. Unknown allergens or absent selections return `404`. Duplicate registration and duplicate selections return `409`.

Paged endpoints return `items`, `page`, `totalPages`, and `totalItems`. The default is page 0 and 10 items, with a maximum page size of 50. Scan timestamps use ISO 8601. Scans owned by another user return the same `404` as missing scans. An authenticated account without the admin role receives `403` from admin endpoints. Duplicate normalized ingredient terms return `409`.

### Ingredient analysis

Send `{"ingredients":"Wheat flour, Sugar, Milk powder, Salt"}`. With Milk and Wheat selected, the response is:

```json
{
  "status": "POTENTIAL_MATCH",
  "ingredients": "Wheat flour, Sugar, Milk powder, Salt",
  "matches": [
    { "allergy": "Milk", "matchedTerms": ["Milk powder"] },
    { "allergy": "Wheat", "matchedTerms": ["Wheat flour"] }
  ],
  "warning": "Potential allergen-related terms were found for your saved allergies. A match can depend on the ingredient's source. Results are informational. Ingredient labels can be incomplete or unclear, and FoodMed does not assess cross-contact. Check the complete product label and the manufacturer's allergen statement.",
  "scanId": 42
}
```

- `Groundnut; Salt` with Peanuts selected returns `POTENTIAL_MATCH` for Groundnut.
- `Sugar, Salt, Vegetable oil` returns `NO_MATCH_DETECTED` with an empty match list when none of those entries match the user's saved allergies.
- Empty, missing, non-text, punctuation-only, or over-5,000-character input returns `UNABLE_TO_DETERMINE` and an explanation. The response echoes valid-length text and uses `null` when there is no text to echo or the input exceeds the limit. Malformed JSON returns `400`.

Completed analyses are saved immediately for the authenticated user. Omit `source` for manual entry or send `"source":"OCR"` after reviewing extracted text. This source value is a UI label supplied by the client. OCR extraction alone and `UNABLE_TO_DETERMINE` results have no saved scan ID. History captures the text and matches at analysis time, so later profile or dictionary edits leave older results intact.

Deleting a scan permanently removes that record. The admin scan count reflects retained history.

The service separates entries at commas, semicolons, line breaks, parentheses, and square brackets. It normalizes case, Unicode forms, whitespace, and surrounding punctuation, then looks for the longest curated phrase at each word boundary. For example, `milk powder wheat flour` can match both terms, and `peanut butter` does not trigger the shorter `butter` term. A small list of known ambiguous phrases, such as `coconut milk`, prevents standalone matches inside those phrases. When the original label shows ingredient boundaries, include them to reduce ambiguity. The absence of a match does not establish food safety. Verify the complete label and the manufacturer's allergen statement. [FDA guidance on reading allergen labels](https://www.fda.gov/consumers/consumer-updates/have-food-allergies-read-label)

### Food label scan

Send a JPG, JPEG, or PNG image up to 5 MB as multipart field `file`. The extension must match the decoded image. Images are limited to 16 million pixels, with a maximum width or height of 8,000 pixels. The server converts the image to grayscale, scales small images when useful, and removes its temporary OCR files after processing.

```json
{
  "status": "OCR_SUCCESS",
  "extractedText": "Ingredients: Wheat flour, Sugar, Milk powder, Salt",
  "message": "Text extracted. Review it against the original label before analyzing."
}
```

Upload and OCR failures return `OCR_FAILED`, an empty `extractedText`, and a message. Missing or corrupted images return `400`, size violations `413`, unsupported or mismatched formats `415`, and unreadable labels `422`. OCR failures can return `500`, `503`, or `504` for processing errors, an unavailable engine, or a timeout. Missing or invalid authentication returns `401`.

OCR returns text only. In the dashboard, review and edit the text, then select **Analyze Ingredients** to call the existing analysis endpoint. Use a clear, cropped image with English text. OCR may miss words on blurry, curved, or incomplete labels. Verify the original label and manufacturer allergen statements.

## Testing

Run the smoke test against a local development database with the backend running. It creates two test accounts with unique email addresses and leaves the accounts in that database.

```powershell
pwsh -NoProfile -File backend/smoke-test.ps1
pwsh -NoProfile -File backend/smoke-test-phase2.ps1
pwsh -NoProfile -File backend/smoke-test-phase3.ps1
```

The script checks field validation, case-insensitive duplicate registration, successful login, incorrect passwords, bearer-token requirements, all eight seeded allergens, add/remove, duplicate selections, and isolation between accounts. Use `-BaseUrl http://localhost:8081` if your backend uses another port.

The Phase 2 script runs the Phase 1 checks first, then verifies exact matching, multiple allergens, duplicate suppression, no-match and unable outcomes, JWT authentication, and separate results for two users. In the dashboard, select Milk and Wheat in your profile, paste the example text into **Check a food product**, and select **Analyze Ingredients**. Then try `Sugar, Salt` and use **Clear** to reset the form.

The Phase 3 Windows smoke test runs the earlier checks, generates sample JPEG and PNG labels, and exercises Tesseract extraction, upload rejection, temporary cleanup, and analysis of corrected text. For a browser check, choose a cropped label, verify the preview, select **Scan Food Label**, correct the extracted text, then select **Analyze Ingredients**. The result should appear only after the analysis action.

Run the full Phase 4 smoke test against a development backend with MySQL and Tesseract running. It creates test accounts and scans and uses a separate administrator to make temporary dictionary changes.

```powershell
$env:FOODMED_TEST_ADMIN_EMAIL = Read-Host 'Demo admin email'
$env:FOODMED_TEST_ADMIN_PASSWORD = Read-Host 'Demo admin password' -MaskInput
pwsh -NoProfile -File backend/smoke-test-phase4.ps1
Remove-Item Env:FOODMED_TEST_ADMIN_EMAIL,Env:FOODMED_TEST_ADMIN_PASSWORD
```

### MCA demonstration

1. Register and sign in as a regular user. Select Milk and Wheat in **My allergy profile**.
2. Analyze `Wheat flour, Sugar, Milk powder` manually. Open the saved result and show the reported terms.
3. Upload a clear label with those ingredients, scan it, edit the extracted text, then analyze it. Show both sources in **Scan history**. Open and delete one record.
4. Sign in as a second user and show a separate history. Sign in as the demo admin to show account and scan counts, then add, edit, and delete a temporary ingredient term.

The ingredient dictionary is curated and OCR quality depends on the image. A match is informational, and a no-match result cannot establish product safety or assess cross-contact. Check the original label and manufacturer statement.

In the browser, register an account, sign in, open **My allergy profile**, select Milk and save. Confirm Milk appears on the dashboard after reloading. Return to the profile, uncheck Milk, save, and verify the dashboard is empty again. Log out and open `/profile` to verify that the app redirects to sign-in.

To build the backend and frontend, run `mvn -f backend/pom.xml package` at the project root and `npm.cmd run build` from `frontend/`.

