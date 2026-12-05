<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { customerManagementApi, errorText } from '../../services/api'
import ManagementTableToolbar from '../../components/ManagementTableToolbar.vue'
import TablePagination from '../../components/TablePagination.vue'

const people = ref([])
const error = ref('')
const busy = ref(false)
const search = ref('')
const page = ref(1)
const size = ref(10)
const visible = computed(() => people.value.slice((page.value - 1) * size.value, page.value * size.value))

watch([search, size], () => { page.value = 1 })

async function load() {
  const query = search.value.trim()
  if (query.length < 2) {
    people.value = []
    error.value = ''
    return
  }
  busy.value = true
  error.value = ''
  try {
    const result = await customerManagementApi.list(query)
    people.value = result.map(item => ({ id: item.customerId, name: item.displayName, tier: item.currentTier }))
  } catch (requestError) {
    error.value = errorText(requestError)
  } finally {
    busy.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="mg-page-head">
    <div>
      <span class="mg-kicker">CUSTOMER · CRM</span>
      <h1>Tra cứu khách hàng</h1>
      <p>Backend hiện chỉ cung cấp tìm kiếm tên và thông tin định danh tối thiểu; lịch sử đơn hàng chưa có API.</p>
    </div>
  </section>
  <p v-if="error" class="alert" role="alert">{{ error }}</p>
  <div class="panel">
    <ManagementTableToolbar v-model:search="search" placeholder="Nhập ít nhất 2 ký tự trong tên" :busy="busy" @refresh="load" />
    <p class="muted">Nhập tối thiểu 2 ký tự rồi nhấn Enter hoặc nút Làm mới. Lượt tra cứu có thể trả về 503 nếu tính năng backend chưa được bật.</p>
    <div class="overflow">
      <table>
        <thead><tr><th>STT</th><th>ID khách hàng</th><th>Tên hiển thị</th><th>Nhóm khách</th></tr></thead>
        <tbody>
          <tr v-for="(person, index) in visible" :key="person.id">
            <td>{{ (page - 1) * size + index + 1 }}</td>
            <td>#{{ person.id }}</td>
            <td><strong>{{ person.name }}</strong></td>
            <td>{{ person.tier }}</td>
          </tr>
        </tbody>
      </table>
    </div>
    <TablePagination v-model:page="page" v-model:page-size="size" :total="people.length" />
  </div>
</template>
