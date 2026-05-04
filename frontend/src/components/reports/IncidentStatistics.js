import React, { useCallback, useEffect, useState } from 'react';
import { Bar, Pie } from 'react-chartjs-2';
import { getErrorMessage } from '../../utils/apiErrors';
import '../../utils/chartConfig';
import { CHART_COLORS } from '../../utils/chartConfig';
import { getStatistics } from '../../services/reportingService';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';

const PERIOD_OPTIONS = ['WEEK', 'MONTH', 'QUARTER', 'YEAR', 'ALL'];
const SEVERITY_OPTIONS = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW'];

const SEVERITY_COLORS = {
  CRITICAL: CHART_COLORS.danger,
  HIGH:     '#f97316',
  MEDIUM:   CHART_COLORS.accent,
  LOW:      CHART_COLORS.success
};

function IncidentStatistics() {
  const [period, setPeriod]         = useState('MONTH');
  const [severity, setSeverity]     = useState('');
  const [data, setData]             = useState(null);
  const [loading, setLoading]       = useState(true);
  const [error, setError]           = useState('');
  const [activeSev, setActiveSev]   = useState(null);

  const load = useCallback(async (p, s) => {
    setLoading(true);
    setError('');
    try {
      const params = { period: p };
      if (s) params.severity = s;
      const res = await getStatistics(params);
      setData(res.data);
    } catch (err) {
      setError(getErrorMessage(err, 'Unable to load incident statistics.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load('MONTH', ''); }, [load]);

  const handleApply = () => {
    setActiveSev(severity || null);
    load(period, severity);
  };

  const handlePieClick = (_evt, elements, chart) => {
    if (!elements.length) return;
    const label = chart.data.labels[elements[0].index];
    const next  = activeSev === label ? '' : label;
    setActiveSev(next || null);
    setSeverity(next);
    load(period, next);
  };

  const barData = {
    labels: data?.typeBreakdown?.map(i => i.label) ?? [],
    datasets: [{
      label: 'Incidents',
      data:  data?.typeBreakdown?.map(i => i.count) ?? [],
      backgroundColor: [
        CHART_COLORS.primary, CHART_COLORS.secondary,
        CHART_COLORS.accent,  CHART_COLORS.danger
      ],
      borderRadius: 6,
      maxBarThickness: 56
    }]
  };

  const pieData = {
    labels: data?.severityBreakdown?.map(i => i.label) ?? [],
    datasets: [{
      data: data?.severityBreakdown?.map(i => i.count) ?? [],
      backgroundColor: data?.severityBreakdown?.map(i => SEVERITY_COLORS[i.label] ?? CHART_COLORS.slate) ?? [],
      borderWidth: 2,
      borderColor: '#ffffff'
    }]
  };

  const barOptions = {
    responsive: true, maintainAspectRatio: false,
    plugins: { legend: { display: false }, title: { display: false } },
    scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
  };

  const pieOptions = {
    responsive: true, maintainAspectRatio: false,
    plugins: { legend: { position: 'bottom' } },
    onClick: handlePieClick
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 20 }}>
        <div style={eyebrowStyle}>UC-25</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 26, color: '#0f172a' }}>Incident statistics dashboard</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Analyse trends by type, severity, and location. Click a pie segment to drill into individual records.
        </p>
      </div>

      {/* Summary cards */}
      {data && (
        <div style={summaryGridStyle}>
          <SummaryCard label="Total Reports"  value={data.totalReports}   />
          <SummaryCard label="Active"         value={data.activeReports}  tone="info"    />
          <SummaryCard label="Critical"       value={data.criticalReports} tone="danger" />
          <SummaryCard label="Period"         value={data.period}         />
        </div>
      )}

      {/* Filters */}
      <div style={filterRowStyle}>
        <label style={fieldStyle}>
          <span style={labelStyle}>Time period</span>
          <select value={period} onChange={e => setPeriod(e.target.value)} style={inputStyle}>
            {PERIOD_OPTIONS.map(o => <option key={o} value={o}>{o}</option>)}
          </select>
        </label>
        <label style={fieldStyle}>
          <span style={labelStyle}>Severity filter</span>
          <select value={severity} onChange={e => setSeverity(e.target.value)} style={inputStyle}>
            <option value="">All severities</option>
            {SEVERITY_OPTIONS.map(o => <option key={o} value={o}>{o}</option>)}
          </select>
        </label>
        <div style={{ display: 'flex', alignItems: 'flex-end' }}>
          <button onClick={handleApply} style={primaryButtonStyle}>Apply</button>
        </div>
      </div>

      <AlertBanner message={error} type="error" />

      {loading ? <LoadingSpinner /> : data && (
        <>
          {/* Charts */}
          <div style={chartsRowStyle}>
            <div style={chartBoxStyle}>
              <h4 style={chartTitleStyle}>Incidents by Disaster Type</h4>
              <div style={{ height: 240 }}>
                <Bar data={barData} options={barOptions} />
              </div>
            </div>
            <div style={chartBoxStyle}>
              <h4 style={chartTitleStyle}>
                Severity Distribution
                {activeSev ? <span style={activeBadgeStyle}> — {activeSev}</span> : null}
              </h4>
              <div style={{ height: 240 }}>
                <Pie data={pieData} options={pieOptions} />
              </div>
            </div>
          </div>

          {/* Location table */}
          <div style={{ marginTop: 24 }}>
            <h4 style={chartTitleStyle}>Top Locations by Incident Frequency</h4>
            <div style={{ overflowX: 'auto' }}>
              <table style={tableStyle}>
                <thead>
                  <tr style={theadRowStyle}>
                    {['Rank', 'Location', 'Incidents'].map(h => <th key={h} style={thStyle}>{h}</th>)}
                  </tr>
                </thead>
                <tbody>
                  {!data.locationBreakdown?.length ? (
                    <tr><td colSpan={3} style={emptyStyle}>No location data for this period.</td></tr>
                  ) : data.locationBreakdown.map((row, i) => (
                    <tr key={row.label} style={trStyle}>
                      <td style={tdStyle}><span style={rankBadge}>#{i + 1}</span></td>
                      <td style={{ ...tdStyle, fontWeight: 600 }}>{row.label}</td>
                      <td style={tdStyle}>{row.count}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {/* Detail drill-down */}
          {data.detailReports?.length > 0 && (
            <div style={{ marginTop: 24 }}>
              <h4 style={chartTitleStyle}>
                Detail Records{severity ? ` — ${severity}` : ''}
                <span style={{ marginLeft: 8, fontSize: 13, color: '#64748b', fontWeight: 400 }}>
                  ({data.detailReports.length} shown)
                </span>
              </h4>
              <div style={{ overflowX: 'auto' }}>
                <table style={tableStyle}>
                  <thead>
                    <tr style={theadRowStyle}>
                      {['ID', 'Location', 'Type', 'Severity', 'Status', 'Reported At', 'Reporter'].map(h => (
                        <th key={h} style={thStyle}>{h}</th>
                      ))}
                    </tr>
                  </thead>
                  <tbody>
                    {data.detailReports.map(r => (
                      <tr key={r.reportId} style={trStyle}>
                        <td style={tdStyle}>#{r.reportId}</td>
                        <td style={tdStyle}>{r.location}</td>
                        <td style={tdStyle}>{r.disasterType}</td>
                        <td style={tdStyle}>
                          <span style={severityBadge(r.severityLevel)}>{r.severityLevel}</span>
                        </td>
                        <td style={tdStyle}>{r.status}</td>
                        <td style={tdStyle}>{r.reportedAt ? new Date(r.reportedAt).toLocaleString() : '—'}</td>
                        <td style={tdStyle}>{r.reportedByName || '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </>
      )}
    </section>
  );
}

function SummaryCard({ label, value, tone = 'default' }) {
  return (
    <div style={summaryCardStyle(tone)}>
      <div style={{ fontSize: 12, textTransform: 'uppercase', letterSpacing: '0.08em', color: '#64748b' }}>{label}</div>
      <div style={{ marginTop: 6, fontSize: 26, fontWeight: 700, color: '#0f172a' }}>{value ?? '—'}</div>
    </div>
  );
}

const panelStyle = { background: '#ffffff', borderRadius: 24, padding: 24, boxShadow: '0 16px 40px rgba(15,23,42,0.08)' };
const eyebrowStyle = { fontSize: 12, letterSpacing: '0.14em', textTransform: 'uppercase', color: '#1d4ed8' };
const summaryGridStyle = { display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px,1fr))', gap: 12, marginBottom: 20 };
const summaryCardStyle = (tone) => ({
  background: tone === 'danger' ? '#fff1f2' : tone === 'info' ? '#eff6ff' : '#f8fafc',
  borderRadius: 18, padding: '14px 16px'
});
const filterRowStyle = { display: 'flex', gap: 14, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 18 };
const fieldStyle = { display: 'block' };
const labelStyle = { display: 'block', marginBottom: 6, fontWeight: 600, color: '#0f172a', fontSize: 13 };
const inputStyle = { border: '1px solid #cbd5e1', borderRadius: 14, padding: '10px 14px', fontSize: 14, fontFamily: 'inherit' };
const primaryButtonStyle = { border: 0, borderRadius: 14, padding: '10px 18px', background: '#1d4ed8', color: '#f8fafc', fontWeight: 700, cursor: 'pointer' };
const chartsRowStyle = { display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(280px,1fr))', gap: 20, marginTop: 6 };
const chartBoxStyle = { background: '#f8fafc', borderRadius: 18, padding: 18 };
const chartTitleStyle = { margin: '0 0 12px', fontSize: 15, fontWeight: 700, color: '#0f172a' };
const activeBadgeStyle = { fontSize: 13, fontWeight: 500, color: '#dc2626' };
const tableStyle = { width: '100%', borderCollapse: 'collapse' };
const theadRowStyle = { textAlign: 'left', borderBottom: '1px solid #e2e8f0' };
const thStyle = { padding: '10px 12px', fontSize: 12, color: '#475569', textTransform: 'uppercase', letterSpacing: '0.06em' };
const tdStyle = { padding: '12px 12px', verticalAlign: 'top', color: '#0f172a' };
const trStyle = { borderBottom: '1px solid #f1f5f9' };
const emptyStyle = { padding: '16px 12px', color: '#64748b' };
const rankBadge = { display: 'inline-block', background: '#eff6ff', color: '#1d4ed8', borderRadius: 8, padding: '2px 8px', fontWeight: 700, fontSize: 13 };
const severityBadge = (s) => ({
  display: 'inline-flex', alignItems: 'center', borderRadius: 999, padding: '4px 10px', fontSize: 12, fontWeight: 700,
  background: s === 'CRITICAL' ? '#fee2e2' : s === 'HIGH' ? '#ffedd5' : s === 'MEDIUM' ? '#fef3c7' : '#dcfce7',
  color:      s === 'CRITICAL' ? '#b91c1c' : s === 'HIGH' ? '#c2410c' : s === 'MEDIUM' ? '#b45309' : '#166534'
});

export default IncidentStatistics;
