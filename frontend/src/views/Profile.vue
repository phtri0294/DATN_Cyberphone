<!-- Task: S2-10 | Sang -->

<script setup>
import {
  reactive,
  ref,
  onMounted
} from 'vue'

import { authApi, errorText } from '../services/api'

// ==================== FORM ====================

const form = reactive({
  fullName: '',
  phone: '',
  address: ''
})

// ==================== STATE ====================

const user = ref(null)
const loading = ref(true)
const saving = ref(false)
const error = ref('')
const success = ref('')

// ==================== LOAD PROFILE ====================

onMounted(async () => {
  try {
    user.value = await authApi.me()

    Object.assign(form, {
      fullName: user.value.fullName,
      phone: user.value.phone,
      address: user.value.address || ''
    })

  } catch (e) {
    error.value = errorText(e)

  } finally {
    loading.value = false
  }
})

// ==================== UPDATE PROFILE ====================

async function save() {
  saving.value = true
  error.value = ''
  success.value = ''

  try {
    user.value = await authApi.update(form)
    success.value = 'Đã cập nhật hồ sơ'

  } catch (e) {
    error.value = errorText(e)

  } finally {
    saving.value = false
  }
}
</script>

<template>

  <!-- ==================== PAGE HEADING ==================== -->

  <div class="section-heading">

    <span class="eyebrow">
      TÀI KHOẢN
    </span>

    <h1>
      Hồ sơ của tôi
    </h1>

  </div>

  <!-- ==================== LOADING ==================== -->

  <p
    v-if="loading"
    class="notice"
  >
    Đang tải hồ sơ...
  </p>

  <!-- ==================== ERROR ==================== -->

  <p
    v-else-if="error"
    class="alert"
  >
    {{ error }}
  </p>

  <!-- ==================== PROFILE GRID ==================== -->

  <div
    v-if="user"
    class="profile-grid"
  >

    <!-- ==================== ACCOUNT INFORMATION ==================== -->

    <aside class="panel">

      <h3>
        Thông tin đăng nhập
      </h3>

      <!-- USERNAME -->

      <p>
        <small>
          Tên đăng nhập
        </small>

        <br />

        <strong>
          {{ user.username }}
        </strong>
      </p>

      <!-- EMAIL -->

      <p>
        <small>
          Email
        </small>

        <br />

        <strong>
          {{ user.email }}
        </strong>
      </p>

      <!-- NOTICE -->

      <p class="muted">
        Email và tên đăng nhập được khóa
        trong phạm vi Sprint 2.
      </p>

    </aside>

    <!-- ==================== CONTACT INFORMATION ==================== -->

    <form
      class="panel"
      @submit.prevent="save"
    >

      <h3>
        Thông tin liên hệ
      </h3>

      <!-- FULL NAME -->

      <label>
        Họ và tên

        <input
          v-model.trim="form.fullName"
          required
          maxlength="150"
          minlength="2"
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

      <!-- ADDRESS -->

      <label>
        Địa chỉ

        <textarea
          v-model="form.address"
          rows="3"
          maxlength="500"
        ></textarea>
      </label>

      <!-- SUCCESS MESSAGE -->

      <p
        v-if="success"
        class="success"
      >
        {{ success }}
      </p>

      <!-- SAVE BUTTON -->

      <button
        class="primary"
        :disabled="saving"
      >
        {{
          saving
            ? 'Đang lưu...'
            : 'Lưu thay đổi'
        }}
      </button>

    </form>

  </div>

</template>