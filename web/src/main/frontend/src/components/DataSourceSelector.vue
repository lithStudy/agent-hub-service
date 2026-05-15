<template>
  <div class="data-source-selector">
    <label v-if="label">{{ label }}</label>
    <div class="search-box">
      <input 
        v-model="searchText" 
        @input="handleSearch"
        @focus="handleFocus"
        @blur="handleBlur"
        :placeholder="placeholder"
        class="search-input"
      />
      <div v-if="showDropdown" class="dropdown">
        <div v-if="loading" class="dropdown-loading">加载中...</div>
        <div v-else-if="filteredItems.length === 0" class="dropdown-empty">暂无数据来源</div>
        <div 
          v-else 
          v-for="item in filteredItems" 
          :key="item.id"
          @click="handleSelect(item)"
          class="dropdown-item"
          :class="{ 'selected': selectedItem?.id === item.id }"
        >
          <div class="item-name">{{ item.sourceName }}</div>
          <div v-if="item.sourceType" class="item-desc">{{ item.sourceType }}</div>
        </div>
      </div>
    </div>
    <div v-if="selectedItem" class="selected-item">
      已选择: <strong>{{ selectedItem.sourceName }}</strong>
      <button @click="handleClear" class="clear-btn">✕</button>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { getAllDataSources } from '../api/index.js'

const props = defineProps({
  modelValue: {
    type: String,
    default: null
  },
  label: {
    type: String,
    default: '数据来源（可选）'
  },
  placeholder: {
    type: String,
    default: '搜索数据来源...'
  }
})

const emit = defineEmits(['update:modelValue', 'change'])

// 状态
const searchText = ref('')
const dataSources = ref([])
const filteredItems = ref([])
const selectedItem = ref(null)
const showDropdown = ref(false)
const loading = ref(false)

// 加载数据来源列表
const loadDataSources = async () => {
  if (dataSources.value.length > 0) {
    // 已加载，使用缓存
    return
  }
  
  loading.value = true
  try {
    const data = await getAllDataSources()
    dataSources.value = data || []
    filteredItems.value = data || []
  } catch (error) {
    console.error('加载数据来源列表失败:', error)
    dataSources.value = []
    filteredItems.value = []
  } finally {
    loading.value = false
  }
}

// 搜索处理
const handleSearch = async () => {
  // 如果还没加载过数据，先加载
  if (dataSources.value.length === 0 && !loading.value) {
    await loadDataSources()
  }
  
  const searchTerm = searchText.value.toLowerCase()
  if (!searchTerm) {
    filteredItems.value = dataSources.value
  } else {
    filteredItems.value = dataSources.value.filter(ds => 
      ds.sourceName.toLowerCase().includes(searchTerm) ||
      (ds.sourceType && ds.sourceType.toLowerCase().includes(searchTerm)) ||
      (ds.overview && ds.overview.toLowerCase().includes(searchTerm))
    )
  }
}

// 焦点处理
const handleFocus = () => {
  showDropdown.value = true
  // 如果还没加载过，触发加载
  if (dataSources.value.length === 0 && !loading.value) {
    loadDataSources()
  }
}

const handleBlur = () => {
  // 延迟隐藏，以便点击下拉列表项时能触发点击事件
  setTimeout(() => {
    showDropdown.value = false
  }, 200)
}

// 选择处理
const handleSelect = (item) => {
  selectedItem.value = item
  searchText.value = item.sourceName
  showDropdown.value = false
  emit('update:modelValue', item.id)
  emit('change', item)
}

// 清除处理
const handleClear = () => {
  selectedItem.value = null
  searchText.value = ''
  filteredItems.value = dataSources.value
  emit('update:modelValue', null)
  emit('change', null)
}

// 监听外部值变化
watch(() => props.modelValue, async (newVal) => {
  if (!newVal) {
    handleClear()
    return
  }
  
  // 如果有新值但还没选中，尝试从数据源中找到对应项
  if (!selectedItem.value || selectedItem.value.id !== newVal) {
    // 确保数据已加载
    if (dataSources.value.length === 0) {
      await loadDataSources()
    }
    
    const found = dataSources.value.find(ds => ds.id === newVal)
    if (found) {
      selectedItem.value = found
      searchText.value = found.sourceName
    }
  }
})

// 暴露方法供父组件调用
defineExpose({
  clear: handleClear,
  refresh: loadDataSources
})
</script>

<style scoped>
.data-source-selector {
  width: 100%;
}

label {
  display: block;
  margin-bottom: 4px;
  font-weight: 500;
  color: #555;
  font-size: 13px;
}

.search-box {
  position: relative;
  margin-bottom: 10px;
}

.search-input {
  width: 100%;
  padding: 8px;
  border: 2px solid #ddd;
  border-radius: 4px;
  font-size: 13px;
  box-sizing: border-box;
  transition: border-color 0.3s;
}

.search-input:focus {
  outline: none;
  border-color: #9b59b6;
}

.dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  max-height: 200px;
  overflow-y: auto;
  background: white;
  border: 2px solid #9b59b6;
  border-radius: 4px;
  margin-top: 5px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  z-index: 100;
}

.dropdown-loading,
.dropdown-empty {
  padding: 12px;
  text-align: center;
  color: #7f8c8d;
  font-style: italic;
  font-size: 12px;
}

.dropdown-item {
  padding: 8px 10px;
  cursor: pointer;
  border-bottom: 1px solid #eee;
  transition: background 0.2s;
}

.dropdown-item:last-child {
  border-bottom: none;
}

.dropdown-item:hover {
  background: #f8f9fa;
}

.dropdown-item.selected {
  background: #e8f4f8;
  border-left: 3px solid #9b59b6;
}

.item-name {
  font-weight: 500;
  color: #2c3e50;
  margin-bottom: 2px;
  font-size: 13px;
}

.item-desc {
  font-size: 11px;
  color: #7f8c8d;
}

.selected-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 10px;
  background: #e8f4f8;
  border-radius: 4px;
  border: 1px solid #9b59b6;
  margin-top: 6px;
  font-size: 13px;
}

.selected-item strong {
  color: #2c3e50;
}

.clear-btn {
  background: #e74c3c;
  color: white;
  border: none;
  border-radius: 50%;
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  font-size: 14px;
  line-height: 1;
  transition: background 0.2s;
  flex-shrink: 0;
}

.clear-btn:hover {
  background: #c0392b;
}
</style>

