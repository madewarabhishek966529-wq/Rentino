export const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api/v1';

export interface ApiError {
  code: string;
  message: string;
  fieldErrors?: Record<string, string>;
  traceId?: string;
}

export class ApiRequestError extends Error {
  status: number;
  code: string;

  constructor(status: number, code: string, message: string) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

export function formatInr(paise: number): string {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(paise / 100);
}

let refreshInFlight: Promise<boolean> | null = null;

async function tryRefreshToken(): Promise<boolean> {
  const refreshToken = localStorage.getItem('rentigo_refresh_token');
  if (!refreshToken) return false;
  if (!refreshInFlight) {
    refreshInFlight = (async () => {
      try {
        const res = await fetch(`${API_BASE}/auth/refresh`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ refreshToken }),
        });
        if (!res.ok) return false;
        const data = await res.json();
        localStorage.setItem('rentigo_token', data.accessToken);
        localStorage.setItem('rentigo_refresh_token', data.refreshToken);
        return true;
      } catch {
        return false;
      } finally {
        setTimeout(() => {
          refreshInFlight = null;
        }, 0);
      }
    })();
  }
  return refreshInFlight;
}

export async function apiFetch<T>(path: string, options: RequestInit = {}, retried = false): Promise<T> {
  const token = localStorage.getItem('rentigo_token');
  const headers = new Headers(options.headers);
  if (!headers.has('Content-Type') && options.body && typeof options.body === 'string') {
    headers.set('Content-Type', 'application/json');
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const res = await fetch(`${API_BASE}${path}`, { ...options, headers });
  if (res.status === 401 && token && !retried && !path.startsWith('/auth/')) {
    // Access token expired: rotate it once and retry the original request
    if (await tryRefreshToken()) {
      return apiFetch<T>(path, options, true);
    }
  }
  if (!res.ok) {
    let errBody: Partial<ApiError> = {};
    try {
      errBody = await res.json();
    } catch {
      // Ignore non-JSON error responses
    }
    throw new ApiRequestError(
      res.status,
      errBody.code || 'REQUEST_FAILED',
      errBody.message || `Request failed (${res.status})`
    );
  }

  if (res.status === 204) {
    return undefined as T;
  }
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

export interface VehicleDto {
  id: string;
  ownerId: string;
  make: string;
  model: string;
  variant?: string;
  vehicleType: string;
  transmission: string;
  fuelType: string;
  seats: number;
  city: string;
  pickupAddress: string;
  latitude?: number;
  longitude?: number;
  pricePerDayPaise: number;
  securityDepositPaise: number;
  listingStatus: string;
  imageUrls: string[];
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface QuoteResponse {
  quoteId: string;
  vehicleId: string;
  startAt: string;
  endAt: string;
  expiresAt: string;
  subtotalPaise: number;
  feesPaise: number;
  taxPaise: number;
  discountPaise: number;
  depositPaise: number;
  totalPaise: number;
  currency: string;
  priceItems: { label: string; amountPaise: number; itemType: string }[];
}

export interface BookingResponse {
  id: string;
  vehicleId: string;
  startAt: string;
  endAt: string;
  status: string;
  totalPaise: number;
  currency: string;
  idempotencyKey: string;
  createdAt: string;
}
