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

// Helper: verify ownership
const verifyOwnership = (req, res, next) => {
  const vehicleId = req.params.vehicleId || req.body.vehicleId;
  const vehicle = db.prepare('SELECT * FROM vehicles WHERE id = ?').get(vehicleId);
  if (!vehicle) {
    return res.status(404).json({ success: false, error: { code: 'VEHICLE_NOT_FOUND', message: 'Vehicle not found' } });
  }
  if (vehicle.owner_id !== req.user.userId) {
    return res.status(403).json({ success: false, error: { code: 'FORBIDDEN', message: 'Not owner of this vehicle' } });
  }
  req.vehicle = vehicle;
  next();
};

// @route GET /api/v1/owner/vehicles
router.get('/vehicles', authenticate, async (req, res) => {
  const vehicles = db.prepare(`SELECT * FROM vehicles WHERE owner_id = ? ORDER BY created_at DESC`).all(req.user.userId);
  res.json({ success: true, data: { vehicles } });
});

// @route GET /api/v1/owner/vehicles/:vehicleId
router.get('/vehicles/:vehicleId', authenticate, verifyOwnership, (req, res) => {
  res.json({ success: true, data: { vehicle: req.vehicle } });
});

// @route PATCH /api/v1/owner/vehicles/:vehicleId
router.patch('/vehicles/:vehicleId', authenticate, verifyOwnership, async (req, res) => {
  const { vehicleId } = req.params;
  const { make, model, variant, vehicleType, transmission, fuelType, seats, city, pickupAddress, pricePerDayPaise, securityDepositPaise, listingStatus } = req.body;
  const updateFields = {};
  if (make !== undefined) updateFields.make = make;
  if (model !== undefined) updateFields.model = model;
  if (variant !== undefined) updateFields.variant = variant;
  if (vehicleType !== undefined) updateFields.vehicle_type = vehicleType;
  if (transmission !== undefined) updateFields.transmission = transmission;
  if (fuelType !== undefined) updateFields.fuel_type = fuelType;
  if (seats !== undefined) updateFields.seats = seats;
  if (city !== undefined) updateFields.city = city;
  if (pickupAddress !== undefined) updateFields.pickup_address = pickupAddress;
  if (pricePerDayPaise !== undefined) updateFields.price_per_day_paise = pricePerDayPaise;
  if (securityDepositPaise !== undefined) updateFields.security_deposit_paise = securityDepositPaise;
  if (listingStatus !== undefined) updateFields.listing_status = listingStatus;

  const result = db.prepare('UPDATE vehicles SET ? WHERE id = ?').run(updateFields, vehicleId);
  if (result.changes === 0) {
    return res.status(404).json({ success: false, error: { code: 'VEHICLE_NOT_FOUND', message: 'Vehicle not found' } });
  }
  const vehicle = db.prepare('SELECT * FROM vehicles WHERE id = ?').get(vehicleId);
  res.json({ success: true, data: { vehicle } });
});

// @route DELETE /api/v1/owner/vehicles/:vehicleId
router.delete('/vehicles/:vehicleId', authenticate, verifyOwnership, (req, res) => {
  db.prepare('UPDATE vehicles SET listing_status = ? WHERE id = ?').run('DELETED', req.params.vehicleId);
  res.json({ success: true, data: { message: 'Vehicle deactivated successfully' } });
});

// @route GET /api/v1/owner/bookings
router.get('/bookings', authenticate, async (req, res) => {
  const bookings = db.prepare(`SELECT b.*, v.make, v.model FROM bookings b LEFT JOIN vehicles v ON b.vehicle_id = v.id WHERE v.owner_id = ? ORDER BY b.created_at DESC`).all(req.user.userId);
  res.json({ success: true, data: { bookings } });
});

export default router;