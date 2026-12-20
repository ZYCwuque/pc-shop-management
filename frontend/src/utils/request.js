import axios from 'axios'
import { ElNotification , ElMessageBox, ElMessage, ElLoading } from 'element-plus'
import { getToken } from '@/utils/auth'
import errorCode from '@/utils/errorCode'
import { tansParams, blobValidate } from '@/utils/ruoyi'
import cache from '@/plugins/cache'
import { saveAs } from 'file-saver'
import useUserStore from '@/store/modules/user'

let downloadLoadingInstance
// 是否显示重新登录
export let isRelogin = { show: false }

axios.defaults.headers['Content-Type'] = 'application/json;charset=utf-8'
// 创建axios实例
const service = axios.create({
  // axios中请求配置有baseURL选项，表示请求URL公共部分
  baseURL: import.meta.env.VITE_APP_BASE_API,
  // 超时
  timeout: 10000
})

// request拦截器
service.interceptors.request.use(config => {
  // 是否需要设置 token
  const isToken = (config.headers || {}).isToken === false
  // 是否需要防止数据重复提交
  const isRepeatSubmit = (config.headers || {}).repeatSubmit === false
  if (getToken() && !isToken) {
    config.headers['Authorization'] = 'Bearer ' + getToken() // 让每个请求携带自定义token 请根据实际情况自行修改
  }
  // get请求映射params参数
  if (config.method === 'get' && config.params) {
    let url = config.url + '?' + tansParams(config.params)
    url = url.slice(0, -1)
    config.params = {}
    config.url = url
  }
  if (!isRepeatSubmit && (config.method === 'post' || config.method === 'put')) {
    const requestObj = {
      url: config.url,
      data: typeof config.data === 'object' ? JSON.stringify(config.data) : config.data,
      time: new Date().getTime()
    }
    const requestSize = Object.keys(JSON.stringify(requestObj)).length // 请求数据大小
    const limitSize = 5 * 1024 * 1024 // 限制存放数据5M
    if (requestSize >= limitSize) {
      console.warn(`[${config.url}]: ` + '请求数据大小超出允许的5M限制，无法进行防重复提交验证。')
      return config
    }
    const sessionObj = cache.session.getJSON('sessionObj')
    if (sessionObj === undefined || sessionObj === null || sessionObj === '') {
      cache.session.setJSON('sessionObj', requestObj)
    } else {
      const s_url = sessionObj.url                // 请求地址
      const s_data = sessionObj.data              // 请求数据
      const s_time = sessionObj.time              // 请求时间
      const interval = 1000                       // 间隔时间(ms)，小于此时间视为重复提交
      if (s_data === requestObj.data && requestObj.time - s_time < interval && s_url === requestObj.url) {
        const message = '数据正在处理，请勿重复提交'
        console.warn(`[${s_url}]: ` + message)
        return Promise.reject(new Error(message))
      } else {
        cache.session.setJSON('sessionObj', requestObj)
      }
    }
  }
  return config
}, error => {
    console.log(error)
    Promise.reject(error)
})

