<template>
  <div class="app-container product-browse-page">
    <!-- 分类筛选 -->
    <div class="category-filter">
      <div class="filter-title">商品分类</div>
      <div class="category-tags">
        <el-tag
            :effect="!queryParams.category ? 'dark' : 'plain'"
            type="primary"
            class="category-tag"
            @click="handleCategoryChange('')"
        >
          全部
        </el-tag>
        <el-tag
            v-for="category in categoryOptions"
            :key="category"
            :effect="queryParams.category === category ? 'dark' : 'plain'"
            type="primary"
            class="category-tag"
            @click="handleCategoryChange(category)"
        >
          {{ getCategoryChineseName(category) }}
        </el-tag>
      </div>
    </div>

    <!-- 搜索和排序 -->
    <div class="search-sort-area">
      <el-row :gutter="20">
        <el-col :span="8">
          <el-input
              v-model="queryParams.productName"
              placeholder="搜索商品名称..."
              clearable
              @keyup.enter="handleQuery"
              @clear="handleQuery"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </el-col>
        <el-col :span="8">
          <el-select v-model="queryParams.brand" placeholder="选择品牌" clearable @change="handleQuery">
            <el-option label="全部品牌" value="" />
            <el-option
                v-for="brand in brandOptions"
                :key="brand"
                :label="brand"
                :value="brand"
            />
          </el-select>
        </el-col>
        <el-col :span="8">
          <el-select v-model="queryParams.sort" placeholder="排序方式" @change="handleSortChange">
            <el-option label="默认排序" value="" />
            <el-option label="价格从低到高" value="price_asc" />
            <el-option label="价格从高到低" value="price_desc" />
            <el-option label="最新上架" value="newest" />
          </el-select>
        </el-col>
      </el-row>
    </div>

    <!-- 商品轮播图 -->
    <div v-if="carouselProducts.length > 0" class="product-carousel-area">
      <el-carousel 
          :interval="5000" 
          :loop="true" 
          height="300px"
          indicator-position="outside"
      >
        <el-carousel-item v-for="product in carouselProducts" :key="product.productId">
          <div 
              class="carousel-item-content" 
              @click="handleViewDetail(product)"
              draggable="true"
              @dragstart="handleDragStart(product, $event)"
              @dragend="handleDragEnd"
          >
            <div class="carousel-product-info">
              <div class="carousel-product-image">
                <img
                    :src="getCategoryImage(product.category, product)"
                    :alt="getCategoryChineseName(product.category)"
                    @error="handleImageError"
                    draggable="false"
                />
              </div>
              <div class="carousel-product-details">
                <div class="carousel-product-category">{{ getCategoryChineseName(product.category) }}</div>
                <h3 class="carousel-product-name">{{ product.productName }}</h3>
                <div class="carousel-product-spec">
                  <span class="carousel-brand">{{ product.brand }}</span>
                  <span class="carousel-model">{{ product.model }}</span>
                </div>
                <div class="carousel-product-price">
                  <span class="carousel-price-label">价格：</span>
                  <span class="carousel-price">¥{{ product.price }}</span>
                </div>
                <div class="carousel-product-stock">
                  <span class="carousel-stock-label">库存：</span>
                  <span class="carousel-stock">{{ product.stockQuantity }} 件</span>
                </div>
                <div class="carousel-product-actions">
                  <el-button
                      type="primary"
                      size="default"
                      @click.stop="handleViewDetail(product)"
                  >
                    查看详情
                  </el-button>
                  <el-button
                      type="success"
                      size="default"
                      :disabled="product.status !== 1 || product.stockQuantity === 0"
                      @click.stop="handleAddToCart(product)"
                  >
                    <el-icon><ShoppingCart /></el-icon>
                    加入购物车
                  </el-button>
                </div>
              </div>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
    </div>

    <!-- 商品网格 -->
    <div class="products-grid">
      <div v-if="productsList.length === 0 && !loading" class="empty-state">
        <el-empty description="暂无商品数据" />
      </div>

      <el-row :gutter="20">
        <el-col
            v-for="product in sortedProductsList"
            :key="product.productId"
            :xs="12"
            :sm="8"
            :md="6"
            :lg="6"
            class="product-item"
        >
          <el-card 
              class="product-card" 
              :body-style="{ padding: '0px' }" 
              shadow="hover"
          >
            <div 
                class="product-draggable-area"
                draggable="true"
                @dragstart="handleDragStart(product, $event)"
                @dragend="handleDragEnd"
            >
              <div class="product-image-container">
              <img
                  class="product-image"
                  :src="getCategoryImage(product.category, product)"
                  :alt="getCategoryChineseName(product.category)"
                  @error="handleImageError"
                  draggable="false"
              />
              <div class="product-badges">
                <el-tag v-if="product.status !== 1" type="danger" size="small">已下架</el-tag>
                <el-tag v-else-if="product.stockQuantity === 0" type="warning" size="small">缺货</el-tag>
                <el-tag v-else type="success" size="small">有货</el-tag>
              </div>
            </div>

            <div class="product-info">
              <div class="product-category">{{ getCategoryChineseName(product.category) }}</div>
              <h3 class="product-name" :title="product.productName">
                {{ product.productName }}
              </h3>
              <div class="product-spec">
                <span class="brand">{{ product.brand }}</span>
                <span class="model">{{ product.model }}</span>
              </div>

              <div class="product-price-section">
                <span class="current-price">¥{{ product.price }}</span>
                <span class="stock-info">库存 {{ product.stockQuantity }}</span>
              </div>

              <div class="product-actions">
                <el-button
                    type="primary"
                    size="small"
                    @click.stop="handleViewDetail(product)"
                    class="detail-btn"
                >
                  查看详情
                </el-button>
                <el-button
                    type="success"
                    size="small"
                    :disabled="product.status !== 1 || product.stockQuantity === 0"
                    @click.stop="handleAddToCart(product)"
                    class="cart-btn"
                >
                  <el-icon><ShoppingCart /></el-icon>
                  购物车
                </el-button>
              </div>
            </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[20, 40, 60]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
      />
    </div>

    <!-- 回到顶部 -->
    <el-backtop :right="40" :bottom="40" />

    <!-- 拖拽购物车标志 -->
    <transition name="fade">
      <div 
          v-if="isDragging" 
          class="drag-cart-icon"
          @dragover.prevent
          @drop="handleDrop"
          @dragenter="handleDragEnter"
          @dragleave="handleDragLeave"
      >
        <div class="cart-icon-wrapper" :class="{ 'drag-over': isDragOver }">
          <el-icon class="cart-icon"><ShoppingCart /></el-icon>
          <span class="cart-text">拖到此处加入购物车</span>
        </div>
      </div>
    </transition>

    <!-- 商品详情弹窗 -->
    <el-dialog v-model="detailVisible" :title="currentProduct?.productName" width="90%" top="5vh">
      <div v-if="currentProduct" class="product-detail-modal">
        <el-row :gutter="30">
          <el-col :span="12">
            <div class="detail-image-section">
              <img
                  class="main-image"
                  :src="getCategoryImage(currentProduct.category, currentProduct)"
                  :alt="getCategoryChineseName(currentProduct.category)"
                  @error="handleImageError"
              />
            </div>
          </el-col>
          <el-col :span="12">
            <div class="detail-info-section">
              <h1 class="detail-title">{{ currentProduct.productName }}</h1>

              <div class="detail-meta">
                <div class="meta-item">
                  <span class="label">分类：</span>
                  <span class="value">{{ getCategoryChineseName(currentProduct.category) }}</span>
                </div>
                <div class="meta-item">
                  <span class="label">品牌：</span>
                  <span class="value">{{ currentProduct.brand }}</span>
                </div>
                <div class="meta-item">
                  <span class="label">型号：</span>
                  <span class="value">{{ currentProduct.model }}</span>
                </div>
              </div>

              <div class="price-section">
                <span class="price-label">价格：</span>
                <span class="price">¥{{ currentProduct.price }}</span>
              </div>

              <div class="stock-section">
                <span class="stock-label">库存：</span>
                <span class="stock" :class="{ 'low-stock': currentProduct.stockQuantity < 10 }">
                  {{ currentProduct.stockQuantity }} 件
                </span>
                <el-tag v-if="currentProduct.stockQuantity < 10" type="warning" size="small">库存紧张</el-tag>
              </div>

              <div class="status-section">
                <span class="status-label">状态：</span>
                <el-tag :type="currentProduct.status === 1 ? 'success' : 'danger'">
                  {{ currentProduct.status === 1 ? '在售' : '已下架' }}
                </el-tag>
              </div>

              <div class="action-buttons">
                <el-button
                    type="primary"
                    size="large"
                    :disabled="currentProduct.status !== 1 || currentProduct.stockQuantity === 0"
                    @click="handleAddToCart(currentProduct)"
                >
                  <el-icon><ShoppingCart /></el-icon>
                  加入购物车
                </el-button>
                <el-button type="success" size="large">
                  <el-icon><Wallet /></el-icon>
                  立即购买
                </el-button>
              </div>
            </div>
          </el-col>
        </el-row>

        <el-tabs v-model="activeTab" class="detail-tabs">
          <el-tab-pane label="商品描述" name="description">
            <div class="tab-content">
              <div v-if="currentProduct.description" v-html="currentProduct.description"></div>
              <div v-else class="no-content">暂无商品描述</div>
            </div>
          </el-tab-pane>
          <el-tab-pane label="规格参数" name="specifications">
            <div class="tab-content">
              <div v-if="currentProduct.specifications" v-html="currentProduct.specifications"></div>
              <div v-else class="no-content">暂无规格参数</div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </el-dialog>
  </div>
