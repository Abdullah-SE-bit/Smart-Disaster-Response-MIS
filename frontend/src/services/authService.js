import api from './api';

/** UC-01, UC-02 */
export const login   = (data)  => api.post('/auth/login',  data);
export const logout  = ()      => api.post('/auth/logout');
