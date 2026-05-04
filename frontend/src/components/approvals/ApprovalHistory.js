import React, { useEffect, useMemo, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { getHistory } from '../../services/approvalService';
import { getErrorMessage } from '../../utils/apiErrors';
import { formatApprovalType, formatDateTime, getApprovalContext } from '../../utils/approvalFormatters';

const STATUS_OPTIONS = ['', 'PENDING', 'APPROVED', 'REJECTED'];
const REQUEST_TYPE_OPTIONS = ['', 'RESOURCE_DISPATCH', 'TEAM_DEPLOYMENT', 'FINANCIAL'];

function ApprovalHistory() {
  const [filters, setFilters] = useState(defaultFilters());
  const [requests, setRequests] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadHistory = async () => {
    setLoading(true);
    setError('');

    try {
      const params = {};
      if (filters.status) {
        params.status = filters.status;
      }
      if (filters.requestType) {
        params.requestType = filters.requestType;
      }
      if (filters.fromDate) {
        params.from = `${filters.fromDate}T00:00:00`;
      }
      if (filters.toDate) {
        params.to = `${filters.toDate}T23:59:59`;
      }

      const response = await getHistory(params);
      setRequests(Array.isArray(response.data) ? response.data : []);
    } catch (requestError) {
      setError(getErrorMessage(requestError, 'Unable to load approval history.'));
      setRequests([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadHistory();
  }, []);

  const sortedRequests = useMemo(() => {
    const items = [...requests];
    switch (filters.sort) {
      case 'oldest':
        return items.sort((left, right) => new Date(left.requestedAt) - new Date(right.requestedAt));
      case 'type':
        return items.sort((left, right) => formatApprovalType(left.requestType).localeCompare(formatApprovalType(right.requestType)));
      case 'status':
        return items.sort((left, right) => (left.status || '').localeCompare(right.status || ''));
      default:
        return items.sort((left, right) => new Date(right.requestedAt) - new Date(left.requestedAt));
    }
  }, [filters.sort, requests]);

  const handleFilterChange = (event) => {
    const { name, value } = event.target;
    setFilters((current) => ({ ...current, [name]: value }));
  };

  const handleApply = (event) => {
    event.preventDefault();
    loadHistory();
  };

  const handleReset = () => {
    const nextFilters = defaultFilters();
    setFilters(nextFilters);
    setTimeout(() => {
      loadHistory();
    }, 0);
  };

  return (
    <section style={panelStyle}>
      <div style={{ marginBottom: 20 }}>
        <div style={eyebrowStyle}>UC-24</div>
        <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Approval history</h3>
        <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
          Review immutable approval records, filter the timeline, and inspect prior operational or financial decisions.
        </p>
      </div>

      <form onSubmit={handleApply} style={filterGridStyle}>
        <label style={fieldStyle}>
          <span style={labelStyle}>Status</span>
          <select name="status" value={filters.status} onChange={handleFilterChange} style={inputStyle}>
            <option value="">All statuses</option>
            {STATUS_OPTIONS.filter(Boolean).map((option) => (
              <option key={option} value={option}>{option}</option>
            ))}
          </select>
        </label>

        <label style={fieldStyle}>
          <span style={labelStyle}>Request type</span>
          <select name="requestType" value={filters.requestType} onChange={handleFilterChange} style={inputStyle}>
            <option value="">All request types</option>
            {REQUEST_TYPE_OPTIONS.filter(Boolean).map((option) => (
              <option key={option} value={option}>{formatApprovalType(option)}</option>
            ))}
          </select>
        </label>

        <label style={fieldStyle}>
          <span style={labelStyle}>From</span>
          <input type="date" name="fromDate" value={filters.fromDate} onChange={handleFilterChange} style={inputStyle} />
        </label>

        <label style={fieldStyle}>
          <span style={labelStyle}>To</span>
          <input type="date" name="toDate" value={filters.toDate} onChange={handleFilterChange} style={inputStyle} />
        </label>

        <label style={fieldStyle}>
          <span style={labelStyle}>Sort</span>
          <select name="sort" value={filters.sort} onChange={handleFilterChange} style={inputStyle}>
            <option value="recent">Most recent</option>
            <option value="oldest">Oldest first</option>
            <option value="type">Type</option>
            <option value="status">Status</option>
          </select>
        </label>

        <div style={buttonRowStyle}>
          <button type="submit" style={primaryButtonStyle}>Apply</button>
          <button type="button" onClick={handleReset} style={secondaryButtonStyle}>Reset</button>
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
                {['Request', 'Type', 'Context', 'Requester', 'Reviewer', 'Status', 'Requested', 'Remarks'].map((heading) => (
                  <th key={heading} style={headerCellStyle}>{heading}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {sortedRequests.length === 0 ? (
                <tr>
                  <td colSpan={8} style={{ padding: '18px 10px', color: '#64748b' }}>
                    No approval records matched the current filters.
                  </td>
                </tr>
              ) : (
                sortedRequests.map((request) => {
                  const context = getApprovalContext(request);
                  return (
                    <tr key={request.requestId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                      <td style={cellStyle}>#{request.requestId}</td>
                      <td style={cellStyle}>{formatApprovalType(request.requestType)}</td>
                      <td style={cellStyle}>
                        <div style={{ fontWeight: 700, color: '#0f172a' }}>{context.title}</div>
                        <div style={{ marginTop: 4, color: '#64748b' }}>{context.subtitle || 'No additional context'}</div>
                      </td>
                      <td style={cellStyle}>{request.requesterName || `User #${request.requestedBy}`}</td>
                      <td style={cellStyle}>{request.reviewerName || (request.reviewedBy ? `User #${request.reviewedBy}` : 'Pending')}</td>
                      <td style={cellStyle}>
                        <span style={badgeStyle(request.status)}>{request.status}</span>
                      </td>
                      <td style={cellStyle}>{formatDateTime(request.requestedAt)}</td>
                      <td style={cellStyle}>{request.remarks || '—'}</td>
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

function defaultFilters() {
  const now = new Date();
  const from = new Date(now);
  from.setDate(now.getDate() - 30);
  return {
    status: '',
    requestType: '',
    fromDate: toDateInput(from),
    toDate: toDateInput(now),
    sort: 'recent'
  };
}

function toDateInput(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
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

const filterGridStyle = {
  display: 'grid',
  gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
  gap: 14,
  alignItems: 'end',
  marginBottom: 18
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

const badgeStyle = (status) => ({
  display: 'inline-flex',
  alignItems: 'center',
  borderRadius: 999,
  padding: '6px 10px',
  fontSize: 12,
  fontWeight: 700,
  background: status === 'APPROVED' ? '#dcfce7' : status === 'REJECTED' ? '#fee2e2' : '#fef3c7',
  color: status === 'APPROVED' ? '#166534' : status === 'REJECTED' ? '#b91c1c' : '#b45309'
});

export default ApprovalHistory;
