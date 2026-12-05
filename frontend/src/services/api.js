// CODE0083 adapter: legacy CODE0079 UI against the CODE0082 /api/v1 contract.
import axios from 'axios'
import { reactive } from 'vue'

const baseURL = import.meta.env.VITE_API_ORIGIN || ''
const client = axios.create({ baseURL: `${baseURL}/api/v1`, timeout: 15000, withCredentials: true })
const raw = axios.create({ baseURL, timeout: 10000, withCredentials: true })
const savedUser = (() => { try { return JSON.parse(sessionStorage.getItem('cyberphone_user') || 'null') } catch { return null } })()
export const session = reactive({ token: null, user: savedUser, permissions: [] })
const MANAGEMENT_PERMISSION_CODES = [
  'DASHBOARD_VIEW', 'REPORT_VIEW', 'PAYMENT_VIEW', 'PAYMENT_MANAGE', 'ORDER_VIEW', 'ORDER_MANAGE', 'WAREHOUSE_VIEW', 'WAREHOUSE_MANAGE',
  'PRODUCT_VIEW', 'CATEGORY_VIEW', 'PRODUCT_CREATE', 'PRODUCT_UPDATE',
  'CATEGORY_CREATE', 'CATEGORY_UPDATE', 'CUSTOMER_VIEW', 'USER_MANAGE',
  'PERMISSION_MANAGE', 'CHAT_SUPPORT', 'REVIEW_MODERATE', 'DISCOUNT_MANAGE',
  'FAVORITE_STATS', 'IMAGE_MANAGE'
]
let csrfToken = ''
let refreshing = null

const body = response => response?.data?.data ?? response?.data ?? response
const unsupported = feature => Promise.reject(Object.assign(new Error(`${feature} hiện chưa được backend CODE0083 cung cấp.`), { code: 'FEATURE_UNAVAILABLE' }))
async function csrf() {
  if (!csrfToken) {
    const response = await raw.get('/api/v1/auth/csrf')
    csrfToken = response.data?.token || ''
  }
  return csrfToken
}

client.interceptors.request.use(async config => {
  if (session.token) config.headers.Authorization = `Bearer ${session.token}`
  if (!['get', 'head', 'options'].includes(String(config.method || 'get').toLowerCase())) {
    const token = await csrf()
    if (token) config.headers['X-XSRF-TOKEN'] = token
  }
  return config
})
client.interceptors.response.use(response => response, async error => {
  const request = error.config
  if (error.response?.status === 401 && session.token && request && !request._code0083Retried && !request.url?.includes('/auth/')) {
    request._code0083Retried = true
    try {
      const token = await csrf()
      const refreshed = await raw.post('/api/v1/auth/refresh', {}, { headers: token ? { 'X-XSRF-TOKEN': token } : {} })
      session.token = body(refreshed).accessToken
      request.headers = request.headers || {}
      request.headers.Authorization = `Bearer ${session.token}`
      return client(request)
    } catch { clearSession() }
  }
  return Promise.reject(error)
})

function clearSession() {
  session.token = null; session.user = null; session.permissions = []
  sessionStorage.removeItem('cyberphone_user')
}
export function setSession(result) {
  session.token = result?.accessToken || null
  session.user = result?.user || null
  session.permissions = []
  if (session.user) sessionStorage.setItem('cyberphone_user', JSON.stringify(session.user))
  else sessionStorage.removeItem('cyberphone_user')
}
export function logout() {
  return client.post('/auth/logout').catch(() => {}).finally(clearSession)
}
export async function initializeSession() {
  await csrf().catch(() => '')
  if (session.token) return session
  if (refreshing) return refreshing
  refreshing = (async () => {
    try {
      const refreshed = body(await client.post('/auth/refresh'))
      session.token = refreshed.accessToken
      const profile = body(await client.get('/me'))
      setSession({ accessToken: refreshed.accessToken, user: profile })
    } catch { clearSession() } finally { refreshing = null }
    return session
  })()
  return refreshing
}
export const isAdmin = () => !!session.user?.roles?.includes('ADMIN')
export const hasRole = (...roles) => roles.some(role => session.user?.roles?.includes(role))
export const hasPermission = code => session.permissions.includes(code)
export const canAccessManagement = () => session.permissions.some(code => MANAGEMENT_PERMISSION_CODES.includes(code))
export async function syncPermissions() {
  if (!session.token) { session.permissions = []; return session.permissions }
  const permissions = await get('/me/permissions')
  if (!Array.isArray(permissions) || permissions.some(code => typeof code !== 'string')) {
    throw new Error('Backend trả về danh sách quyền không hợp lệ.')
  }
  session.permissions = [...new Set(permissions)]
  return session.permissions
}
export function errorText(error) {
  if (error?.code === 'FEATURE_UNAVAILABLE') return error.message
  if (!error?.response) return 'Không thể kết nối máy chủ. Kiểm tra backend và mạng.'
  const status = error.response.status
  const data = error.response.data
  // Backend chuẩn hóa lỗi thành {error:{code,message}} (ApiErrorResponse). Vẫn hỗ trợ shape phẳng cũ.
  return data?.error?.message || data?.message || data?.error?.code || data?.code || `Yêu cầu thất bại (${status})`
}

