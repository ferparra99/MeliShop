import axios from 'axios'

function getBaseUrl() {
  const host = window.location.host
  const backendHost = host.replace('3000', '8080')
  return `${window.location.protocol}//${backendHost}`
}

const api = axios.create({
  get baseURL() {
    return getBaseUrl()
  },
})

api.interceptors.request.use((config) => {
  const email = localStorage.getItem('dashboard_email')
  if (email) {
    config.headers['X-User-Email'] = email
  }
  return config
})

export const authApi = {
  identify: (email) => api.post('/api/auth/identify', { email }).then(r => r.data),
}

export const sellersApi = {
  getAll: () => api.get('/api/sellers').then(r => r.data),
}

export const ordersApi = {
  getAll: (filters) => {
    const params = {}
    if (filters.email && filters.email.endsWith('@buyer.com')) {
      params.email = filters.email
    } else {
      params.sellerId = String(filters.sellerId || 1)
    }
    if (filters.status) params.status = filters.status
    if (filters.dateFrom) params.dateFrom = filters.dateFrom
    if (filters.dateTo) params.dateTo = filters.dateTo
    if (filters.buyer) params.buyer = filters.buyer
    return api.get('/api/orders', { params }).then(r => r.data)
  },

  getById: (id) => api.get(`/api/orders/${id}`).then(r => r.data),

  updateStatus: (id, status) =>
    api.patch(`/api/orders/${id}/status`, { status }).then(r => r.data),

  create: (sellerId, payload) =>
    api.post('/api/orders', payload, { params: { sellerId } }).then(r => r.data),
}

export const productsApi = {
  getBySeller: (sellerId) =>
    api.get('/api/products', { params: { sellerId } }).then(r => r.data),
}

export const questionsApi = {
  getByOrder: (orderId) =>
    api.get(`/api/orders/${orderId}/questions`).then(r => r.data),

  getUnresolved: (sellerId) =>
    api.get('/api/questions/unresolved', { params: { sellerId } }).then(r => r.data),

  create: (orderId, payload) =>
    api.post(`/api/orders/${orderId}/questions`, payload).then(r => r.data),

  reply: (questionId, text) =>
    api.post(`/api/questions/${questionId}/reply`, { text }).then(r => r.data),
}
