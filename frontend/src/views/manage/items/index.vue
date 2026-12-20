<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px" @submit.prevent="handleQuery">
      <el-form-item label="商品名称" prop="productName">
        <el-input
            v-model="queryParams.productName"
            placeholder="请输入商品名称"
            clearable
            @keyup.enter="handleQuery"
            style="width: 200px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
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

    <!-- 购物车统计信息 -->
    <div class="cart-stats" v-if="cartItemsList.length > 0">
      <el-row :gutter="20">
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-label">商品种类</div>
            <div class="stat-value">{{ selectedProductTypes }}</div>
            <div class="stat-desc">已选种类</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-label">商品总数</div>
            <div class="stat-value">{{ selectedTotalQuantity }}</div>
            <div class="stat-desc">已选数量</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-label">总金额</div>
            <div class="stat-value">¥{{ selectedTotalAmount.toFixed(2) }}</div>
            <div class="stat-desc">应付金额</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card action-buttons">
            <el-button type="info" @click="handleViewOrders" class="action-btn view-orders-btn">
              查看购买记录
            </el-button>
            <el-button type="primary" @click="showCheckoutDialog" :disabled="selectedItems.length === 0" class="action-btn checkout-btn">
              立即结算
            </el-button>
          </div>
        </el-col>
      </el-row>
    </div>

    <el-table
        v-loading="loading"
        :data="cartItemsList"
        @selection-change="handleSelectionChange"
        ref="cartTableRef"
    >
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="商品图片" align="center" width="100">
        <template #default="scope">
          <div class="product-image-container">
            <img
                :src="getProductImage(scope.row)"
                :alt="scope.row.productName"
                class="product-image"
                @error="handleImageError"
            />
          </div>
        </template>
      </el-table-column>
      <el-table-column label="商品名称" align="center" prop="productName" show-overflow-tooltip />
      <el-table-column label="品牌" align="center" prop="brand" />
      <el-table-column label="型号" align="center" prop="model" />
      <el-table-column label="单价" align="center" prop="price">
        <template #default="scope">
          ¥{{ scope.row.price }}
        </template>
      </el-table-column>
      <el-table-column label="数量" align="center" width="120">
        <template #default="scope">
          <div class="quantity-control">
            <el-input-number
                v-model="scope.row._quantity"
                :min="1"
                :max="Math.max(1, scope.row.stockQuantity || 999)"
                size="small"
                @change="(val) => handleQuantityChange(scope.row, val)"
                controls-position="right"
                :precision="0"
            />
          </div>
        </template>
      </el-table-column>
      <el-table-column label="小计" align="center" width="120">
        <template #default="scope">
          ¥{{ (scope.row.price * (scope.row._quantity || scope.row.quantity)).toFixed(2) }}
        </template>
      </el-table-column>
      <el-table-column label="库存状态" align="center" width="100">
        <template #default="scope">
          <el-tag :type="getStockStatusType(scope.row.stockQuantity, scope.row._quantity || scope.row.quantity)">
            {{ getStockStatusText(scope.row.stockQuantity, scope.row._quantity || scope.row.quantity) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="120">
        <template #default="scope">
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div v-if="cartItemsList.length === 0 && !loading" class="empty-cart">
      <el-empty description="购物车为空" />
      <div class="empty-action">
        <el-button type="primary" @click="$router.push('/manage/products2')">去购物</el-button>
        <el-button type="info" @click="handleViewOrders" style="margin-left: 10px;">查看购买记录</el-button>
      </div>
    </div>

    <pagination
        v-show="total>0"
        :total="total"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        @pagination="getList"
    />

    <!-- 添加或修改购物车对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="itemsRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="用户ID" prop="userId">
          <el-input v-model="form.userId" placeholder="请输入用户ID" />
        </el-form-item>
        <el-form-item label="商品ID" prop="productId">
          <el-input v-model="form.productId" placeholder="请输入商品ID" />
        </el-form-item>
        <el-form-item label="购买数量" prop="quantity">
          <el-input-number
              v-model.number="form.quantity"
              :min="1"
              :max="999"
              :precision="0"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 结算对话框 -->
    <el-dialog title="订单结算" v-model="checkoutDialogVisible" width="500px" append-to-body>
      <el-form ref="checkoutFormRef" :model="checkoutForm" :rules="checkoutRules" label-width="100px">
        <el-form-item label="收货人姓名" prop="receiverName">
          <el-input v-model="checkoutForm.receiverName" placeholder="请输入收货人姓名" />
        </el-form-item>
        <el-form-item label="联系电话" prop="receiverPhone">
          <el-input v-model="checkoutForm.receiverPhone" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item label="收货地址" prop="receiverAddress">
          <el-input
              v-model="checkoutForm.receiverAddress"
              type="textarea"
              placeholder="请输入详细收货地址"
              :rows="3"
          />
        </el-form-item>
        <el-form-item label="订单备注" prop="remark">
          <el-input v-model="checkoutForm.remark" type="textarea" placeholder="请输入订单备注（可选）" :rows="2" />
        </el-form-item>
        <el-form-item label="结算信息">
          <div class="checkout-summary">
            <div class="summary-item">
              <span class="label">商品种类：</span>
              <span class="value">{{ selectedProductTypes }} 种</span>
            </div>
            <div class="summary-item">
              <span class="label">商品总数：</span>
              <span class="value">{{ selectedTotalQuantity }} 件</span>
            </div>
            <div class="summary-item">
              <span class="label">商品金额：</span>
              <span class="value">¥{{ selectedTotalAmount.toFixed(2) }}</span>
            </div>
            <div class="summary-item total">
              <span class="label">应付金额：</span>
              <span class="value">¥{{ selectedTotalAmount.toFixed(2) }}</span>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="checkoutDialogVisible = false">取 消</el-button>
          <el-button type="primary" @click="handleCheckout" :loading="checkoutLoading">确认结算</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Items">
import { listItems, getItems, delItems, addItems, updateItems, checkout } from "@/api/manage/items"
import { listProducts, getProducts } from "@/api/manage/products"
import useUserStore from '@/store/modules/user'
import { useRoute } from 'vue-router'
import { getCurrentInstance, ref, reactive, toRefs, computed, watch, nextTick } from 'vue'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()
const route = useRoute()

const cartItemsList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const checkoutDialogVisible = ref(false)
const checkoutLoading = ref(false)
const selectedItems = ref([])
const cartTableRef = ref()
const isAllSelected = ref(false)

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    productName: null,
    userId: null,
  },
  rules: {
    userId: [
      { required: true, message: "用户ID不能为空", trigger: "blur" }
    ],
    productId: [
      { required: true, message: "商品ID不能为空", trigger: "blur" }
    ],
    quantity: [
      { required: true, message: "购买数量不能为空", trigger: "blur" }
    ],
  },
  checkoutForm: {
    receiverName: '',
    receiverPhone: '',
    receiverAddress: '',
    remark: ''
  },
  checkoutRules: {
    receiverName: [
      { required: true, message: "收货人姓名不能为空", trigger: "blur" }
    ],
    receiverPhone: [
      { required: true, message: "联系电话不能为空", trigger: "blur" },
      { pattern: /^1[3-9]\d{9}$/, message: "请输入正确的手机号码", trigger: "blur" }
    ],
    receiverAddress: [
      { required: true, message: "收货地址不能为空", trigger: "blur" }
    ]
  }
})

