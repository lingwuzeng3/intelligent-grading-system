<template>
  <div class="compose-page">
    <!-- 顶部工具栏 -->
    <div class="compose-topbar">
      <div class="left">
        <el-button class="top-btn" icon="el-icon-back" size="small" @click="goBack">返回</el-button>
        <i class="el-icon-magic-stick topbar-icon" />
        <span class="paper-name">{{ paper.paperName || '试卷' }}</span>
        <span v-if="paper.courseName" class="topbar-tag">{{ paper.courseName }}</span>
        <span class="topbar-tag">总分 {{ totalScore }}</span>
        <span class="topbar-tag">题目 {{ totalCount }} 题</span>
        <span class="topbar-tag">{{ paper.paperSize || 'A3' }} 纸张</span>
        <span v-if="dirty" class="dirty-tip">有未保存的修改</span>
      </div>
      <div class="right">
        <el-button class="top-btn" size="small" icon="el-icon-setting" @click="headerOpen = true">卷头设置</el-button>
        <el-button class="top-btn top-btn-danger" size="small" icon="el-icon-delete" @click="handleClear">清空重来</el-button>
        <el-button class="top-btn" size="small" icon="el-icon-view" @click="goPreview">预览打印</el-button>
        <el-button class="top-btn top-btn-primary" size="small" icon="el-icon-check" :loading="saving" @click="handleSave">保存组卷</el-button>
      </div>
    </div>
    <div class="compose-subtitle"><i class="el-icon-info" /> 从左侧题库勾选题目加入试卷，可拖拽排序并按大题分组，保存后即可按纸张规格预览、图片预览与打印</div>

    <div class="compose-body">
      <!-- 左侧题库 -->
      <div class="bank-panel">
        <div class="panel-title">
          <span><span class="bar" /><i class="el-icon-collection" /> 题库选题</span>
          <span class="panel-actions">
            <el-button v-if="smart" type="primary" plain size="mini" icon="el-icon-magic-stick" @click="openAutoCompose">智能组卷</el-button>
            <el-button type="primary" size="mini" icon="el-icon-plus" :disabled="bankSelection.length === 0" @click="handleAddSelected">
              加入试卷（{{ bankSelection.length }}）
            </el-button>
          </span>
        </div>
        <div class="bank-filter">
          <el-select v-model="bankQuery.questionType" placeholder="题型" clearable size="mini" style="width: 78px" @change="handleBankQuery">
            <el-option v-for="d in dict.type.question_type" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
          <el-select v-model="bankQuery.tag" placeholder="大题" clearable filterable size="mini" style="width: 108px" @change="handleBankQuery">
            <el-option v-for="t in sectionOptions" :key="t" :label="t" :value="t" />
          </el-select>
          <el-select v-model="bankQuery.difficulty" placeholder="难度" clearable size="mini" style="width: 74px" @change="handleBankQuery">
            <el-option v-for="d in dict.type.xd_difficulty" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
          <el-input v-model="bankQuery.content" placeholder="搜索题干" clearable size="mini" style="flex: 1; min-width: 0" @keyup.enter.native="handleBankQuery" />
          <el-button size="mini" icon="el-icon-search" @click="handleBankQuery">搜索</el-button>
        </div>
        <div class="bank-tip" v-if="subjectName"><i class="el-icon-lock" /> 当前试卷科目：{{ subjectName }}，大题与题目仅显示该科目</div>
        <div class="bank-target">
          加入到大题：
          <el-select v-model="targetSectionId" size="mini" style="width: 150px">
            <el-option v-for="g in groups" :key="g.key" :label="g.sectionName" :value="g.sectionId" />
          </el-select>
        </div>
        <el-table
          ref="bankTable"
          v-loading="bankLoading"
          :data="bankList"
          row-key="questionId"
          :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
          default-expand-all
          size="mini"
          border
          height="calc(100vh - 300px)"
          @selection-change="handleBankSelection"
        >
          <el-table-column type="selection" width="42" align="center" />
          <el-table-column label="题干" min-width="160">
            <template slot-scope="scope">
              <div class="bank-content" :class="{ 'bank-parent': scope.row.children && scope.row.children.length }">
                <span v-if="scope.row.children && scope.row.children.length" class="bank-read-tag">阅读</span>
                <span v-if="scope.row.children && scope.row.children.length" class="bank-child-count">{{ scope.row.children.length }} 小题</span>
                {{ plain(scope.row.content) }}
              </div>
              <div class="bank-options" v-if="scope.row.options && scope.row.options.length">
                <span v-for="o in scope.row.options" :key="o.optionId">{{ o.optionKey }}.{{ plain(o.optionText) }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="大题" width="92" align="center">
            <template slot-scope="scope">
              <span class="bank-tag">{{ scope.row.tag || '未分类' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="题型" width="58" align="center">
            <template slot-scope="scope">{{ typeLabel(scope.row.questionType) }}</template>
          </el-table-column>
          <el-table-column label="分值" width="44" align="center" prop="score" />
          <el-table-column label="操作" width="150" align="center">
            <template slot-scope="scope">
              <el-button type="text" size="mini" @click="handleAddOne(scope.row)">
                {{ scope.row.children && scope.row.children.length ? '加入整组' : '加入' }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination
          v-show="bankTotal > 0"
          :total="bankTotal"
          :page.sync="bankQuery.pageNum"
          :limit.sync="bankQuery.pageSize"
          :page-sizes="[10, 20, 50]"
          layout="total, prev, pager, next"
          @pagination="loadBank"
        />
      </div>

      <!-- 右侧试卷结构 -->
      <div class="structure-panel" v-loading="loading">
        <div class="panel-title">
          <span><span class="bar" /><i class="el-icon-document" /> 试卷结构</span>
          <div>
            <el-button size="mini" icon="el-icon-plus" @click="addSection">新增大题</el-button>
          </div>
        </div>
        <div class="structure-scroll">
          <div v-for="(g, gi) in groups" :key="g.key" class="section-card" :class="{ 'section-ungrouped': g.sectionId === null }">
            <div class="section-head">
              <span class="sec-index">{{ g.sectionId === null ? '·' : roman(gi + 1) }}</span>
              <span class="sec-name">{{ g.sectionName }}</span>
              <span class="sec-stat">{{ groupCount(g) }} 题 / {{ groupScore(g) }} 分</span>
              <div class="sec-actions">
                <template v-if="g.sectionId !== null">
                  <el-button type="text" size="mini" icon="el-icon-top" title="上移大题" :disabled="sectionPos(g) === 0" @click="moveSection(g, -1)" />
                  <el-button type="text" size="mini" icon="el-icon-bottom" title="下移大题" :disabled="sectionPos(g) === realSectionCount - 1" @click="moveSection(g, 1)" />
                </template>
                <el-button v-if="g.sectionId !== null" type="text" size="mini" @click="renameSection(g)">重命名</el-button>
                <el-button v-if="g.sectionId !== null" type="text" size="mini" class="danger-text" @click="deleteSection(g)">删除</el-button>
              </div>
            </div>
            <draggable
              :list="g.questions"
              group="paper-questions"
              handle=".drag-handle"
              :animation="150"
              class="q-list"
              ghost-class="q-ghost"
              @end="onDragEnd"
            >
              <div v-for="q in g.questions" :key="q.questionId" class="q-item">
                <span class="drag-handle" title="拖动排序"><i class="el-icon-rank" /></span>
                <span class="q-no">{{ q.questionNo }}</span>
                <div class="q-main">
                  <div class="q-content">{{ plain(q.content) }}</div>
                  <div class="q-meta">
                    <span class="q-type">{{ typeLabel(q.questionType) }}</span>
                    <span class="q-diff" :class="'diff-' + q.difficulty">{{ diffLabel(q.difficulty) }}</span>
                    <span v-if="q.imageUrl || hasImage(q.content)" class="q-image-tag"><i class="el-icon-picture" /> 含图</span>
                    <span v-if="q.children && q.children.length" class="q-image-tag">{{ q.children.length }} 个小问</span>
                  </div>
                  <div class="q-children" v-if="q.children && q.children.length">
                    <div v-for="c in q.children" :key="c.questionId" class="q-child">
                      <span class="q-child-no">{{ c.questionNo }}</span>
                      <span class="q-child-content">{{ plain(c.content) }}</span>
                    </div>
                  </div>
                </div>
                <div class="q-score">
                  <el-input-number
                    v-model="q.score"
                    :min="0"
                    :precision="1"
                    :controls="false"
                    size="mini"
                    style="width: 52px"
                    @change="markDirty"
                  />
                  <span class="unit">分</span>
                </div>
                <el-button type="text" size="mini" class="danger-text q-del" icon="el-icon-delete" @click="handleRemove(q)" />
              </div>
            </draggable>
            <div v-if="g.questions.length === 0" class="empty-tip">拖动题目到此分组</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 卷头设置 -->
    <el-dialog title="卷头设置" :visible.sync="headerOpen" width="620px" append-to-body>
      <el-form label-width="100px" size="small">
        <el-form-item label="考试安排">
          <el-select v-model="header.examId" placeholder="请选择考试安排" clearable filterable style="width: 100%">
            <el-option
              v-for="e in examOptions"
              :key="e.examId"
              :label="examOptionLabel(e)"
              :value="e.examId"
            />
          </el-select>
          <div class="header-tip"><i class="el-icon-info" /> 仅显示已添加“{{ paper.courseName || '本科目' }}”的考试安排</div>
        </el-form-item>
        <el-form-item label="考试科目">
          <el-input :value="paper.courseName" disabled placeholder="由试卷所属科目决定" />
        </el-form-item>
        <el-form-item label="卷面标题">
          <el-input v-model="header.paperTitle" placeholder="如：2026学年度第一学期期末考试" />
        </el-form-item>
        <el-row>
          <el-col :span="12">
            <el-form-item label="学校名称">
              <el-input v-model="header.schoolName" placeholder="请输入学校名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试时长">
              <el-input v-model.number="header.examDuration" placeholder="分钟">
                <template slot="append">分钟</template>
              </el-input>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="考生须知">
          <el-input v-model="header.instructions" type="textarea" :rows="4" placeholder="请输入考生须知" />
        </el-form-item>
        <el-form-item label="纸张规格">
          <el-radio-group v-model="header.paperSize">
            <el-radio-button label="A3">A3（297×420mm）</el-radio-button>
            <el-radio-button label="A4">A4（210×297mm）</el-radio-button>
          </el-radio-group>
          <div class="header-tip"><i class="el-icon-info" /> 默认 A3，可选 A4；试卷与答案卷按所选规格排版与打印</div>
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button type="primary" @click="applyHeader">确 定</el-button>
        <el-button @click="headerOpen = false">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 智能组卷 -->
    <el-dialog v-if="smart" title="智能组卷" :visible.sync="autoOpen" width="840px" top="4vh" :close-on-click-modal="false">
      <div class="auto-subtitle"><i class="el-icon-magic-stick" /> 从题库中按大题数量与难度分布自动抽取题目，加入当前试卷</div>
      <el-form label-width="100px" size="small">
        <div class="auto-section-title"><span class="bar" />题库题目统计（按大题）</div>
        <el-row :gutter="14">
          <el-col :span="6" v-for="c in sectionCards" :key="'card-' + c.name">
            <div class="auto-card" :class="'auto-card-' + c.theme">
              <div class="auto-card-top"><span class="dot" />{{ c.name }}</div>
              <div class="auto-card-count">{{ c.count }}<small> 题</small></div>
              <div class="auto-card-sub">题库可用</div>
            </div>
          </el-col>
        </el-row>
        <div v-if="!sectionCards.length" class="auto-empty">本科目题库暂无大题分类数据</div>

        <div class="auto-section-title">
          <span class="bar" />按大题抽题数量
          <span v-if="templateApplied" class="auto-title-hint"><i class="el-icon-magic-stick" /> 已按{{ templateName }}模板预填，可自行调整</span>
        </div>
        <el-row :gutter="14">
          <el-col :span="6" v-for="c in sectionCards" :key="'in-' + c.name">
            <div class="auto-input-box">
              <div class="auto-input-label">{{ c.name }}数量</div>
              <el-input-number v-model="autoForm.sectionCounts[c.name]" :min="0" :max="c.count" style="width: 100%" controls-position="right" />
              <div class="auto-hint">最多 {{ c.count }} 题<template v-if="tplCount(c.name)"> · 模板 {{ tplCount(c.name) }} 题</template></div>
            </div>
          </el-col>
        </el-row>

        <div class="auto-section-title"><span class="bar" />难度分布</div>
        <el-row :gutter="14">
          <el-col :span="8" v-for="d in autoDiffs" :key="'diff-' + d.value">
            <div class="auto-input-box">
              <div class="auto-input-label"><span class="auto-diff-tag" :class="'auto-diff-' + d.value">{{ d.label }}</span></div>
              <el-input-number v-model="autoForm.diffCounts[d.value]" :min="0" :max="autoStats.diffCounts[d.value] || 0" style="width: 100%" controls-position="right" />
              <div class="auto-hint">最多 {{ autoStats.diffCounts[d.value] || 0 }} 题</div>
            </div>
          </el-col>
        </el-row>

        <div class="auto-summary">
          <span>总计 <b>{{ autoTotal }}</b> 题</span>
          <span class="s-divider" />
          <span>难度分布：易 <b>{{ autoForm.diffCounts['1'] }}</b> - 中 <b>{{ autoForm.diffCounts['2'] }}</b> - 难 <b>{{ autoForm.diffCounts['3'] }}</b></span>
          <span class="s-divider" />
          <span>目标试卷：<b>{{ paper.paperName || '' }}</b></span>
        </div>
      </el-form>
      <div slot="footer">
        <el-button type="primary" icon="el-icon-magic-stick" :loading="autoLoading" @click="submitAutoCompose">开始组卷</el-button>
        <el-button @click="autoOpen = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import draggable from 'vuedraggable'
import {
  getPaperStructure,
  savePaperStructure,
  listBankQuestions,
  addBankQuestions,
  removePaperQuestion,
  clearPaperQuestions,
  getBankStats,
  autoCompose,
  getPaperExamOptions
} from '@/api/grading/paper'

export default {
  name: 'PaperCompose',
  components: { draggable },
  props: {
    // 智能组卷页面：与组卷工作台共用功能，额外提供智能组卷入口
    smart: {
      type: Boolean,
      default: false
    }
  },
  dicts: ['question_type', 'xd_difficulty'],
  data() {
    return {
      paperId: null,
      loading: false,
      saving: false,
      dirty: false,
      paper: {},
      header: { examId: null, paperTitle: '', schoolName: '', examDuration: null, instructions: '', paperSize: 'A3' },
      headerOpen: false,
      examOptions: [],
      groups: [],
      tempSeq: 0,
      targetSectionId: null,
      // 题库
      bankLoading: false,
      bankList: [],
      bankTotal: 0,
      bankSelection: [],
      // 当前试卷科目及其大题（仅本科目）
      subjectName: '',
      sectionOptions: [],
      bankQuery: {
        pageNum: 1,
        pageSize: 10,
        questionType: null,
        tag: null,
        difficulty: null,
        content: null
      },
      // 智能组卷
      autoOpen: false,
      autoLoading: false,
      autoForm: {
        category: null,
        tag: null,
        // 按大题抽题：key 为大题名，value 为抽题数量
        sectionCounts: {},
        diffCounts: { '1': 0, '2': 0, '3': 0 }
      },
      autoDiffs: [
        { value: '1', label: '易' },
        { value: '2', label: '中' },
        { value: '3', label: '难' }
      ],
      autoStats: {
        categories: [],
        tags: [],
        sectionCounts: {},
        sectionDefaults: {},
        stage: '',
        typeCounts: {},
        diffCounts: {}
      }
    }
  },
  computed: {
    totalScore() {
      let sum = 0
      this.groups.forEach(g => g.questions.forEach(q => { sum += this.questionScore(q) }))
      return Math.round(sum * 10) / 10
    },
    totalCount() {
      let n = 0
      this.groups.forEach(g => g.questions.forEach(q => { n += this.questionCount(q) }))
      return n
    },
    autoTotal() {
      return Object.values(this.autoForm.sectionCounts).reduce((a, b) => a + (Number(b) || 0), 0)
    },
    // 当前试卷科目的大题卡片（含可用题数），仅显示本科目大题
    sectionCards() {
      const themes = ['blue', 'green', 'yellow', 'red']
      return Object.keys(this.autoStats.sectionCounts || {}).map((name, i) => ({
        name,
        count: this.autoStats.sectionCounts[name] || 0,
        theme: themes[i % themes.length]
      }))
    },
    // 本科目是否命中模板（用于提示已预填数量）
    templateApplied() {
      return Object.values(this.autoStats.sectionDefaults || {}).some(v => Number(v) > 0)
    },
    // 模板名称：优先用后端返回的固定模板名，未配置模板时按学段兜底
    templateName() {
      const tpl = this.autoStats.template
      if (tpl && tpl.templateName) return tpl.templateName
      return this.autoStats.stage === '初中' ? '中考' : '高考'
    },
    realSectionCount() {
      return this.groups.filter(g => g.sectionId !== null).length
    }
  },
  created() {
    this.paperId = this.$route.query.paperId
    if (!this.paperId) {
      this.$modal.msgWarning('缺少试卷参数')
      this.goBack()
      return
    }
    this.loadStructure()
    this.loadBank()
    this.loadSectionOptions()
  },
  watch: {
    // 同一路由切换到另一份试卷时组件会被复用，需清空上一份试卷的组卷状态再重新加载
    '$route.query.paperId'(val, oldVal) {
      if (!val || val === oldVal) return
      this.paperId = val
      this.paper = {}
      this.header = { examId: null, paperTitle: '', schoolName: '', examDuration: null, instructions: '', paperSize: 'A3' }
      this.examOptions = []
      this.groups = []
      this.tempSeq = 0
      this.targetSectionId = null
      this.bankList = []
      this.bankTotal = 0
      this.bankSelection = []
      this.bankQuery.pageNum = 1
      this.bankQuery.tag = null
      this.sectionOptions = []
      this.subjectName = ''
      this.dirty = false
      this.headerOpen = false
      this.autoOpen = false
      this.loadStructure()
      this.loadBank()
      this.loadSectionOptions()
    }
  },
  methods: {
    loadStructure(data) {
      const apply = (res) => {
        this.paper = res.paper || {}
        this.header = {
          examId: this.paper.examId || null,
          paperTitle: this.paper.paperTitle || '',
          schoolName: this.paper.schoolName || '',
          examDuration: this.paper.examDuration || null,
          instructions: this.paper.instructions || '',
          paperSize: this.paper.paperSize || 'A3'
        }
        this.buildGroups(res)
        this.dirty = false
        this.loadExamOptions()
      }
      if (data) {
        apply(data)
        return
      }
      this.loading = true
      getPaperStructure(this.paperId).then(res => {
        apply(res.data || {})
      }).finally(() => {
        this.loading = false
      })
    },
    buildGroups(data) {
      const sections = (data.sections || []).slice().sort((a, b) => (a.orderNum || 0) - (b.orderNum || 0))
      const all = data.questions || []
      const tops = all.filter(q => !q.parentId)
      const childrenMap = {}
      all.filter(q => q.parentId).forEach(q => {
        if (!childrenMap[q.parentId]) childrenMap[q.parentId] = []
        childrenMap[q.parentId].push(q)
      })
      tops.forEach(q => {
        q.children = childrenMap[q.questionId] || []
        // 材料题（阅读理解等）本身分值为 0，显示与保存都按小题分值合计
        if (q.children.length) {
          const sum = q.children.reduce((a, c) => a + (Number(c.score) || 0), 0)
          if (!Number(q.score)) q.score = Math.round(sum * 10) / 10
        }
      })

      const groups = sections.map((s, i) => ({
        key: 's' + s.sectionId,
        sectionId: s.sectionId,
        sectionName: s.sectionName || ('第' + (i + 1) + '大题'),
        sectionDesc: s.sectionDesc || '',
        questions: []
      }))
      const ungrouped = { key: 'ungrouped', sectionId: null, sectionName: '未归入大题', sectionDesc: '', questions: [] }
      tops.forEach(q => {
        let g = groups.find(x => x.sectionId === q.sectionId)
        if (!g) g = ungrouped
        g.questions.push(q)
      })
      groups.push(ungrouped)
      this.groups = groups
      if (this.targetSectionId === null || !groups.some(g => g.sectionId === this.targetSectionId)) {
        this.targetSectionId = groups.length > 1 ? groups[0].sectionId : null
      }
    },
    loadBank() {
      this.bankLoading = true
      listBankQuestions({ ...this.bankQuery, paperId: this.paperId }).then(res => {
        this.bankList = res.rows || []
        this.bankTotal = res.total || 0
      }).finally(() => {
        this.bankLoading = false
      })
    },
    handleBankQuery() {
      this.bankQuery.pageNum = 1
      this.loadBank()
    },
    /** 加载当前试卷科目下的大题选项（其他科目的大题不显示） */
    loadSectionOptions() {
      getBankStats({ paperId: this.paperId }).then(res => {
        const data = res.data || {}
        this.subjectName = data.subject || ''
        this.sectionOptions = data.tags || []
      })
    },
    handleBankSelection(rows) {
      this.bankSelection = rows
    },
    handleAddSelected() {
      if (!this.bankSelection.length) return
      this.doAdd(this.bankSelection.map(q => q.questionId))
    },
    handleAddOne(row) {
      this.doAdd([row.questionId])
    },
    doAdd(questionIds) {
      addBankQuestions(this.paperId, { questionIds, sectionId: this.targetSectionId }).then(res => {
        const added = (res.data && res.data.added) || 0
        const skipped = (res.data && res.data.skipped) || 0
        this.$modal.msgSuccess('已加入 ' + added + ' 题' + (skipped ? '，跳过 ' + skipped + ' 题（重复或无效）' : ''))
        this.loadStructure()
        this.$refs.bankTable && this.$refs.bankTable.clearSelection()
      })
    },
    /** 打开智能组卷 */
    openAutoCompose() {
      this.autoForm.category = null
      this.autoForm.tag = null
      this.autoForm.sectionCounts = {}
      this.autoForm.diffCounts = { '1': 0, '2': 0, '3': 0 }
      this.autoOpen = true
      this.loadAutoStats()
    },
    /** 加载题库统计 */
    loadAutoStats() {
      getBankStats({ paperId: this.paperId, category: this.autoForm.category, tag: this.autoForm.tag }).then(res => {
        this.autoStats = res.data || { categories: [], tags: [], typeCounts: {}, diffCounts: {} }
        // 试卷已绑定科目时，分类由后端锁定，界面同步显示
        if (this.autoStats.subject) {
          this.autoForm.category = this.autoStats.subject
        }
        Object.keys(this.autoForm.sectionCounts).forEach(k => {
          const max = this.autoStats.sectionCounts[k] || 0
          if (this.autoForm.sectionCounts[k] > max) this.autoForm.sectionCounts[k] = max
        })
        // 按当前科目的题库存量大题并初始化数量（切换科目/试卷后不保留其他科目的大题）
        // 各大题默认题量一律取学段模板（高考/中考）的默认值，未在模板中的大题默认 0
        Object.keys(this.autoStats.sectionCounts || {}).forEach(name => {
          if (this.autoForm.sectionCounts[name] === undefined) {
            const def = this.autoStats.sectionDefaults[name] || 0
            this.$set(this.autoForm.sectionCounts, name, def)
          }
        })
        Object.keys(this.autoForm.sectionCounts).forEach(name => {
          if (this.autoStats.sectionCounts[name] === undefined) {
            this.$delete(this.autoForm.sectionCounts, name)
          }
        })
        Object.keys(this.autoForm.diffCounts).forEach(k => {
          const max = this.autoStats.diffCounts[k] || 0
          if (this.autoForm.diffCounts[k] > max) this.autoForm.diffCounts[k] = max
        })
      })
    },
    /** 提交智能组卷 */
    submitAutoCompose() {
      if (this.autoTotal === 0) {
        this.$modal.msgWarning('请至少为一个大题填写抽题数量')
        return
      }
      const diffTotal = Object.values(this.autoForm.diffCounts).reduce((a, b) => a + (Number(b) || 0), 0)
      if (diffTotal > this.autoTotal) {
        this.$modal.msgWarning('难度分布总数不能超过总题数 ' + this.autoTotal + ' 题')
        return
      }
      this.autoLoading = true
      // 卷面大题名 → 题库 tag 的映射随请求下发，保证模板大题能正确抽题
      const payload = Object.assign({}, this.autoForm, { sectionTagMap: this.autoStats.sectionTagMap || {} })
      autoCompose(this.paperId, payload).then(res => {
        const copied = (res.data && res.data.copied) || 0
        this.$modal.msgSuccess('智能组卷成功，已为本试卷抽入 ' + copied + ' 道题')
        this.autoOpen = false
        this.loadStructure()
      }).finally(() => {
        this.autoLoading = false
      })
    },
    onDragEnd() {
      this.groups.forEach(g => {
        g.questions.forEach(q => { q.sectionId = g.sectionId })
      })
      this.markDirty()
    },
    markDirty() {
      this.dirty = true
    },
    addSection() {
      this.tempSeq--
      const id = this.tempSeq
      const group = {
        key: 't' + id,
        sectionId: id,
        sectionName: '第' + (this.groups.filter(g => g.sectionId !== null).length + 1) + '大题',
        sectionDesc: '',
        questions: []
      }
      const insertAt = this.groups.length - 1
      this.groups.splice(insertAt, 0, group)
      this.targetSectionId = id
      this.markDirty()
    },
    renameSection(g) {
      this.$prompt('请输入大题名称', '重命名大题', {
        inputValue: g.sectionName,
        confirmButtonText: '确定',
        cancelButtonText: '取消'
      }).then(({ value }) => {
        if (value) {
          g.sectionName = value
          this.markDirty()
        }
      }).catch(() => {})
    },
    deleteSection(g) {
      this.$modal.confirm('删除大题后，其中的题目会移到「未归入大题」，是否继续？').then(() => {
        const ungrouped = this.groups.find(x => x.sectionId === null)
        if (ungrouped) {
          g.questions.forEach(q => {
            q.sectionId = null
            ungrouped.questions.push(q)
          })
        }
        this.groups = this.groups.filter(x => x !== g)
        this.markDirty()
        this.handleSave()
      }).catch(() => {})
    },
    handleRemove(q) {
      this.$modal.confirm('确认从试卷中移除题目「' + (q.questionNo || '') + '」？').then(() => {
        return removePaperQuestion(this.paperId, q.questionId)
      }).then(() => {
        this.$modal.msgSuccess('移除成功')
        this.loadStructure()
      }).catch(() => {})
    },
    handleClear() {
      this.$modal.confirm('确认清空本试卷全部题目与大题？此操作不可恢复。').then(() => {
        return clearPaperQuestions(this.paperId)
      }).then(() => {
        this.$modal.msgSuccess('已清空')
        this.loadStructure()
      }).catch(() => {})
    },
    /** 加载当前科目可用的考试安排 */
    loadExamOptions() {
      getPaperExamOptions(this.paperId).then(res => {
        this.examOptions = res.data || []
      })
    },
    examOptionLabel(e) {
      const term = [e.semester].filter(Boolean).join(' ')
      return term ? e.examName + '（' + term + '）' : e.examName
    },
    applyHeader() {
      const picked = this.examOptions.find(e => e.examId === this.header.examId)
      this.paper.examId = this.header.examId
      this.paper.examName = picked ? picked.examName : ''
      if (picked && picked.examCourseId) {
        this.paper.examCourseId = picked.examCourseId
      }
      this.paper.paperTitle = this.header.paperTitle
      this.paper.schoolName = this.header.schoolName
      this.paper.examDuration = this.header.examDuration
      this.paper.instructions = this.header.instructions
      this.paper.paperSize = this.header.paperSize || 'A3'
      this.headerOpen = false
      this.markDirty()
    },
    buildPayload() {
      const sections = []
      const questions = []
      let sectionOrder = 0
      this.groups.forEach(g => {
        if (g.sectionId !== null) {
          sectionOrder++
          sections.push({
            sectionId: g.sectionId,
            sectionName: g.sectionName,
            sectionDesc: g.sectionDesc,
            orderNum: sectionOrder
          })
        }
        g.questions.forEach(q => {
          // 材料题只是短文，本身不计分；分值只保存在它下面的小题上
          const isMaterial = q.children && q.children.length
          questions.push({ questionId: q.questionId, sectionId: g.sectionId, score: isMaterial ? 0 : this.questionScore(q) })
          ;(q.children || []).forEach(c => {
            questions.push({ questionId: c.questionId, sectionId: g.sectionId })
          })
        })
      })
      return {
        paper: {
          examId: this.paper.examId || null,
          paperTitle: this.paper.paperTitle,
          schoolName: this.paper.schoolName,
          examDuration: this.paper.examDuration,
          instructions: this.paper.instructions,
          paperSize: this.paper.paperSize || 'A3'
        },
        sections,
        questions
      }
    },
    handleSave() {
      if (this.saving) return Promise.resolve()
      this.saving = true
      return savePaperStructure(this.paperId, this.buildPayload()).then(res => {
        this.$modal.msgSuccess('组卷已保存')
        this.loadStructure(res.data)
      }).finally(() => {
        this.saving = false
      })
    },
    goPreview() {
      const doJump = () => {
        this.$router.push({ path: '/paper/paperPreview', query: { paperId: this.paperId } })
      }
      if (this.dirty) {
        this.handleSave().then(doJump).catch(() => {})
      } else {
        doJump()
      }
    },
    goBack() {
      this.$router.push('/paper/paper')
    },
    groupScore(g) {
      let sum = 0
      g.questions.forEach(q => { sum += this.questionScore(q) })
      return Math.round(sum * 10) / 10
    },
    /** 题目分值：材料题按小题合计 */
    questionScore(q) {
      if (q.children && q.children.length) {
        let sum = 0
        q.children.forEach(c => { sum += Number(c.score) || 0 })
        return Math.round(sum * 10) / 10
      }
      return Number(q.score) || 0
    },
    /** 题目数量：材料题按小题个数统计 */
    questionCount(q) {
      return q.children && q.children.length ? q.children.length : 1
    },
    groupCount(g) {
      let n = 0
      g.questions.forEach(q => { n += this.questionCount(q) })
      return n
    },
    /** 模板中某大题的题量（用于抽题数量提示） */
    tplCount(name) {
      const items = (this.autoStats.template && this.autoStats.template.items) || []
      const hit = items.find(i => i.sectionName === name)
      return hit ? Number(hit.questionCount) || 0 : 0
    },
    /** 大题在大题列表中的位置 */
    sectionPos(g) {
      return this.groups.filter(x => x.sectionId !== null).indexOf(g)
    },
    /** 上移/下移大题（保存后按新顺序生效） */
    moveSection(g, dir) {
      if (g.sectionId === null) return
      const others = this.groups.filter(x => x.sectionId !== null)
      const idx = others.indexOf(g)
      const target = idx + dir
      if (target < 0 || target >= others.length) return
      const tmp = others[idx]
      others[idx] = others[target]
      others[target] = tmp
      const ungrouped = this.groups.filter(x => x.sectionId === null)
      this.groups = others.concat(ungrouped)
      this.markDirty()
    },
    roman(n) {
      const map = ['', '一', '二', '三', '四', '五', '六', '七', '八', '九', '十']
      return map[n] || String(n)
    },
    typeLabel(v) {
      const d = (this.dict.type.question_type || []).find(x => x.value === v)
      return d ? d.label : (v || '')
    },
    diffLabel(v) {
      const d = (this.dict.type.xd_difficulty || []).find(x => x.value === v)
      return d ? d.label : ''
    },
    hasImage(html) {
      return !!html && html.indexOf('<img') > -1
    },
    plain(html) {
      if (!html) return ''
      const div = document.createElement('div')
      div.innerHTML = html
      if (div.querySelector('img')) {
        div.querySelectorAll('img').forEach(img => { img.replaceWith(document.createTextNode('[图片]')) })
      }
      return (div.textContent || '').replace(/\s+/g, ' ').trim()
    }
  }
}
</script>

<style scoped>
.compose-page {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  background: #f7f9fc;
  padding: 8px;
  box-sizing: border-box;
}
.compose-topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 6px;
  background: linear-gradient(135deg, #409eff 0%, #6f6af8 100%);
  border-radius: 10px;
  padding: 9px 16px;
  box-shadow: 0 3px 12px rgba(64, 128, 255, 0.22);
  margin-bottom: 8px;
}
.compose-topbar .left,
.compose-topbar .right {
  display: flex;
  align-items: center;
  gap: 8px;
}
.compose-topbar .left {
  min-width: 0;
}
.compose-topbar .right {
  flex-wrap: wrap;
}
.topbar-icon {
  color: #fff;
  font-size: 18px;
  margin-right: 2px;
}
.compose-topbar .top-btn {
  background: rgba(255, 255, 255, 0.16);
  border-color: rgba(255, 255, 255, 0.55);
  color: #fff;
}
.compose-topbar .top-btn:hover,
.compose-topbar .top-btn:focus {
  background: rgba(255, 255, 255, 0.28);
  border-color: #fff;
  color: #fff;
}
.compose-topbar .top-btn-primary {
  background: #fff;
  border-color: #fff;
  color: #3d7bf0;
  font-weight: bold;
}
.compose-topbar .top-btn-primary:hover,
.compose-topbar .top-btn-primary:focus {
  background: #eef4ff;
  border-color: #eef4ff;
  color: #3d7bf0;
}
.compose-topbar .top-btn-danger {
  background: rgba(245, 108, 108, 0.28);
  border-color: rgba(255, 255, 255, 0.55);
}
.compose-topbar .top-btn-danger:hover,
.compose-topbar .top-btn-danger:focus {
  background: rgba(245, 108, 108, 0.5);
}
.paper-name {
  font-size: 15px;
  font-weight: bold;
  color: #fff;
  margin: 0 4px;
  max-width: 320px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.topbar-tag {
  font-size: 12px;
  color: #fff;
  background: rgba(255, 255, 255, 0.2);
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: 10px;
  padding: 1px 10px;
}
.dirty-tip {
  font-size: 12px;
  color: #ffe9a8;
}
.compose-subtitle {
  font-size: 12px;
  color: #909399;
  background: #eef4ff;
  border: 1px dashed #c6d9f5;
  border-radius: 6px;
  padding: 4px 12px;
  margin-bottom: 8px;
}
.compose-subtitle i {
  color: #409eff;
  margin-right: 6px;
}
.compose-body {
  flex: 1;
  display: flex;
  gap: 8px;
  /* 顶栏+副标题+页面内边距共约 230px，保证内容区始终撑满窗口剩余高度，避免下方留白 */
  min-height: calc(100vh - 230px);
}
.bank-panel {
  flex: 0 1 400px;
  min-width: 300px;
  background: #fff;
  border-radius: 10px;
  padding: 10px;
  display: flex;
  flex-direction: column;
  box-shadow: 0 2px 8px rgba(64, 128, 255, 0.08);
  min-height: 0;
}
.structure-panel {
  flex: 1;
  min-width: 0;
  background: #fff;
  border-radius: 10px;
  padding: 10px;
  display: flex;
  flex-direction: column;
  box-shadow: 0 2px 8px rgba(64, 128, 255, 0.08);
  min-height: 0;
}
.panel-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 8px;
}
.panel-title i {
  color: #409eff;
  margin-right: 4px;
}
.panel-title .bar {
  display: inline-block;
  width: 4px;
  height: 13px;
  border-radius: 2px;
  background: linear-gradient(180deg, #409eff, #6f6af8);
  margin-right: 8px;
  vertical-align: -2px;
}
.bank-filter {
  display: flex;
  gap: 6px;
  margin-bottom: 6px;
}
.bank-tip {
  font-size: 12px;
  color: #1d6f42;
  margin-bottom: 6px;
}
.auto-empty {
  font-size: 12px;
  color: #909399;
  margin-bottom: 10px;
}
.bank-target {
  font-size: 12px;
  color: #606266;
  margin-bottom: 6px;
}
.bank-content {
  font-size: 12px;
  color: #303133;
  line-height: 17px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.bank-read-tag {
  display: inline-block;
  padding: 0 4px;
  margin-right: 4px;
  font-size: 11px;
  line-height: 16px;
  color: #fff;
  background: #e6a23c;
  border-radius: 2px;
  vertical-align: 1px;
}
.bank-child-count {
  margin-right: 4px;
  font-size: 11px;
  color: #909399;
}
.bank-tag {
  font-size: 12px;
  color: #1d6f42;
}
.bank-options {
  margin-top: 2px;
  font-size: 11px;
  color: #909399;
}
.bank-options span {
  margin-right: 6px;
}
.structure-scroll {
  flex: 1;
  overflow-y: auto;
  padding-right: 4px;
}
.section-card {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  margin-bottom: 10px;
  overflow: hidden;
}
.section-card.section-ungrouped {
  border-style: dashed;
  background: #fafbfc;
}
.section-head {
  display: flex;
  align-items: center;
  background: linear-gradient(90deg, #ecf5ff 0%, #f0edff 100%);
  padding: 6px 10px;
  border-bottom: 1px solid #ebeef5;
}
.sec-index {
  width: 22px;
  height: 22px;
  line-height: 22px;
  text-align: center;
  border-radius: 50%;
  background: linear-gradient(135deg, #409eff, #6f6af8);
  color: #fff;
  font-size: 12px;
  margin-right: 8px;
}
.section-ungrouped .sec-index {
  background: #c0c4cc;
}
.sec-name {
  font-size: 13px;
  font-weight: bold;
  color: #303133;
}
.sec-stat {
  font-size: 12px;
  color: #909399;
  margin-left: 12px;
}
.sec-actions {
  margin-left: auto;
}
.sec-actions .el-button {
  padding: 0 4px;
}
.q-list {
  min-height: 20px;
  padding: 4px;
}
.q-item {
  display: flex;
  align-items: flex-start;
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 6px 8px;
  margin-bottom: 5px;
}
.q-item:hover {
  border-color: #b3d8ff;
  box-shadow: 0 1px 5px rgba(64, 158, 255, 0.12);
}
.drag-handle {
  cursor: move;
  color: #c0c4cc;
  margin-right: 6px;
  padding-top: 2px;
}
.q-no {
  min-width: 28px;
  font-weight: bold;
  color: #409eff;
  font-size: 13px;
  margin-right: 6px;
}
.q-main {
  flex: 1;
  min-width: 0;
}
.q-content {
  font-size: 12px;
  color: #303133;
  line-height: 18px;
  word-break: break-word;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.q-meta {
  margin-top: 3px;
  font-size: 11px;
  color: #909399;
}
.q-meta > span {
  margin-right: 8px;
}
.q-diff {
  padding: 0 4px;
  border-radius: 3px;
}
.q-diff.diff-1 { background: #eaf9e6; color: #5daf34; }
.q-diff.diff-2 { background: #fdf3e3; color: #d98f1f; }
.q-diff.diff-3 { background: #fdeaea; color: #dd5454; }
.q-image-tag {
  color: #409eff;
}
.q-children {
  margin-top: 4px;
  border-left: 2px solid #ebeef5;
  padding-left: 8px;
}
.q-child {
  font-size: 11px;
  color: #606266;
  line-height: 17px;
  margin-bottom: 2px;
}
.q-child-no {
  color: #409eff;
  margin-right: 4px;
}
.q-score {
  display: flex;
  align-items: center;
  margin-left: 8px;
}
.q-score .unit {
  font-size: 11px;
  color: #909399;
  margin-left: 2px;
}
.q-del {
  margin-left: 4px;
}
.danger-text {
  color: #f56c6c;
}
.empty-tip {
  text-align: center;
  font-size: 12px;
  color: #c0c4cc;
  padding: 10px 0;
}
.q-ghost {
  opacity: 0.4;
  background: #ecf5ff;
}
.panel-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}

/* ===== 智能组卷弹窗 ===== */
.auto-subtitle {
  font-size: 12px;
  color: #909399;
  background: #eef4ff;
  border: 1px dashed #c6d9f5;
  border-radius: 6px;
  padding: 4px 12px;
  margin-bottom: 10px;
}
.auto-subtitle i {
  color: #409eff;
  margin-right: 6px;
}
.auto-section-title {
  display: flex;
  align-items: center;
  font-size: 13px;
  font-weight: bold;
  color: #303133;
  margin: 0 0 6px;
}
.auto-section-title .bar {
  display: inline-block;
  width: 4px;
  height: 12px;
  border-radius: 2px;
  background: linear-gradient(180deg, #409eff, #6f6af8);
  margin-right: 8px;
}
.auto-title-hint {
  margin-left: 8px;
  font-size: 12px;
  font-weight: normal;
  color: #909399;
}
.auto-card {
  border-radius: 10px;
  padding: 12px 14px 11px;
  box-shadow: 0 2px 8px rgba(64, 128, 255, 0.08);
  position: relative;
  overflow: hidden;
  margin-bottom: 10px;
}
.auto-card::after {
  content: '';
  position: absolute;
  right: -18px;
  bottom: -18px;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  opacity: 0.15;
}
.auto-card-top {
  display: flex;
  align-items: center;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 4px;
}
.auto-card-top .dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 7px;
}
.auto-card-count {
  font-size: 20px;
  font-weight: bold;
  line-height: 22px;
}
.auto-card-count small {
  font-size: 12px;
  font-weight: normal;
  color: #909399;
}
.auto-card-sub {
  font-size: 11px;
  color: #a8abb2;
}
.auto-card-blue { background: linear-gradient(160deg, #eaf4ff 0%, #dceafd 100%); }
.auto-card-blue .auto-card-top, .auto-card-blue .auto-card-count { color: #2f7ce0; }
.auto-card-blue .auto-card-top .dot { background: #409eff; }
.auto-card-blue::after { background: #409eff; }
.auto-card-green { background: linear-gradient(160deg, #ecf9ec 0%, #ddf3dd 100%); }
.auto-card-green .auto-card-top, .auto-card-green .auto-card-count { color: #4d9e4d; }
.auto-card-green .auto-card-top .dot { background: #67c23a; }
.auto-card-green::after { background: #67c23a; }
.auto-card-yellow { background: linear-gradient(160deg, #fdf7ea 0%, #faefd5 100%); }
.auto-card-yellow .auto-card-top, .auto-card-yellow .auto-card-count { color: #c88a2b; }
.auto-card-yellow .auto-card-top .dot { background: #e6a23c; }
.auto-card-yellow::after { background: #e6a23c; }
.auto-card-red { background: linear-gradient(160deg, #fdeded 0%, #fadfdf 100%); }
.auto-card-red .auto-card-top, .auto-card-red .auto-card-count { color: #d95353; }
.auto-card-red .auto-card-top .dot { background: #f56c6c; }
.auto-card-red::after { background: #f56c6c; }
.auto-input-box {
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 11px 12px 7px;
  margin-bottom: 10px;
}
.auto-input-label {
  font-size: 13px;
  color: #606266;
  margin-bottom: 5px;
  display: flex;
  align-items: center;
  min-height: 20px;
}
.auto-hint {
  font-size: 12px;
  color: #a8abb2;
  line-height: 16px;
  margin-top: 5px;
}
.subject-tip {
  font-size: 12px;
  color: #409eff;
  line-height: 16px;
  margin-top: 2px;
}
.subject-tip i {
  margin-right: 4px;
}
.header-tip {
  font-size: 12px;
  color: #909399;
  line-height: 18px;
  margin-top: 2px;
}
.header-tip i {
  margin-right: 4px;
  color: #409eff;
}
.auto-diff-tag {
  display: inline-block;
  width: 44px;
  text-align: center;
  border-radius: 4px;
  font-size: 12px;
  font-weight: bold;
  padding: 1px 0;
}
.auto-diff-1 { background: #eaf9e6; color: #5daf34; }
.auto-diff-2 { background: #fdf3e3; color: #d98f1f; }
.auto-diff-3 { background: #fdeaea; color: #dd5454; }
.auto-summary {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  background: linear-gradient(90deg, #ecf5ff 0%, #f0edff 100%);
  border: 1px solid #d9ecff;
  color: #4a76d0;
  border-radius: 8px;
  padding: 8px 16px;
  font-size: 13px;
}
.auto-summary b {
  font-size: 15px;
  color: #2f6fe4;
  margin: 0 2px;
}
.auto-summary .s-divider {
  width: 1px;
  height: 14px;
  background: #c3d7f5;
  margin: 0 14px;
}
</style>
