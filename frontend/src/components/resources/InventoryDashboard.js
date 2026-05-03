import React, { useEffect, useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { getInventory } from '../../services/resourceService';
import { getErrorMessage } from '../../utils/apiErrors';

const RESOURCE_TYPE_OPTIONS = ['', 'FOOD', 'WATER', 'MEDICINE', 'SHELTER'];

function InventoryDashboard({ refreshToken = 0 }) {
  const [allInventory, setAllInventory] = useState([]);
  const [inventory, setInventory] = useState([]);
  const [filters, setFilters] = useState({ warehouseId: '', resourceType: '' });
  const [appliedFilters, setAppliedFilters] = useState({ warehouseId: '', resourceType: '' });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reloadNonce, setReloadNonce] = useState(0);

  useEffect(() => {
    let ignore = false;

    const loadInventoryOptions = async () => {
      try {
        const response = await getInventory();
        if (!ignore) {
          setAllInventory(Array.isArray(response.data) ? response.data : []);
        }
      } catch (requestError) {
        if (!ignore) {
          setError(getErrorMessage(requestError, 'Unable to load inventory data.'));
          setAllInventory([]);
        }
      }
    };

    loadInventoryOptions();
    return () => {
      ignore = true;
    };
  }, [refreshToken, reloadNonce]);

  useEffect(() => {
    let ignore = false;

    const loadInventoryRows = async () => {
      setLoading(true);
      setError('');

      try {
        const params = {};
        if (appliedFilters.warehouseId) {
          params.warehouseId = Number(appliedFilters.warehouseId);
        }
        if (appliedFilters.resourceType) {
          params.resourceType = appliedFilters.resourceType;
        }

        const response = await getInventory(params);
        if (!ignore) {
          setInventory(Array.isArray(response.data) ? response.data : []);
        }
      } catch (requestError) {
        if (!ignore) {
          setError(getErrorMessage(requestError, 'Unable to load inventory data.'));
          setInventory([]);
        }
      } finally {
        if (!ignore) {
          setLoading(false);
        }
      }
    };

    loadInventoryRows();
    return () => {
      ignore = true;
    };
  }, [appliedFilters, refreshToken, reloadNonce]);

  const warehouseOptions = useMemo(() => {
    const seen = new Map();
    allInventory.forEach((item) => {
      if (item.warehouseId && item.warehouseName && !seen.has(item.warehouseId)) {
        seen.set(item.warehouseId, item.warehouseName);
      }
    });

    return Array.from(seen.entries())
      .map(([warehouseId, warehouseName]) => ({ warehouseId, warehouseName }))
      .sort((left, right) => left.warehouseName.localeCompare(right.warehouseName));
  }, [allInventory]);

  const metrics = useMemo(() => ({
    visible: inventory.length,
    lowStock: inventory.filter((item) => item.lowStock || item.isLowStock).length,
    warehouses: new Set(inventory.map((item) => item.warehouseId)).size,
    units: inventory.reduce((sum, item) => sum + (item.quantity || 0), 0)
  }), [inventory]);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setFilters((current) => ({ ...current, [name]: value }));
  };

  const handleApply = (event) => {
    event.preventDefault();
    setAppliedFilters(filters);
  };

  const handleReset = () => {
    const emptyFilters = { warehouseId: '', resourceType: '' };
    setFilters(emptyFilters);
    setAppliedFilters(emptyFilters);
  };

  return (
    <section style={panelStyle}>
      <div style={headerRowStyle}>
        <div>
          <div style={eyebrowStyle}>UC-10</div>
          <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Warehouse inventory</h3>
          <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
            Review current warehouse stock and isolate items that are at or below their threshold.
          </p>
        </div>

        <div style={summaryGridStyle}>
          <MetricCard label="Visible items" value={metrics.visible} />
          <MetricCard label="Low stock" value={metrics.lowStock} tone={metrics.lowStock ? 'danger' : 'default'} />
          <MetricCard label="Warehouses" value={metrics.warehouses} />
          <MetricCard label="Units" value={metrics.units} />
        </div>
      </div>

      <form onSubmit={handleApply} style={filterBarStyle}>
        <label style={fieldStyle}>
          <span style={labelStyle}>Warehouse</span>
          <select name="warehouseId" value={filters.warehouseId} onChange={handleChange} style={inputStyle}>
            <option value="">All warehouses</option>
            {warehouseOptions.map((warehouse) => (
              <option key={warehouse.warehouseId} value={warehouse.warehouseId}>
                {warehouse.warehouseName}
              </option>
            ))}
          </select>
        </label>

        <label style={fieldStyle}>
          <span style={labelStyle}>Resource type</span>
          <select name="resourceType" value={filters.resourceType} onChange={handleChange} style={inputStyle}>
            {RESOURCE_TYPE_OPTIONS.map((option) => (
              <option key={option || 'all'} value={option}>
                {option || 'All resource types'}
              </option>
            ))}
          </select>
        </label>

        <div style={buttonRowStyle}>
          <button type="submit" style={primaryButtonStyle}>Apply filters</button>
          <button type="button" onClick={handleReset} style={secondaryButtonStyle}>Reset</button>
          <button type="button" onClick={() => setReloadNonce((current) => current + 1)} style={secondaryButtonStyle}>
            Refresh
          </button>
        </div>
      </form>

      <AlertBanner message={error} type="error" />

      {loading ? (
        <LoadingSpinner />
      ) : (
        <div style={{ overflowX: 'auto' }}>
          <table style={{ width: '100%', borderCollapse: 'collapse' }}>
            <thead>
              <tr style={{ textAlign: 'left', borderBottom: '1px solid #e2e8f0' }}>
                {['Warehouse', 'Resource', 'Quantity', 'Threshold', 'Status'].map((heading) => (
                  <th key={heading} style={headerCellStyle}>{heading}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {inventory.length === 0 ? (
                <tr>
                  <td colSpan={5} style={{ padding: '18px 10px', color: '#64748b' }}>
                    No inventory items matched the current filters.
                  </td>
                </tr>
              ) : (
                inventory.map((item) => {
                  const isLowStock = item.lowStock || item.isLowStock;
                  return (
                    <tr
                      key={item.resourceId}
                      style={{
                        borderBottom: '1px solid #f1f5f9',
                        background: isLowStock ? '#fff1f2' : '#ffffff'
                      }}
                    >
                      <td style={cellStyle}>{item.warehouseName}</td>
                      <td style={cellStyle}>
                        <div style={{ fontWeight: 700, color: '#0f172a' }}>{item.resourceType}</div>
                        <div style={{ color: '#64748b', fontSize: 13 }}>Resource #{item.resourceId}</div>
                      </td>
                      <td style={cellStyle}>{item.quantity}</td>
                      <td style={cellStyle}>{item.thresholdLevel}</td>
                      <td style={cellStyle}>
                        <span style={badgeStyle(isLowStock ? 'danger' : 'default')}>
                          {isLowStock ? 'Low stock' : 'Healthy'}
                        </span>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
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
  flex: '1 1 420px',
  maxWidth: 520,
  width: '100%'
};

const eyebrowStyle = {
  fontSize: 12,
  letterSpacing: '0.14em',
  textTransform: 'uppercase',
  color: '#1d4ed8'
};

const filterBarStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))',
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
  fontSize: 15,
  fontFamily: 'inherit'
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

const metricCardStyle = (tone) => ({
  background: tone === 'danger' ? '#fff1f2' : '#f8fafc',
  borderRadius: 18,
  padding: '14px 16px'
});

const badgeStyle = (tone) => ({
  display: 'inline-flex',
  alignItems: 'center',
  borderRadius: 999,
  padding: '6px 10px',
  fontSize: 12,
  fontWeight: 700,
  background: tone === 'danger' ? '#fee2e2' : '#dcfce7',
  color: tone === 'danger' ? '#b91c1c' : '#166534'
});

export default InventoryDashboard;
