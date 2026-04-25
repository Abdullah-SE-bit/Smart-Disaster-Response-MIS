import api from './api';

/** UC-25, UC-26, UC-27 */
export const getStatistics        = (params) => api.get('/reports/statistics', { params });
export const getResourceReport    = (params) => api.get('/resources/report',   { params });
export const getResponseAnalytics = (params) => api.get('/analytics/response-time', { params });
