import React, { useEffect, useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { getReports } from '../../services/emergencyService';
import { getInventory, requestAllocation } from '../../services/resourceService';
import { getErrorMessage } from '../../utils/apiErrors';

function RequestAllocationForm({ selectedReport }) {
  const [reports, setReports] = useState([]);
  const [inventory, setInventory] = useState([]);
  const [form, setForm] = useState({
    reportId: '',
    warehouseId: '',
    resourceType: '',
    quantity: '1'
  });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    let ignore = false;

    const loadData = async () => {
      setLoading(true);
      setError('');

      try {
        const [reportsResponse, inventoryResponse] = await Promise.all([
          getReports({ status: 'ACTIVE' }),
          getInventory()
        ]);

        if (!ignore) {
          const activeReports = Array.isArray(reportsResponse.data) ? reportsResponse.data : [];
          const inventoryRows = Array.isArray(inventoryResponse.data) ? inventoryResponse.data : [];

          setReports(activeReports);
          setInventory(inventoryRows);
          setForm((current) => ({
            ...current,
            reportId: resolveReportId(current.reportId, selectedReport, activeReports)
          }));
        }
      } catch (requestError) {
        if (!ignore) {
          setError(getErrorMessage(requestError, 'Unable to load allocation options.'));
          setReports([]);
          setInventory([]);
        }
      } finally {
        if (!ignore) {
          setLoading(false);
        }
      }
    };

    loadData();
    return () => {
      ignore = true;
    };
  }, [selectedReport]);

  useEffect(() => {
    if (!selectedReport?.reportId) {
      return;
    }

    setForm((current) => ({
      ...current,
      reportId: String(selectedReport.reportId)
    }));
  }, [selectedReport]);

  const warehouseOptions = useMemo(() => {
    const unique = new Map();
    inventory.forEach((item) => {
      if (!unique.has(item.warehouseId)) {
        unique.set(item.warehouseId, item.warehouseName);
      }
    });

    return Array.from(unique.entries())
      .map(([warehouseId, warehouseName]) => ({ warehouseId: String(warehouseId), warehouseName }))
      .sort((left, right) => left.warehouseName.localeCompare(right.warehouseName));
  }, [inventory]);

  const resourceTypeOptions = useMemo(() => {
    const selectedWarehouseId = Number(form.warehouseId);
    const types = new Set(
      inventory
        .filter((item) => !selectedWarehouseId || item.warehouseId === selectedWarehouseId)
        .map((item) => item.resourceType)
    );

    return Array.from(types).sort();
  }, [inventory, form.warehouseId]);

  useEffect(() => {
    if (!form.resourceType || resourceTypeOptions.includes(form.resourceType)) {
      return;
    }

    setForm((current) => ({ ...current, resourceType: '' }));
  }, [form.resourceType, resourceTypeOptions]);

  const selectedResource = useMemo(() => {
    const selectedWarehouseId = Number(form.warehouseId);
    if (!selectedWarehouseId || !form.resourceType) {
      return null;
    }

    return inventory.find((item) => item.warehouseId === selectedWarehouseId && item.resourceType === form.resourceType) || null;
  }, [inventory, form.resourceType, form.warehouseId]);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError('');
    setSuccess('');

    if (!selectedResource) {
      setSaving(false);
      setError('Select a warehouse and resource type that has stock available.');
      return;
    }

    try {
      const response = await requestAllocation({
        resourceId: selectedResource.resourceId,
        reportId: Number(form.reportId),
        quantity: Number(form.quantity)
      });

      setSuccess(`Resource request submitted. Allocation #${response.data.allocationId} is pending warehouse approval.`);
      setForm((current) => ({ ...current, quantity: '1' }));
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to submit the resource allocation request.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 18 }}>
        <div style={eyebrowStyle}>UC-11</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Request resource allocation</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Link a stock request to an active incident and route it into the warehouse approval queue.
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
              <span style={labelStyle}>Active incident</span>
              <select name="reportId" value={form.reportId} onChange={handleChange} required style={inputStyle}>
                <option value="">Select an incident</option>
                {reports.map((report) => (
                  <option key={report.reportId} value={report.reportId}>
                    #{report.reportId} - {report.location} ({report.severityLevel})
                  </option>
                ))}
              </select>
            </label>

            <label style={fieldStyle}>
              <span style={labelStyle}>Warehouse</span>
              <select name="warehouseId" value={form.warehouseId} onChange={handleChange} required style={inputStyle}>
                <option value="">Select a warehouse</option>
                {warehouseOptions.map((warehouse) => (
                  <option key={warehouse.warehouseId} value={warehouse.warehouseId}>
                    {warehouse.warehouseName}
                  </option>
                ))}
              </select>
            </label>

            <label style={fieldStyle}>
              <span style={labelStyle}>Resource type</span>
              <select name="resourceType" value={form.resourceType} onChange={handleChange} required style={inputStyle}>
                <option value="">Select a resource type</option>
                {resourceTypeOptions.map((resourceType) => (
                  <option key={resourceType} value={resourceType}>
                    {resourceType}
                  </option>
                ))}
              </select>
            </label>

            <label style={fieldStyle}>
              <span style={labelStyle}>Quantity</span>
              <input
                type="number"
                min="1"
                name="quantity"
                value={form.quantity}
                onChange={handleChange}
                required
                style={inputStyle}
              />
            </label>
          </div>

          <div style={summaryPanelStyle}>
            <SummaryItem label="Selected resource" value={selectedResource ? `${selectedResource.resourceType} (#${selectedResource.resourceId})` : 'Choose a warehouse and resource type'} />
            <SummaryItem label="Available quantity" value={selectedResource ? selectedResource.quantity : 'N/A'} />
            <SummaryItem label="Threshold" value={selectedResource ? selectedResource.thresholdLevel : 'N/A'} />
            <SummaryItem label="Stock status" value={selectedResource ? ((selectedResource.lowStock || selectedResource.isLowStock) ? 'Low stock' : 'Healthy') : 'N/A'} />
          </div>

          <div style={{ marginTop: 18 }}>
            <button
              type="submit"
              disabled={saving || !form.reportId || !selectedResource}
              style={{
                ...primaryButtonStyle,
                opacity: saving || !form.reportId || !selectedResource ? 0.65 : 1,
                cursor: saving || !form.reportId || !selectedResource ? 'not-allowed' : 'pointer'
              }}
            >
              {saving ? 'Submitting...' : 'Submit request'}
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

function resolveReportId(currentReportId, selectedReport, reports) {
  if (selectedReport?.reportId) {
    return String(selectedReport.reportId);
  }
  if (currentReportId && reports.some((report) => String(report.reportId) === String(currentReportId))) {
    return currentReportId;
  }
  return reports[0] ? String(reports[0].reportId) : '';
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

export default RequestAllocationForm;