const get = (url, config) => client.get(url, config).then(body)
const post = (url, data, config) => client.post(url, data, config).then(body)
const put = (url, data, config) => client.put(url, data, config).then(body)
const patch = (url, data, config) => client.patch(url, data, config).then(body)
const del = (url, config) => client.delete(url, config).then(body)
const pageContent = value => value?.items || value?.content || []
function demoImage(product) {
  const text = `${product?.slug || ''} ${product?.name || ''}`.toLowerCase()
  const file = text.includes('16-pro-max') ? 'iphone-16-pro-max.svg'
    : text.includes('16-pro') ? 'iphone-16-pro.svg'
      : text.includes('iphone-16') ? 'iphone-16.svg'
        : text.includes('iphone-15-pro-max') ? 'iphone-15-pro-max.svg'
          : text.includes('iphone-15') ? 'iphone-15.svg'
            : text.includes('iphone-14') ? 'iphone-14.svg'
              : text.includes('iphone-13') ? 'iphone-13.svg'
                : text.includes('ipad-air') ? 'ipad-air.svg'
                  : text.includes('ipad-mini') ? 'ipad-mini.svg'
                    : text.includes('airpods-pro') ? 'airpods-pro.svg'
                      : text.includes('airpods') ? 'airpods-4.svg'
                        : text.includes('watch') ? 'apple-watch.svg'
                          : text.includes('charger') ? 'charger-20w.svg'
                            : text.includes('cable') ? 'cable-usbc.svg'
                              : text.includes('case') ? 'case-magsafe.svg' : null
  return file ? `/demo/${file}` : ''
}
function mapCatalogProduct(item) {
  const imageUrl = item.images?.[0]?.imageUrl || demoImage(item)
  return { ...item, imageUrl, minPrice: item.priceRange?.min || '', maxPrice: item.priceRange?.max || '' }
}

export const catalogApi = {
  categories: async () => pageContent(await get('/categories', { params: { page: 1, size: 50 } })),
  products: async (params = {}, signal) => {
    const page = Math.max(1, Number(params.page || 0) + 1)
    const sort = ({ newest: 'idDesc', nameAsc: 'nameAsc', nameDesc: 'nameDesc' })[params.sort] || 'idDesc'
    const result = await get('/products', { params: { page, size: params.size || 12, keyword: params.q || undefined, categoryId: params.categoryId || undefined, sort }, signal })
    const data = result?.items ? result : body({ data: result })
    const pagination = data.pagination || {}
    const content = (data.items || []).map(item => ({ ...mapCatalogProduct(item), price: item.priceRange?.min || null }))
    return { content, totalElements: pagination.totalItems || 0, totalPages: pagination.totalPages || 0, number: Math.max(0, (pagination.page || page) - 1) }
  },
  detail: async id => {
    const product = await get(`/products/${encodeURIComponent(id)}`)
    const mappedImages = (product.images || []).map(image => ({ ...image, imageUrl: image.imageUrl }))
    if (!mappedImages.length && demoImage(product)) mappedImages.push({ id: 'demo', variantId: null, imageUrl: demoImage(product) })
    return {
      ...product,
      categoryName: product.category?.name || '',
      images: mappedImages,
      variants: (product.variants || []).map(variant => ({
        ...variant, sku: variant.skuCode, price: Number(variant.displayPrice),
        imageUrl: mappedImages.find(image => image.variantId === variant.id)?.imageUrl || mappedImages[0]?.imageUrl || demoImage(product),
        availableQuantity: null
      }))
    }
  },
  specs: () => Promise.resolve([]),
  discounts: () => Promise.resolve([])
}

