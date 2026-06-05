/**
 * 客都智农 Uni-app API 请求封装
 *
 * 自动附加 JWT token，统一错误处理，支持超时配置。
 */

const BASE_URL = 'http://127.0.0.1:8080/api'

/**
 * 通用请求函数
 * @param {string} path - API 路径，如 /farmer/upload
 * @param {object} options - { method, data, header, timeout }
 * @returns {Promise<any>} 返回 Result.data
 */
export function request(path, options = {}) {
  const { method = 'GET', data, header = {}, timeout = 15000 } = options

  return new Promise((resolve, reject) => {
    // 从 storage 获取 token
    const token = uni.getStorageSync('token')

    const requestHeader = {
      ...header,
    }
    if (token) {
      requestHeader['Authorization'] = 'Bearer ' + token
    }
    // 非 FormData 时默认 JSON
    if (!(data instanceof FormData)) {
      requestHeader['Content-Type'] = 'application/json'
    }

    uni.request({
      url: BASE_URL + path,
      method,
      data,
      header: requestHeader,
      timeout,
      sslVerify: false,
      success(res) {
        if (res.statusCode === 200 && res.data) {
          const body = res.data
          if (body.code === 200) {
            resolve(body.data)
          } else if (body.code === 401) {
            // token 过期，清除登录态
            uni.removeStorageSync('token')
            uni.removeStorageSync('userInfo')
            uni.showToast({ title: '登录已过期，请重新登录', icon: 'none' })
            reject(new Error(body.message || '未登录'))
          } else {
            uni.showToast({ title: body.message || '请求失败', icon: 'none' })
            reject(new Error(body.message || '请求失败'))
          }
        } else {
          uni.showToast({ title: '服务器异常', icon: 'none' })
          reject(new Error('HTTP ' + res.statusCode))
        }
      },
      fail(err) {
        uni.showToast({ title: '网络连接失败', icon: 'none' })
        reject(err)
      },
    })
  })
}

// ============================================================
// 业务 API
// ============================================================

/** 农户上传素材并获取 AI 文案 */
export function farmerUpload({ imageTempPath, audioTempPath, productName }) {
  const formData = new FormData()

  if (imageTempPath) {
    // Uni-app 中通过 uni.uploadFile 上传文件更可靠
    // 此处用 promise 包装
    return uploadFileWithForm('/farmer/upload', {
      image: imageTempPath,
      audio: audioTempPath,
      product_name: productName || '',
    })
  }

  return request('/farmer/upload', {
    method: 'POST',
    data: { product_name: productName || '' },
  })
}

/** 场景导购推荐 */
export function sceneRecommend(sceneId) {
  return request('/consumer/scene-recommend?scene_id=' + sceneId)
}

/** 产品详情 */
export function getProductDetail(id) {
  return request('/products/' + id)
}

/** 溯源信息 */
export function getTraceability(productId) {
  return request('/traceability/product/' + productId)
}

/**
 * Multipart 文件上传
 * @param {string} path - API 路径
 * @param {object} files - { image: tempPath, audio: tempPath }
 * @param {object} extraFields - 额外字段
 */
function uploadFileWithForm(path, files, extraFields = {}) {
  const token = uni.getStorageSync('token')

  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: BASE_URL + path,
      filePath: files.image || files.audio,
      name: files.image ? 'image' : 'audio',
      formData: {
        product_name: extraFields.product_name || '',
        ...(files.image && files.audio
          ? {} // 只传一个的情况，两个文件需要两次请求
          : {}),
      },
      header: {
        Authorization: token ? 'Bearer ' + token : '',
      },
      success(res) {
        if (res.statusCode === 200) {
          try {
            const body = JSON.parse(res.data)
            if (body.code === 200) resolve(body.data)
            else reject(new Error(body.message))
          } catch {
            reject(new Error('解析响应失败'))
          }
        } else {
          reject(new Error('上传失败: ' + res.statusCode))
        }
      },
      fail(err) {
        reject(err)
      },
    })
  })
}
