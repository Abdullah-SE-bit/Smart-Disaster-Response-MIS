import React, { useEffect, useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { getAdmissions, getHospitals } from '../../services/hospitalService';
import { getErrorMessage } from '../../utils/apiErrors';

function HospitalCapacityView({ refreshToken = 0 }) {
  const [locationFilter, setLocationFilter] = useState('');
  const [appliedLocation, setAppliedLocation] = useState('');
  const [hospitals, setHospitals] = useState([]);
  const [selectedHospitalId, setSelectedHospitalId] = useState(null);
  const [admissions, setAdmissions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [detailLoading, setDetailLoading] = useState(false);
  const [error, setError] = useState('');

  const loadHospitals = async () => {
    setLoading(true);
    setError('');

    try {
      const params = {};
      if (appliedLocation) {
        params.location = appliedLocation;
      }

      const response = await getHospitals(params);
      const rows = Array.isArray(response.data) ? response.data : [];
      setHospitals(rows);
      setSelectedHospitalId((current) => {
        if (current && rows.some((item) => item.hospitalId === current)) {
          return current;
        }
        return rows[0]?.hospitalId ?? null;
      });
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load hospital capacity data.'));
      setHospitals([]);
      setSelectedHospitalId(null);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadHospitals();
  }, [appliedLocation, refreshToken]);

  useEffect(() => {
    let ignore = false;

    const loadAdmissions = async () => {
      if (!selectedHospitalId) {
        setAdmissions([]);
        return;
      }

      setDetailLoading(true);
      try {
        const response = await getAdmissions({ hospitalId: selectedHospitalId, status: 'ADMITTED' });
        if (!ignore) {
          setAdmissions(Array.isArray(response.data) ? response.data : []);
        }
      } catch (requestError) {
        if (!ignore) {
          setError(getErrorMessage(requestError, 'Unable to load hospital admissions.'));
          setAdmissions([]);
        }
      } finally {
        if (!ignore) {
          setDetailLoading(false);
        }
      }
    };

    loadAdmissions();
    return () => {
      ignore = true;
    };
  }, [selectedHospitalId, refreshToken]);

  const selectedHospital = useMemo(() => (
    hospitals.find((item) => item.hospitalId === selectedHospitalId) || null
  ), [hospitals, selectedHospitalId]);

  const metrics = useMemo(() => ({
    visible: hospitals.length,
    full: hospitals.filter((hospital) => hospital.fullCapacity).length,
    low: hospitals.filter((hospital) => hospital.lowAvailability).length,
    freeBeds: hospitals.reduce((sum, hospital) => sum + hospital.availableBeds, 0)
  }), [hospitals]);

  const handleApply = (event) => {
    event.preventDefault();
    setAppliedLocation(locationFilter.trim());
  };

  const handleReset = () => {
    setLocationFilter('');
    setAppliedLocation('');
  };

  return (
    <section style={panelStyle}>
      <div style={headerRowStyle}>
        <div>
          <div style={eyebrowStyle}>UC-15</div>
          <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Hospital coordination</h3>
          <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
            Compare live bed capacity across hospitals, spot saturation early, and inspect active admissions per facility.
          </p>
        </div>

        <div style={summaryGridStyle}>
          <MetricCard label="Visible" value={metrics.visible} />
          <MetricCard label="Full capacity" value={metrics.full} tone={metrics.full ? 'danger' : 'default'} />
          <MetricCard label="Low availability" value={metrics.low} tone={metrics.low ? 'warning' : 'default'} />
          <MetricCard label="Free beds" value={metrics.freeBeds} />
        </div>
      </div>

      <form onSubmit={handleApply} style={filterBarStyle}>
        <label style={fieldStyle}>
          <span style={labelStyle}>Location filter</span>
          <input
            value={locationFilter}
            onChange={(event) => setLocationFilter(event.target.value)}
            placeholder="Filter by area or city"
            style={inputStyle}
          />
        </label>

        <div style={buttonRowStyle}>
          <button type="submit" style={primaryButtonStyle}>Apply filter</button>
          <button type="button" onClick={handleReset} style={secondaryButtonStyle}>Reset</button>
        </div>
      </form>

      <AlertBanner message={error} type="error" />

      {loading ? (
        <LoadingSpinner />
      ) : (
        <div style={layoutStyle}>
          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse' }}>
              <thead>
                <tr style={{ textAlign: 'left', borderBottom: '1px solid #e2e8f0' }}>
                  {['Hospital', 'Location', 'Beds', 'Occupancy', 'Status'].map((heading) => (
                    <th key={heading} style={headerCellStyle}>{heading}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {hospitals.length === 0 ? (
                  <tr>
                    <td colSpan={5} style={{ padding: '18px 10px', color: '#64748b' }}>
                      No hospitals matched the current filter.
                    </td>
                  </tr>
                ) : (
                  hospitals.map((hospital) => (
                    <tr
                      key={hospital.hospitalId}
                      onClick={() => setSelectedHospitalId(hospital.hospitalId)}
                      style={{
                        borderBottom: '1px solid #f1f5f9',
                        cursor: 'pointer',
                        background: hospital.hospitalId === selectedHospitalId ? '#eff6ff' : hospital.fullCapacity ? '#fff1f2' : '#ffffff'
                      }}
                    >
                      <td style={cellStyle}>
                        <div style={{ fontWeight: 700, color: '#0f172a' }}>{hospital.name}</div>
                        <div style={{ color: '#64748b', fontSize: 13 }}>Hospital #{hospital.hospitalId}</div>
                      </td>
                      <td style={cellStyle}>{hospital.location || 'Unknown'}</td>
                      <td style={cellStyle}>
                        <div>{hospital.availableBeds} available</div>
                        <div style={{ color: '#64748b', fontSize: 13 }}>of {hospital.totalBeds}</div>
                      </td>
                      <td style={cellStyle}>{hospital.occupancyRate}%</td>
                      <td style={cellStyle}>
                        <span style={badgeStyle(hospital)}>
                          {hospital.fullCapacity ? 'Full capacity' : hospital.lowAvailability ? 'Low availability' : 'Available'}
                        </span>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          <aside style={detailPanelStyle}>
            {!selectedHospital ? (
              <div style={{ color: '#64748b' }}>Select a hospital to inspect its active admissions.</div>
            ) : (
              <>
                <h4 style={{ margin: 0, fontSize: 22, color: '#0f172a' }}>{selectedHospital.name}</h4>
                <div style={detailGridStyle}>
                  <DetailItem label="Location" value={selectedHospital.location || 'Unknown'} />
                  <DetailItem label="Available beds" value={selectedHospital.availableBeds} />
                  <DetailItem label="Active admissions" value={selectedHospital.activeAdmissionsCount} />
                  <DetailItem label="Critical cases" value={selectedHospital.criticalCaseCount} />
                </div>

                <div style={{ marginTop: 18, fontWeight: 700, color: '#0f172a' }}>Active admissions</div>
                {detailLoading ? (
                  <LoadingSpinner />
                ) : admissions.length === 0 ? (
                  <div style={{ marginTop: 12, color: '#64748b' }}>No active admissions are currently recorded for this hospital.</div>
                ) : (
                  <div style={{ marginTop: 12, display: 'grid', gap: 10 }}>
                    {admissions.map((admission) => (
                      <div key={admission.admissionId} style={admissionCardStyle}>
                        <div style={{ fontWeight: 700, color: '#0f172a' }}>Admission #{admission.admissionId}</div>
                        <div style={{ marginTop: 4, color: '#475569' }}>
                          {admission.reportLocation ? `Incident #${admission.reportId} - ${admission.reportLocation}` : `Incident #${admission.reportId}`}
                        </div>
                        <div style={{ marginTop: 4, color: admission.critical ? '#b91c1c' : '#64748b', fontSize: 13 }}>
                          {admission.critical ? 'Critical case' : 'Standard case'}
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </>
            )}
          </aside>
        </div>
      )}
    </section>
  );
}

function MetricCard({ label, value, tone = 'default' }) {
  return (
    <div style={metricCardStyle(tone)}>
      <div style={{ color: '#64748b', fontSize: 12, textTransform: 'uppercase', letterSpacing: '0.08em' }}>{label}</div>
      <div style={{ marginTop: 6, fontSize: 24, fontWeight: 700, color: '#0f172a' }}>{value}</div>
    </div>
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
  minWidth: 360
};

const metricCardStyle = (tone) => ({
  background: tone === 'danger' ? '#fff1f2' : tone === 'warning' ? '#fef3c7' : '#f8fafc',
  borderRadius: 18,
  padding: '14px 16px'
});

const eyebrowStyle = {
  fontSize: 12,
  letterSpacing: '0.14em',
  textTransform: 'uppercase',
  color: '#1d4ed8'
};

const filterBarStyle = {
  display: 'grid',
  gridTemplateColumns: 'minmax(220px, 320px) auto',
  gap: 14,
  alignItems: 'end',
  marginBottom: 20
};

const fieldStyle = {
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
  fontSize: 15
};

const buttonRowStyle = {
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

const layoutStyle = {
  display: 'grid',
  gridTemplateColumns: 'minmax(0, 1.6fr) minmax(280px, 1fr)',
  gap: 20,
  alignItems: 'start'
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

const detailPanelStyle = {
  background: '#f8fafc',
  borderRadius: 18,
  padding: 18
};

const detailGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(140px, 1fr))',
  gap: 12,
  marginTop: 16
};

const detailItemStyle = {
  background: '#ffffff',
  borderRadius: 14,
  padding: '14px 16px'
};

const admissionCardStyle = {
  background: '#ffffff',
  borderRadius: 14,
  padding: '12px 14px'
};

const badgeStyle = (hospital) => {
  if (hospital.fullCapacity) {
    return {
      display: 'inline-flex',
      alignItems: 'center',
      borderRadius: 999,
      padding: '6px 10px',
      fontSize: 12,
      fontWeight: 700,
      background: '#fee2e2',
      color: '#b91c1c'
    };
  }

  if (hospital.lowAvailability) {
    return {
      display: 'inline-flex',
      alignItems: 'center',
      borderRadius: 999,
      padding: '6px 10px',
      fontSize: 12,
      fontWeight: 700,
      background: '#fef3c7',
      color: '#b45309'
    };
  }

  return {
    display: 'inline-flex',
    alignItems: 'center',
    borderRadius: 999,
    padding: '6px 10px',
    fontSize: 12,
    fontWeight: 700,
    background: '#dcfce7',
    color: '#166534'
  };
};

export default HospitalCapacityView;
