<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" label-width="68px">
      <el-form-item label="服务类型" prop="serviceType">
        <el-select
            v-model="queryParams.serviceType"
            placeholder="请选择服务类型"
            clearable
            style="width: 150px"
        >
          <el-option label="全部类型" value="" />
          <el-option label="维修服务" value="repair" />
          <el-option v-if="!isAftersalesRole" label="退货服务" value="return" />
          <el-option v-if="!isAftersalesRole" label="换货服务" value="exchange" />
          <el-option label="技术咨询" value="consultation" />
        </el-select>
      </el-form-item>
      <el-form-item label="售后状态" prop="serviceStatus">
        <el-select
            v-model="queryParams.serviceStatus"
            placeholder="请选择售后状态"
            clearable
            style="width: 150px"
        >
          <el-option label="全部状态" value="" />
          <el-option label="待处理" value="pending" />
          <el-option label="已完成" value="completed" />
          <el-option label="已取消" value="cancelled" />
          <el-option v-if="!isAftersalesRole" label="已拒绝" value="rejected" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 图表区域 - 仅boss角色显示 -->
    <el-row v-if="!isAftersalesRole" :gutter="20" class="mb8">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <span>售后服务类型占比</span>
          </template>
          <div ref="pieChartRef" style="height: 350px;"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <span>售后状态数量</span>
          </template>
          <div ref="barChartRef" style="height: 350px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5" v-if="!isAftersalesRole">
        <el-button
            type="warning"
            plain
            icon="Download"
            @click="handleExport"

        >导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="aftersalesList" @selection-change="handleSelectionChange" style="width: 100%">
      <el-table-column v-if="!isAftersalesRole" type="selection" width="55" align="center" />
      <el-table-column label="售后序号" align="center" width="90">
        <template #default="scope">
          {{ getAfterSalesIndex(scope.$index) }}
        </template>
      </el-table-column>
      <el-table-column label="订单号" align="center" prop="orderNumber" min-width="180" show-overflow-tooltip />
      <el-table-column label="用户名" align="center" prop="userName" width="100" />
      <el-table-column label="服务类型" align="center" prop="serviceType" width="120">
        <template #default="scope">
          <el-tag :type="getServiceTypeType(scope.row.serviceType)">
            {{ getServiceTypeText(scope.row.serviceType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="售后状态" align="center" prop="serviceStatus" width="120">
        <template #default="scope">
          <el-tag :type="getStatusType(scope.row.serviceStatus)">
            {{ getStatusText(scope.row.serviceStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="预约日期" align="center" prop="scheduledDate" width="120">
        <template #default="scope">
          <span>{{ parseTime(scope.row.scheduledDate, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="预约时间" align="center" prop="scheduledTime" width="120" />
      <el-table-column label="创建时间" align="center" prop="createTime" min-width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d} {h}:{i}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" :width="isAftersalesRole ? 140 : 300" fixed="right">
        <template #default="scope">
          <div v-if="isAftersalesRole" class="action-buttons-horizontal">
            <el-button link type="primary" icon="View" @click="handleViewDetail(scope.row)" >详情</el-button>
            <el-button 
                link 
                type="success" 
                icon="Check" 
                :disabled="scope.row.serviceStatus !== 'pending'"
                @click="handleComplete(scope.row)"
            >完成</el-button>
          </div>
          <div v-else>
            <el-button link type="primary" icon="View" @click="handleViewDetail(scope.row)" >详情</el-button>
            <el-button 
                link 
                type="success" 
                icon="User" 
                :disabled="!canAssignEngineer(scope.row)"
                @click="handleAssign(scope.row)"
            >分配</el-button>
            <el-button 
                link 
                type="primary" 
                icon="Check" 
                :disabled="!canApprove(scope.row)"
                @click="handleApprove(scope.row)"
            >同意</el-button>
            <el-button 
                link 
                type="danger" 
                icon="Close" 
                :disabled="scope.row.serviceStatus !== 'pending'"
                @click="handleReject(scope.row)"
            >拒绝</el-button>
          </div>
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

    <!-- 添加或修改售后对话框 -->
    <el-dialog :title="title" v-model="open" width="600px" append-to-body>
      <el-form ref="aftersalesRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item v-if="!isEdit" label="订单ID" prop="orderId">
          <el-input-number v-model="form.orderId" :min="1" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item v-if="!isEdit" label="用户ID" prop="userId">
          <el-input-number v-model="form.userId" :min="1" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="服务类型" prop="serviceType">
          <el-select v-model="form.serviceType" placeholder="请选择服务类型" style="width: 100%">
            <el-option label="维修服务" value="repair" />
            <el-option label="退货服务" value="return" />
            <el-option label="换货服务" value="exchange" />
            <el-option label="技术咨询" value="consultation" />
          </el-select>
        </el-form-item>
        <el-form-item label="售后状态" prop="serviceStatus">
          <el-select v-model="form.serviceStatus" placeholder="请选择售后状态" style="width: 100%">
            <el-option label="待处理" value="pending" />
            <el-option label="已完成" value="completed" />
            <el-option label="已取消" value="cancelled" />
            <el-option label="已拒绝" value="rejected" />
          </el-select>
        </el-form-item>
        <el-form-item label="问题描述" prop="problemDescription">
          <el-input v-model="form.problemDescription" type="textarea" placeholder="请输入问题描述" :rows="4" />
        </el-form-item>
        <el-form-item v-if="isEdit && (form.serviceType === 'repair' || form.serviceType === 'consultation') && !isAftersalesRole" label="工程师分配" prop="engineerId">
          <el-select v-model="form.engineerId" placeholder="请选择工程师" style="width: 100%" filterable :loading="engineerLoading">
            <el-option
                v-for="u in engineerOptions"
                :key="u.userId"
                :label="u.nickName ? (u.nickName + ' (' + u.userName + ')') : u.userName"
                :value="u.userId"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="!isEdit" label="预约日期" prop="scheduledDate">
          <el-date-picker
              v-model="form.scheduledDate"
              type="date"
              placeholder="选择预约日期"
              style="width: 100%"
              value-format="YYYY-MM-DD"
          />
        </el-form-item>
        <el-form-item v-if="!isEdit" label="预约时间段" prop="scheduledTime">
          <el-input v-model="form.scheduledTime" placeholder="请输入预约时间段，如：上午9:00-12:00" />
        </el-form-item>
        <el-form-item v-if="form.serviceType === 'repair' || form.serviceType === 'consultation'" label="工程师备注" prop="engineerNotes">
          <el-input v-model="form.engineerNotes" type="textarea" placeholder="请输入工程师备注" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 分配工程师对话框 -->
    <el-dialog title="分配工程师" v-model="assignVisible" width="500px" append-to-body>
      <el-form ref="assignFormRef" :model="assignForm" :rules="assignRules" label-width="120px">
        <el-form-item label="订单号">
          <el-input v-model="assignForm.orderNumber" disabled />
        </el-form-item>
        <el-form-item label="选择工程师" prop="engineerId">
          <el-select 
              v-model="assignForm.engineerId" 
              placeholder="请选择工程师" 
              style="width: 100%" 
              filterable 
              :loading="engineerLoading"
          >
            <el-option
                v-for="u in engineerOptions"
                :key="u.userId"
                :label="u.nickName ? (u.nickName + ' (' + u.userName + ')') : u.userName"
                :value="u.userId"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitAssign">确 定</el-button>
          <el-button @click="assignVisible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 售后详情对话框 -->
    <el-dialog title="售后详情" v-model="detailVisible" width="800px" append-to-body>
      <div v-if="currentAfterSales" class="aftersales-detail">
        <el-descriptions title="售后基本信息" :column="2" border>
          <el-descriptions-item label="售后序号">{{ currentAfterSalesIndex }}</el-descriptions-item>
          <el-descriptions-item label="订单号">{{ currentAfterSales.orderNumber || '-' }}</el-descriptions-item>
          <el-descriptions-item label="用户名">{{ currentAfterSales.userName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="服务类型">
            <el-tag :type="getServiceTypeType(currentAfterSales.serviceType)">
              {{ getServiceTypeText(currentAfterSales.serviceType) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="售后状态">
            <el-tag :type="getStatusType(currentAfterSales.serviceStatus)">
              {{ getStatusText(currentAfterSales.serviceStatus) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="预约日期">
            {{ currentAfterSales.scheduledDate ? parseTime(currentAfterSales.scheduledDate, '{y}-{m}-{d}') : '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="预约时间段">{{ currentAfterSales.scheduledTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ parseTime(currentAfterSales.createTime) }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-section">
          <el-descriptions title="问题描述" :column="1">
            <el-descriptions-item>
              <el-input
                  :value="currentAfterSales.problemDescription || '-'"
                  type="textarea"
                  :rows="4"
                  readonly
              />
            </el-descriptions-item>
          </el-descriptions>
        </div>

        <div v-if="currentAfterSales.engineerNotes" class="detail-section">
          <h4>工程师备注</h4>
          <p>{{ currentAfterSales.engineerNotes }}</p>
        </div>
      </div>
    </el-dialog>

    <!-- 回到顶部 -->
    <el-backtop :right="40" :bottom="40" />
  </div>
</template>

<script setup name="AfterSales">
import { listAftersales, listMyAftersales, getAftersales, delAftersales, addAftersales, updateAftersales, listEngineers } from "@/api/manage/aftersales"
import useUserStore from "@/store/modules/user"
import * as echarts from 'echarts'

const { proxy } = getCurrentInstance()
const userStore = useUserStore()

const aftersalesList = ref([])
const open = ref(false)
const isEdit = ref(false)
const engineerOptions = ref([])
const engineerLoading = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")
const detailVisible = ref(false)
const currentAfterSales = ref(null)
const currentAfterSalesIndex = ref('-')
const assignVisible = ref(false)
const assignForm = ref({
  afterSalesId: null,
  engineerId: null,
  orderNumber: null,
  afterSalesIndex: null
})
const assignRules = ref({
  engineerId: [
    { required: true, message: "请选择工程师", trigger: "change" }
  ]
})
const pieChartRef = ref(null)
const barChartRef = ref(null)
let pieChartInstance = null
let barChartInstance = null
let resizeHandler = null
const allAftersalesDataForChart = ref([]) // 用于图表统计的所有数据

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    serviceType: null,
    serviceStatus: null
  },
  rules: {
    orderId: [
      { required: true, message: "订单ID不能为空", trigger: "blur" }
    ],
    userId: [
      { required: true, message: "用户ID不能为空", trigger: "blur" }
    ],
    serviceType: [
      { required: true, message: "服务类型不能为空", trigger: "change" }
    ],
    serviceStatus: [
      { required: true, message: "售后状态不能为空", trigger: "change" }
    ],
    problemDescription: [
      { required: true, message: "问题描述不能为空", trigger: "blur" }
    ]
  }
})

const { queryParams, form, rules } = toRefs(data)

/** 计算售后序号 */
function getAfterSalesIndex(index) {
  // 序号 = (当前页码 - 1) * 每页大小 + 当前行索引 + 1
  return (queryParams.value.pageNum - 1) * queryParams.value.pageSize + index + 1
}

// 判断是否是 AfterSales 角色（兼容多种大小写格式）
const isAftersalesRole = computed(() => {
  try {
    if (!userStore) {
      console.log('userStore 不存在')
      return false
    }
    const roles = userStore.roles || []
    // 展开 Proxy 数组获取实际值
    const rolesArray = Array.isArray(roles) ? [...roles] : []
    console.log('当前用户角色列表:', rolesArray)
    console.log('角色列表类型:', typeof roles, Array.isArray(roles))
    if (!Array.isArray(rolesArray)) {
      console.warn('roles 不是数组:', rolesArray)
      return false
    }
    // 兼容多种可能的角色名称格式：Aftersales, AfterSales, aftersales 等
    const isAftersales = rolesArray.some(role => {
      const roleStr = String(role || '').toLowerCase()
      return roleStr === 'aftersales'
    })
    console.log('是否为 AfterSales 角色:', isAftersales)
    return isAftersales
  } catch (error) {
    console.error('获取用户角色失败:', error)
    return false
  }
})

/** 查询售后列表 */
function getList() {
  loading.value = true
  try {
    console.log('开始获取售后列表，是否为 AfterSales 角色:', isAftersalesRole.value)
    // 如果是 AfterSales 角色，调用 /my 接口获取分配给自己的售后记录
    // 否则调用 /list 接口获取所有售后记录
    const apiCall = isAftersalesRole.value ? listMyAftersales(queryParams.value) : listAftersales(queryParams.value)
    console.log('调用的API:', isAftersalesRole.value ? '/manage/aftersales/my' : '/manage/aftersales/list')
    apiCall.then(response => {
      console.log('获取售后列表成功:', response)
      aftersalesList.value = response.rows || []
      total.value = response.total || 0
      loading.value = false
      // 注意：图表数据不会因为筛选条件或翻页而更新
      // 图表只在页面初始化或数据库数据变化时更新
    }).catch(error => {
      console.error('获取售后列表失败 - 详细信息:', {
        error,
        message: error.message,
        response: error.response,
        status: error.response?.status,
        data: error.response?.data
      })
      loading.value = false
      aftersalesList.value = []
      total.value = 0
      const errorMsg = error.response?.data?.msg || error.message || '未知错误'
      proxy.$modal.msgError("获取售后列表失败: " + errorMsg)
    })
  } catch (error) {
    console.error('调用API失败 - 异常:', error)
    loading.value = false
    aftersalesList.value = []
    total.value = 0
    proxy.$modal.msgError("获取售后列表失败: " + (error.message || '未知错误'))
  }
}

/** 获取服务类型文本 */
function getServiceTypeText(type) {
  const typeMap = {
    'repair': '维修服务',
    'return': '退货服务',
    'exchange': '换货服务',
    'consultation': '技术咨询'
  }
  return typeMap[type] || type
}

/** 获取服务类型标签类型 */
function getServiceTypeType(type) {
  const typeMap = {
    'repair': 'warning',
    'return': 'danger',
    'exchange': 'info',
    'consultation': 'success'
  }
  return typeMap[type] || 'info'
}

/** 获取售后状态文本 */
function getStatusText(status) {
  const statusMap = {
    'pending': '待处理',
    'completed': '已完成',
    'cancelled': '已取消',
    'rejected': '已拒绝'
  }
  return statusMap[status] || status
}

/** 获取售后状态标签类型 */
function getStatusType(status) {
  const statusMap = {
    'pending': 'warning',
    'completed': 'success',
    'cancelled': 'info',
    'rejected': 'danger'
  }
  return statusMap[status] || 'info'
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  queryParams.value.serviceType = null
  queryParams.value.serviceStatus = null
  handleQuery()
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.afterSalesId)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加售后"
  isEdit.value = false
  // 新增时需要校验订单ID、用户ID
  rules.value.orderId = [ { required: true, message: "订单ID不能为空", trigger: "blur" } ]
  rules.value.userId = [ { required: true, message: "用户ID不能为空", trigger: "blur" } ]
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const afterSalesId = row ? row.afterSalesId : ids.value[0]
  getAftersales(afterSalesId).then(response => {
    form.value = response.data
    isEdit.value = true
    // 加载工程师列表（只有管理员需要）
    if (!isAftersalesRole.value) {
      loadEngineerOptions()
    }
    // 处理日期格式 - 如果scheduledDate存在且不为空，则格式化
    if (form.value.scheduledDate) {
      try {
        // 使用 proxy.parseTime 访问全局方法
        form.value.scheduledDate = proxy.parseTime(form.value.scheduledDate, '{y}-{m}-{d}')
      } catch (e) {
        console.warn('日期格式化失败:', e)
        // 如果格式化失败，保持原值
      }
    } else {
      // 如果scheduledDate为null或undefined，设置为null
      form.value.scheduledDate = null
    }
    // 编辑时不校验订单ID、用户ID
    rules.value.orderId = []
    rules.value.userId = []
    open.value = true
    title.value = "修改售后"
  }).catch(error => {
    console.error('获取售后详情失败:', error)
    const errorStatus = error.response?.status
    const errorCode = error.response?.data?.code
    const errorResponseCode = error.response?.data?.code
    
    // 提取角色的辅助函数
    function extractRoles(roles) {
      if (!roles) return []
      let rolesArray = []
      try {
        if (Array.isArray(roles)) {
          rolesArray = [...roles]
        } else if (roles instanceof Set) {
          rolesArray = Array.from(roles)
        } else if (typeof roles.forEach === 'function') {
          roles.forEach(role => rolesArray.push(role))
        } else if (roles.length !== undefined) {
          rolesArray = Array.from(roles)
        } else {
          try {
            rolesArray = [...roles]
          } catch (e) {
            console.warn('无法展开 roles:', e)
          }
        }
      } catch (e) {
        console.warn('提取角色失败:', e)
      }
      
      return rolesArray.map(role => {
        // 如果是对象，尝试提取 roleKey
        if (typeof role === 'object' && role !== null) {
          return String(role.roleKey || role.role_key || role.key || role || '').trim()
        }
        return String(role || '').trim()
      }).filter(r => r)
    }
    
    // 检查是否是 boss 或 admin 角色
    const roles = userStore?.roles || []
    const rolesArray = extractRoles(roles)
    console.log('handleUpdate - 角色提取:', {
      originalRoles: roles,
      extractedRoles: rolesArray,
      errorStatus,
      errorCode,
      errorResponseCode
    })
    
    const isBossRole = rolesArray.some(role => {
      const roleStr = role.toLowerCase()
      const matches = roleStr === 'boss'
      if (matches) {
        console.log('✅ handleUpdate - 检测到 boss 角色！', { role, roleStr })
      } else {
        console.log('检查角色:', role, '->', roleStr, '是否匹配 boss:', false)
      }
      return matches
    })
    const isAdminRole = rolesArray.some(role => {
      const roleStr = role.toLowerCase()
      return roleStr === 'admin'
    })
    const hasAuthorizedRole = isAftersalesRole.value || isBossRole || isAdminRole
    
    console.log('handleUpdate - 角色检查结果:', {
      isAftersalesRole: isAftersalesRole.value,
      isBossRole,
      isAdminRole,
      hasAuthorizedRole
    })
    
    // 如果是有权限的角色（AfterSales、boss、admin）且是权限相关错误，不显示错误弹窗
    if (hasAuthorizedRole && (errorStatus === 403 || errorCode === 403 || errorResponseCode === 403)) {
      console.warn('有权限的角色访问被拒绝，已静默处理（不显示错误弹窗）')
      // 不显示额外的错误消息
      return
    }
    // 其他错误正常显示
    proxy.$modal.msgError("获取售后详情失败: " + (error.response?.data?.msg || error.message || '未知错误'))
  })
}

// 加载工程师下拉选项
function loadEngineerOptions() {
  engineerLoading.value = true
  // 使用售后管理专用的工程师列表接口，该接口会自动过滤出nick_name包含"售后工程师"的用户
  listEngineers().then(res => {
    // 后端已经过滤好了，直接使用
    engineerOptions.value = res.rows || []
    engineerLoading.value = false
  }).catch(error => {
    console.warn('加载工程师列表失败:', error)
    engineerOptions.value = []
    engineerLoading.value = false
  })
}

/** 查看详情按钮操作 */
function handleViewDetail(row) {
  const afterSalesId = row.afterSalesId
  // 计算售后序号
  const index = aftersalesList.value.findIndex(item => item.afterSalesId === afterSalesId)
  currentAfterSalesIndex.value = index >= 0 ? getAfterSalesIndex(index) : '-'
  
  getAftersales(afterSalesId).then(response => {
    currentAfterSales.value = response.data
    detailVisible.value = true
  }).catch(error => {
    console.error('获取售后详情失败:', error)
    proxy.$modal.msgError("获取售后详情失败")
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["aftersalesRef"].validate(valid => {
    if (valid) {
      if (form.value.afterSalesId != null) {
        updateAftersales(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
          // 更新图表数据（因为数据库数据变化了）
          if (!isAftersalesRole.value) {
            loadAllDataForChart()
          }
        }).catch(error => {
          console.error('修改售后失败:', error)
          proxy.$modal.msgError("修改失败")
        })
      } else {
        addAftersales(form.value).then(response => {
          proxy.$modal.msgSuccess("新增成功")
          open.value = false
          getList()
          // 更新图表数据（因为数据库数据变化了）
          if (!isAftersalesRole.value) {
            loadAllDataForChart()
          }
        }).catch(error => {
          console.error('新增售后失败:', error)
          proxy.$modal.msgError("新增失败")
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const afterSalesIds = row ? row.afterSalesId : ids.value
  proxy.$modal.confirm('是否确认删除选中的售后记录？').then(() => {
    const deleteIds = Array.isArray(afterSalesIds) ? afterSalesIds : [afterSalesIds]
    return delAftersales(deleteIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
    // 更新图表数据（因为数据库数据变化了）
    if (!isAftersalesRole.value) {
      loadAllDataForChart()
    }
  }).catch(error => {
    console.error('删除售后失败:', error)
    proxy.$modal.msgError("删除失败")
  })
}

/** 判断是否可以分配工程师 */
function canAssignEngineer(row) {
  // 只有维修服务或技术咨询才能分配
  const canAssignByType = row.serviceType === 'repair' || row.serviceType === 'consultation'
  // 已完成、已拒绝或已取消状态不能分配
  const canAssignByStatus = row.serviceStatus !== 'completed' && row.serviceStatus !== 'rejected' && row.serviceStatus !== 'cancelled'
  return canAssignByType && canAssignByStatus
}

/** 分配按钮操作 */
function handleAssign(row) {
  // 加载工程师列表
  loadEngineerOptions()
  // 计算售后序号（在当前列表中查找索引）
  const index = aftersalesList.value.findIndex(item => item.afterSalesId === row.afterSalesId)
  const afterSalesIndex = index >= 0 ? getAfterSalesIndex(index) : '-'
  
  assignForm.value = {
    afterSalesId: row.afterSalesId,
    engineerId: row.engineerId || null,
    orderNumber: row.orderNumber || '-',
    afterSalesIndex: afterSalesIndex
  }
  assignVisible.value = true
}

/** 提交分配 */
function submitAssign() {
  proxy.$refs["assignFormRef"].validate(valid => {
    if (valid) {
      // 先获取当前售后记录，然后更新工程师ID
      getAftersales(assignForm.value.afterSalesId).then(response => {
        const currentData = response.data
        const updateData = {
          afterSalesId: currentData.afterSalesId,
          orderId: currentData.orderId,
          userId: currentData.userId,
          engineerId: assignForm.value.engineerId,
          serviceType: currentData.serviceType,
          problemDescription: currentData.problemDescription,
          serviceStatus: currentData.serviceStatus,
          scheduledDate: currentData.scheduledDate,
          scheduledTime: currentData.scheduledTime,
          engineerNotes: currentData.engineerNotes,
          itemId: currentData.itemId
        }
        return updateAftersales(updateData)
      }).then(() => {
        assignVisible.value = false
        getList()
        proxy.$modal.msgSuccess("分配成功")
        // 更新图表数据（因为数据库数据变化了）
        if (!isAftersalesRole.value) {
          loadAllDataForChart()
        }
      }).catch(error => {
        console.error('分配工程师失败:', error)
        proxy.$modal.msgError("分配失败")
      })
    }
  })
}

/** 判断是否可以同意（仅退货服务和换货服务，且状态为待处理） */
function canApprove(row) {
  // 只有退货服务或换货服务才能同意
  const canApproveByType = row.serviceType === 'return' || row.serviceType === 'exchange'
  // 只有待处理状态才能同意
  const canApproveByStatus = row.serviceStatus === 'pending'
  return canApproveByType && canApproveByStatus
}

/** 同意按钮操作 */
function handleApprove(row) {
  proxy.$modal.confirm('是否确认同意该售后申请？').then(() => {
    const updateData = {
      afterSalesId: row.afterSalesId,
      orderId: row.orderId,
      userId: row.userId,
      engineerId: row.engineerId,
      serviceType: row.serviceType,
      problemDescription: row.problemDescription,
      serviceStatus: 'completed',
      scheduledDate: row.scheduledDate,
      scheduledTime: row.scheduledTime,
      engineerNotes: row.engineerNotes,
      itemId: row.itemId
    }
    return updateAftersales(updateData)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("同意成功")
    // 更新图表数据（因为数据库数据变化了）
    if (!isAftersalesRole.value) {
      loadAllDataForChart()
    }
  }).catch(error => {
    if (error !== 'cancel') {
      console.error('同意售后失败:', error)
      proxy.$modal.msgError("同意失败")
    }
  })
}

/** 完成按钮操作 */
function handleComplete(row) {
  proxy.$modal.confirm('是否确认完成该售后任务？').then(() => {
    const updateData = {
      afterSalesId: row.afterSalesId,
      orderId: row.orderId,
      userId: row.userId,
      engineerId: row.engineerId,
      serviceType: row.serviceType,
      problemDescription: row.problemDescription,
      serviceStatus: 'completed',
      scheduledDate: row.scheduledDate,
      scheduledTime: row.scheduledTime,
      engineerNotes: row.engineerNotes,
      itemId: row.itemId
    }
    return updateAftersales(updateData)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("完成成功")
    // 更新图表数据（因为数据库数据变化了）
    if (!isAftersalesRole.value) {
      loadAllDataForChart()
    }
  }).catch(error => {
    if (error !== 'cancel') {
      console.error('完成售后失败:', error)
      proxy.$modal.msgError("完成失败")
    }
  })
}

/** 拒绝按钮操作 */
function handleReject(row) {
  proxy.$modal.confirm('是否确认拒绝该售后申请？').then(() => {
    const updateData = {
      afterSalesId: row.afterSalesId,
      orderId: row.orderId,
      userId: row.userId,
      engineerId: row.engineerId,
      serviceType: row.serviceType,
      problemDescription: row.problemDescription,
      serviceStatus: 'rejected',
      scheduledDate: row.scheduledDate,
      scheduledTime: row.scheduledTime,
      engineerNotes: row.engineerNotes,
      itemId: row.itemId
    }
    return updateAftersales(updateData)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("拒绝成功")
    // 更新图表数据（因为数据库数据变化了）
    if (!isAftersalesRole.value) {
      loadAllDataForChart()
    }
  }).catch(error => {
    if (error !== 'cancel') {
      console.error('拒绝售后失败:', error)
      proxy.$modal.msgError("拒绝失败")
    }
  })
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('manage/aftersales/export', {
    ...queryParams.value
  }, `aftersales_${new Date().getTime()}.xlsx`)
}

// 取消按钮
function cancel() {
  open.value = false
  reset()
}

// 表单重置
function reset() {
  form.value = {
    afterSalesId: null,
    orderId: null,
    userId: null,
    engineerId: null,
    serviceType: null,
    serviceStatus: 'pending',
    problemDescription: null,
    scheduledDate: null,
    scheduledTime: null,
    engineerNotes: null,
    orderNumber: null,
    userName: null
  }
  proxy.resetForm("aftersalesRef")
}

/** 加载所有数据用于图表统计（不受筛选条件影响） */
function loadAllDataForChart() {
  if (isAftersalesRole.value) return
  
  // 构建查询参数，不包含任何筛选条件，只获取所有数据
  const chartQueryParams = {
    pageNum: 1,
    pageSize: 10000 // 设置一个很大的值来获取所有数据
    // 不包含 serviceType、serviceStatus 等筛选条件
  }
  
  const apiCall = listAftersales(chartQueryParams)
  apiCall.then(response => {
    allAftersalesDataForChart.value = response.rows || []
    // 更新图表（如果图表还未初始化，会自动初始化）
    nextTick(() => {
      updateCharts()
    })
  }).catch(error => {
    console.error('获取图表数据失败:', error)
    // 如果获取失败，使用当前页数据作为后备
    allAftersalesDataForChart.value = []
  })
}

/** 统计各服务类型的数量 */
function getServiceTypeStats() {
  const stats = {
    'repair': 0,
    'return': 0,
    'exchange': 0,
    'consultation': 0
  }
  
  // 使用所有数据统计，如果没有则使用当前页数据作为后备
  const dataSource = allAftersalesDataForChart.value.length > 0 
    ? allAftersalesDataForChart.value 
    : aftersalesList.value
  
  dataSource.forEach(item => {
    if (item.serviceType && stats.hasOwnProperty(item.serviceType)) {
      stats[item.serviceType]++
    }
  })
  
  return stats
}

/** 统计各售后状态的数量 */
function getServiceStatusStats() {
  const stats = {
    'pending': 0,
    'completed': 0,
    'cancelled': 0,
    'rejected': 0
  }
  
  // 使用所有数据统计，如果没有则使用当前页数据作为后备
  const dataSource = allAftersalesDataForChart.value.length > 0 
    ? allAftersalesDataForChart.value 
    : aftersalesList.value
  
  dataSource.forEach(item => {
    if (item.serviceStatus && stats.hasOwnProperty(item.serviceStatus)) {
      stats[item.serviceStatus]++
    }
  })
  
  return stats
}

/** 初始化饼图 */
function initPieChart() {
  if (!pieChartRef.value || isAftersalesRole.value) return
  
  pieChartInstance = echarts.init(pieChartRef.value)
  updatePieChart()
}

/** 更新饼图 */
function updatePieChart() {
  if (!pieChartInstance) return
  
  const stats = getServiceTypeStats()
  const totalCount = Object.values(stats).reduce((sum, count) => sum + count, 0)
  
  const pieData = [
    { 
      value: stats.repair, 
      name: '维修服务',
      itemStyle: { color: '#E6A23C' }
    },
    { 
      value: stats.return, 
      name: '退货服务',
      itemStyle: { color: '#F56C6C' }
    },
    { 
      value: stats.exchange, 
      name: '换货服务',
      itemStyle: { color: '#409EFF' }
    },
    { 
      value: stats.consultation, 
      name: '技术咨询',
      itemStyle: { color: '#67C23A' }
    }
  ].filter(item => item.value > 0) // 只显示有数据的项
  
  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{a} <br/>{b}: {c} ({d}%)'
    },
    legend: {
      orient: 'vertical',
      left: 'left',
      top: 'middle'
    },
    series: [
      {
        name: '售后服务类型',
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: true,
          formatter: '{b}\n{c} ({d}%)'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 16,
            fontWeight: 'bold'
          }
        },
        data: pieData
      }
    ]
  }
  
  pieChartInstance.setOption(option, true)
}

/** 初始化柱状图 */
function initBarChart() {
  if (!barChartRef.value || isAftersalesRole.value) return
  
  barChartInstance = echarts.init(barChartRef.value)
  updateBarChart()
}

/** 更新柱状图 */
function updateBarChart() {
  if (!barChartInstance) return
  
  const stats = getServiceStatusStats()
  
  // 定义状态对应的颜色
  const statusColors = {
    'pending': '#E6A23C',    // 待处理 - 橙色
    'completed': '#67C23A',  // 已完成 - 绿色
    'cancelled': '#909399',  // 已取消 - 灰色
    'rejected': '#F56C6C'    // 已拒绝 - 红色
  }
  
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: ['待处理', '已完成', '已取消', '已拒绝'],
      axisTick: {
        alignWithLabel: true
      }
    },
    yAxis: {
      type: 'value',
      name: '数量'
    },
    series: [
      {
        name: '数量',
        type: 'bar',
        barWidth: '60%',
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowColor: 'rgba(0, 0, 0, 0.5)'
          }
        },
        data: [
          {
            value: stats.pending,
            itemStyle: { color: statusColors.pending }
          },
          {
            value: stats.completed,
            itemStyle: { color: statusColors.completed }
          },
          {
            value: stats.cancelled,
            itemStyle: { color: statusColors.cancelled }
          },
          {
            value: stats.rejected,
            itemStyle: { color: statusColors.rejected }
          }
        ],
        label: {
          show: true,
          position: 'top',
          formatter: '{c}'
        }
      }
    ]
  }
  
  barChartInstance.setOption(option, true)
}

/** 更新所有图表 */
function updateCharts() {
  nextTick(() => {
    // 如果图表还未初始化，先初始化
    if (!pieChartInstance && pieChartRef.value && !isAftersalesRole.value) {
      initPieChart()
    } else {
      updatePieChart()
    }
    
    if (!barChartInstance && barChartRef.value && !isAftersalesRole.value) {
      initBarChart()
    } else {
      updateBarChart()
    }
  })
}

// 初始化数据
onMounted(() => {
  getList()
  // 如果是boss角色，加载所有数据用于图表统计
  if (!isAftersalesRole.value) {
    // 加载图表数据（会在数据加载完成后初始化图表）
    loadAllDataForChart()
    nextTick(() => {
      // 处理窗口resize事件
      resizeHandler = () => {
        if (pieChartInstance) {
          pieChartInstance.resize()
        }
        if (barChartInstance) {
          barChartInstance.resize()
        }
      }
      window.addEventListener('resize', resizeHandler)
    })
  }
})

// 组件卸载时销毁图表
onUnmounted(() => {
  if (pieChartInstance) {
    pieChartInstance.dispose()
    pieChartInstance = null
  }
  if (barChartInstance) {
    barChartInstance.dispose()
    barChartInstance = null
  }
  if (resizeHandler) {
    window.removeEventListener('resize', resizeHandler)
    resizeHandler = null
  }
})
</script>

<style scoped>
.app-container {
  padding: 20px;
}

.aftersales-detail {
  max-height: 600px;
  overflow-y: auto;
}

/* 确保表格宽度自适应并填充容器 */
:deep(.el-table) {
  width: 100% !important;
}

:deep(.el-table__header-wrapper),
:deep(.el-table__body-wrapper) {
  width: 100% !important;
}

/* 确保表格容器占满宽度 */
.app-container {
  width: 100%;
  box-sizing: border-box;
}

.detail-section {
  margin-top: 20px;
}

.detail-section :deep(.el-descriptions__body) {
  background-color: transparent;
}

.detail-section :deep(.el-descriptions__table) {
  border: none;
}

.detail-section :deep(.el-descriptions-item__cell) {
  border: none;
  padding: 0;
}

.detail-section h4 {
  margin-bottom: 10px;
  color: #303133;
}

.detail-section p {
  color: #606266;
  line-height: 1.8;
}

.el-form-item {
  margin-bottom: 18px;
}

/* 操作按钮样式 */
:deep(.el-table .cell .el-button) {
  margin: 0 2px;
}

/* AfterSales角色下的按钮横向排列 */
.action-buttons-horizontal {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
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