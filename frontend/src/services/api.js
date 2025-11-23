import axios from 'axios';
import toast from 'react-hot-toast';

// Add console logging for debugging connectivity
const DEBUG_MODE = true;
// Create axios instance with base configuration
const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Request interceptor to add auth token
api.interceptors.request.use(
  (config) => {
    if (DEBUG_MODE) console.log('API Request:', config.method?.toUpperCase(), config.url);
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    if (DEBUG_MODE) console.error('API Request Error:', error);
    return Promise.reject(error);
  }
);

// Response interceptor to handle errors
api.interceptors.response.use(
  (response) => {
    if (DEBUG_MODE) console.log('API Response:', response.status, response.config.url);
    return response;
  },
  (error) => {
    if (DEBUG_MODE) {
      console.error('API Error:', {
        status: error.response?.status,
        url: error.config?.url,
        message: error.message,
        data: error.response?.data
      });
    }
    if (error.response?.status === 401) {
      localStorage.removeItem('token');
      window.location.href = '/login';
    } else if (error.response?.status === 403) {
      // Don't show toast or redirect for VAPT reports API calls
      if (!error.config?.url?.includes('/vapt-reports')) {
        toast.error('Access denied. You do not have permission to access this resource.');
        // Only redirect to dashboard if not already on a main page or VAPT reports page
        if (!['/dashboard'].includes(window.location.pathname) && !window.location.pathname.startsWith('/vapt-reports')) {
          window.location.href = '/dashboard';
        }
      }
    }
    return Promise.reject(error);
  }
);

// Auth API
export const authAPI = {
  login: (credentials) => api.post('/auth/login', credentials),
  register: (userData) => api.post('/auth/register', userData),
  validateToken: () => api.get('/auth/validate'),
};

// Users API
export const usersAPI = {
  getAll: () => api.get('/users'),
  register: (userData) => api.post('/users/register', userData),
  update: (id, userData) => api.put(`/users/${id}`, userData),
  delete: (id) => api.delete(`/users/${id}`),
};

// Dashboard API
export const dashboardAPI = {
  getStats: () => api.get('/dashboard/stats'),
  getDefectsByApplication: () => api.get('/dashboard/defects-by-application'),
  getMonthlyTrends: () => api.get('/dashboard/monthly-trends'),
  getClientsWithMostDefects: () => api.get('/dashboard/clients-most-defects'),
};

// Clients API
export const clientsAPI = {
  getAll: () => api.get('/clients'),
  getPaged: (page = 0, size = 10) => api.get(`/clients/paged?page=${page}&size=${size}`),
  getById: (id) => api.get(`/clients/${id}`),
  create: (client) => api.post('/clients', client),
  bulkCreate: (clients) => api.post('/clients/bulk', clients),
  update: (id, client) => api.put(`/clients/${id}`, client),
  delete: (id) => api.delete(`/clients/${id}`),
  search: (query) => api.get(`/clients/search?query=${query}`),
  getStats: (id) => api.get(`/clients/${id}/stats`),
  getAssigned: () => api.get('/clients/assigned'),
};

// Applications API
export const applicationsAPI = {
  getAll: () => api.get('/applications'),
  getPaged: (page = 0, size = 10) => api.get(`/applications/paged?page=${page}&size=${size}`),
  getById: (id) => api.get(`/applications/${id}`),
  getByClient: (clientId) => api.get(`/applications/client/${clientId}`),
  create: (application) => api.post('/applications', application),
  bulkCreate: (applications) => api.post('/applications/bulk', applications),
  update: (id, application) => api.put(`/applications/${id}`, application),
  delete: (id) => api.delete(`/applications/${id}`),
  searchByClient: (clientId, search) => api.get(`/applications/client/${clientId}/search?search=${search}`),
  getAssigned: () => api.get('/applications/assigned'),
};

// Test Plans API
export const testPlansAPI = {
  getAll: () => api.get('/test-plans'),
  getPaged: (page = 0, size = 10) => api.get(`/test-plans/paged?page=${page}&size=${size}`),
  getById: (id) => api.get(`/test-plans/${id}`),
  getByTestCaseId: (testCaseId) => api.get(`/test-plans/test-case/${testCaseId}`),
  create: (testPlan) => api.post('/test-plans', testPlan),
  update: (id, testPlan) => api.put(`/test-plans/${id}`, testPlan),
  delete: (id) => api.delete(`/test-plans/${id}`),
  search: (query) => api.get(`/test-plans/search?query=${query}`),
};

