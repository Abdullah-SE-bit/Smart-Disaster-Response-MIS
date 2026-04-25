import api from './api';

/** UC-18, UC-19, UC-20, UC-21 */
export const recordDonation      = (data)        => api.post('/finance/donations', data);
export const recordExpense       = (data)        => api.post('/finance/expenses',  data);
export const approveTransaction  = (id, data)    => api.put(`/finance/approvals/${id}/approve`, data);
export const getSummary          = (params)      => api.get('/finance/summary', { params });
