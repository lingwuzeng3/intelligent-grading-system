<template>
  <view class="page">
    <view class="panel">
      <view class="panel__label">考试科目</view>
      <picker mode="selector" :range="courseNames" :value="courseIndex" @change="onCourseChange">
        <view class="picker">
          {{ courseIndex >= 0 ? courseNames[courseIndex] : '请选择考试科目' }}
        </view>
      </picker>
      <view class="panel__hint">选择科目后，系统会按答题卡上的考号自动匹配学生；匹配成功才生成答题卡。</view>
    </view>

    <view class="preview" v-if="imagePath">
      <image :src="imagePath" mode="aspectFit" class="preview__img"></image>
    </view>

    <view class="actions">
      <button class="btn" @click="chooseImage(false)">从相册选择</button>
      <button class="btn btn--primary" @click="chooseImage(true)">拍照上传</button>
    </view>

    <view class="submit">
      <button class="btn btn--submit" :loading="submitting" :disabled="!imagePath || courseIndex < 0" @click="submit">上传并识别</button>
    </view>

    <view class="tip">拍摄要求：光线均匀、卡片占满画面、四角定位块完整可见。</view>
  </view>
</template>

<script>
  import upload from '@/utils/upload'
  import { listExamCourses, scanSheet } from '@/api/grading'
  import { recognizeAndWait } from '@/utils/recognize'

  export default {
    data() {
      return {
        courses: [],
        courseIndex: -1,
        imagePath: '',
        submitting: false
      }
    },
    computed: {
      courseNames() {
        return this.courses.map(item => {
          const parts = [item.examName, item.courseName].filter(Boolean)
          return parts.length ? parts.join(' · ') : ('考试科目 ' + item.examCourseId)
        })
      }
    },
    onLoad() {
      this.loadCourses()
    },
    methods: {
      loadCourses() {
        listExamCourses({ pageNum: 1, pageSize: 100 }).then(res => {
          this.courses = res.rows || []
        })
      },
      onCourseChange(e) {
        this.courseIndex = Number(e.detail.value)
      },
      /**
       * 上传接口返回的是绝对地址（http://host:port/profile/...），
       * 后端识别只接受 /profile 相对路径，这里统一剥离域名前缀。
       */
      normalizeUrl(url) {
        if (!url) return ''
        const text = String(url)
        const idx = text.indexOf('/profile/')
        return idx >= 0 ? text.substring(idx) : text
      },
      chooseImage(camera) {
        uni.chooseImage({
          count: 1,
          sourceType: camera ? ['camera'] : ['album'],
          success: res => {
            this.imagePath = res.tempFilePaths[0]
          }
        })
      },
      submit() {
        if (this.courseIndex < 0) {
          uni.showToast({ title: '请先选择考试科目', icon: 'none' })
          return
        }
        if (!this.imagePath) {
          uni.showToast({ title: '请先拍照或选择照片', icon: 'none' })
          return
        }
        this.submitting = true
        uni.showLoading({ title: '上传中...', mask: true })
        upload({ url: '/common/upload', name: 'file', filePath: this.imagePath }).then(res => {
          const imageUrl = this.normalizeUrl(res.url || res.fileName)
          if (!imageUrl) throw '上传失败'
          return scanSheet({
            imageUrl: imageUrl,
            examCourseId: this.courses[this.courseIndex].examCourseId
          })
        }).then(res => {
          const data = res.data || {}
          if (data.created) {
            // 建卡成功后立即异步识别，识别失败也允许进入详情人工处理
            uni.showLoading({ title: '识别中...', mask: true })
            return recognizeAndWait(data.sheetId, {
              examCourseId: this.courses[this.courseIndex].examCourseId
            }).then(() => {
              uni.hideLoading()
              uni.showToast({ title: '上传并识别完成', icon: 'success' })
            }).catch(err => {
              uni.hideLoading()
              const msg = err && err.message ? err.message : '识别失败，请人工核对'
              uni.showToast({ title: msg, icon: 'none' })
            }).finally(() => {
              uni.navigateTo({ url: '/pages/scan/detail?sheetId=' + data.sheetId })
            })
          }
          uni.hideLoading()
          uni.showModal({
            title: '未匹配到学生',
            content: data.message || '照片已上传，但未识别到考号，请到「识别核对」手工认领',
            confirmText: '去认领',
            success: modal => {
              if (modal.confirm) {
                uni.navigateTo({ url: '/pages/scan/result' })
              }
            }
          })
        }).catch(err => {
          uni.hideLoading()
          const msg = typeof err === 'string' ? err : (err && err.msg) || '上传失败'
          uni.showToast({ title: msg, icon: 'none' })
        }).finally(() => {
          this.submitting = false
        })
      }
    }
  }
</script>

<style scoped>
  .page {
    min-height: 100vh;
    background: #f5f7fa;
    padding: 24rpx;
    box-sizing: border-box;
  }

  .panel {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 24rpx;
    margin-bottom: 20rpx;
  }

  .panel__label {
    font-size: 26rpx;
    color: #909399;
    margin-bottom: 12rpx;
  }

  .picker {
    height: 76rpx;
    line-height: 76rpx;
    padding: 0 20rpx;
    background: #f5f7fa;
    border-radius: 12rpx;
    font-size: 28rpx;
    color: #303133;
  }

  .panel__hint {
    margin-top: 12rpx;
    font-size: 24rpx;
    color: #909399;
    line-height: 1.6;
  }

  .preview {
    background: #ffffff;
    border-radius: 16rpx;
    padding: 16rpx;
    margin-bottom: 20rpx;
  }

  .preview__img {
    width: 100%;
    height: 520rpx;
  }

  .actions {
    display: flex;
    gap: 20rpx;
  }

  .btn {
    flex: 1;
    margin: 0;
    font-size: 28rpx;
  }

  .btn--primary {
    background: #1f6fb8;
    color: #ffffff;
  }

  .submit {
    margin-top: 24rpx;
  }

  .btn--submit {
    background: #168d78;
    color: #ffffff;
  }

  .tip {
    margin-top: 24rpx;
    text-align: center;
    font-size: 24rpx;
    color: #909399;
  }
</style>