export const authApi = {
  register: data => post('/auth/register', data),
  quickRegister: data => post('/auth/register', data),
  login: async data => {
    const result = await post('/auth/login', { identifier: data.login || data.identifier, password: data.password })
    session.token = result.accessToken
    const user = await get('/me')
    return { accessToken: result.accessToken, user }
  },
  me: () => get('/me'),
  update: data => patch('/me', { fullName: data.fullName, phone: data.phone })
}

export const adminApi = {
  categories: catalogApi.categories,
  addCategory: body => post('/management/categories', body),
  updateCategory: (id, body) => patch(`/management/categories/${id}`, body),
  hideCategory: () => unsupported('Ẩn danh mục'),
  categoryVisibility: () => unsupported('Đổi trạng thái danh mục'),
  products: async () => pageContent(await get('/products', { params: { page: 1, size: 50 } })),
  addProduct: body => post('/management/products', body),
  updateProduct: (id, body) => patch(`/management/products/${id}`, body),
  hideProduct: () => unsupported('Ẩn sản phẩm'),
  productVisibility: () => unsupported('Đổi trạng thái sản phẩm'),
  addVariant: (id, body) => post(`/management/products/${id}/variants`, body),
  updateVariant: (id, body) => patch(`/management/variants/${id}`, body),
  hideVariant: () => unsupported('Ẩn phiên bản sản phẩm'),
  variantVisibility: () => unsupported('Đổi trạng thái phiên bản sản phẩm')
}

export const orderApi = {
  checkout: async (data, key) => {
    const result = await post('/orders', {
    idempotencyKey: key,
    fulfillmentMethod: data.fulfillment,
    paymentMethod: data.paymentMethod === 'BANK_TRANSFER' ? 'QR' : data.paymentMethod,
    recipientName: data.fullName,
    recipientPhone: data.phone,
    deliveryAddress: data.fulfillment === 'PICKUP' ? null : data.address,
    couponCode: data.discountCode || null,
    shippingQuoteRef: null,
    currency: 'VND',
    cartLines: (data.items || []).map(x => ({ variantId: x.variantId, quantity: Number(x.quantity) }))
    })
    return { order: { id: result.orderId, code: result.orderCode, status: result.orderStatus, paymentStatus: result.paymentStatus } }
  },
  mine: async () => (await get('/me/orders', { params: { page: 0, size: 50 } }))?.content || [],
  mineDetail: async id => {
    const detail = await get(`/me/orders/${id}`)
    return { ...detail.order, id: detail.order?.id || id, contactName: detail.recipientName, phone: detail.recipientPhone,
      address: detail.deliveryAddress, paymentMethod: detail.paymentMethod, subtotal: detail.subtotal,
      discount: Number(detail.skuDiscount || 0) + Number(detail.couponDiscount || 0), total: detail.order?.grandTotal,
      lines: (detail.items || []).map(line => ({ ...line, lineTotal: line.lineTotal, variantId: line.id })) }
  },
  cancelMine: (id, reason) => post(`/me/orders/${id}/cancel`, { reason }),
  guest: () => unsupported('Tra cứu đơn khách'),
  staff: () => get('/staff/orders', { params: { page: 0, size: 50 } }).then(pageContent),
  staffDetail: id => get(`/staff/orders/${id}`),
  transition: (id, action, note) => {
    const routes = { PREPARE: 'prepare', READY_FOR_PICKUP: 'ready-for-pickup', PICKUP_HANDOVER: 'pickup-handover', HANDOVER: 'handover', CONFIRM_DELIVERY: 'confirm-delivery', DELIVERY_FAILED: 'mark-delivery-failed', RECEIVE_FAILED: 'receive-failed-shipment' }
    const route = routes[action]
    return route ? post(`/fulfillment/orders/${id}/${route}`, { note }) : unsupported('Chuyển trạng thái đơn hàng')
  },
  dashboard: () => unsupported('Dashboard tổng quan')
}

export const cartApi = {
  current: async () => (await get('/me/cart'))?.items || [],
  setQuantity: (variantId, quantity) => put(`/me/cart/items/${variantId}`, { quantity: Number(quantity) }),
  remove: variantId => del(`/me/cart/items/${variantId}`),
  sync: async items => {
    const current = await cartApi.current()
    const desired = new Set(items.map(item => String(item.variantId)))
    for (const line of current) {
      if (!desired.has(String(line.variantId))) await cartApi.remove(line.variantId)
    }
    for (const line of items) await cartApi.setQuantity(line.variantId, line.quantity)
  }
}

