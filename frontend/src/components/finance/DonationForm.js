import React, { useEffect, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import { getReports } from '../../services/emergencyService';
import { recordDonation } from '../../services/financeService';
import { getErrorMessage } from '../../utils/apiErrors';

function DonationForm() {
  const [reports, setReports] = useState([]);
  const [form, setForm] = useState({ donorName: '', amount: '', reportId: '', description: '' });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    let ignore = false;
    const loadReports = async () => {
      try {
        const response = await getReports({ status: 'ALL' });
        if (ignore) return;
        const rows = Array.isArray(response.data) ? response.data : [];
        setReports(rows);
        if (rows[0]) {
          setForm((current) => ({ ...current, reportId: String(rows[0].reportId) }));
        }
      } catch (requestError) {
        if (!ignore) setError(getErrorMessage(requestError, 'Unable to load disaster events.'));
      } finally {
        if (!ignore) setLoading(false);
      }
    };

    loadReports();
    return () => {
      ignore = true;
    };
  }, []);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError('');
    setSuccess('');

    try {
      const response = await recordDonation({
        donorName: form.donorName.trim(),
        amount: Number(form.amount),
        reportId: Number(form.reportId),
        description: form.description.trim() || null
      });
      setSuccess(`Donation #${response.data.transactionId} recorded and sent for admin approval.`);
      setForm((current) => ({ ...current, donorName: '', amount: '', description: '' }));
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to record donation.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <section style={panelStyle}>
      <h3 style={headingStyle}>Record Donation</h3>
      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />
      {loading ? <p>Loading...</p> : (
        <form onSubmit={handleSubmit} style={gridStyle}>
          {reports.length === 0 && (
            <p style={{ margin: 0, color: '#64748b' }}>Create a disaster report before recording a donation.</p>
          )}
          <input name="donorName" placeholder="Donor name" value={form.donorName} onChange={handleChange} required style={inputStyle} />
          <input name="amount" type="number" step="0.01" min="0.01" placeholder="Amount" value={form.amount} onChange={handleChange} required style={inputStyle} />
          <select name="reportId" value={form.reportId} onChange={handleChange} required style={inputStyle}>
            <option value="">Select disaster event</option>
            {reports.map((report) => (
              <option key={report.reportId} value={report.reportId}>#{report.reportId} - {report.location}</option>
            ))}
          </select>
          <input name="description" placeholder="Description" value={form.description} onChange={handleChange} style={inputStyle} />
          <button type="submit" disabled={saving || reports.length === 0} style={buttonStyle}>{saving ? 'Saving...' : 'Save donation'}</button>
        </form>
      )}
    </section>
  );
}

const panelStyle = { background: '#fff', padding: 20, borderRadius: 12, border: '1px solid #e2e8f0', marginBottom: 16 };
const headingStyle = { margin: '0 0 12px', color: '#0f172a' };
const gridStyle = { display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 10 };
const inputStyle = { border: '1px solid #cbd5e1', borderRadius: 8, padding: '10px 12px' };
const buttonStyle = { border: 0, borderRadius: 8, padding: '10px 14px', fontWeight: 700, background: '#0f766e', color: '#fff' };

export default DonationForm;
