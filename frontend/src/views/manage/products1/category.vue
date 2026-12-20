<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" label-width="68px">
      <el-form-item label="分类名称" prop="categoryName">
        <el-input
            v-model="queryParams.categoryName"
            placeholder="请输入分类名称"
            clearable
            @keyup.enter="handleQuery"
            style="width: 180px"
        />
      </el-form-item>
      <el-form-item label="分类代码" prop="categoryCode">
        <el-select
            v-model="queryParams.categoryCode"
            placeholder="请选择分类代码"
            clearable
            filterable
            style="width: 180px"
        >
          <el-option
              v-for="code in categoryCodeOptions"
              :key="code"
              :label="code"
              :value="code"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select
            v-model="queryParams.status"
            placeholder="分类状态"
            clearable
            style="width: 120px"
        >
          <el-option label="全部" value="" />
          <el-option label="启用" value="1" />
          <el-option label="禁用" value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 图表区域 -->
    <el-row :gutter="20" class="mb8">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <span>商品分类数量占比</span>
          </template>
          <div ref="pieChartRef" style="height: 350px;"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <span>商品分类数量统计</span>
          </template>
          <div ref="barChartRef" style="height: 350px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
            type="primary"
            plain
            icon="Plus"
            @click="handleAdd"

        >新增分类</el-button>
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

    <el-table v-loading="loading" :data="categoryList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <!-- 分类序号列 -->
      <el-table-column label="分类序号" align="center" width="80">
        <template #default="scope">
          {{ getCategoryIndex(scope.$index) }}
        </template>
      </el-table-column>
      <el-table-column label="分类代码" align="center" prop="categoryCode" width="120" />
      <el-table-column label="分类名称" align="center" prop="categoryName" />
      <el-table-column label="状态" align="center" prop="status" width="100">
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
            {{ scope.row.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="商品数量" align="center" width="120">
        <template #default="scope">
          <el-tooltip :content="`查看${scope.row.categoryName}分类下的商品`" placement="top">
            <el-button link type="primary" @click="handleViewProducts(scope.row)">
              {{ getProductCountText(scope.row) }}
            </el-button>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column label="分类描述" align="center" prop="description" show-overflow-tooltip />
      <el-table-column label="创建时间" align="center" prop="createTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime, '{y}-{m}-{d}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="280">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" >编辑</el-button>
          <el-button
              link
              :type="scope.row.status === 1 ? 'warning' : 'success'"
              :icon="scope.row.status === 1 ? 'Close' : 'Check'"
              @click="handleToggleStatus(scope.row)"

              :disabled="scope.row.status === 1 && getProductCount(scope.row.categoryCode) > 0"
          >
            {{ scope.row.status === 1 ? '禁用' : '启用' }}
          </el-button>
          <el-button link type="primary" icon="View" @click="handleViewProducts(scope.row)">查看商品</el-button>
          <el-button
              link
              type="danger"
              icon="Delete"
              @click="handleDelete(scope.row)"

              :disabled="getProductCount(scope.row.categoryCode) > 0"
          >删除</el-button>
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

    <!-- 添加或修改分类对话框 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body>
      <el-form ref="categoryRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="分类代码" prop="categoryCode">
          <el-input v-model="form.categoryCode" placeholder="请输入分类代码（英文）" :disabled="!!form.categoryId" />
          <div class="el-form-item__tip" v-if="!form.categoryId">
            分类代码创建后不可修改，请谨慎填写
          </div>
        </el-form-item>
        <el-form-item label="分类名称" prop="categoryName">
          <el-input v-model="form.categoryName" placeholder="请输入分类名称" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status" :disabled="formDisableStatus">
            <el-radio :label="1">启用</el-radio>
            <el-radio :label="0">禁用</el-radio>
          </el-radio-group>
          <div v-if="formDisableStatus" class="el-form-item__error">
            该分类下存在商品，无法禁用
          </div>
        </el-form-item>
        <el-form-item label="分类描述" prop="description">
          <el-input v-model="form.description" type="textarea" placeholder="请输入分类描述" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="Category">
import { listCategory, getCategory, delCategory, addCategory, updateCategory } from "@/api/manage/category"
import { listProducts, getCategoryStats } from "@/api/manage/products"
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'

const { proxy } = getCurrentInstance()
const router = useRouter()

const categoryList = ref([])
const open = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")

// 存储分类商品数量
const categoryProductCounts = ref(new Map())
// 存储分类代码选项
const categoryCodeOptions = ref([])

// 图表相关
const pieChartRef = ref(null)
const barChartRef = ref(null)
let pieChartInstance = null
let barChartInstance = null
let resizeHandler = null
// 存储所有分类的商品数量统计（用于图表）
const allCategoryStats = ref([])

const data = reactive({
  form: {},
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    categoryCode: null,
    categoryName: null,
    status: null
  },
  rules: {
    categoryCode: [
      { required: true, message: "分类代码不能为空", trigger: "blur" },
      { pattern: /^[a-zA-Z][a-zA-Z0-9_]*$/, message: "分类代码必须以字母开头，只能包含字母、数字和下划线", trigger: "blur" }
    ],
    categoryName: [
      { required: true, message: "分类名称不能为空", trigger: "blur" }
    ],
    status: [
      { required: true, message: "状态不能为空", trigger: "change" }
    ]
  }
})

const { queryParams, form, rules } = toRefs(data)

// 计算属性：表单是否禁用状态选项
const formDisableStatus = computed(() => {
  return form.value.categoryId && form.value.status === 1 && getProductCount(form.value.categoryCode) > 0
})

/** 查询分类列表 */
function getList() {
  loading.value = true
  listCategory(queryParams.value).then(response => {
    categoryList.value = response.rows
    total.value = response.total
    loading.value = false

    // 获取每个分类的商品数量
    getCategoryProductCounts()
    // 更新分类代码选项
    updateCategoryCodeOptions()
  }).catch(error => {
    console.error('获取分类列表失败:', error)
    loading.value = false
    proxy.$modal.msgError("获取分类列表失败")
  })
}

/** 获取分类商品数量 */
function getCategoryProductCounts() {
  // 清空之前的数量
  categoryProductCounts.value.clear()

  // 为每个分类获取商品数量
  const promises = categoryList.value.map(category => {
    return new Promise((resolve) => {
      const productQuery = {
        category: category.categoryCode,
        pageNum: 1,
        pageSize: 1 // 我们只需要数量，所以只取1条记录
      }

      listProducts(productQuery).then(response => {
        const count = response.total || 0
        categoryProductCounts.value.set(category.categoryCode, count)
        resolve()
      }).catch(error => {
        console.error(`获取分类 ${category.categoryName} 商品数量失败:`, error)
        categoryProductCounts.value.set(category.categoryCode, 0)
        resolve()
      })
    })
  })

  // 等待所有请求完成
  Promise.all(promises).then(() => {
    console.log('所有分类商品数量获取完成:', categoryProductCounts.value)
    // 更新图表数据
    loadAllCategoryStatsForChart()
  })
}

/** 加载所有分类的商品数量统计（用于图表） */
async function loadAllCategoryStatsForChart() {
  try {
    // 先获取所有分类（不分页）
    const allCategoriesResponse = await listCategory({
      pageNum: 1,
      pageSize: 10000, // 获取所有分类
      categoryCode: null,
      categoryName: null,
      status: null
    })
    
    const allCategories = allCategoriesResponse.rows || []
    
    // 获取每个分类的商品数量
    const statsPromises = allCategories.map(async (category) => {
      try {
        const productQuery = {
          category: category.categoryCode,
          pageNum: 1,
          pageSize: 1
        }
        const response = await listProducts(productQuery)
        return {
          categoryName: category.categoryName,
          categoryCode: category.categoryCode,
          productCount: response.total || 0
        }
      } catch (error) {
        console.error(`获取分类 ${category.categoryName} 商品数量失败:`, error)
        return {
          categoryName: category.categoryName,
          categoryCode: category.categoryCode,
          productCount: 0
        }
      }
    })
    
    const stats = await Promise.all(statsPromises)
    // 过滤掉商品数量为0的分类（可选，根据需求决定是否显示）
    allCategoryStats.value = stats.filter(stat => stat.productCount > 0)
    
    // 更新图表
    updateCharts()
  } catch (error) {
    console.error('加载分类统计失败:', error)
  }
}

/** 更新分类代码选项 */
function updateCategoryCodeOptions() {
  // 从分类列表中提取所有分类代码
  const codes = categoryList.value.map(category => category.categoryCode).filter(Boolean)
  // 去重并排序
  categoryCodeOptions.value = [...new Set(codes)].sort()
}

/** 获取指定分类的商品数量 */
function getProductCount(categoryCode) {
  return categoryProductCounts.value.get(categoryCode) || 0
}

/** 获取商品数量显示文本 */
function getProductCountText(row) {
  const count = getProductCount(row.categoryCode)
  return `${count} 个商品`
}

/** 计算分类序号 */
function getCategoryIndex(index) {
  // 序号 = (当前页码 - 1) * 每页大小 + 当前行索引 + 1
  return (queryParams.value.pageNum - 1) * queryParams.value.pageSize + index + 1
}

// 取消按钮
function cancel() {
  open.value = false
  reset()
}

// 表单重置
function reset() {
  form.value = {
    categoryId: null,
    categoryCode: null,
    categoryName: null,
    status: 1,
    description: null
  }
  proxy.resetForm("categoryRef")
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  // 重置查询参数，注意状态要设置为null而不是空字符串
  queryParams.value.categoryCode = null
  queryParams.value.categoryName = null
  queryParams.value.status = null
  handleQuery()
}

// 多选框选中数据
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.categoryId)
  single.value = selection.length != 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = "添加分类"
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const categoryId = row.categoryId || ids.value
  getCategory(categoryId).then(response => {
    form.value = response.data
    open.value = true
    title.value = "修改分类"
  }).catch(error => {
    console.error('获取分类详情失败:', error)
    proxy.$modal.msgError("获取分类详情失败")
  })
}