const { queryParams, form, rules, checkoutForm, checkoutRules } = toRefs(data)

/** 计算选中的商品种类 */
//用商品ID去重
const selectedProductTypes = computed(() => {
  const productIds = new Set(selectedItems.value.map(item => item.productId))
  return productIds.size
})

/** 计算选中的商品总数量 */
const selectedTotalQuantity = computed(() => {
  return selectedItems.value.reduce((sum, item) => {
    const quantity = item._quantity || item.quantity
    return sum + (parseInt(quantity) || 0)
  }, 0)
})

/** 计算选中的商品总金额 */
const selectedTotalAmount = computed(() => {
  return selectedItems.value.reduce((sum, item) => {
    const quantity = item._quantity || item.quantity
    return sum + (item.price * (parseInt(quantity) || 0))
  }, 0)
})

/** 查询购物车列表 */
async function getList() {
  loading.value = true
  try {
    if (userStore.id) {
      // 确保userId是数字类型
      queryParams.value.userId = Number(userStore.id) || parseInt(userStore.id)
    } else {
      console.warn('用户未登录，无法获取购物车数据')
      loading.value = false
      return
    }

    console.log('查询购物车参数:', queryParams.value)

    const response = await listItems(queryParams.value)
    console.log('购物车查询响应:', response)
    const cartItems = response.rows || []
    console.log('查询到的购物车原始数据:', cartItems)
    console.log('查询到的购物车数据条数:', cartItems.length)

    if (cartItems.length === 0) {
      console.warn('警告：查询到的购物车数据为空！')
      console.warn('查询参数:', JSON.stringify(queryParams.value))
    }

    const enrichedCartItems = await enrichCartItems(cartItems)
    console.log('丰富后的购物车数据:', enrichedCartItems)
    cartItemsList.value = enrichedCartItems
    total.value = response.total

    nextTick(() => {
      if (cartTableRef.value) {
        cartTableRef.value.toggleAllSelection()
      }
    })
  } catch (error) {
    console.error('获取购物车列表失败:', error)
    proxy.$modal.msgError("获取购物车列表失败")
  } finally {
    loading.value = false
  }
}

