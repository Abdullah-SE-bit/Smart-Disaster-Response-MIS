import api from './api';

export const getHospitals = (params) => api.get('/hospitals', { params });
export const getAdmissions = (params) => api.get('/hospitals/admissions', { params });
export const admitPatient = (data) => api.post('/hospitals/admit', data);
export const dischargePatient = (admissionId) => api.put(`/hospitals/discharge/${admissionId}`);
