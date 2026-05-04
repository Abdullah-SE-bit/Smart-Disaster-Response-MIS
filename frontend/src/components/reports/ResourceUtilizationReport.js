import React, { useCallback, useEffect, useState } from 'react';
import { Bar } from 'react-chartjs-2';
import { getErrorMessage } from '../../utils/apiErrors';
import '../../utils/chartConfig';
import { CHART_COLORS } from '../../utils/chartConfig';
import { getResourceReport } from '../../services/reportingService';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';

function ResourceUtilizationReport() {
  const [warehouseId, setWarehouseId] = useState('');
  const [data, setData]               = useState(null);
  const [loading, setLoading]         = useState(true);
  const [error, setError]             = useState('');

  const load = useCallback(async (wid) => {
    setLoading(true);
    setError('');
    try {
      const params = {};
      if (wid) params.warehouseId = wid;
      const res = await getResourceReport(params);
      setData(res.data);
    } catch (err) {
      setError(getErrorMessage(err, 'Unable to load resource utilization report.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(''); }, [load]);

  const handleApply = () => load(warehouseId);

  const barData = {
    labels: data?.utilization?.map(i => i.resourceType) ?? [],
    datasets: [
      {
        label: 'Dispatched',
        data:  data?.utilization?.map(i => i.dispatched) ?? [],
        backgroundColor: CHART_COLORS.primary,
        borderRadius: 6,
        maxBarThickness: 40
      },
      {
        label: 'Consumed',
        data:  data?.utilization?.map(i => i.consumed) ?? [],
        backgroundColor: CHART_COLORS.secondary,
        borderRadius: 6,
        maxBarThickness: 40
      }
    ]
  };

  const barOptions = {
    responsive: true, maintainAspectRatio: false,
    plugins: { legend: { position: 'top' }, title: { display: false } },
    scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 20 }}>
        <div style={eyebrowStyle}>UC-26</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 26, color: '#0f172a' }}>Resource utilization report</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Compare dispatched vs consumed resources, identify surplus waste, and track low-stock alerts across all warehouses.
        </p>
      </div>

      {/* Summary cards */}
      {data && (
        <div style={summaryGridStyle}>
          <SummaryCard label="Total Dispatched" value={data.totalDispatched} />
          <SummaryCard label="Total Consumed"   value={data.totalConsumed}   tone="info" />
          <SummaryCard label="Surplus / Waste"  value={data.totalSurplus}    tone={data.totalSurplus > 0 ? 'warn' : 'default'} />
          <SummaryCard label="Low-Stock Items"  value={data.lowStockAlerts?.length ?? 0} tone={data.lowStockAlerts?.length ? 'danger' : 'default'} />
        </div>
      )}

      {/* Warehouse filter */}
      <div style={filterRowStyle}>
        <label style={fieldStyle}>
          <span style={labelStyle}>Warehouse ID (blank = all)</span>
          <input
            type="number"
            value={warehouseId}
            onChange={e => setWarehouseId(e.target.value)}
            placeholder="All warehouses"
            style={inputStyle}
          />
        </label>
        <div style={{ display: 'flex', alignItems: 'flex-end' }}>
          <button onClick={handleApply} style={primaryButtonStyle}>Apply</button>
          {warehouseId && (
            <button onClick={() => { setWarehouseId(''); load(''); }} style={secondaryButtonStyle}>Clear</button>
          )}
        </div>
      </div>

      <AlertBanner message={error} type="error" />

      {loading ? <LoadingSpinner /> : data && (
        <>
          {/* Dispatched vs Consumed Chart */}
          {data.utilization?.length > 0 ? (
            <div style={chartBoxStyle}>
              <h4 style={chartTitleStyle}>Dispatched vs Consumed by Resource Type</h4>
              <div style={{ height: 260 }}>
                <Bar data={barData} options={barOptions} />
              </div>
            </div>
          ) : (
            <div style={{ ...chartBoxStyle, textAlign: 'center', color: '#64748b', padding: 32 }}>
              No dispatched allocation data for the selected warehouse.
            </div>
          )}

          {/* Surplus/Waste Table */}
          <div style={{ marginTop: 24 }}>
            <h4 style={chartTitleStyle}>Surplus &amp; Waste Summary</h4>
            <div style={{ overflowX: 'auto' }}>
              <table style={tableStyle}>
                <thead>
                  <tr style={theadRowStyle}>
                    {['Resource Type', 'Dispatched', 'Consumed', 'Surplus'].map(h => (
                      <th key={h} style={thStyle}>{h}</th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {!data.utilization?.length ? (
                    <tr><td colSpan={4} style={emptyStyle}>No utilization data to display.</td></tr>
                  ) : data.utilization.map(row => (
                    <tr key={row.resourceType} style={trStyle}>
                      <td style={{ ...tdStyle, fontWeight: 600 }}>{row.resourceType}</td>
                      <td style={tdStyle}>{row.dispatched}</td>
                      <td style={tdStyle}>{row.consumed}</td>
                      <td style={tdStyle}>
                        <span style={surplusBadge(row.surplus)}>{row.surplus}</span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {/* Low-Stock Alerts */}
          <div style={{ marginTop: 24 }}>
            <h4 style={chartTitleStyle}>
              Low-Stock Alerts
              {data.lowStockAlerts?.length > 0 && (
                <span style={alertCountBadge}>{data.lowStockAlerts.length} items</span>
              )}
            </h4>
            {!data.lowStockAlerts?.length ? (
              <div style={noAlertsBox}>✓ All resources are above threshold levels.</div>
            ) : (
              <div style={{ overflowX: 'auto' }}>
                <table style={tableStyle}>
                  <thead>
                    <tr style={theadRowStyle}>
                      {['Resource', 'Type', 'Qty', 'Threshold', 'Warehouse'].map(h => (
                        <th key={h} style={thStyle}>{h}</th>
                      ))}
                    </tr>
                  </thead>
                  <tbody>
                    {data.lowStockAlerts.map(item => (
                      <tr key={item.resourceId} style={trStyle}>
                        <td style={tdStyle}>#{item.resourceId}</td>
                        <td style={{ ...tdStyle, fontWeight: 600 }}>{item.resourceType}</td>
                        <td style={tdStyle}><span style={lowQtyBadge}>{item.quantity}</span></td>
                        <td style={tdStyle}>{item.thresholdLevel}</td>
                        <td style={tdStyle}>{item.warehouseName || `#${item.warehouseId}`}</td>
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
      <div style={{ marginTop: 6, fontSize: 26, fontWeight: 700, color: '#0f172a' }}>{value ?? '—'}</div>
    </div>
  );
}

const panelStyle       = { background: '#ffffff', borderRadius: 24, padding: 24, boxShadow: '0 16px 40px rgba(15,23,42,0.08)' };
const eyebrowStyle     = { fontSize: 12, letterSpacing: '0.14em', textTransform: 'uppercase', color: '#1d4ed8' };
const summaryGridStyle = { display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(140px,1fr))', gap: 12, marginBottom: 20 };
const summaryCardStyle = (tone) => ({
  background: tone === 'danger' ? '#fff1f2' : tone === 'warn' ? '#fffbeb' : tone === 'info' ? '#eff6ff' : '#f8fafc',
  borderRadius: 18, padding: '14px 16px'
});
const filterRowStyle   = { display: 'flex', gap: 14, flexWrap: 'wrap', alignItems: 'flex-end', marginBottom: 18 };
const fieldStyle       = { display: 'block' };
const labelStyle       = { display: 'block', marginBottom: 6, fontWeight: 600, color: '#0f172a', fontSize: 13 };
const inputStyle       = { border: '1px solid #cbd5e1', borderRadius: 14, padding: '10px 14px', fontSize: 14, fontFamily: 'inherit', width: 200 };
const primaryButtonStyle   = { border: 0, borderRadius: 14, padding: '10px 18px', background: '#1d4ed8', color: '#f8fafc', fontWeight: 700, cursor: 'pointer' };
const secondaryButtonStyle = { border: '1px solid #cbd5e1', borderRadius: 14, padding: '10px 14px', background: '#ffffff', color: '#0f172a', fontWeight: 600, cursor: 'pointer', marginLeft: 8 };
const chartBoxStyle    = { background: '#f8fafc', borderRadius: 18, padding: 18 };
const chartTitleStyle  = { margin: '0 0 12px', fontSize: 15, fontWeight: 700, color: '#0f172a' };
const tableStyle       = { width: '100%', borderCollapse: 'collapse' };
const theadRowStyle    = { textAlign: 'left', borderBottom: '1px solid #e2e8f0' };
const thStyle          = { padding: '10px 12px', fontSize: 12, color: '#475569', textTransform: 'uppercase', letterSpacing: '0.06em' };
const tdStyle          = { padding: '12px 12px', verticalAlign: 'top', color: '#0f172a' };
const trStyle          = { borderBottom: '1px solid #f1f5f9' };
const emptyStyle       = { padding: '16px 12px', color: '#64748b' };
const surplusBadge = (n) => ({
  display: 'inline-block', borderRadius: 8, padding: '2px 8px', fontSize: 13, fontWeight: 700,
  background: n > 0 ? '#fef3c7' : '#dcfce7',
  color:      n > 0 ? '#b45309' : '#166534'
});
const alertCountBadge = { marginLeft: 10, background: '#fee2e2', color: '#b91c1c', borderRadius: 999, padding: '2px 10px', fontSize: 12, fontWeight: 700 };
const noAlertsBox     = { background: '#f0fdf4', color: '#166534', borderRadius: 14, padding: '14px 18px', fontWeight: 600 };
const lowQtyBadge     = { display: 'inline-block', background: '#fee2e2', color: '#b91c1c', borderRadius: 8, padding: '2px 8px', fontWeight: 700 };

export default ResourceUtilizationReport;
