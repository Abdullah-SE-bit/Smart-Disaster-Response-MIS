import React, { useEffect, useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { getTeams } from '../../services/teamService';
import { getErrorMessage } from '../../utils/apiErrors';

const TEAM_TYPE_OPTIONS = ['', 'MEDICAL', 'FIRE', 'RESCUE'];
const STATUS_OPTIONS = ['', 'AVAILABLE', 'ASSIGNED', 'BUSY', 'COMPLETED'];

function TeamList({ refreshToken = 0 }) {
  const [filters, setFilters] = useState({ type: '', status: '' });
  const [appliedFilters, setAppliedFilters] = useState({ type: '', status: '' });
  const [teams, setTeams] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let ignore = false;

    const loadTeams = async () => {
      setLoading(true);
      setError('');

      try {
        const params = {};
        if (appliedFilters.type) {
          params.type = appliedFilters.type;
        }
        if (appliedFilters.status) {
          params.status = appliedFilters.status;
        }

        const response = await getTeams(params);
        if (!ignore) {
          setTeams(Array.isArray(response.data) ? response.data : []);
        }
      } catch (requestError) {
        if (!ignore) {
          setError(getErrorMessage(requestError, 'Unable to load rescue teams.'));
          setTeams([]);
        }
      } finally {
        if (!ignore) {
          setLoading(false);
        }
      }
    };

    loadTeams();
    return () => {
      ignore = true;
    };
  }, [appliedFilters, refreshToken]);

  const availableCount = useMemo(() => teams.filter((team) => team.status === 'AVAILABLE').length, [teams]);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setFilters((current) => ({ ...current, [name]: value }));
  };

  const handleApply = (event) => {
    event.preventDefault();
    setAppliedFilters(filters);
  };

  const handleReset = () => {
    const nextFilters = { type: '', status: '' };
    setFilters(nextFilters);
    setAppliedFilters(nextFilters);
  };

  return (
    <section style={panelStyle}>
      <div style={headerRowStyle}>
        <div>
          <div style={eyebrowStyle}>UC-07</div>
          <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Rescue teams</h3>
          <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
            Filter teams by type and operational status, with available crews surfaced first.
          </p>
        </div>

        <div style={summaryGridStyle}>
          <SummaryCard label="Visible teams" value={teams.length} />
          <SummaryCard label="Available" value={availableCount} tone={availableCount === 0 ? 'warning' : 'default'} />
        </div>
      </div>

      <form onSubmit={handleApply} style={filterBarStyle}>
        <label style={fieldStyle}>
          <span style={labelStyle}>Team type</span>
          <select name="type" value={filters.type} onChange={handleChange} style={inputStyle}>
            {TEAM_TYPE_OPTIONS.map((option) => (
              <option key={option || 'all'} value={option}>
                {option || 'All team types'}
              </option>
            ))}
          </select>
        </label>

        <label style={fieldStyle}>
          <span style={labelStyle}>Status</span>
          <select name="status" value={filters.status} onChange={handleChange} style={inputStyle}>
            {STATUS_OPTIONS.map((option) => (
              <option key={option || 'all'} value={option}>
                {option || 'All statuses'}
              </option>
            ))}
          </select>
        </label>

        <div style={buttonRowStyle}>
          <button type="submit" style={primaryButtonStyle}>Apply filters</button>
          <button type="button" onClick={handleReset} style={secondaryButtonStyle}>Reset</button>
        </div>
      </form>

      {teams.length === 0 && !loading && (
        <AlertBanner
          message={appliedFilters.status === 'AVAILABLE' ? 'No teams are currently available for the selected filter set.' : 'No rescue teams matched the current filters.'}
          type="warning"
        />
      )}
      <AlertBanner message={error} type="error" />

      {loading ? (
        <LoadingSpinner />
      ) : (
        <div style={{ overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse' }}>
            <thead>
              <tr style={{ textAlign: 'left', borderBottom: '1px solid #e2e8f0' }}>
                {['Team', 'Type', 'Location', 'Status', 'Assignment'].map((heading) => (
                  <th key={heading} style={headerCellStyle}>{heading}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {teams.map((team) => (
                <tr key={team.teamId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                  <td style={cellStyle}>
                    <div style={{ fontWeight: 700, color: '#0f172a' }}>{team.teamName || `Team #${team.teamId}`}</div>
                    <div style={{ color: '#64748b', fontSize: 13 }}>Team #{team.teamId}</div>
                  </td>
                  <td style={cellStyle}>{team.teamType || 'Unspecified'}</td>
                  <td style={cellStyle}>{team.currentLocation || 'Unknown'}</td>
                  <td style={cellStyle}>
                    <span style={badgeStyle(team.status)}>
                      {team.status}
                    </span>
                  </td>
                  <td style={cellStyle}>
                    {team.activeAssignmentId ? (
                      <>
                        <div style={{ fontWeight: 700, color: '#0f172a' }}>Assignment #{team.activeAssignmentId}</div>
                        <div style={{ color: '#64748b', fontSize: 13 }}>
                          {team.activeReportLocation ? `#${team.activeReportId} - ${team.activeReportLocation}` : `#${team.activeReportId}`}
                        </div>
                      </>
                    ) : (
                      <span style={{ color: '#64748b' }}>No active assignment</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

function SummaryCard({ label, value, tone = 'default' }) {
  return (
    <div style={summaryCardStyle(tone)}>
      <div style={{ color: '#64748b', fontSize: 12, textTransform: 'uppercase', letterSpacing: '0.08em' }}>{label}</div>
      <div style={{ marginTop: 6, fontSize: 24, fontWeight: 700, color: '#0f172a' }}>{value}</div>
    </div>
  );
}

const panelStyle = {
  background: '#ffffff',
  borderRadius: 24,
  padding: 24,
  boxShadow: '0 16px 40px rgba(15, 23, 42, 0.08)'
};

const headerRowStyle = {
  display: 'flex',
  justifyContent: 'space-between',
  alignItems: 'flex-start',
  gap: 24,
  flexWrap: 'wrap',
  marginBottom: 20
};

const summaryGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))',
  gap: 12,
  minWidth: 280
};

const summaryCardStyle = (tone) => ({
  background: tone === 'warning' ? '#fef3c7' : '#f8fafc',
  borderRadius: 18,
  padding: '14px 16px'
});

const eyebrowStyle = {
  fontSize: 12,
  letterSpacing: '0.14em',
  textTransform: 'uppercase',
  color: '#1d4ed8'
};

const filterBarStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
  gap: 14,
  alignItems: 'end',
  marginBottom: 20
};

const fieldStyle = {
  display: 'block'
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

const buttonRowStyle = {
  display: 'flex',
  gap: 10,
  flexWrap: 'wrap'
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

const secondaryButtonStyle = {
  border: '1px solid #cbd5e1',
  borderRadius: 14,
  padding: '12px 16px',
  background: '#ffffff',
  color: '#0f172a',
  fontWeight: 600,
  cursor: 'pointer'
};

const headerCellStyle = {
  padding: '12px 10px',
  color: '#475569',
  fontSize: 13
};

const cellStyle = {
  padding: '14px 10px',
  verticalAlign: 'top',
  color: '#0f172a'
};

const badgeStyle = (status) => {
  const palette = {
    AVAILABLE: { background: '#dcfce7', color: '#166534' },
    ASSIGNED: { background: '#dbeafe', color: '#1d4ed8' },
    BUSY: { background: '#ffedd5', color: '#c2410c' },
    COMPLETED: { background: '#e2e8f0', color: '#334155' }
  };
  const tone = palette[status] || palette.COMPLETED;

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

export default TeamList;
