# PY NFC Wallet (Teaching Demo)

A native Android app (Kotlin, Jetpack Compose, Material 3, Retrofit) paired with a small Python **Flask + SQLite** backend demonstrating how an NFC stored-value transit card works on the **MRT Putrajaya Line** using blank NTAG or MIFARE test tags.

> **Disclaimer:** Mock data only. No real payments, real transit cards, or official logos. All fares are labelled **"demo fare, not official"**.

---

## Project Layout

- `app/` — Android app (`PY NFC Wallet`), including:
  - `app/src/main/assets/stations.json` — Exact 36 operating stations in order (intentional gaps: no `PY02`, `PY25`, `PY26`, `PY30`, `PY35`).
  - `app/src/debug/res/xml/network_security_config.xml` — Allows cleartext `http://` **only in debug builds**.
  - `app/src/main/res/xml/network_security_config.xml` — Disallows cleartext `http://` in release builds.
  - `app/src/test/java/com/example/` — Unit and Robolectric tests (`FareCalculatorTest`, `WalletRepositoryTest`, `ExampleRobolectricTest`).
- `server/` — Python Flask + SQLite backend:
  - `server/app.py` — API server with atomic `BEGIN IMMEDIATE` transactions, integer **sen** money, idempotent `transaction_id`, and server-side fare calculation.
  - `server/stations.json` — Identical 36 operating stations list.
  - `server/test_server.py` — Pytest test suite.

---

## Demo Fare Formula

`demo fare, not official`

- Base fare: **RM1.20** (`120` sen)
- Per station travelled (counted by **list position**, not code number): **RM0.15** (`15` sen)
- Maximum cap: **RM6.00** (`600` sen)
- Same origin and destination: **not allowed**
- Example: `PY01` (index 0) → `PY03` (index 1) = **1 station** = **RM1.35** (`135` sen).

All money values on the server and over the wire are **integer sen**.

---

## 1. Run the Flask Backend

```bash
cd server
python3 -m venv .venv
source .venv/bin/activate   # On Windows: .venv\Scripts\activate
pip install -r requirements.txt
python app.py
```

The server listens on `http://0.0.0.0:5000` and creates `server/py_wallet.db` automatically.

### Run Backend Tests

```bash
cd server
pytest -v
```

### API Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/health` | Health check (`stations: 36`) |
| `GET` | `/stations` | Return exact 36 operating stations |
| `POST` | `/cards/register` | Register a tag UID (mock `PY-XXXX-XXXX-XXXX`, `409` on duplicate) |
| `GET` | `/cards/<tag_uid>/balance` | Return card info and balance in integer sen |
| `POST` | `/cards/topup` | Idempotent top up (`tag_uid`, `station_code`, `amount_sen`, `transaction_id`) |
| `POST` | `/cards/deduct` | Idempotent server-calculated fare (`tag_uid`, `origin_code`, `destination_code`, `transaction_id`) |
| `GET` | `/cards/<tag_uid>/history` | Card transaction history (newest first) |

---

## 2. Connect the Android App to the Server

Tap the **Server** icon in the top-right app bar to configure the backend URL:

- **Android Emulator:** `http://10.0.2.2:5000/` (default)
- **Physical Android Phone (same Wi-Fi network):** `http://<YOUR_COMPUTER_LAN_IP>:5000/`
  - Find your IP on macOS/Linux: `ipconfig getifaddr en0` or `hostname -I`
  - Find your IP on Windows: `ipconfig`
  - Make sure your firewall allows inbound TCP on port `5000`.

> Cleartext HTTP (`http://`) is permitted **only in the debug build** (`app/src/debug/res/xml/network_security_config.xml`). Release builds enforce HTTPS (`cleartextTrafficPermitted="false"`).

### Built-in Backend Emulator Mode (No Python Server Needed)

To test the app standalone (for example, inside an Android emulator without running `server/app.py`):

1. Tap the **Server** icon in the top-right app bar.
2. Switch the toggle from **Flask Server (HTTP)** to **Built-in Emulator**.
3. The app runs the exact same backend rules locally (`LocalBackendEmulator`) with persistent storage, displaying a `DEMO • LOCAL BACKEND EMULATOR` badge in the header.
4. A **Simulate Tag Tap** bar appears above the navigation bar so you can register, check balance, top up, pay demo fares, and view history without a physical NFC tag.
5. Toggle **Simulate dropped response on next top-up / fare** inside Server Settings to test the **Retry Safely** flow live without double-charging.

---

## 3. Run Android Tests

```bash
./gradlew :app:testDebugUnitTest
```

Includes:
- `FareCalculatorTest` — code gap list-position math, RM6.00 cap, symmetry, same-station rejection, currency formatting.
- `WalletRepositoryTest` — repeated `transaction_id` idempotency, insufficient balance rejection, and **lost-connection retry test** confirming safe replay without double-charging.
- `ExampleRobolectricTest` — verifies `app_name` and exact 36 stations in `assets/stations.json`.

---

## 4. Using NFC Tags

- Uses `NfcAdapter.enableReaderMode` in `onResume` and `disableReaderMode` in `onPause` with `FLAG_READER_NFC_A | FLAG_READER_NFC_B | FLAG_READER_SKIP_NDEF_CHECK`.
- Reads **only the tag hardware UID** as an uppercase hex string. Balances are **never written to the tag**.
- If NFC is unavailable or disabled, the app shows a clear status banner and (when off) a button to open Android NFC settings.

---

## 5. Prebuilt APK & GitHub Actions

- A ready-to-install debug APK is located at `release/py-nfc-wallet-debug.apk`.
- Automated CI lives at `.github/workflows/android-ci.yml`:
  - Runs Flask backend tests (`pytest -v`) on Python 3.12.
  - Restores `debug.keystore` from `debug.keystore.base64` (or generates a fallback debug keystore).
  - Runs `./gradlew :app:testDebugUnitTest` and `./gradlew :app:assembleDebug` on JDK 21.
  - Copies the built APK to `release/py-nfc-wallet-debug.apk` and uploads it as a GitHub Actions artifact.
  - Pushing a `v*` tag (e.g. `v1.0.0`) automatically publishes a GitHub Release with `py-nfc-wallet-debug.apk` attached.
