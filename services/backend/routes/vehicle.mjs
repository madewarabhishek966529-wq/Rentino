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

// @route GET /api/v1/vehicles
router.get('/', async (req, res) => {
  const { status, city, page = 1, limit = 20 } = req.query;
  let where = 'WHERE listing_status = ?';
  let params = [status || 'ACTIVE'];

  if (city) {
    where += ' AND city = ?';
    params.push(city);
  }

  const count = db.prepare(`SELECT COUNT(*) as total FROM vehicles ${where}`).get(...params).total;
  const vehicles = db.prepare(`SELECT * FROM vehicles ${where} ORDER BY created_at DESC LIMIT ? OFFSET ?`).all(...params, Number(limit), (Number(page) - 1) * Number(limit));
  res.json({ success: true, data: { vehicles, total: count, page: Number(page), pages: Math.ceil(count / Number(limit)) } });
});

// @route GET /api/v1/vehicles/:id
router.get('/:id', async (req, res) => {
  const vehicle = db.prepare('SELECT * FROM vehicles WHERE id = ?').get(req.params.id);
  if (!vehicle) {
    return res.status(404).json({ success: false, error: { code: 'VEHICLE_NOT_FOUND', message: 'Vehicle not found' } });
  }
  res.json({ success: true, data: { vehicle } });
});

// @route POST /api/v1/vehicles (owner only)
router.post('/', authenticate, async (req, res) => {
  const ownerId = req.user.userId;
  const {
    make, model, variant, vehicleType, transmission, fuelType,
    seats, city, pickupAddress, pricePerDayPaise, securityDepositPaise,
    imageUrls
  } = req.body;

  if (!make || !model || !vehicleType || !transmission || !fuelType || !seats || !city || !pickupAddress || pricePerDayPaise === undefined) {
    return res.status(400).json({ success: false, error: { code: 'MISSING_FIELDS', message: 'Required fields are missing' } });
  }

  const id = uuidv4();
  const imageUrlsStr = imageUrls && imageUrls.length > 0 ? JSON.stringify(imageUrls) : '[]';
  const result = db.prepare(
    `INSERT INTO vehicles (id, owner_id, make, model, variant, vehicle_type, transmission, fuel_type, seats, city, pickup_address, price_per_day_paise, security_deposit_paise, listing_status, image_urls) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE', ?)`
  ).run(id, ownerId, make, model, variant, vehicleType, transmission, fuelType, seats, city, pickupAddress, pricePerDayPaise, securityDepositPaise, imageUrlsStr);

  const vehicle = db.prepare('SELECT * FROM vehicles WHERE id = ?').get(id);
  res.status(201).json({ success: true, data: { vehicle } });
});

export default router;