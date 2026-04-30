import React, { useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import { submitReport } from '../../services/emergencyService';
import { getErrorMessage } from '../../utils/apiErrors';

const EMPTY_FORM = {
  location: '',
  disasterType: 'FLOOD',
  severityLevel: 'MEDIUM',
  description: ''
};

const DISASTER_TYPES = ['FLOOD', 'EARTHQUAKE', 'FIRE', 'OTHER'];
const SEVERITY_LEVELS = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];

function ReportForm({ onSubmitted }) {
  const [form, setForm] = useState(EMPTY_FORM);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
    setError('');
    setSuccess('');
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError('');
    setSuccess('');

    try {
      const response = await submitReport({
        location: form.location,
        disasterType: form.disasterType,
        severityLevel: form.severityLevel,
        description: form.description
      });

      setSuccess(`Emergency Report #${response.data.reportId} submitted successfully.`);
      setForm(EMPTY_FORM);
      onSubmitted?.(response.data);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to submit the emergency report.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 18 }}>
        <div style={eyebrowStyle}>UC-04</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Submit emergency report</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Capture the incident location, classification, and severity. The report timestamp and initial status are set
          automatically on submission.
        </p>
      </div>

      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />

      <form onSubmit={handleSubmit}>
        <label style={fieldStyle}>
          <span style={labelStyle}>Incident location</span>
          <input
            name="location"
            value={form.location}
            onChange={handleChange}
            maxLength={255}
            required
            style={inputStyle}
          />
        </label>

        <div style={splitFieldRowStyle}>
          <label style={fieldStyle}>
            <span style={labelStyle}>Disaster type</span>
            <select
              name="disasterType"
              value={form.disasterType}
              onChange={handleChange}
              style={inputStyle}
            >
              {DISASTER_TYPES.map((type) => (
                <option key={type} value={type}>
                  {type.replace('_', ' ')}
                </option>
              ))}
            </select>
          </label>

          <label style={fieldStyle}>
            <span style={labelStyle}>Severity</span>
            <select
              name="severityLevel"
              value={form.severityLevel}
              onChange={handleChange}
              style={inputStyle}
            >
              {SEVERITY_LEVELS.map((level) => (
                <option key={level} value={level}>
                  {level}
                </option>
              ))}
            </select>
          </label>
        </div>

        <label style={fieldStyle}>
          <span style={labelStyle}>Description</span>
          <textarea
            name="description"
            value={form.description}
            onChange={handleChange}
            maxLength={1000}
            rows={6}
            style={{ ...inputStyle, resize: 'vertical', minHeight: 132 }}
            placeholder="Witness summary, affected area, immediate hazards, and any urgent follow-up."
          />
        </label>

        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 16, flexWrap: 'wrap' }}>
          <div style={{ color: '#64748b', fontSize: 13, lineHeight: 1.5 }}>
            Required fields: location, disaster type, and severity level.
          </div>
          <button type="submit" disabled={saving} style={primaryButtonStyle}>
            {saving ? 'Submitting...' : 'Submit report'}
          </button>
        </div>
      </form>
    </section>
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

const fieldStyle = {
  display: 'block',
  marginBottom: 16
};

const splitFieldRowStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
  gap: 14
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

const primaryButtonStyle = {
  border: 0,
  borderRadius: 14,
  padding: '12px 18px',
  background: '#1d4ed8',
  color: '#f8fafc',
  fontWeight: 700,
  cursor: 'pointer'
};

export default ReportForm;
