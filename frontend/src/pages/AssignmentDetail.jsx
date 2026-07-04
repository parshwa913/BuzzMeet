import { useState, useEffect } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { getAssignment, cancelAssignment, overrideAssignment } from '../api/assignments';
import './Pages.css';

export default function AssignmentDetail() {
  const { assignmentId } = useParams();
  const { user, isAdmin, isManager } = useAuth();
  const navigate = useNavigate();
  const [assignment, setAssignment] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showCancel, setShowCancel] = useState(false);
  const [showOverride, setShowOverride] = useState(false);
  const [cancelReason, setCancelReason] = useState('');
  const [overrideForm, setOverrideForm] = useState({ reason: '', newStartUtc: '', newEndUtc: '', newRoomId: '' });

  useEffect(() => {
    getAssignment(assignmentId)
      .then(setAssignment)
      .catch(err => setError(err.message))
      .finally(() => setLoading(false));
  }, [assignmentId]);

  async function handleCancel() {
    if (!cancelReason.trim()) return;
    try {
      await cancelAssignment(assignmentId, cancelReason);
      const updated = await getAssignment(assignmentId);
      setAssignment(updated);
      setShowCancel(false);
      setCancelReason('');
    } catch (err) {
      alert(err.message);
    }
  }

  async function handleOverride() {
    try {
      await overrideAssignment(assignmentId, overrideForm);
      const updated = await getAssignment(assignmentId);
      setAssignment(updated);
      setShowOverride(false);
    } catch (err) {
      alert(err.message);
    }
  }

  function formatDateTime(utc) {
    if (!utc) return 'N/A';
    return new Date(utc).toLocaleString();
  }

  const canCancel = assignment && (
    isAdmin() || isManager() || user?.employeeId === assignment.organizerId
  );
  const canOverride = isAdmin() || isManager();

  if (loading) return <div className="page-loading">Loading...</div>;
  if (error) return <div className="page"><div className="auth-error">{error}</div></div>;
  if (!assignment) return <div className="page"><p>Assignment not found.</p></div>;

  return (
    <div className="page">
      <div className="page-header">
        <h1>{assignment.meetingTitle || 'Meeting Detail'}</h1>
        <div className="page-header-actions">
          <Link to="/assignments" className="btn btn-outline">Back to List</Link>
          {canCancel && assignment.status !== 'CANCELLED' && (
            <button className="btn btn-danger" onClick={() => setShowCancel(true)}>Cancel Meeting</button>
          )}
          {canOverride && assignment.status !== 'CANCELLED' && (
            <button className="btn btn-warning" onClick={() => setShowOverride(true)}>Override</button>
          )}
        </div>
      </div>

      <div className="detail-grid">
        <div className="detail-card">
          <h3>Meeting Info</h3>
          <div className="detail-row"><span>Title:</span><span>{assignment.meetingTitle}</span></div>
          <div className="detail-row"><span>Description:</span><span>{assignment.description || 'N/A'}</span></div>
          <div className="detail-row"><span>Start:</span><span>{formatDateTime(assignment.startUtc)}</span></div>
          <div className="detail-row"><span>End:</span><span>{formatDateTime(assignment.endUtc)}</span></div>
          <div className="detail-row"><span>Priority:</span>
            <span className={`priority-tag ${(assignment.priority || 'medium').toLowerCase()}`}>{assignment.priority || 'MEDIUM'}</span>
          </div>
          <div className="detail-row"><span>Status:</span>
            <span className={`status-badge ${(assignment.status || 'pending').toLowerCase()}`}>{assignment.status || 'PENDING'}</span>
          </div>
          <div className="detail-row"><span>Recurring:</span><span>{assignment.isRecurring === 'Y' ? 'Yes' : 'No'}</span></div>
          {assignment.recurrencePattern && (
            <div className="detail-row"><span>Pattern:</span><span>{assignment.recurrencePattern}</span></div>
          )}
        </div>

        {assignment.participants && assignment.participants.length > 0 && (
          <div className="detail-card">
            <h3>Participants</h3>
            {assignment.participants.map((p, i) => (
              <div key={i} className="detail-row">
                <span>{p.firstName} {p.lastName} ({p.email})</span>
                <span className={`role-tag ${(p.status || '').toLowerCase()}`}>{p.status}</span>
              </div>
            ))}
          </div>
        )}

        {assignment.roomAssignments && assignment.roomAssignments.length > 0 && (
          <div className="detail-card">
            <h3>Room Assignments</h3>
            {assignment.roomAssignments.map((r, i) => (
              <div key={i} className="detail-row">
                <span>{r.roomName || `Room ${r.roomId}`}</span>
                <span>{r.isPrimaryRoom === 'Y' ? '⭐ Primary' : 'Secondary'}</span>
              </div>
            ))}
          </div>
        )}

        {assignment.videoReservations && assignment.videoReservations.length > 0 && (
          <div className="detail-card">
            <h3>Video Reservations</h3>
            {assignment.videoReservations.map((v, i) => (
              <div key={i} className="video-res-item">
                <div className="detail-row"><span>Title:</span><span>{v.videoTitle}</span></div>
                {v.connectionLink && <div className="detail-row"><span>Link:</span><span><a href={v.connectionLink} target="_blank" rel="noopener noreferrer">{v.connectionLink}</a></span></div>}
                {v.dialInInfo && <div className="detail-row"><span>Dial-In:</span><span>{v.dialInInfo}</span></div>}
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Cancel Modal */}
      {showCancel && (
        <div className="modal-overlay" onClick={() => setShowCancel(false)}>
          <div className="modal" onClick={e => e.stopPropagation()}>
            <h3>Cancel Meeting</h3>
            <div className="form-group">
              <label>Reason</label>
              <textarea value={cancelReason} onChange={e => setCancelReason(e.target.value)}
                rows="3" placeholder="Provide a reason for cancellation" />
            </div>
            <div className="form-actions">
              <button className="btn btn-danger" onClick={handleCancel}>Confirm Cancel</button>
              <button className="btn btn-outline" onClick={() => setShowCancel(false)}>Close</button>
            </div>
          </div>
        </div>
      )}

      {/* Override Modal */}
      {showOverride && (
        <div className="modal-overlay" onClick={() => setShowOverride(false)}>
          <div className="modal" onClick={e => e.stopPropagation()}>
            <h3>Override Assignment</h3>
            <div className="form-group">
              <label>Reason</label>
              <textarea value={overrideForm.reason}
                onChange={e => setOverrideForm({ ...overrideForm, reason: e.target.value })}
                rows="2" placeholder="Reason for override" />
            </div>
            <div className="form-row">
              <div className="form-group">
                <label>New Start (UTC)</label>
                <input type="datetime-local" value={overrideForm.newStartUtc}
                  onChange={e => setOverrideForm({ ...overrideForm, newStartUtc: e.target.value })} />
              </div>
              <div className="form-group">
                <label>New End (UTC)</label>
                <input type="datetime-local" value={overrideForm.newEndUtc}
                  onChange={e => setOverrideForm({ ...overrideForm, newEndUtc: e.target.value })} />
              </div>
            </div>
            <div className="form-group">
              <label>New Room ID (optional)</label>
              <input type="number" value={overrideForm.newRoomId}
                onChange={e => setOverrideForm({ ...overrideForm, newRoomId: e.target.value })} />
            </div>
            <div className="form-actions">
              <button className="btn btn-warning" onClick={handleOverride}>Override</button>
              <button className="btn btn-outline" onClick={() => setShowOverride(false)}>Close</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
