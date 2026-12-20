# 售后管理页面Echart图表实现详解

## 📁 涉及的文件

### 1. 前端主要文件
- **`frontend/src/views/manage/aftersales/index.vue`** - 售后管理页面（包含Echart图表的所有实现）

### 2. 前端依赖文件
- **`frontend/src/api/manage/aftersales.js`** - 售后API接口文件
- **`echarts`** - Echarts图表库（npm包）

### 3. 后端主要文件
- **`backend/ruoyi-manage/src/main/java/com/ruoyi/manage/controller/AfterSalesController.java`** - 售后Controller层
- **`backend/ruoyi-manage/src/main/java/com/ruoyi/manage/service/IAfterSalesService.java`** - 售后Service接口
- **`backend/ruoyi-manage/src/main/java/com/ruoyi/manage/service/impl/AfterSalesServiceImpl.java`** - 售后Service实现层
- **`backend/ruoyi-manage/src/main/java/com/ruoyi/manage/mapper/AfterSalesMapper.java`** - 售后Mapper接口
- **`backend/ruoyi-manage/src/main/resources/mapper/manage/AfterSalesMapper.xml`** - 售后MyBatis XML映射文件
- **`backend/ruoyi-manage/src/main/java/com/ruoyi/manage/domain/AfterSales.java`** - 售后实体类

---

## 🎯 核心功能模块

### 一、模板部分（Template）- HTML结构

**位置：** `frontend/src/views/manage/aftersales/index.vue` 第38-56行

```vue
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
```

**关键点：**
- **`v-if="!isAftersalesRole"`** - 条件渲染，只有非售后工程师角色（boss/admin）才显示图表
- **`el-row` 和 `el-col`** - Element Plus的栅格布局系统
- **`:gutter="20"`** - 列间距20px
- **`el-card`** - 卡片容器，提供标题和内容区域
- **`ref="pieChartRef"`** - 饼图DOM引用
- **`ref="barChartRef"`** - 柱状图DOM引用
- **`style="height: 350px;"`** - 图表容器高度（Echarts需要明确的容器尺寸）

---

### 二、脚本部分（Script）- 数据逻辑

#### 1. **导入Echarts库**

**位置：** 第298行

```javascript
import * as echarts from 'echarts'
```

**功能：**
- 导入Echarts图表库
- 使用 `* as echarts` 导入所有Echarts功能

---

#### 2. **响应式数据定义**

**位置：** 第330-335行

```javascript
const pieChartRef = ref(null)  // 饼图DOM引用
const barChartRef = ref(null)  // 柱状图DOM引用
let pieChartInstance = null    // 饼图实例
let barChartInstance = null    // 柱状图实例
let resizeHandler = null       // 窗口resize事件处理器
const allAftersalesDataForChart = ref([])  // 用于图表统计的所有数据
```

**功能说明：**
- **`pieChartRef` / `barChartRef`** - Vue 3的ref，用于获取DOM元素
- **`pieChartInstance` / `barChartInstance`** - Echarts图表实例，用于操作图表
- **`resizeHandler`** - 窗口大小改变事件处理器，用于图表自适应
- **`allAftersalesDataForChart`** - 存储所有售后数据（不受筛选条件影响），用于图表统计

---

#### 3. **角色判断** - `isAftersalesRole` 计算属性

**位置：** 第372-399行

```javascript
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
```

**功能说明：**
- 判断当前用户是否为售后工程师角色
- 兼容多种大小写格式（Aftersales、AfterSales、aftersales）
- 如果是售后工程师角色，不显示图表（只显示分配给自己的售后记录）
- 如果是boss/admin角色，显示图表和所有售后记录

---

#### 4. **加载图表数据** - `loadAllDataForChart()` 函数

**位置：** 第914-937行

```javascript
/** 加载所有数据用于图表统计（不受筛选条件影响） */
function loadAllDataForChart() {
  if (isAftersalesRole.value) return  // 售后工程师角色不加载图表数据
  
  // 构建查询参数，不包含任何筛选条件，只获取所有数据
  const chartQueryParams = {
    pageNum: 1,
    pageSize: 10000  // 设置一个很大的值来获取所有数据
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
```

