import React, { useEffect, useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { getInventory, restock } from '../../services/resourceService';
import { getErrorMessage } from '../../utils/apiErrors';

function RestockForm({ refreshToken = 0, onChanged }) {
  const [inventory, setInventory] = useState([]);
  const [resourceId, setResourceId] = useState('');
  const [quantity, setQuantity] = useState('1');
  const [totalCost, setTotalCost] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadInventory = async () => {
    setLoading(true);
    setError('');

    try {
      const response = await getInventory();
      const rows = Array.isArray(response.data) ? response.data : [];
      const sortedRows = [...rows].sort((left, right) => {
        const leftLowStock = left.lowStock || left.isLowStock ? 0 : 1;
        const rightLowStock = right.lowStock || right.isLowStock ? 0 : 1;
        if (leftLowStock !== rightLowStock) {
          return leftLowStock - rightLowStock;
        }
        return left.warehouseName.localeCompare(right.warehouseName) || left.resourceType.localeCompare(right.resourceType);
      });

      setInventory(sortedRows);
      setResourceId((current) => current || (sortedRows[0] ? String(sortedRows[0].resourceId) : ''));
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load inventory for restocking.'));
      setInventory([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadInventory();
  }, [refreshToken]);

  const selectedResource = useMemo(() => (
    inventory.find((item) => String(item.resourceId) === String(resourceId)) || null
  ), [inventory, resourceId]);

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!resourceId) {
      setError('Select a resource to restock.');
      return;
    }

    setSaving(true);
    setError('');
    setSuccess('');

    try {
      const response = await restock(Number(resourceId), {
        quantity: Number(quantity),
        totalCost: Number(totalCost)
      });
      setSuccess(`Resource #${response.data.resourceId} restocked. New quantity: ${response.data.quantity}.`);
      setQuantity('1');
      setTotalCost('');
      await loadInventory();
      onChanged?.();
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to restock the selected resource.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 18 }}>
        <div style={eyebrowStyle}>UC-14</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Restock resources</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Increase warehouse stock and record the procurement transaction for the replenishment.
        </p>
      </div>

      <AlertBanner message={error} type="error" />
      <AlertBanner message={success} type="success" />

      {loading ? (
        <LoadingSpinner />
      ) : (
        <form onSubmit={handleSubmit}>
          <div style={formGridStyle}>
            <label style={fieldStyle}>
              <span style={labelStyle}>Resource</span>
              <select value={resourceId} onChange={(event) => setResourceId(event.target.value)} required style={inputStyle}>
                <option value="">Select a resource</option>
                {inventory.map((item) => (
                  <option key={item.resourceId} value={item.resourceId}>
                    {item.warehouseName} - {item.resourceType} (Qty {item.quantity})
                  </option>
                ))}
              </select>
            </label>

            <label style={fieldStyle}>
              <span style={labelStyle}>Restock quantity</span>
              <input
                type="number"
                min="1"
                value={quantity}
                onChange={(event) => setQuantity(event.target.value)}
                required
                style={inputStyle}
              />
            </label>

            <label style={fieldStyle}>
              <span style={labelStyle}>Procurement cost (PKR)</span>
              <input
                type="number"
                min="0.01"
                step="0.01"
                value={totalCost}
                onChange={(event) => setTotalCost(event.target.value)}
                required
                style={inputStyle}
              />
            </label>
          </div>

          <div style={summaryPanelStyle}>
            <SummaryItem label="Warehouse" value={selectedResource?.warehouseName || 'N/A'} />
            <SummaryItem label="Current stock" value={selectedResource?.quantity ?? 'N/A'} />
            <SummaryItem label="Threshold" value={selectedResource?.thresholdLevel ?? 'N/A'} />
            <SummaryItem label="Status" value={selectedResource ? ((selectedResource.lowStock || selectedResource.isLowStock) ? 'Low stock' : 'Healthy') : 'N/A'} />
          </div>

          <div style={{ marginTop: 18 }}>
            <button
              type="submit"
              disabled={saving || !resourceId}
              style={{
                ...primaryButtonStyle,
                opacity: saving || !resourceId ? 0.7 : 1,
                cursor: saving || !resourceId ? 'not-allowed' : 'pointer'
              }}
            >
              {saving ? 'Restocking...' : 'Confirm restock'}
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

const formGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))',
  gap: 14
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

const summaryPanelStyle = {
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

const primaryButtonStyle = {
  border: 0,
  borderRadius: 14,
  padding: '12px 16px',
  background: '#1d4ed8',
  color: '#f8fafc',
  fontWeight: 700
};

export default RestockForm;
