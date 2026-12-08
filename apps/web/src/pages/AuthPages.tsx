import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { ApiRequestError } from '../lib/api';

export function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login(email, password);
      navigate('/');
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : 'Unable to sign in. Check your credentials.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="max-w-md mx-auto card p-6 sm:p-8">
      <h1 className="text-2xl font-semibold text-navy">Sign in to Rentigo</h1>
      <p className="text-sm text-muted mt-1">Manage bookings, listings, or fleet operations.</p>

      {error && (
        <div role="alert" className="mt-4 p-3 rounded-lg bg-[#fef3f2] border border-[#fecdca] text-sm text-error">
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="mt-6 space-y-4">
        <div>
          <label htmlFor="login-email" className="block text-sm font-medium text-ink mb-1">Email address</label>
          <input
            id="login-email"
            type="email"
            required
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            className="input-field"
            placeholder="you@example.com"
          />
        </div>
        <div>
          <label htmlFor="login-password" className="block text-sm font-medium text-ink mb-1">Password</label>
          <input
            id="login-password"
            type="password"
            required
            minLength={8}
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            className="input-field"
            placeholder="Minimum 8 characters"
          />
        </div>
        <button type="submit" disabled={submitting} className="btn-primary w-full py-2.5">
          {submitting ? 'Signing in...' : 'Sign in'}
        </button>
      </form>

      <p className="text-sm text-muted mt-6 text-center">
        New to Rentigo?{' '}
        <Link to="/register" className="text-navy font-medium underline underline-offset-4">
          Create an account
        </Link>
      </p>
    </div>
  );
}

export function RegisterPage() {
  const { register, login } = useAuth();
  const navigate = useNavigate();
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await register(fullName, email, password);
      await login(email, password);
      navigate('/');
    } catch (err) {
      setError(err instanceof ApiRequestError ? err.message : 'Unable to register.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="max-w-md mx-auto card p-6 sm:p-8">
      <h1 className="text-2xl font-semibold text-navy">Create your Rentigo account</h1>
      <p className="text-sm text-muted mt-1">Book self-drive cars with transparent pricing.</p>

      {error && (
        <div role="alert" className="mt-4 p-3 rounded-lg bg-[#fef3f2] border border-[#fecdca] text-sm text-error">
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="mt-6 space-y-4">
        <div>
          <label htmlFor="reg-name" className="block text-sm font-medium text-ink mb-1">Full name</label>
          <input
            id="reg-name"
            type="text"
            required
            value={fullName}
            onChange={(e) => setFullName(e.target.value)}
            className="input-field"
            placeholder="Priya Sharma"
          />
        </div>
        <div>
          <label htmlFor="reg-email" className="block text-sm font-medium text-ink mb-1">Email address</label>
          <input
            id="reg-email"
            type="email"
            required
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            className="input-field"
            placeholder="priya@example.com"
          />
        </div>
        <div>
          <label htmlFor="reg-password" className="block text-sm font-medium text-ink mb-1">Password</label>
          <input
            id="reg-password"
            type="password"
            required
            minLength={8}
            autoComplete="new-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            className="input-field"
            placeholder="Min 8 chars: upper, lower, digit, special"
          />
          <p className="text-xs text-muted mt-1">Must include uppercase, lowercase, a number, and a special character.</p>
        </div>
        <button type="submit" disabled={submitting} className="btn-primary w-full py-2.5">
          {submitting ? 'Creating account...' : 'Create account'}
        </button>
      </form>

      <p className="text-sm text-muted mt-6 text-center">
        Already registered?{' '}
        <Link to="/login" className="text-navy font-medium underline underline-offset-4">
          Sign in
        </Link>
      </p>
    </div>
  );
}
