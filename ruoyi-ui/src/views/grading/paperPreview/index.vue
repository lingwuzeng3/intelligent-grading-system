﻿﻿﻿﻿﻿<template>
  <div class="preview-page">
    <div class="preview-topbar">
      <div class="left">
        <el-button icon="el-icon-back" size="small" @click="goBack">返回组卷</el-button>
        <span class="paper-name">{{ paper.paperName || '试卷' }}</span>
      </div>
      <el-radio-group v-model="mode" size="small" @change="handleModeChange">
        <el-radio-button label="paper">试卷</el-radio-button>
        <el-radio-button label="answer">答案卷</el-radio-button>
      </el-radio-group>
      <el-radio-group v-model="selectedPaperSize" size="small" @change="handlePaperSizeChange">
        <el-radio-button label="A3">A3</el-radio-button>
        <el-radio-button label="A4">A4</el-radio-button>
      </el-radio-group>
      <div class="right">
        <span class="page-hint">共 {{ activePageCount }} 页 · {{ paperSize }}<template v-if="usingOriginalPreview"> · 原版式</template></span>
        <template v-if="editMode">
          <el-button size="small" type="success" icon="el-icon-check" :loading="savingLayout" @click="saveLayout">保存排版</el-button>
          <el-button size="small" icon="el-icon-refresh-left" @click="resetLayout">恢复默认</el-button>
          <el-button size="small" @click="cancelEdit">取消</el-button>
        </template>
        <el-button v-else size="small" icon="el-icon-edit" @click="startEdit">编辑</el-button>
        <el-button size="small" icon="el-icon-picture-outline" :loading="capturing" @click="handleCapture">图片预览</el-button>
        <el-button size="small" type="primary" icon="el-icon-printer" @click="handlePrint">打印</el-button>
      </div>
    </div>

    <div class="preview-body" v-loading="loading">
      <div class="paper-scroll">
        <div v-if="editMode || savedHtml" class="print-area" ref="printArea">
          <div v-if="editMode" ref="editArea" class="layout-editing" contenteditable="true" v-html="editHtml" />
          <div v-else v-html="savedHtml" />
        </div>
        <div v-else-if="usingOriginalPreview" class="print-area original-print-area" ref="printArea">
          <div v-for="(group, i) in originalPageGroups" :key="'original-' + i" class="original-sheet" :class="'sheet-' + paperSize.toLowerCase()" :style="originalSheetStyle">
            <div v-for="(src, j) in group" :key="'original-page-' + i + '-' + j" class="original-page">
              <img :src="imageUrl(src)" class="original-image" />
            </div>
          </div>
          <div v-if="originalPages.length === 0 && !loading" class="empty-sheet">原卷页面尚未生成，请检查 Word/WPS 或 LibreOffice 转换组件后重新打开</div>
        </div>
        <div v-else class="print-area" ref="printArea">
          <div v-for="(page, pi) in pages" :key="'page-' + pi" class="paper-sheet" :class="'sheet-' + paperSize.toLowerCase()" :style="pageStyle">
            <div class="paper-inner">
              <div v-if="page.header" class="pblock doc-header sheet-header" v-html="page.header.html" />
              <div class="sheet-cols">
                <div v-for="(col, ci) in page.cols" :key="'c-' + pi + '-' + ci" class="sheet-col">
                  <div v-for="(block, bi) in col" :key="'b-' + pi + '-' + ci + '-' + bi" class="pblock" :class="block.cls" v-html="block.html" />
                </div>
              </div>
            </div>
            <div class="page-foot">{{ footText(pi) }}</div>
          </div>
          <div v-if="pages.length === 0 && !loading" class="empty-sheet">暂无内容，请先到组卷工作台添加题目</div>
        </div>
      </div>
    </div>

    <!-- 测量容器（不可见） -->
    <div class="measure-host" :class="'sheet-' + paperSize.toLowerCase()" :style="pageStyle" ref="measureHost" aria-hidden="true">
      <div v-for="(block, bi) in measureBlocks" :key="'m-' + bi" class="pblock" :class="block.cls" v-html="block.html" />
    </div>
    <div class="measure-wide" :class="'sheet-' + paperSize.toLowerCase()" :style="pageStyle" ref="measureWide" aria-hidden="true">
      <div v-if="measureHeader" class="pblock doc-header" v-html="measureHeader.html" />
    </div>
    <div class="page-probe" :class="'sheet-' + paperSize.toLowerCase()" ref="pageProbe" aria-hidden="true" />

    <!-- 图片预览 -->
    <el-dialog title="试卷图片预览" :visible.sync="shotOpen" width="900px" top="3vh" append-to-body>
      <div class="shot-tip">已按 {{ paperSize }} 版式逐页生成，可直接保存为图片。</div>
      <div class="shot-list">
        <div v-for="(img, i) in shots" :key="'shot-' + i" class="shot-item">
          <div class="shot-head">
            <span>第 {{ i + 1 }} 页</span>
            <a :href="img" :download="fileName + '-' + (i + 1) + (usingOriginalPreview ? '.jpg' : '.png')"><el-button type="text" size="mini" icon="el-icon-download">保存图片</el-button></a>
          </div>
          <img :src="img" class="shot-img" />
        </div>
      </div>
      <div slot="footer">
        <el-button @click="shotOpen = false">关 闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import html2canvas from 'html2canvas'
import { getPaperStructure, getPaperPreviewPages, getPaperCustomLayout, savePaperCustomLayout } from '@/api/grading/paper'
import { resolveAssetUrl } from '@/utils/assetUrl'

