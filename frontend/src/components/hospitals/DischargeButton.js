import React, { useEffect, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { dischargePatient, getAdmissions } from '../../services/hospitalService';
import { getErrorMessage } from '../../utils/apiErrors';

function DischargeButton({ refreshToken = 0, onChanged }) {
  const [admissions, setAdmissions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [dischargingId, setDischargingId] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadAdmissions = async () => {
    setLoading(true);
    setError('');

    try {
      const response = await getAdmissions({ status: 'ADMITTED' });
      setAdmissions(Array.isArray(response.data) ? response.data : []);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load active patient admissions.'));
      setAdmissions([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAdmissions();
  }, [refreshToken]);

  const handleDischarge = async (admission) => {
    setDischargingId(admission.admissionId);
    setError('');
    setSuccess('');

    try {
      await dischargePatient(admission.admissionId);
      setSuccess(`Admission #${admission.admissionId} discharged from ${admission.hospitalName}.`);
      await loadAdmissions();
      onChanged?.();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to discharge the selected patient.'));
    } finally {
      setDischargingId(null);
    }
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 18 }}>
        <div style={eyebrowStyle}>UC-17</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Discharge patients</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Close active admissions and free beds back into the hospital capacity pool.
        </p>
      </div>

      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />

      {loading ? (
        <LoadingSpinner />
      ) : admissions.length === 0 ? (
        <div style={emptyStateStyle}>There are no active patient admissions to discharge.</div>
      ) : (
        <div style={{ overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse' }}>
            <thead>
              <tr style={{ textAlign: 'left', borderBottom: '1px solid #e2e8f0' }}>
                {['Admission', 'Hospital', 'Incident', 'Critical', 'Admitted', 'Action'].map((heading) => (
                  <th key={heading} style={headerCellStyle}>{heading}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {admissions.map((admission) => {
                const isDischarging = dischargingId === admission.admissionId;
                return (
                  <tr key={admission.admissionId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                    <td style={cellStyle}>#{admission.admissionId}</td>
                    <td style={cellStyle}>{admission.hospitalName}</td>
                    <td style={cellStyle}>
                      {admission.reportLocation ? `#${admission.reportId} - ${admission.reportLocation}` : `#${admission.reportId}`}
                    </td>
                    <td style={cellStyle}>
                      <span style={badgeStyle(admission.critical)}>
                        {admission.critical ? 'Critical' : 'Standard'}
                      </span>
                    </td>
                    <td style={cellStyle}>{new Date(admission.admittedAt).toLocaleString()}</td>
                    <td style={cellStyle}>
                      <button
                        type="button"
                        onClick={() => handleDischarge(admission)}
                        disabled={isDischarging}
                        style={{
                          ...primaryButtonStyle,
                          opacity: isDischarging ? 0.7 : 1,
                          cursor: isDischarging ? 'not-allowed' : 'pointer'
                        }}
                      >
                        {isDischarging ? 'Discharging...' : 'Discharge'}
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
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

const emptyStateStyle = {
  padding: 24,
  borderRadius: 18,
  background: '#f8fafc',
  color: '#475569'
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

const primaryButtonStyle = {
  border: 0,
  borderRadius: 14,
  padding: '12px 16px',
  background: '#1d4ed8',
  color: '#f8fafc',
  fontWeight: 700
};

const badgeStyle = (critical) => ({
  display: 'inline-flex',
  alignItems: 'center',
  borderRadius: 999,
  padding: '6px 10px',
  fontSize: 12,
  fontWeight: 700,
  background: critical ? '#fee2e2' : '#dbeafe',
  color: critical ? '#b91c1c' : '#1d4ed8'
});

export default DischargeButton;