</template>

<script setup name="ProductBrowse">
import { listProducts } from "@/api/manage/products.js"
import { addToCart } from "@/api/manage/items.js"
import { Search, ShoppingCart, Wallet } from '@element-plus/icons-vue'
import useUserStore from '@/store/modules/user'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()

const productsList = ref([])
const categoryOptions = ref([])
const brandOptions = ref([])
const loading = ref(true)
const total = ref(0)
const detailVisible = ref(false)
const currentProduct = ref(null)
const activeTab = ref('description')
const isDragging = ref(false)
const isDragOver = ref(false)
const draggedProduct = ref(null)

// 图片缓存
const imageCache = ref(new Map())

// 轮播图商品列表（显示排序后的前10个商品）
const carouselProducts = computed(() => {
  // 使用排序后的商品列表
  const sortedList = sortedProductsList.value
  
  if (!sortedList || sortedList.length === 0) {
    return []
  }
  
  // 只显示上架且有库存的商品
  const availableProducts = sortedList.filter(
    product => product.status === 1 && product.stockQuantity > 0
  )
  
  // 取前10个商品（已经按照用户选择的排序方式排序）
  return availableProducts.slice(0, 10)
})

// 分类中英文映射
const categoryMap = {
  'desktop': '台式机',
  'laptop': '笔记本电脑',
  'monitor': '显示屏',
  'keyboard': '键盘',
  'mouse': '鼠标'
}

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 20,
    productName: null,
    category: null,
    brand: null,
    status: 1, // 只显示上架商品
    sort: ''
  }
})