export default {
  name: 'PaperPreview',
  data() {
    return {
      paperId: null,
      loading: false,
      mode: 'paper',
      selectedPaperSize: 'A3',
      paper: {},
      layout: {},
      sections: [],
      questions: [],
      blocks: [],
      pages: [],
      originalPages: [],
      capturing: false,
      shots: [],
      shotOpen: false,
      headerPageCount: 0,
      // 自定义排版：{"paper|A3": "<html>", ...}
      customLayouts: {},
      editMode: false,
      editHtml: '',
      forceHtml: false,
      savingLayout: false
    }
  },
  computed: {
    /** 固定的版式配置：优先取科目模板的 layout，未配置时按原有默认版式渲染 */
    layoutCfg() {
      const l = this.layout || {}
      return {
        paperSize: String(l.paperSize || '').toUpperCase(),
        headerStyle: l.headerStyle || 'gaokao',
        showSecret: l.showSecret !== false,
        showExamNo: l.showExamNo !== false,
        fontFamily: l.fontFamily || 'SimSun',
        fontSize: Number(l.fontSize) || 10.5,
        lineHeight: Number(l.lineHeight) || 1.7,
        showScorePerQuestion: l.showScorePerQuestion === true,
        sectionTitleStyle: l.sectionTitleStyle || 'gaokao',
        // 卷头文案（各科模板不同）：考试全称、学科名副标题、注意事项
        headerTitle: l.headerTitle || '',
        subTitle: l.subTitle || '',
        notices: Array.isArray(l.notices) ? l.notices.filter(n => n) : []
      }
    },
    paperSize() {
      return this.selectedPaperSize
    },
    /** 页面级 CSS 变量：把模板版式（字体/字号/行距）注入渲染与测量容器 */
    pageStyle() {
      const c = this.layoutCfg
      return {
        '--paper-font': c.fontFamily,
        '--paper-font-size': c.fontSize + 'pt',
        '--paper-line-height': String(c.lineHeight)
      }
    },
    /** A3 为横向双栏版式：试卷分左右两栏 */
    twoCol() {
      return this.paperSize === 'A3'
    },
    /** 是否使用高考卷的「一、选择题：本次共…」式大题标题 */
    isMath() {
      return this.layoutCfg.sectionTitleStyle === 'gaokao'
    },
    /** 是否在每题末尾显示分值 */
    showQScore() {
      return this.layoutCfg.showScorePerQuestion || !this.isMath
    },
    /** 卷头是否横跨整页（统一模板下卷头固定在左半页，随左栏流动） */
    spanHeader() {
      return false
    },
    measureBlocks() {
      return this.spanHeader ? this.blocks.slice(1) : this.blocks
    },
    measureHeader() {
      return this.spanHeader ? this.blocks[0] : null
    },
    usingOriginalPreview() {
      return this.mode === 'paper' && !!(this.paper && this.paper.paperFile)
        && !this.forceHtml && !this.savedHtml
    },
    layoutKey() {
      return this.mode + '|' + this.paperSize
    },
    /** 当前 试卷/答案卷 + 纸张 下已保存的自定义排版 */
    savedHtml() {
      return this.customLayouts[this.layoutKey] || ''
    },
    activePageCount() {
      return this.usingOriginalPreview ? this.originalPageGroups.length : this.pages.length
    },
    /** A3横向每张左右各放一页原卷，A4每张放一页原卷 */
    originalPageGroups() {
      const groupSize = this.paperSize === 'A3' ? 2 : 1
      const groups = []
      for (let i = 0; i < this.originalPages.length; i += groupSize) {
        groups.push(this.originalPages.slice(i, i + groupSize))
      }
      return groups
    },
    originalSheetStyle() {
      return this.paperSize === 'A3'
        ? { width: '420mm', height: '297mm' }
        : { width: '210mm', height: '297mm' }
    },
    fileName() {
      const name = this.paper.paperName || '试卷'
      const suffix = this.mode === 'answer' ? '答案卷' : '试卷'
      return name + '-' + suffix
    }
  },
  created() {
    this.paperId = this.$route.query.paperId
    if (!this.paperId) {
      this.$modal.msgWarning('缺少试卷参数')
      return
    }
    this.loadStructure()
  },
  watch: {
    // 同一路由切换不同试卷时组件会被复用，需清空上一份试卷的状态再重新加载
    '$route.query.paperId'(val, oldVal) {
      if (!val || val === oldVal) return
      this.paperId = val
      this.mode = 'paper'
      this.paper = {}
      this.layout = {}
      this.sections = []
      this.questions = []
      this.blocks = []
      this.pages = []
      this.originalPages = []
      this.selectedPaperSize = 'A3'
      this.headerPageCount = 0
      this.customLayouts = {}
      this.editMode = false
      this.editHtml = ''
      this.forceHtml = false
      this.shots = []
      this.shotOpen = false
      this.loadStructure()
    }
  },
  methods: {
    loadStructure() {
      this.loading = true
      const reqId = String(this.paperId)
      getPaperStructure(this.paperId).then(res => {
        if (reqId !== String(this.paperId)) return
        const data = res.data || {}
        this.paper = data.paper || {}
        // 版式来自科目固定模板（xd_paper_template.layout_json）
        this.layout = this.parseLayout(data.layout || (data.template && data.template.layoutJson))
        const savedSize = String(this.paper.paperSize || '').toUpperCase()
        const templateSize = this.layoutCfg.paperSize
        this.selectedPaperSize = savedSize === 'A4' || savedSize === 'A3'
          ? savedSize
          : (templateSize === 'A4' ? 'A4' : 'A3')
        this.sections = (data.sections || []).slice().sort((a, b) => (a.orderNum || 0) - (b.orderNum || 0))
        this.questions = data.questions || []
        this.headerPageCount = 0
        this.buildBlocks()
        return this.loadCustomLayout(reqId).then(() => this.loadOriginalPages(reqId))
      }).finally(() => {
        this.loading = false
      })
    },
    loadCustomLayout(reqId) {
      return getPaperCustomLayout(this.paperId).then(res => {
        if (reqId !== String(this.paperId)) return
        let raw = res.data
        if (typeof raw === 'string') {
          try {
            raw = JSON.parse(raw)
          } catch (e) {
            raw = {}
          }
        }
        this.customLayouts = raw && typeof raw === 'object' ? raw : {}
      }).catch(() => {
        this.customLayouts = {}
      })
    },
    loadOriginalPages(reqId) {
      if (!this.paper.paperFile) {
        this.originalPages = []
        return Promise.resolve()
      }
      return getPaperPreviewPages(this.paperId).then(res => {
        if (reqId !== String(this.paperId)) return
        this.originalPages = res.data || []
      }).catch(() => {
        this.originalPages = []
      })
    },
    imageUrl(src) {
      return resolveAssetUrl(src, process.env.VUE_APP_BASE_API)
    },
    /** 版式 JSON 解析：后端可能返回字符串或已解析对象 */
    parseLayout(raw) {
      if (!raw) return {}
      if (typeof raw === 'object') return raw
      try {
        return JSON.parse(raw)
      } catch (e) {
        return {}
      }
    },
    handleModeChange() {
      this.editMode = false
      this.editHtml = ''
      this.forceHtml = false
      this.headerPageCount = 0
      this.buildBlocks()
    },
    handlePaperSizeChange() {
      this.editMode = false
      this.editHtml = ''
      this.forceHtml = false
      this.headerPageCount = 0
      this.shots = []
      this.shotOpen = false
      if (!this.usingOriginalPreview) this.buildBlocks()
    },
    /** 进入全局排版编辑：直接对预览内容（含空行、间距）做可视化修改 */
    startEdit() {
      const begin = () => {
        const el = this.$refs.printArea
        this.editHtml = el ? el.innerHTML : ''
        this.editMode = true
        this.$nextTick(() => {
          const area = this.$refs.editArea
          if (area) area.focus()
        })
      }
      if (this.usingOriginalPreview) {
        // 原卷图片不可编辑，先切换成网页排版
        this.forceHtml = true
        this.$nextTick(() => this.$nextTick(begin))
        return
      }
      begin()
    },
    saveLayout() {
      const area = this.$refs.editArea
      const html = area ? area.innerHTML : this.editHtml
      const layouts = Object.assign({}, this.customLayouts)
      layouts[this.layoutKey] = html
      this.savingLayout = true
      savePaperCustomLayout(this.paperId, layouts).then(() => {
        this.customLayouts = layouts
        this.editMode = false
        this.editHtml = ''
        this.$modal.msgSuccess('排版已保存，打印与图片预览将使用该版式')
      }).finally(() => {
        this.savingLayout = false
      })
    },
    resetLayout() {
      const layouts = Object.assign({}, this.customLayouts)
      delete layouts[this.layoutKey]
      this.savingLayout = true
      savePaperCustomLayout(this.paperId, layouts).then(() => {
        this.customLayouts = layouts
        this.editMode = false
        this.editHtml = ''
        this.forceHtml = false
        this.$modal.msgSuccess('已恢复默认排版')
      }).finally(() => {
        this.savingLayout = false
      })
    },
    cancelEdit() {
      this.editMode = false
      this.editHtml = ''
    },
    // 页脚页码
    footText(index) {
      return (index + 1) + ' / ' + this.pages.length
    },
    goBack() {
      this.$router.push({ path: '/paper/paperAutoCompose', query: { paperId: this.paperId } })
    },
    // ---------- 结构整理 ----------
    groupQuestions() {
      const tops = this.questions.filter(q => !q.parentId)
      const childrenMap = {}
      this.questions.filter(q => q.parentId).forEach(q => {
        if (!childrenMap[q.parentId]) childrenMap[q.parentId] = []
        childrenMap[q.parentId].push(q)
      })
      tops.forEach(q => { q.children = childrenMap[q.questionId] || [] })
      const groups = this.sections.map((s, i) => ({
        sectionId: s.sectionId,
        sectionName: s.sectionName || ('第' + (i + 1) + '大题'),
        sectionDesc: s.sectionDesc || '',
        paperTitle: s.paperTitle || '',
        questions: []
      }))
      const ungrouped = { sectionId: null, sectionName: '试题', questions: [] }
      tops.forEach(q => {
        const g = groups.find(x => x.sectionId === q.sectionId)
        ;(g || ungrouped).questions.push(q)
      })
      if (ungrouped.questions.length) groups.push(ungrouped)
      // 空大题（没有题目）不参与排版
      return groups.filter(g => g.questions.length > 0)
    },
    // ---------- 生成渲染块 ----------
    buildBlocks() {
      const groups = this.groupQuestions()
      const blocks = []
      blocks.push({ cls: 'doc-header', html: this.headerHtml() })
      const showAnswer = this.mode === 'answer'

      groups.forEach((g, gi) => {
        blocks.push({ cls: 'sec-title', html: this.sectionTitleHtml(g, gi) })
        g.questions.forEach(q => {
          if (q.children && q.children.length) {
            // 阅读理解等复合题：整块过高会挤爆分栏（左栏大片留白），
            // 拆成「文章按段落流动 + 各小题独立成块」，可自然跨栏跨页
            if (q.questionNo) {
              blocks.push({ cls: 'q-block', html: '<div class="q"><div class="q-head"><span class="q-no">' + this.esc(q.questionNo) + '.</span></div></div>' })
            }
            this.splitParas(q.content).forEach(p => {
              blocks.push({ cls: 'q-block', html: '<div class="q q-part">' + p + '</div>' })
            })
            if (q.imageUrl) {
              blocks.push({ cls: 'q-block', html: '<div class="q q-part"><div class="q-img"><img src="' + q.imageUrl + '" /></div></div>' })
            }
            q.children.forEach(c => {
              blocks.push(this.childBlock(q, c, showAnswer))
            })
          } else {
            blocks.push(this.questionBlock(q, showAnswer))
          }
        })
      })

      this.blocks = blocks
      this.$nextTick(() => this.paginate())
    },
    // 大题标题：模板给了真题原文就照抄，否则按高考样式合成一段说明句
    sectionTitleHtml(g, idx) {
      const no = this.roman(idx + 1) + '、'
      if (g.paperTitle) {
        return '<div class="sec-line">' + no + this.esc(g.paperTitle) + '</div>'
      }
      const count = g.questions.length
      const score = this.groupScore(g)
      if (!this.isMath || this.isCustomSection(g.sectionName)) {
        const sub = '（共 ' + count + ' 题' + (score > 0 ? '，共 ' + this.fmt(score) + ' 分' : '') + '）'
        return '<div class="sec-line">' + no + this.esc(g.sectionName) + '<span class="sec-sub">' + sub + '</span></div>'
      }
      const name = this.mathSectionName(g)
      const scores = g.questions.map(q => Number(q.score) || 0)
      const sameScore = scores.length > 0 && scores.every(s => s === scores[0])
      let scoreText = ''
      if (count > 0 && score > 0) {
        scoreText = sameScore
          ? '本题共 ' + count + ' 小题，每小题 ' + this.fmt(scores[0]) + ' 分，共 ' + this.fmt(score) + ' 分。'
          : '本题共 ' + count + ' 小题，共 ' + this.fmt(score) + ' 分。'
      }
      return '<div class="sec-line math-sec">' + no + this.esc(name) + '：' + scoreText + this.sectionDesc(g) + '</div>'
    },
    // 题库按大题分类后，非“题型名”的大题（如阅读Ⅰ、写作、非选择题）用常规标题
    isCustomSection(name) {
      return ['选择题', '单选题', '单项选择题', '多选题', '多项选择题', '填空题', '简答题', '解答题'].indexOf(name) < 0
    },
    // 卷面大题名：库中已写明卷面名（单选题/单项选择题/多项选择题）时直接沿用，其余按题型推断
    mathSectionName(g) {
      if (['单选题', '单项选择题', '多项选择题'].indexOf(g.sectionName) >= 0) {
        return g.sectionName
      }
      const types = this.sectionTypes(g)
      if (types.length === 1 && types[0] === '1') return '选择题'
      if (types.length === 1 && types[0] === '2') return '多项选择题'
      if (types.length === 1 && types[0] === '3') return '填空题'
      if (types.length === 1 && types[0] === '4') return '解答题'
      return g.sectionName
    },
    sectionTypes(g) {
      const set = {}
      g.questions.forEach(q => { set[String(q.questionType)] = true })
      return Object.keys(set).sort()
    },
    // 数学卷各大题的答题说明
    sectionDesc(g) {
      // 模板中配置了大题指导语时优先使用（各科模板的卷面说明不同）
      if (g.sectionDesc) return this.esc(g.sectionDesc)
      const types = this.sectionTypes(g)
      const allOf = t => types.length === 1 && types[0] === t
      if (allOf('1')) {
        return '在每小题给出的四个选项中，只有一项是符合题目要求的。'
      }
      if (allOf('2')) {
        const score = g.questions.length ? this.fmt(g.questions[0].score) : '0'
        return '在每小题给出的四个选项中，有多项符合题目要求。全部选对的得 ' + score +
          ' 分，部分选对的得部分分，有选错的得 0 分。'
      }
      if (allOf('4')) {
        return '解答应写出文字说明、证明过程或演算步骤。'
      }
      return ''
    },
    headerHtml() {
      // 卷头统一由科目模板驱动：考试名称、学科、注意事项按模板下发，避免所有科目千篇一律
      const baseTitle = this.paper.paperTitle || this.paper.paperName || '试卷'
      return this.mathHeaderHtml(baseTitle)
    },
    // 统一卷头：准考证号/姓名 + 绝密启用前 + 考试名称 + 学科大字 + 试卷信息 + 注意事项
    mathHeaderHtml(baseTitle) {
      const isAnswer = this.mode === 'answer'
      const cfg = this.layoutCfg
      let html = '<div class="doc-wrap math-head">'
      if (cfg.showExamNo) {
        html += '<div class="math-exam-no">准考证号：<span class="math-blank"></span>　姓名：<span class="math-blank"></span></div>'
        html += '<div class="math-exam-no-tip">（在此卷上答题无效）</div>'
      }
      if (cfg.showSecret) {
        html += '<div class="math-secret">绝密★本科目考试启用前</div>'
      }
      // 试卷自带卷头标题优先（学校自命题考试），未填写时用模板的考试全称
      const customTitle = (this.paper.paperTitle || '').trim()
      const title = customTitle || cfg.headerTitle || this.paper.paperName || '试卷'
      // 标题里已经带了科目就不再重复打印学科大字
      const course = (cfg.subTitle || this.paper.courseName || '').trim()
      const titlePlain = title.replace(/\s+/g, '')
      const subTitle = course && titlePlain.indexOf(course.replace(/\s+/g, '')) < 0 ? course : ''
      html += '<div class="math-exam-title">' + this.esc(title) + '</div>'
      if (subTitle) {
        html += '<div class="math-subject">' + this.esc(subTitle) + '</div>'
      }
      if (isAnswer) {
        html += '<div class="doc-badge">参考答案</div>'
      }
      html += '<div class="math-paper-meta">' + this.mathPaperMeta() + '</div>'
      html += '<div class="math-notice"><div class="math-notice-title">注意事项：</div>'
      if (this.paper.instructions) {
        // 试卷上单独填写的考生须知优先
        html += '<div class="math-notice-text">' + this.esc(this.paper.instructions).replace(/\n/g, '<br/>') + '</div>'
      } else if (cfg.notices && cfg.notices.length) {
        html += this.noticeListHtml(cfg.notices)
      } else {
        html += this.mathNoticeDefault()
      }
      html += '</div>'
      html += '</div>'
      return html
    },
    // 试卷信息行：本试卷共 X 页，Y 小题，满分 Z 分，考试用时 W 分钟。
    mathPaperMeta() {
      const tops = this.questions.filter(q => !q.parentId)
      const total = tops.reduce((sum, q) => sum + (Number(q.score) || 0), 0) || this.paper.totalScore
      const parts = []
      if (this.headerPageCount) parts.push('本试卷共 ' + this.headerPageCount + ' 页')
      parts.push((tops.length || this.paper.questionCount || 0) + ' 小题')
      parts.push('满分 ' + this.fmt(total) + ' 分')
      if (this.paper.examDuration) parts.push('考试用时 ' + this.paper.examDuration + ' 分钟')
      return parts.join('，') + '。'
    },
    // 模板下发的注意事项（①②③…）
    noticeListHtml(list) {
      const marks = ['①', '②', '③', '④', '⑤', '⑥', '⑦', '⑧']
      return list.map((text, i) =>
        '<div class="math-notice-item">' + (marks[i] || (i + 1) + '.') + this.esc(text) + '</div>'
      ).join('')
    },
    mathNoticeDefault() {
      return '<div class="math-notice-item">①答卷前，考生务必将自己的准考证号、姓名填写在答题卡上。</div>' +
        '<div class="math-notice-item">②回答选择题时，选出每小题答案后，用 2B 铅笔把答题卡上对应题目的答案标号涂黑。' +
        '如需要改动，用橡皮擦干净后，再选涂其他答案标号。回答非选择题时，用 0.5 毫米黑色签字笔将答案写在答题卡上。写在本试卷上无效。</div>' +
        '<div class="math-notice-item">③考试结束后，考生须将本试卷和答题卡一并交回。</div>'
    },
    questionBlock(q, showAnswer) {
      let html = '<div class="q">'
      html += '<div class="q-head"><span class="q-no">' + this.esc(q.questionNo || '') + '.</span>' +
        '<span class="q-content">' + (q.content || '') + '</span>' +
        (this.showQScore ? '<span class="q-score">（' + this.fmt(q.score) + ' 分）</span>' : '') + '</div>'
      if (q.imageUrl) {
        html += '<div class="q-img"><img src="' + q.imageUrl + '" /></div>'
      }
      if (q.questionType === '1' || q.questionType === '2') {
        html += this.optionsHtml(q, showAnswer)
      }
      if (q.children && q.children.length) {
        q.children.forEach(c => {
          html += '<div class="q-child"><span class="q-child-no">' + this.esc(c.questionNo || '') + '</span>' +
            '<span class="q-child-content">' + (c.content || '') + '</span></div>'
          if (c.imageUrl) html += '<div class="q-img q-img-child"><img src="' + c.imageUrl + '" /></div>'
          if (!showAnswer) html += this.blankLines(c)
        })
      }
      if (showAnswer) {
        html += this.answerHtml(q)
        if (q.children && q.children.length) {
          q.children.forEach(c => { html += this.answerHtml(c, true) })
        }
      } else if (!q.children || !q.children.length) {
        html += this.blankLines(q)
      }
      html += '</div>'
      return { cls: 'q-block', html }
    },
    /** 把富文本按 <br/> 拆为段落数组（长文章按段落跨栏流动，避免整块过高） */
    splitParas(html) {
      const s = String(html || '')
      const parts = s.split(/<br\s*\/?>/i).map(x => x.trim()).filter(x => x)
      return parts.length ? parts : [s]
    },
    /** 复合题的小题块：独立成块，可跨栏、跨页流动 */
    childBlock(parent, c, showAnswer) {
      let html = '<div class="q q-child-flow">'
      html += '<div class="q-head"><span class="q-no">' + this.esc(c.questionNo || '') + '.</span>' +
        '<span class="q-content">' + (c.content || '') + '</span>' +
        (this.showQScore ? '<span class="q-score">（' + this.fmt(c.score) + ' 分）</span>' : '') + '</div>'
      if (c.imageUrl) {
        html += '<div class="q-img"><img src="' + c.imageUrl + '" /></div>'
      }
      if (c.questionType === '1' || c.questionType === '2') {
        html += this.optionsHtml(c, showAnswer)
      }
      if (showAnswer) {
        html += this.answerHtml(c, true)
      } else {
        html += this.blankLines(c)
      }
      html += '</div>'
      return { cls: 'q-block', html }
    },
    optionsHtml(q, showAnswer) {
      const opts = q.options || []
      if (!opts.length) return ''
      const cls = opts.length >= 4 ? 'opts opts-2col' : 'opts'
      let html = '<div class="' + cls + '">'
      opts.forEach(o => {
        const correct = showAnswer && o.isCorrect === '1'
        html += '<div class="opt' + (correct ? ' opt-correct' : '') + '">' +
          '<span class="opt-key">' + this.esc(o.optionKey || '') + '.</span>' +
          '<span class="opt-text">' + (o.optionText || '') + '</span>'
        if (o.optionImage) html += '<img class="opt-img" src="' + o.optionImage + '" />'
        if (correct) html += '<span class="opt-mark">√</span>'
        html += '</div>'
      })
      html += '</div>'
      return html
    },
    blankLines(q) {
      // 题干里已有填空横线时，不再在题下留答题横线
      if (this.hasInlineBlank(q.content)) return ''
      // 填空题答案直接填在题干横线上，默认不在题下留空白
      if (q.questionType === '3') return ''
      let lines = Number(q.answerSpace) || 0
      if (!lines) {
        // 未逐题设置留白时，按模板的默认留白行数渲染
        const def = Number(this.layoutCfg.answerSpaceDefault) || 0
        if (q.questionType === '4') lines = def > 0 ? def : 6
      }
      let html = ''
      for (let i = 0; i < lines; i++) html += '<div class="ans-line"></div>'
      return html ? '<div class="ans-space">' + html + '</div>' : ''
    },
    hasInlineBlank(content) {
      const text = String(content || '')
      return /_{2,}|＿{2,}|<u>[^<]*<\/u>/i.test(text)
    },
    answerHtml(q, isChild) {
      let ans = ''
      if (q.questionType === '1' || q.questionType === '2') {
        const keys = (q.options || []).filter(o => o.isCorrect === '1').map(o => o.optionKey).join('、')
        ans = keys || q.answer || ''
      } else {
        ans = q.answer || ''
      }
      const label = isChild ? this.esc(q.questionNo || '') + ' 答案：' : '答案：'
      return '<div class="ans-answer"><span class="ans-label">' + label + '</span>' + (ans || '<span class="ans-empty">（略）</span>') + '</div>'
    },
    // ---------- 分页 ----------
    paginate() {
      const host = this.$refs.measureHost
      const probe = this.$refs.pageProbe
      if (!host || !probe) return
      const run = () => {
        const maxH = probe.clientHeight
        const items = Array.from(host.children)
        const wide = this.$refs.measureWide
        const twoCol = this.twoCol
        const spanHeader = this.spanHeader
        const headerBlock = spanHeader ? this.blocks[0] : null
        const flowBlocks = spanHeader ? this.blocks.slice(1) : this.blocks
        // 卷头占据页首整行，首页两栏可用高度需扣除卷头高度
        const headerH = spanHeader && wide && wide.firstElementChild
          ? wide.firstElementChild.offsetHeight + 16
          : 0
        const colCount = twoCol ? 2 : 1
        const pages = []
        let pageIdx = 0
        let colIdx = 0
        let used = 0
        let page = this.newPage(twoCol, headerBlock)
        const cap = () => (pageIdx === 0 ? Math.max(maxH - headerH, 60) : maxH)
        items.forEach((el, i) => {
          // 答题框等块级元素带有上下外边距，测量时需一并计入，否则会溢出栏底
          const cs = window.getComputedStyle(el)
          const h = el.offsetHeight + (parseFloat(cs.marginTop) || 0) + (parseFloat(cs.marginBottom) || 0)
          const gap = 6
          const first = pageIdx === 0 && colIdx === 0 && page.cols[0].length === 0
          if (!first && used + h + gap > cap()) {
            if (colIdx < colCount - 1) {
              colIdx++
              used = 0
            } else {
              pages.push(page)
              pageIdx++
              colIdx = 0
              used = 0
              page = this.newPage(twoCol, null)
            }
          }
          page.cols[colIdx].push(flowBlocks[i])
          used += h + gap
        })
        pages.push(page)
        this.pages = pages
        // 卷头需显示「本试卷共 X 页」，页数变化后重排一次
        if (this.isMath && this.twoCol && this.headerPageCount !== pages.length && !this.pageSyncBusy) {
          this.pageSyncBusy = true
          this.headerPageCount = pages.length
          this.$nextTick(() => {
            this.pageSyncBusy = false
            this.buildBlocks()
          })
        }
      }
      const imgs = Array.from(host.querySelectorAll('img'))
      const pending = imgs.filter(img => !img.complete)
      if (pending.length) {
        let done = 0
        let fired = false
        const finish = () => {
          done++
          if (done >= pending.length && !fired) {
            fired = true
            run()
          }
        }
        pending.forEach(img => { img.addEventListener('load', finish); img.addEventListener('error', finish) })
      } else {
        run()
      }
    },
    newPage(twoCol, header) {
      return {
        header: header || null,
        cols: twoCol ? [[], []] : [[]]
      }
    },
    // ---------- 打印 ----------
    handlePrint() {
      const area = this.$refs.printArea
      if (this.editMode) {
        this.$modal.msgWarning('请先保存或取消排版编辑')
        return
      }
      if (!area || this.activePageCount === 0) {
        this.$modal.msgWarning('暂无可打印内容')
        return
      }
      const original = this.usingOriginalPreview
      const sheets = Array.from(area.querySelectorAll('.paper-sheet, .original-sheet')).map(el => el.outerHTML).join('')
      const styles = Array.from(document.querySelectorAll('style, link[rel="stylesheet"]')).map(n => n.outerHTML).join('')
      const size = this.paperSize
      const dim = size === 'A4'
        ? { w: '210mm', h: '297mm', page: 'A4' }
        : { w: '420mm', h: '297mm', page: 'A3 landscape' }
      const sheetClass = original ? '.original-sheet' : '.paper-sheet'
      let extra = '@page{size:' + dim.page + ';margin:0}body{margin:0;background:#fff}' +
        sheetClass + '{width:' + dim.w + ';height:' + dim.h + ';margin:0!important;box-shadow:none!important;border:none!important;page-break-after:always}' +
        sheetClass + ':last-child{page-break-after:auto}.page-foot{display:none!important}'
      if (original) {
        extra += '.original-sheet{display:flex!important}.original-page{width:50%;height:100%;display:flex;align-items:center;justify-content:center}' +
          '.original-sheet.sheet-a4 .original-page{width:100%}.original-image{display:block;width:100%;height:100%;object-fit:contain}'
      }
      const w = window.open('', '_blank')
      if (!w) {
        this.$modal.msgError('浏览器拦截了新窗口，请允许弹窗后重试')
        return
      }
      w.document.write('<!DOCTYPE html><html><head><meta charset="utf-8"><title>' + this.fileName + '</title>' +
        styles + '<style>' + extra + '</style></head><body>' + sheets + '</body></html>')
      w.document.close()
      const imgs = Array.from(w.document.images)
      let fired = false
      const doPrint = () => {
        if (fired) return
        fired = true
        w.focus()
        w.print()
      }
      if (!imgs.length) {
        setTimeout(doPrint, 300)
        return
      }
      let loaded = 0
      imgs.forEach(img => {
        if (img.complete) {
          loaded++
        } else {
          img.addEventListener('load', () => { if (++loaded >= imgs.length) doPrint() })
          img.addEventListener('error', () => { if (++loaded >= imgs.length) doPrint() })
        }
      })
      if (loaded >= imgs.length) setTimeout(doPrint, 300)
    },
    // ---------- 图片预览 ----------
    handleCapture() {
      const area = this.$refs.printArea
      if (this.editMode) {
        this.$modal.msgWarning('请先保存或取消排版编辑')
        return
      }
      if (!area || this.activePageCount === 0) {
        this.$modal.msgWarning('暂无可预览内容')
        return
      }
      this.capturing = true
      if (this.usingOriginalPreview) {
        // A4直接复用原卷高清页图；A3把相邻两页合成一张横向双页图
        const task = this.paperSize === 'A4'
          ? Promise.resolve(this.originalPages.map(src => this.imageUrl(src)))
          : this.composeA3Images()
        task.then(shots => {
          this.shots = shots
          this.shotOpen = true
        }).catch(() => {
          this.$modal.msgError('原卷图片生成失败，请使用「打印」导出')
        }).finally(() => {
          this.capturing = false
        })
        return
      }
      const sheets = Array.from(area.querySelectorAll('.paper-sheet, .original-sheet'))
      Promise.all(sheets.map(el => html2canvas(el, {
        scale: 2,
        useCORS: true,
        backgroundColor: '#ffffff',
        logging: false
      }))).then(canvases => {
        this.shots = canvases.map(c => c.toDataURL('image/png'))
        this.shotOpen = true
      }).catch(() => {
        this.$modal.msgError('图片生成失败，请使用「打印」导出')
      }).finally(() => {
        this.capturing = false
      })
    },
    /** 用Canvas拼接A3双页，避免html2canvas对整张A3重新排版截图 */
    composeA3Images() {
      const loaders = this.originalPages.map(src => new Promise((resolve, reject) => {
        const img = new Image()
        img.onload = () => resolve(img)
        img.onerror = reject
        img.src = this.imageUrl(src)
      }))
      return Promise.all(loaders).then(images => {
        const canvas = document.createElement('canvas')
        canvas.width = Math.round(420 / 25.4 * 110)
        canvas.height = Math.round(297 / 25.4 * 110)
        const ctx = canvas.getContext('2d')
        const slotWidth = canvas.width / 2
        const shots = []
        for (let i = 0; i < images.length; i += 2) {
          ctx.fillStyle = '#ffffff'
          ctx.fillRect(0, 0, canvas.width, canvas.height)
          images.slice(i, i + 2).forEach((img, side) => {
            const scale = Math.min(slotWidth / img.naturalWidth, canvas.height / img.naturalHeight)
            const width = img.naturalWidth * scale
            const height = img.naturalHeight * scale
            const x = side * slotWidth + (slotWidth - width) / 2
            const y = (canvas.height - height) / 2
            ctx.drawImage(img, x, y, width, height)
          })
          shots.push(canvas.toDataURL('image/jpeg', 0.95))
        }
        return shots
      })
    },
    // ---------- 工具 ----------
    groupScore(g) {
      let sum = 0
      g.questions.forEach(q => { sum += Number(q.score) || 0 })
      return Math.round(sum * 10) / 10
    },
    fmt(v) {
      if (v === null || v === undefined || v === '') return '0'
      const n = Number(v)
      return Math.round(n * 10) / 10
    },
    roman(n) {
      const map = ['', '一', '二', '三', '四', '五', '六', '七', '八', '九', '十', '十一', '十二']
      return map[n] || String(n)
    },
    esc(s) {
      if (s === null || s === undefined) return ''
      return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    }
  }
}
</script>

