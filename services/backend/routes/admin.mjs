import express from 'express';
import db from '../db/init.mjs';
import jwt from 'jsonwebtoken';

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

// Helper: authorize roles
const authorize = (...roles) => {
  return (req, res, next) => {
    if (!req.user || !roles.includes(req.user.role)) {
      return res.status(403).json({ success: false, error: { code: 'FORBIDDEN', message: 'Insufficient permissions' } });
    }
    next();
  };
};

// @route GET /api/v1/admin/users
router.get('/users', authenticate, authorize('ADMIN'), (req, res) => {
  const users = db.prepare(`SELECT id, full_name, email, phone, status, created_at FROM users ORDER BY created_at DESC`).all();
  res.json({ success: true, data: { users } });
});

// @route PATCH /api/v1/admin/users/:id/status
router.patch('/users/:id/status', authenticate, authorize('ADMIN'), async (req, res) => {
  const { id } = req.params;
  const { status } = req.body;
  if (!status || !['ACTIVE', 'SUSPENDED', 'DELETED'].includes(status)) {
    return res.status(400).json({ success: false, error: { code: 'VALIDATION_ERROR', message: 'Valid status required (ACTIVE, SUSPENDED, DELETED)' } });
  }
  const result = db.prepare('UPDATE users SET status = ? WHERE id = ?').run(status, id);
  if (result.changes === 0) {
    return res.status(404).json({ success: false, error: { code: 'USER_NOT_FOUND', message: 'User not found' } });
  }
  res.json({ success: true, data: { message: 'User status updated successfully' } });
});

// @route GET /api/v1/admin/vehicles
router.get('/vehicles', authenticate, authorize('ADMIN'), (req, res) => {
  const vehicles = db.prepare(`SELECT v.*, u.full_name as ownerName FROM vehicles v LEFT JOIN users u ON v.owner_id = u.id ORDER BY v.created_at DESC`).all();
  res.json({ success: true, data: { vehicles } });
});

// @route GET /api/v1/admin/bookings
router.get('/bookings', authenticate, authorize('ADMIN'), (req, res) => {
  const bookings = db.prepare(`SELECT b.*, v.make, v.model, u.full_name as customerName FROM bookings b LEFT JOIN vehicles v ON b.vehicle_id = v.id LEFT JOIN users u ON b.customer_id = u.id ORDER BY b.created_at DESC`).all();
  res.json({ success: true, data: { bookings } });
});

// @route PATCH /api/v1/admin/bookings/:id/status
router.patch('/bookings/:id/status', authenticate, authorize('ADMIN'), async (req, res) => {
  const { id } = req.params;
  const { status } = req.body;
  if (!status || !['CONFIRMED', 'COMPLETED', 'CANCELLED'].includes(status)) {
    return res.status(400).json({ success: false, error: { code: 'VALIDATION_ERROR', message: 'Valid status required (CONFIRMED, COMPLETED, CANCELLED)' } });
  }
  const result = db.prepare('UPDATE bookings SET status = ? WHERE id = ?').run(status, id);
  if (result.changes === 0) {
    return res.status(404).json({ success: false, error: { code: 'BOOKING_NOT_FOUND', message: 'Booking not found' } });
  }
  res.json({ success: true, data: { message: 'Booking status updated successfully' } });
});

export default router;