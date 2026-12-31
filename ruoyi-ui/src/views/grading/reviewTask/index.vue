<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="阅卷题组" prop="groupId">
        <el-select v-model="queryParams.groupId" placeholder="请选择题组" filterable clearable>
          <el-option
            v-for="item in groupOptions"
            :key="item.groupId"
            :label="groupLabel(item)"
            :value="item.groupId"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="任务状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="仲裁任务" prop="isArbiter">
        <el-select v-model="queryParams.isArbiter" placeholder="全部" clearable>
          <el-option label="普通评阅" value="0" />
          <el-option label="仲裁任务" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="!currentTask || currentTask.status !== '0'"
          @click="handleScore(currentTask)"
          v-hasPermi="['grading:reviewTask:submit']"
        >提交评分</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-tag type="warning" size="small" style="margin-top: 6px">
          分差超过允许误差的任务会自动转为仲裁任务
        </el-tag>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table
      v-loading="loading"
      :data="taskList"
      border
      highlight-current-row
      @current-change="handleCurrentChange"
    >
      <el-table-column label="序号" align="center" width="70">
        <template slot-scope="scope">
          {{ (queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="试卷名称" align="center" min-width="100" show-overflow-tooltip>
        <template slot-scope="scope">{{ examCourseName(scope.row.groupId) }}</template>
      </el-table-column>
      <el-table-column label="题号范围" align="center" width="100" show-overflow-tooltip>
        <template slot-scope="scope">{{ groupRange(scope.row.groupId) }}</template>
      </el-table-column>
      <el-table-column label="试卷份数" align="center" width="100">
        <template slot-scope="scope">共 {{ scope.row.total }} 份</template>
      </el-table-column>
      <el-table-column label="轮次" align="center" width="100 ">
        <template slot-scope="scope">
          <span v-if="scope.row.isArbiter === '1'">仲裁</span>
          <span v-else>第 {{ scope.row.reviewRound }} 轮</span>
        </template>
      </el-table-column>
      <el-table-column label="阅卷教师" align="center" prop="teacherName" width="100" show-overflow-tooltip>
        <template slot-scope="scope">{{ scope.row.teacherName || '-' }}</template>
      </el-table-column>
      <el-table-column label="评分" align="center" prop="score" width="100">
        <template slot-scope="scope">{{ formatScore(scope.row.score) }}</template>
      </el-table-column>
      <el-table-column label="分差" align="center" prop="scoreDiff" width="100">
        <template slot-scope="scope">{{ formatScore(scope.row.scoreDiff) }}</template>
      </el-table-column>
      <el-table-column label="状态" align="center" width="100">
        <template slot-scope="scope">
          <el-tag size="mini" :type="statusTagType(scope.row.status)">{{ statusLabel(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="类型" align="center" width="100">
        <template slot-scope="scope">
          <el-tag size="mini" :type="scope.row.isArbiter === '1' ? 'danger' : 'info'">
            {{ scope.row.isArbiter === '1' ? '仲裁' : '评阅' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="更新时间" align="center" prop="updateTime" width="166" />
      <el-table-column label="操作" width="100" align="center" fixed="right">
        <template slot-scope="scope">
          <el-button
            v-if="scope.row.status === '0' && scope.row.isArbiter !== '1'"
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleScore(scope.row)"
            v-hasPermi="['grading:reviewTask:submit']"
          >打分</el-button>
          <el-button
            v-if="scope.row.status === '0' && scope.row.isArbiter === '1'"
            size="mini"
            type="text"
            icon="el-icon-s-claim"
            @click="handleArbitrate(scope.row)"
            v-hasPermi="['grading:reviewTask:arbitrate']"
          >仲裁</el-button>
          <span v-if="scope.row.status !== '0'">-</span>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 打分：整卷评阅工作台 -->
    <el-dialog
      :visible.sync="scoreOpen"
      fullscreen
      custom-class="review-stage-dialog"
      append-to-body
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      :show-close="false"
    >
      <div class="stage">
        <!-- 顶部工具栏 -->
        <div class="stage-top">
          <div class="stage-top__main">
            <el-button class="stage-back" size="mini" icon="el-icon-back" @click="closeStage">返回列表</el-button>
            <span class="stage-divider" />
            <span class="stage-item"><em>科目</em>{{ currentSubjectName }}</span>
            <span class="stage-item"><em>题组</em>{{ groupRange(scoreForm.groupId) }}</span>
            <span class="stage-item"><em>密号</em>{{ scoreForm.anonNo || '-' }}</span>
            <span class="stage-item"><em>满分</em>{{ groupFullScore(scoreForm.groupId) }} 分</span>
          </div>
          <div class="stage-top__tools">
            <el-button size="mini" type="text" icon="el-icon-download" :disabled="!blockImages.length" @click="downloadImage">下载图片</el-button>
            <el-button size="mini" type="text" icon="el-icon-question" @click="showHelp">帮助</el-button>
            <el-button size="mini" type="text" icon="el-icon-warning-outline" :disabled="!scoreForm.sheetId" @click="openAbnormal">异常提交</el-button>
            <el-button size="mini" type="text" icon="el-icon-tickets" :disabled="!blockImages.length" @click="viewerOpen = true">查看整卷</el-button>
            <el-button size="mini" type="text" icon="el-icon-full-screen" @click="toggleStageFullscreen">全屏</el-button>
            <el-popover v-model="settingOpen" placement="bottom-end" width="250" trigger="click">
              <div class="stage-setting">
                <div class="stage-setting__row">
                  <span>提交后自动进入下一份</span>
                  <el-switch v-model="autoNext" />
                </div>
                <p class="stage-setting__tip">快捷键：回车提交，← → 切换试卷</p>
              </div>
              <el-button slot="reference" size="mini" type="text" icon="el-icon-setting">设置</el-button>
            </el-popover>
          </div>
        </div>

        <!-- 批阅统计 -->
        <div class="stage-stats">
          <span class="stage-stats__item">计划量 <b>{{ taskQueue.length }}</b></span>
          <span class="stage-stats__item">已阅 <b>{{ reviewedCount }}</b></span>
          <span class="stage-stats__item">平均分 <b>{{ avgScoreText }}</b></span>
          <span class="stage-stats__item">批阅速度 <b>{{ speedText }}</b></span>
          <span class="stage-stats__spacer" />
          <span class="stage-stats__queue">
            <el-button circle size="mini" icon="el-icon-arrow-left" :disabled="queueIndex <= 0" @click="prevPaper" />
            第 {{ taskQueue.length ? queueIndex + 1 : 1 }} / {{ taskQueue.length || 1 }} 份
            <el-button circle size="mini" icon="el-icon-arrow-right" :disabled="queueIndex >= taskQueue.length - 1" @click="nextPaper" />
          </span>
        </div>

        <!-- 三栏主体 -->
        <div class="stage-body">
          <!-- 左侧提示 -->
          <aside class="stage-left">
            <div v-if="!hintDismissed" class="stage-tip">
              <div class="stage-tip__head">
                <i class="el-icon-info" />多评模式提示
                <i class="el-icon-close stage-tip__close" @click="dismissHint" />
              </div>
              <p>本组为第 <b>{{ scoreForm.reviewRound || 1 }}</b> 轮评阅，同一份试卷由多位老师独立打分，分差过大将自动进入仲裁。</p>
              <p>评分范围：{{ groupRange(scoreForm.groupId) }}，满分 {{ groupFullScore(scoreForm.groupId) }} 分。</p>
            </div>
            <div class="stage-tip stage-tip--plain">
              <div class="stage-tip__head"><i class="el-icon-view" />阅卷须知</div>
              <p>仅显示本题组作答区域，看不到考生信息与其他题目。</p>
              <p>左右滑动作答图可切换试卷，点击图片可放大查看。</p>
            </div>
          </aside>

          <!-- 中间作答区 -->
          <section
            class="stage-center"
            @touchstart="onSwipeStart"
            @touchend="onSwipeEnd"
            @mousedown="onSwipeStart"
            @mouseup="onSwipeEnd"
          >
            <div v-if="blockImages.length === 0" class="stage-empty">
              <i class="el-icon-picture-outline" />
              <p>暂无本题切割图</p>
              <span>请先在「答题卡扫描上传」中完成题块切割后再评阅</span>
              <el-button size="mini" @click="loadBlockImages(scoreForm.sheetId, scoreForm.groupId, true)">重新加载</el-button>
            </div>
            <div v-else class="stage-images">
              <div class="stage-image">
                <el-image
                  :src="imageSrc(currentBlock.imageUrl)"
                  :preview-src-list="previewImages"
                  :initial-index="currentBlockIndex"
                  fit="contain"
                />
                <div class="stage-image__cap">第 {{ currentBlock.questionNo || currentBlock.blockNo }} 题 · {{ currentBlock.fullScore }} 分</div>
              </div>
              <div v-if="blockImages.length > 1" class="stage-img-nav">
                <el-button size="mini" icon="el-icon-arrow-left" :disabled="currentBlockIndex <= 0" @click="prevImage">上一张</el-button>
                <span class="stage-img-nav__info">第 {{ currentBlockIndex + 1 }} / {{ blockImages.length }} 张</span>
                <el-button size="mini" icon="el-icon-arrow-right" :disabled="currentBlockIndex >= blockImages.length - 1" @click="nextImage">下一张</el-button>
              </div>
            </div>
          </section>

          <!-- 右侧打分区 -->
          <aside class="stage-right">
            <div class="grade-modes">
              <button
                v-for="m in scoreModes"
                :key="m.value"
                type="button"
                class="grade-mode"
                :class="{ 'is-active': scoreMode === m.value }"
                @click="switchMode(m.value)"
              >{{ m.label }}</button>
            </div>

            <div class="grade-quick">
              <el-button size="mini" @click="pickScore(0)">0 分</el-button>
              <el-button size="mini" type="success" plain @click="pickScore(groupFullScore(scoreForm.groupId))">满分</el-button>
            </div>

            <div v-if="scoreMode === 'keyboard'" class="grade-hint">键盘输入分数，回车提交</div>
            <div v-else-if="scoreMode === 'mouse'" class="grade-presets">
              <button
                v-for="v in scorePresets"
                :key="v"
                type="button"
                class="grade-preset"
                :class="{ 'is-active': Number(scoreInput) === v }"
                @click="pickScore(v)"
              >{{ v }}</button>
            </div>
            <div v-else class="grade-steps">
              <el-button size="mini" @click="stepScore(-1)">-1</el-button>
              <el-button size="mini" @click="stepScore(-0.5)">-0.5</el-button>
              <el-button size="mini" @click="stepScore(0.5)">+0.5</el-button>
              <el-button size="mini" @click="stepScore(1)">+1</el-button>
            </div>

            <div class="grade-score">
              <span class="grade-score__eq">=</span>
              <el-input
                ref="scoreInput"
                v-model="scoreInput"
                class="grade-score__input"
                :class="{ 'is-zero': Number(scoreInput) === 0 }"
                @input="onScoreInput"
                @keyup.enter.native="submitScore"
              />
              <span class="grade-score__full">/ {{ groupFullScore(scoreForm.groupId) }}</span>
            </div>

            <el-checkbox v-model="zeroConfirm" class="grade-zero" @change="onZeroConfirm">0 分确认</el-checkbox>

            <el-button class="grade-submit" type="primary" :loading="submitting" @click="submitScore">提交 (Enter)</el-button>
          </aside>
        </div>
      </div>
    </el-dialog>

    <!-- 整卷预览 -->
    <div v-if="viewerOpen" class="stage-viewer" @click.self="viewerOpen = false">
      <div class="stage-viewer__bar">
        <span>整卷预览 · 共 {{ blockImages.length }} 张</span>
        <i class="el-icon-close" @click="viewerOpen = false" />
      </div>
      <div class="stage-viewer__body">
        <img v-for="(src, idx) in previewImages" :key="idx" :src="src" alt="作答区域" />
      </div>
    </div>

    <!-- 异常提交 -->
    <el-dialog title="异常提交" :visible.sync="abnormalOpen" width="460px" append-to-body>
      <el-form :model="abnormalForm" label-width="90px">
        <el-form-item label="异常类型" required>
          <el-select v-model="abnormalForm.abnormalType" style="width: 100%">
            <el-option v-for="d in dict.type.abnormal_type" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="异常说明" required>
          <el-input v-model="abnormalForm.remark" type="textarea" :rows="3" placeholder="请说明异常原因，便于扫描老师处理" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="submitting" @click="submitAbnormal">确 定</el-button>
        <el-button @click="abnormalOpen = false">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 仲裁 -->
    <el-dialog title="仲裁打分" :visible.sync="arbiterOpen" width="780px" append-to-body>
      <div class="block-preview">
        <div class="block-preview-title">
          作答区域切割图（{{ blockImages.length }} 张）
          <el-button size="mini" type="text" @click="loadBlockImages(arbiterForm.sheetId, arbiterForm.groupId)">刷新</el-button>
          <span class="block-tip">仲裁环节同样匿名，仅凭作答内容裁定</span>
        </div>
        <div v-if="blockImages.length === 0" class="block-empty">
          <div class="block-none">暂无本题切割图，请先在「答题卡扫描上传」中完成题块切割后再裁定</div>
        </div>
        <div v-else class="block-list">
          <div v-for="img in blockImages" :key="img.blockId" class="block-item">
            <el-image :src="imageSrc(img.imageUrl)" :preview-src-list="previewImages" fit="contain" />
            <div class="block-caption">第 {{ img.questionNo || img.blockNo }} 题 · {{ img.fullScore }} 分</div>
          </div>
        </div>
      </div>
      <el-form ref="arbiterForm" :model="arbiterForm" :rules="arbiterRules" label-width="90px">
        <el-form-item label="题组">
          <span>{{ groupRange(arbiterForm.groupId) }}</span>
        </el-form-item>
        <el-form-item label="匿名密号">
          <span>{{ arbiterForm.anonNo || '-' }}</span>
        </el-form-item>
        <el-form-item label="各轮分差">
          <span>{{ formatScore(arbiterForm.scoreDiff) }}</span>
        </el-form-item>
        <el-form-item label="仲裁分" prop="score">
          <el-input-number
            v-model="arbiterForm.score"
            :min="0"
            :max="groupFullScore(arbiterForm.groupId)"
            :precision="2"
            :step="0.5"
            controls-position="right"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="仲裁理由" prop="remark">
          <el-input v-model="arbiterForm.remark" type="textarea" :rows="3" placeholder="请填写仲裁理由（必填）" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="submitting" @click="submitArbitrate">确 定</el-button>
        <el-button @click="arbiterOpen = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listReviewTask, submitReviewScore, arbitrateReviewTask } from '@/api/grading/reviewTask'
import { listReviewGroup, getReviewGroup } from '@/api/grading/reviewGroup'
import { listSheetBlock } from '@/api/grading/sheetBlock'
import { markAnswerSheetAbnormal } from '@/api/grading/answerSheet'
import { resolveAssetUrl } from '@/utils/assetUrl'

export default {
  name: 'ReviewTask',
  dicts: ['abnormal_type'],
  data() {
    return {
      baseApi: process.env.VUE_APP_BASE_API,
      loading: false,
      showSearch: true,
      total: 0,
      taskList: [],
      groupOptions: [],
      blockImages: [],
      // 当前显示的切割图序号（一份试卷只显示一张图，可切换本题组全部图片）
      currentBlockIndex: 0,
      // 断点续评：恢复时定位到上次那张图
      pendingResumeImageIndex: 0,
      // 每次进入页面只自动续评一次
      resumeChecked: false,
      // 本题卷题块满分合计，题组未配置满分时用作实际满分
      blockTotalFull: 0,
      // 当前弹窗使用的题组（每次打开实时读取，避免题组刚改过仍用旧配置）
      currentGroup: null,
      // 连续阅卷队列：同一题组、同一教师的全部待评试卷
      taskQueue: [],
      queueIndex: -1,
      // 当前阅卷教师，提交后重新拉取待评队列时使用
      currentTeacherId: null,
      swipeStartX: null,
      currentTask: null,
      scoreOpen: false,
      arbiterOpen: false,
      submitting: false,
      scoreForm: {},
      arbiterForm: {},
      // 评阅工作台：打分方式、分数输入、本场统计
      scoreModes: [
        { label: '键盘', value: 'keyboard' },
        { label: '鼠标', value: 'mouse' },
        { label: '步骤', value: 'step' }
      ],
      scoreMode: 'mouse',
      scoreInput: '',
      zeroConfirm: false,
      autoNext: true,
      settingOpen: false,
      viewerOpen: false,
      hintDismissed: false,
      abnormalOpen: false,
      abnormalForm: { abnormalType: '6', remark: '' },
      stageStartAt: 0,
      reviewedCount: 0,
      reviewedScoreSum: 0,
      reviewedSeconds: 0,
      statusOptions: [
        { label: '待评', value: '0' },
        { label: '已评', value: '1' },
        { label: '仲裁中', value: '2' },
        { label: '已结算', value: '3' }
      ],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        groupId: undefined,
        status: undefined,
        isArbiter: undefined
      },
      arbiterRules: {
        score: [{ required: true, message: '请填写仲裁分', trigger: 'blur' }],
        remark: [{ required: true, message: '请填写仲裁理由', trigger: 'blur' }]
      }
    }
  },
  computed: {
    previewImages() {
      return this.blockImages.map(img => this.imageSrc(img.imageUrl))
    },
    /** 当前显示的切割图 */
    currentBlock() {
      return this.blockImages[this.currentBlockIndex] || {}
    },
    /** 图片下方可点选的分数：按满分自动选择步长，且绝不超过满分 */
    scorePresets() {
      const full = this.groupFullScore(this.scoreForm.groupId)
      if (!full || full >= 999) {
        return []
      }
      let step = 1
      if (full <= 5) {
        step = 0.5
      } else if (full > 20) {
        step = 5
      }
      const arr = []
      for (let v = 0; v <= full + 1e-6; v += step) {
        arr.push(Number(v.toFixed(1)))
      }
      if (arr[arr.length - 1] !== Number(full)) {
        arr.push(Number(full))
      }
      return arr
    },
    /** 当前题组所属考试科目 */
    currentSubjectName() {
      const group = this.findGroup(this.scoreForm.groupId)
      return (group && group.examCourseName) || '-'
    },
    /** 本场平均分 */
    avgScoreText() {
      if (!this.reviewedCount) return '-'
      return (this.reviewedScoreSum / this.reviewedCount).toFixed(1) + ' 分'
    },
    /** 本场平均批阅耗时 */
    speedText() {
      if (!this.reviewedCount) return '-'
      return (this.reviewedSeconds / this.reviewedCount).toFixed(1) + ' 秒'
    }
  },
  created() {
    this.getList()
    this.loadGroups()
    this.hintDismissed = localStorage.getItem('review-hint-dismissed') === '1'
    this.tryResumeStage()
  },
  mounted() {
    document.addEventListener('keydown', this.onStageKeydown)
  },
  beforeDestroy() {
    document.removeEventListener('keydown', this.onStageKeydown)
  },
  methods: {
    getList() {
      this.loading = true
      // 后端按试卷返回任务，这里按「题组 + 轮次 + 阅卷教师」合并成一条任务，任务内包含该题组全部试卷
      const params = Object.assign({}, this.queryParams, { pageNum: 1, pageSize: 2000 })
      listReviewTask(params).then(res => {
        const groups = this.buildGroups(res.rows || [])
        this.total = groups.length
        const start = (this.queryParams.pageNum - 1) * this.queryParams.pageSize
        this.taskList = groups.slice(start, start + this.queryParams.pageSize)
      }).finally(() => {
        this.loading = false
      })
    },
    /** 把同一题组、同一轮次、同一阅卷教师的试卷任务合并为一条列表任务 */
    buildGroups(rows) {
      const map = {}
      const groups = []
      rows.forEach(row => {
        const key = [row.groupId, row.reviewRound || 1, row.isArbiter === '1' ? 'arbiter' : (row.teacherId || 0)].join('-')
        let group = map[key]
        if (!group) {
          group = {
            key: key,
            groupId: row.groupId,
            reviewRound: row.reviewRound || 1,
            isArbiter: row.isArbiter,
            teacherId: row.teacherId,
            teacherName: row.teacherName,
            // 题组信息随任务一起返回，老师没有题组查看权限时也能正确展示
            examCourseName: row.examCourseName,
            startNo: row.startNo,
            endNo: row.endNo,
            questionIds: row.questionIds,
            groupFullScore: row.groupFullScore,
            updateTime: row.updateTime,
            tasks: [],
            total: 0,
            pendingCount: 0,
            doneCount: 0
          }
          map[key] = group
          groups.push(group)
        }
        group.tasks.push(row)
        group.total += 1
        if (String(row.status) !== '0') group.doneCount += 1
        if (row.updateTime && (!group.updateTime || row.updateTime > group.updateTime)) {
          group.updateTime = row.updateTime
        }
      })
      groups.forEach(group => {
        group.pendingCount = group.tasks.filter(task => String(task.status) === '0').length
        group.status = group.pendingCount > 0 ? '0' : String(group.tasks[0].status)
        // 合并任务展示已评试卷的平均分与最大分差；未评分时保持为空
        const scored = group.tasks.filter(task => task.score !== null && task.score !== undefined && task.score !== '')
        group.score = scored.length
          ? Number((scored.reduce((sum, task) => sum + Number(task.score), 0) / scored.length).toFixed(1))
          : null
        const diffs = group.tasks
          .filter(task => task.scoreDiff !== null && task.scoreDiff !== undefined && task.scoreDiff !== '')
          .map(task => Number(task.scoreDiff))
        group.scoreDiff = diffs.length ? Math.max.apply(null, diffs) : null
      })
      return groups
    },
    /** 合并任务取其中一份待评试卷，单独任务原样返回 */
    resolveTask(row) {
      if (!row) return null
      if (Array.isArray(row.tasks)) {
        return row.tasks.find(task => String(task.status) === '0') || row.tasks[0] || null
      }
      return row
    },
    loadGroups() {
      listReviewGroup({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.groupOptions = res.rows || []
      })
    },
    findGroup(groupId) {
      if (this.currentGroup && this.currentGroup.groupId === groupId) {
        return this.currentGroup
      }
      // 题组列表优先；老师无题组查看权限时，退回任务行携带的题组信息
      const fromOptions = this.groupOptions.find(g => g.groupId === groupId)
      if (fromOptions) return fromOptions
      const fromTasks = (this.taskList || []).find(g => g.groupId === groupId)
      if (fromTasks) return fromTasks
      if (this.scoreForm && this.scoreForm.groupId === groupId) return this.scoreForm
      return null
    },
    /** 题组所属试卷（考试科目）名称 */
    examCourseName(groupId) {
      const group = this.findGroup(groupId)
      return group && group.examCourseName ? group.examCourseName : '-'
    },
    groupRange(groupId) {
      const group = this.findGroup(groupId)
      if (!group) return '题组 ' + groupId
      const { startNo, endNo } = group
      if (startNo != null && endNo != null) {
        return Number(startNo) === Number(endNo) ? `第${startNo}题` : `第${startNo}-${endNo}题`
      }
      if (startNo != null) return `第${startNo}题及以后`
      if (endNo != null) return `第${endNo}题及以前`
      return '题组 ' + groupId
    },
    groupLabel(group) {
      const range = this.groupRange(group.groupId)
      return group.examCourseName ? `${range}（${group.examCourseName}）` : range
    },
    groupFullScore(groupId) {
      const group = this.findGroup(groupId) || {}
      const full = group.fullScore != null ? Number(group.fullScore) : Number(group.groupFullScore)
      // 题组未配置满分（空或 0）时按本题卷题块满分合计，保证仍可正常打分
      if (!(full > 0)) {
        return this.blockTotalFull > 0 ? this.blockTotalFull : 999
      }
      return full
    },
    /** 题组题号范围文案，用于整卷兜底时提示老师只看这些题 */
    groupRangeText(groupId) {
      const group = this.groupOptions.find(g => g.groupId === groupId)
      if (!group) return ''
      if (group.startNo !== null && group.startNo !== undefined && group.endNo !== null && group.endNo !== undefined) {
        return `第 ${group.startNo} ~ ${group.endNo} 题`
      }
      const ids = this.parseQuestionIds(group.questionIds)
      return ids.length ? `（题目ID ${ids.join('、')}）` : ''
    },
    statusLabel(status) {
      const item = this.statusOptions.find(o => o.value === String(status))
      return item ? item.label : '-'
    },
    statusTagType(status) {
      const map = { '0': 'info', '1': '', '2': 'warning', '3': 'success' }
      return map[String(status)] === undefined ? 'info' : map[String(status)]
    },
    formatScore(score) {
      return score === null || score === undefined || score === '' ? '-' : score
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm('queryForm')
      this.handleQuery()
    },
    handleCurrentChange(row) {
      this.currentTask = row
    },
    handleScore(row) {
      if (!row) {
        this.$modal.msgWarning('请先在表格中选择一条待评任务')
        return
      }
      // 合并任务取其中一份待评试卷进入阅卷台，队列会自动带上该题组全部试卷
      const task = this.resolveTask(row)
      if (!task) {
        this.$modal.msgWarning('该任务下没有可评阅的试卷')
        return
      }
      if (String(task.status) !== '0') {
        this.$modal.msgWarning('该任务已评阅或正在仲裁')
        return
      }
      // 本场统计从头开始
      this.reviewedCount = 0
      this.reviewedScoreSum = 0
      this.reviewedSeconds = 0
      this.loadQueue(task)
      this.openScoreByRow(task)
      this.scoreOpen = true
    },
    /** 载入连续阅卷队列：同题组 + 同教师的待评任务 */
    loadQueue(row) {
      this.taskQueue = [row]
      this.queueIndex = 0
      this.currentTeacherId = row.teacherId
      listReviewTask({
        groupId: row.groupId,
        status: '0',
        isArbiter: '0',
        teacherId: row.teacherId,
        pageNum: 1,
        pageSize: 1000
      }).then(res => {
        const rows = res.rows || []
        const idx = rows.findIndex(t => t.taskId === row.taskId)
        if (idx >= 0) {
          this.taskQueue = rows
          this.queueIndex = idx
        }
      })
    },
    /** 切换到指定任务并加载该任务的切割图，resumeIndex 用于断点续评定位到上次那张图 */
    openScoreByRow(row, resumeIndex) {
      this.currentTeacherId = row.teacherId
      this.scoreForm = {
        taskId: row.taskId,
        groupId: row.groupId,
        sheetId: row.sheetId,
        anonNo: row.anonNo,
        reviewRound: row.reviewRound,
        // 题组展示信息（题号范围、满分、试卷名称）随任务带出，避免教师无题组权限时丢失
        examCourseName: row.examCourseName,
        startNo: row.startNo,
        endNo: row.endNo,
        questionIds: row.questionIds,
        groupFullScore: row.groupFullScore,
        score: undefined
      }
      this.scoreInput = ''
      this.zeroConfirm = false
      this.viewerOpen = false
      this.stageStartAt = Date.now()
      this.currentBlockIndex = 0
      this.pendingResumeImageIndex = Number(resumeIndex) || 0
      this.loadBlockImages(row.sheetId, row.groupId, true)
      this.$nextTick(() => this.$refs['scoreInput'] && this.$refs['scoreInput'].focus())
    },
    prevImage() {
      this.switchImage(this.currentBlockIndex - 1)
    },
    nextImage() {
      this.switchImage(this.currentBlockIndex + 1)
    },
    switchImage(index) {
      if (index < 0 || index >= this.blockImages.length || index === this.currentBlockIndex) return
      this.currentBlockIndex = index
      this.saveStageProgress()
    },
    /** 记录当前评阅位置，下次打开页面直接回到这里 */
    saveStageProgress() {
      const form = this.scoreForm || {}
      if (!form.taskId) return
      localStorage.setItem('review-stage-last', JSON.stringify({
        taskId: form.taskId,
        groupId: form.groupId,
        sheetId: form.sheetId,
        anonNo: form.anonNo,
        reviewRound: form.reviewRound,
        index: this.currentBlockIndex
      }))
    },
    /** 页面打开时自动回到上次没评完的试卷与图片位置 */
    tryResumeStage() {
      if (this.resumeChecked) return
      this.resumeChecked = true
      let saved = null
      try {
        saved = JSON.parse(localStorage.getItem('review-stage-last') || 'null')
      } catch (e) {
        saved = null
      }
      if (!saved || !saved.taskId) return
      listReviewTask({ status: '0', isArbiter: '0', pageNum: 1, pageSize: 1000 }).then(res => {
        const rows = res.rows || []
        const row = rows.find(t => String(t.taskId) === String(saved.taskId))
        if (!row) {
          // 任务已完成或已被回收，丢弃断点
          localStorage.removeItem('review-stage-last')
          return
        }
        this.reviewedCount = 0
        this.reviewedScoreSum = 0
        this.reviewedSeconds = 0
        this.loadQueue(row)
        this.openScoreByRow(row, saved.index)
        this.scoreOpen = true
        this.$modal.msgSuccess('已回到上次未评完的试卷')
      }).catch(() => {})
    },
    prevPaper() {
      if (this.queueIndex <= 0) return
      this.queueIndex -= 1
      this.openScoreByRow(this.taskQueue[this.queueIndex])
    },
    nextPaper() {
      if (this.queueIndex >= this.taskQueue.length - 1) {
        this.$modal.msgWarning('已经是最后一份试卷')
        return
      }
      this.queueIndex += 1
      this.openScoreByRow(this.taskQueue[this.queueIndex])
    },
    pickScore(value) {
      this.scoreInput = String(value)
      this.scoreForm.score = value
      this.zeroConfirm = Number(value) === 0
      // 点选后回到输入框，方便直接回车提交
      this.$nextTick(() => this.$refs['scoreInput'] && this.$refs['scoreInput'].focus())
    },
    /** 步骤打分：在当前分数上加减，范围 0 ~ 满分 */
    stepScore(delta) {
      const full = this.groupFullScore(this.scoreForm.groupId)
      const base = this.scoreInput === '' ? 0 : Number(this.scoreInput)
      const next = Math.min(full, Math.max(0, Number((base + delta).toFixed(1))))
      this.pickScore(next)
    },
    /** 仅允许输入数字与小数点，并限制不超过满分 */
    onScoreInput(val) {
      const full = this.groupFullScore(this.scoreForm.groupId)
      let text = String(val || '').replace(/[^\d.]/g, '')
      const parts = text.split('.')
      if (parts.length > 2) text = parts[0] + '.' + parts.slice(1).join('')
      let num = parseFloat(text)
      if (!Number.isNaN(num) && num > full) {
        text = String(full)
        num = full
      }
      this.scoreInput = text
      this.scoreForm.score = text === '' || Number.isNaN(num) ? undefined : num
      if (num !== 0) this.zeroConfirm = false
    },
    onZeroConfirm(val) {
      if (val) this.pickScore(0)
    },
    switchMode(mode) {
      this.scoreMode = mode
      if (mode === 'keyboard') {
        this.$nextTick(() => this.$refs['scoreInput'] && this.$refs['scoreInput'].focus())
      }
    },
    /** 关闭评阅工作台：未评完的试卷保留断点，下次进入自动回到未评分切割图 */
    closeStage() {
      this.saveStageProgress()
      this.scoreOpen = false
      this.viewerOpen = false
      this.getList()
      const pending = (this.taskQueue || []).filter(task => String(task.status) === '0').length
      if (pending > 0) {
        this.$modal.msgWarning('本组还有 ' + pending + ' 份未评分，任务保持「待评」状态，下次进入将自动继续')
      }
    },
    /** 下载当前作答图 */
    downloadImage() {
      const urls = this.previewImages
      if (!urls.length) return
      const link = document.createElement('a')
      link.href = urls[this.currentBlockIndex] || urls[0]
      link.target = '_blank'
      link.download = '作答区域.png'
      link.click()
    },
    showHelp() {
      this.$alert(
        '<p>1. 仅显示本题组的作答区域，不显示考生信息。</p>' +
        '<p>2. 鼠标模式点选分数，键盘模式输入分数后回车提交。</p>' +
        '<p>3. 左右滑动图片或点击箭头切换试卷，提交后自动进入下一份。</p>' +
        '<p>4. 模糊、缺页等无法评阅的试卷请使用「异常提交」，交扫描老师处理。</p>',
        '阅卷帮助',
        { dangerouslyUseHTMLString: true }
      )
    },
    openAbnormal() {
      if (!this.scoreForm.sheetId) return this.$modal.msgWarning('当前任务没有关联答题卡')
      this.abnormalForm = { abnormalType: '6', remark: '' }
      this.abnormalOpen = true
    },
    submitAbnormal() {
      if (!this.abnormalForm.abnormalType) return this.$modal.msgWarning('请选择异常类型')
      if (!this.abnormalForm.remark || !this.abnormalForm.remark.trim()) return this.$modal.msgWarning('请填写异常说明')
      this.submitting = true
      markAnswerSheetAbnormal([this.scoreForm.sheetId], this.abnormalForm.abnormalType, this.abnormalForm.remark).then(() => {
        this.$modal.msgSuccess('已提交异常，转交扫描老师处理')
        localStorage.removeItem('review-stage-last')
        this.abnormalOpen = false
        this.scoreOpen = false
        this.getList()
      }).finally(() => {
        this.submitting = false
      })
    },
    toggleStageFullscreen() {
      const el = document.querySelector('.review-stage-dialog')
      if (!el) return
      if (document.fullscreenElement) {
        document.exitFullscreen()
      } else if (el.requestFullscreen) {
        el.requestFullscreen()
      }
    },
    dismissHint() {
      this.hintDismissed = true
      localStorage.setItem('review-hint-dismissed', '1')
    },
    /** 评阅工作台快捷键：← → 切换试卷（输入框内不拦截） */
    onStageKeydown(e) {
      if (!this.scoreOpen || this.viewerOpen) return
      const tag = (e.target && e.target.tagName) || ''
      if (tag === 'INPUT' || tag === 'TEXTAREA') return
      if (e.key === 'ArrowLeft') this.prevPaper()
      if (e.key === 'ArrowRight') this.nextPaper()
    },
    onSwipeStart(e) {
      this.swipeStartX = e.touches ? e.touches[0].clientX : e.clientX
    },
    onSwipeEnd(e) {
      if (this.swipeStartX === null) return
      const endX = e.changedTouches ? e.changedTouches[0].clientX : e.clientX
      const delta = endX - this.swipeStartX
      this.swipeStartX = null
      // 左滑看下一份，右滑看上一份
      if (delta <= -60) {
        this.nextPaper()
      } else if (delta >= 60) {
        this.prevPaper()
      }
    },
    submitScore() {
      const full = this.groupFullScore(this.scoreForm.groupId)
      const score = this.scoreForm.score
      if (score === undefined || score === null || score === '' || Number.isNaN(Number(score))) {
        return this.$modal.msgWarning('请填写评分')
      }
      if (Number(score) > full) {
        return this.$modal.msgWarning('评分不能超过满分 ' + full + ' 分')
      }
      if (Number(score) === 0 && !this.zeroConfirm) {
        return this.$modal.msgWarning('0 分请先勾选「0 分确认」')
      }
      this.submitting = true
      submitReviewScore({ taskId: this.scoreForm.taskId, score: Number(score) }).then(res => {
        const data = (res && res.data) || {}
        // 已评完，清除断点记录，避免下次打开又跳回这一份
        localStorage.removeItem('review-stage-last')
        // 累计本场统计
        const spent = Math.max(0, (Date.now() - this.stageStartAt) / 1000)
        // 标记当前队列中的任务已评，返回列表时能准确提示剩余份数
        const current = this.taskQueue.find(task => task.taskId === this.scoreForm.taskId)
        if (current) current.status = '1'
        this.reviewedCount += 1
        this.reviewedScoreSum += Number(score)
        this.reviewedSeconds += spent
        this.$modal.msgSuccess(data.message || '提交成功')
        this.getList()
        if (!this.autoNext) {
          this.scoreInput = ''
          this.zeroConfirm = false
          this.scoreForm.score = undefined
          this.stageStartAt = Date.now()
          return
        }
        // 自动跳转到本组下一张未评分的切割图
        this.jumpToNextPending()
      }).finally(() => {
        this.submitting = false
      })
    },
    /** 重新拉取本组未评分试卷，自动定位到下一张未评分的切割图 */
    jumpToNextPending() {
      const form = this.scoreForm || {}
      listReviewTask({
        groupId: form.groupId,
        status: '0',
        isArbiter: '0',
        teacherId: this.currentTeacherId,
        pageNum: 1,
        pageSize: 1000
      }).then(res => {
        const rows = res.rows || []
        if (!rows.length) {
          // 全部试卷都打过分，任务才算结束
          localStorage.removeItem('review-stage-last')
          this.scoreOpen = false
          this.$modal.msgSuccess('当前题组已全部评完')
          this.getList()
          return
        }
        this.taskQueue = rows
        this.queueIndex = 0
        this.openScoreByRow(rows[0])
      }).finally(() => {
        this.submitting = false
      })
    },
    handleArbitrate(row) {
      const task = this.resolveTask(row)
      if (!task) return this.$modal.msgWarning('该任务下没有可仲裁的试卷')
      this.arbiterForm = {
        taskId: task.taskId,
        groupId: task.groupId,
        sheetId: task.sheetId,
        anonNo: task.anonNo,
        scoreDiff: task.scoreDiff,
        score: undefined,
        remark: undefined
      }
      this.loadBlockImages(task.sheetId, task.groupId)
      this.arbiterOpen = true
      this.$nextTick(() => this.$refs['arbiterForm'] && this.$refs['arbiterForm'].clearValidate())
    },
    submitArbitrate() {
      this.$refs['arbiterForm'].validate(valid => {
        if (!valid) return
        this.submitting = true
        arbitrateReviewTask({
          taskId: this.arbiterForm.taskId,
          score: this.arbiterForm.score,
          remark: this.arbiterForm.remark
        }).then(res => {
          const data = (res && res.data) || {}
          this.$modal.msgSuccess(data.message || '仲裁完成')
          this.arbiterOpen = false
          this.getList()
        }).finally(() => {
          this.submitting = false
        })
      })
    },
    /** 解析题组关联的题目ID（兼容 JSON 数组与逗号分隔两种历史格式） */
    parseQuestionIds(raw) {
      if (!raw) return []
      let arr = []
      try {
        const j = JSON.parse(raw)
        arr = Array.isArray(j) ? j : String(raw).split(',')
      } catch (e) {
        arr = String(raw).split(',')
      }
      return arr.map(v => Number(String(v).trim())).filter(n => n > 0)
    },
    /** 切割块对应题号：优先题目题号（兼容「12(1)」等复合题号），缺失时用块号 */
    blockQuestionNo(block) {
      const raw = block && block.questionNo != null ? String(block.questionNo) : ''
      const matched = raw.match(/\d+/)
      if (matched) return Number(matched[0])
      return Number(block && block.blockNo)
    },
    /**
     * 加载评阅用的作答图。
     * 只取本题组相关的切割图（一人一题，不越界看别的题），
     * 不提供整张答题卡，避免老师看到其他题目或卷面信息。
     */
    loadBlockImages(sheetId, groupId, forScore) {
      this.blockImages = []
      this.blockTotalFull = 0
      this.currentGroup = null
      if (!sheetId) return
      // 每次打开弹窗都实时读取题组，避免刚改过题号范围/满分仍用列表里的旧配置
      const groupTask = groupId
        ? getReviewGroup(groupId).then(res => res.data || null).catch(() => null)
        : Promise.resolve(null)
      Promise.all([listSheetBlock({ sheetId: sheetId, pageNum: 1, pageSize: 200 }), groupTask]).then(([res, group]) => {
        let rows = res.rows || []
        this.currentGroup = group
        // 题组读取失败（老师无题组查看权限）时，退回任务携带的题组信息
        const info = group
          || (this.scoreForm && this.scoreForm.groupId === groupId ? this.scoreForm : null)
          || (this.taskList || []).find(g => g.groupId === groupId)
          || null
        if (info) {
          const ids = this.parseQuestionIds(info.questionIds)
          if (ids.length) {
            // 题组指定了题目ID：只保留这些题目的切割图
            rows = rows.filter(b => ids.indexOf(Number(b.questionId)) >= 0)
          } else if (info.startNo != null || info.endNo != null) {
            // 题组按题号范围配置：只保留范围内的题块，老师看不到其他题
            const start = info.startNo != null ? Number(info.startNo) : -Infinity
            const end = info.endNo != null ? Number(info.endNo) : Infinity
            rows = rows.filter(b => {
              const no = this.blockQuestionNo(b)
              return no >= start && no <= end
            })
          }
          // 同一题块重复切割会产生多行相同图片，按图片地址去重
          const seen = {}
          rows = rows.filter(b => {
            const key = b.imageUrl || ('block-' + b.blockId)
            if (seen[key]) return false
            seen[key] = true
            return true
          })
        } else {
          rows = []
        }
        this.blockImages = rows
        // 按实际展示的题块汇总满分（题组未配置满分时作为打分上限）
        this.blockTotalFull = rows.reduce((sum, b) => sum + (Number(b.fullScore) || 0), 0)
        if (forScore) {
          // 断点续评：恢复到上次查看的那张图并记录当前位置
          const max = Math.max(rows.length - 1, 0)
          const resume = Number(this.pendingResumeImageIndex) || 0
          this.currentBlockIndex = Math.min(Math.max(resume, 0), max)
          this.pendingResumeImageIndex = 0
          this.saveStageProgress()
        }
      })
    },
    imageSrc(url) {
      return resolveAssetUrl(url, this.baseApi)
    }
  }
}
</script>

<style scoped>
.review-dialog-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 17px;
  font-weight: 600;
  color: #1f2d3d;
}
.review-dialog-title i {
  color: #3a7afe;
}
.review-dialog-sub {
  margin-left: 6px;
  font-size: 12px;
  font-weight: 400;
  color: #94a3b8;
}
.review-dialog-footer {
  padding-top: 4px;
}
.queue-bar {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 16px;
  border-radius: 12px;
  background: linear-gradient(135deg, #f2f8ff 0%, #eaf1ff 100%);
  border: 1px solid #dbe9ff;
}
.queue-nav-btn {
  flex: 0 0 auto;
  width: 30px;
  height: 30px;
  padding: 0;
  border: none;
  color: #3a7afe;
  background: #ffffff;
  box-shadow: 0 2px 8px rgba(58, 122, 254, 0.18);
  font-size: 14px;
}
.queue-nav-btn:hover:not(:disabled) {
  color: #1f6feb;
  box-shadow: 0 4px 12px rgba(58, 122, 254, 0.28);
}
.queue-meta {
  flex: 1;
  text-align: center;
}
.queue-progress {
  font-size: 13px;
  color: #64748b;
  letter-spacing: 0.5px;
}
.queue-progress b {
  font-size: 20px;
  font-weight: 700;
  color: #1f6feb;
  margin: 0 2px;
}
.queue-anon {
  margin-top: 2px;
  font-size: 12px;
  color: #94a3b8;
  letter-spacing: 1px;
}
.queue-tip {
  margin: 8px 2px 14px;
  font-size: 12px;
  color: #94a3b8;
}
.block-preview {
  padding: 14px 18px 16px;
  margin-bottom: 16px;
  background: #ffffff;
  border: 1px solid #e9eef6;
  border-radius: 14px;
  box-shadow: 0 4px 16px rgba(31, 45, 61, 0.05);
}
.block-preview-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: #1f2d3d;
  margin-bottom: 4px;
}
.bp-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 600;
}
.bp-title i {
  color: #3a7afe;
}
.bp-badge {
  padding: 1px 9px;
  border-radius: 999px;
  background: #eef4ff;
  color: #3a7afe;
  font-size: 12px;
  font-weight: 500;
}
.bp-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}
.bp-subtip {
  font-size: 12px;
  color: #94a3b8;
  margin-bottom: 12px;
}
.block-tip {
  margin-left: 10px;
  font-size: 12px;
  color: #94a3b8;
}
.block-link {
  margin-left: 10px;
  font-size: 12px;
}
.block-fallback {
  text-align: center;
}
.block-fallback-tip {
  padding: 9px 12px;
  margin-bottom: 10px;
  background: #fff8e8;
  border: 1px solid #ffe7ba;
  border-radius: 8px;
  color: #b45309;
  font-size: 12px;
  line-height: 1.6;
  text-align: left;
}
.block-fallback .el-image {
  width: 100%;
  max-width: 380px;
  height: 300px;
  border: 1px solid #e3e9f2;
  border-radius: 10px;
  background: #f8fafc;
}
.block-empty {
  font-size: 12px;
  color: #94a3b8;
  padding: 8px 0;
}
.block-none {
  padding: 16px;
  background: #f8fafc;
  border-radius: 10px;
  color: #94a3b8;
}
.block-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.block-item {
  width: 220px;
  border: 1px solid #e3e9f2;
  border-radius: 10px;
  overflow: hidden;
  background: #ffffff;
  box-shadow: 0 2px 8px rgba(31, 45, 61, 0.04);
}
.block-item .el-image {
  width: 100%;
  height: 150px;
  display: block;
  background: #f8fafc;
}
.block-caption {
  font-size: 12px;
  color: #606266;
  padding: 7px 10px;
  border-top: 1px solid #f0f4fa;
}
.score-quick {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed #e6edf7;
}
.score-quick__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}
.score-quick__label {
  font-size: 13px;
  font-weight: 600;
  color: #1f2d3d;
}
.score-quick__hint {
  font-size: 12px;
  color: #94a3b8;
}
.score-quick__list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(54px, 1fr));
  gap: 8px;
  margin-top: 10px;
}
.score-quick__btn {
  height: 34px;
  padding: 0 8px;
  border: 1px solid #dfe7f3;
  border-radius: 9px;
  background: #f8fbff;
  color: #334155;
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  outline: none;
  transition: all 0.15s ease;
}
.score-quick__btn:hover {
  border-color: #8bb8ff;
  color: #1f6feb;
  background: #ffffff;
}
.score-quick__btn.is-active {
  border-color: #1f6feb;
  background: linear-gradient(135deg, #3a8ee6, #1f6feb);
  color: #ffffff;
  box-shadow: 0 4px 10px rgba(31, 111, 235, 0.25);
  transform: translateY(-1px);
}
.score-panel {
  display: flex;
  align-items: stretch;
  gap: 18px;
  padding: 16px 18px;
  background: linear-gradient(135deg, #ffffff, #f6faff);
  border: 1px solid #e9eef6;
  border-radius: 14px;
  box-shadow: 0 4px 16px rgba(31, 45, 61, 0.05);
}
.score-display {
  flex: 0 0 190px;
  width: 190px;
  padding: 14px 16px;
  border-radius: 12px;
  background: linear-gradient(160deg, #3a7afe, #1f6feb);
  color: #ffffff;
  text-align: center;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.score-display__value {
  font-size: 40px;
  font-weight: 700;
  line-height: 1.1;
  letter-spacing: 1px;
}
.score-display__full {
  margin-top: 6px;
  font-size: 12px;
  opacity: 0.85;
}
.score-entry {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 10px;
}
.score-form .el-form-item {
  margin-bottom: 0;
}
.score-form ::v-deep .el-form-item__label {
  padding-bottom: 4px;
  font-size: 13px;
  color: #64748b;
}
.score-form ::v-deep .el-input__inner {
  height: 44px;
  line-height: 44px;
  border-radius: 10px;
  font-size: 20px;
  font-weight: 600;
  color: #1f2d3d;
}
.score-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.meta-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 10px;
  border-radius: 999px;
  background: #f1f6fd;
  color: #5b6b82;
  font-size: 12px;
}
.meta-chip i {
  color: #3a7afe;
}
</style>

<style>
/* 弹窗挂载到 body，外层样式不能走 scoped */
.review-stage-dialog.el-dialog {
  margin: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
  border-radius: 0;
  overflow: hidden;
}
.review-stage-dialog .el-dialog__header {
  display: none;
}
.review-stage-dialog .el-dialog__body {
  flex: 1;
  min-height: 0;
  padding: 0;
  overflow: hidden;
}
.review-stage-dialog .el-dialog__footer {
  display: none;
}

/* ---------- 评阅工作台 ---------- */
.stage {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #eef2f7;
}
.stage-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 16px;
  background: #ffffff;
  border-bottom: 1px solid #e6edf6;
}
.stage-top__main {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.stage-back {
  border-color: #d6e2f2;
  color: #2f6fe4;
}
.stage-divider {
  width: 1px;
  height: 16px;
  background: #e6edf6;
}
.stage-item {
  font-size: 13px;
  color: #1f2d3d;
}
.stage-item em {
  margin-right: 4px;
  font-style: normal;
  font-size: 12px;
  color: #8a97a8;
}
.stage-top__tools {
  display: flex;
  align-items: center;
  gap: 2px;
}
.stage-top__tools .el-button--text {
  color: #4b5c73;
}
.stage-top__tools .el-button--text:hover {
  color: #2f6fe4;
}
.stage-stats {
  display: flex;
  align-items: center;
  gap: 26px;
  padding: 7px 16px;
  background: #f7fafd;
  border-bottom: 1px solid #e6edf6;
  font-size: 13px;
  color: #5b6b82;
}
.stage-stats__item b {
  margin-left: 6px;
  color: #1f2d3d;
  font-size: 15px;
}
.stage-stats__spacer {
  flex: 1;
}
.stage-stats__queue {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #1f2d3d;
}
.stage-body {
  flex: 1;
  min-height: 0;
  display: flex;
}
.stage-left {
  width: 244px;
  flex: none;
  padding: 14px;
  overflow-y: auto;
  background: #ffffff;
  border-right: 1px solid #e6edf6;
}
.stage-tip {
  margin-bottom: 12px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #eef6ff;
  border: 1px solid #d6e6fb;
  font-size: 12px;
  line-height: 1.7;
  color: #4a5b70;
}
.stage-tip--plain {
  background: #f7f9fc;
  border-color: #e6edf6;
}
.stage-tip__head {
  position: relative;
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #1f2d3d;
}
.stage-tip__head i {
  color: #2f6fe4;
}
.stage-tip__close {
  position: absolute;
  right: -4px;
  top: 0;
  cursor: pointer;
  color: #9aa8ba;
}
.stage-tip p {
  margin: 0 0 4px;
}
.stage-center {
  flex: 1;
  min-width: 0;
  padding: 14px;
  overflow-y: auto;
  background: #eef2f7;
}
.stage-images {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}
.stage-image {
  width: 100%;
  max-width: 980px;
  padding: 8px;
  border-radius: 10px;
  background: #ffffff;
  box-shadow: 0 2px 10px rgba(15, 35, 70, 0.06);
}
.stage-img-nav {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 8px 14px;
  border-radius: 10px;
  background: #ffffff;
  box-shadow: 0 2px 10px rgba(15, 35, 70, 0.06);
}
.stage-img-nav__info {
  font-size: 13px;
  color: #4a5b70;
}
.stage-image .el-image {
  display: block;
  width: 100%;
}
.stage-image .el-image__inner {
  display: block;
  width: 100%;
  height: auto;
}
.stage-image__cap {
  margin-top: 6px;
  text-align: center;
  font-size: 12px;
  color: #8a97a8;
}
.stage-empty {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #8a97a8;
}
.stage-empty i {
  font-size: 40px;
  color: #c3cfdf;
}
.stage-empty p {
  margin: 0;
  font-size: 15px;
  color: #4a5b70;
}
.stage-empty span {
  font-size: 12px;
}
.stage-right {
  width: 300px;
  flex: none;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 14px;
  overflow-y: auto;
  background: #ffffff;
  border-left: 1px solid #e6edf6;
}
.grade-modes {
  display: flex;
  padding: 3px;
  border-radius: 9px;
  background: #f1f4f9;
}
.grade-mode {
  flex: 1;
  height: 30px;
  border: none;
  border-radius: 7px;
  background: transparent;
  font-size: 13px;
  color: #5b6b82;
  cursor: pointer;
}
.grade-mode.is-active {
  background: #ffffff;
  color: #2f6fe4;
  font-weight: 600;
  box-shadow: 0 1px 4px rgba(15, 35, 70, 0.12);
}
.grade-quick {
  display: flex;
  gap: 8px;
}
.grade-quick .el-button {
  flex: 1;
}
.grade-hint {
  padding: 10px;
  border-radius: 8px;
  background: #f7f9fc;
  font-size: 12px;
  color: #8a97a8;
  text-align: center;
}
.grade-presets {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 6px;
  max-height: 220px;
  overflow-y: auto;
}
.grade-preset {
  height: 32px;
  border: 1px solid #dfe7f2;
  border-radius: 7px;
  background: #ffffff;
  font-size: 13px;
  color: #4a5b70;
  cursor: pointer;
}
.grade-preset:hover {
  border-color: #2f6fe4;
  color: #2f6fe4;
}
.grade-preset.is-active {
  border-color: #2f6fe4;
  background: #2f6fe4;
  color: #ffffff;
}
.grade-steps {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
}
.grade-steps .el-button + .el-button {
  margin-left: 0;
}
.grade-score {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  border: 1px solid #dfe7f2;
  border-radius: 9px;
}
.grade-score__eq {
  font-size: 22px;
  font-weight: 700;
  color: #2f6fe4;
}
.grade-score__input {
  flex: 1;
}
.grade-score__input .el-input__inner {
  height: 42px;
  line-height: 42px;
  border: none;
  font-size: 26px;
  font-weight: 700;
  color: #f56c6c;
  text-align: left;
}
.grade-score__input.is-zero .el-input__inner {
  color: #f56c6c;
}
.grade-score__full {
  font-size: 13px;
  color: #8a97a8;
}
.grade-zero {
  margin-left: 2px;
}
.grade-submit {
  width: 100%;
  height: 44px;
  font-size: 15px;
}
.stage-viewer {
  position: fixed;
  inset: 0;
  z-index: 3000;
  display: flex;
  flex-direction: column;
  background: rgba(12, 22, 38, 0.92);
}
.stage-viewer__bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  color: #ffffff;
  font-size: 14px;
}
.stage-viewer__bar i {
  font-size: 22px;
  cursor: pointer;
}
.stage-viewer__body {
  flex: 1;
  overflow-y: auto;
  padding: 0 20px 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}
.stage-viewer__body img {
  max-width: 1000px;
  width: 100%;
  background: #ffffff;
  border-radius: 8px;
}
.stage-setting {
  font-size: 13px;
  color: #1f2d3d;
}
.stage-setting__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stage-setting__tip {
  margin: 10px 0 0;
  font-size: 12px;
  color: #8a97a8;
}
</style>