**功能说明：**
- 专门用于图表统计的数据加载函数
- **不受筛选条件影响**：查询参数不包含 `serviceType`、`serviceStatus` 等筛选条件
- **获取所有数据**：设置 `pageSize: 10000` 获取尽可能多的数据
- **数据存储**：将数据存储到 `allAftersalesDataForChart` 中
- **自动更新图表**：数据加载完成后调用 `updateCharts()` 更新图表

**API调用链：**
```
loadAllDataForChart()
  → listAftersales(chartQueryParams)
    → HTTP GET: /manage/aftersales/list?pageNum=1&pageSize=10000
      → 后端Controller: AfterSalesController.list()
        → 后端Service: AfterSalesServiceImpl.selectAfterSalesList()
          → 后端Mapper: AfterSalesMapper.selectAfterSalesList()
            → MyBatis XML: AfterSalesMapper.xml
              → 数据库: tb_after_sales 表
                → 返回所有售后记录（不受筛选条件影响）
```

**调用时机：**
- 页面初始化时（`onMounted`）
- 新增售后成功后
- 修改售后成功后
- 删除售后成功后
- 分配工程师成功后

---

#### 5. **统计数据计算函数**

##### a) `getServiceTypeStats()` - 统计各服务类型的数量

**位置：** 第939-960行

```javascript
/** 统计各服务类型的数量 */
function getServiceTypeStats() {
  const stats = {
    'repair': 0,        // 维修服务
    'return': 0,        // 退货服务
    'exchange': 0,     // 换货服务
    'consultation': 0  // 技术咨询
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
```

**功能说明：**
- 统计四种服务类型的数量
- **数据源优先级**：
  1. 优先使用 `allAftersalesDataForChart`（所有数据）
  2. 如果没有，使用 `aftersalesList`（当前页数据）作为后备
- **统计逻辑**：遍历数据源，根据 `serviceType` 字段累加计数
- **返回格式**：`{ repair: 10, return: 5, exchange: 3, consultation: 8 }`

---

##### b) `getServiceStatusStats()` - 统计各售后状态的数量

**位置：** 第962-983行

```javascript
/** 统计各售后状态的数量 */
function getServiceStatusStats() {
  const stats = {
    'pending': 0,      // 待处理
    'completed': 0,    // 已完成
    'cancelled': 0,    // 已取消
    'rejected': 0      // 已拒绝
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
```

**功能说明：**
- 统计四种售后状态的数量
- **数据源优先级**：与 `getServiceTypeStats()` 相同
- **统计逻辑**：遍历数据源，根据 `serviceStatus` 字段累加计数
- **返回格式**：`{ pending: 15, completed: 20, cancelled: 5, rejected: 3 }`

---

#### 6. **饼图实现**

##### a) `initPieChart()` - 初始化饼图

**位置：** 第985-991行

```javascript
/** 初始化饼图 */
function initPieChart() {
  if (!pieChartRef.value || isAftersalesRole.value) return
  
  pieChartInstance = echarts.init(pieChartRef.value)
  updatePieChart()
}
```

**功能说明：**
- 检查DOM引用和角色权限
- 使用 `echarts.init()` 初始化图表实例
- 调用 `updatePieChart()` 更新图表数据

**Echarts初始化：**
- `echarts.init(dom)` - 在指定的DOM元素上初始化Echarts实例
- 返回图表实例，用于后续操作（更新、销毁等）

---

##### b) `updatePieChart()` - 更新饼图

**位置：** 第993-1061行

```javascript
/** 更新饼图 */
function updatePieChart() {
  if (!pieChartInstance) return
  
  const stats = getServiceTypeStats()
  const totalCount = Object.values(stats).reduce((sum, count) => sum + count, 0)
  
  const pieData = [
    { 
      value: stats.repair, 
      name: '维修服务',
      itemStyle: { color: '#E6A23C' }  // 橙色
    },
    { 
      value: stats.return, 
      name: '退货服务',
      itemStyle: { color: '#F56C6C' }  // 红色
    },
    { 
      value: stats.exchange, 
      name: '换货服务',
      itemStyle: { color: '#409EFF' }  // 蓝色
    },
    { 
      value: stats.consultation, 
      name: '技术咨询',
      itemStyle: { color: '#67C23A' }  // 绿色
    }
  ].filter(item => item.value > 0)  // 只显示有数据的项
  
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
        radius: ['40%', '70%'],  // 环形饼图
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
```

