<!-- Task: S2-10 | Sang -->

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import { authApi, errorText } from '../services/api'

// ==================== ROUTER ====================

const router = useRouter()

// ==================== FORM ====================

const form = reactive({
  fullName: '',
  username: '',
  email: '',
  phone: '',
  password: ''
})

// ==================== STATE ====================

const submitting = ref(false)
const error = ref('')
const confirm = ref('')

// ==================== REGISTER ====================

async function submit() {

  // Kiểm tra mật khẩu xác nhận
  if (form.password !== confirm.value) {
    error.value = 'Hai mật khẩu không khớp'
    return
  }

  submitting.value = true
  error.value = ''

  try {
    // Gửi thông tin đăng ký đến backend
    await authApi.register(form)

    // Chuyển đến trang đăng nhập sau khi đăng ký thành công
    router.push({
      path: '/login',
      query: {
        registered: '1'
      }
    })

  } catch (e) {
    error.value = errorText(e)

  } finally {
    submitting.value = false
  }
}
</script>

<template>

  <!-- ==================== REGISTER PAGE ==================== -->

  <section class="auth-page">

    <div class="auth-card">

      <!-- ==================== HEADER ==================== -->

      <span class="eyebrow">
        THÀNH VIÊN MỚI
      </span>

      <h1>
        Tạo tài khoản
      </h1>

      <!-- ==================== REGISTER FORM ==================== -->

      <form @submit.prevent="submit">

        <!-- FULL NAME -->

        <label>
          Họ và tên

          <input
            v-model.trim="form.fullName"
            required
            minlength="2"
            maxlength="150"
          />
        </label>

        <!-- USERNAME -->

        <label>
          Tên đăng nhập

          <input
            v-model.trim="form.username"
            required
            minlength="3"
            maxlength="100"
            autocomplete="username"
          />
        </label>

        <!-- EMAIL -->

        <label>
          Email

          <input
            v-model.trim="form.email"
            type="email"
            required
            maxlength="254"
          />
        </label>

        <!-- PHONE -->

        <label>
          Số điện thoại

          <input
            v-model.trim="form.phone"
            required
            minlength="8"
            maxlength="20"
          />
        </label>

        <!-- PASSWORD -->

        <label>
          Mật khẩu (8–72 ký tự)

          <input
            v-model="form.password"
            type="password"
            required
            minlength="8"
            maxlength="72"
            autocomplete="new-password"
          />
        </label>

        <!-- CONFIRM PASSWORD -->

        <label>
          Nhập lại mật khẩu

          <input
            v-model="confirm"
            type="password"
            required
            autocomplete="new-password"
          />
        </label>

        <!-- ==================== ERROR MESSAGE ==================== -->

        <p
          v-if="error"
          role="alert"
          class="alert"
        >
          {{ error }}
        </p>

        <!-- ==================== SUBMIT BUTTON ==================== -->

        <button
          class="primary"
          :disabled="submitting"
        >
          {{
            submitting
              ? 'Đang tạo tài khoản...'
              : 'Đăng ký'
          }}
        </button>

      </form>

      <!-- ==================== LOGIN LINK ==================== -->

      <p>
        Đã có tài khoản?

        <RouterLink to="/login">
          Đăng nhập
        </RouterLink>
      </p>

    </div>

  </section>

</template>