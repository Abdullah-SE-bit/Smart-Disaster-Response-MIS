import api from './api';

/** UC-15, UC-16, UC-17 */
export const getHospitals     = (params)      => api.get('/hospitals', { params });
export const admitPatient     = (data)        => api.post('/hospitals/admit', data);
export const dischargePatient = (admissionId) => api.put(`/hospitals/discharge/${admissionId}`);