const { queryParams } = toRefs(data)

/** 查询商品列表 */
function getList() {
  loading.value = true
  listProducts(queryParams.value).then(response => {
    productsList.value = response.rows
    total.value = response.total
    loading.value = false

    // 提取分类和品牌选项
    extractOptions(response.rows)
  }).catch(() => {
    loading.value = false
  })
}

/** 计算排序后的商品列表 */
const sortedProductsList = computed(() => {
  if (!productsList.value.length) return []

  let sortedList = [...productsList.value]

  switch (queryParams.value.sort) {
    case 'price_asc':
      // 价格从低到高
      sortedList.sort((a, b) => parseFloat(a.price) - parseFloat(b.price))
      break
    case 'price_desc':
      // 价格从高到低
      sortedList.sort((a, b) => parseFloat(b.price) - parseFloat(a.price))
      break
    case 'newest':
      // 最新上架（按创建时间倒序）
      sortedList.sort((a, b) => new Date(b.createTime) - new Date(a.createTime))
      break
    default:
      // 默认排序（按创建时间倒序）
      sortedList.sort((a, b) => new Date(b.createTime) - new Date(a.createTime))
      break
  }

  return sortedList
})

/** 从商品数据中提取分类和品牌选项 */
function extractOptions(products) {
  const categories = new Set()
  const brands = new Set()

  products.forEach(product => {
    if (product.category) {
      categories.add(product.category)
    }
    if (product.brand) {
      brands.add(product.brand)
    }
  })

  categoryOptions.value = Array.from(categories)
  brandOptions.value = Array.from(brands)
}

