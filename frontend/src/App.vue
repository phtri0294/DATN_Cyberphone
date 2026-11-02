<!-- Task: S2-09 / S2-10 |  Sang -->

<script setup>
import { useRouter } from 'vue-router'

import {
  session,
  isAdmin,
  logout
} from './services/api'

// ==================== ROUTER ====================

const router = useRouter()

// ==================== LOGOUT ====================

function signOut() {
  logout()
  router.push('/products')
}
</script>

<template>

  <div>

    <!-- ==================== HEADER ==================== -->

    <header class="topbar">

      <div class="container nav">

        <!-- BRAND -->

        <RouterLink
          class="brand"
          to="/products"
        >
          CYBER<span>PHONE</span>

          <small>
            iPhone boutique
          </small>
        </RouterLink>

        <!-- ==================== NAVIGATION ==================== -->

        <nav class="navlinks">

          <!-- PRODUCTS -->

          <RouterLink to="/products">
            iPhone
          </RouterLink>

          <!-- ACCOUNT -->

          <RouterLink
            v-if="session.token"
            to="/account"
          >
            Tài khoản
          </RouterLink>

          <!-- ADMIN -->

          <RouterLink
            v-if="isAdmin()"
            to="/admin/catalog"
          >
            Quản trị
          </RouterLink>

          <!-- LOGIN -->

          <RouterLink
            v-if="!session.token"
            to="/login"
          >
            Đăng nhập
          </RouterLink>

          <!-- LOGOUT -->

          <button
            v-else
            class="linkbutton"
            @click="signOut"
          >
            Đăng xuất
          </button>

        </nav>

      </div>

    </header>

    <!-- ==================== MAIN CONTENT ==================== -->

    <main class="container">

      <RouterView />

    </main>

    <!-- ==================== FOOTER ==================== -->

    <footer class="footer">
      CyberPhone · Sprint 2 · Demo catalog và tài khoản ·
      Không hỗ trợ thanh toán trong bản này
    </footer>

  </div>

</template>