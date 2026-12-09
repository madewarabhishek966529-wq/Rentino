import express from 'express';
import db from '../db/init.mjs';
import jwt from 'jsonwebtoken';
import { body, validationResult } from 'express-validator';

const router = express.Router();

// Helper: authenticate token
const authenticate = (req, res, next) => {
  const authHeader = req.headers.authorization;
  if (!authHeader || !authHeader.startsWith('Bearer ')) {
    return res.status(401).json({ success: false, error: { code: 'UNAUTHORIZED', message: 'Missing or invalid token' } });
  }
  const token = authHeader.substring(7);
  try {
    const payload = jwt.verify(token, process.env.JWT_SECRET);
    req.user = payload;
    next();
  } catch (error) {
    res.status(401).json({ success: false, error: { code: 'UNAUTHORIZED', message: 'Invalid or expired token' } });
  }
};

// @route GET /api/v1/users/me
router.get('/me', authenticate, (req, res) => {
  const user = db.prepare('SELECT id, full_name, email, phone, status FROM users WHERE id = ?').get(req.user.userId);
  if (!user) {
    return res.status(404).json({ success: false, error: { code: 'USER_NOT_FOUND', message: 'User not found' } });
  }
  res.json({ success: true, data: { user } });
});

// @route PATCH /api/v1/users/me
router.patch('/me', authenticate, [
  body('fullName').optional().trim(),
  body('phone').optional().trim(),
], (req, res) => {
  const { fullName, phone } = req.body;
  const updateFields = {};
  if (fullName !== undefined) updateFields.full_name = fullName;
  if (phone !== undefined) updateFields.phone = phone;
  const result = db.prepare('UPDATE users SET ? WHERE id = ?').run(updateFields, req.user.userId);
  if (result.changes === 0) {
    return res.status(404).json({ success: false, error: { code: 'USER_NOT_FOUND', message: 'User not found' } });
  }
  const user = db.prepare('SELECT id, full_name, email, phone, status FROM users WHERE id = ?').get(req.user.userId);
  res.json({ success: true, data: { user } });
});

export default router;