/** 切换分类状态 */
function handleToggleStatus(row) {
  const action = row.status === 1 ? '禁用' : '启用'
  const newStatus = row.status === 1 ? 0 : 1

  // 如果是禁用操作，检查是否有商品
  if (newStatus === 0) {
    const productCount = getProductCount(row.categoryCode)
    if (productCount > 0) {
      proxy.$modal.msgError(`分类【${row.categoryName}】下存在 ${productCount} 个商品，无法禁用`)
      return
    }
  }

  proxy.$modal.confirm(`确认要${action}分类"${row.categoryName}"吗？`).then(() => {
    const updateData = {
      ...row,
      status: newStatus
    }

    updateCategory(updateData).then(response => {
      proxy.$modal.msgSuccess(`${action}成功`)
      getList()
      // 更新图表
      loadAllCategoryStatsForChart()
    }).catch(error => {
      console.error(`${action}分类失败:`, error)
      if (error.response && error.response.data) {
        proxy.$modal.msgError(error.response.data.msg || `${action}失败`)
      } else {
        proxy.$modal.msgError(`${action}失败`)
      }
    })
  }).catch(() => {
    proxy.$modal.msgInfo('已取消操作')
  })
}

/** 查看该分类下的商品 - 修复路由跳转 */
function handleViewProducts(row) {
  // 使用正确的路由路径跳转到商品管理页面，并传递分类参数
  router.push({
    path: '/manage/products',
    query: {
      category: row.categoryCode,
      categoryName: row.categoryName
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const categoryIds = row.categoryId || ids.value

  // 检查是否有商品
  let hasProducts = false
  let categoryWithProducts = []

  if (Array.isArray(categoryIds)) {
    categoryIds.forEach(categoryId => {
      const category = categoryList.value.find(cat => cat.categoryId === categoryId)
      if (category && getProductCount(category.categoryCode) > 0) {
        hasProducts = true
        categoryWithProducts.push(category.categoryName)
      }
    })
  } else {
    const category = categoryList.value.find(cat => cat.categoryId === categoryIds)
    if (category && getProductCount(category.categoryCode) > 0) {
      hasProducts = true
      categoryWithProducts.push(category.categoryName)
    }
  }

  if (hasProducts) {
    proxy.$modal.msgError(`分类【${categoryWithProducts.join('、')}】下存在商品，无法删除`)
    return
  }

  proxy.$modal.confirm('是否确认删除选中的分类？').then(() => {
    const deleteIds = Array.isArray(categoryIds) ? categoryIds : [categoryIds]
    return delCategory(deleteIds)
  }).then(() => {
    getList()
    proxy.$modal.msgSuccess("删除成功")
    // 更新图表
    loadAllCategoryStatsForChart()
  }).catch(error => {
    console.error('删除分类失败:', error)
    if (error.response && error.response.data) {
      proxy.$modal.msgError(error.response.data.msg || "删除失败")
    } else {
      proxy.$modal.msgError("删除失败")
    }
  })
}

/** 提交按钮 */
function submitForm() {
  proxy.$refs["categoryRef"].validate(valid => {
    if (valid) {
      // 检查是否要禁用一个有商品的分类
      if (form.value.categoryId && form.value.status === 0) {
        const productCount = getProductCount(form.value.categoryCode)
        if (productCount > 0) {
          proxy.$modal.msgError(`该分类下存在 ${productCount} 个商品，无法禁用`)
          return
        }
      }

      if (form.value.categoryId != null) {
        updateCategory(form.value).then(response => {
          proxy.$modal.msgSuccess("修改成功")
          open.value = false
          getList()
          // 更新图表
          loadAllCategoryStatsForChart()
        }).catch(error => {
          console.error('修改分类失败:', error)
          if (error.response && error.response.data) {
            proxy.$modal.msgError(error.response.data.msg || "修改失败")
          } else {
            proxy.$modal.msgError("修改失败")
          }
        })
      } else {
        addCategory(form.value).then(response => {
          proxy.$modal.msgSuccess("新增成功")
          open.value = false
          getList()
          // 更新图表
          loadAllCategoryStatsForChart()
        }).catch(error => {
          console.error('新增分类失败:', error)
          proxy.$modal.msgError("新增失败")
        })
      }
    }
  })
}

/** 导出按钮操作 */
function handleExport() {
  proxy.download('manage/category/export', {
    ...queryParams.value
  }, `category_${new Date().getTime()}.xlsx`)
}

/** 初始化饼图 */
function initPieChart() {
  if (!pieChartRef.value) return
  
  pieChartInstance = echarts.init(pieChartRef.value)
  updatePieChart()
}

/** 更新饼图 */
function updatePieChart() {
  if (!pieChartInstance) return
  
  const stats = allCategoryStats.value
  const totalCount = stats.reduce((sum, item) => sum + item.productCount, 0)
  
  if (totalCount === 0) {
    // 如果没有数据，显示空状态
    pieChartInstance.setOption({
      title: {
        text: '暂无数据',
        left: 'center',
        top: 'center',
        textStyle: {
          fontSize: 16,
          color: '#909399'
        }
      }
    }, true)
    return
  }
  
  const pieData = stats.map(item => ({
    value: item.productCount,
    name: item.categoryName
  }))
  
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
        name: '商品分类',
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
  if (!barChartRef.value) return
  
  barChartInstance = echarts.init(barChartRef.value)
  updateBarChart()
}

/** 更新柱状图 */
function updateBarChart() {
  if (!barChartInstance) return
  
  const stats = allCategoryStats.value
  
  // 按商品数量从多到少排序
  const sortedStats = [...stats].sort((a, b) => b.productCount - a.productCount)
  
  if (sortedStats.length === 0) {
    // 如果没有数据，显示空状态
    barChartInstance.setOption({
      title: {
        text: '暂无数据',
        left: 'center',
        top: 'center',
        textStyle: {
          fontSize: 16,
          color: '#909399'
        }
      }
    }, true)
    return
  }
  
  const categoryNames = sortedStats.map(item => item.categoryName)
  const productCounts = sortedStats.map(item => item.productCount)
  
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
      data: categoryNames,
      axisLabel: {
        rotate: 30, // 如果分类名称太长，可以旋转
        interval: 0 // 显示所有标签
      },
      axisTick: {
        alignWithLabel: true
      }
    },
    yAxis: {
      type: 'value',
      name: '商品数量'
    },
    series: [
      {
        name: '商品数量',
        type: 'bar',
        barWidth: '60%',
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowColor: 'rgba(0, 0, 0, 0.5)'
          }
        },
        data: productCounts.map(count => ({
          value: count,
          itemStyle: {
            color: '#409EFF'
          }
        })),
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
    if (!pieChartInstance && pieChartRef.value) {
      initPieChart()
    } else {
      updatePieChart()
    }
    
    if (!barChartInstance && barChartRef.value) {
      initBarChart()
    } else {
      updateBarChart()
    }
  })
}

// 初始化数据
onMounted(() => {
  getList()
  // 加载图表数据
  loadAllCategoryStatsForChart()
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
})

// 组件卸载时清理
onUnmounted(() => {
  if (resizeHandler) {
    window.removeEventListener('resize', resizeHandler)
  }
  if (pieChartInstance) {
    pieChartInstance.dispose()
    pieChartInstance = null
  }
  if (barChartInstance) {
    barChartInstance.dispose()
    barChartInstance = null
  }
})
</script>

<style scoped>
.app-container {
  padding: 20px;
}

.el-form-item {
  margin-bottom: 18px;
}

.el-form-item__tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  margin-top: 4px;
}

.el-form-item__error {
  color: #f56c6c;
  font-size: 12px;
  line-height: 1;
  padding-top: 4px;
  position: absolute;
  top: 100%;
  left: 0;
}

/* 优化表格操作按钮的间距 */
.el-table .cell .el-button {
  margin: 0 2px;
}

/* 分类序号列样式 */
:deep(.el-table .category-index-column) {
  font-weight: bold;
  color: #409eff;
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