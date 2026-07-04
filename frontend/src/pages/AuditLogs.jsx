import { useState, useEffect } from 'react';
import { getAuditLogs } from '../api/notifications';
import './Pages.css';

export default function AuditLogs() {
  const [logs, setLogs] = useState([]);
  const [filters, setFilters] = useState({
    entityType: '', entityId: '', employeeName: '', role: '', startDate: '', endDate: ''
  });
  const [loading, setLoading] = useState(true);

  useEffect(() => { loadLogs(); }, []);

  async function loadLogs() {
    setLoading(true);
    try {
      const params = {};
      if (filters.entityType) params.entityType = filters.entityType;
      if (filters.entityId) params.entityId = filters.entityId;
      if (filters.employeeName) params.employeeName = filters.employeeName;
      if (filters.role) params.role = filters.role;
      if (filters.startDate) params.startDate = filters.startDate + ' 00:00:00';
      if (filters.endDate) params.endDate = filters.endDate + ' 23:59:59';
      const data = await getAuditLogs(params);
      setLogs(Array.isArray(data) ? data : []);
    } catch {
      setLogs([]);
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
        <h1>Audit Logs</h1>
      </div>

      <div className="filters-bar">
        <input name="employeeName" value={filters.employeeName} onChange={handleFilterChange} placeholder="Search by name" type="text" />
        <select name="role" value={filters.role} onChange={handleFilterChange}>
          <option value="">All Roles</option>
          <option value="ADMIN">Admin</option>
          <option value="MANAGER">Manager</option>
          <option value="EMPLOYEE">Employee</option>
        </select>
        <select name="entityType" value={filters.entityType} onChange={handleFilterChange}>
          <option value="">All Entity Types</option>
          <option value="Assignment">Assignment</option>
          <option value="Room">Room</option>
          <option value="Meeting_Assignment">Room Assignment</option>
          <option value="Video_Reservation">Video Reservation</option>
        </select>
        <input name="entityId" value={filters.entityId} onChange={handleFilterChange} placeholder="Entity ID" type="number" />
        <input name="startDate" value={filters.startDate} onChange={handleFilterChange} type="date" title="From date" />
        <input name="endDate" value={filters.endDate} onChange={handleFilterChange} type="date" title="To date" />
        <button className="btn btn-outline btn-sm" onClick={loadLogs}>Apply</button>
      </div>

      {loading ? (
        <div className="page-loading">Loading...</div>
      ) : logs.length === 0 ? (
        <div className="empty-state"><p>No audit logs found.</p></div>
      ) : (
        <div className="table-container">
          <table className="data-table">
            <thead>
              <tr>
                <th>Timestamp</th>
                <th>Changed By</th>
                <th>Role</th>
                <th>Entity</th>
                <th>Action</th>
                <th>Details</th>
              </tr>
            </thead>
            <tbody>
              {logs.map((log, i) => (
                <tr key={log.logId || i}>
                  <td>{log.createdAt ? new Date(log.createdAt).toLocaleString() : '—'}</td>
                  <td>{log.employeeName || '—'}</td>
                  <td><span className="entity-tag">{log.roleName || '—'}</span></td>
                  <td>
                    <span className="entity-tag">{log.entityType}</span>
                    <span className="table-sub"> #{log.entityId}</span>
                  </td>
                  <td>{log.action || '—'}</td>
                  <td className="audit-details">{log.newValues || log.oldValues || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
