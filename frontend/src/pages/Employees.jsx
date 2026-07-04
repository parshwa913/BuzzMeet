import { useState, useEffect } from 'react';
import { getEmployees, getLocations, getEmployeesAvailability } from '../api/lookups';
import './Pages.css';

export default function Employees() {
  const [employees, setEmployees] = useState([]);
  const [locations, setLocations] = useState([]);
  const [filters, setFilters] = useState({ locationId: '', name: '' });
  const [loading, setLoading] = useState(true);
  const [availabilityMap, setAvailabilityMap] = useState({});

  useEffect(() => {
    getLocations().then(l => setLocations(l || [])).catch(() => {});
    loadEmployees();
    refreshAvailability();
  }, []);

  function refreshAvailability() {
    const now = new Date().toISOString();
    getEmployeesAvailability(now, now)
      .then(data => {
        const map = {};
        (data || []).forEach(emp => { map[emp.id] = emp.availabilityStatus; });
        setAvailabilityMap(map);
      })
      .catch(() => {});
  }

  async function loadEmployees() {
    setLoading(true);
    try {
      const params = {};
      if (filters.locationId) params.locationId = filters.locationId;
      if (filters.name) params.name = filters.name;
      const data = await getEmployees(params);
      setEmployees(Array.isArray(data) ? data : []);
    } catch {
      setEmployees([]);
    } finally {
      setLoading(false);
    }
  }

  function handleFilterChange(e) {
    setFilters({ ...filters, [e.target.name]: e.target.value });
  }

  return (
    <div className="page">
      <div className="page-header">
        <h1>Employees</h1>
      </div>

      <div className="filters-bar">
        <select name="locationId" value={filters.locationId} onChange={handleFilterChange}>
          <option value="">All Locations</option>
          {locations.map(l => (
            <option key={l.id} value={l.id}>{l.city}, {l.country}</option>
          ))}
        </select>
        <input name="name" value={filters.name} onChange={handleFilterChange} placeholder="Filter by name" />
        <button className="btn btn-outline btn-sm" onClick={loadEmployees}>Apply</button>
      </div>

      {loading ? (
        <div className="page-loading">Loading...</div>
      ) : employees.length === 0 ? (
        <div className="empty-state"><p>No employees found.</p></div>
      ) : (
        <div className="table-container">
          <table className="data-table">
            <thead>
              <tr>
                <th>Name</th>
                <th>Email</th>
                <th>Title</th>
                <th>Location</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {employees.map(emp => {
                const status = availabilityMap[emp.id];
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
                      {status === 'AVAILABLE' && (
                        <span className="status-badge available">Available</span>
                      )}
                      {status === 'IN_A_CALL' && (
                        <span className="status-badge in-a-call">In a Call</span>
                      )}
                      {!status && <span className="status-badge inactive">—</span>}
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
