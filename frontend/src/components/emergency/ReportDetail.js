import React, { useEffect, useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import { updateStatus } from '../../services/emergencyService';
import { getErrorMessage } from '../../utils/apiErrors';

function ReportDetail({ report, onStatusUpdated, allowStatusUpdates = true }) {
  const [nextStatus, setNextStatus] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const nextStatusOptions = useMemo(() => getNextStatusOptions(report?.status), [report?.status]);

  useEffect(() => {
    setNextStatus(nextStatusOptions[0] || '');
    setError('');
    setSuccess('');
  }, [report?.reportId, nextStatusOptions]);

  const handleUpdateStatus = async (event) => {
    event.preventDefault();
    if (!report || !nextStatus) {
      return;
    }

    setSaving(true);
    setError('');
    setSuccess('');

    try {
      const response = await updateStatus(report.reportId, nextStatus);
      setSuccess(`Status updated to ${response.data.status}.`);
      onStatusUpdated?.(response.data);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to update the incident status.'));
    } finally {
      setSaving(false);
    }
  };

  if (!report) {
    return (
      <section style={panelStyle}>
        <div style={eyebrowStyle}>UC-06</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Incident detail</h3>
        <p style={{ margin: 0, color: '#64748b', lineHeight: 1.7 }}>
          Select an incident from the dashboard to review its full details and update the workflow status.
        </p>
      </section>
    );
  }

  return (
    <section style={panelStyle}>
      <div style={{ display: 'flex', justifyContent: 'space-between', gap: 14, alignItems: 'flex-start', flexWrap: 'wrap' }}>
        <div>
          <div style={eyebrowStyle}>UC-06</div>
          <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Report #{report.reportId}</h3>
          <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
            Review the operational record and apply the next allowed status transition.
          </p>
        </div>
        <StatusBadge label={report.status} />
      </div>

      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />

      <div style={detailGridStyle}>
        <DetailItem label="Location" value={report.location} />
        <DetailItem label="Disaster type" value={report.disasterType} />
        <DetailItem label="Severity" value={report.severityLevel} />
        <DetailItem label="Reported at" value={formatDate(report.reportedAt)} />
        <DetailItem label="Reported by" value={report.reportedByName || 'System'} />
        <DetailItem label="Current status" value={report.status} />
      </div>

      <div style={{ marginTop: 20 }}>
        <div style={{ marginBottom: 8, fontWeight: 600, color: '#0f172a' }}>Description</div>
        <div style={descriptionStyle}>{report.description || 'No description was provided for this report.'}</div>
      </div>

      <form onSubmit={handleUpdateStatus} style={{ marginTop: 22 }}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12, alignItems: 'end' }}>
          <label style={{ display: 'block' }}>
            <span style={labelStyle}>Next status</span>
            <select
              value={nextStatus}
              onChange={(event) => setNextStatus(event.target.value)}
              disabled={!allowStatusUpdates || nextStatusOptions.length === 0}
              style={inputStyle}
            >
              {nextStatusOptions.length === 0 ? (
                <option value="">No further transition available</option>
              ) : (
                nextStatusOptions.map((option) => (
                  <option key={option} value={option}>
                    {option}
                  </option>
                ))
              )}
            </select>
          </label>

          <button
            type="submit"
            disabled={!allowStatusUpdates || !nextStatus || saving}
            style={{
              ...primaryButtonStyle,
              minHeight: 48,
              opacity: !allowStatusUpdates || !nextStatus || saving ? 0.6 : 1,
              cursor: !allowStatusUpdates || !nextStatus || saving ? 'not-allowed' : 'pointer'
            }}
          >
            {saving ? 'Updating...' : 'Update status'}
          </button>
        </div>
      </form>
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

function StatusBadge({ label }) {
  const tone = label === 'ACTIVE'
    ? { background: '#dbeafe', color: '#1d4ed8' }
    : label === 'RESOLVED'
      ? { background: '#e2e8f0', color: '#334155' }
      : { background: '#fef3c7', color: '#b45309' };

  return (
    <span
      style={{
        display: 'inline-flex',
        alignItems: 'center',
        borderRadius: 999,
        padding: '7px 12px',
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

function getNextStatusOptions(status) {
  switch (status) {
    case 'PENDING':
      return ['ACTIVE'];
    case 'ACTIVE':
      return ['RESOLVED'];
    default:
      return [];
  }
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

const eyebrowStyle = {
  fontSize: 12,
  letterSpacing: '0.14em',
  textTransform: 'uppercase',
  color: '#1d4ed8'
};

const detailGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
  gap: 14,
  marginTop: 20
};

const detailItemStyle = {
  background: '#f8fafc',
  borderRadius: 18,
  padding: '14px 16px'
};

const descriptionStyle = {
  background: '#f8fafc',
  borderRadius: 18,
  padding: '16px 18px',
  color: '#334155',
  lineHeight: 1.7,
  whiteSpace: 'pre-wrap'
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
  fontWeight: 700
};

export default ReportDetail;
