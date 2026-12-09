import express from 'express';
import db from '../db/init.mjs';
import bcrypt from 'bcryptjs';
import jwt from 'jsonwebtoken';
import { v4 as uuidv4 } from 'uuid';
import { body, validationResult } from 'express-validator';

const router = express.Router();

const validate = (req, res, next) => {
  const errors = validationResult(req);
  if (!errors.isEmpty()) {
    return res.status(400).json({ success: false, error: { code: 'VALIDATION_ERROR', message: errors.array() } });
  }
  next();
};

// @route POST /api/v1/auth/register
router.post(
  '/register',
  [
    body('fullName').trim().notEmpty().withMessage('Full name is required'),
    body('email').isEmail().withMessage('Valid email required').normalizeEmail(),
    body('password').isLength({ min: 6 }).withMessage('Password must be at least 6 characters'),
    body('phone').optional().trim(),
  ],
  validate,
  async (req, res) => {
    const { fullName, email, password, phone } = req.body;
    const existingUser = db.prepare('SELECT id FROM users WHERE email = ?').get(email);
    if (existingUser) {
      return res.status(409).json({ success: false, error: { code: 'EMAIL_EXISTS', message: 'Email already registered' } });
    }
    const saltRounds = 10;
    const passwordHash = await bcrypt.hash(password, saltRounds);
    const userId = uuidv4();
    db.prepare('INSERT INTO users (id, full_name, email, phone, password_hash, status) VALUES (?, ?, ?, ?, ?, ?)').run(userId, fullName, email, phone || null, passwordHash, 'ACTIVE');
    db.prepare('INSERT INTO user_roles (user_id, role) VALUES (?, ?)').run(userId, 'CUSTOMER');
    const accessToken = jwt.sign({ userId, role: 'CUSTOMER' }, process.env.JWT_SECRET, { expiresIn: process.env.JWT_EXPIRES_IN });
    const refreshToken = jwt.sign({ userId, type: 'refresh' }, process.env.JWT_REFRESH_SECRET, { expiresIn: process.env.JWT_REFRESH_EXPIRES_IN });
    db.prepare('INSERT INTO refresh_tokens (token, user_id, created_at) VALUES (?, ?, ?)').run(refreshToken, userId, new Date().toISOString());
    res.status(201).json({ success: true, data: { user: { id: userId, fullName, email, phone, role: 'CUSTOMER' } }, tokens: { accessToken, refreshToken } });
  }
);

// @route POST /api/v1/auth/login
router.post(
  '/login',
  [
    body('email').isEmail().withMessage('Valid email required').normalizeEmail(),
    body('password').notEmpty().withMessage('Password is required'),
  ],
  validate,
  async (req, res) => {
    const { email, password } = req.body;
    const user = db.prepare('SELECT * FROM users WHERE email = ?').get(email);
    if (!user) {
      return res.status(401).json({ success: false, error: { code: 'INVALID_CREDENTIALS', message: 'Invalid email or password' } });
    }
    const validPassword = await bcrypt.compare(password, user.password_hash);
    if (!validPassword) {
      return res.status(401).json({ success: false, error: { code: 'INVALID_CREDENTIALS', message: 'Invalid email or password' } });
    }
    if (user.status !== 'ACTIVE') {
      return res.status(403).json({ success: false, error: { code: 'ACCOUNT_DISABLED', message: 'Account is disabled' } });
    }
    const accessToken = jwt.sign({ userId: user.id, role: user.role }, process.env.JWT_SECRET, { expiresIn: process.env.JWT_EXPIRES_IN });
    const refreshToken = jwt.sign({ userId: user.id, type: 'refresh' }, process.env.JWT_REFRESH_SECRET, { expiresIn: process.env.JWT_REFRESH_EXPIRES_IN });
    db.prepare('INSERT INTO refresh_tokens (token, user_id, created_at) VALUES (?, ?, ?)').run(refreshToken, user.id, new Date().toISOString());
    db.prepare('DELETE FROM refresh_tokens WHERE user_id = ?').run(user.id);
    res.json({ success: true, data: { user: { id: user.id, fullName: user.full_name, email: user.email, phone: user.phone, role: user.role } }, tokens: { accessToken, refreshToken } });
  }
);

// @route POST /api/v1/auth/refresh
router.post(
  '/refresh',
  [body('refreshToken').notEmpty().withMessage('Refresh token required')],
  validate,
  (req, res) => {
    const { refreshToken } = req.body;
    try {
      const payload = jwt.verify(refreshToken, process.env.JWT_REFRESH_SECRET);
      const tokenRecord = db.prepare('SELECT * FROM refresh_tokens WHERE token = ?').get(refreshToken);
      if (!tokenRecord) {
        return res.status(401).json({ success: false, error: { code: 'INVALID_TOKEN', message: 'Invalid refresh token' } });
      }
      const newAccessToken = jwt.sign({ userId: payload.userId, role: 'CUSTOMER' }, process.env.JWT_SECRET, { expiresIn: process.env.JWT_EXPIRES_IN });
      res.json({ success: true, data: { accessToken: newAccessToken } });
    } catch (error) {
      res.status(401).json({ success: false, error: { code: 'INVALID_TOKEN', message: 'Invalid or expired refresh token' } });
    }
  }
);

// @route POST /api/v1/auth/logout
router.post('/logout', (req, res) => {
  res.json({ success: true, data: { message: 'Logged out successfully' } });
});

export default router;