# InsecureBankv2

**A deliberately vulnerable Android banking-style training app. Not a real bank.**

InsecureBankv2 is a Java Android demo paired with a local Flask API. It uses fictional accounts and balances so students can learn how to identify insecure Android and API design patterns in an isolated lab.

## Features

- Demo login with two fictional accounts
- Balance view, demo transfers, transaction history, and PIN change
- Local Flask + SQLite backend
- Local-only WebView exercise with JavaScript enabled
- Exported harmless broadcast receiver for component inspection
- Deliberately weak storage and API authorization examples, documented below

## Demo accounts

| Username | PIN | Starting balance |
|---|---:|---:|
| student | 1234 | ₹25,000 |
| analyst | 0000 | ₹42,000 |

Never reuse real credentials. All data is fictional and stored in a local SQLite file.

## Requirements

- Android Studio with JDK 17
- Android SDK Platform 37 and Build Tools 36+
- Gradle 9.6 / Android Gradle Plugin 9.5.0
- Python 3.10+ and pip

The project uses Java 17, AGP 9.5.0, and Gradle 9.6. Official compatibility details:
https://developer.android.com/build/releases/about-agp

## Run the backend

From the repository root:

```powershell
python -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r backend/requirements.txt
python backend/server.py
```

The API listens on **127.0.0.1:5000** only. Verify:
`http://127.0.0.1:5000/api/health`

## Build and run Android app

1. Open this repository folder in Android Studio.
2. Install Android SDK Platform 37 if prompted.
3. Sync Gradle and run the `app` configuration on an Android Emulator.
4. Start the backend before signing in.
5. The Android Emulator connects to the host at `10.0.2.2:5000`.

For a physical Android device connected by USB, keep the backend bound to loopback and run:
`adb reverse tcp:5000 tcp:5000`
Then change the `API` constant in `MainActivity.java` to `http://127.0.0.1:5000`, rebuild, and install. Do not expose this training API to the public internet.

## Security lab map

| Area | Deliberate training weakness | Safe observation |
|---|---|---|
| Android storage | Session values in ordinary SharedPreferences | Inspect app-private preferences on a lab device |
| Network | Cleartext HTTP to loopback | Review the network configuration and local traffic |
| Manifest | Exported ping receiver | Inspect component export settings; receiver only logs a harmless ping |
| WebView | JavaScript enabled in a local static page | Review WebView configuration; no remote navigation or secrets are exposed |
| API authorization | Numeric account ID reads have no session check | Compare the two fictional account records |
| API design | No login throttling | Review the local demo API implementation |
| Logging | Informational account/transfer metadata in logs | Inspect Logcat; PINs are never logged |

## Safety boundaries

- This project is intentionally insecure and must remain a local training lab.
- Use only the supplied fictional accounts and devices/emulators you control.
- The backend binds to 127.0.0.1 and should not be port-forwarded or deployed.
- No hidden persistence, credential collection, remote command execution, or real-money functionality is included.
- Never connect this app to real banking services or enter personal information.

## Reset demo data

Stop the backend, delete `backend/insecurebank_demo.sqlite3`, and start the server again. It recreates the two sample accounts.

## Build status

The Java app and local backend source scaffold are committed. An APK has **not** yet been built or device-tested by this repository workflow.