**功能说明：**
- 获取统计数据并转换为饼图数据格式
- **数据过滤**：只显示数量大于0的服务类型
- **颜色配置**：为每种服务类型设置不同颜色
- **Echarts配置**：
  - `tooltip` - 提示框配置
  - `legend` - 图例配置（垂直布局，左侧显示）
  - `series` - 系列配置
    - `type: 'pie'` - 饼图类型
    - `radius: ['40%', '70%']` - 环形饼图（内半径40%，外半径70%）
    - `itemStyle` - 样式配置（圆角、边框）
    - `label` - 标签配置（显示名称、数量、百分比）
    - `emphasis` - 高亮配置（鼠标悬停时放大标签）

**Echarts配置详解：**

1. **tooltip（提示框）**
   - `trigger: 'item'` - 触发类型为数据项
   - `formatter: '{a} <br/>{b}: {c} ({d}%)'` - 格式化显示
     - `{a}` - 系列名称
     - `{b}` - 数据项名称
     - `{c}` - 数据值
     - `{d}` - 百分比

2. **legend（图例）**
   - `orient: 'vertical'` - 垂直布局
   - `left: 'left'` - 左侧对齐
   - `top: 'middle'` - 垂直居中

3. **series（系列）**
   - `name: '售后服务类型'` - 系列名称
   - `type: 'pie'` - 图表类型为饼图
   - `radius: ['40%', '70%']` - 环形饼图
   - `itemStyle.borderRadius: 10` - 圆角边框
   - `itemStyle.borderColor: '#fff'` - 白色边框
   - `itemStyle.borderWidth: 2` - 边框宽度2px

---

#### 7. **柱状图实现**

##### a) `initBarChart()` - 初始化柱状图

**位置：** 第1063-1069行

```javascript
/** 初始化柱状图 */
function initBarChart() {
  if (!barChartRef.value || isAftersalesRole.value) return
  
  barChartInstance = echarts.init(barChartRef.value)
  updateBarChart()
}
```

**功能说明：**
- 与饼图初始化逻辑相同
- 在柱状图DOM元素上初始化Echarts实例

---

##### b) `updateBarChart()` - 更新柱状图

**位置：** 第1071-1148行

```javascript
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
```

**功能说明：**
- 获取状态统计数据并转换为柱状图数据格式
- **颜色映射**：为每种状态设置对应的颜色
- **Echarts配置**：
  - `tooltip` - 提示框配置（坐标轴触发）
  - `grid` - 网格配置（图表位置和大小）
  - `xAxis` - X轴配置（分类轴，显示状态名称）
  - `yAxis` - Y轴配置（数值轴，显示数量）
  - `series` - 系列配置
    - `type: 'bar'` - 柱状图类型
    - `barWidth: '60%'` - 柱子宽度
    - `emphasis` - 高亮配置（鼠标悬停时显示阴影）
    - `label` - 标签配置（在柱子顶部显示数值）

**Echarts配置详解：**

1. **tooltip（提示框）**
   - `trigger: 'axis'` - 触发类型为坐标轴
   - `axisPointer.type: 'shadow'` - 指示器类型为阴影

2. **grid（网格）**
   - `left: '3%'` - 左边距3%
   - `right: '4%'` - 右边距4%
   - `bottom: '3%'` - 底边距3%
   - `containLabel: true` - 包含坐标轴标签

3. **xAxis（X轴）**
   - `type: 'category'` - 分类轴
   - `data: ['待处理', '已完成', '已取消', '已拒绝']` - 分类数据
   - `axisTick.alignWithLabel: true` - 刻度线与标签对齐

4. **yAxis（Y轴）**
   - `type: 'value'` - 数值轴
   - `name: '数量'` - 轴名称