/** 获取商品图片路径（优先使用自定义图片） */
function getCategoryImage(category, product = null) {
  // 如果有商品对象且存在自定义图片，优先使用自定义图片
  if (product && product.images && product.images.trim() !== '') {
    // 检查是否是base64格式
    if (product.images.startsWith('data:image/') || product.images.startsWith('/9j/') || product.images.startsWith('iVBORw0KGgo')) {
      return product.images
    }
    // 如果是路径，直接返回
    return product.images
  }

  // 如果没有自定义图片，使用分类默认图片
  if (!category) {
    return '/images/category/default.png'
  }

  // 检查缓存
  if (imageCache.value.has(category)) {
    return imageCache.value.get(category)
  }

  let imagePath = ''

  // 根据英文分类名称直接映射图片
  switch (category) {
    case 'desktop':
      imagePath = '/images/category/desktop.png'
      break
    case 'laptop':
      imagePath = '/images/category/laptop.png'
      break
    case 'monitor':
      imagePath = '/images/category/monitor.png'
      break
    case 'keyboard':
      imagePath = '/images/category/keyboard.png'
      break
    case 'mouse':
      imagePath = '/images/category/mouse.png'
      break
    case 'headset':
      imagePath = '/images/category/headset.png'
      break
    default:
      imagePath = '/images/category/default.png'
  }

  // 缓存图片路径
  imageCache.value.set(category, imagePath)

  return imagePath
}

/** 获取分类中文名称 */
function getCategoryChineseName(category) {
  return categoryMap[category] || category
}

/** 图片加载失败处理 */
function handleImageError(event) {
  const target = event.target
  // 防止无限循环
  if (target.src.includes('default.png')) {
    return
  }

  // 设置默认图片
  target.src = '/images/category/default.png'
  target.onerror = null // 防止默认图片也加载失败时的无限循环
}

/** 预加载图片 */
function preloadImages() {
  const imagesToPreload = [
    '/images/category/desktop.png',
    '/images/category/laptop.png',
    '/images/category/monitor.png',
    '/images/category/keyboard.png',
    '/images/category/mouse.png',
    '/images/category/default.png'
  ]

  imagesToPreload.forEach(src => {
    const img = new Image()
    img.src = src
  })
}

/** 分类切换 */
function handleCategoryChange(category) {
  queryParams.value.category = category
  queryParams.value.pageNum = 1
  getList()
}

