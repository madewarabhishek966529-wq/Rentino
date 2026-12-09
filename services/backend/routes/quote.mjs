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
}

// @route POST /api/v1/quotes
router.post('/', authenticate, async (req, res) => {
  const customerId = req.user.userId;
  const { vehicleId, startAt, endAt } = req.body;

  if (!vehicleId || !startAt || !endAt) {
    return res.status(400).json({ success: false, error: { code: 'MISSING_FIELDS', message: 'vehicleId, startAt, endAt are required' } });
  }

  // Check vehicle exists and is available
  const vehicle = db.prepare('SELECT * FROM vehicles WHERE id = ? AND listing_status = ?').get(vehicleId, 'ACTIVE');
  if (!vehicle) {
    return res.status(404).json({ success: false, error: { code: 'VEHICLE_NOT_FOUND', message: 'Vehicle not found or not available' } });
  }

  // Calculate quote (simple pricing: pricePerDay * days)
  const start = new Date(startAt);
  const end = new Date(endAt);
  const days = Math.ceil((end - start) / (1000 * 60 * 60 * 24));
  const subtotalPaise = vehicle.price_per_day_paise * days;
  const feesPaise = Math.round(subtotalPaise * 0.1); // 10% fees
  const taxPaise = Math.round(subtotalPaise * 0.18); // 18% tax
  const depositPaise = vehicle.security_deposit_paise;
  const totalPaise = subtotalPaise + feesPaise + taxPaise + depositPaise;

  const id = uuidv4();
  db.prepare(
    `INSERT INTO quotes (id, vehicle_id, customer_id, start_at, end_at, subtotal_paise, fees_paise, tax_paise, deposit_paise, total_paise, currency, status, expires_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`
  ).run(id, vehicleId, customerId, startAt, endAt, subtotalPaise, feesPaise, taxPaise, depositPaise, 'INR', 'PENDING', new Date(Date.now() + 30 * 60 * 1000).toISOString());

  res.json({ success: true, data: { quoteId: id, vehicleId, startAt, endAt, subtotalPaise, feesPaise, taxPaise, depositPaise, totalPaise, currency: 'INR', status: 'PENDING', expiresAt: new Date(Date.now() + 30 * 60 * 1000).toISOString() } });
});

// @route GET /api/v1/quotes/my-quotes (customer's quotes)
router.get('/my-quotes', authenticate, (req, res) => {
  const quotes = db.prepare(`SELECT q.*, v.make, v.model FROM quotes q LEFT JOIN vehicles v ON q.vehicle_id = v.id WHERE q.customer_id = ? ORDER BY q.created_at DESC`).all(req.user.userId);
  res.json({ success: true, data: { quotes } });
});

export default router;