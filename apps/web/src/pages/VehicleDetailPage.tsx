import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, MapPin, ShieldCheck } from 'lucide-react';
import { apiFetch, ApiRequestError, BookingResponse, formatInr, QuoteResponse, VehicleDto } from '../lib/api';
import { useAuth } from '../context/AuthContext';

function toLocalInput(iso: string | null, fallbackOffsetHours: number): string {
  const date = iso ? new Date(iso) : new Date(Date.now() + fallbackOffsetHours * 3600 * 1000);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:00`;
}

export function VehicleDetailPage() {
  const { vehicleId } = useParams<{ vehicleId: string }>();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { isAuthenticated } = useAuth();

  const [vehicle, setVehicle] = useState<VehicleDto | null>(null);
  const [startLocal, setStartLocal] = useState(() => toLocalInput(searchParams.get('startAt'), 24));
  const [endLocal, setEndLocal] = useState(() => toLocalInput(searchParams.get('endAt'), 48));
  const [quote, setQuote] = useState<QuoteResponse | null>(null);
  const [available, setAvailable] = useState<boolean | null>(null);
  const [loading, setLoading] = useState(true);
  const [quoting, setQuoting] = useState(false);
  const [bookingLoading, setBookingLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!vehicleId) return;
    setLoading(true);
    apiFetch<VehicleDto>(`/vehicles/${vehicleId}`)
      .then(setVehicle)
      .catch((err) => setError(err instanceof Error ? err.message : 'Vehicle not found'))
      .finally(() => setLoading(false));
  }, [vehicleId]);

  const handleCheckAndQuote = async () => {
    if (!vehicleId) return;
    setError(null);
    setQuoting(true);
    try {
      const startAt = new Date(startLocal).toISOString();
      const endAt = new Date(endLocal).toISOString();
      const avail = await apiFetch<{ available: boolean }>('/availability/check', {
        method: 'POST',
        body: JSON.stringify({ vehicleId, startAt, endAt }),
      });
      setAvailable(avail.available);
      if (!avail.available) {
        setQuote(null);
        setError('This vehicle has a booking or blackout overlapping your selected dates.');
        return;
      }
      if (isAuthenticated) {
        const q = await apiFetch<QuoteResponse>('/quotes', {
          method: 'POST',
          body: JSON.stringify({ vehicleId, startAt, endAt }),
        });
        setQuote(q);
      }
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : 'Could not generate quote.');
    } finally {
      setQuoting(false);
    }
  };

  const handleBook = async () => {
    if (!quote) return;
    setBookingLoading(true);
    setError(null);
    try {
      const idempotencyKey = `web-${quote.quoteId}-${Date.now()}`;
      const booking = await apiFetch<BookingResponse>('/bookings', {
        method: 'POST',
        body: JSON.stringify({ quoteId: quote.quoteId, idempotencyKey }),
      });
      navigate(`/bookings?highlight=${booking.id}`);
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : 'Could not create booking.');
    } finally {
      setBookingLoading(false);
    }
  };

  if (loading) {
    return <div className="card p-8 animate-pulse h-64" />;
  }

  if (!vehicle) {
    return (
      <div className="card p-8 text-center">
        <p className="text-error font-medium">{error || 'Vehicle not found'}</p>
        <Link to="/" className="btn-outline inline-block mt-4 text-sm">Back to search</Link>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <Link to="/" className="inline-flex items-center gap-1.5 text-sm text-muted hover:text-ink">
        <ArrowLeft className="w-4 h-4" aria-hidden="true" />
        <span>Back to search</span>
      </Link>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        <div className="lg:col-span-2 space-y-6">
          <div className="card overflow-hidden">
            <div className="h-64 sm:h-80 bg-[#eef2f6] flex items-center justify-center">
              {vehicle.imageUrls?.length > 0 ? (
                <img src={vehicle.imageUrls[0]} alt={`${vehicle.make} ${vehicle.model}`} className="w-full h-full object-cover" />
              ) : (
                <div className="text-center">
                  <p className="text-xs uppercase tracking-wider text-muted">{vehicle.vehicleType}</p>
                  <p className="text-2xl font-semibold text-navy mt-1">{vehicle.make} {vehicle.model}</p>
                </div>
              )}
            </div>
            <div className="p-6">
              <h1 className="text-2xl font-semibold text-navy">
                {vehicle.make} {vehicle.model} {vehicle.variant || ''}
              </h1>
              <p className="text-sm text-muted flex items-center gap-1.5 mt-1">
                <MapPin className="w-4 h-4" aria-hidden="true" />
                <span>{vehicle.pickupAddress}, {vehicle.city}</span>
              </p>

              <dl className="grid grid-cols-2 sm:grid-cols-4 gap-4 mt-6 pt-6 border-t border-[#e5e7eb] text-sm">
                <div>
                  <dt className="text-muted">Type</dt>
                  <dd className="font-medium mt-0.5">{vehicle.vehicleType}</dd>
                </div>
                <div>
                  <dt className="text-muted">Transmission</dt>
                  <dd className="font-medium mt-0.5">{vehicle.transmission}</dd>
                </div>
                <div>
                  <dt className="text-muted">Fuel</dt>
                  <dd className="font-medium mt-0.5">{vehicle.fuelType}</dd>
                </div>
                <div>
                  <dt className="text-muted">Seats</dt>
                  <dd className="font-medium mt-0.5">{vehicle.seats}</dd>
                </div>
              </dl>
            </div>
          </div>

          <section className="card p-6 space-y-3">
            <h2 className="text-lg font-semibold text-navy flex items-center gap-2">
              <ShieldCheck className="w-5 h-5 text-teal" aria-hidden="true" />
              <span>Rental policies &amp; terms</span>
            </h2>
            <ul className="text-sm text-muted space-y-2 list-disc pl-5">
              <li>Self-drive rental. Valid driving licence required at pickup handover.</li>
              <li>250 km/day mileage allowance; fuel policy is same-to-same level.</li>
              <li>60-minute buffer between bookings for inspection and cleaning.</li>
              <li>Free rental cancellation up to 24 hours before pickup; 50% rental fee within 24 hours.</li>
              <li>Refundable security deposit: {formatInr(vehicle.securityDepositPaise)}.</li>
            </ul>
          </section>
        </div>

        <aside className="card p-6 h-fit space-y-4">
          <div className="flex items-baseline justify-between">
            <p className="text-2xl font-semibold text-navy">{formatInr(vehicle.pricePerDayPaise)}<span className="text-sm font-normal text-muted">/day</span></p>
            <span className="text-xs text-muted">Deposit {formatInr(vehicle.securityDepositPaise)}</span>
          </div>

          <div className="space-y-3 pt-2">
            <div>
              <label htmlFor="quote-start" className="block text-xs font-medium text-muted mb-1">Pickup date &amp; time</label>
              <input id="quote-start" type="datetime-local" value={startLocal} onChange={(e) => setStartLocal(e.target.value)} className="input-field text-sm" />
            </div>
            <div>
              <label htmlFor="quote-end" className="block text-xs font-medium text-muted mb-1">Return date &amp; time</label>
              <input id="quote-end" type="datetime-local" value={endLocal} onChange={(e) => setEndLocal(e.target.value)} className="input-field text-sm" />
            </div>
          </div>

          {error && (
            <div role="alert" className="p-3 rounded-lg bg-[#fef3f2] border border-[#fecdca] text-xs text-error">
              {error}
            </div>
          )}

          {available && !isAuthenticated && (
            <div className="p-3 rounded-lg bg-[#ecfdf3] border border-[#abefc6] text-xs text-success">
              Available for selected dates. <Link to="/login" className="underline font-medium">Sign in</Link> to lock a quote and book.
            </div>
          )}

          <button type="button" onClick={handleCheckAndQuote} disabled={quoting} className="btn-outline w-full text-sm py-2.5">
            {quoting ? 'Checking...' : isAuthenticated ? 'Check availability & quote' : 'Check availability'}
          </button>

          {quote && (
            <div className="pt-4 border-t border-[#e5e7eb] space-y-3">
              <div className="flex items-center gap-1.5 text-xs font-medium text-success">
                <CheckCircle2 className="w-4 h-4" aria-hidden="true" />
                <span>Quote locked for 15 minutes</span>
              </div>
              <dl className="space-y-2 text-sm">
                {quote.priceItems.map((item) => (
                  <div
                    key={item.label}
                    className={`flex justify-between ${item.itemType === 'total' ? 'pt-2 border-t border-[#e5e7eb] font-semibold text-navy' : 'text-muted'}`}
                  >
                    <dt>{item.label}</dt>
                    <dd>{formatInr(item.amountPaise)}</dd>
                  </div>
                ))}
              </dl>
              <button type="button" onClick={handleBook} disabled={bookingLoading} className="btn-primary w-full py-2.5 text-sm">
                {bookingLoading ? 'Creating booking...' : 'Confirm & proceed to payment'}
              </button>
            </div>
          )}
        </aside>
      </div>
    </div>
  );
}
