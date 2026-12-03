import { useCallback, useEffect, useState } from 'react';
import { apiFetch, ApiRequestError, formatInr, PageResponse, VehicleDto } from '../lib/api';

interface DashboardData {
  totalVehicles: number;
  pendingVerifications: number;
  totalBookings: number;
  confirmedBookings: number;
  cancelledBookings: number;
}

interface VerificationsData {
  pendingVehicles: VehicleDto[];
  pendingOwners: { id: string; fullName: string; email: string; verificationStatus: string }[];
}

interface AuditLogItem {
  id: string;
  action: string;
  entityType: string;
  createdAt: string;
}

export function AdminPage() {
  const [dashboard, setDashboard] = useState<DashboardData | null>(null);
  const [verifications, setVerifications] = useState<VerificationsData>({ pendingVehicles: [], pendingOwners: [] });
  const [logs, setLogs] = useState<AuditLogItem[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const loadAdmin = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [dash, ver, auditPage] = await Promise.all([
        apiFetch<DashboardData>('/admin/dashboard'),
        apiFetch<VerificationsData>('/admin/verifications'),
        apiFetch<PageResponse<AuditLogItem>>('/admin/audit-logs?size=10'),
      ]);
      setDashboard(dash);
      setVerifications(ver);
      setLogs(auditPage.content);
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : 'Admin access required.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAdmin();
  }, [loadAdmin]);

  const moderateVehicle = async (id: string, action: 'approve' | 'reject') => {
    try {
      await apiFetch(`/admin/vehicles/${id}/${action}`, { method: 'POST' });
      await loadAdmin();
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : 'Moderation failed.');
    }
  };

  if (loading) return <div className="card p-8 animate-pulse h-48" />;

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-semibold text-navy">Operations &amp; verification</h1>
        <p className="text-sm text-muted mt-1">Review pending listings and inspect sensitive action logs.</p>
      </div>

      {error && <div role="alert" className="p-4 rounded-xl bg-[#fef3f2] border border-[#fecdca] text-sm text-error">{error}</div>}

      {dashboard && (
        <div className="grid grid-cols-2 sm:grid-cols-5 gap-4">
          <div className="card p-4"><p className="text-xs text-muted">Total vehicles</p><p className="text-2xl font-semibold text-navy mt-1">{dashboard.totalVehicles}</p></div>
          <div className="card p-4"><p className="text-xs text-muted">Pending review</p><p className="text-2xl font-semibold text-navy mt-1">{dashboard.pendingVerifications}</p></div>
          <div className="card p-4"><p className="text-xs text-muted">Total bookings</p><p className="text-2xl font-semibold text-navy mt-1">{dashboard.totalBookings}</p></div>
          <div className="card p-4"><p className="text-xs text-muted">Confirmed</p><p className="text-2xl font-semibold text-success mt-1">{dashboard.confirmedBookings}</p></div>
          <div className="card p-4"><p className="text-xs text-muted">Cancelled</p><p className="text-2xl font-semibold text-error mt-1">{dashboard.cancelledBookings}</p></div>
        </div>
      )}

      <section className="space-y-3">
        <h2 className="text-lg font-semibold text-navy">Pending vehicle reviews ({verifications.pendingVehicles.length})</h2>
        {verifications.pendingVehicles.length === 0 ? (
          <div className="card p-6 text-sm text-muted">No vehicles waiting for review.</div>
        ) : (
          <div className="space-y-3">
            {verifications.pendingVehicles.map((v) => (
              <div key={v.id} className="card p-4 flex flex-wrap items-center justify-between gap-4">
                <div>
                  <p className="font-medium text-navy">{v.make} {v.model} ({v.city})</p>
                  <p className="text-xs text-muted">{v.vehicleType} · {v.transmission} · {formatInr(v.pricePerDayPaise)}/day</p>
                </div>
                <div className="flex gap-2">
                  <button type="button" onClick={() => moderateVehicle(v.id, 'approve')} className="btn-primary text-xs">Approve</button>
                  <button type="button" onClick={() => moderateVehicle(v.id, 'reject')} className="btn-outline text-xs text-error">Reject</button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>

      <section className="space-y-3">
        <h2 className="text-lg font-semibold text-navy">Recent audit log</h2>
        <div className="card overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-warm border-b border-[#e5e7eb] text-xs uppercase text-muted">
              <tr>
                <th className="px-4 py-3">Action</th>
                <th className="px-4 py-3">Entity</th>
                <th className="px-4 py-3">Timestamp</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#e5e7eb]">
              {logs.length === 0 ? (
                <tr><td colSpan={3} className="px-4 py-4 text-muted">No audit entries yet.</td></tr>
              ) : (
                logs.map((l) => (
                  <tr key={l.id}>
                    <td className="px-4 py-3 font-medium text-ink">{l.action}</td>
                    <td className="px-4 py-3 text-muted">{l.entityType}</td>
                    <td className="px-4 py-3 text-muted">{new Date(l.createdAt).toLocaleString()}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
