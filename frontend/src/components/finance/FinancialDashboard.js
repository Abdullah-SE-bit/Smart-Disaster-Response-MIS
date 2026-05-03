import React, { useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import { getSummary } from '../../services/financeService';
import { getErrorMessage } from '../../utils/apiErrors';

function FinancialDashboard() {
  const [filters, setFilters] = useState(defaultFilters());
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const netTone = useMemo(() => {
    if (!summary) return '#334155';
    return Number(summary.netBalance) >= 0 ? '#166534' : '#b91c1c';
  }, [summary]);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setFilters((current) => ({ ...current, [name]: value }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setLoading(true);
    setError('');

    try {
      const params = {
        from: `${filters.fromDate}T00:00:00`,
        to: `${filters.toDate}T23:59:59`
      };
      if (filters.reportId) {
        params.reportId = Number(filters.reportId);
      }

      const response = await getSummary(params);
      setSummary(response.data);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load financial summary.'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <section style={panelStyle}>
      <h3 style={headingStyle}>Financial Summary</h3>
      <AlertBanner message={error} type="error" />
      <form onSubmit={handleSubmit} style={filterRowStyle}>
        <input type="date" name="fromDate" value={filters.fromDate} onChange={handleChange} required style={inputStyle} />
        <input type="date" name="toDate" value={filters.toDate} onChange={handleChange} required style={inputStyle} />
        <input type="number" min="1" name="reportId" value={filters.reportId} onChange={handleChange} placeholder="Report ID (optional)" style={inputStyle} />
        <button type="submit" disabled={loading} style={buttonStyle}>{loading ? 'Loading...' : 'Load summary'}</button>
      </form>

      {summary && (
        <div style={cardsStyle}>
          <MetricCard label="Donations" value={summary.totalDonations} tone="#0f766e" />
          <MetricCard label="Expenses" value={summary.totalExpenses} tone="#b91c1c" />
          <MetricCard label="Procurement Cost" value={summary.totalProcurement} tone="#1d4ed8" />
          <MetricCard label="Net Balance" value={summary.netBalance} tone={netTone} />
        </div>
      )}
    </section>
  );
}

function MetricCard({ label, value, tone }) {
  return (
    <article style={{ ...cardStyle, borderColor: tone }}>
      <div style={{ fontSize: 12, textTransform: 'uppercase', color: '#64748b' }}>{label}</div>
      <div style={{ marginTop: 8, fontWeight: 800, fontSize: 24, color: tone }}>
        PKR {Number(value || 0).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
      </div>
    </article>
  );
}

function defaultFilters() {
  const now = new Date();
  const from = new Date(now);
  from.setDate(now.getDate() - 30);
  return {
    fromDate: toLocalDateInputValue(from),
    toDate: toLocalDateInputValue(now),
    reportId: ''
  };
}

function toLocalDateInputValue(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

const panelStyle = { background: '#fff', padding: 20, borderRadius: 12, border: '1px solid #e2e8f0', marginBottom: 16 };
const headingStyle = { margin: '0 0 12px', color: '#0f172a' };
const filterRowStyle = { display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 10 };
const inputStyle = { border: '1px solid #cbd5e1', borderRadius: 8, padding: '10px 12px' };
const buttonStyle = { border: 0, borderRadius: 8, padding: '10px 12px', fontWeight: 700, background: '#334155', color: '#fff' };
const cardsStyle = { marginTop: 16, display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 10 };
const cardStyle = { border: '1px solid', borderRadius: 8, padding: 12, background: '#f8fafc' };

export default FinancialDashboard;