export const warehouseApi = {
  stock: () => get('/warehouse/inventory'), reconciliation: () => get('/warehouse/inventory/movements'),
  suppliers: () => get('/warehouse/suppliers'), addSupplier: data => post('/warehouse/suppliers', data),
  receipts: () => get('/warehouse/receipts'), receiptDetail: id => get(`/warehouse/receipts/${id}`),
  createReceipt: data => post('/warehouse/receipts', data), confirmReceipt: id => post(`/warehouse/receipts/${id}/confirm`),
  issues: () => unsupported('Phiếu xuất kho'), issueDetail: () => unsupported('Chi tiết phiếu xuất kho'),
  createIssue: () => unsupported('Tạo phiếu xuất kho'), confirmIssue: () => unsupported('Xác nhận phiếu xuất kho')
}

export const interactionApi = {
  reviews: product => get(`/products/${product}/reviews`),
  review: (product, data) => post('/me/reviews', { productId: Number(product), ...data }),
  deleteReview: () => unsupported('Xóa đánh giá'),
  favorites: () => get('/me/favorites'), addFavorite: id => put(`/me/favorites/${id}`), removeFavorite: id => del(`/me/favorites/${id}`),
  startChat: () => unsupported('Chat hỗ trợ'), myChats: () => unsupported('Chat hỗ trợ'), messages: () => unsupported('Chat hỗ trợ'), send: () => unsupported('Chat hỗ trợ')
}

export const operationsApi = {
  matrix: () => get('/admin/permissions/matrix'),
  grants: roleId => get(`/admin/roles/${encodeURIComponent(roleId)}/permissions`),
  grant: (roleId, permissionId, granted) => put('/admin/permissions', [{ roleId, permissionId, granted }]),
  grantBatch: changes => put('/admin/permissions', changes),
  roles: () => get('/admin/roles'),
  users: async () => {
    const first = await get('/admin/users', { params: { page: 0, size: 50 } })
    const pages = first?.totalPages || 1
    const [remaining, roleCatalog] = await Promise.all([
      Promise.all(Array.from({ length: Math.max(0, pages - 1) }, (_, index) =>
        get('/admin/users', { params: { page: index + 1, size: 50 } })
      )),
      operationsApi.roles()
    ])
    const roleNames = new Map(roleCatalog.map(role => [role.code, role.name]))
    const users = [first, ...remaining].flatMap(page => page?.content || []).map(user => ({
      ...user,
      roles: (user.roles || []).map(code => roleNames.get(code) || code).join(', '),
      active: user.status === 'ACTIVE'
    }))
    return users
  },
  active: (id, enabled) => patch(`/admin/users/${id}/status`, { status: enabled ? 'ACTIVE' : 'DISABLED' }),
  grantUserRole: async (id, roleId, grant) => {
    const [user, roles] = await Promise.all([
      get(`/admin/users/${id}`),
      operationsApi.roles()
    ])
    const selected = roles.find(role => Number(role.id) === Number(roleId))
    if (!selected) return unsupported('Vai trò tài khoản')
    const codes = new Set(user.roles || [])
    if (grant) codes.add(selected.code)
    else codes.delete(selected.code)
    if (!codes.size) return Promise.reject(Object.assign(new Error('Tài khoản phải có ít nhất một vai trò.'), { code: 'FEATURE_UNAVAILABLE' }))
    return put(`/admin/users/${id}/roles`, { codes: [...codes] })
  },
  discounts: () => get('/management/discounts'), addDiscount: data => post('/management/discounts', data), stopDiscount: (id, data) => patch(`/management/discounts/${id}`, data), editDiscount: (id, data) => patch(`/management/discounts/${id}`, data),
  reviews: async () => pageContent(await get('/management/reviews', { params: { page: 0, size: 50 } }))
    .map(review => ({ ...review, author: review.author || '—' })),
  moderate: (id, status) => post(`/management/reviews/${id}/${status === 'APPROVED' ? 'approve' : 'reject'}`),
  favoriteStats: async () => pageContent(await get('/management/favorites', { params: { page: 0, size: 100 } })),
  chats: () => unsupported('Chat hỗ trợ'), messages: () => unsupported('Chat hỗ trợ'), reply: () => unsupported('Chat hỗ trợ'), close: () => unsupported('Chat hỗ trợ'),
  images: product => get(`/products/${product}`).then(x => x.images || []),
  allImages: async () => pageContent(await get('/management/images', { params: { page: 0, size: 100 } })),
  addImage: (variantId, data) => post(`/management/variants/${variantId}/images`, data),
  addVariantImage: (variantId, data) => post(`/management/variants/${variantId}/images`, data),
  deleteImage: id => del(`/management/images/${id}`),
  confirmPayment: () => unsupported('Xác nhận thanh toán thủ công'), devices: () => get('/warehouse/devices'), allDevices: () => get('/warehouse/devices'), registerDevice: () => unsupported('Đăng ký thiết bị kho')
}

