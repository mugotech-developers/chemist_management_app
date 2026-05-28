# OTP Backend

This backend implements two endpoints used by the Android app:

- `POST /send-otp`
- `POST /verify-otp`

## Install

```bash
cd backend
npm install
```

## Environment

Create a `.env` file from `.env.example` and fill in your SendGrid API key and sender email.

```text
SENDGRID_API_KEY=your_sendgrid_api_key_here
SENDER_EMAIL=your_verified_sender@example.com
PORT=3000
```

## Run

```bash
npm start
```

## Notes

- The backend stores OTPs in memory and expires them after 3 minutes.
- It allows a maximum of 3 verification attempts.
- For production, replace the memory store with a database.
