<template>
  <el-drawer title="考试分析详情" :visible.sync="visible" direction="rtl" size="70%" append-to-body :before-close="handleClose" custom-class="detail-drawer">
    <div v-loading="loading" class="drawer-content">
      <h4 class="section-header">基本信息</h4>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">平均分：</label>
            <span class="info-value plaintext">
              {{ info.avgScore }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">最高分：</label>
            <span class="info-value plaintext">
              {{ info.maxScore }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">最低分：</label>
            <span class="info-value plaintext">
              {{ info.minScore }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">及格率：</label>
            <span class="info-value plaintext">
              {{ info.passRate }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">优秀率：</label>
            <span class="info-value plaintext">
              {{ info.excellentRate }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">难度系数：</label>
            <span class="info-value plaintext">
              {{ info.difficulty }}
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
import { getExamAnalysis } from '@/api/grading/examAnalysis'

export default {
  name: 'XdExamAnalysisViewDrawer',
  dicts: [],
  data() {
    return {
      visible: false,
      loading: false,
      info: {}
    }
  },
  methods: {
    open(analysisId) {
      this.visible = true
      this.loading = true
      getExamAnalysis(analysisId).then(res => {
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
