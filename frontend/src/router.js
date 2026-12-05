// Task: S2-10 / S2-11
// Owner theo roadmap: Sang 

// ==================== IMPORT ====================

import {
  createRouter,
  createWebHistory
} from 'vue-router'

import {
  session, canAccessManagement,
  isAdmin, hasRole, hasPermission, syncPermissions
} from './services/api'

// ==================== VIEWS ====================

import Catalog from './views/Catalog.vue'
import ProductDetail from './views/ProductDetail.vue'
import Login from './views/Login.vue'
import Register from './views/Register.vue'
import Profile from './views/Profile.vue'
import AdminCatalog from './views/AdminCatalog.vue'
import ManagementProducts from './views/management/ManagementProducts.vue'
import Cart from './views/Cart.vue'
import Checkout from './views/Checkout.vue'
import CheckoutAccount from './views/CheckoutAccount.vue'
import ManagementCustomers from './views/management/ManagementCustomers.vue'
import OrderDetail from './views/OrderDetail.vue'
import OrderHistory from './views/OrderHistory.vue'
import StaffOrders from './views/StaffOrders.vue'
import Warehouse from './views/Warehouse.vue'
import AdminDashboard from './views/AdminDashboard.vue'
import ForgotPassword from './views/ForgotPassword.vue'
import Favorites from './views/Favorites.vue'
import AdminFeatures from './views/AdminFeatures.vue'
import ManagementLayout from './layouts/ManagementLayout.vue'
import ManagementHome from './views/management/ManagementHome.vue'
import ManagementReports from './views/management/ManagementReports.vue'
import ManagementPayments from './views/management/ManagementPayments.vue'
import ManagementPermissions from './views/management/ManagementPermissions.vue'
import ManagementCategories from './views/management/ManagementCategories.vue'


// ==================== CREATE ROUTER ====================

const router = createRouter({

  history: createWebHistory(),

  routes: [

    // Trang mặc định
    {
      path: '/',
      redirect: '/products'
    },

    // Danh sách sản phẩm
    {
      path: '/products',
      component: Catalog
    },

    // Chi tiết sản phẩm
    {
      path: '/products/:id',
      component: ProductDetail
    },

    // Đăng nhập
    {
      path: '/login',
      component: Login
    },

    // Đăng ký
    {
      path: '/register',
      component: Register
    },

    // Hồ sơ cá nhân
    {
      path: '/account',
      component: Profile,
      meta: {
        login: true
      }
    },

    // Quản trị sản phẩm
    {
      path: '/admin/catalog',
      redirect: '/management/products',
      meta: { permission: 'PRODUCT_VIEW' }
    },

    // Task S3/S4/S5: shopping, order tracking, staff, warehouse and analytics.
    { path:'/cart', component: Cart },
    { path:'/checkout-account', component: CheckoutAccount },
    { path:'/checkout', component: Checkout, meta:{login:true} },
    { path:'/orders/:id', component: OrderDetail },
    { path:'/account/orders', component: OrderHistory, meta:{login:true} },
    { path:'/staff/orders', redirect:'/management/orders', meta:{permission:'ORDER_VIEW'} },
    { path:'/warehouse', redirect:'/management/warehouse', meta:{permission:'WAREHOUSE_VIEW'} },
    { path:'/admin/dashboard', redirect:'/management/dashboard', meta:{permission:'DASHBOARD_VIEW'} },
    { path:'/forgot-password', component: ForgotPassword },
    { path:'/account/favorites', component: Favorites, meta:{login:true} },
    { path:'/admin/features', redirect:'/management/features', meta:{login:true} },
    // CyberPhone V2: one layout and nested routes for all internal actors.
    {path:'/management',component:ManagementLayout,meta:{management:true},children:[
      {path:'',redirect:'/management/dashboard'},
      {path:'dashboard',component:ManagementHome,meta:{management:true}},
      {path:'orders',component:StaffOrders,meta:{permission:'ORDER_VIEW'}},
      {path:'payments',component:ManagementPayments,meta:{permission:'PAYMENT_VIEW'}},
      {path:'reports',component:ManagementReports,meta:{permission:'REPORT_VIEW'}},
      {path:'customers',component:ManagementCustomers,meta:{permission:'CUSTOMER_VIEW'}},
      {path:'products',component:ManagementProducts,meta:{permission:'PRODUCT_VIEW'}},
      {path:'products/new',component:ManagementProducts,meta:{permission:'PRODUCT_CREATE'}},
      {path:'products/:id/edit',component:ManagementProducts,meta:{permission:'PRODUCT_UPDATE'}},
      {path:'products/:id/variants/new',component:ManagementProducts,meta:{permission:'PRODUCT_CREATE'}},
      {path:'products/:id/variants/:variantId/edit',component:ManagementProducts,meta:{permission:'PRODUCT_UPDATE'}},
      {path:'categories',component:ManagementCategories,meta:{permission:'CATEGORY_VIEW'}},
      {path:'categories/new',component:ManagementCategories,meta:{permission:'CATEGORY_CREATE'}},
      {path:'categories/:id/edit',component:ManagementCategories,meta:{permission:'CATEGORY_UPDATE'}},
      {path:'warehouse',component:Warehouse,meta:{permission:'WAREHOUSE_VIEW'}},
      {path:'permissions',component:ManagementPermissions,meta:{permission:'PERMISSION_MANAGE'}},
      {path:'features',component:AdminFeatures,meta:{management:true}},
    ]},
    // Đường dẫn không tồn tại
    {
      path: '/:pathMatch(.*)*',
      redirect: '/products'
    }

  ]
})

// ==================== NAVIGATION GUARD ====================

router.beforeEach(async to => {

  // Kiểm tra đăng nhập
  if (
    (to.meta.login || to.meta.admin || to.meta.roles || to.meta.permission || to.meta.management)
    && !session.token
  ) {
    return {
      path: '/login',
      query: {
        redirect: to.fullPath
      }
    }
  }

  if (session.token) {
    try { await syncPermissions() } catch { return '/login' }
  }
  if (to.meta.management && !canAccessManagement()) return '/products'
  if (to.path==='/management/dashboard' && !['DASHBOARD_VIEW','ORDER_VIEW','WAREHOUSE_VIEW'].some(hasPermission)) {
    const destinations=[
      ['REPORT_VIEW','/management/reports'],['PAYMENT_VIEW','/management/payments'],
      ['PRODUCT_VIEW','/management/products'],['PRODUCT_CREATE','/management/products/new'],
      ['PRODUCT_UPDATE','/management/products'],['CATEGORY_VIEW','/management/categories'],
      ['CATEGORY_CREATE','/management/categories/new'],['CATEGORY_UPDATE','/management/categories'],
      ['CUSTOMER_VIEW','/management/customers'],['USER_MANAGE','/management/features?tab=users'],
      ['PERMISSION_MANAGE','/management/permissions'],['CHAT_SUPPORT','/management/features?tab=chat'],
      ['REVIEW_MODERATE','/management/features?tab=reviews'],['DISCOUNT_MANAGE','/management/features?tab=discounts'],
      ['FAVORITE_STATS','/management/features?tab=favorites'],['IMAGE_MANAGE','/management/features?tab=images']
    ]
    const next=destinations.find(([permission])=>hasPermission(permission))
    return next?.[1] || '/products'
  }
  if (to.meta.permission && !hasPermission(to.meta.permission)) return '/products' 
  if(to.meta.roles && !hasRole(...to.meta.roles)) return '/products' 

  // Kiểm tra quyền ADMIN
  if (to.meta.admin && !isAdmin()) {
    return '/products'
  }

})

// ==================== EXPORT ====================

export default router