import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Calendar, Fuel, MapPin, Search, Users } from 'lucide-react';
import { apiFetch, formatInr, PageResponse, VehicleDto } from '../lib/api';

function toLocalDateTimeInput(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:00`;
}

export function SearchPage() {
  const defaultStart = new Date(Date.now() + 24 * 60 * 60 * 1000);
  const defaultEnd = new Date(Date.now() + 48 * 60 * 60 * 1000);

  const [city, setCity] = useState('');
  const [startLocal, setStartLocal] = useState(toLocalDateTimeInput(defaultStart));
  const [endLocal, setEndLocal] = useState(toLocalDateTimeInput(defaultEnd));
  const [vehicleType, setVehicleType] = useState('');
  const [transmission, setTransmission] = useState('');
  const [fuelType, setFuelType] = useState('');
  const [seats, setSeats] = useState('');
  const [sort, setSort] = useState('pricePerDayPaise,asc');

  const [vehicles, setVehicles] = useState<VehicleDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadVehicles = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const params = new URLSearchParams();
      if (city.trim()) params.set('city', city.trim());
      if (vehicleType) params.set('vehicleType', vehicleType);
      if (transmission) params.set('transmission', transmission);
      if (fuelType) params.set('fuelType', fuelType);
      if (seats) params.set('seats', seats);
      if (startLocal && endLocal) {
        params.set('startAt', new Date(startLocal).toISOString());
        params.set('endAt', new Date(endLocal).toISOString());
      }
      if (sort) params.set('sort', sort);

      const page = await apiFetch<PageResponse<VehicleDto>>(`/vehicles?${params.toString()}`);
      setVehicles(page.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load vehicles.');
    } finally {
      setLoading(false);
    }
  }, [city, vehicleType, transmission, fuelType, seats, startLocal, endLocal, sort]);

  useEffect(() => {
    loadVehicles();
  }, [loadVehicles]);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    loadVehicles();
  };

  return (
    <div className="space-y-8">
      <section className="bg-navy text-white rounded-xl p-6 sm:p-8">
        <div className="max-w-3xl">
          <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight">
            Self-drive cars with verified pricing and availability
          </h1>
          <p className="text-sm sm:text-base text-white/80 mt-2">
            Pick your city and rental window to see cars confirmed available with itemized fees and deposit terms upfront.
          </p>
        </div>

        <form onSubmit={handleSearch} className="mt-6 bg-surface text-ink rounded-xl p-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <div>
            <label htmlFor="search-city" className="block text-xs font-medium text-muted mb-1">City</label>
            <input
              id="search-city"
              type="text"
              value={city}
              onChange={(e) => setCity(e.target.value)}
              placeholder="Mumbai, Delhi..."
              className="input-field text-sm"
            />
          </div>
          <div>
            <label htmlFor="search-start" className="block text-xs font-medium text-muted mb-1">Pickup</label>
            <input
              id="search-start"
              type="datetime-local"
              value={startLocal}
              onChange={(e) => setStartLocal(e.target.value)}
              className="input-field text-sm"
            />
          </div>
          <div>
            <label htmlFor="search-end" className="block text-xs font-medium text-muted mb-1">Return</label>
            <input
              id="search-end"
              type="datetime-local"
              value={endLocal}
              onChange={(e) => setEndLocal(e.target.value)}
              className="input-field text-sm"
            />
          </div>
          <div className="flex items-end">
            <button type="submit" className="btn-primary w-full flex items-center justify-center gap-2 py-2.5 text-sm">
              <Search className="w-4 h-4" aria-hidden="true" />
              <span>Search cars</span>
            </button>
          </div>
        </form>
      </section>

      <section aria-label="Filters" className="card p-4 flex flex-wrap gap-3 items-end justify-between">
        <div className="flex flex-wrap gap-3">
          <div>
            <label htmlFor="filter-type" className="block text-xs font-medium text-muted mb-1">Body type</label>
            <select id="filter-type" value={vehicleType} onChange={(e) => setVehicleType(e.target.value)} className="input-field text-sm">
              <option value="">All types</option>
              <option value="Hatchback">Hatchback</option>
              <option value="Sedan">Sedan</option>
              <option value="SUV">SUV</option>
              <option value="MUV">MUV</option>
            </select>
          </div>
          <div>
            <label htmlFor="filter-transmission" className="block text-xs font-medium text-muted mb-1">Transmission</label>
            <select id="filter-transmission" value={transmission} onChange={(e) => setTransmission(e.target.value)} className="input-field text-sm">
              <option value="">Any</option>
              <option value="Manual">Manual</option>
              <option value="Automatic">Automatic</option>
            </select>
          </div>
          <div>
            <label htmlFor="filter-fuel" className="block text-xs font-medium text-muted mb-1">Fuel</label>
            <select id="filter-fuel" value={fuelType} onChange={(e) => setFuelType(e.target.value)} className="input-field text-sm">
              <option value="">Any</option>
              <option value="Petrol">Petrol</option>
              <option value="Diesel">Diesel</option>
              <option value="EV">EV</option>
            </select>
          </div>
          <div>
            <label htmlFor="filter-seats" className="block text-xs font-medium text-muted mb-1">Min seats</label>
            <select id="filter-seats" value={seats} onChange={(e) => setSeats(e.target.value)} className="input-field text-sm">
              <option value="">Any</option>
              <option value="5">5+ seats</option>
              <option value="7">7+ seats</option>
            </select>
          </div>
        </div>

        <div>
          <label htmlFor="filter-sort" className="block text-xs font-medium text-muted mb-1">Sort by</label>
          <select id="filter-sort" value={sort} onChange={(e) => setSort(e.target.value)} className="input-field text-sm">
            <option value="pricePerDayPaise,asc">Price: low to high</option>
            <option value="pricePerDayPaise,desc">Price: high to low</option>
            <option value="seats,desc">Seats: high to low</option>
          </select>
        </div>
      </section>

      {error && (
        <div role="alert" className="p-4 rounded-xl bg-[#fef3f2] border border-[#fecdca] text-sm text-error">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6" aria-busy="true">
          {[1, 2, 3].map((n) => (
            <div key={n} className="card p-5 space-y-3 animate-pulse">
              <div className="h-40 bg-[#e5e7eb] rounded-lg" />
              <div className="h-5 bg-[#e5e7eb] rounded w-2/3" />
              <div className="h-4 bg-[#e5e7eb] rounded w-1/2" />
            </div>
          ))}
        </div>
      ) : vehicles.length === 0 ? (
        <div className="card p-10 text-center">
          <Calendar className="w-8 h-8 text-muted mx-auto mb-3" aria-hidden="true" />
          <h2 className="text-lg font-semibold text-navy">No matching vehicles available</h2>
          <p className="text-sm text-muted mt-1">Try widening your dates, clearing a filter, or searching another city.</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {vehicles.map((v) => {
            const detailQuery = new URLSearchParams({ startAt: new Date(startLocal).toISOString(), endAt: new Date(endLocal).toISOString() }).toString();
            return (
              <article key={v.id} className="card flex flex-col justify-between">
                <div>
                  <div className="h-44 bg-[#eef2f6] flex items-center justify-center border-b border-[#e5e7eb] overflow-hidden">
                    {v.imageUrls && v.imageUrls.length > 0 ? (
                      <img src={v.imageUrls[0]} alt={`${v.make} ${v.model}`} className="w-full h-full object-cover" />
                    ) : (
                      <div className="text-center px-4">
                        <p className="text-xs uppercase tracking-wider text-muted font-medium">{v.vehicleType}</p>
                        <p className="text-base font-semibold text-navy mt-1">{v.make} {v.model}</p>
                      </div>
                    )}
                  </div>
                  <div className="p-5 space-y-3">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <h2 className="text-lg font-semibold text-navy">
                          {v.make} {v.model} {v.variant || ''}
                        </h2>
                        <p className="text-xs text-muted flex items-center gap-1 mt-0.5">
                          <MapPin className="w-3.5 h-3.5" aria-hidden="true" />
                          <span>{v.city} · {v.pickupAddress}</span>
                        </p>
                      </div>
                    </div>

                    <div className="flex flex-wrap gap-2 text-xs text-muted">
                      <span className="px-2 py-1 rounded bg-warm border border-[#e5e7eb]">{v.transmission}</span>
                      <span className="px-2 py-1 rounded bg-warm border border-[#e5e7eb] flex items-center gap-1">
                        <Fuel className="w-3 h-3" aria-hidden="true" />
                        {v.fuelType}
                      </span>
                      <span className="px-2 py-1 rounded bg-warm border border-[#e5e7eb] flex items-center gap-1">
                        <Users className="w-3 h-3" aria-hidden="true" />
                        {v.seats} seats
                      </span>
                    </div>
                  </div>
                </div>

                <div className="px-5 py-4 border-t border-[#e5e7eb] flex items-center justify-between gap-3 bg-warm/40">
                  <div>
                    <p className="text-lg font-semibold text-ink">{formatInr(v.pricePerDayPaise)}<span className="text-xs font-normal text-muted">/day</span></p>
                    <p className="text-xs text-muted">Deposit: {formatInr(v.securityDepositPaise)}</p>
                  </div>
                  <Link to={`/vehicles/${v.id}?${detailQuery}`} className="btn-primary text-sm">
                    View &amp; quote
                  </Link>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
}
