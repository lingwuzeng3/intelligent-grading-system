function courteousText(content) {
  const text = String(content || '')
  if (!text) return text
  if (/^请您/.test(text)) return text.replace(/^请您/, '您')
  if (/^(您|您的|当前|该|已|暂无|暂未|正在)/.test(text)) return text
  if (/^确定/.test(text)) return text.replace(/^确定/, '您确定')
  return text
}

function courteousOption(option) {
  if (!option || typeof option !== 'object') return option
  if (typeof option.title !== 'string') return option
  return { ...option, title: courteousText(option.title) }
}

export default {
  // 消息提示
  msg(content) {
    uni.showToast({
      title: courteousText(content),
      icon: 'none'
    })
  },
  // 错误消息
  msgError(content) {
    uni.showToast({
      title: courteousText(content),
      icon: 'error'
    })
  },
  // 成功消息
  msgSuccess(content) {
    uni.showToast({
      title: content,
      icon: 'success'
    })
  },
  // 隐藏消息
  hideMsg(content) {
    uni.hideToast()
  },
  // 弹出提示
  alert(content, title) {
    uni.showModal({
      title: title || '系统提示',
      content: courteousText(content),
      showCancel: false
    })
  },
  // 确认窗体
  confirm(content, title) {
    return new Promise((resolve, reject) => {
      uni.showModal({
        title: title || '系统提示',
        content: courteousText(content),
        cancelText: '取消',
        confirmText: '确定',
        success: function(res) {
          if (res.confirm) {
            resolve(res.confirm)
          }
        }
      })
    })
  },
  // 提示信息
  showToast(option) {
    if (typeof option === "object") {
      uni.showToast(courteousOption(option))
    } else {
      uni.showToast({
        title: courteousText(option),
        icon: "none",
        duration: 2500
      })
    }
  },
  // 打开遮罩层
  loading(content) {
    uni.showLoading({
      title: content,
      icon: 'none'
    })
  },
  // 关闭遮罩层
  closeLoading() {
    try {
        uni.hideLoading()
    } catch (e) {
        console.log(e)
    }
  }
}
