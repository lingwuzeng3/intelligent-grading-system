<template>
  <el-drawer title="成绩等级配置详情" :visible.sync="visible" direction="rtl" size="70%" append-to-body :before-close="handleClose" custom-class="detail-drawer">
    <div v-loading="loading" class="drawer-content">
      <h4 class="section-header">基本信息</h4>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">等级名称：</label>
            <span class="info-value plaintext">
              {{ info.levelName }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">等级编码：</label>
            <span class="info-value plaintext">
              <dict-tag :options="dict.type.score_level" :value="info.levelCode"/>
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
            <label class="info-label">最高分：</label>
            <span class="info-value plaintext">
              {{ info.maxScore }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">显示颜色：</label>
            <span class="info-value plaintext">
              {{ info.color }}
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
import { getScoreLevel } from '@/api/grading/scoreLevel'

export default {
  name: 'XdScoreLevelViewDrawer',
  dicts: ['score_level'],
  data() {
    return {
      visible: false,
      loading: false,
      info: {}
    }
  },
  methods: {
    open(levelId) {
      this.visible = true
      this.loading = true
      getScoreLevel(levelId).then(res => {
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
