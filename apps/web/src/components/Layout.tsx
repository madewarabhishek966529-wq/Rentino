import React, { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { Car, Menu, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export function Layout({ children }: { children: React.ReactNode }) {
  const { user, isAuthenticated, logout } = useAuth();
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);

  const isAdmin = user?.roles.includes('ADMIN');
  const isOwner = user?.roles.includes('OWNER') || isAdmin;

  const navClass = ({ isActive }: { isActive: boolean }) =>
    `text-sm font-medium transition-colors ${
      isActive ? 'text-navy underline decoration-teal decoration-2 underline-offset-8' : 'text-muted hover:text-ink'
    }`;

  return (
    <div className="min-h-screen flex flex-col bg-warm text-ink">
      <header className="sticky top-0 z-30 bg-surface border-b border-[#e5e7eb]">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-4">
          <Link to="/" className="flex items-center gap-2 font-semibold text-lg text-navy focus:outline-none focus:ring-2 focus:ring-teal rounded">
            <Car className="w-6 h-6 text-teal" aria-hidden="true" />
            <span>Rentigo</span>
          </Link>

          <nav className="hidden md:flex items-center gap-6" aria-label="Primary">
            <NavLink to="/" end className={navClass}>Find a car</NavLink>
            {isAuthenticated && <NavLink to="/bookings" className={navClass}>My bookings</NavLink>}
            {isAuthenticated && (
              <NavLink to="/owner" className={navClass}>
                {isOwner ? 'Owner portal' : 'List your car'}
              </NavLink>
            )}
            {isAdmin && <NavLink to="/admin" className={navClass}>Admin</NavLink>}
          </nav>

          <div className="hidden md:flex items-center gap-3">
            {isAuthenticated && user ? (
              <>
                <span className="text-sm text-muted">{user.fullName}</span>
                <button
                  type="button"
                  onClick={() => {
                    logout();
                    navigate('/');
                  }}
                  className="btn-outline text-sm"
                >
                  Sign out
                </button>
              </>
            ) : (
              <>
                <Link to="/login" className="btn-outline text-sm">Sign in</Link>
                <Link to="/register" className="btn-primary text-sm">Create account</Link>
              </>
            )}
          </div>

          <button
            type="button"
            className="md:hidden p-2 rounded-lg text-ink hover:bg-warm"
            aria-label={menuOpen ? 'Close navigation menu' : 'Open navigation menu'}
            onClick={() => setMenuOpen((o) => !o)}
          >
            {menuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
          </button>
        </div>

        {menuOpen && (
          <div className="md:hidden border-t border-[#e5e7eb] bg-surface px-4 py-4 space-y-3">
            <Link to="/" onClick={() => setMenuOpen(false)} className="block text-sm font-medium text-ink">Find a car</Link>
            {isAuthenticated && (
              <>
                <Link to="/bookings" onClick={() => setMenuOpen(false)} className="block text-sm font-medium text-ink">My bookings</Link>
                <Link to="/owner" onClick={() => setMenuOpen(false)} className="block text-sm font-medium text-ink">
                  {isOwner ? 'Owner portal' : 'List your car'}
                </Link>
              </>
            )}
            {isAdmin && (
              <Link to="/admin" onClick={() => setMenuOpen(false)} className="block text-sm font-medium text-ink">Admin</Link>
            )}
            <div className="pt-2 border-t border-[#e5e7eb] flex gap-2">
              {isAuthenticated ? (
                <button
                  type="button"
                  onClick={() => {
                    logout();
                    setMenuOpen(false);
                    navigate('/');
                  }}
                  className="btn-outline text-sm w-full"
                >
                  Sign out
                </button>
              ) : (
                <>
                  <Link to="/login" onClick={() => setMenuOpen(false)} className="btn-outline text-sm flex-1 text-center">Sign in</Link>
                  <Link to="/register" onClick={() => setMenuOpen(false)} className="btn-primary text-sm flex-1 text-center">Create account</Link>
                </>
              )}
            </div>
          </div>
        )}
      </header>

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 py-8">
        {children}
      </main>

      <footer className="border-t border-[#e5e7eb] bg-surface mt-12">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 py-6 flex flex-col sm:flex-row justify-between gap-2 text-xs text-muted">
          <span>Rentigo Self-Drive Marketplace — Sandbox &amp; MVP Build</span>
          <span>All prices in INR · Server-verified availability &amp; quotes</span>
        </div>
      </footer>
    </div>
  );
}
