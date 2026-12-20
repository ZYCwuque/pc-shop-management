<template>
  <div class="app-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2>订单管理</h2>
      <p>查看并管理所有订单</p>
    </div>

    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="订单编号" prop="orderNumber">
        <el-input
            v-model="queryParams.orderNumber"
            placeholder="请输入订单编号"
            clearable
            @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="订单状态" prop="orderStatus">
        <el-select
            v-model="queryParams.orderStatus"
            placeholder="请选择订单状态"
            clearable
            style="width: 150px"
            @change="handleQuery"
        >
          <el-option label="全部状态" value="" />
          <el-option label="待发货" value="to_ship" />
          <el-option label="已发货" value="shipped" />
          <el-option label="已取消" value="cancelled" />
          <el-option label="已退货" value="returned" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 订单统计 -->
    <el-row :gutter="20" class="mb8">
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card small-stat">
          <div class="stat-content">
            <div class="stat-label">已取消</div>
            <div class="stat-value">{{ orderStats.cancelled }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover" class="stat-card large-stat">
          <div class="stat-content">
            <div class="stat-label">待发货</div>
            <div class="stat-value animated">{{ animatedStats.toShip }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover" class="stat-card large-stat">
          <div class="stat-content">
            <div class="stat-label">已发货</div>
            <div class="stat-value animated">{{ animatedStats.shipped }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover" class="stat-card small-stat">
          <div class="stat-content">
            <div class="stat-label">已退货</div>
            <div class="stat-value">{{ orderStats.returned }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 待处理订单提示 -->
    <el-alert
        :type="pendingOrdersCount > 0 ? 'warning' : 'success'"
        :closable="false"
        show-icon
        class="mb8"
    >
      <template #default>
        <span v-if="pendingOrdersCount > 0">
          老板，我们还有{{ pendingOrdersCount }}个订单在等待发货哦，别让客户等太久啦！
        </span>
        <span v-else>
          老板请放心，所有订单都已安排发货，目前暂无待办事项。
        </span>
      </template>
    </el-alert>

    <el-table v-loading="loading" :data="ordersList">
      <el-table-column label="订单编号" align="center" prop="orderNumber" />
      <el-table-column label="订单金额" align="center" prop="totalAmount">
        <template #default="scope">
          ¥{{ scope.row.totalAmount }}
        </template>
      </el-table-column>
      <el-table-column label="订单状态" align="center" prop="orderStatus">
        <template #default="scope">
          <el-tag :type="getOrderStatusType(scope.row.orderStatus)">
            {{ getOrderStatusText(scope.row.orderStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="购买商品" align="center" show-overflow-tooltip>
        <template #default="scope">
          <div>
            {{ getProductDisplayName(scope.row) }}
          </div>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d} {h}:{i}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="280">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleViewDetail(scope.row)">详情</el-button>
          <el-button
              link
              type="success"
              icon="Promotion"
              @click="handleShip(scope.row)"
              :disabled="scope.row.orderStatus === 'shipped' || scope.row.orderStatus === 'cancelled' || scope.row.orderStatus === 'returned'"
          >
            发货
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

    <!-- 订单详情对话框 -->
    <el-dialog title="订单详情" v-model="detailVisible" width="800px" append-to-body>
      <div v-if="currentOrder" class="order-detail">
        <el-descriptions title="订单基本信息" :column="2" border>
          <el-descriptions-item label="订单编号">{{ currentOrder.orderNumber }}</el-descriptions-item>
          <el-descriptions-item label="订单金额">¥{{ currentOrder.totalAmount }}</el-descriptions-item>
          <el-descriptions-item label="订单状态">
            <el-tag :type="getOrderStatusType(currentOrder.orderStatus)">
              {{ getOrderStatusText(currentOrder.orderStatus) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ parseTime(currentOrder.createTime) }}</el-descriptions-item>
        </el-descriptions>

        <div v-if="currentOrder.receiverInfo" class="receiver-info">
          <h4>收货信息</h4>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="收货人">{{ getReceiverInfo(currentOrder.receiverInfo).receiverName }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ getReceiverInfo(currentOrder.receiverInfo).receiverPhone }}</el-descriptions-item>
            <el-descriptions-item label="收货地址">{{ getReceiverInfo(currentOrder.receiverInfo).receiverAddress }}</el-descriptions-item>
            <el-descriptions-item label="订单备注">{{ getReceiverInfo(currentOrder.receiverInfo).remark || '-' }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <div class="order-items">
          <h4>订单商品</h4>
          <el-table :data="currentOrder.orderItems" border>
            <el-table-column label="商品名称" prop="productName" />
            <el-table-column label="单价" align="center" width="120">
              <template #default="scope">
                ¥{{ scope.row.productPrice }}
              </template>
            </el-table-column>
            <el-table-column label="数量" align="center" prop="quantity" width="100" />
            <el-table-column label="小计" align="center" width="120">
              <template #default="scope">
                ¥{{ scope.row.itemAmount }}
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </el-dialog>

    <!-- 申请售后对话框 -->
    <el-dialog title="申请售后" v-model="afterSalesVisible" width="600px" append-to-body>
      <el-form ref="afterSalesFormRef" :model="afterSalesForm" :rules="afterSalesRules" label-width="100px">
        <el-form-item label="订单编号">
          <el-input v-model="currentOrder.orderNumber" disabled />
        </el-form-item>
        <el-form-item label="服务类型" prop="serviceType">
          <el-select v-model="afterSalesForm.serviceType" placeholder="请选择服务类型" style="width: 100%">
            <el-option label="维修服务" value="repair" />
            <el-option label="退货服务" value="return" />
            <el-option label="换货服务" value="exchange" />
            <el-option label="技术咨询" value="consultation" />
          </el-select>
        </el-form-item>
        <el-form-item label="问题描述" prop="problemDescription">
          <el-input
              v-model="afterSalesForm.problemDescription"
              type="textarea"
              placeholder="请详细描述您遇到的问题"
              :rows="4"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="afterSalesVisible = false">取 消</el-button>
          <el-button type="primary" @click="submitAfterSales" :loading="afterSalesLoading">提交申请</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="OrdersManage">
import { listOrders, getOrders, shipOrder } from "@/api/manage/orders"
import { addAftersales } from "@/api/manage/aftersales"
import useUserStore from '@/store/modules/user'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()
const router = useRouter()

const ordersList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const total = ref(0)
const detailVisible = ref(false)
const afterSalesVisible = ref(false)
const afterSalesLoading = ref(false)
const currentOrder = ref(null)
const pendingOrdersCount = ref(0)

// 订单统计数据
const orderStats = ref({
  cancelled: 0,
  toShip: 0,
  shipped: 0,
  returned: 0
})

// 动画显示的统计数据（用于待发货和已发货）
const animatedStats = ref({
  toShip: 0,
  shipped: 0
})

// 动画定时器
let toShipAnimationTimer = null
let shippedAnimationTimer = null

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    orderNumber: null,
    orderStatus: null,
  },
  afterSalesForm: {
    orderId: null,
    serviceType: '',
    problemDescription: '',
  },
  afterSalesRules: {
    serviceType: [
      { required: true, message: "请选择服务类型", trigger: "change" }
    ],
    problemDescription: [
      { required: true, message: "请输入问题描述", trigger: "blur" }
    ],
  }
})

const { queryParams, afterSalesForm, afterSalesRules } = toRefs(data)

/** 查询我的订单列表 */
function getList() {
  loading.value = true
  const params = {
    ...queryParams.value
  }

  listOrders(params).then(response => {
    ordersList.value = response.rows
    total.value = response.total
    loading.value = false
    // 查询待处理订单数量
    loadPendingOrdersCount()
  }).catch(error => {
    console.error('获取订单列表失败:', error)
    loading.value = false
    proxy.$modal.msgError("获取订单列表失败")
  })
}

/** 加载统计数据 */
function loadStats() {
  loadOrderStats()
}

/** 查询待处理订单数量 */
function loadPendingOrdersCount() {
  // 查询所有待处理订单（不应用其他筛选条件，只查询状态为to_ship的订单）
  const params = {
    pageNum: 1,
    pageSize: 1, // 只需要总数，不需要数据
    orderStatus: 'to_ship'
  }
  
  listOrders(params).then(response => {
    pendingOrdersCount.value = response.total || 0
  }).catch(error => {
    console.error('获取待处理订单数量失败:', error)
    pendingOrdersCount.value = 0
  })
}

/** 加载订单统计数据 */
function loadOrderStats() {
  // 查询各个状态的订单数量
  const statuses = ['cancelled', 'to_ship', 'shipped', 'returned']
  const promises = statuses.map(status => {
    return listOrders({
      pageNum: 1,
      pageSize: 1,
      orderStatus: status
    }).then(response => ({
      status,
      count: response.total || 0
    })).catch(error => {
      console.error(`获取${status}订单数量失败:`, error)
      return { status, count: 0 }
    })
  })

  Promise.all(promises).then(results => {
    results.forEach(result => {
      if (result.status === 'cancelled') {
        orderStats.value.cancelled = result.count
      } else if (result.status === 'to_ship') {
        orderStats.value.toShip = result.count
        // 启动动画
        animateNumber('toShip', result.count)
      } else if (result.status === 'shipped') {
        orderStats.value.shipped = result.count
        // 启动动画
        animateNumber('shipped', result.count)
      } else if (result.status === 'returned') {
        orderStats.value.returned = result.count
      }
    })
  })
}

/** 数字动画效果 */
function animateNumber(statType, targetValue) {
  // 清除之前的定时器
  if (statType === 'toShip' && toShipAnimationTimer) {
    clearInterval(toShipAnimationTimer)
  }
  if (statType === 'shipped' && shippedAnimationTimer) {
    clearInterval(shippedAnimationTimer)
  }

  const startValue = 0
  const duration = 2000 // 2秒
  const steps = 60 // 60帧
  const increment = targetValue / steps
  let currentStep = 0

  const timer = setInterval(() => {
    currentStep++
    if (currentStep >= steps) {
      // 动画完成
      if (statType === 'toShip') {
        animatedStats.value.toShip = targetValue
        toShipAnimationTimer = null
      } else if (statType === 'shipped') {
        animatedStats.value.shipped = targetValue
        shippedAnimationTimer = null
      }
      clearInterval(timer)
    } else {
      // 计算当前值（使用缓动函数，让动画更平滑）
      const progress = currentStep / steps
      // 使用 easeOutCubic 缓动函数
      const easedProgress = 1 - Math.pow(1 - progress, 3)
      const currentValue = Math.floor(startValue + (targetValue - startValue) * easedProgress)
      
      if (statType === 'toShip') {
        animatedStats.value.toShip = currentValue
      } else if (statType === 'shipped') {
        animatedStats.value.shipped = currentValue
      }
    }
  }, duration / steps)

  if (statType === 'toShip') {
    toShipAnimationTimer = timer
  } else if (statType === 'shipped') {
    shippedAnimationTimer = timer
  }
}

/** 获取订单状态文本 */
function getOrderStatusText(status) {
  const statusMap = {
    'to_ship': '待发货',
    'shipped': '已发货',
    'cancelled': '已取消',
    'returned': '已退货'
  }
  return statusMap[status] || status
}

/** 获取订单状态标签类型 */
function getOrderStatusType(status) {
  const statusMap = {
    'to_ship': 'warning',
    'shipped': 'primary',
    'cancelled': 'info',
    'returned': 'info'
  }
  return statusMap[status] || 'info'
}

/** 获取商品显示名称 */
function getProductDisplayName(order) {
  // 优先使用后端列表返回的汇总字段（第一个商品名称，多个则以“等”结尾）
  if (order.productNameDisplay) {
    return order.productNameDisplay
  }
  // 首先检查是否有orderItems数组
  if (order.orderItems && order.orderItems.length > 0) {
    const firstProduct = order.orderItems[0]
    if (order.orderItems.length === 1) {
      return firstProduct.productName || '未知商品'
    } else {
      return `${firstProduct.productName || '未知商品'}等`
    }
  }

  // 如果没有orderItems，尝试其他可能的字段
  if (order.productName) {
    return order.productName
  }

  // 如果都没有，返回默认值
  return '暂无商品信息'
}

/** 解析收货信息 */
function getReceiverInfo(receiverInfo) {
  try {
    return JSON.parse(receiverInfo)
  } catch (e) {
    return {
      receiverName: '-',
      receiverPhone: '-',
      receiverAddress: '-',
      remark: '-'
    }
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
  handleQuery()
}

/** 返回商城 */
function handleBack() {
  router.push('/manage/products2')
}

/** 查看订单详情 */
function handleViewDetail(row) {
  const _orderId = row.orderId
  getOrders(_orderId).then(response => {
    currentOrder.value = response.data
    detailVisible.value = true
  })
}

/** 申请售后 */
// 管理端：发货操作
function handleShip(row) {
  if (row.orderStatus === 'shipped') {
    proxy.$modal.msgWarning('该订单已发货')
    return
  }
  if (row.orderStatus === 'cancelled') {
    proxy.$modal.msgWarning('该订单已取消，不能发货')
    return
  }
  proxy.$modal.confirm(`确认对订单【${row.orderNumber}】执行发货吗？`).then(() => {
    return shipOrder(row.orderId)
  }).then(() => {
    proxy.$modal.msgSuccess('发货成功')
    getList()
    // 重新查询待处理订单数量
    loadPendingOrdersCount()
  }).catch(() => {})
}

/** 提交售后申请 */
function submitAfterSales() {
  proxy.$refs["afterSalesFormRef"].validate(valid => {
    if (valid) {
      afterSalesLoading.value = true

      const submitData = {
        ...afterSalesForm.value,
        userId: userStore.id,
        serviceStatus: 'pending', // 默认状态为待处理
        engineerId: null // 初始时没有分配工程师
      }

      addAftersales(submitData).then(response => {
        afterSalesLoading.value = false
        if (response.code === 200) {
          proxy.$modal.msgSuccess("售后申请提交成功")
          afterSalesVisible.value = false
          // 刷新订单列表
          getList()
        } else {
          proxy.$modal.msgError(response.msg || "提交失败")
        }
      }).catch(error => {
        afterSalesLoading.value = false
        console.error('提交售后申请失败:', error)
        proxy.$modal.msgError("提交失败，请稍后重试")
      })
    }
  })
}

// 初始化数据
onMounted(() => {
  getList()
  // 初始化时也查询待处理订单数量
  loadPendingOrdersCount()
  // 加载统计数据
  loadStats()
})

// 组件卸载时清理定时器
onUnmounted(() => {
  if (toShipAnimationTimer) {
    clearInterval(toShipAnimationTimer)
  }
  if (shippedAnimationTimer) {
    clearInterval(shippedAnimationTimer)
  }
})
</script>

<style scoped>
.page-header {
  margin-bottom: 20px;
  padding-bottom: 10px;
  border-bottom: 1px solid #ebeef5;
}

.page-header h2 {
  margin: 0;
  color: #303133;
  font-size: 24px;
}

.page-header p {
  margin: 5px 0 0 0;
  color: #909399;
  font-size: 14px;
}

.order-detail {
  max-height: 600px;
  overflow-y: auto;
}

.receiver-info, .order-items {
  margin-top: 20px;
}

.receiver-info h4, .order-items h4 {
  margin-bottom: 10px;
  color: #303133;
}

/* 操作按钮样式 */
:deep(.el-table .cell .el-button) {
  margin: 0 2px;
}

/* 搜索表单样式优化 */
:deep(.el-form-item) {
  margin-bottom: 18px;
}

/* 统计卡片样式 */
.stat-card {
  text-align: center;
  transition: all 0.3s;
}

.stat-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.stat-card.large-stat {
  height: 140px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.stat-card.small-stat {
  height: 140px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.stat-content {
  width: 100%;
}

.stat-label {
  font-size: 14px;
  color: #909399;
  margin-bottom: 10px;
  font-weight: 500;
}

.stat-card.large-stat .stat-label {
  font-size: 16px;
  margin-bottom: 15px;
}

.stat-value {
  font-size: 32px;
  color: #303133;
  font-weight: bold;
  line-height: 1.2;
}

.stat-card.large-stat .stat-value {
  font-size: 48px;
  color: #409EFF;
}

.stat-value.animated {
  transition: none;
  font-family: 'Arial', sans-serif;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .el-form-item {
    width: 100%;
  }

  .el-form--inline .el-form-item {
    display: block;
    margin-right: 0;
  }

  .el-form--inline .el-form-item .el-input,
  .el-form--inline .el-form-item .el-select {
    width: 100%;
  }

  .stat-card.large-stat .stat-value {
    font-size: 36px;
  }

  .stat-value {
    font-size: 28px;
  }
}
</style>