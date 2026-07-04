import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { getLocations, getRoles, createEmployee } from '../api/lookups';
import './Pages.css';

export default function AddUser() {
  const navigate = useNavigate();
  const [locations, setLocations] = useState([]);
  const [roles, setRoles] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);
  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    title: '',
    password: '',
    locationId: '',
    roleId: '',
  });

  useEffect(() => {
    Promise.all([getLocations(), getRoles()])
      .then(([locs, rls]) => {
        setLocations(locs || []);
        setRoles(rls || []);
      })
      .catch(() => setError('Failed to load form data'))
      .finally(() => setLoading(false));
  }, []);

  function handleChange(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await createEmployee({
        ...form,
        locationId: Number(form.locationId),
        roleId: Number(form.roleId),
      });
      navigate('/employees');
    } catch (err) {
      setError(err.message || 'Failed to create user');
    } finally {
      setSubmitting(false);
    }
  }

  if (loading) {
    return <div className="page"><div className="page-loading">Loading...</div></div>;
  }

  return (
    <div className="page">
      <div className="page-header">
        <h1>Add User</h1>
      </div>

      {error && (
        <div style={{
          background: '#fef2f2', color: '#dc2626', padding: '0.75rem 1rem',
          borderRadius: 8, marginBottom: '1rem', border: '1px solid #fecaca'
        }}>
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} style={{ maxWidth: 600 }}>
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '1rem', marginBottom: '1rem' }}>
          <div className="form-field">
            <label htmlFor="firstName">First Name *</label>
            <input
              id="firstName"
              name="firstName"
              type="text"
              value={form.firstName}
              onChange={handleChange}
              required
              maxLength={50}
              placeholder="John"
            />
          </div>
          <div className="form-field">
            <label htmlFor="lastName">Last Name *</label>
            <input
              id="lastName"
              name="lastName"
              type="text"
              value={form.lastName}
              onChange={handleChange}
              required
              maxLength={50}
              placeholder="Doe"
            />
          </div>
        </div>

        <div className="form-field" style={{ marginBottom: '1rem' }}>
          <label htmlFor="email">Email *</label>
          <input
            id="email"
            name="email"
            type="email"
            value={form.email}
            onChange={handleChange}
            required
            maxLength={50}
            placeholder="john.doe@buzzmeet.com"
          />
        </div>

        <div className="form-field" style={{ marginBottom: '1rem' }}>
          <label htmlFor="title">Title</label>
          <input
            id="title"
            name="title"
            type="text"
            value={form.title}
            onChange={handleChange}
            maxLength={11}
            placeholder="Developer"
          />
        </div>

        <div className="form-field" style={{ marginBottom: '1rem' }}>
          <label htmlFor="password">Password *</label>
          <input
            id="password"
            name="password"
            type="password"
            value={form.password}
            onChange={handleChange}
            required
            minLength={8}
            maxLength={100}
            placeholder="Minimum 8 characters"
            autoComplete="new-password"
          />
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '1rem', marginBottom: '1.5rem' }}>
          <div className="form-field">
            <label htmlFor="locationId">Location *</label>
            <select
              id="locationId"
              name="locationId"
              value={form.locationId}
              onChange={handleChange}
              required
            >
              <option value="" disabled>Select location</option>
              {locations.map(l => (
                <option key={l.id} value={l.id}>{l.city}, {l.country}</option>
              ))}
            </select>
          </div>
          <div className="form-field">
            <label htmlFor="roleId">Role *</label>
            <select
              id="roleId"
              name="roleId"
              value={form.roleId}
              onChange={handleChange}
              required
            >
              <option value="" disabled>Select role</option>
              {roles.map(r => (
                <option key={r.roleId} value={r.roleId}>{r.roleName}</option>
              ))}
            </select>
          </div>
        </div>

        <div style={{ display: 'flex', gap: '0.75rem' }}>
          <button type="submit" className="btn btn-primary" disabled={submitting}>
            {submitting ? 'Creating...' : 'Create User'}
          </button>
          <button type="button" className="btn btn-outline" onClick={() => navigate(-1)}>
            Cancel
          </button>
        </div>
      </form>
    </div>
  );
}
