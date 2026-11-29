# QA-Agent Service Startup Guide

Start, check and stop QA-Agent locally using Windows PowerShell.

**Updated:** 27 November 2026

**Project folder:** `C:\Users\oisin\Downloads\qa-agent`

Adjust the paths if your project is stored elsewhere.

## Requirements

Before starting, ensure you have:

- Java 21 installed under `C:\Program Files\Eclipse Adoptium`.
- Node.js and npm installed.
- PostgreSQL running on `localhost:5432`.
- A database named `qa_agent`.
- A database user named `qa_agent_app`, with the password and permissions needed to use the database and apply migrations.
- A Gemini API key and an accessible model for generating new test cases.

The backend requires a working database connection. Requirements, generations and test cases are saved in PostgreSQL.

Gemini is needed for new AI generations. Viewing saved data, editing cases and reviewing cases do not require a Gemini request.

## Services

Use two separate PowerShell terminals.

| Service | Default address |
| --- | --- |
| Spring Boot backend | http://localhost:8080 |
| React frontend | http://localhost:5173 |
| PostgreSQL | localhost:5432 |

Keep both application terminals open while using QA-Agent.

## 1. Start the backend

Ensure PostgreSQL is running first.

In Terminal 1, run each command separately:

```powershell
Set-Location "C:\Users\oisin\Downloads\qa-agent"
```

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy RemoteSigned
```

```powershell
.\scripts\start-backend.ps1
```

The execution-policy setting applies only to this PowerShell session. You may need to repeat it after opening a new terminal. Organisation-managed policies can override it.

The startup script:

- Selects an installed Eclipse Adoptium JDK 21.
- Sets `JAVA_HOME` and adds its `bin` folder to the current PATH when needed.
- Configures the local PostgreSQL connection.
- Prompts for the database password if it is not already set.
- Prompts for the Gemini API key if it is not already set.
- Offers a filtered Gemini model menu or manual model-ID entry.
- Starts Spring Boot through the Maven wrapper.

Choose a model available to your API project. Appearing in the model list does not guarantee that a generation request will succeed or that quota is available.

Wait for the backend log to report that `BackendApplication` has started.

### Start without the Gemini setup prompts

For work involving saved data, you can run:

```powershell
.\scripts\start-backend.ps1 -SkipAi
```

`-SkipAi` skips the script's AI credential and model-selection steps. It does not clear existing Gemini environment variables or explicitly disable AI functionality.

The database is still required.

### Check backend health

Open:

http://localhost:8080/api/health

Expected response:

```json
{"status":"UP"}
```

This confirms that the health endpoint responds. It does not verify a live Gemini or Jira request.

### Configuration notes

The application reads its connection settings from environment variables.

Keeping values in a `.env` file alone does not load them automatically with the current startup script.

Do not commit real API keys or database passwords. `.env.example` should contain placeholders only.

## 2. Start the frontend

In Terminal 2:

```powershell
Set-Location "C:\Users\oisin\Downloads\qa-agent\frontend"
```

On the first setup, or after dependency changes, install the locked dependencies:

```powershell
npm.cmd ci
```

Start the development server:

```powershell
npm.cmd run dev
```

Open the Local URL printed by Vite, normally:

http://localhost:5173

If that port is occupied, Vite may choose another port. Use the URL printed in the terminal.

The frontend development server forwards `/api` requests to the backend at `http://localhost:8080`.

If the frontend was opened before the backend started, refresh the page to repeat the connection check.

## 3. Check the current workflow

Use disposable example data for deletion checks.

### Requirement submission

1. Confirm that the frontend reports the backend as connected.
2. Enter a title, description and acceptance criteria.
3. Submit the requirement.
4. Confirm that it appears in the saved requirements list.
5. Refresh the browser and confirm it remains.
6. Confirm that missing or whitespace-only fields are rejected.

### Test generation

1. Expand a saved requirement with meaningful acceptance criteria.
2. Select **Generate test cases**.
3. Inspect the generated drafts and any suggested clarification questions.
4. Refresh and confirm that the saved generation remains available.
5. Generate again and confirm earlier generations remain selectable.

Generation depends on Gemini availability, model access and quota. An unclear requirement may produce clarification questions without test cases.

