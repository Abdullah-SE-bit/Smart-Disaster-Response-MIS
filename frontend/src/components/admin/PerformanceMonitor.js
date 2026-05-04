import React, { useState, useEffect, useCallback } from 'react';
import { getBenchmark, runBenchmark } from '../../services/performanceService';

/**
 * UC-29: Monitor System Performance
 * Displays index vs non-index query benchmarks, and view vs base-table latency.
 */
function PerformanceMonitor() {
  const [report, setReport]   = useState(null);
  const [loading, setLoading] = useState(false);
  const [running, setRunning] = useState(false);
  const [error, setError]     = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await getBenchmark();
      setReport(res.data);
    } catch (e) {
      setError(e?.response?.data?.message || 'Failed to load benchmark data.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const handleRun = async () => {
    setRunning(true);
    setError('');
    try {
      const res = await runBenchmark();
      setReport(res.data);
    } catch (e) {
      setError(e?.response?.data?.message || 'Benchmark failed.');
    } finally {
      setRunning(false);
    }
  };

  const fmtMs  = (ms)  => (ms  != null ? `${ms} ms`   : '—');
  const fmtPct = (pct) => (pct != null ? `${pct.toFixed(1)}%` : '—');

  const barColor = (pct) => {
    if (pct == null) return '#ccc';
    if (pct >= 0)    return '#22c55e';
    return '#ef4444';
  };

  const barWidth = (pct) =>
    `${Math.min(100, Math.max(0, Math.abs(pct || 0)))}%`;

  const measuredAt = report?.measuredAt
    ? new Date(report.measuredAt).toLocaleString()
    : null;

  return (
    <div style={{ padding: '24px', fontFamily: 'Inter, sans-serif', maxWidth: 900 }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 20 }}>
        <div>
          <h2 style={{ margin: 0, fontSize: 22, fontWeight: 700 }}>System Performance Benchmark</h2>
          {measuredAt && (
            <p style={{ margin: '4px 0 0', fontSize: 13, color: '#6b7280' }}>
              Last measured: {measuredAt}
            </p>
          )}
        </div>
        <button
          onClick={handleRun}
          disabled={running || loading}
          style={{
            padding: '8px 18px', borderRadius: 8, border: 'none',
            background: running ? '#6b7280' : '#2563eb', color: '#fff',
            cursor: running ? 'not-allowed' : 'pointer', fontWeight: 600, fontSize: 14,
          }}
        >
          {running ? 'Running…' : 'Run Benchmark'}
        </button>
      </div>

      {loading && <p style={{ color: '#6b7280' }}>Loading benchmark data…</p>}
      {error   && <p style={{ color: '#ef4444', fontWeight: 600 }}>{error}</p>}

      {report && !loading && (
        <>
          {/* Section 1: Index comparison */}
          <Section title="Query Performance: Index vs No Index"
                   subtitle="EmergencyReports WHERE disaster_type = 'FLOOD'">
            <MetricRow
              label="Without Index (full scan)"
              value={fmtMs(report.queryWithoutIndexMs)}
              highlight={false}
            />
            <MetricRow
              label="With Index (IX_EmergencyReports_Type_Severity_Status)"
              value={fmtMs(report.queryWithIndexMs)}
              highlight={true}
            />
            <ImprovementBar
              label="Index Improvement"
              pct={report.indexImprovementPercent}
              fmtPct={fmtPct}
              barColor={barColor}
              barWidth={barWidth}
            />
          </Section>

          {/* Section 2: View vs base table */}
          <Section title="View vs Base Table Latency"
                   subtitle="vw_ActiveEmergencies vs EmergencyReports (PENDING/ACTIVE)">
            <MetricRow
              label="Base table query"
              value={fmtMs(report.tableLatencyMs)}
              highlight={false}
            />
            <MetricRow
              label="View (vw_ActiveEmergencies)"
              value={fmtMs(report.viewLatencyMs)}
              highlight={true}
            />
            <ImprovementBar
              label="View vs Table Δ"
              pct={report.viewImprovementPercent}
              fmtPct={fmtPct}
              barColor={barColor}
              barWidth={barWidth}
            />
          </Section>

          <p style={{ fontSize: 12, color: '#9ca3af', marginTop: 16 }}>
            * Times measured via <code>System.nanoTime()</code> in JVM. Results may vary by load.
            Index hint <code>WITH (INDEX(0))</code> forces a full scan for comparison.
          </p>
        </>
      )}
    </div>
  );
}

function Section({ title, subtitle, children }) {
  return (
    <div style={{
      background: '#f9fafb', border: '1px solid #e5e7eb',
      borderRadius: 10, padding: '20px 24px', marginBottom: 20,
    }}>
      <h3 style={{ margin: '0 0 4px', fontSize: 16, fontWeight: 700 }}>{title}</h3>
      <p style={{ margin: '0 0 16px', fontSize: 13, color: '#6b7280' }}>{subtitle}</p>
      {children}
    </div>
  );
}

function MetricRow({ label, value, highlight }) {
  return (
    <div style={{
      display: 'flex', justifyContent: 'space-between', alignItems: 'center',
      padding: '8px 12px', borderRadius: 6, marginBottom: 8,
      background: highlight ? '#eff6ff' : '#fff',
      border: `1px solid ${highlight ? '#bfdbfe' : '#e5e7eb'}`,
    }}>
      <span style={{ fontSize: 14, color: '#374151' }}>{label}</span>
      <span style={{
        fontSize: 15, fontWeight: 700,
        color: highlight ? '#1d4ed8' : '#374151',
        fontFamily: 'monospace',
      }}>{value}</span>
    </div>
  );
}

function ImprovementBar({ label, pct, fmtPct, barColor, barWidth }) {
  const color = barColor(pct);
  const width = barWidth(pct);
  const text  = fmtPct(pct);
  const sign  = pct != null && pct >= 0 ? '▼ faster' : '▲ slower';

  return (
    <div style={{ marginTop: 12 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6 }}>
        <span style={{ fontSize: 13, fontWeight: 600, color: '#374151' }}>{label}</span>
        <span style={{ fontSize: 13, fontWeight: 700, color }}>
          {text} {sign}
        </span>
      </div>
      <div style={{ background: '#e5e7eb', borderRadius: 9999, height: 10, overflow: 'hidden' }}>
        <div style={{ width, background: color, height: '100%', borderRadius: 9999, transition: 'width 0.5s ease' }} />
      </div>
    </div>
  );
}

export default PerformanceMonitor;
