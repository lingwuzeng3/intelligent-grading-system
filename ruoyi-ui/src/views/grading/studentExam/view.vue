<template>
  <el-drawer title="学生参考记录详情" :visible.sync="visible" direction="rtl" size="70%" append-to-body :before-close="handleClose" custom-class="detail-drawer">
    <div v-loading="loading" class="drawer-content">
      <h4 class="section-header">基本信息</h4>
      <el-row :gutter="20" class="mb8">
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">座位号：</label>
            <span class="info-value plaintext">
              {{ info.seatNo }}
            </span>
          </div>
        </el-col>
        <el-col :span="12">
          <div class="info-item">
            <label class="info-label">参考状态：</label>
            <span class="info-value plaintext">
              <dict-tag :options="dict.type.stu_exam_status" :value="info.examStatus"/>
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
import { getStudentExam } from '@/api/grading/studentExam'

export default {
  name: 'XdStudentExamViewDrawer',
  dicts: ['stu_exam_status'],
  data() {
    return {
      visible: false,
      loading: false,
      info: {}
    }
  },
  methods: {
    open(stuExamId) {
      this.visible = true
      this.loading = true
      getStudentExam(stuExamId).then(res => {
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