<style scoped>
.preview-page {
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
  background: #eceff4;
  padding: 8px;
  box-sizing: border-box;
}
.preview-topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  background: #fff;
  border-radius: 8px;
  padding: 8px 12px;
  margin-bottom: 8px;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.06);
}
.preview-topbar .left,
.preview-topbar .right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.paper-name {
  font-size: 15px;
  font-weight: bold;
  color: #303133;
  max-width: 300px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.page-hint {
  font-size: 12px;
  color: #909399;
  white-space: nowrap;
}
.preview-body {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}
.paper-scroll {
  height: 100%;
  overflow: auto;
  padding: 6px 0 30px;
}
.print-area {
  width: max-content;
  margin: 0 auto;
}
.paper-sheet,
.original-sheet {
  background: #fff;
  box-shadow: 0 4px 18px rgba(0, 0, 0, 0.16);
  margin-bottom: 16px;
  position: relative;
  overflow: hidden;
}
.original-sheet {
  display: flex;
}
.original-page {
  width: 50%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.original-sheet.sheet-a4 .original-page {
  width: 100%;
}
.original-image {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
}
.paper-sheet.sheet-a3 {
  width: 420mm;
  height: 297mm;
}
.paper-sheet.sheet-a4 {
  width: 210mm;
  height: 297mm;
}
.paper-inner {
  width: 100%;
  height: 100%;
  padding: 18mm 20mm 20mm;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  font-family: var(--paper-font, "SimSun", "Songti SC", "Microsoft YaHei", serif);
  font-size: var(--paper-font-size, 10.5pt);
  line-height: var(--paper-line-height, 1.7);
  color: #000;
  overflow: hidden;
}
.paper-sheet.sheet-a3 .paper-inner {
  padding: 14mm 15mm 12mm;
}
.sheet-cols {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 10mm;
}
.sheet-col {
  flex: 1 1 0;
  min-width: 0;
  overflow: hidden;
}
.sheet-header {
  margin-bottom: 4mm;
}
.paper-sheet.sheet-a3 .page-foot {
  right: 15mm;
  bottom: 4mm;
}
.page-foot {
  position: absolute;
  bottom: 6mm;
  right: 20mm;
  font-size: 11px;
  color: #999;
  font-family: Arial, sans-serif;
}
.empty-sheet {
  background: #fff;
  border-radius: 8px;
  padding: 60px 40px;
  color: #909399;
  font-size: 14px;
}
.measure-host,
.measure-wide {
  position: absolute;
  left: -9999px;
  top: 0;
  font-size: var(--paper-font-size, 10.5pt);
  line-height: var(--paper-line-height, 1.7);
  visibility: hidden;
  pointer-events: none;
  font-family: var(--paper-font, "SimSun", "Songti SC", "Microsoft YaHei", serif);
}
.measure-host {
  width: 170mm;
}
.measure-host.sheet-a3 {
  width: 190mm;
}
.measure-host.sheet-a4 {
  width: 170mm;
}
.measure-wide {
  width: 170mm;
}
.measure-wide.sheet-a3 {
  width: 390mm;
}
.measure-wide.sheet-a4 {
  width: 170mm;
}
.page-probe {
  position: absolute;
  left: -9999px;
  top: 0;
  width: 1px;
  height: 259mm;
}
.page-probe.sheet-a3 {
  height: 271mm;
}
.page-probe.sheet-a4 {
  height: 259mm;
}
.shot-tip {
  font-size: 12px;
  color: #909399;
  margin-bottom: 10px;
}
.shot-list {
  max-height: 70vh;
  overflow-y: auto;
}
.shot-item {
  margin-bottom: 14px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  overflow: hidden;
}
.shot-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4px 10px;
  background: #f7f9fc;
  font-size: 12px;
  color: #606266;
}
.shot-img {
  display: block;
  width: 100%;
}
</style>

<style>
/* 试卷内容样式（需作用于 v-html 生成内容，故不加 scoped） */
.pblock {
  margin-bottom: 6px;
}
.doc-wrap {
  text-align: center;
  padding-bottom: 6px;
  border-bottom: 2px solid #000;
  margin-bottom: 4px;
}
.doc-school {
  font-size: 14px;
  letter-spacing: 4px;
  margin-bottom: 4px;
}
.doc-title {
  font-size: 22px;
  font-weight: bold;
  letter-spacing: 2px;
  margin: 4px 0 6px;
}
.doc-badge {
  display: inline-block;
  font-size: 12px;
  color: #c0392b;
  border: 1px solid #c0392b;
  border-radius: 3px;
  padding: 0 8px;
  margin-bottom: 4px;
}
.doc-meta {
  font-size: 12px;
  color: #333;
  margin-bottom: 4px;
}
.doc-meta span {
  margin: 0 10px;
}
.doc-info {
  font-size: 13px;
  text-align: left;
  margin: 4px 0 2px;
}
.doc-notice {
  font-size: 12px;
  text-align: left;
  color: #333;
  border: 1px dashed #999;
  padding: 4px 8px;
  margin-top: 4px;
  line-height: 18px;
}
/* 数学卷卷头（高考样式） */
.math-head {
  border-bottom: none;
  padding-bottom: 2px;
}
.math-secret {
  text-align: left;
  font-size: 13px;
  font-weight: bold;
  letter-spacing: 2px;
  margin-bottom: 8px;
}
.math-exam-no {
  text-align: center;
  font-size: 13px;
  margin-bottom: 1px;
}
.math-blank {
  display: inline-block;
  min-width: 88px;
  border-bottom: 1px solid #000;
  height: 14px;
  vertical-align: bottom;
}
.math-exam-no-tip {
  text-align: center;
  font-size: 12px;
  margin-bottom: 8px;
}
.math-paper-meta {
  text-align: left;
  font-size: 13px;
  margin: 2px 0 6px;
}
.math-exam-title {
  font-size: 18px;
  font-weight: bold;
  letter-spacing: 1px;
  margin-bottom: 2px;
}
.math-subject {
  font-size: 30px;
  font-weight: bold;
  letter-spacing: 14px;
  text-indent: 14px;
  margin: 0 0 10px;
}
.math-notice {
  text-align: left;
  font-size: 12.5px;
  line-height: 1.9;
  margin-top: 6px;
}
.math-notice-title {
  font-weight: bold;
  margin-bottom: 2px;
}
.math-notice-item {
  margin-bottom: 2px;
}
.math-notice-text {
  white-space: pre-wrap;
}
.math-sec {
  line-height: 1.8;
}
.sec-line {
  font-size: 15px;
  font-weight: bold;
  margin: 2px 0;
}
.sec-sub {
  font-size: 12px;
  font-weight: normal;
  color: #333;
}
.q {
  font-size: 14px;
  line-height: 1.7;
}
.q-head {
  display: block;
}
.q-no {
  font-weight: bold;
  margin-right: 2px;
}
.q-content {
  word-break: break-word;
}
/* 阅读材料按段落流动 + 小题独立成块（修复分栏大片留白） */
.q-part {
  margin: 0 0 4px;
}
.q-child-flow {
  margin-left: 16px;
}
.q-content p {
  display: inline;
  margin: 0;
}
.q-score {
  font-size: 12px;
  color: #333;
}
.q-img {
  margin: 4px 0;
  text-align: center;
}
.q-img img {
  max-width: 100%;
  max-height: 60mm;
}
.q-img-child {
  text-align: left;
  margin-left: 20px;
}
.q-child {
  margin: 2px 0 2px 18px;
  font-size: 14px;
}
.q-child-no {
  font-weight: bold;
  margin-right: 4px;
}
.opts {
  margin: 2px 0 2px 2px;
}
.opts-2col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  column-gap: 10mm;
}
.opt {
  font-size: 14px;
  line-height: 1.6;
  padding: 2px 4px;
  border-radius: 3px;
}
.opt-key {
  font-weight: bold;
  margin-right: 4px;
}
.opt-mark {
  color: #c0392b;
  font-weight: bold;
  margin-left: 6px;
}
.opt-correct {
  background: #fdecea;
}
.opt-img {
  display: block;
  max-height: 22mm;
  margin: 2px 0 2px 18px;
}
.ans-line {
  border-bottom: 1px solid transparent;
  height: 11mm;
}
.ans-space {
  margin: 2px 0 2px 2px;
}
.ans-answer {
  font-size: 13px;
  color: #c0392b;
  margin: 4px 0 2px 2px;
  padding: 3px 6px;
  border-left: 3px solid #c0392b;
  background: #fdf3f2;
  line-height: 1.6;
  word-break: break-word;
}
.ans-label {
  font-weight: bold;
}
.ans-empty {
  color: #999;
}
/* 全局排版编辑：直接编辑预览内容，可删除空行/空白并调整间距 */
.layout-editing {
  outline: 2px dashed #409eff;
  outline-offset: 4px;
  min-height: 200px;
  cursor: text;
}
.layout-editing:focus {
  outline-color: #67c23a;
}
.layout-editing .paper-sheet,
.layout-editing .original-sheet {
  box-shadow: 0 0 0 1px #d9ecff;
}
.layout-editing .pblock:hover {
  background: rgba(64, 158, 255, 0.04);
}
</style>
