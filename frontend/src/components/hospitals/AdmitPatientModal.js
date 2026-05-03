import React, { useEffect, useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { admitPatient, getHospitals } from '../../services/hospitalService';
import { getErrorMessage } from '../../utils/apiErrors';

function AdmitPatientModal({ selectedReport, onChanged }) {
  const [hospitals, setHospitals] = useState([]);
  const [hospitalId, setHospitalId] = useState('');
  const [critical, setCritical] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadHospitals = async () => {
    setLoading(true);
    setError('');

    try {
      const response = await getHospitals();
      const rows = Array.isArray(response.data) ? response.data : [];
      setHospitals(rows);
      setHospitalId(rows[0] ? String(rows[0].hospitalId) : '');
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load hospitals for admission.'));
      setHospitals([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadHospitals();
  }, []);

  const selectedHospital = useMemo(() => (
    hospitals.find((hospital) => String(hospital.hospitalId) === String(hospitalId)) || null
  ), [hospitals, hospitalId]);

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!selectedReport?.reportId || !hospitalId) {
      return;
    }

    setSaving(true);
    setError('');
    setSuccess('');

    try {
      const response = await admitPatient({
        hospitalId: Number(hospitalId),
        reportId: selectedReport.reportId,
        isCritical: critical
      });
      setSuccess(`Admission #${response.data.admissionId} created for ${response.data.hospitalName}.`);
      setCritical(false);
      await loadHospitals();
      onChanged?.();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to admit the patient to the selected hospital.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 18 }}>
        <div style={eyebrowStyle}>UC-16</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Admit patient</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Pick a hospital with remaining capacity and record whether the case requires critical handling.
        </p>
      </div>

      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />

      {!selectedReport ? (
        <div style={emptyStateStyle}>Select an active incident above before admitting a patient.</div>
      ) : loading ? (
        <LoadingSpinner />
      ) : (
        <form onSubmit={handleSubmit}>
          <div style={summaryGridStyle}>
            <SummaryItem label="Incident" value={`#${selectedReport.reportId} - ${selectedReport.location}`} />
            <SummaryItem label="Severity" value={selectedReport.severityLevel} />
          </div>

          <label style={{ display: 'block', marginTop: 18 }}>
            <span style={labelStyle}>Hospital</span>
            <select value={hospitalId} onChange={(event) => setHospitalId(event.target.value)} required style={inputStyle}>
              <option value="">Select a hospital</option>
              {hospitals.map((hospital) => (
                <option key={hospital.hospitalId} value={hospital.hospitalId}>
                  {hospital.name} - {hospital.availableBeds} free beds - {hospital.location || 'Unknown'}
                </option>
              ))}
            </select>
          </label>

          {selectedHospital && (
            <div style={summaryGridStyle}>
              <SummaryItem label="Available beds" value={selectedHospital.availableBeds} />
              <SummaryItem label="Occupancy" value={`${selectedHospital.occupancyRate}%`} />
              <SummaryItem label="Critical cases" value={selectedHospital.criticalCaseCount} />
            </div>
          )}

          <label style={toggleRowStyle}>
            <input
              type="checkbox"
              checked={critical}
              onChange={(event) => setCritical(event.target.checked)}
            />
            <span>Mark as critical case</span>
          </label>

          <div style={{ marginTop: 18 }}>
            <button
              type="submit"
              disabled={saving || !hospitalId}
              style={{
                ...primaryButtonStyle,
                opacity: saving || !hospitalId ? 0.7 : 1,
                cursor: saving || !hospitalId ? 'not-allowed' : 'pointer'
              }}
            >
              {saving ? 'Admitting...' : 'Confirm admission'}
            </button>
          </div>
        </form>
      )}
    </section>
  );
}

function SummaryItem({ label, value }) {
  return (
    <div style={summaryItemStyle}>
      <div style={{ fontSize: 12, letterSpacing: '0.08em', textTransform: 'uppercase', color: '#64748b' }}>{label}</div>
      <div style={{ marginTop: 6, fontWeight: 700, color: '#0f172a' }}>{value}</div>
    </div>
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

const summaryGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
  gap: 12,
  marginTop: 18
};

const summaryItemStyle = {
  background: '#f8fafc',
  borderRadius: 18,
  padding: '14px 16px'
};

const toggleRowStyle = {
  display: 'flex',
  alignItems: 'center',
  gap: 10,
  marginTop: 18,
  color: '#0f172a',
  fontWeight: 600
};

const primaryButtonStyle = {
  border: 0,
  borderRadius: 14,
  padding: '12px 16px',
  background: '#1d4ed8',
  color: '#f8fafc',
  fontWeight: 700
};

const emptyStateStyle = {
  padding: 24,
  borderRadius: 18,
  background: '#f8fafc',
  color: '#475569'
};

export default AdmitPatientModal;
