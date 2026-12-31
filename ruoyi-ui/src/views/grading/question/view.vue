﻿﻿﻿<template>
  <el-drawer title="题目信息详情" :visible.sync="visible" direction="rtl" size="70%" append-to-body :before-close="handleClose" custom-class="detail-drawer">
    <div v-loading="loading" class="drawer-content question-detail">
      <div class="q-section-title">
        <span class="q-section-bar" />基本信息
      </div>
      <div class="q-meta">
        <div class="q-meta-item">
          <span class="q-meta-label">题号</span>
          <span class="q-meta-value">{{ info.questionNo || '-' }}</span>
        </div>
        <div class="q-meta-item">
          <span class="q-meta-label">题目类型</span>
          <span class="q-meta-value">
            <dict-tag v-if="info.questionType" :options="dict.type.question_type" :value="info.questionType" />
            <span v-else class="q-empty">-</span>
          </span>
        </div>
        <div class="q-meta-item">
          <span class="q-meta-label">科目</span>
          <span class="q-meta-value">{{ info.category || '-' }}</span>
        </div>
        <div class="q-meta-item">
          <span class="q-meta-label">题型</span>
          <span class="q-meta-value">{{ info.tag || '-' }}</span>
        </div>
        <div class="q-meta-item">
          <span class="q-meta-label">分值</span>
          <span class="q-meta-value">{{ info.score == null || info.score === '' ? '-' : info.score }}</span>
        </div>
        <div class="q-meta-item">
          <span class="q-meta-label">显示顺序</span>
          <span class="q-meta-value">{{ info.orderNum == null || info.orderNum === '' ? '-' : info.orderNum }}</span>
        </div>
        <div class="q-meta-item">
          <span class="q-meta-label">创建时间</span>
          <span class="q-meta-value">{{ info.createTime || '-' }}</span>
        </div>
        <div class="q-meta-item">
          <span class="q-meta-label">更新时间</span>
          <span class="q-meta-value">{{ info.updateTime || '-' }}</span>
        </div>
      </div>

      <div class="q-section-title q-section-title--stem">
        <span class="q-section-bar" />题干
      </div>
      <div class="q-stem">
        <div v-if="hasContent" class="q-stem-body" v-html="info.content" />
        <div v-else class="q-empty q-stem-empty">暂无题干内容</div>
      </div>

      <div class="q-section-title q-section-title--stem">
        <span class="q-section-bar" />选项
      </div>
      <div class="q-panel">
        <div v-if="options.length" class="q-option-list">
          <div v-for="o in options" :key="o.optionId" class="q-option-item">
            <span class="q-option-key">{{ o.optionKey }}.</span>
            <span class="q-option-text" v-html="o.optionText" />
            <span v-if="isCorrectOption(o)" class="q-option-correct">正确答案</span>
          </div>
        </div>
        <div v-else class="q-empty">暂无选项</div>
      </div>

      <div class="q-section-title q-section-title--stem">
        <span class="q-section-bar" />答案
      </div>
      <div class="q-panel">
        <div v-if="hasAnswer" class="q-answer">{{ info.answer }}</div>
        <div v-else class="q-empty">暂无答案</div>
      </div>
    </div>
  </el-drawer>
</template>

<script>
import { getQuestion } from '@/api/grading/question'

export default {
  name: 'XdQuestionViewDrawer',
  dicts: ['question_type'],
  data() {
    return {
      visible: false,
      loading: false,
      info: {}
    }
  },
  computed: {
    /** 题干可能带 <br/> 富文本，去掉标签后判断是否真的有内容 */
    hasContent() {
      const text = String(this.info.content || '').replace(/<[^>]+>/g, '').trim()
      return text.length > 0
    },
    /** 题干下方的选项列表 */
    options() {
      return Array.isArray(this.info.options) ? this.info.options : []
    },
    hasAnswer() {
      return String(this.info.answer == null ? '' : this.info.answer).trim().length > 0
    }
  },
  methods: {
    /** 客观题按选项字母兜底判断，兼容早期未打正确标记的数据 */
    isCorrectOption(o) {
      if (!o) return false
      if (String(o.isCorrect) === '1') return true
      const type = this.info.questionType
      if (type !== '1' && type !== '2') return false
      const answer = String(this.info.answer || '').toUpperCase()
      return answer.includes(String(o.optionKey || '').toUpperCase())
    },
    open(questionId) {
      this.visible = true
      this.loading = true
      getQuestion(questionId).then(res => {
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
.question-detail {
  padding-bottom: 28px;
}

/* 小标题 */
.q-section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 6px 0 14px;
  font-size: 14px;
  font-weight: 600;
  color: #1f2d3d;
}
.q-section-title--stem {
  margin-top: 22px;
}
.q-section-bar {
  width: 3px;
  height: 14px;
  border-radius: 2px;
  background: #3a86e0;
}

/* 字段网格：一行三个自适应，长内容自动换行，不再挤压 */
.q-meta {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(210px, 1fr));
  gap: 10px 12px;
  padding: 14px 16px;
  background: #f7fafd;
  border: 1px solid #e8eef6;
  border-radius: 8px;
}
.q-meta-item {
  display: flex;
  align-items: baseline;
  gap: 8px;
  min-width: 0;
  font-size: 13px;
  line-height: 1.8;
}
.q-meta-label {
  flex-shrink: 0;
  color: #8a94a6;
}
.q-meta-value {
  flex: 1;
  min-width: 0;
  color: #1f2d3d;
  font-weight: 500;
  word-break: break-all;
}
.q-empty {
  color: #b6bfcc;
  font-weight: 400;
}

/* 题干：整宽、可滚动，富文本正常换行 */
.q-stem {
  padding: 16px 18px;
  background: #fff;
  border: 1px solid #e8eef6;
  border-radius: 8px;
  max-height: 52vh;
  overflow-y: auto;
}
.q-stem-body {
  font-size: 14px;
  line-height: 1.95;
  color: #334155;
  word-break: break-word;
}
.q-stem-body ::v-deep p {
  margin: 0 0 10px;
}
.q-stem-body ::v-deep img {
  max-width: 100%;
  height: auto;
}
.q-stem-empty {
  font-size: 13px;
}

/* 选项 / 答案面板 */
.q-panel {
  padding: 14px 18px;
  background: #fff;
  border: 1px solid #e8eef6;
  border-radius: 8px;
  font-size: 14px;
  line-height: 1.9;
  color: #334155;
  word-break: break-word;
}
.q-option-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.q-option-item {
  display: flex;
  align-items: baseline;
  gap: 6px;
}
.q-option-key {
  flex-shrink: 0;
  font-weight: 600;
  color: #1f2d3d;
}
.q-option-text {
  flex: 1;
  min-width: 0;
}
.q-option-text ::v-deep img {
  max-width: 100%;
  height: auto;
}
.q-option-correct {
  flex-shrink: 0;
  padding: 0 6px;
  border-radius: 4px;
  background: #e8f7ee;
  color: #18a058;
  font-size: 12px;
  line-height: 20px;
}
.q-answer {
  white-space: pre-wrap;
}
</style>