/** 丰富购物车商品信息 */
async function enrichCartItems(cartItems) {
  const enrichedItems = []
  const productMap = new Map() // 用于存储已获取的商品信息，避免重复请求

  // 先获取所有商品信息
  const productIds = [...new Set(cartItems.map(item => item.productId))]
  for (const productId of productIds) {
    try {
      const productResponse = await getProducts(productId)
      productMap.set(productId, productResponse.data)
    } catch (error) {
      console.error(`获取商品 ${productId} 信息失败:`, error)
      productMap.set(productId, null)
    }
  }

  // 按productId合并相同商品
  const mergedItemsMap = new Map()
  
  for (const item of cartItems) {
    const productId = item.productId
    const quantity = parseInt(item.quantity) || 1
    
    if (mergedItemsMap.has(productId)) {
      // 如果已存在相同商品，累加数量
      const existingItem = mergedItemsMap.get(productId)
      existingItem.quantity += quantity
      existingItem._quantity += quantity
      // 记录相关的cartId
      if (!existingItem.relatedCartIds) {
        existingItem.relatedCartIds = [existingItem.cartId]
      }
      existingItem.relatedCartIds.push(item.cartId)
    } else {
      // 新商品，添加到合并列表
      const product = productMap.get(productId)
      
      const mergedItem = {
        ...item,
        quantity: quantity,
        _quantity: quantity,
        relatedCartIds: [item.cartId] // 记录所有相关的cartId
      }
      
      if (product) {
        mergedItem.productName = product.productName
        mergedItem.brand = product.brand
        mergedItem.model = product.model
        mergedItem.price = product.price
        mergedItem.stockQuantity = product.stockQuantity || 0
        mergedItem.status = product.status
        mergedItem.category = product.category
        mergedItem.images = product.images // 添加自定义图片字段
      } else {
        // 如果商品信息获取失败，设置默认值，确保商品仍然显示
        console.warn(`商品 ${productId} 信息获取失败，使用默认值`)
        mergedItem.productName = `商品ID: ${productId}`
        mergedItem.brand = '未知'
        mergedItem.model = '未知'
        mergedItem.price = 0
        mergedItem.stockQuantity = 0
        mergedItem.status = 0
        mergedItem.category = '未知'
        mergedItem.images = null
      }
      
      mergedItemsMap.set(productId, mergedItem)
    }
  }

  // 转换为数组
  return Array.from(mergedItemsMap.values())
}

/** 获取商品图片 */
function getProductImage(product) {
  // 如果有商品对象且存在自定义图片，优先使用自定义图片
  if (product && product.images && product.images.trim() !== '') {
    const imagesStr = String(product.images).trim()
    // 检查是否是base64格式
    if (imagesStr.startsWith('data:image/') || imagesStr.startsWith('/9j/') || imagesStr.startsWith('iVBORw0KGgo')) {
      return imagesStr
    }
    // 如果是路径，直接返回
    if (imagesStr.startsWith('/') || imagesStr.startsWith('http://') || imagesStr.startsWith('https://')) {
      return imagesStr
    }
    // 其他情况也尝试返回
    return imagesStr
  }

  // 如果没有自定义图片，使用分类默认图片
  if (!product || !product.category) {
    return '/images/category/default.png'
  }

  const category = product.category.toLowerCase()
  let imagePath = '/images/category/default.png'

  if (category.includes('desktop') || category.includes('台式机')) {
    imagePath = '/images/category/desktop.png'
  } else if (category.includes('laptop') || category.includes('笔记本')) {
    imagePath = '/images/category/laptop.png'
  } else if (category.includes('monitor') || category.includes('显示屏')) {
    imagePath = '/images/category/monitor.png'
  } else if (category.includes('keyboard') || category.includes('键盘')) {
    imagePath = '/images/category/keyboard.png'
  } else if (category.includes('mouse') || category.includes('鼠标')) {
    imagePath = '/images/category/mouse.png'
  } else if (category.includes('headset') || category.includes('耳机')) {
    imagePath = '/images/category/headset.png'
  }

  return imagePath
}