5. **series（系列）**
   - `name: '数量'` - 系列名称
   - `type: 'bar'` - 图表类型为柱状图
   - `barWidth: '60%'` - 柱子宽度为分类轴宽度的60%
   - `emphasis.itemStyle` - 高亮样式（阴影效果）
   - `label.show: true` - 显示标签
   - `label.position: 'top'` - 标签位置在顶部
   - `label.formatter: '{c}'` - 标签格式为数值

---

#### 8. **图表更新函数** - `updateCharts()`

**位置：** 第1150-1166行

```javascript
/** 更新所有图表 */
function updateCharts() {
  nextTick(() => {
    // 如果饼图未初始化，先初始化
    if (!pieChartInstance && pieChartRef.value && !isAftersalesRole.value) {
      initPieChart()
    } else {
      updatePieChart()
    }
    
    // 如果柱状图未初始化，先初始化
    if (!barChartInstance && barChartRef.value && !isAftersalesRole.value) {
      initBarChart()
    } else {
      updateBarChart()
    }
  })
}
```

**功能说明：**
- 统一更新所有图表
- **智能初始化**：如果图表未初始化，先初始化；否则直接更新
- **使用 `nextTick()`**：确保DOM更新完成后再操作图表
- **角色检查**：只有非售后工程师角色才更新图表

---

#### 9. **生命周期钩子**

##### a) `onMounted()` - 组件挂载时

**位置：** 第1168-1188行

```javascript
// 初始化数据
onMounted(() => {
  getList()  // 获取售后列表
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
```

**功能说明：**
- 组件挂载时调用
- **获取列表数据**：调用 `getList()` 获取当前页的售后列表
- **加载图表数据**：如果是boss角色，调用 `loadAllDataForChart()` 加载所有数据
- **窗口resize监听**：添加窗口大小改变事件监听器，自动调整图表大小

**窗口resize处理：**
- 当浏览器窗口大小改变时，调用图表的 `resize()` 方法
- 确保图表始终适应容器大小

---

##### b) `onUnmounted()` - 组件卸载时

**位置：** 第1190-1204行

```javascript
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
```

**功能说明：**
- 组件卸载时调用
- **销毁图表实例**：调用 `dispose()` 方法释放图表资源
- **清理引用**：将实例设置为 `null`
- **移除事件监听**：移除窗口resize事件监听器，防止内存泄漏

**资源清理的重要性：**
- 防止内存泄漏
- 避免事件监听器残留
- 确保图表资源正确释放

---

### 三、样式部分（Style）- CSS

**位置：** 第1207-1293行

图表相关的样式主要通过Element Plus的 `el-card` 组件提供，没有额外的自定义样式。

**图表容器样式：**
- 通过 `style="height: 350px;"` 内联样式设置高度
- 通过 `el-card` 组件提供卡片样式和阴影效果

---

## 🔄 后端实现详解

### 一、Controller层 - `AfterSalesController.java`

**文件路径：** `backend/ruoyi-manage/src/main/java/com/ruoyi/manage/controller/AfterSalesController.java`

#### 1. **查询售后列表** - `list()` 方法

**位置：** 第45-55行

```java
@PreAuthorize("@ss.hasPermi('manage:aftersales:list') or @ss.hasRole('boss') or @ss.hasRole('admin') or @ss.hasRole('buyer')")
@GetMapping("/list")
public TableDataInfo list(AfterSales afterSales) {
    // 如果是buyer角色，只允许查询自己的售后记录
    if (getUserId() != null && SecurityUtils.hasRole("buyer")) {
        afterSales.setUserId(getUserId());
    }
    startPage();
    List<AfterSales> list = afterSalesService.selectAfterSalesList(afterSales);
    return getDataTable(list);
}
```

**功能说明：**
- **`@GetMapping("/list")`** - 处理GET请求，映射到 `/manage/aftersales/list` 路径
- **`@PreAuthorize`** - 权限控制，允许boss、admin、buyer角色访问
- **权限过滤** - 如果是buyer角色，自动设置userId，只查询自己的售后记录
- **`startPage()`** - 开启PageHelper分页
- **`getDataTable(list)`** - 封装分页数据返回

**图表数据查询：**
- 前端调用时传入 `pageSize: 10000`，获取尽可能多的数据
- 不传入筛选条件（`serviceType`、`serviceStatus` 等），获取所有数据

