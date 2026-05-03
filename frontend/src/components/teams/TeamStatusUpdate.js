import React, { useEffect, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { getTeams, updateTeamStatus } from '../../services/teamService';
import { getErrorMessage } from '../../utils/apiErrors';

function TeamStatusUpdate() {
  const [teams, setTeams] = useState([]);
  const [loading, setLoading] = useState(true);
  const [savingTeamId, setSavingTeamId] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadTeams = async () => {
    setLoading(true);
    setError('');

    try {
      const [assignedResponse, busyResponse] = await Promise.all([
        getTeams({ status: 'ASSIGNED' }),
        getTeams({ status: 'BUSY' })
      ]);

      const assignedTeams = Array.isArray(assignedResponse.data) ? assignedResponse.data : [];
      const busyTeams = Array.isArray(busyResponse.data) ? busyResponse.data : [];
      setTeams([...assignedTeams, ...busyTeams]);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load active rescue team assignments.'));
      setTeams([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTeams();
  }, []);

  const handleUpdate = async (team, nextStatus) => {
    setSavingTeamId(team.teamId);
    setError('');
    setSuccess('');

    try {
      const response = await updateTeamStatus(team.teamId, nextStatus);
      setSuccess(
        nextStatus === 'COMPLETED'
          ? `${team.teamName || `Team #${team.teamId}`} completed its assignment and returned to availability.`
          : `${team.teamName || `Team #${team.teamId}`} is now ${response.data.status}.`
      );
      await loadTeams();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to update the rescue team status.'));
    } finally {
      setSavingTeamId(null);
    }
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 18 }}>
        <div style={eyebrowStyle}>UC-09</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Team deployment status</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Advance assigned teams into active field work and close completed deployments cleanly.
        </p>
      </div>

      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />

      {loading ? (
        <LoadingSpinner />
      ) : teams.length === 0 ? (
        <div style={emptyStateStyle}>There are no assigned or busy teams that need a status update.</div>
      ) : (
        <div style={queueStyle}>
          {teams.map((team) => {
            const isSaving = savingTeamId === team.teamId;
            const nextStatus = team.status === 'ASSIGNED' ? 'BUSY' : 'COMPLETED';
            return (
              <article key={team.teamId} style={teamCardStyle}>
                <div style={headerStyle}>
                  <div>
                    <div style={{ fontSize: 12, letterSpacing: '0.08em', textTransform: 'uppercase', color: '#64748b' }}>
                      {team.teamType || 'Rescue team'}
                    </div>
                    <h4 style={{ margin: '8px 0 0', fontSize: 22, color: '#0f172a' }}>{team.teamName || `Team #${team.teamId}`}</h4>
                  </div>
                  <span style={badgeStyle(team.status)}>{team.status}</span>
                </div>

                <div style={detailGridStyle}>
                  <DetailItem label="Current location" value={team.currentLocation || 'Unknown'} />
                  <DetailItem label="Active assignment" value={team.activeAssignmentId ? `#${team.activeAssignmentId}` : 'None'} />
                  <DetailItem label="Incident" value={team.activeReportLocation ? `#${team.activeReportId} - ${team.activeReportLocation}` : (team.activeReportId ? `#${team.activeReportId}` : 'N/A')} />
                </div>

                <div style={{ marginTop: 16 }}>
                  <button
                    type="button"
                    onClick={() => handleUpdate(team, nextStatus)}
                    disabled={isSaving}
                    style={primaryButtonStyle}
                  >
                    {isSaving ? 'Updating...' : nextStatus === 'BUSY' ? 'Mark Busy' : 'Mark Completed'}
                  </button>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </section>
  );
}

function DetailItem({ label, value }) {
  return (
    <div style={detailItemStyle}>
      <div style={{ fontSize: 12, letterSpacing: '0.08em', textTransform: 'uppercase', color: '#64748b' }}>{label}</div>
      <div style={{ marginTop: 6, fontWeight: 700, color: '#0f172a' }}>{value}</div>
    </div>
  );
}

const panelStyle = {
  background: '#ffffff',
  borderRadius: 24,
  padding: 24,
  boxShadow: '0 16px 40px rgba(15, 23, 42, 0.08)'
};

const eyebrowStyle = {
  fontSize: 12,
  letterSpacing: '0.14em',
  textTransform: 'uppercase',
  color: '#1d4ed8'
};

const queueStyle = {
  display: 'grid',
  gap: 18
};

const teamCardStyle = {
  border: '1px solid #e2e8f0',
  borderRadius: 18,
  padding: 20,
  background: '#f8fafc'
};

const headerStyle = {
  display: 'flex',
  justifyContent: 'space-between',
  alignItems: 'flex-start',
  gap: 16,
  flexWrap: 'wrap'
};

const detailGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
  gap: 12,
  marginTop: 18
};

const detailItemStyle = {
  background: '#ffffff',
  borderRadius: 14,
  padding: '14px 16px'
};

const primaryButtonStyle = {
  border: 0,
  borderRadius: 14,
  padding: '12px 16px',
  background: '#1d4ed8',
  color: '#f8fafc',
  fontWeight: 700,
  cursor: 'pointer'
};

const emptyStateStyle = {
  padding: 24,
  borderRadius: 18,
  background: '#f8fafc',
  color: '#475569'
};

const badgeStyle = (status) => {
  const tone = status === 'ASSIGNED'
    ? { background: '#dbeafe', color: '#1d4ed8' }
    : { background: '#ffedd5', color: '#c2410c' };

  return {
    display: 'inline-flex',
    alignItems: 'center',
    borderRadius: 999,
    padding: '6px 10px',
    fontSize: 12,
    fontWeight: 700,
    background: tone.background,
    color: tone.color
  };
};

export default TeamStatusUpdate;
