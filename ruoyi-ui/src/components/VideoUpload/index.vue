<template>
  <div class="component-upload-video">
    <div v-if="videoUrl" class="video-upload-preview">
      <video :src="videoUrl" controls preload="metadata" class="video-upload-player"></video>
      <div class="video-upload-actions">
        <el-button v-if="!disabled" size="mini" type="text" icon="el-icon-delete" class="video-remove-btn" @click="handleRemove">删除视频</el-button>
      </div>
    </div>
    <el-upload
      v-else
      name="file"
      :disabled="disabled"
      :action="uploadVideoUrl"
      :show-file-list="false"
      :before-upload="handleBeforeUpload"
      :on-success="handleUploadSuccess"
      :on-error="handleUploadError"
      :headers="headers"
      accept="video/*,.mp4,.avi,.mov,.mkv,.flv,.webm,.wmv,.m4v,.ts"
    >
      <div class="video-upload-trigger">
        <i class="el-icon-video-camera"></i>
        <span>上传视频</span>
      </div>
    </el-upload>
    <div class="el-upload__tip" v-if="showTip && !disabled">
      请上传视频，大小不超过 <b style="color: #f56c6c">{{ fileSize }}MB</b>，格式为 <b style="color: #f56c6c">{{ fileType.join("/") }}</b>
    </div>
  </div>
</template>

<script>
import { getToken } from "@/utils/auth"
import { isExternal } from "@/utils/validate"

export default {
  name: "VideoUpload",
  props: {
    value: [String, Object, Array],
    // 上传接口地址
    action: {
      type: String,
      default: "/common/upload"
    },
    // 上传携带的参数
    data: {
      type: Object
    },
    // 数量限制
    limit: {
      type: Number,
      default: 1
    },
    // 大小限制(MB)
    fileSize: {
      type: Number,
      default: 50
    },
    // 文件类型
    fileType: {
      type: Array,
      default: () => ["mp4", "avi", "mov", "mkv", "flv", "webm", "wmv", "m4v", "ts"]
    },
    // 是否显示提示
    isShowTip: {
      type: Boolean,
      default: true
    },
    // 禁用组件（仅查看视频）
    disabled: {
      type: Boolean,
      default: false
    }
  },
  data() {
    return {
      baseUrl: process.env.VUE_APP_BASE_API,
      uploadVideoUrl: process.env.VUE_APP_BASE_API + this.action,
      headers: {
        Authorization: "Bearer " + getToken()
      },
      videoUrl: ""
    }
  },
  computed: {
    showTip() {
      return this.isShowTip && ((this.fileType && this.fileType.length) || this.fileSize)
    }
  },
  watch: {
    value: {
      handler(val) {
        if (val) {
          const list = Array.isArray(val) ? val : String(val).split(',').filter(Boolean)
          this.videoUrl = list[0] ? this.getFileUrl(list[0]) : ""
        } else {
          this.videoUrl = ""
        }
      },
      deep: true,
      immediate: true
    }
  },
  methods: {
    handleBeforeUpload(file) {
      const fileName = file.name.split('.')
      const fileExt = (fileName[fileName.length - 1] || '').toLowerCase()
      const isTypeOk = this.fileType.indexOf(fileExt) >= 0
      if (!isTypeOk) {
        this.$modal.msgError(`文件格式不正确，请上传${this.fileType.join("/")}格式视频文件!`)
        return false
      }
      if (file.name.includes(',')) {
        this.$modal.msgError('文件名不正确，不能包含英文逗号!')
        return false
      }
      if (this.fileSize) {
        const isLt = file.size / 1024 / 1024 <= this.fileSize
        if (!isLt) {
          this.$modal.msgError(`上传视频大小不能超过 ${this.fileSize} MB!`)
          return false
        }
      }
      this.$modal.loading("正在上传视频，请稍候...")
      return true
    },
    handleUploadSuccess(res) {
      this.$modal.closeLoading()
      if (res && Number(res.code) === 200 && res.fileName) {
        this.videoUrl = this.getFileUrl(res.fileName)
        this.emitValue()
      } else {
        this.$modal.msgError((res && res.msg) || "上传失败，请检查文件格式、大小或网络后重试")
      }
    },
    handleUploadError() {
      this.$modal.closeLoading()
      this.$modal.msgError("上传视频失败，请重试")
    },
    handleRemove() {
      this.videoUrl = ""
      this.emitValue()
    },
    emitValue() {
      this.$emit("input", this.videoUrl)
    },
    getFileUrl(url) {
      if (!url || isExternal(url) || url.indexOf(this.baseUrl) === 0) {
        return url
      }
      return `${this.baseUrl}${url}`
    }
  }
}
</script>

<style scoped>
.component-upload-video { display: flex; flex-direction: column; gap: 8px; }
.video-upload-preview { display: flex; flex-direction: column; gap: 6px; }
.video-upload-player { display: block; width: 100%; max-height: 320px; border-radius: 8px; background: #000; }
.video-upload-actions { display: flex; justify-content: flex-end; }
.video-remove-btn { color: #f56c6c; }
.video-upload-trigger { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px; width: 120px; height: 90px; border: 1px dashed #d9d9d9; border-radius: 8px; background: #fafafa; color: #8c939d; cursor: pointer; transition: all 0.2s ease; }
.video-upload-trigger:hover { border-color: #409eff; color: #409eff; background: #f0f7ff; }
.video-upload-trigger i { font-size: 24px; }
.video-upload-trigger span { font-size: 13px; }
</style>