**返回数据格式：**
```json
{
  "code": 200,
  "msg": "操作成功",
  "rows": [
    {
      "afterSalesId": 1,
      "orderId": 100,
      "userId": 1,
      "serviceType": "repair",
      "serviceStatus": "pending",
      "createTime": "2025-10-20 10:00:00",
      ...
    }
  ],
  "total": 100
}
```

---

### 二、Service接口层 - `IAfterSalesService.java`

**文件路径：** `backend/ruoyi-manage/src/main/java/com/ruoyi/manage/service/IAfterSalesService.java`

**核心方法：** `selectAfterSalesList()` - 第28行

```java
/**
 * 查询售后列表
 * 
 * @param afterSales 售后
 * @return 售后集合
 */
public List<AfterSales> selectAfterSalesList(AfterSales afterSales);
```

**功能说明：**
- 定义Service接口，提供售后列表查询的抽象方法
- 由实现类 `AfterSalesServiceImpl` 具体实现

---

### 三、Service实现层 - `AfterSalesServiceImpl.java`

**文件路径：** `backend/ruoyi-manage/src/main/java/com/ruoyi/manage/service/impl/AfterSalesServiceImpl.java`

**核心方法：** `selectAfterSalesList()` - 第46-50行

```java
@Override
public List<AfterSales> selectAfterSalesList(AfterSales afterSales)
{
    return afterSalesMapper.selectAfterSalesList(afterSales);
}
```

**功能说明：**
- **`@Service`** - Spring注解，标识为业务层组件
- **`@Autowired`** - 自动注入 `AfterSalesMapper` 依赖
- 直接调用Mapper层方法，查询售后列表

---

### 四、Mapper接口层 - `AfterSalesMapper.java`

**文件路径：** `backend/ruoyi-manage/src/main/java/com/ruoyi/manage/mapper/AfterSalesMapper.java`

**核心方法：** `selectAfterSalesList()` - 第28行

```java
/**
 * 查询售后列表
 * 
 * @param afterSales 售后
 * @return 售后集合
 */
public List<AfterSales> selectAfterSalesList(AfterSales afterSales);
```

**功能说明：**
- MyBatis Mapper接口，定义数据库操作方法
- 方法名对应MyBatis XML中的SQL语句ID

---

### 五、MyBatis XML映射文件 - `AfterSalesMapper.xml`

**文件路径：** `backend/ruoyi-manage/src/main/resources/mapper/manage/AfterSalesMapper.xml`

#### 1. **查询售后列表SQL** - `selectAfterSalesList`

**位置：** 第51-65行

```xml
<select id="selectAfterSalesList" parameterType="AfterSales" resultMap="AfterSalesResult">
    <include refid="selectAfterSalesVo"/>
    <where>
        <if test="orderId != null "> and a.order_id = #{orderId}</if>
        <if test="userId != null "> and a.user_id = #{userId}</if>
        <if test="engineerId != null "> and a.engineer_id = #{engineerId}</if>
        <if test="serviceType != null  and serviceType != ''"> and a.service_type = #{serviceType}</if>
        <if test="problemDescription != null  and problemDescription != ''"> and a.problem_description = #{problemDescription}</if>
        <if test="serviceStatus != null  and serviceStatus != ''"> and a.service_status = #{serviceStatus}</if>
        <if test="scheduledDate != null "> and a.scheduled_date = #{scheduledDate}</if>
        <if test="scheduledTime != null  and scheduledTime != ''"> and a.scheduled_time = #{scheduledTime}</if>
        <if test="engineerNotes != null  and engineerNotes != ''"> and a.engineer_notes = #{engineerNotes}</if>
    </where>
    order by a.create_time desc
</select>
```

**功能说明：**
- **动态SQL**：根据查询参数动态生成WHERE条件
- **图表数据查询**：当查询参数不包含筛选条件时，返回所有数据
- **多表关联**：通过 `<include refid="selectAfterSalesVo"/>` 引用SQL片段，包含多表JOIN查询

