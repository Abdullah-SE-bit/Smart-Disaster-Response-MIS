import api from './api';

/** UC-29 */
export const getBenchmark = () => api.get('/performance/benchmark');
