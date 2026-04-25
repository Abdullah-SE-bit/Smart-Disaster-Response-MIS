import api from './api';

/** UC-04, UC-05, UC-06 */
export const submitReport  = (data)              => api.post('/reports', data);
export const getReports    = (params)            => api.get('/reports', { params });
export const updateStatus  = (id, newStatus)     => api.patch(`/reports/${id}/status`, { newStatus });