**SQL片段定义：** 第26-49行
```xml
<sql id="selectAfterSalesVo">
    select
    a.after_sales_id,
    a.order_id,
    a.user_id,
    a.engineer_id,
    a.service_type,
    a.problem_description,
    a.service_status,
    a.scheduled_date,
    a.scheduled_time,
    a.engineer_notes,
    a.create_time,
    o.order_number,
    u.user_name as user_name,
    a.item_id,
    oi.product_name,
    e.nick_name as engineer_name
    from tb_after_sales a
    left join tb_orders o on a.order_id = o.order_id
    left join sys_user u on a.user_id = u.user_id
    left join tb_order_items oi on a.item_id = oi.item_id
    left join sys_user e on a.engineer_id = e.user_id
</sql>
```

**多表关联说明：**
- `tb_after_sales a` - 主表（售后记录表）
- `tb_orders o` - 订单表（获取订单编号）
- `sys_user u` - 用户表（获取用户名）
- `tb_order_items oi` - 订单项表（获取商品名称）
- `sys_user e` - 工程师表（获取工程师昵称）

**实际执行的SQL示例（图表数据查询）：**
```sql
-- 当查询参数为 {pageNum: 1, pageSize: 10000} 时（无筛选条件）
SELECT 
    a.after_sales_id,
    a.order_id,
    a.user_id,
    a.engineer_id,
    a.service_type,
    a.problem_description,
    a.service_status,
    a.scheduled_date,
    a.scheduled_time,
    a.engineer_notes,
    a.create_time,
    o.order_number,
    u.user_name as user_name,
    a.item_id,
    oi.product_name,
    e.nick_name as engineer_name
FROM tb_after_sales a
LEFT JOIN tb_orders o ON a.order_id = o.order_id
LEFT JOIN sys_user u ON a.user_id = u.user_id
LEFT JOIN tb_order_items oi ON a.item_id = oi.item_id
LEFT JOIN sys_user e ON a.engineer_id = e.user_id
ORDER BY a.create_time DESC
LIMIT 0, 10000  -- PageHelper自动添加分页
```

---

### 六、实体类 - `AfterSales.java`

**文件路径：** `backend/ruoyi-manage/src/main/java/com/ruoyi/manage/domain/AfterSales.java`

**关键字段（用于图表统计）：**
```java
private String serviceType;     // 服务类型：repair/return/exchange/consultation
private String serviceStatus;   // 售后状态：pending/completed/cancelled/rejected
```

**字段说明：**
- **`serviceType`** - 用于饼图统计，统计各服务类型的数量
- **`serviceStatus`** - 用于柱状图统计，统计各状态的数量

---

## 🔄 完整数据流

```
1. 页面加载（boss角色）
   ↓
2. onMounted() 生命周期
   ↓
3. getList() 调用（获取当前页数据）
   ↓
4. loadAllDataForChart() 调用（获取所有数据）
   ↓
5. listAftersales({pageNum: 1, pageSize: 10000}) API请求
   ↓
6. 后端返回所有售后记录
   ↓
7. allAftersalesDataForChart.value = response.rows
   ↓
8. nextTick() → updateCharts()
   ↓
9. getServiceTypeStats() 统计服务类型
   ↓
10. getServiceStatusStats() 统计售后状态
    ↓
11. initPieChart() / updatePieChart() 初始化/更新饼图
    ↓
12. initBarChart() / updateBarChart() 初始化/更新柱状图
    ↓
13. echarts.init() 创建图表实例
    ↓
14. chartInstance.setOption(option) 设置图表配置
    ↓
15. 图表渲染完成
    ↓
16. 窗口resize事件监听（自动调整图表大小）
```

---

## 📊 图表配置详解

### 饼图配置（服务类型占比）

**图表类型：** 环形饼图（Donut Chart）

**数据映射：**
```
统计数据 → 饼图数据
{ repair: 10, return: 5, exchange: 3, consultation: 8 }
  ↓
[
  { value: 10, name: '维修服务', itemStyle: { color: '#E6A23C' } },
  { value: 5, name: '退货服务', itemStyle: { color: '#F56C6C' } },
  { value: 3, name: '换货服务', itemStyle: { color: '#409EFF' } },
  { value: 8, name: '技术咨询', itemStyle: { color: '#67C23A' } }
]
```