// VAPT Reports API
export const vaptReportsAPI = {
  initialize: (clientId, applicationId, selectedTestPlanIds) => api.post('/vapt-reports/initialize', { clientId: parseInt(clientId), applicationId: parseInt(applicationId), selectedTestPlanIds: selectedTestPlanIds.map(id => parseInt(id)) }),
  getTestPlans: () => api.get('/test-plans'),
  getTestCases: (reportId) => api.get(`/vapt-reports/${reportId}/test-cases`),
  updateTestCase: (testCaseId, data) => {
    console.log('API updateTestCase called with:', { testCaseId, data });
    return api.put(`/vapt-reports/test-cases/${testCaseId}`, data);
  },
  deleteTestCase: (testCaseId) => api.delete(`/vapt-reports/test-cases/${testCaseId}`),
  uploadPoc: (testCaseId, file, description) => {
    const formData = new FormData();
    formData.append('file', file);
    if (description) formData.append('description', description);
    return api.post(`/vapt-reports/test-cases/${testCaseId}/pocs`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
  },
  getPocs: (testCaseId) => api.get(`/vapt-reports/test-cases/${testCaseId}/pocs`),
  deletePoc: (pocId) => api.delete(`/vapt-reports/pocs/${pocId}`),
  updatePoc: (pocId, data) => api.put(`/vapt-reports/pocs/${pocId}`, data),
  generateReport: (reportId) => api.post(`/vapt-reports/${reportId}/generate`),
  viewHtmlReport: (reportId) => api.get(`/vapt-reports/view/${reportId}/html`),
  downloadHtmlReport: (reportId) => api.get(`/vapt-reports/download/${reportId}/html`),
  getReport: (reportId) => api.get(`/vapt-reports/${reportId}`),
  updateReportConfig: (reportId, config) => api.put(`/vapt-reports/${reportId}/config`, config),
  uploadSignature: (reportId, signatureType, file) => {
    const formData = new FormData();
    formData.append('file', file);
    return api.post(`/vapt-reports/${reportId}/signatures/${signatureType}`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
  },
  getReportForModification: (reportId) => api.get(`/vapt-reports/${reportId}/modify`),
  addTestCases: (reportId, testPlanIds) => api.post(`/vapt-reports/${reportId}/add-test-cases`, { testPlanIds: testPlanIds.map(id => parseInt(id)) }),
  getAssigned: () => api.get('/vapt-reports/assigned'),
  getUserReports: (clientId, applicationId) => {
    const params = new URLSearchParams();
    if (clientId) params.append('clientId', clientId);
    if (applicationId) params.append('applicationId', applicationId);
    return api.get(`/vapt-reports/user-reports?${params.toString()}`);
  },
  delete: (reportId, adminPassword) => api.delete(`/vapt-reports/${reportId}`),
};

// Notifications API
export const notificationsAPI = {
  getUnread: () => api.get('/notifications/unread'),
  getCount: () => api.get('/notifications/count'),
  markAsRead: (notificationId) => api.put(`/notifications/${notificationId}/read`),
  markAllAsRead: () => api.put('/notifications/mark-all-read'),
  getForReport: (reportId) => api.get(`/notifications/report/${reportId}`),
  triggerCheck: () => api.post('/notifications/check-expiry'),
};

// Defects API - Now shows VAPT vulnerabilities as defects
export const defectsAPI = {
  getAll: () => api.get('/vapt-reports/all-vulnerabilities'),
  getPaged: (page = 0, size = 10) => api.get(`/vapt-reports/all-vulnerabilities?page=${page}&size=${size}`),
  getById: (id) => api.get(`/vapt-reports/test-cases/${id}`),
  getByDefectId: (defectId) => api.get(`/vapt-reports/test-cases/${defectId}`),
  getByClient: (clientId) => api.get(`/vapt-reports/all-vulnerabilities?clientId=${clientId}`),
  searchByClient: (clientId, search, page = 0, size = 10) =>
    api.get(`/vapt-reports/all-vulnerabilities?clientId=${clientId}&search=${search}&page=${page}&size=${size}`),
  create: (defect) => api.post('/defects', defect),
  update: (id, defect) => api.put(`/vapt-reports/test-cases/${id}`, defect),
  delete: (id) => api.delete(`/defects/${id}`),
  getHistory: (id) => api.get(`/defects/${id}/history`),
};

export default api;