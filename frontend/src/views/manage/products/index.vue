<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="商品名称" prop="productName">
        <el-input
            v-model="queryParams.productName"
            placeholder="请输入商品名称"
            clearable
            @keyup.enter="handleQuery"
            style="width: 200px"
        />
      </el-form-item>
      <el-form-item label="商品分类" prop="category">
        <el-select
            v-model="queryParams.category"
            placeholder="请选择分类"
            clearable
            style="width: 180px"
            @change="handleQuery"
        >
          <el-option label="全部分类" value="" />
          <el-option
              v-for="category in enabledCategoryOptions"
              :key="category.categoryCode"
              :label="category.categoryName"
              :value="category.categoryCode"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="品牌" prop="brand">
        <el-input
            v-model="queryParams.brand"
            placeholder="请输入品牌"
            clearable
            @keyup.enter="handleQuery"
            style="width: 150px"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select
            v-model="queryParams.status"
            placeholder="商品状态"
            clearable
            style="width: 120px"
            @change="handleQuery"
        >
          <el-option label="全部状态" value="" />
          <el-option label="上架" value="1" />
          <el-option label="下架" value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 分类筛选提示 -->
    <div v-if="currentCategoryName" class="category-filter-tip">
      <el-alert
          :title="`当前筛选分类：${currentCategoryName}`"
          type="info"
          :closable="false"
          show-icon
          style="margin-bottom: 15px;"
      >
        <template #append>
          <el-button type="primary" text @click="clearCategoryFilter">清除分类筛选</el-button>
        </template>
      </el-alert>
    </div>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
            type="primary"
            plain
            icon="Plus"
            @click="handleAdd"

        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
            type="success"
            plain
            icon="Edit"
            :disabled="single"
            @click="handleUpdate"

        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
            type="danger"
            plain
            icon="Delete"
            :disabled="multiple"
            @click="handleDelete"

        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
            type="warning"
            plain
            icon="Download"
            @click="handleExport"

        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="productsList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <!-- 商品序号列 -->
      <el-table-column label="商品序号" align="center" width="80">
        <template #default="scope">
          {{ getProductIndex(scope.$index) }}
        </template>
      </el-table-column>
      <el-table-column label="商品ID" align="center" prop="productId" v-if="false" />
      <el-table-column label="商品图片" align="center" width="100">
        <template #default="scope">
          <div class="category-image-container">
            <img
                :src="getCategoryImage(scope.row.category, scope.row)"
                :alt="getCategoryName(scope.row.category)"
                class="category-image"
                @error="handleImageError($event, scope.row.category)"
            />
          </div>
        </template>
      </el-table-column>
      <el-table-column label="商品名称" align="center" prop="productName" show-overflow-tooltip />
      <el-table-column label="商品分类" align="center" prop="category">
        <template #default="scope">
          <span :class="{'disabled-category': isCategoryDisabled(scope.row.category)}">
            {{ getCategoryName(scope.row.category) }}
            <el-tag v-if="isCategoryDisabled(scope.row.category)" type="danger" size="small" style="margin-left: 5px;">
              分类已禁用
            </el-tag>
          </span>
        </template>
      </el-table-column>
      <el-table-column label="品牌" align="center" prop="brand" />
      <el-table-column label="型号" align="center" prop="model" />
      <el-table-column label="价格" align="center" prop="price">
        <template #default="scope">
          ¥{{ scope.row.price }}
        </template>
      </el-table-column>
      <el-table-column label="库存数量" align="center" prop="stockQuantity" />
      <el-table-column label="状态" align="center" prop="status">
        <template #default="scope">
          <el-tag :type="getStatusType(scope.row.status)">
            {{ getStatusText(scope.row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="200">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" >修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" >删除</el-button>
          <el-button
              link
              :type="getActionButtonType(scope.row.status)"
              :icon="getActionButtonIcon(scope.row.status)"
              @click="handleToggleStatus(scope.row)"
          >
            {{ getActionButtonText(scope.row.status) }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
        v-show="total>0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
    />

    <!-- 添加或修改商品对话框 -->
    <el-dialog :title="title" v-model="open" width="600px" append-to-body>
      <!-- 步骤条（仅新增时显示） -->
      <el-steps v-if="form.productId == null" :active="activeStep" finish-status="success" style="margin-bottom: 30px;">
        <el-step title="基本信息" />
        <el-step title="详细信息" />
        <el-step title="状态设置" />
      </el-steps>

      <el-form ref="productsRef" :model="form" :rules="rules" label-width="80px">
        <!-- 第一步：基本信息 -->
        <div v-show="activeStep === 0 || form.productId != null">
          <el-row>
            <el-col :span="12">
              <el-form-item label="商品名称" prop="productName">
                <el-input v-model="form.productName" placeholder="请输入商品名称" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="商品分类" prop="category">
                <el-select v-model="form.category" placeholder="请选择商品分类" style="width: 100%">
                  <el-option
                      v-for="category in enabledCategoryOptions"
                      :key="category.categoryCode"
                      :label="category.categoryName"
                      :value="category.categoryCode"
                  />
                </el-select>
                <div v-if="form.category && isCategoryDisabled(form.category)" class="el-form-item__error">
                  注意：当前选择的分类已被禁用，建议选择其他启用的分类
                </div>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row>
            <el-col :span="12">
              <el-form-item label="品牌" prop="brand">
                <el-input v-model="form.brand" placeholder="请输入品牌" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="型号" prop="model">
                <el-input v-model="form.model" placeholder="请输入型号" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row>
            <el-col :span="12">
              <el-form-item label="价格" prop="price">
                <el-input v-model.number="form.price" placeholder="请输入价格" type="number" min="0">
                  <template #append>¥</template>
                </el-input>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="库存" prop="stockQuantity">
                <el-input v-model.number="form.stockQuantity" placeholder="请输入库存数量" type="number" min="0" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <!-- 第二步：详细信息 -->
        <div v-show="activeStep === 1 || form.productId != null">
          <el-form-item label="商品描述" prop="description">
            <el-input v-model="form.description" type="textarea" placeholder="请输入商品描述" :rows="3" />
          </el-form-item>
          <el-form-item label="规格参数" prop="specifications">
            <el-input v-model="form.specifications" type="textarea" placeholder="请输入规格参数" :rows="3" />
          </el-form-item>
          
          <!-- 切换图片（仅修改时显示） -->
          <el-form-item v-if="form.productId != null" label="商品图片">
            <div class="change-image-section">
              <el-button 
                  type="primary" 
                  size="default"
                  icon="Picture"
                  @click="handleChangeImage"
              >
                切换图片
              </el-button>
              
              <!-- 当前图片预览 -->
              <div class="current-image-preview">
                <div class="image-preview-wrapper">
                  <img 
                      :src="getCurrentImagePreview()" 
                      alt="当前商品图片" 
                      class="preview-image" 
                  />
                  <button 
                      type="button"
                      class="remove-image-btn"
                      @click="removeCurrentImage"
                      v-if="form.images"
                      title="删除图片"
                  >
                    ×
                  </button>
                </div>
                <div class="image-tip">
                  <span v-if="form.images">已设置自定义图片</span>
                  <span v-else>使用默认分类图片</span>
                </div>
              </div>
              
              <!-- 隐藏的文件输入 -->
              <input
                  ref="changeImageInputRef"
                  type="file"
                  accept="image/*"
                  style="display: none"
                  @change="handleChangeImageSelect"
              />
            </div>
          </el-form-item>
        </div>

        <!-- 第三步：状态设置 -->
        <div v-show="activeStep === 2 || form.productId != null">
          <el-form-item label="状态" prop="status">
            <el-radio-group v-model="form.status">
              <el-radio :label="1">上架</el-radio>
              <el-radio :label="0">下架</el-radio>
            </el-radio-group>
          </el-form-item>
          
          <!-- 图片选择（仅新增时显示） -->
          <el-form-item v-if="form.productId == null" label="图片选择">
            <div class="custom-image-section">
              <el-button 
                  type="primary" 
                  size="default"
                  icon="Picture"
                  @click="handleNeedCustomImage"
              >
                修改图片
              </el-button>
              
              <!-- 图片预览区域（始终显示，默认显示分类图片） -->
              <div class="image-preview-container">
                <div class="image-preview-wrapper">
                  <img 
                      :src="getNewProductImagePreview()" 
                      alt="商品图片预览" 
                      class="preview-image" 
                  />
                  <button 
                      type="button"
                      class="remove-image-btn"
                      @click="removeCustomImage"
                      v-if="customImagePreview"
                      title="删除图片"
                  >
                    ×
                  </button>
                </div>
                <div class="image-tip">
                  <span v-if="customImagePreview">已设置自定义图片</span>
                  <span v-else>使用默认分类图片</span>
                </div>
              </div>
              
              <!-- 隐藏的文件输入 -->
              <input
                  ref="fileInputRef"
                  type="file"
                  accept="image/*"
                  style="display: none"
                  @change="handleFileSelect"
              />
            </div>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button v-if="form.productId == null && activeStep > 0" @click="prevStep">上一步</el-button>
          <el-button v-if="form.productId == null && activeStep < 2" type="primary" @click="nextStep">下一步</el-button>
          <el-button v-if="form.productId == null && activeStep === 2" type="primary" @click="submitForm">确 定</el-button>
          <el-button v-if="form.productId != null" type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Products">
import {
  listProducts,
  getProducts,
  delProducts,
  addProducts,
  updateProducts,
  shelfProduct,
  unshelfProduct
} from "@/api/manage/products"
import { getEnabledCategories, listCategory } from "@/api/manage/category"
import { useRoute, useRouter } from 'vue-router'
import { nextTick } from 'vue'

const { proxy } = getCurrentInstance()
const route = useRoute()
const router = useRouter()

const productsList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const customImagePreview = ref(null)
const fileInputRef = ref(null)
const customImageFile = ref(null)
const changeImageInputRef = ref(null)
const currentImagePreview = ref(null)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const enabledCategoryOptions = ref([])
const allCategoryOptions = ref([])
const currentCategoryName = ref("")
const activeStep = ref(0) // 步骤条当前步骤

// 图片缓存，避免重复加载
const imageCache = ref(new Map())

// 分类映射缓存
const categoryMap = ref(new Map())
const categoryStatusMap = ref(new Map())

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    productName: null,
    category: null,
    brand: null,
    model: null,
    price: null,
    stockQuantity: null,
    status: null,
  },
  rules: {
    productName: [
      { required: true, message: "商品名称不能为空", trigger: "blur" }
    ],
    category: [
      { required: true, message: "商品分类不能为空", trigger: "change" }
    ],
    brand: [
      { required: true, message: "品牌不能为空", trigger: "blur" }
    ],
    price: [
      { required: true, message: "价格不能为空", trigger: "blur" },
      {
        validator: (rule, value, callback) => {
          if (value === '' || value === null || value === undefined) {
            callback(new Error('价格不能为空'))
          } else if (isNaN(value)) {
            callback(new Error('价格必须是数字'))
          } else if (value < 0) {
            callback(new Error('价格必须大于等于0'))
          } else {
            callback()
          }
        },
        trigger: "blur"
      }
    ],
    stockQuantity: [
      { required: true, message: "库存数量不能为空", trigger: "blur" },
      {
        validator: (rule, value, callback) => {
          if (value === '' || value === null || value === undefined) {
            callback(new Error('库存数量不能为空'))
          } else if (isNaN(value)) {
            callback(new Error('库存数量必须是数字'))
          } else if (value < 0) {
            callback(new Error('库存数量必须大于等于0'))
          } else {
            callback()
          }
        },
        trigger: "blur"
      }
    ]
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 查询商品列表 */
function getList() {
  loading.value = true
  listProducts(queryParams.value).then(response => {
    productsList.value = response.rows
    total.value = response.total
    loading.value = false
  }).catch(error => {
    console.error('获取商品列表失败:', error);
    loading.value = false
  })
}

/** 获取分类列表 */
function getCategoryList() {
  // 获取所有分类（包括启用的和禁用的）
  listCategory({}).then(response => {
    allCategoryOptions.value = response.rows || []

    // 构建分类映射和状态映射
    categoryMap.value.clear()
    categoryStatusMap.value.clear()

    allCategoryOptions.value.forEach(category => {
      categoryMap.value.set(category.categoryCode, category.categoryName)
      categoryStatusMap.value.set(category.categoryCode, category.status)
    })

    // 检查路由参数并设置分类筛选
    checkRouteParams()
  }).catch(error => {
    console.error('获取所有分类列表失败:', error)
    proxy.$modal.msgError("获取分类列表失败")
    // 即使分类列表获取失败，也要加载商品列表
    getList()
  })

  // 获取启用的分类用于下拉选项
  getEnabledCategories().then(response => {
    enabledCategoryOptions.value = response.data || []
  }).catch(error => {
    console.error('获取启用分类列表失败:', error)
  })
}

/** 检查分类是否被禁用 */
function isCategoryDisabled(categoryCode) {
  if (!categoryCode) return false
  const status = categoryStatusMap.value.get(categoryCode)
  return status === 0 // 0表示禁用
}

/** 检查路由参数并设置分类筛选 */
function checkRouteParams() {
  const categoryFromRoute = route.query.category
  const categoryNameFromRoute = route.query.categoryName

  console.log('检查路由参数:', { categoryFromRoute, categoryNameFromRoute })

  if (categoryFromRoute && categoryFromRoute !== queryParams.value.category) {
    queryParams.value.category = categoryFromRoute
    currentCategoryName.value = categoryNameFromRoute || getCategoryName(categoryFromRoute)

    console.log('设置分类筛选:', queryParams.value.category, currentCategoryName.value)

    // 自动执行搜索
    handleQuery()
  } else if (!categoryFromRoute && queryParams.value.category) {
    // 如果路由中没有分类参数但当前有分类筛选，清除筛选
    clearCategoryFilter()
  } else {
    // 如果没有路由参数且没有分类筛选，直接加载商品列表
    getList()
  }
}

/** 清除分类筛选 */
function clearCategoryFilter() {
  queryParams.value.category = null
  currentCategoryName.value = ""
  handleQuery()

  // 清除URL中的分类参数
  router.replace({
    path: route.path,
    query: { ...route.query, category: undefined, categoryName: undefined }
  })
}

/** 根据分类代码获取分类名称 */
function getCategoryName(categoryCode) {
  if (!categoryCode) return '未分类'
  return categoryMap.value.get(categoryCode) || categoryCode
}

/** 计算商品序号 */
function getProductIndex(index) {
  // 序号 = (当前页码 - 1) * 每页大小 + 当前行索引 + 1
  return (queryParams.value.pageNum - 1) * queryParams.value.pageSize + index + 1;
}

/** 获取分类图片路径 */
function getCategoryImage(categoryCode, product = null) {
  // 如果有商品对象且存在自定义图片，优先使用自定义图片
  if (product && product.images != null && product.images !== '' && String(product.images).trim() !== '') {
    const imagesStr = String(product.images).trim()
    // 检查是否是base64格式
    if (imagesStr.startsWith('data:image/') || imagesStr.startsWith('/9j/') || imagesStr.startsWith('iVBORw0KGgo')) {
      return imagesStr
    }
    // 如果是路径，直接返回
    if (imagesStr.startsWith('/') || imagesStr.startsWith('http://') || imagesStr.startsWith('https://')) {
      return imagesStr
    }
    // 如果看起来像base64但不以常见前缀开头，也返回
    return imagesStr
  }

  // 如果没有自定义图片（images 为 null、空字符串或不存在），使用分类默认图片
  if (!categoryCode) {
    const defaultImage = '/images/category/default.png'
    return defaultImage
  }

  // 检查缓存
  if (imageCache.value.has(categoryCode)) {
    return imageCache.value.get(categoryCode)
  }

  let imagePath = ''

  // 根据分类代码映射图片
  // 这里可以根据实际的分类代码来映射不同的图片
  // 如果没有特定分类的图片，就使用默认图片
  const categoryName = getCategoryName(categoryCode).toLowerCase()

  if (categoryName.includes('台式机') || categoryName.includes('desktop')) {
    imagePath = '/images/category/desktop.png'
  } else if (categoryName.includes('笔记本') || categoryName.includes('laptop')) {
    imagePath = '/images/category/laptop.png'
  } else if (categoryName.includes('显示屏') || categoryName.includes('monitor')) {
    imagePath = '/images/category/monitor.png'
  } else if (categoryName.includes('键盘') || categoryName.includes('keyboard')) {
    imagePath = '/images/category/keyboard.png'
  } else if (categoryName.includes('鼠标') || categoryName.includes('mouse')) {
    imagePath = '/images/category/mouse.png'
  } else if (categoryName.includes('耳机') || categoryName.includes('headset')) {
    imagePath = '/images/category/headset.png'
  } else {
    imagePath = '/images/category/default.png'
  }

  // 缓存图片路径
  imageCache.value.set(categoryCode, imagePath)

  return imagePath
}

/** 图片加载失败处理 */
function handleImageError(event, categoryCode) {
  console.log(`图片加载失败，分类: ${categoryCode}`, event)

  const target = event.target
  // 防止无限循环
  if (target.src.includes('default.png')) {
    return
  }

  // 设置默认图片
  target.src = '/images/category/default.png'
  target.onerror = null // 防止默认图片也加载失败时的无限循环

  // 更新缓存
  imageCache.value.set(categoryCode, '/images/category/default.png')
}

/** 预加载图片 */
function preloadImages() {
  const imagesToPreload = [
    '/images/category/desktop.png',
    '/images/category/laptop.png',
    '/images/category/monitor.png',
    '/images/category/keyboard.png',
    '/images/category/mouse.png',
    '/images/category/headset.png',
    '/images/category/default.png'
  ]

  imagesToPreload.forEach(src => {
    const img = new Image()
    img.src = src
  })
}

/** 获取状态文本 */
function getStatusText(status) {
  // 兼容数字和字符串
  if (status == 1) return '上架';
  if (status == 0) return '下架';
  return `未知(${status})`;
}

/** 获取状态标签类型 */
function getStatusType(status) {
  if (status == 1) return 'success';
  if (status == 0) return 'danger';
  return 'info';
}

/** 获取操作按钮文本 */
function getActionButtonText(status) {
  if (status == 1) return '下架';
  if (status == 0) return '上架';
  return '未知';
}

/** 获取操作按钮类型 */
function getActionButtonType(status) {
  if (status == 1) return 'warning';
  if (status == 0) return 'success';
  return 'info';
}

/** 获取操作按钮图标 */
function getActionButtonIcon(status) {
  if (status == 1) return 'Bottom';
  if (status == 0) return 'Top';
  return 'QuestionFilled';
}

// 取消按钮
function cancel() {
  open.value = false
  reset()
}

/** 需要自定义图片 */
function handleNeedCustomImage() {
  proxy.$modal.msgSuccess('建议选择一个比例为16:9 或 4:3的图片')
  // 延迟触发文件选择器，确保DOM已经渲染
  setTimeout(() => {
    nextTick(() => {
      if (fileInputRef.value) {
        fileInputRef.value.click()
      }
    })
  }, 300)
}

/** 不需要自定义图片 */
function handleNoCustomImage() {
  // 清除已选择的图片
  customImagePreview.value = null
  customImageFile.value = null
  form.value.images = null
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
}

/** 处理文件选择 */
function handleFileSelect(event) {
  const file = event.target.files?.[0]
  if (!file) {
    return
  }

  // 验证文件类型
  if (!file.type.startsWith('image/')) {
    proxy.$modal.msgError('请选择图片文件')
    return
  }

  // 验证文件大小（限制为5MB）
  const maxSize = 5 * 1024 * 1024 // 5MB
  if (file.size > maxSize) {
    proxy.$modal.msgError('图片大小不能超过5MB')
    return
  }

  // 保存文件
  customImageFile.value = file

  // 创建预览
  const reader = new FileReader()
  reader.onload = (e) => {
    customImagePreview.value = e.target.result
    // 将图片转换为base64并保存到form中
    form.value.images = e.target.result
  }
  reader.onerror = () => {
    proxy.$modal.msgError('图片读取失败')
  }
  reader.readAsDataURL(file)
}

/** 移除自定义图片 */
function removeCustomImage() {
  customImagePreview.value = null
  customImageFile.value = null
  form.value.images = null
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
}

/** 切换图片（修改商品时） */
function handleChangeImage() {
  // 触发文件选择器
  nextTick(() => {
    if (changeImageInputRef.value) {
      changeImageInputRef.value.click()
    } else {
      console.error('切换图片文件输入框未找到')
    }
  })
}

/** 处理切换图片文件选择 */
function handleChangeImageSelect(event) {
  const file = event.target.files?.[0]
  if (!file) {
    return
  }

  // 验证文件类型
  if (!file.type.startsWith('image/')) {
    proxy.$modal.msgError('请选择图片文件')
    return
  }

  // 验证文件大小（限制为5MB）
  const maxSize = 5 * 1024 * 1024 // 5MB
  if (file.size > maxSize) {
    proxy.$modal.msgError('图片大小不能超过5MB')
    return
  }

  // 创建预览
  const reader = new FileReader()
  reader.onload = (e) => {
    currentImagePreview.value = e.target.result
    // 将图片转换为base64并保存到form中
    form.value.images = e.target.result
    proxy.$modal.msgSuccess('图片已更换，请点击确定保存')
  }
  reader.onerror = () => {
    proxy.$modal.msgError('图片读取失败')
  }
  reader.readAsDataURL(file)
}

/** 获取当前图片预览（修改商品时） */
function getCurrentImagePreview() {
  // 如果有自定义图片，显示自定义图片
  if (form.value.images != null && form.value.images !== '' && String(form.value.images).trim() !== '') {
    return form.value.images
  }
  // 否则显示默认分类图片
  return getCategoryImage(form.value.category, form.value)
}

/** 获取新增商品时的图片预览 */
function getNewProductImagePreview() {
  // 如果有自定义图片预览，显示自定义图片
  if (customImagePreview.value) {
    return customImagePreview.value
  }
  // 否则显示默认分类图片（如果有分类的话）
  if (form.value.category) {
    return getCategoryImage(form.value.category, null)
  }
  // 如果没有分类，显示默认图片
  return '/images/category/default.png'
}

/** 移除当前图片（修改商品时） */
function removeCurrentImage() {
  currentImagePreview.value = null
  form.value.images = null
  if (changeImageInputRef.value) {
    changeImageInputRef.value.value = ''
  }
  proxy.$modal.msgSuccess('已移除自定义图片，将使用默认分类图片')
}

// 表单重置
function reset() {
  form.value = {
    productId: null,
    productName: null,
    category: null,
    brand: null,
    model: null,
    price: null,
    stockQuantity: null,
    description: null,
    specifications: null,
    images: null,
    status: 1
  }
  activeStep.value = 0 // 重置步骤
  customImagePreview.value = null
  customImageFile.value = null
  currentImagePreview.value = null
  proxy.resetForm("productsRef")
}

/** 下一步 */
function nextStep() {
  // 验证当前步骤的字段
  const stepFields = [
    ['productName', 'category', 'brand', 'model', 'price', 'stockQuantity'], // 第一步
    ['description', 'specifications'], // 第二步
    ['status'] // 第三步
  ]
  
  const currentFields = stepFields[activeStep.value]
  
  // 逐个验证字段
  const validatePromises = currentFields.map(field => {
    return new Promise((resolve) => {
      proxy.$refs["productsRef"].validateField(field, (valid) => {
        resolve(valid)
      })
    })
  })
  
  Promise.all(validatePromises).then(results => {
    const allValid = results.every(valid => valid === true)
    if (allValid) {
      if (activeStep.value < 2) {
        activeStep.value++
      }
    }
  })
}

/** 上一步 */
function prevStep() {
  if (activeStep.value > 0) {
    activeStep.value--
  }
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  // 重置查询参数
  queryParams.value.productName = null
  queryParams.value.category = null
  queryParams.value.brand = null
  queryParams.value.status = null
  currentCategoryName.value = ""

  // 清除URL中的分类参数
  router.replace({
    path: route.path,
    query: { ...route.query, category: undefined, categoryName: undefined }
  })

  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.productId)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  activeStep.value = 0 // 重置步骤到第一步
  open.value = true
  title.value = "添加商品"
  // 确保分类列表已加载
  if (enabledCategoryOptions.value.length === 0) {
    getCategoryList()
  }
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  activeStep.value = 0 // 重置步骤到第一步
  const _productId = row.productId || ids.value
  getProducts(_productId).then(response => {
    form.value = response.data
    // 初始化当前图片预览
    if (form.value.images && form.value.images.trim() !== '') {
      currentImagePreview.value = form.value.images
    } else {
      currentImagePreview.value = null
    }
    open.value = true
    title.value = "修改商品"
    // 确保分类列表已加载
    if (enabledCategoryOptions.value.length === 0) {
      getCategoryList()
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const _productIds = row.productId || ids.value
  proxy.$modal.confirm('是否确认删除商品编号为"' + _productIds + '"的数据项？').then(function() {
    return delProducts(_productIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 上下架操作 */
function handleToggleStatus(row) {
  console.log('调试信息 - 开始上下架操作:');
  console.log('商品ID:', row.productId);
  console.log('当前状态:', row.status, '类型:', typeof row.status);
  console.log('商品名称:', row.productName);

  // 使用宽松比较
  const action = row.status == 1 ? '下架' : '上架'
  const statusText = row.status == 1 ? '下架' : '上架'

  proxy.$modal.confirm(`确认要${action}商品"${row.productName}"吗？`).then(() => {
    // 显示加载状态
    loading.value = true

    // 根据当前状态决定调用哪个API
    let apiPromise;
    if (row.status == 1) {
      // 当前是上架状态，要下架
      console.log('调用下架接口: unshelfProduct');
      apiPromise = unshelfProduct(row.productId);
    } else {
      // 当前是下架状态，要上架
      console.log('调用上架接口: shelfProduct');
      apiPromise = shelfProduct(row.productId);
    }

    apiPromise.then(response => {
      console.log('API响应:', response);
      loading.value = false

      if (response.code === 200) {
        proxy.$modal.msgSuccess(`${statusText}成功`)
        // 刷新列表
        getList()
      } else {
        proxy.$modal.msgError(`${statusText}失败: ${response.msg || '未知错误'}`)
      }
    }).catch(error => {
      console.error('API调用失败:', error);
      loading.value = false

      let errorMessage = `${statusText}失败`;
      if (error.response) {
        console.error('HTTP状态码:', error.response.status);
        console.error('错误响应:', error.response.data);

        if (error.response.status === 404) {
          errorMessage = '接口不存在，请检查后端实现';
        } else if (error.response.status === 500) {
          errorMessage = '服务器内部错误';
        } else if (error.response.data && error.response.data.msg) {
          errorMessage = error.response.data.msg;
        }
      } else if (error.request) {
        errorMessage = '网络请求失败，请检查网络连接';
      }

      proxy.$modal.msgError(errorMessage)
    })
  }).catch(() => {
    console.log('用户取消操作');
    proxy.$modal.msgInfo('已取消操作')
  })
}

/** 检查商品名称是否重复 */
async function checkProductNameDuplicate(productName) {
  try {
    if (!productName || productName.trim() === '') {
      return false
    }
    
    // 查询所有商品（不传productName参数，避免模糊查询影响），然后在前端精确匹配
    const response = await listProducts({ 
      pageNum: 1,
      pageSize: 10000  // 设置一个足够大的值来获取所有商品
    })
    
    console.log('检查商品名称重复:', productName)
    console.log('查询结果总数:', response.total)
    console.log('查询结果行数:', response.rows ? response.rows.length : 0)
    
    // 检查数据结构
    if (!response) {
      console.error('API返回为空')
      return false
    }
    
    // 如果返回的数据行数等于总数，说明获取了所有数据
    if (response.rows && response.rows.length > 0) {
      // 精确匹配商品名称（去除前后空格进行比较）
      const trimmedProductName = productName.trim()
      const exactMatch = response.rows.find(product => {
        if (!product || !product.productName) return false
        return product.productName.trim() === trimmedProductName
      })
      
      console.log('精确匹配结果:', exactMatch)
      if (exactMatch) {
        console.log('找到重复商品:', exactMatch.productName, 'ID:', exactMatch.productId)
      }
      return exactMatch !== undefined
    }
    
    console.log('没有找到任何商品')
    return false
  } catch (error) {
    console.error('检查商品名称失败:', error)
    console.error('错误详情:', error.response || error.message)
    return false
  }
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["productsRef"].validate(valid => {
    if (valid) {
      // 如果是新增商品，先检查商品名称是否重复
      if (form.value.productId == null && form.value.productName) {
        console.log('开始检查商品名称重复:', form.value.productName)
        checkProductNameDuplicate(form.value.productName).then(hasDuplicate => {
          console.log('商品名称重复检查结果:', hasDuplicate)
          if (hasDuplicate) {
            // 存在重复名称，弹出确认对话框
            proxy.$modal.confirm(`该商品名称"${form.value.productName}"与数据库中的某商品名称相同，是否确定要新增？`).then(() => {
              // 用户确认，继续执行后续逻辑
              proceedWithSubmit()
            }).catch(() => {
              // 用户取消，不提交
              proxy.$modal.msgInfo('已取消新增')
            })
          } else {
            // 没有重复，直接执行后续逻辑
            proceedWithSubmit()
          }
        }).catch(error => {
          console.error('检查商品名称重复时出错:', error)
          // 出错时也继续提交流程，避免阻塞用户操作
          proceedWithSubmit()
        })
      } else {
        // 修改商品，直接执行后续逻辑
        proceedWithSubmit()
      }
    }
  })
}

/** 继续提交流程 */
function proceedWithSubmit() {
  // 检查是否选择了已禁用的分类
  if (form.value.category && isCategoryDisabled(form.value.category)) {
    proxy.$modal.confirm('您选择的分类已被禁用，这可能会影响商品的展示和销售。是否确认使用此分类？').then(() => {
      submitProductData()
    }).catch(() => {
      proxy.$modal.msgInfo('已取消提交，请选择其他分类')
    })
  } else {
    submitProductData()
  }
}

/** 提交商品数据 */
function submitProductData() {
  // 数据预处理
  const submitData = {
    ...form.value
  }

  // 确保数字字段是数字类型
  if (submitData.price) {
    submitData.price = Number(submitData.price)
  }
  if (submitData.stockQuantity) {
    submitData.stockQuantity = Number(submitData.stockQuantity)
  }
  if (submitData.status) {
    submitData.status = Number(submitData.status)
  }

  // 如果 images 为空字符串，设置为 null，确保数据库能正确保存
  if (submitData.images === '' || submitData.images === undefined) {
    submitData.images = null
  }

  if (submitData.productId != null) {
    updateProducts(submitData).then(response => {
      proxy.$modal.msgSuccess("修改成功")
      open.value = false
      getList()
    }).catch(error => {
      console.error('修改商品失败:', error)
      proxy.$modal.msgError("修改失败，请检查数据格式")
    })
  } else {
    addProducts(submitData).then(response => {
      proxy.$modal.msgSuccess("新增成功")
      open.value = false
      getList()
    }).catch(error => {
      console.error('新增商品失败:', error)
      proxy.$modal.msgError("新增失败，请检查数据格式")
    })
  }
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('manage/products/export', {
    ...queryParams.value
  }, `products_${new Date().getTime()}.xlsx`)
}

// 监听路由参数变化
watch(
    () => route.query,
    (newQuery, oldQuery) => {
      console.log('路由参数变化:', { newQuery, oldQuery })
      if (newQuery.category !== oldQuery?.category) {
        checkRouteParams()
      }
    },
    { immediate: true, deep: true }
)

// 在组件挂载时预加载图片和分类列表，并自动加载商品数据
onMounted(() => {
  getCategoryList()
  preloadImages()

  // 确保商品列表会被加载，即使分类列表加载失败
  // 设置一个超时，确保无论如何都会加载商品列表
  setTimeout(() => {
    if (productsList.value.length === 0 && !loading.value) {
      console.log('自动触发商品列表加载')
      getList()
    }
  }, 1000)
})
</script>

<style scoped>
/* 自定义图片选择样式 */
.custom-image-section {
  width: 100%;
}

/* 自定义图片标签样式 - 两行显示，对仗工整 */
:deep(.el-form-item__label) {
  line-height: 1.5;
  text-align: center;
  padding: 0 12px 0 0;
}

.custom-image-section :deep(.el-form-item__label) {
  line-height: 1.5;
  text-align: center;
  padding: 0 12px 0 0;
}

.image-preview-container {
  margin-top: 15px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 6px;
  border: 1px dashed #dcdfe6;
}

.image-preview-wrapper {
  position: relative;
  display: inline-block;
  margin-bottom: 10px;
}

.preview-image {
  max-width: 300px;
  max-height: 200px;
  border-radius: 6px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  object-fit: contain;
}

.custom-image-section .remove-image-btn {
  position: absolute;
  top: -10px;
  right: -10px;
  background: #f56c6c;
  color: white;
  border: none;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  width: 24px;
  height: 24px;
  padding: 0;
  min-width: 24px;
  font-size: 18px;
  font-weight: bold;
  line-height: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  cursor: pointer;
  transition: all 0.3s;
}

.custom-image-section .remove-image-btn:hover {
  background: #f78989;
  transform: scale(1.1);
}

.custom-image-section .image-tip {
  font-size: 12px;
  color: #909399;
  text-align: center;
  margin-top: 8px;
}

/* 切换图片样式（修改商品时） */
.change-image-section {
  width: 100%;
}

.current-image-preview {
  margin-top: 15px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 6px;
  border: 1px dashed #dcdfe6;
}

.current-image-preview .image-preview-wrapper {
  position: relative;
  display: inline-block;
  margin-bottom: 10px;
}

.current-image-preview .preview-image {
  max-width: 300px;
  max-height: 200px;
  border-radius: 6px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  object-fit: contain;
}

.current-image-preview .remove-image-btn {
  position: absolute;
  top: -10px;
  right: -10px;
  background: #f56c6c;
  color: white;
  border: none;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
  width: 24px;
  height: 24px;
  padding: 0;
  min-width: 24px;
  font-size: 18px;
  font-weight: bold;
  line-height: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  cursor: pointer;
  transition: all 0.3s;
}

.current-image-preview .remove-image-btn:hover {
  background: #f78989;
  transform: scale(1.1);
}

.image-tip {
  font-size: 12px;
  color: #909399;
  text-align: center;
  margin-top: 8px;
}

/* 分类图片样式 - 适配256x256大图 */
.category-image-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 80px;
  width: 80px;
  margin: 0 auto;
}

.category-image {
  width: 100%;
  height: 100%;
  object-fit: contain; /* 保持图片比例，完整显示图片 */
  border-radius: 8px;
  background-color: #f8f9fa;
  padding: 4px;
  transition: all 0.3s ease;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.category-image:hover {
  transform: scale(1.05);
  box-shadow: 0 4px 8px rgba(0, 0, 0, 0.15);
}

/* 分类筛选提示样式 */
.category-filter-tip {
  margin-bottom: 15px;
}

/* 禁用分类的样式 */
.disabled-category {
  color: #c0c4cc;
}

/* 优化搜索表单样式 */
.el-form-item {
  margin-bottom: 16px;
}

/* 确保下拉框有足够的宽度显示选中内容 */
:deep(.el-select .el-input__inner) {
  min-width: 100px;
}

/* 优化搜索区域布局 */
.search-form-container {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  align-items: flex-start;
}

/* 表单错误提示样式 */
:deep(.el-form-item__error) {
  color: #e6a23c;
  font-size: 12px;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .el-form-item {
    width: 100%;
  }

  .el-select,
  .el-input {
    width: 100% !important;
  }

  .category-image-container {
    height: 60px;
    width: 60px;
  }
}
</style>