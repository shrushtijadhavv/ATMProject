ATMProject - Web Version

A lightweight Java HTTP server exposes REST endpoints and serves a simple web UI for ATM operations backed by `accounts.txt`.

Run

1. Open a terminal in the project root.
2. Compile:

```
javac -d out src/*.java
```

3. Run:

```
java -cp out Main
```

4. Open `http://localhost:8080` in your browser.

Endpoints

- POST /api/login form: `accountNumber`, `pin`
- GET /api/balance?accountNumber=...
- POST /api/deposit form: `accountNumber`, `amount`
- POST /api/withdraw form: `accountNumber`, `amount`
- POST /api/transfer form: `fromAccount`, `toAccount`, `amount`
- POST /api/changePin form: `accountNumber`, `oldPin`, `newPin`

Notes

- Data persists in `accounts.txt`.
- This sample keeps auth simple (no sessions). For production, add sessions/tokens and HTTPS.

