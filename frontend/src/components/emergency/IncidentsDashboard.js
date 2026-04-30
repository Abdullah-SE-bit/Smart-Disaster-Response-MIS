import React, { useEffect, useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { useAuth } from '../../context/AuthContext';
import { getReports } from '../../services/emergencyService';
import { getErrorMessage } from '../../utils/apiErrors';

const DEFAULT_FILTERS = {
  type: '',
  severity: '',
  status: ''
};

const DISASTER_TYPE_OPTIONS = ['', 'FLOOD', 'EARTHQUAKE', 'FIRE', 'OTHER'];
const SEVERITY_OPTIONS = ['', 'CRITICAL', 'HIGH', 'MEDIUM', 'LOW'];

function IncidentsDashboard({ selectedReportId, onSelectReport, onReportsLoaded, refreshToken = 0 }) {
  const { auth } = useAuth();
  const [draftFilters, setDraftFilters] = useState(DEFAULT_FILTERS);
  const [appliedFilters, setAppliedFilters] = useState(DEFAULT_FILTERS);
  const [sortBy, setSortBy] = useState('severity');
  const [reloadNonce, setReloadNonce] = useState(0);
  const [reports, setReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const statusOptions = useMemo(() => (
    auth?.role === 'FIELD_OFFICER'
      ? [
          { value: '', label: 'All active' },
          { value: 'PENDING', label: 'Pending' },
          { value: 'ACTIVE', label: 'Active' }
        ]
      : [
          { value: '', label: 'All active' },
          { value: 'PENDING', label: 'Pending' },
          { value: 'ACTIVE', label: 'Active' },
          { value: 'RESOLVED', label: 'Resolved' },
          { value: 'ALL', label: 'All statuses' }
        ]
  ), [auth?.role]);

  useEffect(() => {
    let ignore = false;

    const loadReports = async () => {
      setLoading(true);
      setError('');

      try {
        const params = {};
        if (appliedFilters.type) {
          params.type = appliedFilters.type;
        }
        if (appliedFilters.severity) {
          params.severity = appliedFilters.severity;
        }
        if (appliedFilters.status) {
          params.status = appliedFilters.status;
        }

        const response = await getReports(params);
        if (!ignore) {
          setReports(Array.isArray(response.data) ? response.data : []);
        }
      } catch (requestError) {
        if (!ignore) {
          setError(getErrorMessage(requestError, 'Unable to load emergency reports.'));
          setReports([]);
        }
      } finally {
        if (!ignore) {
          setLoading(false);
        }
      }
    };

    loadReports();
    return () => {
      ignore = true;
    };
  }, [appliedFilters, refreshToken, reloadNonce]);

  const sortedReports = useMemo(() => sortReports(reports, sortBy), [reports, sortBy]);

  useEffect(() => {
    onReportsLoaded?.(sortedReports);
  }, [sortedReports, onReportsLoaded]);

  const counts = useMemo(() => ({
    total: sortedReports.length,
    critical: sortedReports.filter((report) => report.severityLevel === 'CRITICAL').length,
    pending: sortedReports.filter((report) => report.status === 'PENDING').length,
    active: sortedReports.filter((report) => report.status === 'ACTIVE').length
  }), [sortedReports]);

  const handleDraftChange = (event) => {
    const { name, value } = event.target;
    setDraftFilters((current) => ({ ...current, [name]: value }));
  };

  const handleApplyFilters = (event) => {
    event.preventDefault();
    setAppliedFilters(draftFilters);
  };

  const handleResetFilters = () => {
    setDraftFilters(DEFAULT_FILTERS);
    setAppliedFilters(DEFAULT_FILTERS);
    setSortBy('severity');
  };

  return (
    <section style={panelStyle}>
      <div style={headerRowStyle}>
        <div>
          <div style={eyebrowStyle}>UC-05</div>
          <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Incidents dashboard</h3>
          <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
            Track open incidents, narrow by type and severity, and open a report for operational review.
          </p>
        </div>

        <div style={summaryGridStyle}>
          <SummaryStat label="Visible" value={counts.total} />
          <SummaryStat label="Critical" value={counts.critical} />
          <SummaryStat label="Pending" value={counts.pending} />
          <SummaryStat label="Active" value={counts.active} />
        </div>
      </div>

      <form onSubmit={handleApplyFilters} style={filterBarStyle}>
        <label style={filterFieldStyle}>
          <span style={labelStyle}>Disaster type</span>
          <select name="type" value={draftFilters.type} onChange={handleDraftChange} style={inputStyle}>
            {DISASTER_TYPE_OPTIONS.map((option) => (
              <option key={option || 'all'} value={option}>
                {option || 'All types'}
              </option>
            ))}
          </select>
        </label>

        <label style={filterFieldStyle}>
          <span style={labelStyle}>Severity</span>
          <select name="severity" value={draftFilters.severity} onChange={handleDraftChange} style={inputStyle}>
            {SEVERITY_OPTIONS.map((option) => (
              <option key={option || 'all'} value={option}>
                {option || 'All severities'}
              </option>
            ))}
          </select>
        </label>

        <label style={filterFieldStyle}>
          <span style={labelStyle}>Status</span>
          <select name="status" value={draftFilters.status} onChange={handleDraftChange} style={inputStyle}>
            {statusOptions.map((option) => (
              <option key={option.value || 'open'} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
        </label>

        <label style={filterFieldStyle}>
          <span style={labelStyle}>Sort by</span>
          <select value={sortBy} onChange={(event) => setSortBy(event.target.value)} style={inputStyle}>
            <option value="severity">Severity priority</option>
            <option value="reportedAt">Newest first</option>
            <option value="location">Location</option>
          </select>
        </label>

        <div style={filterButtonRowStyle}>
          <button type="submit" style={primaryButtonStyle}>Apply filters</button>
          <button type="button" onClick={handleResetFilters} style={secondaryButtonStyle}>Reset</button>
          <button type="button" onClick={() => setReloadNonce((current) => current + 1)} style={secondaryButtonStyle}>
            Refresh
          </button>
        </div>
      </form>

      <AlertBanner message={error} type="error" />

      {loading ? (
        <LoadingSpinner />
      ) : (
        <div style={{ overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse' }}>
            <thead>
              <tr style={{ textAlign: 'left', borderBottom: '1px solid #e2e8f0' }}>
                {['ID', 'Reported', 'Location', 'Type', 'Severity', 'Status', 'Reporter'].map((heading) => (
                  <th key={heading} style={headerCellStyle}>{heading}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {sortedReports.length === 0 ? (
                <tr>
                  <td colSpan={7} style={{ padding: '18px 10px', color: '#64748b' }}>
                    No incident reports matched the current filters.
                  </td>
                </tr>
              ) : (
                sortedReports.map((report) => {
                  const isSelected = report.reportId === selectedReportId;
                  return (
                    <tr
                      key={report.reportId}
                      onClick={() => onSelectReport?.(report)}
                      style={{
                        borderBottom: '1px solid #f1f5f9',
                        background: isSelected ? '#eff6ff' : '#ffffff',
                        cursor: 'pointer'
                      }}
                    >
                      <td style={cellStyle}>#{report.reportId}</td>
                      <td style={cellStyle}>{formatDate(report.reportedAt)}</td>
                      <td style={cellStyle}>
                        <div style={{ fontWeight: 700, color: '#0f172a' }}>{report.location}</div>
                        <div style={{ color: '#64748b', fontSize: 13 }}>
                          {report.description ? truncate(report.description, 84) : 'No description'}
                        </div>
                      </td>
                      <td style={cellStyle}>{report.disasterType}</td>
                      <td style={cellStyle}>
                        <Badge label={report.severityLevel} tone={severityTone(report.severityLevel)} />
                      </td>
                      <td style={cellStyle}>
                        <Badge label={report.status} tone={statusTone(report.status)} />
                      </td>
                      <td style={cellStyle}>{report.reportedByName || 'System'}</td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

function SummaryStat({ label, value }) {
  return (
    <div style={summaryCardStyle}>
      <div style={{ color: '#64748b', fontSize: 12, textTransform: 'uppercase', letterSpacing: '0.08em' }}>{label}</div>
      <div style={{ marginTop: 6, fontSize: 24, fontWeight: 700, color: '#0f172a' }}>{value}</div>
    </div>
  );
}

function Badge({ label, tone }) {
  return (
    <span
      style={{
        display: 'inline-flex',
        alignItems: 'center',
        borderRadius: 999,
        padding: '6px 10px',
        fontSize: 12,
        fontWeight: 700,
        background: tone.background,
        color: tone.color
      }}
    >
      {label}
    </span>
  );
}

function sortReports(reports, sortBy) {
  const nextReports = [...reports];

  switch (sortBy) {
    case 'reportedAt':
      return nextReports.sort((left, right) => new Date(right.reportedAt) - new Date(left.reportedAt));
    case 'location':
      return nextReports.sort((left, right) => left.location.localeCompare(right.location));
    default:
      return nextReports.sort((left, right) => {
        const severityDelta = severityRank(left.severityLevel) - severityRank(right.severityLevel);
        if (severityDelta !== 0) {
          return severityDelta;
        }
        return new Date(right.reportedAt) - new Date(left.reportedAt);
      });
  }
}

function severityRank(severity) {
  switch (severity) {
    case 'CRITICAL':
      return 0;
    case 'HIGH':
      return 1;
    case 'MEDIUM':
      return 2;
    default:
      return 3;
  }
}

function severityTone(severity) {
  switch (severity) {
    case 'CRITICAL':
      return { background: '#fee2e2', color: '#b91c1c' };
    case 'HIGH':
      return { background: '#ffedd5', color: '#c2410c' };
    case 'MEDIUM':
      return { background: '#fef3c7', color: '#b45309' };
    default:
      return { background: '#dcfce7', color: '#166534' };
  }
}

function statusTone(status) {
  switch (status) {
    case 'ACTIVE':
      return { background: '#dbeafe', color: '#1d4ed8' };
    case 'RESOLVED':
      return { background: '#e2e8f0', color: '#334155' };
    default:
      return { background: '#fef3c7', color: '#b45309' };
  }
}

function truncate(value, maxLength) {
  if (!value || value.length <= maxLength) {
    return value;
  }
  return `${value.slice(0, maxLength - 1)}...`;
}

function formatDate(value) {
  if (!value) {
    return 'N/A';
  }

  return new Date(value).toLocaleString();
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
  gridTemplateColumns: 'repeat(auto-fit, minmax(120px, 1fr))',
  gap: 12,
  flex: '1 1 420px',
  maxWidth: 520,
  width: '100%'
};

const summaryCardStyle = {
  background: '#f8fafc',
  borderRadius: 18,
  padding: '14px 16px'
};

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

const filterFieldStyle = {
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

const filterButtonRowStyle = {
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

export default IncidentsDashboard;
