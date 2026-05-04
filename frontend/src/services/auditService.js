import api from './api';

/** UC-28 */
export const getAuditLogs = (params) => api.get('/audit', { params });
export const exportAuditLogs = (params) => api.get('/audit/export', { params, responseType: 'blob' });
