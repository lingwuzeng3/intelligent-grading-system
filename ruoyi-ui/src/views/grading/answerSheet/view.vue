<template>
  <el-drawer title="答题卡详情" :visible.sync="visible" direction="rtl" size="70%" append-to-body :before-close="handleClose" custom-class="detail-drawer">
    <div v-loading="loading" class="drawer-content">
      <h4 class="section-header">基本信息</h4>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">扫描状态：</label>
            <span class="info-value plaintext">
              <dict-tag :options="dict.type.scan_status" :value="info.scanStatus"/>
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">图片数量：</label>
            <span class="info-value plaintext">
              {{ info.imageCount }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">扫描时间：</label>
            <span class="info-value plaintext">
              {{ info.scanTime }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">扫描人：</label>
            <span class="info-value plaintext">
              {{ info.scanUser }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">创建时间：</label>
            <span class="info-value plaintext">
              {{ info.createTime }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">更新时间：</label>
            <span class="info-value plaintext">
              {{ info.updateTime }}
            </span>
          </div>
        </el-col>
      </el-row>

      <h4 class="section-header">答题卡照片（共 {{ imageList.length }} 张）</h4>
      <div v-if="imageList.length" class="photo-gallery">
        <div v-for="(url, idx) in imageList" :key="idx" class="photo-item">
          <el-image
            class="photo-img"
            :src="imgUrl(url)"
            :preview-src-list="previewList"
            :initial-index="idx"
            fit="cover"
          />
          <div class="photo-index">第 {{ idx + 1 }} 张</div>
        </div>
      </div>
      <div v-else class="photo-empty">
        <i class="el-icon-picture-outline" />
        <span>暂无答题卡照片，请在列表中点击“上传照片”</span>
      </div>
    </div>
  </el-drawer>
</template>

<script>
import { getAnswerSheet } from '@/api/grading/answerSheet'
import { resolveAssetUrl } from '@/utils/assetUrl'

export default {
  name: 'XdAnswerSheetViewDrawer',
  dicts: ['scan_status'],
  data() {
    return {
      visible: false,
      loading: false,
      info: {},
      baseApi: process.env.VUE_APP_BASE_API
    }
  },
  computed: {
    /** 照片地址集合（多张以逗号分隔） */
    imageList() {
      if (!this.info.imageUrl) return []
      return String(this.info.imageUrl).split(',').map(s => s.trim()).filter(Boolean)
    },
    /** 预览大图地址集合 */
    previewList() {
      return this.imageList.map(u => this.imgUrl(u))
    }
  },
  methods: {
    /** 统一处理图片访问地址（兼容绝对地址与相对地址） */
    imgUrl(url) {
      return resolveAssetUrl(url, this.baseApi)
    },
    open(sheetId) {
      this.visible = true
      this.loading = true
      getAnswerSheet(sheetId).then(res => {
        this.info = res.data || {}
      }).finally(() => {
        this.loading = false
      })
    },
    handleClose() {
      this.visible = false
    }
  }
}
</script>

<style scoped>
.photo-gallery {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  padding: 4px 0 10px;
}
.photo-item {
  width: 150px;
  text-align: center;
}
.photo-img {
  width: 150px;
  height: 190px;
  border-radius: 6px;
  border: 1px solid #ebeef5;
  background: #f7f9fc;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  transition: transform 0.2s;
  cursor: pointer;
}
.photo-img:hover {
  transform: translateY(-3px);
  box-shadow: 0 6px 16px rgba(64, 128, 255, 0.18);
}
.photo-index {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}
.photo-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  color: #c0c4cc;
  padding: 30px 0;
  font-size: 13px;
  background: #fafbfc;
  border: 1px dashed #ebeef5;
  border-radius: 8px;
}
.photo-empty i {
  font-size: 34px;
  margin-bottom: 8px;
}
</style>
