import React, { useCallback, useEffect, useState } from 'react';
import { Line } from 'react-chartjs-2';
import { getErrorMessage } from '../../utils/apiErrors';
import '../../utils/chartConfig';
import { CHART_COLORS } from '../../utils/chartConfig';
import { getResponseAnalytics } from '../../services/reportingService';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';

const TEAM_TYPE_OPTIONS = ['MEDICAL', 'FIRE', 'RESCUE'];

function ResponseTimeAnalytics() {
  const [teamType, setTeamType] = useState('');
  const [data, setData]         = useState(null);
  const [loading, setLoading]   = useState(true);
  const [error, setError]       = useState('');

  const load = useCallback(async (type) => {
    setLoading(true);
    setError('');
    try {
      const params = {};
      if (type) params.teamType = type;
      const res = await getResponseAnalytics(params);
      setData(res.data);
    } catch (err) {
      setError(getErrorMessage(err, 'Unable to load response time analytics.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(''); }, [load]);

  const handleApply = () => load(teamType);

  const trendLabels = data?.trend?.map(p =>
    p.day ? new Date(p.day).toLocaleDateString() : '—'
  ) ?? [];

  const lineData = {
    labels: trendLabels,
    datasets: [
      {
        label: 'Avg Time-to-Assign (min)',
        data:  data?.trend?.map(p => p.avgAssignMinutes) ?? [],
        borderColor: CHART_COLORS.primary,
        backgroundColor: CHART_COLORS.primary + '22',
        tension: 0.35,
        fill: true,
        pointRadius: 4
      },
      {
        label: 'Avg Total Response (min)',
        data:  data?.trend?.map(p => p.avgResponseMinutes) ?? [],
        borderColor: CHART_COLORS.danger,
        backgroundColor: CHART_COLORS.danger + '22',
        tension: 0.35,
        fill: true,
        pointRadius: 4
      }
    ]
  };

  const lineOptions = {
    responsive: true, maintainAspectRatio: false,
    plugins: { legend: { position: 'top' }, title: { display: false } },
    scales: { y: { beginAtZero: true, title: { display: true, text: 'Minutes' } } }
  };

  const fmt = (n) => n != null ? `${n} min` : '—';

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 20 }}>
        <div style={eyebrowStyle}>UC-27</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 26, color: '#0f172a' }}>Response time analytics</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Evaluate team response efficiency across resolved incidents. Filter by team type to spot bottlenecks.
        </p>
      </div>

      {/* Summary cards */}
      {data && (
        <div style={summaryGridStyle}>
          <SummaryCard label="Resolved Incidents" value={data.resolvedIncidentCount}    />
          <SummaryCard label="Avg Assign Time"    value={fmt(data.avgAssignMinutes)}   tone="info"   />
          <SummaryCard label="Avg Response Time"  value={fmt(data.avgResponseMinutes)} tone="info"   />
          <SummaryCard label="Slowest Response"   value={fmt(data.maxResponseMinutes)} tone="danger" />
        </div>
      )}

      {/* Team type filter */}
      <div style={filterRowStyle}>
        <label style={fieldStyle}>
          <span style={labelStyle}>Team type</span>
          <select value={teamType} onChange={e => setTeamType(e.target.value)} style={inputStyle}>
            <option value="">All team types</option>
            {TEAM_TYPE_OPTIONS.map(o => <option key={o} value={o}>{o}</option>)}
          </select>
        </label>
        <div style={{ display: 'flex', alignItems: 'flex-end' }}>
          <button onClick={handleApply} style={primaryButtonStyle}>Apply</button>
        </div>
      </div>

      <AlertBanner message={error} type="error" />

      {loading ? <LoadingSpinner /> : data && (
        <>
          {/* Line chart */}
          <div style={chartBoxStyle}>
            <h4 style={chartTitleStyle}>Response Time Trend Over Time</h4>
            {data.trend?.length === 0 ? (
              <div style={emptyChartBox}>No trend data available. Response time is computed from completed assignments only.</div>
            ) : (
              <div style={{ height: 280 }}>
                <Line data={lineData} options={lineOptions} />
              </div>
            )}
          </div>

          {/* Summary stats table */}
          <div style={{ marginTop: 24 }}>
            <h4 style={chartTitleStyle}>Summary Statistics</h4>
            <div style={statsGridStyle}>
              {[
                { label: 'Min Time-to-Assign',   value: fmt(data.minAssignMinutes) },
                { label: 'Max Time-to-Assign',   value: fmt(data.maxAssignMinutes) },
                { label: 'Avg Time-to-Assign',   value: fmt(data.avgAssignMinutes) },
                { label: 'Min Total Response',   value: fmt(data.minResponseMinutes) },
                { label: 'Max Total Response',   value: fmt(data.maxResponseMinutes) },
                { label: 'Avg Total Response',   value: fmt(data.avgResponseMinutes) }
              ].map(stat => (
                <div key={stat.label} style={statCardStyle}>
                  <div style={statLabelStyle}>{stat.label}</div>
                  <div style={statValueStyle}>{stat.value}</div>
                </div>
              ))}
            </div>
          </div>

          {/* Bottleneck table */}
          <div style={{ marginTop: 24 }}>
            <h4 style={chartTitleStyle}>Top 5 Slowest Incidents (Bottlenecks)</h4>
            {!data.bottlenecks?.length ? (
              <div style={{ color: '#64748b', padding: '12px 0' }}>No completed incidents found for the selected filter.</div>
            ) : (
              <div style={{ overflowX: 'auto' }}>
                <table style={tableStyle}>
                  <thead>
                    <tr style={theadRowStyle}>
                      {['Rank', 'Report', 'Location', 'Team', 'Type', 'Time-to-Assign', 'Total Response'].map(h => (
                        <th key={h} style={thStyle}>{h}</th>
                      ))}
                    </tr>
                  </thead>
                  <tbody>
                    {data.bottlenecks.map((b, i) => (
                      <tr key={b.reportId} style={trStyle}>
                        <td style={tdStyle}><span style={rankBadge(i)}>{i + 1}</span></td>
                        <td style={tdStyle}>#{b.reportId}</td>
                        <td style={tdStyle}>{b.reportLocation || '—'}</td>
                        <td style={{ ...tdStyle, fontWeight: 600 }}>{b.teamName || `#${b.teamId}`}</td>
                        <td style={tdStyle}>{b.teamType}</td>
                        <td style={tdStyle}>{fmt(b.timeToAssignMinutes)}</td>
                        <td style={tdStyle}>
                          <span style={responseBadge(b.totalResponseMinutes)}>{fmt(b.totalResponseMinutes)}</span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}
    </section>
  );
}

function SummaryCard({ label, value, tone = 'default' }) {
  return (
    <div style={summaryCardStyle(tone)}>
      <div style={{ fontSize: 12, textTransform: 'uppercase', letterSpacing: '0.08em', color: '#64748b' }}>{label}</div>
      <div style={{ marginTop: 6, fontSize: 22, fontWeight: 700, color: '#0f172a' }}>{value ?? '—'}</div>
    </div>
  );
}

const panelStyle       = { background: '#ffffff', borderRadius: 24, padding: 24, boxShadow: '0 16px 40px rgba(15,23,42,0.08)' };
const eyebrowStyle     = { fontSize: 12, letterSpacing: '0.14em', textTransform: 'uppercase', color: '#1d4ed8' };
const summaryGridStyle = { display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px,1fr))', gap: 12, marginBottom: 20 };
const summaryCardStyle = (tone) => ({
  background: tone === 'danger' ? '#fff1f2' : tone === 'info' ? '#eff6ff' : '#f8fafc',
  borderRadius: 18, padding: '14px 16px'
});
const filterRowStyle   = { display: 'flex', gap: 14, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 18 };
const fieldStyle       = { display: 'block' };
const labelStyle       = { display: 'block', marginBottom: 6, fontWeight: 600, color: '#0f172a', fontSize: 13 };
const inputStyle       = { border: '1px solid #cbd5e1', borderRadius: 14, padding: '10px 14px', fontSize: 14, fontFamily: 'inherit' };
const primaryButtonStyle = { border: 0, borderRadius: 14, padding: '10px 18px', background: '#1d4ed8', color: '#f8fafc', fontWeight: 700, cursor: 'pointer' };
const chartBoxStyle    = { background: '#f8fafc', borderRadius: 18, padding: 18 };
const chartTitleStyle  = { margin: '0 0 12px', fontSize: 15, fontWeight: 700, color: '#0f172a' };
const emptyChartBox    = { color: '#64748b', padding: '24px 0', textAlign: 'center' };
const statsGridStyle   = { display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(160px,1fr))', gap: 12 };
const statCardStyle    = { background: '#f8fafc', borderRadius: 16, padding: '14px 16px' };
const statLabelStyle   = { fontSize: 12, color: '#64748b', textTransform: 'uppercase', letterSpacing: '0.08em' };
const statValueStyle   = { marginTop: 6, fontSize: 18, fontWeight: 700, color: '#0f172a' };
const tableStyle       = { width: '100%', borderCollapse: 'collapse' };
const theadRowStyle    = { textAlign: 'left', borderBottom: '1px solid #e2e8f0' };
const thStyle          = { padding: '10px 12px', fontSize: 12, color: '#475569', textTransform: 'uppercase', letterSpacing: '0.06em' };
const tdStyle          = { padding: '12px 12px', verticalAlign: 'top', color: '#0f172a' };
const trStyle          = { borderBottom: '1px solid #f1f5f9' };
const rankBadge = (i) => ({
  display: 'inline-block', borderRadius: 8, padding: '2px 8px', fontWeight: 700, fontSize: 13,
  background: i === 0 ? '#fee2e2' : i === 1 ? '#ffedd5' : '#f8fafc',
  color:      i === 0 ? '#b91c1c' : i === 1 ? '#c2410c' : '#475569'
});
const responseBadge = (min) => ({
  display: 'inline-block', borderRadius: 8, padding: '2px 8px', fontWeight: 700, fontSize: 13,
  background: min > 120 ? '#fee2e2' : min > 60 ? '#fef3c7' : '#dcfce7',
  color:      min > 120 ? '#b91c1c' : min > 60 ? '#b45309' : '#166534'
});

export default ResponseTimeAnalytics;
