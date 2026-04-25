import api from './api';

/** UC-28 */
export const getAuditLogs = (params) => api.get('/audit', { params });