**颜色方案：**
- 维修服务：`#E6A23C`（橙色）
- 退货服务：`#F56C6C`（红色）
- 换货服务：`#409EFF`（蓝色）
- 技术咨询：`#67C23A`（绿色）

**特殊配置：**
- `radius: ['40%', '70%']` - 环形饼图（内半径40%，外半径70%）
- `itemStyle.borderRadius: 10` - 圆角边框
- `itemStyle.borderColor: '#fff'` - 白色边框分隔
- `filter(item => item.value > 0)` - 只显示有数据的项

---

### 柱状图配置（售后状态数量）

**图表类型：** 柱状图（Bar Chart）

**数据映射：**
```
统计数据 → 柱状图数据
{ pending: 15, completed: 20, cancelled: 5, rejected: 3 }
  ↓
[
  { value: 15, itemStyle: { color: '#E6A23C' } },  // 待处理
  { value: 20, itemStyle: { color: '#67C23A' } },  // 已完成
  { value: 5, itemStyle: { color: '#909399' } },   // 已取消
  { value: 3, itemStyle: { color: '#F56C6C' } }    // 已拒绝
]
```

**颜色方案：**
- 待处理：`#E6A23C`（橙色）
- 已完成：`#67C23A`（绿色）
- 已取消：`#909399`（灰色）
- 已拒绝：`#F56C6C`（红色）

**特殊配置：**
- `barWidth: '60%'` - 柱子宽度为分类轴宽度的60%
- `label.position: 'top'` - 标签显示在柱子顶部
- `emphasis.itemStyle` - 鼠标悬停时显示阴影效果

---

## 💡 关键特性

### 1. **角色权限控制**
- 只有非售后工程师角色（boss/admin）才显示图表
- 售后工程师角色只显示分配给自己的售后记录，不显示统计图表

### 2. **数据独立性**
- 图表数据与列表数据分离
- 图表使用所有数据统计（不受筛选条件影响）
- 列表使用筛选后的数据（受筛选条件影响）

### 3. **智能初始化**
- 图表未初始化时自动初始化
- 图表已初始化时直接更新数据
- 使用 `nextTick()` 确保DOM更新完成

### 4. **响应式设计**
- 监听窗口resize事件
- 自动调整图表大小适应容器
- 使用Echarts的 `resize()` 方法

### 5. **资源管理**
- 组件卸载时销毁图表实例
- 移除事件监听器
- 防止内存泄漏

### 6. **数据后备机制**
- 优先使用 `allAftersalesDataForChart`（所有数据）
- 如果没有，使用 `aftersalesList`（当前页数据）作为后备
- 确保图表始终有数据可显示

---

## 🔍 调试技巧

1. **查看统计数据：**
   ```javascript
   console.log('服务类型统计:', getServiceTypeStats())
   console.log('售后状态统计:', getServiceStatusStats())
   console.log('图表数据源:', allAftersalesDataForChart.value)
   ```

2. **检查图表实例：**
   ```javascript
   console.log('饼图实例:', pieChartInstance)
   console.log('柱状图实例:', barChartInstance)
   ```

3. **检查DOM引用：**
   ```javascript
   console.log('饼图DOM:', pieChartRef.value)
   console.log('柱状图DOM:', barChartRef.value)
   ```

4. **检查角色权限：**
   ```javascript
   console.log('是否为售后工程师角色:', isAftersalesRole.value)
   console.log('用户角色列表:', userStore.roles)
   ```

---

## 📝 总结

Echart图表的实现涉及：
1. **前端组件** - Element Plus的Card和Grid布局
2. **图表库** - Echarts图表库
3. **数据获取** - 通过API获取所有售后数据（不受筛选影响）
4. **数据统计** - 前端统计服务类型和状态数量
5. **图表初始化** - 使用Echarts API初始化图表实例
6. **图表配置** - 详细的Echarts配置选项
7. **响应式处理** - 窗口resize事件监听
8. **资源管理** - 组件卸载时清理资源
9. **后端查询** - 多表关联查询获取完整数据

整个实现充分利用了Echarts的强大功能和Vue 3的响应式系统，实现了灵活、动态的数据可视化功能。





