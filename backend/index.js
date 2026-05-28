require('dotenv').config();
const express = require('express');
const cors = require('cors');
const sgMail = require('@sendgrid/mail');

const app = express();
app.use(cors());
app.use(express.json());

const { SENDGRID_API_KEY, SENDER_EMAIL, PORT = 3000 } = process.env;

if (!SENDGRID_API_KEY || !SENDER_EMAIL) {
  console.error('Missing SENDGRID_API_KEY or SENDER_EMAIL in environment.');
  process.exit(1);
}

sgMail.setApiKey(SENDGRID_API_KEY);

const otpStore = new Map();
const OTP_EXPIRATION_MS = 3 * 60 * 1000; // 3 minutes
const MAX_ATTEMPTS = 3;

function generateOtp() {
  return Math.floor(100000 + Math.random() * 900000).toString();
}

async function sendOtpEmail(email, otp) {
  const msg = {
    to: email,
    from: SENDER_EMAIL,
    subject: 'Your OTP Code',
    text: `Your OTP code is ${otp}. It will expire in 3 minutes.`,
    html: `<p>Your OTP code is <strong>${otp}</strong>. It expires in 3 minutes.</p>`,
  }; 
  return sgMail.send(msg);
}

app.post('/send-otp', async (req, res) => {
  const { email } = req.body;
  if (!email || typeof email !== 'string') {
    return res.status(400).json({ status: 'failed', message: 'Email is required.' });
  }

  const otp = generateOtp();
  const expiresAt = Date.now() + OTP_EXPIRATION_MS;

  otpStore.set(email.toLowerCase(), {
    otp,
    expiresAt,
    attempts: 0,
    used: false,
  });

  try {
    await sendOtpEmail(email, otp);
    res.json({ status: 'success', message: 'OTP sent to your email.' });
  } catch (error) {
    console.error('SendGrid error:', error);
    res.status(500).json({ status: 'failed', message: 'Unable to send OTP email.' });
  }
});

app.post('/verify-otp', (req, res) => {
  const { email, otp } = req.body;
  if (!email || !otp) {
    return res.status(400).json({ status: 'failed', message: 'Email and OTP are required.' });
  }

  const stored = otpStore.get(email.toLowerCase());
  if (!stored || stored.used) {
    return res.json({ status: 'failed', message: 'Invalid or expired OTP.' });
  }

  if (Date.now() > stored.expiresAt) {
    otpStore.delete(email.toLowerCase());
    return res.json({ status: 'failed', message: 'OTP expired. Please request a new code.' });
  }

  if (stored.attempts >= MAX_ATTEMPTS) {
    otpStore.delete(email.toLowerCase());
    return res.json({ status: 'failed', message: 'Maximum verification attempts reached.' });
  }

  if (stored.otp !== otp) {
    stored.attempts += 1;
    if (stored.attempts >= MAX_ATTEMPTS) {
      otpStore.delete(email.toLowerCase());
      return res.json({ status: 'failed', message: 'Maximum attempts reached. Request a new OTP.' });
    }
    otpStore.set(email.toLowerCase(), stored);
    return res.json({ status: 'failed', message: 'Invalid OTP. Please try again.' });
  }

  stored.used = true;
  otpStore.delete(email.toLowerCase());
  res.json({ status: 'success', message: 'Verified' });
});

app.listen(PORT, () => {
  console.log(`OTP backend running on http://localhost:${PORT}`);
});
