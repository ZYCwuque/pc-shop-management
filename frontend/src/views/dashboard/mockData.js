/**
 * 电脑店运营驾驶舱 - 演示样例数据生成器
 * 所有统计卡片、趋势图、分布图和待办列表均通过 metrics.js 从本样例集实时聚合，确保口径 100% 自洽。
 */

function pad2(n) {
  return String(n).padStart(2, '0')
}

function formatSqlDateTime(date) {
  return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())} ${pad2(date.getHours())}:${pad2(date.getMinutes())}:${pad2(date.getSeconds())}`
}

function formatDateOnly(date) {
  return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())}`
}

function daysAgo(baseDate, offset, hour = 10, minute = 30) {
  const d = new Date(baseDate.getTime())
  d.setDate(d.getDate() - offset)
  d.setHours(hour, minute, 0, 0)
  return d
}

export function createDemoRawData(referenceDate = new Date()) {
  const categories = [
    { categoryCode: 'laptop', categoryName: '笔记本电脑', status: 1 },
    { categoryCode: 'desktop', categoryName: '台式机', status: 1 },
    { categoryCode: 'monitor', categoryName: '显示屏', status: 1 },
    { categoryCode: 'keyboard', categoryName: '键盘', status: 1 },
    { categoryCode: 'mouse', categoryName: '鼠标', status: 1 }
  ]

  const products = [
    { productId: 101, productName: '联想 ThinkPad X1 Carbon Gen12', category: 'laptop', brand: '联想', model: 'X1-2025', price: 9999, stockQuantity: 18, status: 1 },
    { productId: 102, productName: '戴尔 XPS 13 9340 轻薄本', category: 'laptop', brand: '戴尔', model: 'XPS13', price: 8699, stockQuantity: 3, status: 1 },
    { productId: 103, productName: '华硕天选 5 Pro RTX4070', category: 'laptop', brand: '华硕', model: 'TX5-Pro', price: 8999, stockQuantity: 24, status: 1 },
    { productId: 104, productName: 'MacBook Air 15 M3 16G', category: 'laptop', brand: 'Apple', model: 'MBA15-M3', price: 10499, stockQuantity: 0, status: 1 },
    { productId: 105, productName: '惠普战 66 七代 酷睿版', category: 'laptop', brand: '惠普', model: 'Zhan66-G7', price: 4799, stockQuantity: 36, status: 1 },
    { productId: 106, productName: '联想拯救者刃 7000K 主机', category: 'desktop', brand: '联想', model: 'Blade-7K', price: 7899, stockQuantity: 12, status: 1 },
    { productId: 107, productName: '定制设计师工作站 i7/64G', category: 'desktop', brand: '自营整机', model: 'WS-64G', price: 12800, stockQuantity: 2, status: 1 },
    { productId: 108, productName: '华硕 ProArt 创艺整机', category: 'desktop', brand: '华硕', model: 'PA-Mini', price: 6599, stockQuantity: 15, status: 1 },
    { productId: 109, productName: '微星海皇戟紧凑电竞主机', category: 'desktop', brand: '微星', model: 'Trident-X', price: 9499, stockQuantity: 7, status: 1 },
    { productId: 110, productName: '戴尔 U2723QE 4K IPS 屏', category: 'monitor', brand: '戴尔', model: 'U2723QE', price: 3799, stockQuantity: 14, status: 1 },
    { productId: 111, productName: 'LG 27GR95QE 240Hz OLED', category: 'monitor', brand: 'LG', model: '27GR95QE', price: 5499, stockQuantity: 5, status: 1 },
    { productId: 112, productName: '红米 27 寸 2K 办公显示器', category: 'monitor', brand: '小米', model: 'P27FBA', price: 899, stockQuantity: 42, status: 1 },
    { productId: 113, productName: 'AOC 爱攻 AG276QZD 电竞屏', category: 'monitor', brand: 'AOC', model: 'AG276', price: 3299, stockQuantity: 11, status: 1 },
    { productId: 114, productName: 'Keychron Q1 Pro 三模机械键盘', category: 'keyboard', brand: 'Keychron', model: 'Q1-Pro', price: 998, stockQuantity: 22, status: 1 },
    { productId: 115, productName: '罗技 MX Keys S 无线键盘', category: 'keyboard', brand: '罗技', model: 'MX-KS', price: 699, stockQuantity: 29, status: 1 },
    { productId: 116, productName: '高斯 GS87D 静音茶轴键盘', category: 'keyboard', brand: '高斯', model: 'GS87D', price: 329, stockQuantity: 0, status: 1 },
    { productId: 117, productName: '罗技 MX Master 3S 鼠标', category: 'mouse', brand: '罗技', model: 'MXM3S', price: 649, stockQuantity: 31, status: 1 },
    { productId: 118, productName: '雷蛇炼狱蝰蛇 V3 专业版', category: 'mouse', brand: '雷蛇', model: 'DV3-Pro', price: 899, stockQuantity: 9, status: 1 },
    { productId: 119, productName: '卓威 EC2-CW 无线电竞鼠', category: 'mouse', brand: '卓威', model: 'EC2-CW', price: 799, stockQuantity: 16, status: 1 },
    { productId: 120, productName: '老款 24 寸办公显示器（停产）', category: 'monitor', brand: 'AOC', model: '24B2', price: 599, stockQuantity: 4, status: 0 },
    { productId: 121, productName: '上一代机械键盘清仓款', category: 'keyboard', brand: '雷柏', model: 'V500', price: 149, stockQuantity: 6, status: 0 }
  ]

  // 14 天趋势模板（offset 13 表示最早一天，offset 0 表示今天）
  const orderBlueprint = [
    // 前 7 天（offset 13 -> 7）
    [13, 'shipped', 9999, '联想 ThinkPad X1 Carbon Gen12', '林致远'],
    [13, 'shipped', 1698, 'Keychron Q1 Pro 等 2 件', '苏晓雯'],
    [12, 'shipped', 7899, '联想拯救者刃 7000K 主机', '陈明辉'],
    [12, 'cancelled', 3799, '戴尔 U2723QE 4K IPS 屏', '赵嘉诚'],
    [11, 'shipped', 8699, '戴尔 XPS 13 9340 轻薄本', '王语嫣'],
    [11, 'shipped', 649, '罗技 MX Master 3S 鼠标', '张文浩'],
    [11, 'shipped', 5499, 'LG 27GR95QE 240Hz OLED', '李诗涵'],
    [10, 'shipped', 4799, '惠普战 66 七代 酷睿版', '周鹏程'],
    [10, 'returned', 899, '雷蛇炼狱蝰蛇 V3 专业版', '吴佳敏'],
    [9, 'shipped', 12800, '定制设计师工作站 i7/64G', '郑启航'],
    [9, 'shipped', 899, '红米 27 寸 2K 办公显示器', '许宁远'],
    [8, 'shipped', 8999, '华硕天选 5 Pro RTX4070', '孙一鸣'],
    [8, 'shipped', 1348, '罗技 MX Keys S 等 2 件', '黄依诺'],
    [7, 'shipped', 6599, '华硕 ProArt 创艺整机', '朱景行'],
    [7, 'cancelled', 799, '卓威 EC2-CW 无线电竞鼠', '胡明哲'],

    // 近 7 天（offset 6 -> 0）
    [6, 'shipped', 10499, 'MacBook Air 15 M3 16G', '徐子墨'],
    [6, 'shipped', 3799, '戴尔 U2723QE 4K IPS 屏', '郭清禾'],
    [5, 'shipped', 9499, '微星海皇戟紧凑电竞主机', '何瑞麟'],
    [5, 'shipped', 1548, '罗技 MX Master 3S 等 2 件', '罗雅楠'],
    [4, 'shipped', 8999, '华硕天选 5 Pro RTX4070', '高远航'],
    [4, 'shipped', 4799, '惠普战 66 七代 酷睿版', '梁舒桐'],
    [4, 'returned', 3299, 'AOC 爱攻 AG276QZD 电竞屏', '宋泽川'],
    [3, 'shipped', 12800, '定制设计师工作站 i7/64G', '唐景曜'],
    [3, 'shipped', 998, 'Keychron Q1 Pro 三模机械键盘', '韩思妍'],
    [3, 'to_ship', 3799, '戴尔 U2723QE 4K IPS 屏', '冯知行'],
    [2, 'shipped', 9999, '联想 ThinkPad X1 Carbon Gen12', '曹嘉怡'],
    [2, 'to_ship', 8699, '戴尔 XPS 13 9340 轻薄本', '彭书言'],
    [2, 'shipped', 1798, '红米 27 寸显示器 等 2 件', '邓安然'],
    [1, 'shipped', 7899, '联想拯救者刃 7000K 主机', '袁浩宇'],
    [1, 'to_ship', 5499, 'LG 27GR95QE 240Hz OLED', '萧若曦'],
    [1, 'to_ship', 1548, '雷蛇炼狱蝰蛇 V3 等 2 件', '程锦年'],
    [0, 'to_ship', 10499, 'MacBook Air 15 M3 16G', '陆景明'],
    [0, 'to_ship', 6599, '华硕 ProArt 创艺整机', '秦初夏'],
    [0, 'shipped', 899, '红米 27 寸 2K 办公显示器', '沈亦辰']
  ]

  const orders = orderBlueprint.map(([offset, status, amount, productNameDisplay, userName], idx) => {
    const dt = daysAgo(referenceDate, offset, 9 + (idx % 10), 12 + (idx * 7) % 45)
    const datePart = `${dt.getFullYear()}${pad2(dt.getMonth() + 1)}${pad2(dt.getDate())}`
    return {
      orderId: 5001 + idx,
      orderNumber: `CS${datePart}${String(idx + 1).padStart(4, '0')}`,
      totalAmount: amount,
      orderStatus: status,
      productNameDisplay,
      userName,
      createTime: formatSqlDateTime(dt)
    }
  })

  const aftersales = [
    {
      afterSalesId: 901,
      orderId: 5029,
      orderNumber: orders[28]?.orderNumber || 'CS202612250029',
      userName: '袁浩宇',
      serviceType: 'repair',
      serviceStatus: 'pending',
      problemDescription: '开机后机箱前置 USB-C 口无供电响应，需检测主板排线',
      scheduledDate: formatDateOnly(daysAgo(referenceDate, -1)),
      createTime: formatSqlDateTime(daysAgo(referenceDate, 0, 11, 20))
    },
    {
      afterSalesId: 902,
      orderId: 5022,
      orderNumber: orders[21]?.orderNumber || 'CS202612220022',
      userName: '宋泽川',
      serviceType: 'return',
      serviceStatus: 'pending',
      problemDescription: '显示屏右上角出现轻微漏光，客户申请 7 天无理由退货复核',
      scheduledDate: formatDateOnly(daysAgo(referenceDate, -1)),
      createTime: formatSqlDateTime(daysAgo(referenceDate, 1, 15, 42))
    },
    {
      afterSalesId: 903,
      orderId: 5026,
      orderNumber: orders[25]?.orderNumber || 'CS202612240026',
      userName: '曹嘉怡',
      serviceType: 'consultation',
      serviceStatus: 'processing',
      problemDescription: '咨询 ThinkPad X1 扩展坞双 4K 60Hz 显示输出配置方案',
      scheduledDate: formatDateOnly(daysAgo(referenceDate, 0)),
      createTime: formatSqlDateTime(daysAgo(referenceDate, 2, 10, 5))
    },
    {
      afterSalesId: 904,
      orderId: 5016,
      orderNumber: orders[15]?.orderNumber || 'CS202612200016',
      userName: '徐子墨',
      serviceType: 'exchange',
      serviceStatus: 'completed',
      problemDescription: '充电器适配器偶发异响，已换新并完成烤机测试',
      scheduledDate: formatDateOnly(daysAgo(referenceDate, 3)),
      createTime: formatSqlDateTime(daysAgo(referenceDate, 4, 14, 15))
    },
    {
      afterSalesId: 905,
      orderId: 5010,
      orderNumber: orders[9]?.orderNumber || 'CS202612170010',
      userName: '郑启航',
      serviceType: 'repair',
      serviceStatus: 'completed',
      problemDescription: '工作站内存条重插并更新 BIOS 后通过稳定性校验',
      scheduledDate: formatDateOnly(daysAgo(referenceDate, 6)),
      createTime: formatSqlDateTime(daysAgo(referenceDate, 7, 16, 30))
    },
    {
      afterSalesId: 906,
      orderId: 5012,
      orderNumber: orders[11]?.orderNumber || 'CS202612180012',
      userName: '孙一鸣',
      serviceType: 'consultation',
      serviceStatus: 'completed',
      problemDescription: '指导客户完成显卡驱动升级与双通道内存开启',
      scheduledDate: formatDateOnly(daysAgo(referenceDate, 5)),
      createTime: formatSqlDateTime(daysAgo(referenceDate, 6, 9, 40))
    }
  ]

  const categoryCounts = new Map()
  products.forEach(p => {
    categoryCounts.set(p.category, (categoryCounts.get(p.category) || 0) + 1)
  })
  const categoryStats = Array.from(categoryCounts.entries()).map(([categoryName, productCount]) => ({
    categoryName,
    productCount
  }))

  return {
    products,
    orders,
    aftersales,
    categories,
    categoryStats,
    totals: {
      products: products.length,
      orders: orders.length,
      aftersales: aftersales.length
    }
  }
}
