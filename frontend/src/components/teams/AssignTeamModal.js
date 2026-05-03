import React, { useEffect, useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { assignTeam, getTeams } from '../../services/teamService';
import { getErrorMessage } from '../../utils/apiErrors';

const DISASTER_TEAM_MAP = {
  FIRE: 'FIRE',
  FLOOD: 'RESCUE',
  EARTHQUAKE: 'RESCUE',
  OTHER: 'MEDICAL'
};

function AssignTeamModal({ selectedReport, onChanged }) {
  const [teams, setTeams] = useState([]);
  const [teamId, setTeamId] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const suggestedType = useMemo(() => (
    selectedReport?.disasterType ? (DISASTER_TEAM_MAP[selectedReport.disasterType] || 'RESCUE') : ''
  ), [selectedReport]);

  const loadTeams = async () => {
    setLoading(true);
    setError('');

    try {
      const params = { status: 'AVAILABLE' };
      if (suggestedType) {
        params.type = suggestedType;
      }

      const response = await getTeams(params);
      const rows = Array.isArray(response.data) ? response.data : [];
      setTeams(rows);
      setTeamId(rows[0] ? String(rows[0].teamId) : '');
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load available rescue teams.'));
      setTeams([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTeams();
  }, [suggestedType, selectedReport?.reportId]);

  const selectedTeam = useMemo(() => (
    teams.find((team) => String(team.teamId) === String(teamId)) || null
  ), [teams, teamId]);

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!selectedReport?.reportId || !teamId) {
      return;
    }

    setSaving(true);
    setError('');
    setSuccess('');

    try {
      const response = await assignTeam({
        teamId: Number(teamId),
        reportId: selectedReport.reportId
      });
      setSuccess(
        `Deployment request #${response.data.approvalId} submitted for ${response.data.teamName || `team #${response.data.teamId}`}. Awaiting administrator approval.`
      );
      await loadTeams();
      onChanged?.();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to assign the selected rescue team.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 18 }}>
        <div style={eyebrowStyle}>UC-08</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Assign rescue team</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Choose an available team for the selected incident and submit the deployment request for approval.
        </p>
      </div>

      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />

      {!selectedReport ? (
        <div style={emptyStateStyle}>Select an active incident above before assigning a rescue team.</div>
      ) : loading ? (
        <LoadingSpinner />
      ) : (
        <form onSubmit={handleSubmit}>
          <div style={summaryGridStyle}>
            <SummaryItem label="Incident" value={`#${selectedReport.reportId} - ${selectedReport.location}`} />
            <SummaryItem label="Disaster type" value={selectedReport.disasterType} />
            <SummaryItem label="Suggested team type" value={suggestedType || 'Any available team'} />
          </div>

          <label style={{ display: 'block', marginTop: 18 }}>
            <span style={labelStyle}>Available team</span>
            <select value={teamId} onChange={(event) => setTeamId(event.target.value)} required style={inputStyle}>
              <option value="">Select a rescue team</option>
              {teams.map((team) => (
                <option key={team.teamId} value={team.teamId}>
                  {(team.teamName || `Team #${team.teamId}`)} - {team.teamType} - {team.currentLocation || 'Unknown location'}
                </option>
              ))}
            </select>
          </label>

          {selectedTeam && (
            <div style={summaryGridStyle}>
              <SummaryItem label="Team type" value={selectedTeam.teamType || 'Unspecified'} />
              <SummaryItem label="Current location" value={selectedTeam.currentLocation || 'Unknown'} />
              <SummaryItem label="Current status" value={selectedTeam.status} />
            </div>
          )}

          <div style={{ marginTop: 18 }}>
            <button
              type="submit"
              disabled={saving || !teamId}
              style={{
                ...primaryButtonStyle,
                opacity: saving || !teamId ? 0.7 : 1,
                cursor: saving || !teamId ? 'not-allowed' : 'pointer'
              }}
            >
              {saving ? 'Submitting...' : 'Submit deployment request'}
            </button>
          </div>
        </form>
      )}
    </section>
  );
}

function SummaryItem({ label, value }) {
  return (
    <div style={summaryItemStyle}>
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

const labelStyle = {
  display: 'block',
  marginBottom: 6,
  fontWeight: 600,
  color: '#0f172a'
};

const inputStyle = {
  width: '100%',
  border: '1px solid #cbd5e1',
  borderRadius: 14,
  padding: '12px 14px',
  fontSize: 15,
  fontFamily: 'inherit'
};

const summaryGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
  gap: 12,
  marginTop: 18
};

const summaryItemStyle = {
  background: '#f8fafc',
  borderRadius: 18,
  padding: '14px 16px'
};

const primaryButtonStyle = {
  border: 0,
  borderRadius: 14,
  padding: '12px 16px',
  background: '#1d4ed8',
  color: '#f8fafc',
  fontWeight: 700
};

const emptyStateStyle = {
  padding: 24,
  borderRadius: 18,
  background: '#f8fafc',
  color: '#475569'
};

export default AssignTeamModal;