/** 排序方式改变 */
function handleSortChange() {
  // 排序在前端处理，不需要重新请求数据
  // 直接使用 computed 属性 sortedProductsList 会自动更新
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 页数改变 */
function handlePageChange(page) {
  queryParams.value.pageNum = page
  getList()
}

/** 每页条数改变 */
function handleSizeChange(size) {
  queryParams.value.pageSize = size
  queryParams.value.pageNum = 1
  getList()
}

/** 查看商品详情 */
function handleViewDetail(product) {
  currentProduct.value = product
  detailVisible.value = true
}

/** 开始拖拽 */
function handleDragStart(product, event) {
  // 检查商品是否可以添加到购物车
  if (product.status !== 1 || product.stockQuantity === 0) {
    event.preventDefault()
    return
  }
  
  draggedProduct.value = product
  isDragging.value = true
  
  // 设置拖拽数据
  event.dataTransfer.effectAllowed = 'move'
  event.dataTransfer.setData('productId', product.productId.toString())
  event.dataTransfer.setData('application/json', JSON.stringify(product))
}

/** 结束拖拽 */
function handleDragEnd(event) {
  // 检查是否成功放置到购物车
  // 如果没有，延迟隐藏以允许drop事件完成
  setTimeout(() => {
    if (event.dataTransfer.dropEffect !== 'move') {
      isDragging.value = false
      isDragOver.value = false
      draggedProduct.value = null
    }
  }, 100)
}

/** 拖拽进入购物车区域 */
function handleDragEnter(event) {
  event.preventDefault()
  isDragOver.value = true
}

/** 拖拽离开购物车区域 */
function handleDragLeave() {
  isDragOver.value = false
}

/** 拖拽放置到购物车 */
async function handleDrop(event) {
  event.preventDefault()
  event.stopPropagation()
  isDragOver.value = false
  
  if (!draggedProduct.value) {
    // 尝试从dataTransfer获取数据
    const productId = event.dataTransfer.getData('productId')
    if (productId) {
      const product = productsList.value.find(p => p.productId.toString() === productId)
      if (product) {
        await handleAddToCart(product)
      }
    }
  } else {
    // 调用添加购物车函数
    await handleAddToCart(draggedProduct.value)
  }
  
  // 重置拖拽状态
  setTimeout(() => {
    isDragging.value = false
    draggedProduct.value = null
  }, 200)
}

/** 加入购物车 - 修复版本 */
async function handleAddToCart(product) {
  try {
    // 检查用户是否登录
    if (!userStore.id) {
      proxy.$modal.msgError('请先登录后再添加购物车')
      return
    }

    // 检查商品状态
    if (product.status !== 1) {
      proxy.$modal.msgError('该商品已下架，无法加入购物车')
      return
    }

    if (product.stockQuantity === 0) {
      proxy.$modal.msgError('该商品库存不足，无法加入购物车')
      return
    }

    // 构造购物车数据（确保userId是数字类型）
    const cartData = {
      userId: Number(userStore.id) || parseInt(userStore.id),
      productId: product.productId,
      quantity: 1 // 默认数量为1
    }

    console.log('添加购物车数据:', cartData)

    // 调用API添加购物车（使用addToCart接口，包含完整的业务逻辑）
    const response = await addToCart(cartData)

    if (response.code === 200) {
      proxy.$modal.msgSuccess(`已添加 ${product.productName} 到购物车`)
    } else {
      proxy.$modal.msgError(response.msg || '添加购物车失败')
    }
  } catch (error) {
    console.error('添加购物车失败:', error)
    proxy.$modal.msgError('添加购物车失败，请稍后重试')
  }
}

// 在组件挂载时预加载图片
onMounted(() => {
  getList()
  preloadImages()
})
</script>

<style scoped>
.product-browse-page {
  padding: 20px;
  background: #f5f7fa;
  min-height: calc(100vh - 84px);
}

.category-filter {
  background: white;
  padding: 20px;
  border-radius: 8px;
  margin-bottom: 20px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.filter-title {
  font-size: 16px;
  font-weight: bold;
  margin-bottom: 15px;
  color: #303133;
}

.category-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.category-tag {
  cursor: pointer;
  transition: all 0.3s;
  padding: 8px 16px;
}

.category-tag:hover {
  transform: translateY(-2px);
}

.search-sort-area {
  background: white;
  padding: 20px;
  border-radius: 8px;
  margin-bottom: 20px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.products-grid {
  min-height: 500px;
}

.product-item {
  margin-bottom: 20px;
}

.product-card {
  border-radius: 8px;
  overflow: hidden;
  transition: all 0.3s ease;
  height: 100%;
  border: none;
}

.product-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.15);
}

.product-image-container {
  position: relative;
  height: 200px;
  overflow: hidden;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #f8f9fa;
}

.product-image {
  width: 100%;
  height: 100%;
  object-fit: contain;
  transition: transform 0.3s ease;
  padding: 20px;
}

.product-card:hover .product-image {
  transform: scale(1.05);
}

.product-badges {
  position: absolute;
  top: 10px;
  right: 10px;
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.product-info {
  padding: 15px;
}

.product-category {
  font-size: 12px;
  color: #409eff;
  margin-bottom: 5px;
  font-weight: bold;
}

.product-name {
  font-size: 14px;
  font-weight: 600;
  margin-bottom: 8px;
  line-height: 1.4;
  height: 40px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  color: #303133;
}

.product-spec {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #909399;
  margin-bottom: 10px;
}

.product-price-section {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.current-price {
  font-size: 18px;
  font-weight: bold;
  color: #ff5000;
}

.stock-info {
  font-size: 12px;
  color: #909399;
}

.product-actions {
  display: flex;
  gap: 8px;
}

.detail-btn, .cart-btn {
  flex: 1;
}

.empty-state {
  text-align: center;
  padding: 60px 0;
}

.pagination-container {
  display: flex;
  justify-content: center;
  margin-top: 30px;
  padding: 20px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

/* 商品详情弹窗样式 */
.product-detail-modal {
  max-height: 70vh;
  overflow-y: auto;
}

.detail-image-section {
  text-align: center;
  background: #f8f9fa;
  border-radius: 8px;
  padding: 20px;
  display: flex;
  justify-content: center;
  align-items: center;
  height: 400px;
}

.main-image {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.detail-info-section {
  padding: 0 20px;
}

.detail-title {
  font-size: 24px;
  font-weight: bold;
  margin-bottom: 20px;
  color: #303133;
}

.detail-meta {
  margin-bottom: 20px;
}

.meta-item {
  margin-bottom: 10px;
  display: flex;
}

.meta-item .label {
  color: #606266;
  width: 60px;
}

.meta-item .value {
  color: #303133;
  font-weight: 500;
}

.price-section {
  margin: 25px 0;
  padding: 15px;
  background: #f8f9fa;
  border-radius: 6px;
}

.price-label {
  font-size: 16px;
  color: #606266;
}

.price {
  font-size: 28px;
  font-weight: bold;
  color: #ff5000;
  margin-left: 10px;
}

.stock-section, .status-section {
  margin-bottom: 15px;
  display: flex;
  align-items: center;
}

.stock-label, .status-label {
  color: #606266;
  width: 60px;
}

.low-stock {
  color: #e6a23c;
  font-weight: bold;
}

.action-buttons {
  margin-top: 30px;
  display: flex;
  gap: 15px;
}

.detail-tabs {
  margin-top: 30px;
}

.tab-content {
  padding: 20px;
  background: #f8f9fa;
  border-radius: 6px;
  min-height: 200px;
}

.no-content {
  text-align: center;
  color: #909399;
  font-style: italic;
  padding: 40px 0;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .product-item {
    margin-bottom: 15px;
  }

  .category-tags {
    justify-content: center;
  }

  .search-sort-area .el-row {
    flex-direction: column;
  }

  .search-sort-area .el-col {
    margin-bottom: 10px;
  }

  .action-buttons {
    flex-direction: column;
  }

  .detail-image-section {
    height: 300px;
  }
}

/* 拖拽购物车图标样式 */
.drag-cart-icon {
  position: fixed;
  bottom: 60px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 9999;
  pointer-events: auto;
}

.fade-enter-active {
  animation: slideUp 0.3s ease-out;
}

.fade-leave-active {
  animation: slideDown 0.3s ease-out;
}

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateX(-50%) translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateX(-50%) translateY(0);
  }
}

@keyframes slideDown {
  from {
    opacity: 1;
    transform: translateX(-50%) translateY(0);
  }
  to {
    opacity: 0;
    transform: translateX(-50%) translateY(20px);
  }
}

.cart-icon-wrapper {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #409eff 0%, #66b1ff 100%);
  border-radius: 50%;
  width: 80px;
  height: 80px;
  box-shadow: 0 4px 20px rgba(64, 158, 255, 0.4);
  transition: all 0.3s ease;
  cursor: pointer;
}

.cart-icon-wrapper:hover,
.cart-icon-wrapper.drag-over {
  transform: scale(1.1);
  box-shadow: 0 6px 30px rgba(64, 158, 255, 0.6);
  background: linear-gradient(135deg, #66b1ff 0%, #409eff 100%);
}

.cart-icon {
  font-size: 36px;
  color: white;
  margin-bottom: 4px;
}

.cart-text {
  font-size: 11px;
  color: white;
  text-align: center;
  font-weight: 500;
  white-space: nowrap;
  margin-top: 2px;
}

/* 拖拽区域样式 */
.product-draggable-area {
  cursor: grab;
  position: relative;
}

.product-draggable-area:active {
  cursor: grabbing;
}

.product-draggable-area img {
  user-select: none;
  -webkit-user-drag: none;
  pointer-events: none;
}

/* 确保按钮可以点击 */
.product-actions button {
  pointer-events: auto;
}

/* 商品轮播图样式 */
.product-carousel-area {
  background: white;
  padding: 20px;
  border-radius: 8px;
  margin-bottom: 20px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.carousel-item-content {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.carousel-item-content[draggable="true"] {
  cursor: grab;
}

.carousel-item-content[draggable="true"]:active {
  cursor: grabbing;
}

.carousel-product-info {
  display: flex;
  align-items: center;
  gap: 40px;
  width: 100%;
  max-width: 900px;
  padding: 20px;
}

.carousel-product-image {
  flex-shrink: 0;
  width: 200px;
  height: 200px;
  background: #f8f9fa;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.carousel-product-image img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  padding: 20px;
}

.carousel-product-details {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.carousel-product-category {
  font-size: 14px;
  color: #409eff;
  font-weight: bold;
}

.carousel-product-name {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  margin: 0;
  line-height: 1.4;
}

.carousel-product-spec {
  display: flex;
  gap: 20px;
  font-size: 14px;
  color: #909399;
}

.carousel-product-price {
  margin-top: 8px;
}

.carousel-price-label {
  font-size: 16px;
  color: #606266;
}

.carousel-price {
  font-size: 28px;
  font-weight: bold;
  color: #ff5000;
  margin-left: 8px;
}

.carousel-product-stock {
  font-size: 14px;
  color: #606266;
}

.carousel-stock-label {
  color: #606266;
}

.carousel-stock {
  color: #303133;
  font-weight: 500;
  margin-left: 8px;
}

.carousel-product-actions {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}

/* 轮播图响应式设计 */
@media (max-width: 768px) {
  .carousel-product-info {
    flex-direction: column;
    gap: 20px;
    text-align: center;
  }

  .carousel-product-image {
    width: 150px;
    height: 150px;
  }

  .carousel-product-name {
    font-size: 20px;
  }

  .carousel-product-actions {
    justify-content: center;
  }
}
</style>