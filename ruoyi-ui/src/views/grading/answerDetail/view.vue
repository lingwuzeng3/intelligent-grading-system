<template>
  <el-drawer title="作答明细详情" :visible.sync="visible" direction="rtl" size="70%" append-to-body :before-close="handleClose" custom-class="detail-drawer">
    <div v-loading="loading" class="drawer-content">
      <h4 class="section-header">基本信息</h4>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">学生答案：</label>
            <span class="info-value plaintext">
              {{ info.answer }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">是否正确：</label>
            <span class="info-value plaintext">
              <dict-tag :options="dict.type.xd_yes_no" :value="info.isCorrect"/>
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">本题得分：</label>
            <span class="info-value plaintext">
              {{ info.score }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">识别置信度：</label>
            <span class="info-value plaintext">
              {{ info.confidence }}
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
    </div>
  </el-drawer>
</template>

<script>
import { getAnswerDetail } from '@/api/grading/answerDetail'

export default {
  name: 'XdAnswerDetailViewDrawer',
  dicts: ['xd_yes_no'],
  data() {
    return {
      visible: false,
      loading: false,
      info: {}
    }
  },
  methods: {
    open(detailId) {
      this.visible = true
      this.loading = true
      getAnswerDetail(detailId).then(res => {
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