### Editing and review

1. Edit a saved test case and save the changes.
2. Confirm its status is **DRAFT**.
3. Approve or reject the case.
4. Refresh and confirm the saved content and status remain.
5. Edit a reviewed case and confirm saving returns it to **DRAFT**.

To check preservation of unsaved edits during a list refresh:

1. Begin editing a saved test case without saving.
2. Submit a different requirement through the main form.
3. Confirm the original card remains open and retains the unsaved edit.

A full browser refresh still discards unsaved form edits.

### Deletion

1. Delete an individual test case and confirm the other cases remain.
2. Refresh and confirm the deleted case does not return.
3. Use the × button to delete a disposable requirement.
4. Read and confirm the deletion prompt.
5. Confirm the requirement disappears and other requirements remain.
6. Refresh and check again.

Deleting a requirement removes its related generations and test cases.

### Failure handling

- Stop the backend and attempt a submission or review change.
- Confirm an error appears and the relevant controls become available again.
- Confirm entered details remain available after a failed submission or save.
- Restart the backend before continuing normal checks.

Stopping the backend tests connection failure. It does not demonstrate the full timeout duration.

Generation requests have a three-minute frontend timeout. Requirement submission, test-case save/review and deletion requests have 30-second frontend timeouts.

A timeout does not prove that a database operation failed. Copy any unsaved details, refresh and check the saved data before repeating a write request.

## 4. Run checks before committing

### Frontend

From the frontend folder, run each command separately:

```powershell
npm.cmd test
```

```powershell
npm.cmd run build
```

```powershell
npm.cmd run lint
```

The generation-recovery tests use simulated responses. They do not need a running backend, PostgreSQL or a Gemini API key.

These tests cover generation recovery; they do not automatically verify every form, review or deletion operation.

To check dependencies for known vulnerabilities:

```powershell
npm.cmd audit
```

### Backend

Stop the running backend with **Ctrl+C**.

In the same terminal used by the startup script, Java 21 should remain configured.

```powershell
Set-Location "C:\Users\oisin\Downloads\qa-agent\backend"
```

```powershell
java -version
```

```powershell
.\mvnw.cmd clean verify
```

The current backend tests use the `test` profile and an H2 database. Passing them does not replace checking the live PostgreSQL workflow.

Both npm and Maven may need internet access to download dependencies.

## 5. Stop and restart

To stop either application:

1. Select its terminal.
2. Press **Ctrl+C**.
3. If asked to terminate a batch job, enter **Y**.

To restart the backend:

```powershell
Set-Location "C:\Users\oisin\Downloads\qa-agent"
```

```powershell
.\scripts\start-backend.ps1
```

To restart the frontend:

```powershell
Set-Location "C:\Users\oisin\Downloads\qa-agent\frontend"
```

```powershell
npm.cmd run dev
```

In a new PowerShell session, repeat the process-scoped execution-policy command before running the backend script if scripts are blocked.

Stopping the backend or frontend does not delete saved PostgreSQL data.

## Troubleshooting

| Problem | What to check |
| --- | --- |
| Running scripts is disabled | Run the process-scoped execution-policy command in the same terminal before starting the script. |
| Java 21 is not found | Check the installation under `C:\Program Files\Eclipse Adoptium`. |
| Database connection fails | Check that PostgreSQL is running and verify the database, user, port and password. |
| Maven reports `BUILD FAILURE` | Read the earlier error and `Caused by` messages; the final summary usually does not identify the underlying problem. |
| npm cannot find `package.json` | Run npm commands from the `frontend` folder. |
| Vitest reports no test files | Check that the `.test.tsx` files exist and have been saved. |
| Frontend cannot connect | Check the backend terminal and health endpoint, then refresh the page. |
| Gemini reports HTTP 503 | The provider reported service unavailability; check the request logs and try again later. |
| Gemini reports HTTP 429 | Check API usage and available quota. |
| Gemini times out | Check the model, request duration and backend diagnostics. Avoid repeatedly clicking Generate. |
| A write request times out | Preserve unsaved text and check the saved data before retrying. |
| Port is already in use | Check for an existing application instance and stop it before restarting. |

## Related documentation

- [Development references](reference.md)