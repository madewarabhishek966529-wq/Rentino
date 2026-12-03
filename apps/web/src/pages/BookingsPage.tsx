import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { apiFetch, ApiRequestError, BookingResponse, formatInr, PageResponse } from '../lib/api';

const STATUS_STYLE: Record<string, string> = {
  PENDING_PAYMENT: 'bg-[#fffaeb] text-[#b54708] border-[#fedf89]',
  CONFIRMED: 'bg-[#ecfdf3] text-success border-[#abefc6]',
  ACTIVE: 'bg-[#eff8ff] text-[#175cd3] border-[#b2ddff]',
  COMPLETED: 'bg-[#f2f4f7] text-ink border-[#d0d5dd]',
  CANCELLED: 'bg-[#fef3f2] text-error border-[#fecdca]',
};

export function BookingsPage() {
  const [bookings, setBookings] = useState<BookingResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  const loadBookings = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const page = await apiFetch<PageResponse<BookingResponse>>('/bookings');
      setBookings(page.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load bookings.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadBookings();
  }, [loadBookings]);

  const handlePaySandbox = async (bookingId: string) => {
    setBusyId(bookingId);
    setError(null);
    setFeedback(null);
    try {
      const intent = await apiFetch<{ providerOrderId: string; amountPaise: number }>('/payments/intent', {
        method: 'POST',
        body: JSON.stringify({ bookingId }),
      });
      setFeedback(`Razorpay sandbox order created: ${intent.providerOrderId} (${formatInr(intent.amountPaise)}). Confirmation happens via signed server webhook.`);
      await loadBookings();
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : 'Payment initiation failed.');
    } finally {
      setBusyId(null);
    }
  };

  const handleCancel = async (bookingId: string) => {
    setBusyId(bookingId);
    setError(null);
    setFeedback(null);
    try {
      const res = await apiFetch<{ estimatedRefundPaise: number }>(`/bookings/${bookingId}/cancel`, {
        method: 'POST',
      });
      setFeedback(`Booking cancelled. Estimated refund per policy: ${formatInr(res.estimatedRefundPaise)}.`);
      await loadBookings();
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : 'Cancellation failed.');
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-navy">My bookings</h1>
          <p className="text-sm text-muted mt-1">Track payment status, pickup windows, and cancellations.</p>
        </div>
        <Link to="/" className="btn-outline text-sm">Browse cars</Link>
      </div>

      {error && <div role="alert" className="p-4 rounded-xl bg-[#fef3f2] border border-[#fecdca] text-sm text-error">{error}</div>}
      {feedback && <div role="status" className="p-4 rounded-xl bg-[#ecfdf3] border border-[#abefc6] text-sm text-success">{feedback}</div>}

      {loading ? (
        <div className="card p-6 animate-pulse h-40" />
      ) : bookings.length === 0 ? (
        <div className="card p-10 text-center">
          <h2 className="text-lg font-semibold text-navy">No bookings yet</h2>
          <p className="text-sm text-muted mt-1">Find an available vehicle to lock a quote and create your first booking.</p>
          <Link to="/" className="btn-primary inline-block mt-4 text-sm">Find a car</Link>
        </div>
      ) : (
        <div className="space-y-4">
          {bookings.map((b) => (
            <article key={b.id} className="card p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2.5 flex-wrap">
                  <span className={`text-xs font-medium px-2.5 py-0.5 rounded-full border ${STATUS_STYLE[b.status] || 'bg-warm text-ink border-[#e5e7eb]'}`}>
                    {b.status}
                  </span>
                  <span className="text-xs text-muted font-mono">{b.id.slice(0, 8)}</span>
                </div>
                <p className="text-sm font-medium text-ink">
                  {new Date(b.startAt).toLocaleString()} → {new Date(b.endAt).toLocaleString()}
                </p>
                <p className="text-sm text-muted">Total: <strong className="text-navy">{formatInr(b.totalPaise)}</strong></p>
              </div>

              <div className="flex items-center gap-2 flex-wrap">
                {b.status === 'PENDING_PAYMENT' && (
                  <button
                    type="button"
                    disabled={busyId === b.id}
                    onClick={() => handlePaySandbox(b.id)}
                    className="btn-primary text-sm"
                  >
                    {busyId === b.id ? 'Processing...' : 'Create payment intent'}
                  </button>
                )}
                {(b.status === 'PENDING_PAYMENT' || b.status === 'CONFIRMED') && (
                  <button
                    type="button"
                    disabled={busyId === b.id}
                    onClick={() => handleCancel(b.id)}
                    className="btn-outline text-sm text-error"
                  >
                    Cancel booking
                  </button>
                )}
              </div>
            </article>
          ))}
        </div>
      )}
    </div>
  );
}
