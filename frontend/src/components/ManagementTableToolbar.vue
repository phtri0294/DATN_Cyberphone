<script setup>
defineProps({
  search:{type:String,default:''},placeholder:{type:String,default:'Tìm mã, tên, nội dung...'},
  filterOne:{type:String,default:''},filterTwo:{type:String,default:''},
  filterOneLabel:{type:String,default:'Trạng thái'},filterTwoLabel:{type:String,default:'Loại'},
  filterOneOptions:{type:Array,default:()=>[]},filterTwoOptions:{type:Array,default:()=>[]},
  createLabel:{type:String,default:''},busy:{type:Boolean,default:false},
  filterThree:{type:String,default:''},filterThreeLabel:{type:String,default:'Trạng thái đơn'},filterThreeOptions:{type:Array,default:()=>[]}
})
const emit=defineEmits(['update:search','update:filterOne','update:filterTwo','update:filterThree','create','refresh'])
const optionValue=x=>typeof x==='object'?x.value:x
const optionText=x=>typeof x==='object'?x.label:x
</script>
<template>
  <div class="v7-list-toolbar">
    <label class="v7-search" aria-label="Tìm kiếm trong danh sách">
      <svg aria-hidden="true" viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="7"/><path d="m20 20-4-4"/></svg>
      <input type="search" :value="search" :placeholder="placeholder" @input="emit('update:search',$event.target.value)" />
    </label>
    <div class="v7-toolbar-bottom">
      <label class="v7-filter"><span>{{filterOneLabel}}</span><select :value="filterOne" @change="emit('update:filterOne',$event.target.value)">
        <option value="">Tất cả</option><option v-for="x in filterOneOptions" :key="optionValue(x)" :value="optionValue(x)">{{optionText(x)}}</option>
      </select></label>
      <label class="v7-filter"><span>{{filterTwoLabel}}</span><select :value="filterTwo" @change="emit('update:filterTwo',$event.target.value)">
        <option value="">Tất cả</option><option v-for="x in filterTwoOptions" :key="optionValue(x)" :value="optionValue(x)">{{optionText(x)}}</option>
      </select></label>
      <label v-if="filterThreeOptions.length" class="v7-filter"><span>{{filterThreeLabel}}</span><select :value="filterThree" @change="emit('update:filterThree',$event.target.value)">
        <option value="">Tất cả</option><option v-for="x in filterThreeOptions" :key="optionValue(x)" :value="optionValue(x)">{{optionText(x)}}</option>
      </select></label>
      <button class="v7-refresh v7-action v7-action-view" type="button" :disabled="busy" @click="emit('refresh')" title="Tải lại dữ liệu" aria-label="Tải lại dữ liệu">↻ <span>Tải lại</span></button>
      <button v-if="createLabel" type="button" class="v7-action v7-action-create v7-create" @click="emit('create')">＋ {{createLabel}}</button>
    </div>
  </div>
</template>
