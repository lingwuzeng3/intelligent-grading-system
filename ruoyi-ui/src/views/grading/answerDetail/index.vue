<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="考试科目" prop="examCourseId">
        <el-select v-model="queryParams.examCourseId" placeholder="请选择考试科目" filterable clearable @change="handleQuery">
          <el-option
            v-for="item in examCourseOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="学号/姓名" prop="studentNo">
        <el-input
          v-model="queryParams.studentNo"
          placeholder="请输入学号或姓名"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:answerDetail:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="summaryList" row-key="sheetId" @expand-change="handleExpandChange">
      <el-table-column type="expand" width="48">
        <template slot-scope="scope">
          <div class="detail-wrap" v-loading="detailLoading[scope.row.sheetId]">
            <el-table :data="detailMap[scope.row.sheetId] || []" size="mini" border>
              <el-table-column label="题号" prop="questionNo" width="70" align="center" />
              <el-table-column label="学生答案" prop="answer" min-width="100" align="center" />
              <el-table-column label="正确答案" prop="standardAnswer" width="200" align="center" />
              <el-table-column label="是否正确" width="100" align="center">
                <template slot-scope="s">
                  <dict-tag :options="dict.type.xd_yes_no" :value="s.row.isCorrect"/>
                </template>
              </el-table-column>
              <el-table-column label="本题得分" prop="score" width="100" align="center" />
              <el-table-column label="识别置信度" prop="confidence" width="150" align="center" />
            </el-table>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="学号" align="center" prop="studentNo" width="100" show-overflow-tooltip />
      <el-table-column label="姓名" align="center" prop="studentName" width="100" show-overflow-tooltip />
      <el-table-column label="班级" align="center" prop="className" width="100" show-overflow-tooltip />
      <el-table-column label="考试" align="center" prop="examName" width="200" show-overflow-tooltip />
      <el-table-column label="科目" align="center" prop="courseName" width="100" show-overflow-tooltip />
      <el-table-column label="作答内容" align="left" prop="answerSummary" min-width="300" show-overflow-tooltip />
      <el-table-column label="题数" align="center" prop="answerCount" width="60" />
      <el-table-column label="答对" align="center" prop="correctCount" width="60" />
      <el-table-column label="得分" align="center" prop="totalScore" width="60" />
      <el-table-column label="操作" width="100" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-refresh"
            @click="handleRecognize(scope.row)"
            v-hasPermi="['grading:answerDetail:edit']"
          >重新识别</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script>
import { listAnswerDetail, getAnswerSummary } from "@/api/grading/answerDetail"
import { recognizeAnswerSheet } from "@/api/grading/answerSheet"
import { listExamCourse } from "@/api/grading/examCourse"

export default {
  name: "AnswerDetail",
  dicts: ['xd_yes_no'],
  data() {
    return {
      loading: false,
      showSearch: true,
      total: 0,
      // 一个学生一张答题卡一行
      summaryList: [],
      // 展开行按 sheetId 缓存逐题明细
      detailMap: {},
      detailLoading: {},
      examCourseOptions: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        examCourseId: null,
        studentNo: null
      }
    }
  },
  created() {
    this.getList()
    this.loadExamCourses()
  },
  methods: {
    getList() {
      this.loading = true
      getAnswerSummary(this.queryParams).then(res => {
        this.summaryList = res.rows || []
        this.total = res.total || 0
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    loadExamCourses() {
      listExamCourse({ pageNum: 1, pageSize: 500 }).then(res => {
        this.examCourseOptions = (res.rows || []).map(o => ({
          value: o.examCourseId,
          label: `${o.examName || ''}${o.examName && o.courseName ? ' - ' : ''}${o.courseName || ''}`
        }))
      })
    },
    /** 展开行时按需加载该学生的逐题明细 */
    handleExpandChange(row, expandedRows) {
      const expanded = Array.isArray(expandedRows)
        ? expandedRows.some(item => item.sheetId === row.sheetId)
        : !!expandedRows
      if (!expanded || this.detailMap[row.sheetId]) return
      this.$set(this.detailLoading, row.sheetId, true)
      listAnswerDetail({ sheetId: row.sheetId, pageNum: 1, pageSize: 500 }).then(res => {
        this.$set(this.detailMap, row.sheetId, res.rows || [])
        this.$set(this.detailLoading, row.sheetId, false)
      }).catch(() => {
        this.$set(this.detailLoading, row.sheetId, false)
      })
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    handleExport() {
      this.download('grading/answerDetail/summary/export', {
        ...this.queryParams
      }, `学生作答汇总_${new Date().getTime()}.xlsx`)
    },
    /** 重新识别该学生答题卡的客观题 */
    handleRecognize(row) {
      this.$modal.confirm('是否重新识别学号「' + (row.studentNo || '') + '」的答题卡？').then(() => {
        return recognizeAnswerSheet(row.sheetId, row.examCourseId)
      }).then(() => {
        this.$modal.msgSuccess("识别完成")
        this.$set(this.detailMap, row.sheetId, null)
        this.getList()
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
.detail-wrap {
  padding: 8px 20px 12px 48px;
  background: #f8fafd;
}
</style>