// 响应拦截器
service.interceptors.response.use(res => {
    // 未设置状态码则默认成功状态
    const code = res.data.code || 200
    // 获取错误信息
    const msg = errorCode[code] || res.data.msg || errorCode['default']
    // 二进制数据则直接返回
    if (res.request.responseType ===  'blob' || res.request.responseType ===  'arraybuffer') {
      return res.data
    }
    
    // 检查是否是售后管理相关的 API 或售后管理流程中的辅助 API
    const config = res.config || {}
    const url = config.url || ''
    const isAftersalesApi = url && url.includes('/manage/aftersales')
    // 如果是售后管理页面可能调用的辅助 API（如加载工程师列表），也应该静默处理
    const isAftersalesRelatedApi = isAftersalesApi || (url && url.includes('/system/user/list'))
    
    // 提取角色的辅助函数
    function extractRoles(userStore) {
      if (!userStore || !userStore.roles) {
        return []
      }
      const roles = userStore.roles
      let rolesArray = []
      
      try {
        // 尝试多种方式展开数组/Set/Proxy
        if (Array.isArray(roles)) {
          rolesArray = [...roles]
        } else if (roles instanceof Set) {
          rolesArray = Array.from(roles)
        } else if (typeof roles.forEach === 'function') {
          roles.forEach(role => rolesArray.push(role))
        } else if (roles.length !== undefined) {
          rolesArray = Array.from(roles)
        } else {
          // 尝试访问 Symbol.iterator
          try {
            rolesArray = [...roles]
          } catch (e) {
            console.warn('无法展开 roles:', e)
          }
        }
      } catch (e) {
        console.warn('提取角色失败:', e, '原始 roles:', roles)
      }
      
      return rolesArray.map(role => {
        // 如果是对象，尝试提取 roleKey
        if (typeof role === 'object' && role !== null) {
          return String(role.roleKey || role.role_key || role.key || role || '').trim()
        }
        return String(role || '').trim()
      }).filter(r => r)
    }
    
    const userStore = useUserStore()
    const rolesArray = extractRoles(userStore)
    
    console.log('响应拦截器 - 角色提取:', {
      url,
      code,
      originalRoles: userStore?.roles,
      extractedRoles: rolesArray,
      rolesType: typeof userStore?.roles,
      rolesIsArray: Array.isArray(userStore?.roles)
    })
    
    const isAftersalesRole = rolesArray.some(role => {
      const roleStr = role.toLowerCase()
      return roleStr === 'aftersales'
    })
    const isBossRole = rolesArray.some(role => {
      const roleStr = role.toLowerCase()
      const matches = roleStr === 'boss'
      if (matches) {
        console.log('✅ 响应拦截器 - 检测到 boss 角色！', { role, roleStr })
      }
      return matches
    })
    const isAdminRole = rolesArray.some(role => {
      const roleStr = role.toLowerCase()
      return roleStr === 'admin'
    })
    const isBuyerRole = rolesArray.some(role => {
      const roleStr = role.toLowerCase()
      return roleStr === 'buyer'
    })
    const hasAuthorizedRole = isAftersalesRole || isBossRole || isAdminRole || isBuyerRole
    
    // 调试信息
    if (code === 403 && isAftersalesRelatedApi) {
      console.log('响应拦截器 - 检测到 403 错误:', {
        url,
        code,
        rolesArray,
        isAftersalesRole,
        isBossRole,
        isAdminRole,
        hasAuthorizedRole,
        isAftersalesApi,
        isAftersalesRelatedApi
      })
    }
    
    if (code === 401) {
      if (!isRelogin.show) {
        isRelogin.show = true
        ElMessageBox.confirm('登录状态已过期，您可以继续留在该页面，或者重新登录', '系统提示', { confirmButtonText: '重新登录', cancelButtonText: '取消', type: 'warning' }).then(() => {
          isRelogin.show = false
          useUserStore().logOut().then(() => {
            location.href = '/index'
          })
      }).catch(() => {
        isRelogin.show = false
      })
    }
      return Promise.reject('无效的会话，或者会话已过期，请重新登录。')
    } else if (code === 500) {
      ElMessage({ message: msg, type: 'error' })
      return Promise.reject(new Error(msg))
    } else if (code === 601) {
      ElMessage({ message: msg, type: 'warning' })
      return Promise.reject(new Error(msg))
    } else if (code !== 200) {
      // 如果是有权限的角色访问售后管理相关 API（包括辅助 API）且是 403 错误码，不显示错误通知
      // 这个检查必须在 ElNotification 之前，确保不会显示错误
      if (hasAuthorizedRole && isAftersalesRelatedApi && code === 403) {
        const roleName = isAftersalesRole ? 'AfterSales' : (isBossRole ? 'boss' : (isAdminRole ? 'admin' : 'buyer'))
        console.warn(`✅ 响应拦截器成功分支 - ${roleName} 角色访问售后管理相关 API 返回业务错误码 403，已静默处理 - 不显示错误弹窗`, {
          url,
          code,
          rolesArray,
          hasAuthorizedRole,
          isBossRole,
          isAftersalesApi,
          isAftersalesRelatedApi,
          msg
        })
        // 直接返回，不显示任何错误通知
        return Promise.reject('error')
      }
      // 只有在不是有权限角色的 403 错误时才显示错误通知
      if (code === 403 && isAftersalesRelatedApi && !hasAuthorizedRole) {
        console.warn('响应拦截器 - 403错误但未静默处理:', {
          hasAuthorizedRole,
          isAftersalesRelatedApi,
          code,
          rolesArray,
          isBossRole,
          isAftersalesRole,
          isAdminRole
        })
        ElNotification.error({ title: msg })
        return Promise.reject('error')
      } else if (code === 403 && isAftersalesRelatedApi && hasAuthorizedRole) {
        // 双重检查：如果是有权限角色，绝对不显示错误
        const roleName = isAftersalesRole ? 'AfterSales' : (isBossRole ? 'boss' : (isAdminRole ? 'admin' : 'buyer'))
        console.warn(`✅ 响应拦截器 - 双重检查确认 ${roleName} 角色，已静默处理`)
        return Promise.reject('error')
      }
      // 其他错误正常显示
      ElNotification.error({ title: msg })
      return Promise.reject('error')
    } else {
      return  Promise.resolve(res.data)
    }
  },
  error => {
    console.log('err' + error)
    const errorStatus = error.response?.status
    const errorConfig = error.config
    const url = errorConfig?.url || ''
    
    // 检查是否是售后管理相关的 API 或售后管理流程中的辅助 API
    const isAftersalesApi = url && url.includes('/manage/aftersales')
    // 如果是售后管理页面可能调用的辅助 API（如加载工程师列表），也应该静默处理
    const isAftersalesRelatedApi = isAftersalesApi || (url && url.includes('/system/user/list'))
    
    // 提取角色的辅助函数（复用）
    function extractRoles(userStore) {
      if (!userStore || !userStore.roles) {
        return []
      }
      const roles = userStore.roles
      let rolesArray = []
      
      try {
        // 尝试多种方式展开数组/Set/Proxy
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
        console.warn('提取角色失败:', e, '原始 roles:', roles)
      }
      
      return rolesArray.map(role => {
        // 如果是对象，尝试提取 roleKey
        if (typeof role === 'object' && role !== null) {
          return String(role.roleKey || role.role_key || role.key || role || '').trim()
        }
        return String(role || '').trim()
      }).filter(r => r)
    }
    
    // 检查用户角色
    const userStore = useUserStore()
    const rolesArray = extractRoles(userStore)
    
    console.log('错误拦截器 - 角色提取:', {
      url,
      errorStatus,
      originalRoles: userStore?.roles,
      extractedRoles: rolesArray,
      rolesType: typeof userStore?.roles,
      rolesIsArray: Array.isArray(userStore?.roles)
    })
    
    const isAftersalesRole = rolesArray.some(role => {
      const roleStr = role.toLowerCase()
      return roleStr === 'aftersales'
    })
    const isBossRole = rolesArray.some(role => {
      const roleStr = role.toLowerCase()
      const matches = roleStr === 'boss'
      if (matches) {
        console.log('✅ 错误拦截器 - 检测到 boss 角色！', { role, roleStr })
      }
      return matches
    })
    const isAdminRole = rolesArray.some(role => {
      const roleStr = role.toLowerCase()
      return roleStr === 'admin'
    })
    const isBuyerRole = rolesArray.some(role => {
      const roleStr = role.toLowerCase()
      return roleStr === 'buyer'
    })
    
    // 如果是有权限的角色（AfterSales、boss、admin、buyer）访问售后管理 API 且是 403 错误，静默处理（不显示错误消息）
    // 因为后端权限应该已经允许，如果真的不允许会在业务层面处理
    const hasAuthorizedRole = isAftersalesRole || isBossRole || isAdminRole || isBuyerRole
    
    // 调试信息
    if (errorStatus === 403 && isAftersalesApi) {
      console.log('错误拦截器 - 检测到 HTTP 403 错误:', {
        url,
        errorStatus,
        rolesArray,
        isAftersalesRole,
        isBossRole,
        isAdminRole,
        isBuyerRole,
        hasAuthorizedRole,
        isAftersalesApi
      })
    }
    
    // 先检查错误消息中是否包含 403（在处理消息之前）
    let { message } = error
    let messageHas403 = false
    let extractedStatusCode = null
    
    if (message && typeof message === 'string') {
      if (message.includes("Request failed with status code")) {
        extractedStatusCode = message.substr(message.length - 3)
        if (extractedStatusCode === '403') {
          messageHas403 = true
        }
      } else if (message.includes('403')) {
        messageHas403 = true
      }
    }
    
    // 检查错误状态码和错误消息中是否包含 403
    const is403Error = errorStatus === 403 || 
                      (error.response?.data?.code === 403) ||
                      messageHas403
    
    // 如果有权限的角色访问售后管理相关 API（包括辅助 API）且是 403 错误，静默处理（在处理消息之前就返回）
    if (hasAuthorizedRole && isAftersalesRelatedApi && is403Error) {
      const roleName = isAftersalesRole ? 'AfterSales' : (isBossRole ? 'boss' : (isAdminRole ? 'admin' : 'buyer'))
      console.warn(`✅ 错误拦截器 - ${roleName} 角色访问售后管理相关 API 被拒绝（403），已静默处理 - 不显示错误弹窗`, {
        url,
        errorStatus,
        errorCode: error.response?.data?.code,
        messageHas403,
        extractedStatusCode,
        hasAuthorizedRole,
        isAftersalesApi,
        isAftersalesRelatedApi,
        isBossRole
      })
      // 不显示错误消息，直接返回
      return Promise.reject(error)
    }
    
    // 如果是有权限角色但403错误未被静默处理，输出警告
    if (hasAuthorizedRole && isAftersalesRelatedApi && !is403Error) {
      console.warn('⚠️ 错误拦截器 - 有权限角色访问售后管理相关API但未匹配403条件:', {
        url,
        errorStatus,
        errorCode: error.response?.data?.code,
        messageHas403,
        extractedStatusCode,
        isBossRole
      })
    }
    
    // 处理其他错误消息（只有在不是有权限角色的 403 错误时才显示）
    if (message == "Network Error") {
      message = "后端接口连接异常"
    } else if (message.includes("timeout")) {
      message = "系统接口请求超时"
    } else if (message.includes("Request failed with status code")) {
      const statusCode = message.substr(message.length - 3)
      message = "系统接口" + statusCode + "异常"
      // 如果是 403 错误，使用更友好的提示
      if (statusCode === '403') {
        message = errorCode['403'] || "当前操作没有权限"
      }
    }
    ElMessage({ message: message, type: 'error', duration: 5 * 1000 })
    return Promise.reject(error)
  }
)

// 通用下载方法
export function download(url, params, filename, config) {
  downloadLoadingInstance = ElLoading.service({ text: "正在下载数据，请稍候", background: "rgba(0, 0, 0, 0.7)", })
  return service.post(url, params, {
    transformRequest: [(params) => { return tansParams(params) }],
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    responseType: 'blob',
    ...config
  }).then(async (data) => {
    const isBlob = blobValidate(data)
    if (isBlob) {
      const blob = new Blob([data])
      saveAs(blob, filename)
    } else {
      const resText = await data.text()
      const rspObj = JSON.parse(resText)
      const errMsg = errorCode[rspObj.code] || rspObj.msg || errorCode['default']
      ElMessage.error(errMsg)
    }
    downloadLoadingInstance.close()
  }).catch((r) => {
    console.error(r)
    ElMessage.error('下载文件出现错误，请联系管理员！')
    downloadLoadingInstance.close()
  })
}

export default service