export const resetApi = { request: email => post('/auth/forgot-password', { email }), confirm: (token, newPassword) => post('/auth/reset-password', { token, newPassword }) }
export const paymentInfoApi = { get: async () => ({ configured: false }) }
export const customerManagementApi = {
  list: q => get('/management/customers', { params: { q, page: 0, size: 50 } }).then(pageContent)
}
export const managementApi = {
  overview: async () => {
    const data = {}
    const warnings = []
    const requests = []
    if (hasPermission('ORDER_VIEW')) {
      requests.push({
        key: 'orders',
        label: 'đơn hàng',
        load: () => get('/staff/orders', { params: { page: 0, size: 50 } })
      })
    }
    if (hasPermission('WAREHOUSE_VIEW')) {
      requests.push({
        key: 'inventory',
        label: 'tồn kho',
        load: () => get('/warehouse/inventory', { params: { page: 1, size: 50 } })
      })
    }
    if (hasPermission('REVIEW_MODERATE')) {
      requests.push({
        key: 'reviews',
        label: 'đánh giá',
        load: () => get('/management/reviews', { params: { page: 0, size: 1 } })
      })
    }

    const results = await Promise.allSettled(requests.map(request => request.load()))
    results.forEach((result, index) => {
      const request = requests[index]
      if (result.status === 'rejected') {
        warnings.push({ label: request.label, message: errorText(result.reason) })
        return
      }

      const response = result.value
      if (request.key === 'orders') {
        const orders = pageContent(response)
        const relevant = orders.filter(order => order && order.id != null)
        const byStatus = new Map()
        relevant.forEach(order => {
          const status = order.status || order.orderStatus || 'UNKNOWN'
          byStatus.set(status, (byStatus.get(status) || 0) + 1)
        })
        data.orderSampleSize = relevant.length
        data.totalOrders = Number(response?.totalElements ?? response?.total ?? relevant.length)
        data.pendingOrders = relevant.filter(order => (order.status || order.orderStatus) === 'PENDING').length
        data.processingOrders = relevant.filter(order =>
          ['CONFIRMED', 'PREPARING', 'SHIPPED', 'PICKUP_READY'].includes(order.status || order.orderStatus)
        ).length
        data.unpaidTransfers = relevant.filter(order =>
          order.paymentMethod === 'BANK_TRANSFER' && order.paymentStatus === 'UNPAID'
        ).length
        data.ordersByStatus = [...byStatus].map(([status, count]) => ({ status, orders: count }))
        data.recentOrders = relevant.slice(0, 8).map(order => ({
          id: order.id,
          code: order.code || order.orderCode || order.id,
          customer: order.recipientName || 'Khách hàng',
          status: order.status || order.orderStatus || 'UNKNOWN',
          paymentStatus: order.paymentStatus || 'UNKNOWN',
          total: order.grandTotal ?? order.total ?? 0
        }))
      } else if (request.key === 'inventory') {
        const rows = response?.rows || response?.items || response?.content || []
        data.stockSampleSize = rows.length
        data.lowStock = rows
          .filter(row => Number(row.available ?? row.availableQuantity) <= 5)
          .map(row => ({
            id: row.variantId ?? row.id,
            sku: row.sku || `Phiên bản #${row.variantId ?? row.id}`,
            productName: row.productName || '',
            availableQuantity: Number(row.available ?? row.availableQuantity) || 0
          }))
      } else if (request.key === 'reviews') {
        data.reviewsPending = Number(response?.totalElements ?? response?.total ?? response?.items?.length ?? 0)
      }
    })

    return { ...data, warnings }
  },
  payments: async () => {
    const response = await get('/staff/orders', { params: { page: 0, size: 50 } })
    const orders = pageContent(response)
    return {
      items: orders.map(order => ({
        id: order.id,
        customer: order.recipientName || 'Khách hàng',
        phone: order.recipientPhone || '',
        paymentMethod: order.paymentMethod,
        paymentStatus: order.paymentStatus,
        orderStatus: order.status,
        total: order.grandTotal ?? 0
      })),
      totalOrders: Number(response?.totalElements ?? orders.length),
      loadedOrders: orders.length
    }
  },
  report: () => unsupported('Báo cáo quản trị'),
  export: () => unsupported('Xuất báo cáo')
}
