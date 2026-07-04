import { useState, useEffect } from 'react';
import { getRoles, getEmployeesWithRoles, updateEmployeeRole } from '../api/lookups';
import './Pages.css';

export default function ManageRoles() {
  const [employees, setEmployees] = useState([]);
  const [roles, setRoles] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(null);
  const [search, setSearch] = useState('');
  const [error, setError] = useState(null);

  useEffect(() => {
    loadData();
  }, []);

  async function loadData() {
    setLoading(true);
    setError(null);
    try {
      const [empData, roleData] = await Promise.all([
        getEmployeesWithRoles(),
        getRoles(),
      ]);
      setEmployees(Array.isArray(empData) ? empData : []);
      setRoles(Array.isArray(roleData) ? roleData : []);
    } catch (err) {
      setError(err.message || 'Failed to load data');
      setEmployees([]);
      setRoles([]);
    } finally {
      setLoading(false);
    }
  }

  function getRoleNames(emp) {
    if (Array.isArray(emp.roles)) return emp.roles;
    if (emp.roles instanceof Set || (emp.roles && typeof emp.roles[Symbol.iterator] === 'function')) return [...emp.roles];
    return [];
  }

  function getCurrentRoleId(emp) {
    const names = getRoleNames(emp);
    const role = roles.find(r => names.includes(r.roleName));
    return role ? role.roleId : '';
  }

  async function handleRoleChange(employeeId, roleId) {
    setSaving(employeeId);
    try {
      await updateEmployeeRole(employeeId, Number(roleId));
      await loadData();
    } catch (err) {
      alert('Failed to update role: ' + err.message);
    } finally {
      setSaving(null);
    }
  }

  const filtered = employees.filter(emp => {
    if (!search) return true;
    const q = search.toLowerCase();
    return (
      emp.firstName?.toLowerCase().includes(q) ||
      emp.lastName?.toLowerCase().includes(q) ||
      emp.email?.toLowerCase().includes(q)
    );
  });

  return (
    <div className="page">
      <div className="page-header">
        <h1>Manage User Roles</h1>
        <p style={{ color: '#64748b', marginTop: 4 }}>Assign roles to employees. Changes take effect on their next login.</p>
      </div>

      <div className="filters-bar">
        <input
          value={search}
          onChange={e => setSearch(e.target.value)}
          placeholder="Search by name or email..."
          style={{ minWidth: 280 }}
        />
      </div>

      {loading ? (
        <div className="page-loading">Loading...</div>
      ) : error ? (
        <div className="empty-state"><p style={{ color: '#ef4444' }}>{error}</p></div>
      ) : filtered.length === 0 ? (
        <div className="empty-state"><p>No employees found.</p></div>
      ) : (
        <div className="table-container">
          <table className="data-table">
            <thead>
              <tr>
                <th>Employee</th>
                <th>Email</th>
                <th>Title</th>
                <th>Location</th>
                <th>Current Role</th>
                <th>Change Role</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map(emp => {
                const roleNames = getRoleNames(emp);
                return (
                  <tr key={emp.id}>
                    <td>
                      <div className="emp-name">
                        <div className="emp-avatar">{emp.firstName?.[0]}{emp.lastName?.[0]}</div>
                        <span>{emp.firstName} {emp.lastName}</span>
                      </div>
                    </td>
                    <td>{emp.email}</td>
                    <td>{emp.title || '—'}</td>
                    <td>{emp.city ? `${emp.city}, ${emp.country}` : '—'}</td>
                    <td>
                      <span className={`role-badge role-${(roleNames[0] || '').toLowerCase()}`}>
                        {roleNames.join(', ') || 'None'}
                      </span>
                    </td>
                    <td>
                      <select
                        value={getCurrentRoleId(emp)}
                        onChange={e => handleRoleChange(emp.id, e.target.value)}
                        disabled={saving === emp.id}
                        style={{ padding: '6px 10px', borderRadius: 6, border: '1px solid #cbd5e1' }}
                      >
                        <option value="" disabled>Select role</option>
                        {roles.map(r => (
                          <option key={r.roleId} value={r.roleId}>
                            {r.roleName}
                          </option>
                        ))}
                      </select>
                      {saving === emp.id && <span style={{ marginLeft: 8, color: '#3b82f6' }}>Saving...</span>}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
