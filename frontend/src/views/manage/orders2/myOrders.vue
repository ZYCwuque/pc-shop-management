<template>
  <div class="app-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2>购买记录</h2>
      <p>查看您的所有订单记录</p>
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
      <el-col :span="1.5">
        <el-button
            type="info"
            plain
            icon="Back"
            @click="handleBack"
        >返回商城</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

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
      <el-table-column label="商品名称" align="center" prop="productNameDisplay" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.productNameDisplay || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d} {h}:{i}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="420">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleViewDetail(scope.row)">详情</el-button>
          <el-button
              link
              type="danger"
              icon="Close"
              :disabled="scope.row.orderStatus !== 'to_ship'"
              @click="handleCancelOrder(scope.row)"
          >
            取消订单
          </el-button>
          <el-button
              link
              type="success"
              icon="Service"
              @click="handleApplyAfterSales(scope.row)"
              :disabled="scope.row.orderStatus === 'to_ship' || scope.row.orderStatus === 'cancelled' || scope.row.orderStatus === 'returned'"
          >
            申请售后
          </el-button>
          <el-button
              link
              type="warning"
              icon="Close"
              :disabled="!canCancelAfterSales(scope.row)"
              @click="handleCancelAfterSales(scope.row)"
          >
            撤销售后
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
    <el-dialog title="订单详情" v-model="detailVisible" width="800px" append-to-body @close="handleDetailClose">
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
          <el-table :data="mergedOrderItems" border>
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

        <div class="after-sales-history" v-loading="afterSalesHistoryLoading">
          <h4>历史售后情况</h4>
          <div v-if="afterSalesHistory.length === 0" class="no-data">
            <el-empty description="暂无售后记录" :image-size="80" />
          </div>
          <el-table v-else :data="afterSalesHistory" border>
            <el-table-column label="售后序号" align="center" width="80">
              <template #default="scope">
                {{ getAfterSalesHistoryIndex(scope.$index) }}
              </template>
            </el-table-column>
            <el-table-column label="申请商品" align="center" width="140" show-overflow-tooltip>
              <template #default="scope">
                {{ getProductNameForAfterSales(scope.row) }}
              </template>
            </el-table-column>
            <el-table-column label="服务类型" align="center" width="110">
              <template #default="scope">
                <el-tag :type="getServiceTypeType(scope.row.serviceType)">
                  {{ getServiceTypeText(scope.row.serviceType) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="售后状态" align="center" width="110">
              <template #default="scope">
                <el-tag :type="getServiceStatusType(scope.row.serviceStatus)">
                  {{ getServiceStatusText(scope.row.serviceStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="问题描述" prop="problemDescription" show-overflow-tooltip min-width="200" />
            <el-table-column label="操作" align="center" width="100">
              <template #default="scope">
                <el-button link type="primary" @click.stop="handleViewProgress(scope.row)">查看进度</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </el-dialog>

    <!-- 售后进度时间线对话框 -->
    <el-dialog title="售后进度" v-model="progressVisible" width="600px" append-to-body>
      <div v-if="!currentProgressAfterSales" class="loading-progress">
        <el-empty description="加载中..." />
      </div>
      <div v-else class="progress-timeline">
        <el-timeline>
          <!-- 创建售后 -->
          <el-timeline-item
              :timestamp="parseTime(currentProgressAfterSales.createTime, '{y}-{m}-{d} {h}:{i}')"
              placement="top"
              :type="'primary'"
          >
            <div class="timeline-content">
              <h4>创建售后</h4>
              <p>售后申请已提交</p>
            </div>
          </el-timeline-item>

          <!-- 预约时间（仅维修服务和技术咨询显示） -->
          <el-timeline-item
              v-if="isRepairOrConsultation(currentProgressAfterSales.serviceType)"
              :timestamp="currentProgressAfterSales.scheduledDate && currentProgressAfterSales.scheduledTime ? '已预约' : '待预约'"
              placement="top"
              :type="currentProgressAfterSales.scheduledDate && currentProgressAfterSales.scheduledTime ? 'primary' : 'info'"
          >
            <div class="timeline-content">
              <h4>预约时间</h4>
              <p v-if="currentProgressAfterSales.scheduledDate && currentProgressAfterSales.scheduledTime">
                {{ parseTime(currentProgressAfterSales.scheduledDate, '{y}-{m}-{d}') }} {{ currentProgressAfterSales.scheduledTime }}
              </p>
              <p v-else class="text-muted">待预约</p>
            </div>
          </el-timeline-item>

          <!-- 分配工程师（仅维修服务和技术咨询显示） -->
          <el-timeline-item
              v-if="isRepairOrConsultation(currentProgressAfterSales.serviceType)"
              :timestamp="currentProgressAfterSales.engineerName ? '已分配' : '待分配'"
              placement="top"
              :type="currentProgressAfterSales.engineerName ? 'primary' : 'info'"
          >
            <div class="timeline-content">
              <h4>分配工程师</h4>
              <p v-if="currentProgressAfterSales.engineerName">
                {{ currentProgressAfterSales.engineerName }}
              </p>
              <p v-else class="text-muted">待分配工程师</p>
            </div>
          </el-timeline-item>

          <!-- 售后完成 -->
          <el-timeline-item
              :timestamp="getCompletedTimeDisplay(currentProgressAfterSales)"
              placement="top"
              :type="currentProgressAfterSales.serviceStatus === 'completed' ? 'success' : 'info'"
          >
            <div class="timeline-content">
              <h4>售后完成</h4>
              <p v-if="currentProgressAfterSales.serviceStatus === 'completed'">
                售后已完成
              </p>
              <p v-else-if="currentProgressAfterSales.serviceStatus === 'cancelled'">
                售后已取消
              </p>
              <p v-else-if="currentProgressAfterSales.serviceStatus === 'rejected'">
                售后已拒绝
              </p>
              <p v-else class="text-muted">处理中</p>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="progressVisible = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 申请售后对话框 -->
    <el-dialog title="申请售后" v-model="afterSalesVisible" width="600px" append-to-body>
      <el-form ref="afterSalesFormRef" :model="afterSalesForm" :rules="afterSalesRules" label-width="100px">
        <el-form-item label="订单编号">
          <el-input v-model="currentOrder.orderNumber" disabled />
        </el-form-item>
        <el-form-item label="服务类型" prop="serviceType">
          <el-select v-model="afterSalesForm.serviceType" placeholder="请选择服务类型" style="width: 100%" @change="handleServiceTypeChange">
            <el-option label="维修服务" value="repair" />
            <el-option label="退货服务" value="return" />
            <el-option label="换货服务" value="exchange" />
            <el-option label="技术咨询" value="consultation" />
          </el-select>
        </el-form-item>
        <el-form-item
            v-if="needSelectItem"
            label="申请商品"
            prop="itemId"
        >
          <el-select
              v-model="afterSalesForm.itemId"
              placeholder="请选择申请售后的商品"
              style="width: 100%"
              clearable
          >
            <el-option
                v-for="it in (currentOrder?.orderItems || [])"
                :key="it.itemId"
                :label="it.productName"
                :value="it.itemId"
            />
          </el-select>
        </el-form-item>
        <el-form-item 
            v-if="needScheduleTime" 
            label="预约日期" 
            prop="scheduledDate"
        >
          <el-date-picker
              v-model="afterSalesForm.scheduledDate"
              type="date"
              placeholder="选择预约日期"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              :disabled-date="disabledDate"
              clearable
              @change="handleScheduledDateChange"
          />
        </el-form-item>
        <el-form-item 
            v-if="needScheduleTime" 
            label="预约时间段" 
            prop="scheduledTime"
        >
          <el-select 
              v-model="afterSalesForm.scheduledTime" 
              placeholder="请选择预约时间段" 
              style="width: 100%"
              clearable
          >
            <el-option
                v-for="timeSlot in availableTimeSlots"
                :key="timeSlot.value"
                :label="timeSlot.label"
                :value="timeSlot.value"
                :disabled="timeSlot.disabled"
            />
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

<script setup name="PurchaseRecords">
import { listOrders, getOrders, updateOrders } from "@/api/manage/orders"
import { addAftersales, listAftersalesByOrderId, updateAftersales } from "@/api/manage/aftersales"
import useUserStore from '@/store/modules/user'
import { parseTime } from '@/utils/ruoyi'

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
const needScheduleTime = ref(false)
const needSelectItem = ref(false)
const afterSalesHistory = ref([])
const afterSalesHistoryLoading = ref(false)
const orderAfterSalesMap = ref({}) // 存储每个订单的售后记录
const progressVisible = ref(false)
const currentProgressAfterSales = ref(null)

// 所有可用的时间段
const allTimeSlots = [
  { label: '9:00-10:00', value: '9:00-10:00', hour: 9 },
  { label: '10:00-11:00', value: '10:00-11:00', hour: 10 },
  { label: '11:00-12:00', value: '11:00-12:00', hour: 11 },
  { label: '14:00-15:00', value: '14:00-15:00', hour: 14 },
  { label: '15:00-16:00', value: '15:00-16:00', hour: 15 },
  { label: '16:00-17:00', value: '16:00-17:00', hour: 16 }
]

// 合并订单商品：相同商品合并，数量和小计累加
const mergedOrderItems = computed(() => {
  if (!currentOrder.value || !currentOrder.value.orderItems || currentOrder.value.orderItems.length === 0) {
    return []
  }

  const items = currentOrder.value.orderItems
  const mergedMap = new Map()

  for (const item of items) {
    // 使用productId作为合并键（如果存在），否则使用productName
    const mergeKey = item.productId || item.productName

    if (mergedMap.has(mergeKey)) {
      // 如果已存在相同商品，累加数量和金额
      const existingItem = mergedMap.get(mergeKey)
      existingItem.quantity = (parseInt(existingItem.quantity) || 0) + (parseInt(item.quantity) || 0)
      existingItem.itemAmount = (parseFloat(existingItem.itemAmount) || 0) + (parseFloat(item.itemAmount) || 0)
    } else {
      // 新商品，添加到合并列表
      mergedMap.set(mergeKey, {
        ...item,
        quantity: parseInt(item.quantity) || 0,
        itemAmount: parseFloat(item.itemAmount) || 0
      })
    }
  }

  return Array.from(mergedMap.values())
})

// 计算可用的时间段（根据预约日期过滤已过去的时间）
const availableTimeSlots = computed(() => {
  if (!needScheduleTime.value || !afterSalesForm.value.scheduledDate) {
    // 如果没有选择预约日期，返回所有时间段
    return allTimeSlots.map(slot => ({ ...slot, disabled: false }))
  }

  // 检查是否选择的是今天
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const selectedDate = new Date(afterSalesForm.value.scheduledDate)
  selectedDate.setHours(0, 0, 0, 0)

  const isToday = selectedDate.getTime() === today.getTime()

  if (!isToday) {
    // 如果不是今天，返回所有时间段
    return allTimeSlots.map(slot => ({ ...slot, disabled: false }))
  }

  // 如果是今天，过滤掉已经过去的时间段
  const now = new Date()
  const currentHour = now.getHours()
  const currentMinute = now.getMinutes()

  return allTimeSlots.map(slot => {
    // 如果时间段的小时数小于当前小时，或者等于当前小时且当前时间已经超过了时间段的开始时间（整点），则禁用
    // 例如：当前时间是10:30，那么9:00-10:00和10:00-11:00都应该禁用
    // 当前时间是10:00，那么9:00-10:00应该禁用，但10:00-11:00可以选择
    const isPast = slot.hour < currentHour || (slot.hour === currentHour && currentMinute > 0)
    return {
      ...slot,
      disabled: isPast
    }
  })
})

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
    scheduledDate: null,
    scheduledTime: null,
    itemId: null,
  },
  afterSalesRules: {
    serviceType: [
      { required: true, message: "请选择服务类型", trigger: "change" }
    ],
    problemDescription: [
      { required: true, message: "请输入问题描述", trigger: "blur" }
    ],
    scheduledDate: [],
    scheduledTime: [],
    itemId: [],
  }
})

const { queryParams, afterSalesForm, afterSalesRules } = toRefs(data)

/** 查询我的订单列表 */
function getList() {
  loading.value = true
  // 使用现有的订单列表接口，但传入当前用户ID
  const params = {
    ...queryParams.value,
    userId: userStore.id
  }

  listOrders(params).then(response => {
    ordersList.value = response.rows
    total.value = response.total
    loading.value = false
    // 加载每个订单的售后记录，用于判断是否可以撤销售后
    loadOrdersAfterSales()
  }).catch(error => {
    console.error('获取订单列表失败:', error)
    loading.value = false
    proxy.$modal.msgError("获取订单列表失败")
  })
}

/** 加载所有订单的售后记录 */
async function loadOrdersAfterSales() {
  orderAfterSalesMap.value = {}
  // 并发查询所有订单的售后记录
  const promises = ordersList.value.map(async (order) => {
    try {
      const response = await listAftersalesByOrderId(order.orderId)
      const afterSalesList = response.rows || []
      // 存储该订单的所有售后记录
      orderAfterSalesMap.value[order.orderId] = afterSalesList
    } catch (error) {
      console.error(`获取订单 ${order.orderId} 的售后记录失败:`, error)
      orderAfterSalesMap.value[order.orderId] = []
    }
  })
  await Promise.all(promises)
}

/** 判断是否可以撤销售后 */
function canCancelAfterSales(row) {
  const afterSalesList = orderAfterSalesMap.value[row.orderId] || []
  // 只有存在"待处理"状态的售后记录时才能撤销
  return afterSalesList.some(afterSales => afterSales.serviceStatus === 'pending')
}

/** 撤销售后 */
async function handleCancelAfterSales(row) {
  const afterSalesList = orderAfterSalesMap.value[row.orderId] || []
  const pendingAfterSales = afterSalesList.filter(afterSales => afterSales.serviceStatus === 'pending')
  
  if (pendingAfterSales.length === 0) {
    proxy.$modal.msgWarning("该订单没有待处理的售后记录")
    return
  }
  
  try {
    await proxy.$modal.confirm('是否确认撤销该订单的售后申请？')
    
    // 更新所有待处理的售后记录状态为"已取消"
    const updatePromises = pendingAfterSales.map(async (afterSales) => {
      const updateData = {
        afterSalesId: afterSales.afterSalesId,
        orderId: afterSales.orderId,
        userId: afterSales.userId,
        engineerId: afterSales.engineerId,
        serviceType: afterSales.serviceType,
        problemDescription: afterSales.problemDescription,
        serviceStatus: 'cancelled',
        scheduledDate: afterSales.scheduledDate,
        scheduledTime: afterSales.scheduledTime,
        engineerNotes: afterSales.engineerNotes,
        itemId: afterSales.itemId
      }
      return updateAftersales(updateData)
    })
    
    await Promise.all(updatePromises)
    proxy.$modal.msgSuccess("撤销售后成功")
    // 刷新订单列表和售后记录
    getList()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('撤销售后失败:', error)
      proxy.$modal.msgError("撤销售后失败")
    }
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

/** 格式化收货信息显示 */
function formatReceiverInfo(receiverInfo) {
  try {
    const info = JSON.parse(receiverInfo)
    return `${info.receiverName} | ${info.receiverPhone}`
  } catch (e) {
    return receiverInfo
  }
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

/** 取消订单 */
async function handleCancelOrder(row) {
  try {
    await proxy.$modal.confirm('是否确认取消该订单？')
    
    // 先获取订单详情，确保有完整信息
    const orderResponse = await getOrders(row.orderId)
    const orderData = orderResponse.data
    
    // 更新订单状态为已取消
    const updateData = {
      orderId: orderData.orderId,
      orderNumber: orderData.orderNumber,
      userId: orderData.userId,
      totalAmount: orderData.totalAmount,
      orderStatus: 'cancelled',
      receiverInfo: orderData.receiverInfo,
      remark: orderData.remark
    }
    
    await updateOrders(updateData)
    proxy.$modal.msgSuccess("取消订单成功")
    // 刷新订单列表
    getList()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('取消订单失败:', error)
      proxy.$modal.msgError("取消订单失败")
    }
  }
}

/** 查看订单详情 */
function handleViewDetail(row) {
  const _orderId = row.orderId
  getOrders(_orderId).then(response => {
    currentOrder.value = response.data
    detailVisible.value = true
    // 获取该订单的历史售后记录
    loadAfterSalesHistory(_orderId)
  })
}

/** 加载历史售后记录 */
function loadAfterSalesHistory(orderId) {
  afterSalesHistoryLoading.value = true
  listAftersalesByOrderId(orderId).then(response => {
    afterSalesHistory.value = response.rows || []
    afterSalesHistoryLoading.value = false
  }).catch(error => {
    console.error('获取历史售后记录失败:', error)
    afterSalesHistory.value = []
    afterSalesHistoryLoading.value = false
  })
}

/** 获取服务类型文本 */
function getServiceTypeText(serviceType) {
  const typeMap = {
    'repair': '维修服务',
    'return': '退货服务',
    'exchange': '换货服务',
    'consultation': '技术咨询'
  }
  return typeMap[serviceType] || serviceType
}

/** 获取服务类型标签类型 */
function getServiceTypeType(serviceType) {
  const typeMap = {
    'repair': 'warning',
    'return': 'danger',
    'exchange': 'info',
    'consultation': 'primary'
  }
  return typeMap[serviceType] || ''
}

/** 获取售后状态文本 */
function getServiceStatusText(status) {
  const statusMap = {
    'pending': '待处理',
    'completed': '已完成',
    'cancelled': '已取消',
    'rejected': '已拒绝'
  }
  return statusMap[status] || status
}

/** 获取售后状态标签类型 */
function getServiceStatusType(status) {
  const statusMap = {
    'pending': 'warning',
    'completed': 'success',
    'cancelled': 'info',
    'rejected': 'danger'
  }
  return statusMap[status] || ''
}

/** 获取历史售后记录序号 */
function getAfterSalesHistoryIndex(index) {
  // 序号从1开始，基于列表索引
  return index + 1
}

/** 获取售后记录对应的商品名称 */
function getProductNameForAfterSales(afterSales) {
  // 优先使用后端返回的商品名称
  if (afterSales.productName) {
    return afterSales.productName
  }
  // 如果后端没有返回，尝试从订单项中查找
  if (afterSales.itemId && currentOrder.value && currentOrder.value.orderItems) {
    const item = currentOrder.value.orderItems.find(it => it.itemId === afterSales.itemId)
    if (item) {
      return item.productName
    }
  }
  // 如果都没有，返回默认值
  return '全部商品'
}

/** 详情对话框关闭时的处理 */
function handleDetailClose() {
  afterSalesHistory.value = []
  afterSalesHistoryLoading.value = false
}

/** 判断是否为维修服务或技术咨询 */
function isRepairOrConsultation(serviceType) {
  return serviceType === 'repair' || serviceType === 'consultation'
}

/** 获取预约时间显示 */
function getScheduledTimeDisplay(afterSales) {
  if (afterSales.scheduledDate && afterSales.scheduledTime) {
    return parseTime(afterSales.scheduledDate, '{y}-{m}-{d}') + ' ' + afterSales.scheduledTime
  }
  return '待预约'
}

/** 获取完成时间显示 */
function getCompletedTimeDisplay(afterSales) {
  if (afterSales.serviceStatus === 'completed') {
    // 如果有更新时间的字段，可以显示更新时间
    // 这里暂时显示"已完成"
    return '已完成'
  }
  return '待完成'
}

/** 查看进度 */
function handleViewProgress(row) {
  console.log('查看进度按钮被点击', row)
  try {
    currentProgressAfterSales.value = { ...row } // 使用展开运算符创建新对象，避免引用问题
    nextTick(() => {
      progressVisible.value = true
      console.log('progressVisible:', progressVisible.value)
      console.log('currentProgressAfterSales:', currentProgressAfterSales.value)
    })
  } catch (error) {
    console.error('查看进度失败:', error)
    proxy.$modal.msgError('查看进度失败')
  }
}

/** 判断是否需要预约时间 */
function checkNeedScheduleTime(serviceType) {
  return serviceType === 'repair' || serviceType === 'consultation'
}

/** 服务类型改变时的处理 */
function handleServiceTypeChange(value) {
  needScheduleTime.value = checkNeedScheduleTime(value)
  // 是否需要选择具体商品：仅当为维修/咨询 且 订单包含多个商品
  const items = currentOrder.value?.orderItems || []
  needSelectItem.value = (value === 'repair' || value === 'consultation') && items.length > 1

  // 如果不需要预约时间，清空相关字段
  if (!needScheduleTime.value) {
    afterSalesForm.value.scheduledDate = null
    afterSalesForm.value.scheduledTime = null
    // 移除预约时间的验证规则
    if (afterSalesRules.value.scheduledDate) {
      afterSalesRules.value.scheduledDate = []
    }
    if (afterSalesRules.value.scheduledTime) {
      afterSalesRules.value.scheduledTime = []
    }
  } else {
    // 需要预约时间，添加验证规则
    afterSalesRules.value.scheduledDate = [
      { required: true, message: "请选择预约日期", trigger: "change", validator: validateScheduledDate }
    ]
    afterSalesRules.value.scheduledTime = [
      { required: true, message: "请选择预约时间段", trigger: "change" }
    ]
  }

  // 动态设置“申请商品”验证规则
  if (needSelectItem.value) {
    afterSalesRules.value.itemId = [
      { required: true, message: "请选择申请售后的商品", trigger: "change" }
    ]
  } else {
    afterSalesRules.value.itemId = []
    // 如果只包含一个商品，自动选择该商品
    const items2 = currentOrder.value?.orderItems || []
    if ((value === 'repair' || value === 'consultation') && items2.length === 1) {
      afterSalesForm.value.itemId = items2[0].itemId
    } else {
      afterSalesForm.value.itemId = null
    }
  }
  // 清除之前的验证状态
  if (proxy.$refs["afterSalesFormRef"]) {
    proxy.$refs["afterSalesFormRef"].clearValidate(['scheduledDate', 'scheduledTime', 'itemId'])
  }
}

/** 预约日期改变时的处理 */
function handleScheduledDateChange() {
  // 如果选择的日期是今天，并且当前选择的时间段已经过去，则清空时间段选择
  if (afterSalesForm.value.scheduledDate) {
    const today = new Date()
    today.setHours(0, 0, 0, 0)
    const selectedDate = new Date(afterSalesForm.value.scheduledDate)
    selectedDate.setHours(0, 0, 0, 0)

    if (selectedDate.getTime() === today.getTime()) {
      // 如果是今天，检查当前选择的时间段是否已经过去
      const now = new Date()
      const currentHour = now.getHours()
      const currentMinute = now.getMinutes()

      if (afterSalesForm.value.scheduledTime) {
        // 找到当前选择的时间段
        const selectedSlot = allTimeSlots.find(slot => slot.value === afterSalesForm.value.scheduledTime)
        if (selectedSlot) {
          // 如果时间段已经过去，清空选择
          // 时间段已经过去：时间段的小时数小于当前小时，或者等于当前小时且当前分钟数大于0
          const isPast = selectedSlot.hour < currentHour || (selectedSlot.hour === currentHour && currentMinute > 0)
          if (isPast) {
            afterSalesForm.value.scheduledTime = null
          }
        }
      }
    }
  }
  // 清除验证状态
  if (proxy.$refs["afterSalesFormRef"]) {
    proxy.$refs["afterSalesFormRef"].clearValidate('scheduledTime')
  }
}

/** 验证预约日期 */
function validateScheduledDate(rule, value, callback) {
  if (!needScheduleTime.value) {
    callback()
    return
  }
  if (!value) {
    callback(new Error("请选择预约日期"))
    return
  }
  const selectedDate = new Date(value)
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  selectedDate.setHours(0, 0, 0, 0)
  if (selectedDate < today) {
    callback(new Error("预约日期不能是过去的时间"))
    return
  }
  callback()
}

/** 禁用过去的日期 */
function disabledDate(time) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return time.getTime() < today.getTime()
}

/** 申请售后 */
function handleApplyAfterSales(row) {
  // 先重置表单与控制项
  afterSalesForm.value = {
    orderId: row.orderId,
    serviceType: '',
    problemDescription: '',
    scheduledDate: null,
    scheduledTime: null,
    itemId: null,
  }
  needScheduleTime.value = false
  needSelectItem.value = false
  afterSalesRules.value.scheduledDate = []
  afterSalesRules.value.scheduledTime = []
  afterSalesRules.value.itemId = []

  // 拉取订单详情，确保有 orderItems 可用于商品选择
  getOrders(row.orderId).then(response => {
    currentOrder.value = response.data
    afterSalesVisible.value = true
  }).catch(() => {
    // 兜底：即使详情拉取失败，也允许打开，但无法选择商品
    currentOrder.value = row
    afterSalesVisible.value = true
  })
}

/** 提交售后申请 */
function submitAfterSales() {
  // 动态验证规则：如果需要预约时间但没有选择，则添加验证规则
  if (needScheduleTime.value) {
    afterSalesRules.value.scheduledDate = [
      { required: true, message: "请选择预约日期", trigger: "change", validator: validateScheduledDate }
    ]
    afterSalesRules.value.scheduledTime = [
      { required: true, message: "请选择预约时间段", trigger: "change" }
    ]
  } else {
    // 不需要预约时间时，清空验证规则
    afterSalesRules.value.scheduledDate = []
    afterSalesRules.value.scheduledTime = []
  }

  // 动态验证：维修/咨询且多个商品时必须选择商品
  const items3 = currentOrder.value?.orderItems || []
  const needItem = (afterSalesForm.value.serviceType === 'repair' || afterSalesForm.value.serviceType === 'consultation') && items3.length > 1
  afterSalesRules.value.itemId = needItem ? [ { required: true, message: "请选择申请售后的商品", trigger: "change" } ] : []

  proxy.$refs["afterSalesFormRef"].validate(valid => {
    if (valid) {
      afterSalesLoading.value = true

      const submitData = {
        ...afterSalesForm.value,
        userId: userStore.id,
        serviceStatus: 'pending', // 默认状态为待处理
        engineerId: null // 初始时没有分配工程师
      }

      // 携带选中商品的名称（便于后台或工程师查看），后端若未映射会被忽略
      if (submitData.itemId && items3.length) {
        const found = items3.find(it => it.itemId === submitData.itemId)
        if (found) {
          submitData.productName = found.productName
        }
      }

      // 如果不需要预约时间，则不传递预约相关字段
      if (!needScheduleTime.value) {
        delete submitData.scheduledDate
        delete submitData.scheduledTime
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

.receiver-info, .order-items, .after-sales-history {
  margin-top: 20px;
}

.receiver-info h4, .order-items h4, .after-sales-history h4 {
  margin-bottom: 10px;
  color: #303133;
}

.after-sales-history .no-data {
  padding: 20px;
  text-align: center;
}

.progress-timeline {
  padding: 20px;
}

.timeline-content h4 {
  margin: 0 0 8px 0;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
}

.timeline-content p {
  margin: 0;
  color: #606266;
  font-size: 14px;
}

.timeline-content .text-muted {
  color: #909399;
  font-style: italic;
}

/* 操作按钮样式 */
:deep(.el-table .cell .el-button) {
  margin: 0 2px;
}

/* 搜索表单样式优化 */
:deep(.el-form-item) {
  margin-bottom: 18px;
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
}
</style>