/** 图片加载失败处理 */
function handleImageError(event) {
  const target = event.target
  target.src = '/images/category/default.png'
  target.onerror = null
}

/** 获取库存状态文本 */
function getStockStatusText(stockQuantity, quantity) {
  const numQuantity = parseInt(quantity) || 0
  const numStock = parseInt(stockQuantity) || 0

  if (numStock === 0) return '缺货'
  if (numStock < numQuantity) return '库存不足'
  return '充足'
}

/** 获取库存状态类型 */
function getStockStatusType(stockQuantity, quantity) {
  const numQuantity = parseInt(quantity) || 0
  const numStock = parseInt(stockQuantity) || 0

  if (numStock === 0) return 'danger'
  if (numStock < numQuantity) return 'warning'
  return 'success'
}

// 取消按钮
function cancel() {
  open.value = false
  reset()
}

// 表单重置
function reset() {
  form.value = {
    cartId: null,
    userId: userStore.id || null,
    productId: null,
    quantity: 1
  }
  proxy.resetForm("itemsRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection) {
  selectedItems.value = selection
  ids.value = selection.map(item => item.cartId)
  single.value = selection.length != 1
  multiple.value = !selection.length
  isAllSelected.value = selection.length === cartItemsList.value.length && cartItemsList.value.length > 0
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加购物车"
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const _cartId = row.cartId || ids.value
  getItems(_cartId).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改购物车"
  })
}

/** 数量改变 */
async function handleQuantityChange(row, newValue) {
  try {
    const quantity = parseInt(newValue) || 1
    row._quantity = quantity

    // 如果有多个相关的cartId，需要更新所有相关的购物车项
    const cartIdsToUpdate = row.relatedCartIds && row.relatedCartIds.length > 1 
      ? row.relatedCartIds 
      : [row.cartId]

    // 计算每个购物车项应该分配的数量（平均分配）
    const quantityPerItem = Math.floor(quantity / cartIdsToUpdate.length)
    const remainder = quantity % cartIdsToUpdate.length

    // 更新所有相关的购物车项
    const updatePromises = cartIdsToUpdate.map((cartId, index) => {
      const itemQuantity = quantityPerItem + (index < remainder ? 1 : 0)
      const updateData = {
        cartId: cartId,
        userId: row.userId,
        productId: row.productId,
        quantity: itemQuantity
      }
      return updateItems(updateData)
    })

    await Promise.all(updatePromises)
    row.quantity = quantity
    proxy.$modal.msgSuccess("数量更新成功")
  } catch (error) {
    console.error('更新数量失败:', error)
    proxy.$modal.msgError("更新数量失败")
    row._quantity = row.quantity
    getList()
  }
}

/** 删除按钮操作 */
function handleDelete(row) {
  // 如果有多个相关的cartId，需要删除所有相关的购物车项
  const cartIdsToDelete = row.relatedCartIds && row.relatedCartIds.length > 1 
    ? row.relatedCartIds 
    : (row.cartId || ids.value)
  
  const _cartIds = Array.isArray(cartIdsToDelete) ? cartIdsToDelete : [cartIdsToDelete]
  
  proxy.$modal.confirm('是否确认删除购物车中的该商品？').then(function() {
    // 如果只有一个，直接删除；如果有多个，需要批量删除
    if (_cartIds.length === 1) {
      return delItems(_cartIds[0])
    } else {
      // 批量删除
      return Promise.all(_cartIds.map(cartId => delItems(cartId)))
    }
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
  }).catch(() => {})
}

/** 查看购买记录 */
function handleViewOrders() {
  proxy.$router.push('/manage/orders2')
}

/** 显示结算对话框 */
function showCheckoutDialog() {
  const outOfStockItems = selectedItems.value.filter(item => {
    const quantity = item._quantity || item.quantity
    const numQuantity = parseInt(quantity) || 0
    const numStock = parseInt(item.stockQuantity) || 0
    return numStock < numQuantity || numStock === 0
  })

  if (outOfStockItems.length > 0) {
    const productNames = outOfStockItems.map(item => item.productName).join('、')
    proxy.$modal.msgError(`以下商品库存不足: ${productNames}`)
    return
  }

  if (selectedItems.value.length === 0) {
    proxy.$modal.msgError("请选择要结算的商品")
    return
  }

  checkoutDialogVisible.value = true
}

