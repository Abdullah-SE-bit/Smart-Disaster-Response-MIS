import React, { useEffect, useState } from 'react';
import AlertBanner from '../common/AlertBanner';
import LoadingSpinner from '../common/LoadingSpinner';
import { getAuditLogs } from '../../services/auditService';
import { getErrorMessage } from '../../utils/apiErrors';

const ACTION_OPTIONS = [
  '',
  'LOGIN_SUCCESS',
  'LOGIN_FAILURE',
  'LOGIN_BLOCKED_INACTIVE',
  'LOGOUT',
  'ACCESS_DENIED',
  'TOKEN_REJECTED',
  'CREATE_USER',
  'DEACTIVATE_USER',
  'SUBMIT_REPORT',
  'UPDATE_STATUS'
];

function AuditLogViewer() {
  const [logs, setLogs] = useState([]);
  const [action, setAction] = useState('');
  const [page, setPage] = useState(0);
  const [pageInfo, setPageInfo] = useState({ totalPages: 0, totalElements: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let ignore = false;

    const loadLogs = async () => {
      setLoading(true);
      setError('');

      try {
        const response = await getAuditLogs({
          page,
          size: 12,
          ...(action ? { action } : {})
        });

        if (!ignore) {
          setLogs(response.data.content || []);
          setPageInfo({
            totalPages: response.data.totalPages || 0,
            totalElements: response.data.totalElements || 0
          });
        }
      } catch (requestError) {
        if (!ignore) {
          setError(getErrorMessage(requestError, 'Failed to load audit logs.'));
        }
      } finally {
        if (!ignore) {
          setLoading(false);
        }
      }
    };

    loadLogs();
    return () => {
      ignore = true;
    };
  }, [action, page]);

  return (
    <section
      style={{
        background: '#ffffff',
        borderRadius: 24,
        padding: 24,
        boxShadow: '0 16px 40px rgba(15, 23, 42, 0.08)'
      }}
    >
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'flex-start',
          gap: 16,
          marginBottom: 20,
          flexWrap: 'wrap'
        }}
      >
        <div>
          <div style={{ fontSize: 12, letterSpacing: '0.14em', textTransform: 'uppercase', color: '#1d4ed8' }}>
            Audit Trail
          </div>
          <h3 style={{ margin: '10px 0 8px', fontSize: 28, color: '#0f172a' }}>Security events</h3>
          <p style={{ margin: 0, color: '#475569', lineHeight: 1.6 }}>
            Review login outcomes, token rejections, denied access attempts, account administration, and incident workflow activity.
          </p>
        </div>

        <label style={{ minWidth: 220 }}>
          <span style={{ display: 'block', marginBottom: 6, fontWeight: 600, color: '#0f172a' }}>Action filter</span>
          <select value={action} onChange={(event) => { setAction(event.target.value); setPage(0); }} style={inputStyle}>
            <option value="">All security events</option>
            {ACTION_OPTIONS.filter(Boolean).map((option) => (
              <option key={option} value={option}>
                {option.replaceAll('_', ' ')}
              </option>
            ))}
          </select>
        </label>
      </div>

      <AlertBanner message={error} type="error" />

      {loading ? (
        <LoadingSpinner />
      ) : (
        <>
          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse' }}>
              <thead>
                <tr style={{ textAlign: 'left', borderBottom: '1px solid #e2e8f0' }}>
                  {['Timestamp', 'Action', 'User ID', 'Resource', 'Record ID'].map((heading) => (
                    <th key={heading} style={{ padding: '12px 10px', color: '#475569', fontSize: 13 }}>
                      {heading}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {logs.length === 0 ? (
                  <tr>
                    <td colSpan={5} style={{ padding: '18px 10px', color: '#64748b' }}>
                      No audit events matched the current filter.
                    </td>
                  </tr>
                ) : (
                  logs.map((log) => (
                    <tr key={log.logId} style={{ borderBottom: '1px solid #f1f5f9' }}>
                      <td style={cellStyle}>{formatDate(log.timestamp)}</td>
                      <td style={cellStyle}>{log.action}</td>
                      <td style={cellStyle}>{log.userId ?? 'System'}</td>
                      <td style={cellStyle}>{log.tableAffected || 'N/A'}</td>
                      <td style={cellStyle}>{log.recordId ?? 'N/A'}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          <div
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              marginTop: 18,
              gap: 12,
              flexWrap: 'wrap'
            }}
          >
            <div style={{ color: '#475569' }}>
              {pageInfo.totalElements} total event{pageInfo.totalElements === 1 ? '' : 's'}
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              <button
                type="button"
                onClick={() => setPage((current) => Math.max(current - 1, 0))}
                disabled={page === 0}
                style={secondaryButtonStyle}
              >
                Previous
              </button>
              <div style={{ minWidth: 92, textAlign: 'center', color: '#0f172a', fontWeight: 600 }}>
                Page {page + 1} / {Math.max(pageInfo.totalPages, 1)}
              </div>
              <button
                type="button"
                onClick={() => setPage((current) => current + 1)}
                disabled={page + 1 >= pageInfo.totalPages}
                style={secondaryButtonStyle}
              >
                Next
              </button>
            </div>
          </div>
        </>
      )}
    </section>
  );
}

const inputStyle = {
  width: '100%',
  border: '1px solid #cbd5e1',
  borderRadius: 14,
  padding: '12px 14px',
  fontSize: 15
};

const secondaryButtonStyle = {
  border: '1px solid #cbd5e1',
  borderRadius: 14,
  padding: '10px 14px',
  background: '#ffffff',
  color: '#0f172a',
  fontWeight: 600,
  cursor: 'pointer'
};

const cellStyle = {
  padding: '14px 10px',
  verticalAlign: 'top',
  color: '#0f172a'
};

function formatDate(value) {
  if (!value) {
    return 'N/A';
  }

  return new Date(value).toLocaleString();
}

export default AuditLogViewer;
