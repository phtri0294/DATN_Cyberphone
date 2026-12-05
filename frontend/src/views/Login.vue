<!-- Task: S2-10 | Sang -->

<script setup>
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'

import {
  authApi,
  setSession,
  errorText,
  isAdmin
} from '../services/api'

// ==================== ROUTER ====================

const router = useRouter()
const route = useRoute()

// ==================== STATE ====================

const form = reactive({
  login: '',
  password: ''
})

const submitting = ref(false)
const error = ref('')

// ==================== LOGIN ====================

async function submit() {
  submitting.value = true
  error.value = ''

  try {
    setSession(await authApi.login(form))

    router.replace(
      typeof route.query.redirect === 'string'
        && route.query.redirect.startsWith('/')
        ? route.query.redirect
        : (isAdmin() ? '/admin/catalog' : '/account')
    )

  } catch (e) {
    error.value = errorText(e)

  } finally {
    submitting.value = false
  }
}
</script>

<template>

  <!-- ==================== LOGIN PAGE ==================== -->

  <section class="auth-page">

    <div class="auth-card">

      <!-- HEADER -->

      <span class="eyebrow">
        CYBERPHONE ACCOUNT
      </span>

      <h1>
        Chào mừng trở lại
      </h1>

      <p class="muted">
        Đăng nhập để quản lý hồ sơ của bạn.
      </p>

      <!-- ==================== LOGIN FORM ==================== -->

      <form @submit.prevent="submit">

        <!-- USERNAME OR EMAIL -->

        <label>
          Tên đăng nhập hoặc email

          <input
            v-model.trim="form.login"
            autocomplete="username"
            required
          />
        </label>

        <!-- PASSWORD -->

        <label>
          Mật khẩu

          <input
            v-model="form.password"
            type="password"
            autocomplete="current-password"
            required
          />
        </label>

        <!-- ERROR MESSAGE -->

        <p
          v-if="error"
          role="alert"
          class="alert"
        >
          {{ error }}
        </p>

        <!-- LOGIN BUTTON -->

        <button
          class="primary"
          :disabled="submitting"
        >
          {{
            submitting
              ? 'Đang xác thực...'
              : 'Đăng nhập'
          }}
        </button>

      </form>

      <!-- ==================== REGISTER LINK ==================== -->

      <p>
        Chưa có tài khoản?

        <RouterLink to="/register">
          Đăng ký ngay
        </RouterLink>
      </p>

    </div>

  </section>

<RouterLink to="/forgot-password">Quên mật khẩu?</RouterLink>
</template>