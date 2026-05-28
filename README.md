# OTP Verification App

This workspace contains a simple Android app and a sample Node.js backend API for secure OTP verification.

## Android App
- Language: Kotlin
- Architecture: MVVM
- Networking: Retrofit + Gson
- Screens: Email input, OTP verification

## Backend
- Node.js + Express
- Email sending via SendGrid
- OTP stored in-memory with expiration and attempt limits

## Setup
1. Open the project in Android Studio.
2. Sync Gradle.
3. Set `API_BASE_URL` in `local.properties` if you are using a real Android phone or a backend host other than the emulator.
4. Start the backend in `backend/`.

## Backend Setup
1. `cd backend`
2. `npm install`
3. Create `.env` from `.env.example`.
4. Run `node index.js`

## Testing
- Use the app to send OTP by email.
- Enter the OTP and verify.
- After successful verification, the app opens the homepage screen.
- For emulator use `10.0.2.2` as backend host.
- For a physical device use your computer's LAN IP, for example `API_BASE_URL=http://192.168.1.20:3000/`.