/** 执行结算 */
async function handleCheckout() {
  try {
    await proxy.$refs["checkoutFormRef"].validate()

    checkoutLoading.value = true

    const receiverInfo = JSON.stringify({
      receiverName: checkoutForm.value.receiverName,
      receiverPhone: checkoutForm.value.receiverPhone,
      receiverAddress: checkoutForm.value.receiverAddress,
      remark: checkoutForm.value.remark
    })

    // 获取所有相关的cartId（包括合并的商品）
    const cartIds = selectedItems.value.flatMap(item => {
      if (item.relatedCartIds && item.relatedCartIds.length > 1) {
        return item.relatedCartIds.map(id => Number(id))
      }
      return [Number(item.cartId)]
    })

    const params = {
      userId: userStore.id,
      cartIds: cartIds,
      receiverInfo: receiverInfo
    }

    const response = await checkout(params)

    if (response.code === 200) {
      proxy.$modal.msgSuccess(`结算成功！订单号: ${response.data.orderNumber}`)
      checkoutDialogVisible.value = false
      proxy.$refs["checkoutFormRef"].resetFields()
      getList()

      proxy.$modal.confirm('结算成功，是否查看订单？').then(() => {
        proxy.$router.push('/manage/orders2')
      }).catch(() => {})
    } else {
      proxy.$modal.msgError(response.msg || '结算失败')
    }
  } catch (error) {
    console.error('结算失败:', error)
    if (error.response && error.response.data) {
      proxy.$modal.msgError(error.response.data.msg || '结算失败')
    } else {
      proxy.$modal.msgError('结算失败，请稍后重试')
    }
  } finally {
    checkoutLoading.value = false
  }
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["itemsRef"].validate(valid => {
    if (valid) {
      const submitData = {
        ...form.value,
        quantity: parseInt(form.value.quantity) || 1
      }

      if (submitData.cartId != null) {
        updateItems(submitData).then(response => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
        })
      } else {
        addItems(submitData).then(response => {
          proxy.$modal.msgSuccess("新增成功")
          open.value = false
          getList()
        })
      }
    }
  })
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('manage/items/export', {
    ...queryParams.value
  }, `items_${new Date().getTime()}.xlsx`)
}

// 监听用户状态变化
watch(() => userStore.id, (newUserId) => {
  if (newUserId) {
    getList()
  }
})

// 监听路由变化，当进入购物车页面时刷新数据
watch(
    () => route.path,
    (newPath) => {
      if (newPath.includes('/manage/items')) {
        getList()
      }
    }
)

getList()
</script>

<style scoped>
.cart-stats {
  margin-bottom: 20px;
  padding: 20px;
  background: #f8f9fa;
  border-radius: 8px;
  border: 1px solid #e6e8eb;
}

.stat-card {
  text-align: center;
  padding: 15px;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.stat-label {
  font-size: 14px;
  color: #606266;
  margin-bottom: 8px;
  font-weight: 500;
}

.stat-value {
  font-size: 24px;
  font-weight: bold;
  color: #409eff;
  margin-bottom: 4px;
}

.stat-desc {
  font-size: 12px;
  color: #909399;
}

.action-buttons {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  gap: 10px;
  height: 100%;
}

.action-btn {
  width: 140px;
  margin: 0;
}

.product-image-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 60px;
  width: 60px;
  margin: 0 auto;
}

.product-image {
  width: 100%;
  height: 100%;
  object-fit: contain;
  border-radius: 6px;
  background-color: #f8f9fa;
  padding: 2px;
}

.empty-cart {
  text-align: center;
  padding: 40px 0;
}

.empty-action {
  margin-top: 20px;
}

.quantity-control {
  display: flex;
  justify-content: center;
}

.checkout-summary {
  background: #f8f9fa;
  padding: 15px;
  border-radius: 6px;
}

.summary-item {
  display: flex;
  justify-content: space-between;
  margin-bottom: 8px;
  font-size: 14px;
}

.summary-item.total {
  border-top: 1px solid #ddd;
  padding-top: 8px;
  margin-top: 8px;
  font-weight: bold;
  font-size: 16px;
  color: #ff5000;
}

.summary-item .label {
  color: #606266;
}

.summary-item .value {
  color: #303133;
}

/* 数量输入框样式 */
:deep(.el-input-number) {
  width: 100px;
}

/* 确保输入框内部样式正确 */
:deep(.el-input-number .el-input__inner) {
  text-align: center;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .cart-stats .el-col {
    margin-bottom: 10px;
  }

  .stat-card {
    padding: 10px;
  }

  .action-buttons {
    flex-direction: row;
    justify-content: space-around;
  }

  .action-btn {
    width: auto;
    min-width: 120px;
  }
}
</style>