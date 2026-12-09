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

// @route POST /api/v1/bookings
router.post('/', authenticate, async (req, res) => {
  const customerId = req.user.userId;
  const { quoteId, vehicleId, startAt, endAt, idempotencyKey } = req.body;

  if (!quoteId || !vehicleId || !startAt || !endAt) {
    return res.status(400).json({ success: false, error: { code: 'MISSING_FIELDS', message: 'quoteId, vehicleId, startAt, endAt are required' } });
  }

  // Verify quote belongs to customer and is valid
  const quote = db.prepare('SELECT * FROM quotes WHERE id = ? AND customer_id = ?').get(quoteId, customerId);
  if (!quote) {
    return res.status(404).json({ success: false, error: { code: 'QUOTE_NOT_FOUND', message: 'Quote not found or not owned by customer' } });
  }
  if (quote.status !== 'PENDING') {
    return res.status(400).json({ success: false, error: { code: 'QUOTE_EXPIRED', message: 'Quote is no longer valid' } });
  }
  if (new Date() > new Date(quote.expires_at)) {
    return res.status(400).json({ success: false, error: { code: 'QUOTE_EXPIRED', message: 'Quote has expired' } });
  }

  // Check vehicle availability
  const bookingConflict = db.prepare(
    `SELECT * FROM bookings WHERE vehicle_id = ? AND status IN ('CONFIRMED', 'ACTIVE') AND (
      (starts_at <= ? AND ends_at >= ?) OR
      (starts_at >= ? AND starts_at <= ?) OR
      (ends_at >= ? AND ends_at <= ?)
    )`
  ).get(vehicleId, endAt, startAt, startAt, endAt, endAt, startAt);

  if (bookingConflict) {
    return res.status(409).json({ success: false, error: { code: 'VEHICLE_UNAVAILABLE', message: 'Vehicle is not available for the requested dates' } });
  }

  // Create booking
  const id = uuidv4();
  // Calculate total from quote data
  const totalPaise = quote.total_paise;
  const subtotalPaise = quote.subtotal_paise;
  const feesPaise = quote.fees_paise;
  const taxPaise = quote.tax_paise;
  const depositPaise = quote.deposit_paise;

  db.prepare(
    `INSERT INTO bookings (id, customer_id, vehicle_id, starts_at, ends_at, status, currency, subtotal_paise, fees_paise, tax_paise, deposit_paise, total_paise, idempotency_key, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`
  ).run(id, customerId, vehicleId, startAt, endAt, 'CONFIRMED', 'INR', subtotalPaise, feesPaise, taxPaise, depositPaise, idempotencyKey, new Date().toISOString());

  // Update quote status
  db.prepare('UPDATE quotes SET status = ? WHERE id = ?').run('CONFIRMED', quoteId);

  res.json({ success: true, data: { bookingId: id, quoteId, vehicleId, startAt, endAt, status: 'CONFIRMED', totalPaise, currency: 'INR' } });
});

// @route GET /api/v1/bookings/my-bookings
router.get('/my-bookings', authenticate, (req, res) => {
  const bookings = db.prepare(`SELECT b.*, v.make, v.model FROM bookings b LEFT JOIN vehicles v ON b.vehicle_id = v.id WHERE b.customer_id = ? ORDER BY b.created_at DESC`).all(req.user.userId);
  res.json({ success: true, data: { bookings } });
});

// @route GET /api/v1/bookings/:id
router.get('/:id', authenticate, (req, res) => {
  const booking = db.prepare(`SELECT b.*, v.make, v.model FROM bookings b LEFT JOIN vehicles v ON b.vehicle_id = v.id WHERE b.id = ?`).get(req.params.id);
  if (!booking) {
    return res.status(404).json({ success: false, error: { code: 'BOOKING_NOT_FOUND', message: 'Booking not found' } });
  }
  res.json({ success: true, data: { booking } });
});

export default router;