import React, { useCallback, useEffect, useState } from 'react';
import { apiFetch, ApiRequestError, BookingResponse, formatInr, PageResponse, VehicleDto } from '../lib/api';
import { useAuth } from '../context/AuthContext';

export function OwnerPage() {
  const { refreshUser } = useAuth();
  const [hasProfile, setHasProfile] = useState<boolean | null>(null);
  const [profileStatus, setProfileStatus] = useState<string>('');
  const [payoutRef, setPayoutRef] = useState('');
  const [vehicles, setVehicles] = useState<VehicleDto[]>([]);
  const [bookings, setBookings] = useState<BookingResponse[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  const [form, setForm] = useState({
    make: '',
    model: '',
    variant: '',
    vehicleType: 'SUV',
    transmission: 'Automatic',
    fuelType: 'Petrol',
    seats: 5,
    city: 'Mumbai',
    pickupAddress: '',
    pricePerDayRupees: 2000,
    depositRupees: 3000,
  });

  const loadOwnerData = useCallback(async () => {
    setError(null);
    try {
      const profile = await apiFetch<{ verificationStatus: string }>('/owner/profile');
      setHasProfile(true);
      setProfileStatus(profile.verificationStatus);
      const [vList, bPage] = await Promise.all([
        apiFetch<VehicleDto[]>('/owner/vehicles'),
        apiFetch<PageResponse<BookingResponse>>('/owner/bookings'),
      ]);
      setVehicles(vList);
      setBookings(bPage.content);
    } catch (err) {
      if (err instanceof ApiRequestError && (err.status === 404 || err.status === 403)) {
        setHasProfile(false);
      } else {
        setError(err instanceof Error ? err.message : 'Unable to load owner portal.');
      }
    }
  }, []);

  useEffect(() => {
    loadOwnerData();
  }, [loadOwnerData]);

  const handleOnboard = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      await apiFetch('/owner/profile', {
        method: 'POST',
        body: JSON.stringify({ payoutProviderRef: payoutRef }),
      });
      await refreshUser();
      setMessage('Owner profile submitted for verification. You can now add vehicles.');
      await loadOwnerData();
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : 'Failed to create owner profile.');
    }
  };

  const handleAddVehicle = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setMessage(null);
    try {
      await apiFetch('/owner/vehicles', {
        method: 'POST',
        body: JSON.stringify({
          make: form.make,
          model: form.model,
          variant: form.variant || undefined,
          vehicleType: form.vehicleType,
          transmission: form.transmission,
          fuelType: form.fuelType,
          seats: Number(form.seats),
          city: form.city,
          pickupAddress: form.pickupAddress,
          pricePerDayPaise: Math.round(Number(form.pricePerDayRupees) * 100),
          securityDepositPaise: Math.round(Number(form.depositRupees) * 100),
        }),
      });
      setMessage('Vehicle submitted with status PENDING_REVIEW.');
      setForm((f) => ({ ...f, make: '', model: '', variant: '', pickupAddress: '' }));
      await loadOwnerData();
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : 'Failed to create vehicle.');
    }
  };

  const handleInspection = async (bookingId: string, type: 'PICKUP' | 'RETURN') => {
    setError(null);
    setMessage(null);
    try {
      await apiFetch(`/bookings/${bookingId}/inspections?type=${type}&odometerKm=25000&fuelLevel=FULL`, {
        method: 'POST',
      });
      setMessage(`${type} inspection recorded.`);
      await loadOwnerData();
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : 'Could not record inspection.');
    }
  };

  if (hasProfile === null) {
    return <div className="card p-8 animate-pulse h-48" />;
  }

  if (!hasProfile) {
    return (
      <div className="max-w-lg mx-auto card p-6 sm:p-8">
        <h1 className="text-2xl font-semibold text-navy">Owner onboarding</h1>
        <p className="text-sm text-muted mt-1">
          Submit your payout reference to activate your owner workspace and publish vehicles.
        </p>
        {error && <div role="alert" className="mt-4 p-3 rounded-lg bg-[#fef3f2] text-sm text-error">{error}</div>}
        <form onSubmit={handleOnboard} className="mt-6 space-y-4">
          <div>
            <label htmlFor="payout-ref" className="block text-sm font-medium text-ink mb-1">Payout reference / UPI / Razorpay account ref</label>
            <input
              id="payout-ref"
              type="text"
              required
              value={payoutRef}
              onChange={(e) => setPayoutRef(e.target.value)}
              className="input-field"
              placeholder="rzp_acc_demo_001"
            />
          </div>
          <button type="submit" className="btn-primary w-full py-2.5">Create owner profile</button>
        </form>
      </div>
    );
  }

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-navy">Owner portal</h1>
          <p className="text-sm text-muted mt-1">Verification status: <strong>{profileStatus}</strong></p>
        </div>
      </div>

      {error && <div role="alert" className="p-4 rounded-xl bg-[#fef3f2] border border-[#fecdca] text-sm text-error">{error}</div>}
      {message && <div role="status" className="p-4 rounded-xl bg-[#ecfdf3] border border-[#abefc6] text-sm text-success">{message}</div>}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8">
        <section className="card p-6">
          <h2 className="text-lg font-semibold text-navy mb-4">Add vehicle listing</h2>
          <form onSubmit={handleAddVehicle} className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label htmlFor="v-make" className="block text-xs font-medium text-muted mb-1">Make</label>
              <input id="v-make" required value={form.make} onChange={(e) => setForm({ ...form, make: e.target.value })} className="input-field text-sm" placeholder="Hyundai" />
            </div>
            <div>
              <label htmlFor="v-model" className="block text-xs font-medium text-muted mb-1">Model</label>
              <input id="v-model" required value={form.model} onChange={(e) => setForm({ ...form, model: e.target.value })} className="input-field text-sm" placeholder="Creta" />
            </div>
            <div>
              <label htmlFor="v-type" className="block text-xs font-medium text-muted mb-1">Type</label>
              <select id="v-type" value={form.vehicleType} onChange={(e) => setForm({ ...form, vehicleType: e.target.value })} className="input-field text-sm">
                <option value="Hatchback">Hatchback</option>
                <option value="Sedan">Sedan</option>
                <option value="SUV">SUV</option>
                <option value="MUV">MUV</option>
              </select>
            </div>
            <div>
              <label htmlFor="v-trans" className="block text-xs font-medium text-muted mb-1">Transmission</label>
              <select id="v-trans" value={form.transmission} onChange={(e) => setForm({ ...form, transmission: e.target.value })} className="input-field text-sm">
                <option value="Automatic">Automatic</option>
                <option value="Manual">Manual</option>
              </select>
            </div>
            <div>
              <label htmlFor="v-fuel" className="block text-xs font-medium text-muted mb-1">Fuel</label>
              <select id="v-fuel" value={form.fuelType} onChange={(e) => setForm({ ...form, fuelType: e.target.value })} className="input-field text-sm">
                <option value="Petrol">Petrol</option>
                <option value="Diesel">Diesel</option>
                <option value="EV">EV</option>
              </select>
            </div>
            <div>
              <label htmlFor="v-seats" className="block text-xs font-medium text-muted mb-1">Seats</label>
              <input id="v-seats" type="number" min={1} max={20} required value={form.seats} onChange={(e) => setForm({ ...form, seats: Number(e.target.value) })} className="input-field text-sm" />
            </div>
            <div>
              <label htmlFor="v-city" className="block text-xs font-medium text-muted mb-1">City</label>
              <input id="v-city" required value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} className="input-field text-sm" />
            </div>
            <div>
              <label htmlFor="v-price" className="block text-xs font-medium text-muted mb-1">Price/day (INR)</label>
              <input id="v-price" type="number" min={0} required value={form.pricePerDayRupees} onChange={(e) => setForm({ ...form, pricePerDayRupees: Number(e.target.value) })} className="input-field text-sm" />
            </div>
            <div className="sm:col-span-2">
              <label htmlFor="v-addr" className="block text-xs font-medium text-muted mb-1">Pickup address</label>
              <input id="v-addr" required value={form.pickupAddress} onChange={(e) => setForm({ ...form, pickupAddress: e.target.value })} className="input-field text-sm" placeholder="Bandra West, Mumbai" />
            </div>
            <div className="sm:col-span-2">
              <button type="submit" className="btn-primary w-full text-sm py-2.5">Submit listing for review</button>
            </div>
          </form>
        </section>

        <section className="space-y-4">
          <h2 className="text-lg font-semibold text-navy">My vehicles ({vehicles.length})</h2>
          {vehicles.length === 0 ? (
            <div className="card p-6 text-sm text-muted">No vehicles added yet.</div>
          ) : (
            <div className="space-y-3">
              {vehicles.map((v) => (
                <div key={v.id} className="card p-4 flex items-center justify-between gap-3">
                  <div>
                    <p className="font-medium text-navy">{v.make} {v.model}</p>
                    <p className="text-xs text-muted">{v.city} · {formatInr(v.pricePerDayPaise)}/day</p>
                  </div>
                  <span className="text-xs font-medium px-2.5 py-1 rounded-full bg-warm border border-[#e5e7eb]">
                    {v.listingStatus}
                  </span>
                </div>
              ))}
            </div>
          )}

          <h2 className="text-lg font-semibold text-navy pt-4">Fleet bookings ({bookings.length})</h2>
          {bookings.length === 0 ? (
            <div className="card p-6 text-sm text-muted">No bookings on your fleet yet.</div>
          ) : (
            <div className="space-y-3">
              {bookings.map((b) => (
                <div key={b.id} className="card p-4 flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <p className="text-sm font-medium text-navy">{b.status} · {formatInr(b.totalPaise)}</p>
                    <p className="text-xs text-muted">{new Date(b.startAt).toLocaleDateString()} – {new Date(b.endAt).toLocaleDateString()}</p>
                  </div>
                  <div className="flex gap-2">
                    {b.status === 'CONFIRMED' && (
                      <button type="button" onClick={() => handleInspection(b.id, 'PICKUP')} className="btn-primary text-xs">
                        Record pickup
                      </button>
                    )}
                    {b.status === 'ACTIVE' && (
                      <button type="button" onClick={() => handleInspection(b.id, 'RETURN')} className="btn-outline text-xs">
                        Record return
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
