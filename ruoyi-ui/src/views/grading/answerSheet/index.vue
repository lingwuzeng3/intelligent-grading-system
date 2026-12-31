<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="考试科目" prop="examCourseId">
        <el-select v-model="queryParams.examCourseId" placeholder="请选择考试科目" filterable clearable>
          <el-option
            v-for="item in examCourseIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="试卷" prop="paperId">
        <el-select v-model="queryParams.paperId" placeholder="请选择试卷" filterable clearable>
          <el-option
            v-for="item in paperIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="班级" prop="classId">
        <el-select v-model="queryParams.classId" placeholder="请选择班级" filterable clearable>
          <el-option
            v-for="item in classIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="学生" prop="studentId">
        <el-select v-model="queryParams.studentId" placeholder="请选择学生" filterable clearable>
          <el-option
            v-for="item in studentIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="扫描状态" prop="scanStatus">
        <el-select v-model="queryParams.scanStatus" placeholder="请选择扫描状态" clearable>
          <el-option
            v-for="dict in dict.type.scan_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="异常类型" prop="abnormalType">
        <el-select v-model="queryParams.abnormalType" placeholder="请选择异常类型" clearable>
          <el-option
            v-for="dict in dict.type.abnormal_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="扫描时间">
        <el-date-picker v-model="dateRange" style="width: 240px" value-format="yyyy-MM-dd" type="daterange" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期"></el-date-picker>
      </el-form-item>
      <el-form-item label="扫描人" prop="scanUser">
        <el-input
          v-model="queryParams.scanUser"
          style="width: 240px"
          placeholder="请输入扫描人"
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
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['grading:answerSheet:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['grading:answerSheet:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['grading:answerSheet:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-dropdown trigger="click" @command="handleMarkAbnormal" :disabled="multiple">
          <el-button
            type="warning"
            plain
            icon="el-icon-warning-outline"
            size="mini"
            :disabled="multiple"
            v-hasPermi="['grading:answerSheet:edit']"
          >标记异常<i class="el-icon-arrow-down el-icon--right"></i></el-button>
          <el-dropdown-menu slot="dropdown">
            <el-dropdown-item command="1">设为缺考</el-dropdown-item>
            <el-dropdown-item command="2">标记空白卷</el-dropdown-item>
            <el-dropdown-item command="3">标记多涂</el-dropdown-item>
            <el-dropdown-item command="0" divided>清除异常</el-dropdown-item>
          </el-dropdown-menu>
        </el-dropdown>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:answerSheet:export']"
        >导出</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="info"
          plain
          icon="el-icon-camera"
          size="mini"
          @click="handlePhotoUpload()"
          v-hasPermi="['grading:answerSheet:add']"
        >拍照上传</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-printer"
          size="mini"
          @click="handleScannerScan()"
          v-hasPermi="['grading:answerSheet:add']"
        >扫描仪扫描</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="answerSheetList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="55" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="考试科目" align="center" prop="examCourseName" min-width="160" show-overflow-tooltip />
      <el-table-column label="试卷" align="center" prop="paperName" min-width="150" show-overflow-tooltip />
      <el-table-column label="班级" align="center" prop="className" width="110" show-overflow-tooltip />
      <el-table-column label="考生" align="center" width="180">
        <template slot-scope="scope">
          <span v-if="scope.row.studentName">
            {{ scope.row.studentName }}
            <span v-if="scope.row.studentNo" style="color:#909399">（{{ scope.row.studentNo }}）</span>
          </span>
          <span v-else style="color:#f56c6c">未匹配</span>
        </template>
      </el-table-column>
      <el-table-column label="扫描状态" align="center" prop="scanStatus" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.scan_status" :value="scope.row.scanStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="答题卡照片" align="center" min-width="120">
        <template slot-scope="scope">
          <div v-if="imageList(scope.row).length" class="sheet-thumb-wrap">
            <el-image
              class="sheet-thumb"
              :src="imgUrl(imageList(scope.row)[0])"
              :preview-src-list="imageList(scope.row).map(u => imgUrl(u))"
              fit="cover"
            />
            <span class="sheet-thumb-count">共 {{ imageList(scope.row).length }} 张</span>
          </div>
          <span v-else class="sheet-thumb-empty">暂无照片</span>
        </template>
      </el-table-column>
      <el-table-column label="扫描时间" align="center" prop="scanTime" width="155" />
      <el-table-column label="扫描人" align="center" prop="scanUser" width="100" />
      <el-table-column label="异常类型" align="center" prop="abnormalType" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.abnormal_type" :value="scope.row.abnormalType"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <div class="op-col">
            <div class="op-row">
              <el-button
                size="mini"
                type="text"
                icon="el-icon-camera"
                @click="handlePhotoUpload(scope.row)"
                v-hasPermi="['grading:answerSheet:edit']"
              >上传照片</el-button>
              <el-button
                size="mini"
                type="text"
                icon="el-icon-postcard"
                @click="handleAutoMatch(scope.row)"
                v-hasPermi="['grading:answerSheet:edit']"
              >自动匹配</el-button>
              <el-button
                size="mini"
                type="text"
                icon="el-icon-picture"
                @click="handleViewBlocks(scope.row)"
                v-hasPermi="['grading:answerSheet:list']"
              >切割图</el-button>
            </div>
            <div class="op-row">
              <el-button
                size="mini"
                type="text"
                icon="el-icon-document"
                @click="handleRecognize(scope.row)"
                v-hasPermi="['grading:answerSheet:query']"
              >查看选项</el-button>
              <el-button
                size="mini"
                type="text"
                icon="el-icon-view"
                @click="handleViewData(scope.row)"
                v-hasPermi="['grading:answerSheet:query']"
              >详情</el-button>
              <el-tooltip
                v-if="scope.row.scanStatus !== '0'"
                content="已扫描的答题卡不可修改，请删除后重新上传"
                placement="top"
              >
                <el-button
                  size="mini"
                  type="text"
                  icon="el-icon-edit"
                  disabled
                  v-hasPermi="['grading:answerSheet:edit']"
                >修改</el-button>
              </el-tooltip>
              <el-button
                v-else
                size="mini"
                type="text"
                icon="el-icon-edit"
                @click="handleUpdate(scope.row)"
                v-hasPermi="['grading:answerSheet:edit']"
              >修改</el-button>
              <el-button
                size="mini"
                type="text"
                icon="el-icon-delete"
                @click="handleDelete(scope.row)"
                v-hasPermi="['grading:answerSheet:remove']"
              >删除</el-button>
            </div>
          </div>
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

    <!-- 答题卡详情抽屉 -->
    <answersheet-view-drawer ref="answerSheetViewRef" />
    <!-- 添加或修改答题卡对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="720px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="参考记录" prop="stuExamId">
              <el-select v-model="form.stuExamId" placeholder="请选择参考记录" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in stuExamIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学生" prop="studentId">
              <el-select v-model="form.studentId" placeholder="请选择学生" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in studentIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="扫描状态" prop="scanStatus">
              <el-select v-model="form.scanStatus" placeholder="请选择扫描状态">
                <el-option
                  v-for="dict in dict.type.scan_status"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="扫描图片" prop="imageUrl">
              <el-input v-model="form.imageUrl" placeholder="请输入扫描图片" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="图片数量" prop="imageCount">
              <el-input v-model="form.imageCount" placeholder="请输入图片数量" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="扫描时间" prop="scanTime">
              <el-date-picker clearable
                v-model="form.scanTime"
                type="datetime"
                format="yyyy-MM-dd HH:mm"
                value-format="yyyy-MM-dd HH:mm:ss"
                placeholder="请选择扫描时间"
                style="width: 100%">
              </el-date-picker>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="扫描人" prop="scanUser">
              <el-input v-model="form.scanUser" placeholder="请输入扫描人" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 拍照上传答题卡照片对话框 -->
    <el-dialog :title="photoTitle" :visible.sync="photoOpen" width="720px" append-to-body :close-on-click-modal="false">
      <el-form ref="photoForm" :model="photoForm" size="small" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="参考记录" prop="stuExamId">
              <el-select v-model="photoForm.stuExamId" placeholder="请选择参考记录" filterable :disabled="photoMode === 'append' || photoForm.autoMatch" style="width: 100%" @change="handleStuExamChange">
                <el-option v-for="item in filteredStuExamOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学生" prop="studentId">
              <el-select v-model="photoForm.studentId" placeholder="请选择学生" filterable :disabled="photoMode === 'append' || photoForm.autoMatch" style="width: 100%">
                <el-option v-for="item in studentIdOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24" v-if="photoMode === 'add'">
            <el-form-item label="自动匹配">
              <el-checkbox v-model="photoForm.autoMatch">上传后按答题卡上的考号自动匹配学生</el-checkbox>
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="photoMode === 'add' && photoForm.autoMatch">
            <el-form-item label="考试科目">
              <el-select v-model="photoForm.examCourseId" placeholder="请选择考试科目" filterable style="width: 100%">
                <el-option v-for="c in courseOptions" :key="c.value" :label="c.label" :value="c.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>

      <div v-if="photoMatchTip" class="photo-tip warn"><i class="el-icon-warning" /> {{ photoMatchTip }}</div>
      <div class="photo-tip"><i class="el-icon-info" /> 支持手机拍照或从相册选择，可一次上传多张（多页答题卡）；单张不超过 10MB</div>

      <el-upload
        ref="photoUpload"
        list-type="picture-card"
        multiple
        accept="image/*"
        :action="uploadUrl"
        :headers="uploadHeaders"
        :file-list="photoFileList"
        :on-success="handlePhotoSuccess"
        :on-remove="handlePhotoRemove"
        :before-upload="beforePhotoUpload"
      >
        <i class="el-icon-camera" />
      </el-upload>

      <div class="photo-summary">已选 <b>{{ photoUrls.length }}</b> 张照片{{ photoMode === 'append' ? '（保存到该答题卡）' : '' }}</div>

      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="photoLoading" @click="submitPhoto">保 存</el-button>
        <el-button @click="photoOpen = false">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 扫描仪扫描对话框 -->
    <el-dialog title="扫描识别" :visible.sync="scanOpen" width="1240px" top="5vh" append-to-body :close-on-click-modal="false" @closed="handleScanClosed">
      <div class="photo-tip">
        <i class="el-icon-info" />
        选择考试科目后，每进一张纸立即上传识别、按考号匹配学生并更新参考状态，右侧自动跳到最新一页；未匹配的页面在完成后转人工绑定。
      </div>
      <el-form class="scan-param-form" :inline="true" size="small" label-width="70px">
        <el-form-item label="考试科目">
          <el-select v-model="scanForm.examCourseId" placeholder="选择后扫描即按考号自动匹配学生" filterable clearable style="width: 250px" :disabled="scanScanning">
            <el-option v-for="c in courseOptions" :key="c.value" :label="c.label" :value="c.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="设备">
          <el-select v-model="scanDeviceId" style="width: 250px" :disabled="scanScanning">
            <el-option
              v-for="d in scanDevices"
              :key="d.id"
              :label="(d.kind === 'camera' ? '[高拍仪] ' : '[扫描仪] ') + d.name"
              :value="d.id"
            />
            <template slot="empty">
              <p class="scan-empty-tip">未发现设备，请连接扫描仪/高拍仪后点击"刷新设备"</p>
            </template>
          </el-select>
        </el-form-item>
        <el-form-item label="拍摄尺寸">
          <el-select v-model="scanForm.cameraSize" style="width: 130px" :disabled="!isCameraMode || scanScanning">
            <el-option label="自动(最高)" value="auto" />
            <el-option label="1920×1080" value="1920x1080" />
            <el-option label="1600×1200" value="1600x1200" />
            <el-option label="2592×1944" value="2592x1944" />
            <el-option label="3264×2448" value="3264x2448" />
            <el-option label="4000×3000" value="4000x3000" />
          </el-select>
        </el-form-item>
        <el-form-item label="分辨率">
          <el-select v-model="scanForm.dpi" style="width: 90px" :disabled="isCameraMode || scanScanning">
            <el-option :value="200" label="200dpi" />
            <el-option :value="300" label="300dpi" />
            <el-option :value="400" label="400dpi" />
            <el-option :value="600" label="600dpi" />
          </el-select>
        </el-form-item>
        <el-form-item label="色彩">
          <el-select v-model="scanForm.color" style="width: 90px" :disabled="isCameraMode || scanScanning">
            <el-option value="bw" label="黑白" />
            <el-option value="gray" label="灰度" />
            <el-option value="color" label="彩色" />
          </el-select>
        </el-form-item>
        <el-form-item label="进纸">
          <el-select v-model="scanForm.feeder" style="width: 110px" :disabled="isCameraMode || scanScanning">
            <el-option value="adf" label="自动进纸" />
            <el-option value="flatbed" label="平板单张" />
          </el-select>
        </el-form-item>
        <el-form-item label="纸张">
          <el-select v-model="scanForm.paper" style="width: 110px" :disabled="isCameraMode || scanScanning">
            <el-option value="auto" label="自动识别" />
            <el-option value="a4" label="A4" />
            <el-option value="a3" label="A3" />
          </el-select>
        </el-form-item>
        <div class="scan-switch-row">
          <el-form-item label="双面">
            <el-switch v-model="scanForm.duplex" :disabled="isCameraMode || scanScanning || scanForm.feeder === 'flatbed'" />
          </el-form-item>
          <el-form-item label="边扫边识别">
            <el-switch v-model="scanForm.autoRecognize" :disabled="scanScanning" />
          </el-form-item>
        </div>
      </el-form>

      <div v-if="scanForm.autoRecognize && !scanForm.examCourseId" class="scan-warn">
        <i class="el-icon-warning-outline" />
        尚未选择考试科目：现在只会扫描出图，不会上传识别。请先在左上角「考试科目」里选择。
      </div>
      <div class="scan-toolbar">
        <el-button size="mini" type="primary" icon="el-icon-video-play" :loading="scanScanning" :disabled="scanWsStatus !== 'connected'" @click="startScan">{{ isCameraMode ? '拍摄一张' : '开始扫描' }}</el-button>
        <el-button size="mini" type="danger" icon="el-icon-video-pause" :disabled="!scanScanning || isCameraMode" @click="stopScan">停止</el-button>
        <el-button size="mini" icon="el-icon-refresh" :disabled="scanScanning" @click="connectScanWs(true)">刷新设备</el-button>
        <span class="scan-status" :class="'scan-status-' + scanWsStatus">
          <template v-if="scanWsStatus === 'connected'">桥接服务已连接</template>
          <template v-else-if="scanWsStatus === 'connecting'">正在连接桥接服务…</template>
          <template v-else>桥接服务未连接（请先启动 python-service/scanner-bridge/start.bat）</template>
        </span>
        <span class="scan-pages">
          已扫描 <b>{{ scanPages }}</b> 页 · 已匹配 <b>{{ scanMatchedCount }}</b> · 识别完成 <b>{{ scanDoneCount }}</b>
        </span>
      </div>

      <div class="scan-body">
        <div class="scan-list-pane">
          <el-table
            :data="scanGroups"
            height="500"
            size="mini"
            border
            :row-class-name="scanRowClass"
            empty-text="放好答题卡后点「开始扫描」，这里会逐张出现识别结果"
            @row-click="focusScanPage"
          >
            <el-table-column label="张" width="46" align="center">
              <template #default="{ row }">{{ row.sheetNo }}</template>
            </el-table-column>
            <el-table-column label="考号" width="92" align="center">
              <template #default="{ row }">{{ row.studentNo || '—' }}</template>
            </el-table-column>
            <el-table-column label="学生" min-width="88" show-overflow-tooltip>
              <template #default="{ row }">{{ row.studentName || '—' }}</template>
            </el-table-column>
            <el-table-column label="面" width="52" align="center">
              <template #default="{ row }">
                <span class="scan-side-tag">{{ row.images.length > 1 ? '正反' : '单面' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="86" align="center">
              <template #default="{ row }">
                <el-tag size="mini" :type="scanStatusType(row)">{{ row.statusText || '待处理' }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div v-loading="scanUploading" class="scan-preview-pane" element-loading-text="正在上传扫描图片…">
          <div v-if="activeScanGroup" class="scan-preview-imgs">
            <div v-for="img in activeScanGroup.images" :key="img.uid" class="scan-preview-cell">
              <el-image
                :src="img.url"
                :preview-src-list="activeScanGroup.images.map(i => i.url)"
                fit="contain"
                class="scan-preview-img"
              />
              <span class="scan-preview-label">第 {{ activeScanGroup.sheetNo }} 张 · {{ img.side || '单面' }}</span>
            </div>
          </div>
          <el-empty v-else description="暂无扫描图像" :image-size="70" />
          <div v-if="activeScanGroup" class="scan-preview-bar">
            <span>第 <b>{{ activeScanGroup.sheetNo }}</b> 张 / 共 <b>{{ scanGroups.length }}</b> 张 · 自动跳到最新，点图可放大查看细节</span>
            <span>
              <el-button size="mini" icon="el-icon-arrow-left" :disabled="activeScanIndex <= 0" @click.stop="stepScanPage(-1)">上一张</el-button>
              <el-button size="mini" :disabled="activeScanIndex >= scanGroups.length - 1" @click.stop="stepScanPage(1)">下一张<i class="el-icon-arrow-right el-icon--right" /></el-button>
            </span>
          </div>
        </div>
      </div>

      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="scanUploading" :disabled="scanImages.length === 0 || scanScanning" @click="submitScan">
          {{ scanAutoMode ? '完 成' : '完成，上传并继续' }}
        </el-button>
        <el-button @click="scanOpen = false">关 闭</el-button>
      </div>
    </el-dialog>

    <!-- 查看选项（已保存的识别判分结果） -->
    <el-dialog title="查看选项" :visible.sync="recognizeOpen" width="760px" append-to-body :close-on-click-modal="false">
      <div v-loading="recognizeLoading" class="recognize-body">
        <div v-if="recognizeHistoryTip" class="recognize-history-tip">
          <i class="el-icon-info" /> 下面是扫描时已识别保存的选项与判分结果，无需再次识别。
        </div>
        <div v-if="!recognizeResult.failed" class="recognize-summary">
          <span class="r-item">识别 <b>{{ recognizeResult.recognizedCount || 0 }}</b> 题</span>
          <span class="r-item">答对 <b>{{ recognizeResult.correctCount || 0 }}</b> 题</span>
          <span class="r-item">客观题得分 <b>{{ recognizeResult.objectiveScore || 0 }}</b> 分</span>
          <span
            v-if="recognizeResult.smartEnabled !== undefined"
            class="r-item r-mode"
            :class="recognizeResult.smartEnabled ? 'r-mode-auto' : 'r-mode-manual'"
          >{{ recognizeResult.smartEnabled ? '智能阅卷模式' : '人工阅卷模式（OCR已关闭）' }}</span>
        </div>
        <el-alert
          v-if="recognizeResult.warnings && recognizeResult.warnings.length"
          type="warning"
          :closable="false"
          show-icon
          title="识别提示"
        >
          <div v-for="(w, i) in recognizeResult.warnings" :key="i">{{ w }}</div>
        </el-alert>
        <div v-if="recognizeResult.failed" class="recognize-failed">
          <i class="el-icon-warning-outline" />
          <div>
            <p class="rf-title">本次识别未完成，没有可用的判分结果</p>
            <p class="rf-tip">按上方提示修复照片或模板后，重新上传照片让系统自动识别。</p>
          </div>
        </div>
        <el-table v-if="!recognizeResult.failed" :data="recognizeResult.details || []" border size="mini" max-height="420">
          <el-table-column label="题号" prop="questionNo" width="70" align="center" />
          <el-table-column label="学生答案" prop="answer" align="center" width="110" />
          <el-table-column label="正确答案" prop="standardAnswer" align="center" width="110" />
          <el-table-column label="得分" prop="score" align="center" width="70" />
          <el-table-column label="置信度" align="center" width="90">
            <template slot-scope="scope">
              {{ scope.row.confidence }}
            </template>
          </el-table-column>
          <el-table-column label="对错" align="center">
            <template slot-scope="scope">
              <el-tag :type="scope.row.isCorrect === '1' ? 'success' : 'danger'" size="mini">{{ scope.row.isCorrect === '1' ? '正确' : '错误' }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="!recognizeResult.failed" class="recognize-tip">
          <i class="el-icon-info" /> 识别结果已写入「扫描识别结果」页，低置信度题目建议人工复核。若识别有误，请在「扫描识别结果」页直接修改答案。
        </div>
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="recognizeOpen = false">关 闭</el-button>
      </div>
    </el-dialog>

    <!-- 考号自动匹配对话框 -->
    <el-dialog title="按考号自动匹配学生" :visible.sync="matchOpen" width="560px" append-to-body :close-on-click-modal="false">
      <el-form size="small" label-width="90px">
        <el-form-item label="考试科目">
          <el-select v-model="matchForm.examCourseId" placeholder="请选择考试科目" filterable style="width: 100%">
            <el-option v-for="c in courseOptions" :key="c.value" :label="c.label" :value="c.value" />
          </el-select>
        </el-form-item>
        <div class="photo-tip">
          <i class="el-icon-info" /> 将识别答题卡上的考号区/条码区文字，与该科目的参考记录比对后自动绑定学生。需先在【答题卡模板】中标注考号区或条码区，并配置 OCR 密钥。
        </div>
        <div v-if="matchResult" class="match-result">
          <p>识别文本：{{ matchResult.recognizedText || '（无）' }}</p>
          <p>候选考号：{{ (matchResult.candidates || []).join(' / ') || '（无）' }}</p>
          <p :class="matchResult.matched ? 'match-ok' : 'match-fail'">{{ matchResult.message }}</p>
        </div>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="matchLoading" @click="submitMatch">开始匹配</el-button>
        <el-button @click="matchOpen = false">关 闭</el-button>
      </div>
    </el-dialog>

    <!-- 主观题题块切割图 -->
    <el-dialog title="主观题切割图" :visible.sync="blockOpen" width="1000px" append-to-body>
      <div v-loading="blockLoading">
        <div class="block-tip-line">
          按答题卡模板标注的题块坐标裁剪主观题作答区；阅卷端只看到这些单题图，不接触整卷与考生信息。
        </div>
        <div v-if="blockImages.length === 0" class="block-empty">暂无切割图，扫描完成并识别后会自动生成</div>
        <div v-else class="block-list">
          <div v-for="img in blockImages" :key="img.blockId" class="block-item">
            <el-image :src="imgUrl(img.imageUrl)" :preview-src-list="blockPreviewImages" fit="contain" />
            <div class="block-caption">第 {{ img.blockNo }} 题 · {{ img.fullScore }} 分</div>
          </div>
        </div>
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="blockOpen = false">关 闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listAnswerSheet, getAnswerSheet, delAnswerSheet, addAnswerSheet, updateAnswerSheet, recognizeAnswerSheetAsync, getRecognizeStatus, getRecognizeResult, matchAnswerSheet, scanCreateSheet, markAnswerSheetAbnormal } from "@/api/grading/answerSheet"
import { listStudentExam } from "@/api/grading/studentExam"
import { listExamCourse } from "@/api/grading/examCourse"
import { listExam } from "@/api/grading/exam"
import { listStudent } from "@/api/grading/student"
import { listSheetBlock, cutSheet } from "@/api/grading/sheetBlock"
import { listPaper } from "@/api/grading/paper"
import { listClass } from "@/api/grading/class"
import { getToken } from "@/utils/auth"
import { resolveAssetUrl } from "@/utils/assetUrl"
import axios from "axios"
import XdAnswerSheetViewDrawer from "./view"

export default {
  name: "XdAnswerSheet",
  components: { 'answersheet-view-drawer': XdAnswerSheetViewDrawer },
  dicts: ['scan_status', 'abnormal_type'],
  data() {
    return {
      // 遮罩层
      loading: true,
      // 选中数组
      ids: [],
      // 非单个禁用
      single: true,
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // 总条数
      total: 0,
      // 答题卡表格数据
      answerSheetList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // studentId 下拉选项
      studentIdOptions: [],
      // 考试科目下拉选项
      examCourseIdOptions: [],
      // 试卷下拉选项
      paperIdOptions: [],
      // 班级下拉选项
      classIdOptions: [],
      // 参考记录原始信息（用于自动带出学生）
      stuExamRows: [],
      // 未删除的考试科目ID（过滤参考记录中已删除科目的残留数据）
      activeCourseIds: [],
      // 科目过滤是否已就绪（接口失败时不做过滤，避免下拉为空）
      courseFilterReady: false,
      // 图片访问前缀
      baseApi: process.env.VUE_APP_BASE_API,
      // 上传地址与请求头
      uploadUrl: process.env.VUE_APP_BASE_API + "/common/upload",
      uploadHeaders: { Authorization: "Bearer " + getToken() },
      // 拍照上传
      photoOpen: false,
      photoMode: "add",
      photoTitle: "拍照上传答题卡",
      photoLoading: false,
      photoForm: { sheetId: null, stuExamId: null, studentId: null, autoMatch: false, examCourseId: null },
      // 人工绑定时的科目过滤与自动匹配失败原因
      photoFilterCourseId: null,
      photoMatchTip: "",
      photoFileList: [],
      // 已上传（含原有）的照片地址
      photoUrls: [],
      // uid -> 照片地址，用于移除时定位
      photoUrlMap: {},
      // 扫描仪扫描
      scanOpen: false,
      scanWs: null,
      scanWsStatus: "idle", // idle | connecting | connected
      scanDevices: [],
      scanDeviceId: "",
      scanForm: { dpi: 300, color: "bw", duplex: true, feeder: "adf", paper: "auto", cameraSize: "auto", autoRecognize: true, examCourseId: null },
      scanImages: [],
      // 边扫边识别的处理队列：逐页串行上传/建卡/识别，避免并发压垮后端
      scanQueue: [],
      scanQueueRunning: false,
      scanScanning: false,
      scanUploading: false,
      scanPages: 0,
      // 右侧大图当前展示的“张”（双面时一张含正反两面），新页到达时自动跳过去
      activeScanKey: "",
      // 识别判分结果
      recognizeOpen: false,
      recognizeLoading: false,
      recognizeResult: {},
      // true 表示展示的是已保存结果，未重新计算
      recognizeHistoryTip: false,
      // 题块切割图预览
      blockOpen: false,
      blockLoading: false,
      blockSheetId: null,
      blockImages: [],
      blockAutoCutSheetId: null,
      // 考号自动匹配
      matchOpen: false,
      matchLoading: false,
      matchForm: { sheetId: null, examCourseId: null },
      matchResult: null,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        stuExamId: null,
        examCourseId: null,
        paperId: null,
        classId: null,
        studentId: null,
        scanStatus: null,
        abnormalType: null,
        imageUrl: null,
        scanUser: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        stuExamId: [
          { required: true, message: "参考记录不能为空", trigger: "change" }
        ],
        studentId: [
          { required: true, message: "学生不能为空", trigger: "change" }
        ],
        scanStatus: [
          { required: true, message: "扫描状态不能为空", trigger: "change" }
        ]
      }
    }
  },
  computed: {
    /** 当前选中的扫描设备 */
    currentScanDevice() {
      return this.scanDevices.find(d => d.id === this.scanDeviceId) || null
    },
    /** 切割图大图预览列表 */
    blockPreviewImages() {
      return this.blockImages.map(img => this.imgUrl(img.imageUrl))
    },
    /** 参考记录选项（排除已删除考试/科目下的残留参考记录） */
    stuExamIdOptions() {
      const rows = this.stuExamRows || []
      const activeIds = this.activeCourseIds
      const visibleRows = this.courseFilterReady
        ? rows.filter(o => activeIds.includes(o.examCourseId))
        : rows
      return visibleRows.map(o => ({
        value: o.stuExamId,
        label: (o.examCourseName ? o.examCourseName + ' · ' : '') + `座位号 ${o.seatNo}` + (o.studentNo ? `（${o.studentNo}）` : '')
      }))
    },
    /** 考试科目选项（取自参考记录，用于考号自动匹配；排除已删除科目） */
    courseOptions() {
      const seen = {}
      const list = []
      const activeIds = this.activeCourseIds
      const rows = this.stuExamRows || []
      rows.forEach(r => {
        if (!r.examCourseId || seen[r.examCourseId]) return
        if (this.courseFilterReady && !activeIds.includes(r.examCourseId)) return
        seen[r.examCourseId] = true
        list.push({ value: r.examCourseId, label: r.examCourseName || ('考试科目 ' + r.examCourseId) })
      })
      return list
    },
    /** 是否高拍仪/摄像头模式 */
    isCameraMode() {
      return !!this.currentScanDevice && this.currentScanDevice.kind === "camera"
    },
    /** 扫描模式：开启边扫边识别且已选考试科目时，逐页自动建卡识别 */
    scanAutoMode() {
      return !!(this.scanForm.autoRecognize && this.scanForm.examCourseId)
    },
    scanMatchedCount() {
      return this.scanGroups.filter(g => g.sheetId).length
    },
    scanDoneCount() {
      return this.scanGroups.filter(g => g.status === "done").length
    },
    /** 右侧大图当前展示的张 */
    activeScanGroup() {
      const list = this.scanGroups
      if (!list.length) return null
      return list.find(g => g.key === this.activeScanKey) || list[list.length - 1]
    },
    activeScanIndex() {
      return this.scanGroups.indexOf(this.activeScanGroup)
    },
    /** 按“张”聚合：双面时正反两页属于同一张答题卡 */
    scanGroups() {
      const groups = []
      const byKey = {}
      const rank = { done: 1, uploading: 2, recognizing: 3, unmatched: 4, error: 5 }
      this.scanImages.forEach(img => {
        let g = byKey[img.sheetNo]
        if (!g) {
          g = {
            key: img.sheetNo,
            sheetNo: img.sheetNo,
            page: img.page,
            images: [],
            status: "",
            statusText: "",
            studentNo: "",
            studentName: "",
            sheetId: null,
            tip: ""
          }
          byKey[img.sheetNo] = g
          groups.push(g)
        }
        g.images.push(img)
        if (img.studentNo) g.studentNo = img.studentNo
        if (img.studentName) g.studentName = img.studentName
        if (img.sheetId) g.sheetId = img.sheetId
        if (!g.status || (rank[img.status] || 0) > (rank[g.status] || 0)) {
          g.status = img.status || g.status
          g.statusText = img.statusText || g.statusText
          g.tip = img.tip || g.tip
        }
      })
      return groups
    },
    /** 人工绑定时，参考记录按扫描时选择的考试科目过滤 */
    filteredStuExamOptions() {
      if (!this.photoFilterCourseId) return this.stuExamIdOptions
      const ids = new Set(this.stuExamRows.filter(r => r.examCourseId === this.photoFilterCourseId).map(r => r.stuExamId))
      return this.stuExamIdOptions.filter(o => ids.has(o.value))
    }
  },
  watch: {
    courseFilterReady() {
      this.clearInvalidStuExam()
    },
    activeCourseIds() {
      this.clearInvalidStuExam()
    }
  },
  created() {
    this.getList()
    this.loadOptions()
  },
  methods: {
    /** 清理已删除考试/科目对应的失效参考记录选中值 */
    clearInvalidStuExam() {
      const valid = val => this.stuExamIdOptions.some(o => o.value === val)
      if (this.queryParams.stuExamId && !valid(this.queryParams.stuExamId)) this.queryParams.stuExamId = null
      if (this.form.stuExamId && !valid(this.form.stuExamId)) this.form.stuExamId = null
      if (this.photoForm.stuExamId && !valid(this.photoForm.stuExamId)) this.photoForm.stuExamId = null
    },
    /** 加载下拉选项数据 */
    loadOptions() {
      Promise.all([
        listExam({ pageNum: 1, pageSize: 1000 }),
        listExamCourse({ pageNum: 1, pageSize: 1000 })
      ]).then(([examRes, courseRes]) => {
        const examIds = new Set((examRes.rows || []).map(o => o.examId))
        const activeCourses = (courseRes.rows || []).filter(o => examIds.has(o.examId))
        this.activeCourseIds = activeCourses.map(o => o.examCourseId)
        this.examCourseIdOptions = activeCourses.map(o => ({
          value: o.examCourseId,
          label: (o.examName ? o.examName + ' · ' : '') + (o.courseName || '科目' + o.examCourseId)
        }))
        this.courseFilterReady = true
      }).catch(() => { this.courseFilterReady = false }).then(() => {
        listStudentExam({ pageNum: 1, pageSize: 1000 }).then(res => {
          this.stuExamRows = res.rows || []
          if (this.open && !this.form.sheetId && this.stuExamIdOptions.length) this.form.stuExamId = this.stuExamIdOptions[0].value
        })
      })
      listStudent({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.studentIdOptions = (res.rows || []).map(o => ({
          value: o.studentId,
          label: o.studentNo ? `${o.realName}（${o.studentNo}）` : String(o.realName)
        }))
        if (this.open && !this.form.sheetId && this.studentIdOptions.length) this.form.studentId = this.studentIdOptions[0].value
      })
      listPaper({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.paperIdOptions = (res.rows || []).map(o => ({
          value: o.paperId,
          label: o.paperName || ('试卷' + o.paperId)
        }))
      })
      listClass({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.classIdOptions = (res.rows || []).map(o => ({
          value: o.classId,
          label: o.className || ('班级' + o.classId)
        }))
      })
    },
    /** 查询答题卡列表 */
    getList() {
      this.loading = true
      listAnswerSheet(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.answerSheetList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    // 取消按钮
    cancel() {
      this.open = false
      this.reset()
    },
    // 表单重置
    reset() {
      this.form = {
        sheetId: null,
        stuExamId: null,
        studentId: null,
        scanStatus: null,
        imageUrl: null,
        imageCount: null,
        scanTime: null,
        scanUser: null,
        delFlag: "0",
        createBy: null,
        createTime: null,
        updateBy: null,
        updateTime: null
      }
      this.resetForm("form")
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.dateRange = []
      this.resetForm("queryForm")
      this.handleQuery()
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.sheetId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 批量标记异常卷 */
    handleMarkAbnormal(command) {
      const sheetIds = this.ids
      if (!sheetIds.length) {
        return this.$modal.msgWarning('请先勾选答题卡')
      }
      const labels = { '0': '清除异常', '1': '设为缺考', '2': '标记空白卷', '3': '标记多涂' }
      const tip = command === '0' ? '' : '将清除这些答题卡已有的识别明细与主观题评分。'
      this.$modal.confirm('确认对选中的 ' + sheetIds.length + ' 张答题卡执行「' + labels[command] + '」？' + tip).then(() => {
        return markAnswerSheetAbnormal(sheetIds, command)
      }).then(() => {
        this.$modal.msgSuccess('操作成功')
        this.getList()
      }).catch(() => {})
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加答题卡"
      // 新增时下拉框默认选中第一项
      this.$nextTick(() => {
        if (this.stuExamIdOptions && this.stuExamIdOptions.length) this.form.stuExamId = this.stuExamIdOptions[0].value
        if (this.studentIdOptions && this.studentIdOptions.length) this.form.studentId = this.studentIdOptions[0].value
        const scanStatusDict = (this.dict && this.dict.type && this.dict.type.scan_status) || []
        if (scanStatusDict.length) this.form.scanStatus = scanStatusDict[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      const sheetId = (row && row.sheetId) || (this.ids.length === 1 ? this.ids[0] : null)
      if (!sheetId) {
        this.$modal.msgWarning('请先选择一条答题卡记录')
        return
      }
      this.reset()
      getAnswerSheet(sheetId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改答题卡"
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.sheetId != null) {
            updateAnswerSheet(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addAnswerSheet(this.form).then(response => {
              this.$modal.msgSuccess("新增成功")
              this.open = false
              this.getList()
            })
          }
        }
      })
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const sheetIds = (row && row.sheetId) || this.ids
      if (!sheetIds || (Array.isArray(sheetIds) && !sheetIds.length)) {
        this.$modal.msgWarning('请先选择要删除的答题卡')
        return
      }
      this.$modal.confirm('是否删除该数据').then(function() {
        return delAnswerSheet(sheetIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      if (!row || !row.sheetId) {
        this.$modal.msgWarning('答题卡信息不完整，请刷新列表后重试')
        return
      }
      this.$refs["answerSheetViewRef"].open(row.sheetId)
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/answerSheet/export', {
        ...this.queryParams
      }, '答题卡数据.xlsx')
    },
    /** 解析照片地址（多张以逗号分隔） */
    imageList(row) {
      if (!row || !row.imageUrl) return []
      return String(row.imageUrl).split(',').map(s => s.trim()).filter(Boolean)
    },
    /** 统一处理图片访问地址（兼容绝对地址与相对地址） */
    imgUrl(url) {
      return resolveAssetUrl(url, this.baseApi)
    },
    /** 保存前统一为相对地址，避免环境变化导致失效 */
    normalizeUrl(url) {
      return String(url).replace(/^https?:\/\/[^/]+\//, '/')
    },
    /** 参考记录变化时自动带出学生 */
    handleStuExamChange(stuExamId) {
      const row = this.stuExamRows.find(o => o.stuExamId === stuExamId)
      if (row && row.studentId) {
        this.photoForm.studentId = row.studentId
      }
    },
    /** 由参考记录反查考试科目，自动识别时用于定位答题卡模板 */
    resolveExamCourseId(stuExamId) {
      const row = this.stuExamRows.find(o => o.stuExamId === stuExamId)
      return row && row.examCourseId ? row.examCourseId : undefined
    },
    /** 拍照上传按钮操作：无参为新建，有参为追加到已有答题卡 */
    handlePhotoUpload(row) {
      this.photoFileList = []
      this.photoUrls = []
      this.photoUrlMap = {}
      this.photoFilterCourseId = null
      this.photoMatchTip = ""
      if (row && row.sheetId) {
        this.photoMode = "append"
        this.photoTitle = "上传照片（追加）"
        this.photoForm = { sheetId: row.sheetId, stuExamId: row.stuExamId, studentId: row.studentId, autoMatch: false, examCourseId: null }
        this.imageList(row).forEach((url, idx) => {
          const uid = 'old-' + Date.now() + '-' + idx
          this.photoUrlMap[uid] = url
          this.photoUrls.push(url)
          this.photoFileList.push({ name: `照片${idx + 1}`, url: this.imgUrl(url), uid: uid })
        })
      } else {
        this.photoMode = "add"
        this.photoTitle = "拍照上传答题卡"
        this.photoForm = { sheetId: null, stuExamId: null, studentId: null, autoMatch: false, examCourseId: null }
      }
      this.photoOpen = true
    },
    /** 上传前校验 */
    beforePhotoUpload(file) {
      const isImage = file.type.indexOf('image/') === 0
      const isLt10M = file.size / 1024 / 1024 < 10
      if (!isImage) {
        this.$modal.msgError('只能上传图片文件')
        return false
      }
      if (!isLt10M) {
        this.$modal.msgError('单张照片不能超过 10MB')
        return false
      }
      return true
    },
    /** 上传成功 */
    handlePhotoSuccess(res, file) {
      if (res.code !== 200) {
        this.$modal.msgError(res.msg || '上传失败')
        return
      }
      const url = this.normalizeUrl(res.url || res.fileName)
      if (!url) return
      this.photoUrlMap[file.uid] = url
      if (this.photoUrls.indexOf(url) < 0) {
        this.photoUrls.push(url)
      }
    },
    /** 移除照片 */
    handlePhotoRemove(file) {
      const url = this.photoUrlMap[file.uid]
      if (url) {
        this.photoUrls = this.photoUrls.filter(u => u !== url)
        delete this.photoUrlMap[file.uid]
      }
    },
    /** 保存照片 */
    submitPhoto() {
      const urls = this.photoUrls.filter(Boolean)
      if (urls.length === 0) {
        this.$modal.msgWarning('请先拍摄或选择照片')
        return
      }
      const autoMatch = this.photoMode === 'add' && this.photoForm.autoMatch
      if (autoMatch && !this.photoForm.examCourseId) {
        this.$modal.msgWarning('按考号自动匹配需要先选择考试科目')
        return
      }
      if (this.photoMode === 'add' && !autoMatch && (!this.photoForm.stuExamId || !this.photoForm.studentId)) {
        this.$modal.msgWarning('请先选择参考记录与学生，或勾选「上传后按考号自动匹配」')
        return
      }
      const now = this.parseTime(new Date())
      const payload = {
        imageUrl: urls.join(','),
        imageCount: urls.length,
        scanStatus: '1',
        scanTime: now,
        scanUser: (this.$store.state.user && this.$store.state.user.name) || ''
      }
      this.photoLoading = true
      const req = autoMatch
        ? scanCreateSheet({ imageUrl: urls.join(','), examCourseId: this.photoForm.examCourseId })
        : (this.photoMode === 'append'
            ? updateAnswerSheet({ sheetId: this.photoForm.sheetId, ...payload })
            : addAnswerSheet({ stuExamId: this.photoForm.stuExamId, studentId: this.photoForm.studentId, ...payload }))
      req.then(res => {
        if (autoMatch) {
          // 识别考号匹配成功才建卡，未匹配时照片已在服务器，可改用手动选择参考记录重传
          const data = (res && res.data) || {}
          if (data.created && data.sheetId) {
            this.$modal.msgSuccess('上传成功，' + (data.message || '已匹配学生并建卡'))
            // 建卡成功后延迟 1 秒关闭弹窗，再自动识别客观题并切割题块
            setTimeout(() => { this.photoOpen = false }, 1000)
            setTimeout(() => { this.startRecognize(data.sheetId, this.photoForm.examCourseId, true) }, 1200)
          } else {
            this.$modal.msgWarning('照片已上传，但' + (data.message || '未匹配到学生，未生成答题卡'))
          }
          return
        }
        this.$modal.msgSuccess(this.photoMode === 'append' ? '照片上传成功' : '答题卡上传成功')
        // 追加照片用原答题卡；新建答题卡用后端返回的主键，随后自动识别并切割
        const sheetId = this.photoMode === 'append' ? this.photoForm.sheetId : ((res && res.sheetId) || null)
        if (sheetId) {
          setTimeout(() => { this.startRecognize(sheetId, this.resolveExamCourseId(this.photoForm.stuExamId), true) }, 1200)
        }
        setTimeout(() => { this.photoOpen = false }, 1000)
      }).finally(() => {
        this.photoLoading = false
        this.getList()
      })
    },
    /** 扫描仪扫描：跳转到独立的扫描识别页面 */
    handleScannerScan() {
      this.$router.push("/grading/scanWorkspace")
    },
    /** 连接扫描桥接服务 ws://127.0.0.1:9090/scan */
    connectScanWs(keepImages) {
      if (this.scanWs) {
        try { this.scanWs.onclose = null; this.scanWs.close() } catch (e) {}
        this.scanWs = null
      }
      if (!keepImages) {
        this.scanImages = []
        this.scanQueue = []
        this.scanQueueRunning = false
        this.scanPages = 0
        this.activeScanKey = ""
      }
      this.scanWsStatus = "connecting"
      try {
        const ws = new WebSocket("ws://127.0.0.1:9090/scan")
        ws.onopen = () => {
          this.scanWsStatus = "connected"
          ws.send(JSON.stringify({ type: "list" }))
        }
        ws.onmessage = (ev) => this.handleScanMessage(ev)
        ws.onerror = () => {
          if (this.scanWsStatus !== "connected") {
            this.scanWsStatus = "idle"
          }
        }
        ws.onclose = () => {
          if (this.scanWs === ws) {
            this.scanWs = null
            this.scanWsStatus = "idle"
            this.scanScanning = false
          }
        }
        this.scanWs = ws
      } catch (e) {
        this.scanWsStatus = "idle"
      }
    },
    /** 处理桥接服务消息 */
    handleScanMessage(ev) {
      let msg
      try { msg = JSON.parse(ev.data) } catch (e) { return }
      switch (msg.type) {
        case "devices":
          this.scanDevices = msg.list || []
          if (this.scanDevices.length > 0 && !this.scanDevices.find(d => d.id === this.scanDeviceId)) {
            this.scanDeviceId = this.scanDevices[0].id
          }
          break
        case "opened":
          if (this.scanWs && this.scanWs.readyState === WebSocket.OPEN) {
            this.scanWs.send(JSON.stringify({ type: "scan" }))
          }
          break
        case "image": {
          // 双面扫描时驱动按“正面、反面、正面、反面”出图，两张算同一张答题卡
          const duplex = !!this.scanForm.duplex && this.scanForm.feeder !== "flatbed"
          const sheetNo = duplex ? Math.ceil(msg.page / 2) : msg.page
          const img = {
            uid: "scan-" + Date.now() + "-" + this.scanImages.length,
            page: msg.page,
            sheetNo,
            side: duplex ? (msg.page % 2 === 1 ? "正面" : "反面") : "",
            url: "data:image/jpeg;base64," + msg.data,
            imageUrl: "",
            sheetId: null,
            studentNo: "",
            studentName: "",
            status: "",
            statusText: "",
            tip: ""
          }
          this.scanImages.push(img)
          this.scanPages = this.scanImages.length
          // 直接跳转下一张：新页到达即切到该张
          this.activeScanKey = sheetNo
          if (this.scanAutoMode) {
            // 双面要等正反两面都到齐再一起建卡；单面每张立即处理
            if (!duplex || this.scanImages.filter(i => i.sheetNo === sheetNo).length >= 2) {
              this.enqueueScanSheet(sheetNo)
            }
          }
          break
        }
        case "done":
          this.scanScanning = false
          // 双面最后一张可能只有正面（纸少一面），扫完补交
          if (this.scanAutoMode) this.flushScanTail()
          if (msg.pages > 0) {
            this.$modal.msgSuccess("扫描完成，共 " + msg.pages + " 页")
          } else {
            this.$modal.msgWarning("未扫描到页面")
          }
          break
        case "stopped":
          this.scanScanning = false
          if (this.scanAutoMode) this.flushScanTail()
          this.$modal.msgSuccess("已停止扫描")
          break
        case "stop-ack":
          break
        case "error":
          this.scanScanning = false
          this.$modal.msgError(msg.message || "扫描失败")
          break
      }
    },
    /** 点击左侧结果行：右侧切到该张 */
    focusScanPage(row) {
      if (row && row.key) this.activeScanKey = row.key
    },
    /** 上一张 / 下一张 */
    stepScanPage(step) {
      const idx = this.activeScanIndex + step
      if (idx < 0 || idx >= this.scanGroups.length) return
      this.activeScanKey = this.scanGroups[idx].key
    },
    /** 每张状态对应的标签样式 */
    scanStatusType(row) {
      switch (row.status) {
        case "done": return "success"
        case "error": return "danger"
        case "unmatched": return "info"
        case "uploading":
        case "recognizing": return "warning"
        default: return "info"
      }
    },
    /** 左侧表格高亮当前预览的张 */
    scanRowClass({ row }) {
      return row.key === this.activeScanKey ? "scan-row-active" : ""
    },
    /** 把一张（双面含正反两页）加入处理队列，串行执行保证顺序 */
    enqueueScanSheet(sheetNo) {
      const images = this.scanImages.filter(i => i.sheetNo === sheetNo)
      if (!images.length || images.some(i => i.status)) return
      images.forEach(i => {
        i.status = "uploading"
        i.statusText = "上传中"
      })
      this.scanQueue.push({ sheetNo, images })
      this.runScanQueue()
    },
    /** 扫描结束时补交还没排队的张（例如双面只剩正面） */
    flushScanTail() {
      this.scanImages
        .filter(i => !i.status)
        .map(i => i.sheetNo)
        .filter((v, i, arr) => arr.indexOf(v) === i)
        .forEach(sheetNo => this.enqueueScanSheet(sheetNo))
    },
    /** 串行取出队列中的张处理 */
    runScanQueue() {
      if (this.scanQueueRunning) return
      const task = this.scanQueue.shift()
      if (!task) return
      this.scanQueueRunning = true
      this.processScanSheet(task).then(() => {
        this.scanQueueRunning = false
        this.runScanQueue()
      })
    },
    /** 一张答题卡的处理：逐面上传 → 按考号建卡匹配学生 → 异步识别判分 */
    processScanSheet(task) {
      return new Promise(resolve => {
        const images = task.images
        const urls = []
        const finishFail = (text) => {
          images.forEach(i => {
            i.status = "error"
            i.statusText = "处理失败"
            i.tip = text
          })
          resolve()
        }
        const uploadNext = (idx) => {
          if (idx >= images.length) {
            if (!urls.length) {
              finishFail("图片上传失败")
              return
            }
            images.forEach(i => { i.statusText = "匹配中" })
            scanCreateSheet({ imageUrl: urls.join(","), examCourseId: this.scanForm.examCourseId })
              .then(res => {
                const data = (res && res.data) || {}
                if (!data.matched || !data.sheetId) {
                  images.forEach(i => {
                    i.status = "unmatched"
                    i.statusText = "未匹配"
                    i.tip = data.message || "未按考号匹配到学生"
                  })
                  resolve()
                  return
                }
                const stuExam = this.stuExamRows.find(o => o.stuExamId === data.stuExamId)
                images.forEach(i => {
                  i.sheetId = data.sheetId
                  i.studentNo = data.studentNo || data.seatNo || ""
                  i.studentName = stuExam ? (stuExam.studentName || stuExam.realName || "") : ""
                  i.status = "recognizing"
                  i.statusText = "识别中"
                })
                resolve()
                // 识别在后台异步进行，不阻塞下一张
                this.startRecognize(data.sheetId, this.scanForm.examCourseId, true, true)
              })
              .catch(err => finishFail((err && (err.msg || err.message)) || "建卡失败"))
            return
          }
          const img = images[idx]
          const b64 = String(img.url || "").split(",")[1]
          if (!b64) {
            finishFail("图片无效")
            return
          }
          const fd = new FormData()
          fd.append("file", this.scanDataToFile(b64, `扫描页${img.page}.jpg`))
          axios.post(this.uploadUrl, fd, {
            headers: { ...this.uploadHeaders, "Content-Type": "multipart/form-data" },
            timeout: 60000
          }).then(res => {
            const body = res.data || {}
            if (body.code !== 200 || !(body.url || body.fileName)) {
              throw new Error(body.msg || "图片上传失败")
            }
            img.imageUrl = this.normalizeUrl(body.url || body.fileName)
            urls.push(img.imageUrl)
            uploadNext(idx + 1)
          }).catch(err => finishFail((err && (err.msg || err.message)) || "图片上传失败"))
        }
        uploadNext(0)
      })
    },
    /** 边扫边识别：识别结束后把状态写回对应结果行（silent 模式下替代全局弹窗提示） */
    finishScanPage(sheetId, ok, text) {
      this.scanImages
        .filter(i => i.sheetId === sheetId)
        .forEach(i => {
          i.status = ok ? "done" : "error"
          i.statusText = text || (ok ? "已完成" : "识别失败")
        })
    },
    /** 开始扫描 */
    startScan() {
      if (!this.scanWs || this.scanWs.readyState !== WebSocket.OPEN) {
        this.$modal.msgError("桥接服务未连接，请先启动 python-service/scanner-bridge/start.bat")
        return
      }
      const dev = this.currentScanDevice
      if (!dev) {
        this.$modal.msgWarning("请先选择设备")
        return
      }
      this.scanScanning = true
      const payload = { type: "open", kind: dev.kind }
      if (dev.kind === "camera") {
        // 高拍仪 / 摄像头：按索引抓帧，可指定拍摄尺寸
        payload.cameraIndex = dev.index
        if (this.scanForm.cameraSize && this.scanForm.cameraSize !== "auto") {
          const parts = String(this.scanForm.cameraSize).split("x")
          payload.cameraWidth = parseInt(parts[0], 10)
          payload.cameraHeight = parseInt(parts[1], 10)
        }
      } else if (dev.kind === "twain") {
        // TWAIN 扫描仪（如中晶 S400DC）：按数据源名称 + 索引打开
        payload.deviceIndex = dev.index
        payload.sourceName = dev.name
        payload.dpi = this.scanForm.dpi
        payload.color = this.scanForm.color
        payload.duplex = this.scanForm.duplex
        payload.feeder = this.scanForm.feeder
        // 纸张自动识别：A3/A4 混扫时由驱动测纸，避免固定 A4 裁掉 A3
        payload.paper = this.scanForm.paper
        // 自动纠偏 + 自动摆正：进纸略歪、纸张横放时由驱动校正
        payload.deskew = true
      } else {
        // 扫描仪：WIA 参数
        payload.deviceIndex = dev.index
        payload.dpi = this.scanForm.dpi
        payload.color = this.scanForm.color
        payload.duplex = this.scanForm.duplex
        payload.feeder = this.scanForm.feeder
      }
      this.scanWs.send(JSON.stringify(payload))
    },
    /** 停止扫描 */
    stopScan() {
      if (this.scanWs && this.scanWs.readyState === WebSocket.OPEN) {
        this.scanWs.send(JSON.stringify({ type: "stop" }))
      }
      this.scanScanning = false
    },
    /** 对话框关闭时断开桥接服务 */
    handleScanClosed() {
      if (this.scanWs) {
        try { this.scanWs.onclose = null; this.scanWs.close() } catch (e) {}
        this.scanWs = null
      }
      this.scanQueue = []
      this.scanWsStatus = "idle"
      this.scanScanning = false
    },
    /** base64 转 File */
    scanDataToFile(dataB64, name) {
      const byteStr = atob(dataB64)
      const arr = new Uint8Array(byteStr.length)
      for (let i = 0; i < byteStr.length; i++) arr[i] = byteStr.charCodeAt(i)
      return new File([arr], name, { type: "image/jpeg" })
    },
    /** 确认扫描结果：逐张上传后进入拍照上传对话框补全学生信息 */
    submitScan() {
      if (this.scanImages.length === 0) {
        this.$modal.msgWarning("请先扫描答题卡")
        return
      }
      // 边扫边识别已逐页建卡，这里只做汇总，不再重复上传
      if (this.scanForm.autoRecognize && this.scanForm.examCourseId) {
        this.finishAutoScan()
        return
      }
      this.scanUploading = true
      const uploadNext = (i) => {
        if (i >= this.scanImages.length) {
          this.scanUploading = false
          // 按“张”组装图片地址：双面时正反面拼成一条，作为同一张答题卡
          const groups = this.scanGroups
            .map(g => ({ urls: g.images.map(img => img.imageUrl).filter(Boolean) }))
            .filter(g => g.urls.length)
          if (!groups.length) {
            this.$modal.msgError("扫描图片上传失败，请重试")
            return
          }
          if (this.scanForm.examCourseId) {
            // 已选考试科目：直接按考号匹配学生并建卡，不再跳转人工绑定
            this.matchScannedSheets(groups)
          } else {
            this.fillPhotoDialog(
              groups.reduce((all, g) => all.concat(g.urls), []),
              "未选择考试科目，无法自动匹配学生，请手工选择参考记录"
            )
          }
          return
        }
        const img = this.scanImages[i]
        const b64 = img.url.split(",")[1]
        const file = this.scanDataToFile(b64, `扫描页${img.page}.jpg`)
        const fd = new FormData()
        fd.append("file", file)
        // 全局 axios 默认 Content-Type 为 application/json，这里必须显式改为 multipart，否则后端判定非 multipart 请求
        axios.post(this.uploadUrl, fd, {
          headers: { ...this.uploadHeaders, "Content-Type": "multipart/form-data" },
          timeout: 60000
        }).then(res => {
          const body = res.data
          if (body.code !== 200 || !(body.url || body.fileName)) {
            this.$modal.msgError(body.msg || `第 ${img.page} 页上传失败`)
          } else {
            img.imageUrl = this.normalizeUrl(body.url || body.fileName)
          }
          uploadNext(i + 1)
        }).catch(() => {
          this.$modal.msgError(`第 ${img.page} 页上传失败`)
          uploadNext(i + 1)
        })
      }
      uploadNext(0)
    },
    /** 扫描结果上传后：按张建卡（双面正反面为同一张），按考号自动匹配学生 */
    matchScannedSheets(groups) {
      this.scanUploading = true
      let okCount = 0
      let unmatched = []
      const next = (i) => {
        if (i >= groups.length) {
          this.scanUploading = false
          if (unmatched.length) {
            this.fillPhotoDialog(unmatched, "部分答题卡未能按考号匹配学生，请手工绑定")
            return
          }
          this.scanOpen = false
          this.scanImages = []
          this.scanPages = 0
          this.activeScanKey = ""
          this.$modal.msgSuccess("已建卡 " + okCount + " 张，参考状态已更新为「已考」")
          this.getList()
          return
        }
        scanCreateSheet({ imageUrl: groups[i].urls.join(","), examCourseId: this.scanForm.examCourseId })
          .then(res => {
            const data = res.data || {}
            if (data.matched && data.sheetId) {
              okCount++
              this.recognizeResult = {}
              this.startRecognize(data.sheetId, this.scanForm.examCourseId, true)
            } else {
              unmatched = unmatched.concat(groups[i].urls)
            }
          })
          .catch(() => {
            unmatched = unmatched.concat(groups[i].urls)
          })
          .then(() => next(i + 1))
      }
      next(0)
    },
    /** 边扫边识别模式下的「完成」：等队列跑完并汇总，未匹配页面转人工绑定 */
    finishAutoScan() {
      this.scanUploading = true
      const wait = () => {
        if (this.scanQueue.length || this.scanQueueRunning) {
          setTimeout(wait, 300)
          return
        }
        this.scanUploading = false
        // 统一按“张”汇总：双面正反面只算一张
        const groups = this.scanGroups
        const unmatched = groups
          .filter(g => !g.sheetId && g.images.some(i => i.imageUrl))
          .reduce((all, g) => all.concat(g.images.map(i => i.imageUrl).filter(Boolean)), [])
        const done = groups.filter(g => g.sheetId)
        if (unmatched.length) {
          // 未匹配的张已上传，直接带入人工绑定，避免重新上传
          this.fillPhotoDialog(unmatched, "以下答题卡未能按考号匹配学生，请手工绑定参考记录")
          return
        }
        if (!done.length) {
          this.$modal.msgError("扫描页处理失败，请检查网络后重试")
          return
        }
        this.scanOpen = false
        this.scanImages = []
        this.scanPages = 0
        this.activeScanKey = ""
        this.$modal.msgSuccess("已完成 " + done.length + " 张的自动匹配与识别")
        this.getList()
      }
      wait()
    },
    /** 把扫描结果填入拍照上传对话框，用于人工绑定（reason 为自动匹配失败原因） */
    fillPhotoDialog(urls, reason) {
      this.photoUrls = []
      this.photoFileList = []
      this.photoUrlMap = {}
      urls.forEach((url, idx) => {
        this.photoUrls.push(url)
        this.photoFileList.push({ name: `扫描页${idx + 1}`, url: this.imgUrl(url), uid: "scan-" + Date.now() + "-" + idx })
      })
      this.photoMode = "add"
      this.photoTitle = "扫描上传答题卡"
      this.photoForm = { sheetId: null, stuExamId: null, studentId: null, autoMatch: false, examCourseId: this.scanForm.examCourseId || null }
      this.photoFilterCourseId = this.scanForm.examCourseId || null
      this.photoMatchTip = reason || ""
      // 该科目下只有一条参考记录时直接带出，减少手工选择
      const options = this.filteredStuExamOptions
      if (options.length === 1) {
        this.photoForm.stuExamId = options[0].value
        this.handleStuExamChange(options[0].value)
      }
      this.scanOpen = false
      this.photoOpen = true
    },
    /** 查看选项：直接展示扫描时已保存的识别判分结果，不再重复执行识别 */
    handleRecognize(row) {
      if (!row || !row.sheetId) {
        this.$modal.msgWarning('请选择答题卡')
        return
      }
      if (row.scanStatus !== '1' && row.scanStatus !== '2') {
        this.$modal.msgWarning('该答题卡还没有识别结果，扫描时会自动识别，请稍后刷新列表查看')
        return
      }
      this.recognizeHistoryTip = row.scanStatus === '1'
      this.recognizeResult = {}
      this.recognizeOpen = true
      this.recognizeLoading = true
      getRecognizeResult(row.sheetId).then(r => {
        this.recognizeResult = (r && r.data) || {}
      }).catch(() => {}).finally(() => {
        this.recognizeLoading = false
      })
    },
    /** 提交异步识别任务，由 pollRecognizeStatus 轮询到结束；autoCut 为 true 时结束后自动切割题块；silent 为边扫边识别模式，结果只回写缩略图不弹窗 */
    startRecognize(sheetId, examCourseId, autoCut, silent) {
      if (!silent) this.recognizeLoading = true
      recognizeAnswerSheetAsync(sheetId, examCourseId).then(() => {
        this.pollRecognizeStatus(sheetId, 0, autoCut, silent)
      }).catch(err => {
        if (!silent) this.recognizeLoading = false
        this.getList()
        const msg = typeof err === 'string' ? err : (err && err.msg) || '识别失败，请稍后重试'
        if (silent) {
          this.finishScanPage(sheetId, false, "识别失败")
        } else {
          this.$modal.msgError(msg)
        }
        // 识别未提交成功时仍可独立切割题块（切割只依赖模板坐标）
        if (autoCut) this.autoCutSheet(sheetId, silent)
      })
    },
    /** 轮询识别状态：1.5 秒一次，最多 80 次；silent 模式下结果只回写缩略图 */
    pollRecognizeStatus(sheetId, times, autoCut, silent) {
      const maxTimes = 80
      getRecognizeStatus(sheetId).then(res => {
        const status = (res && res.data) || {}
        const finished = status.scanStatus === '1' || status.scanStatus === '2'
        // 边扫边识别时，状态未到终态就继续轮询；非静默模式仍按原来的“识别中(3)”判断
        if (status.scanStatus === '3' || (silent && !finished)) {
          if (times >= maxTimes) {
            if (silent) {
              this.finishScanPage(sheetId, false, "识别超时")
            } else {
              this.recognizeLoading = false
              this.$modal.msgWarning('识别超时，请稍后在列表中查看状态')
            }
            this.getList()
            if (autoCut) this.autoCutSheet(sheetId, silent)
            return
          }
          setTimeout(() => this.pollRecognizeStatus(sheetId, times + 1, autoCut, silent), 1500)
          return
        }
        if (silent) {
          const ok = status.scanStatus === '1'
          this.finishScanPage(sheetId, ok, ok ? '已完成' : '识别失败')
          this.getList()
          if (autoCut) this.autoCutSheet(sheetId, true)
          return
        }
        getRecognizeResult(sheetId).then(r => {
          this.recognizeResult = (r && r.data) || {}
        }).catch(() => {}).finally(() => {
          this.recognizeLoading = false
          this.getList()
          if (status.scanStatus === '2') {
            this.$modal.msgError(status.abnormalRemark || '识别失败，请人工核对答题卡')
          } else if (this.recognizeResult.absent) {
            this.$modal.msgWarning('检测到缺考标记，该考生已标记为缺考')
          } else {
            this.$modal.msgSuccess('识别完成')
          }
          if (autoCut) this.autoCutSheet(sheetId)
        })
      }).catch(() => {
        if (silent) {
          this.finishScanPage(sheetId, false, '识别状态查询失败')
        } else {
          this.recognizeLoading = false
          this.$modal.msgError('识别状态查询失败，请稍后在列表中查看')
        }
        if (autoCut) this.autoCutSheet(sheetId, silent)
      })
    },
    /** 静默切割：识别结束后自动按模板裁剪主观题题块，不打开预览弹窗；silent 时不弹成功提示 */
    autoCutSheet(sheetId, silent) {
      if (!sheetId) return
      cutSheet(sheetId).then(res => {
        const data = (res && res.data) || {}
        if (data.blockCount !== undefined && !silent) {
          this.$modal.msgSuccess('已自动完成题块切割，共生成 ' + data.blockCount + ' 张单题图')
        }
      }).catch(() => {
        // 模板未标注等失败原因已由请求拦截器提示，这里不重复弹窗，避免打断连续扫描
      })
    },
    /** 查看该答题卡已生成的切割图（扫描后自动切割，这里只做查看） */
    handleViewBlocks(row) {
      if (!row || !row.sheetId) {
        this.$modal.msgWarning('请选择答题卡')
        return
      }
      this.blockSheetId = row.sheetId
      this.blockAutoCutSheetId = null
      this.blockOpen = true
      this.loadBlockImages(row.sheetId)
    },
    loadBlockImages(sheetId) {
      this.blockLoading = true
      listSheetBlock({ sheetId: sheetId, pageNum: 1, pageSize: 100 }).then(res => {
        const rows = res.rows || []
        // 打开预览时若还没有切割图（扫描刚结束、后台切割还没跑完，或之前切割失败），
        // 自动补切一次再加载，用户只需查看。同一张卡只自动补切一次，防止死循环。
        if (rows.length === 0 && this.blockAutoCutSheetId !== sheetId) {
          this.blockAutoCutSheetId = sheetId
          cutSheet(sheetId).then(() => {
            listSheetBlock({ sheetId: sheetId, pageNum: 1, pageSize: 100 }).then(r2 => {
              this.blockImages = r2.rows || []
            }).finally(() => {
              this.blockLoading = false
            })
          }).catch(() => {
            this.blockLoading = false
          })
          return
        }
        this.blockImages = rows
        this.blockLoading = false
      }).catch(() => {
        this.blockLoading = false
      })
    },
    /** 自动匹配按钮：按答题卡上的考号/条码识别并绑定学生 */
    handleAutoMatch(row) {
      if (!this.imageList(row).length) {
        this.$modal.msgWarning('该答题卡还没有照片，请先上传照片')
        return
      }
      const exam = this.stuExamRows.find(o => o.stuExamId === row.stuExamId)
      let examCourseId = exam && exam.examCourseId ? exam.examCourseId : null
      if (!examCourseId && this.courseOptions.length === 1) {
        examCourseId = this.courseOptions[0].value
      }
      this.matchForm = { sheetId: row.sheetId, examCourseId: examCourseId }
      this.matchResult = null
      this.matchOpen = true
    },
    /** 提交考号匹配 */
    submitMatch() {
      if (!this.matchForm.examCourseId) {
        this.$modal.msgWarning('请先选择考试科目')
        return
      }
      this.matchLoading = true
      matchAnswerSheet(this.matchForm.sheetId, this.matchForm.examCourseId).then(res => {
        const data = res.data || {}
        this.matchResult = data
        if (data.matched) {
          this.$modal.msgSuccess(data.message || '匹配成功')
          this.getList()
        } else {
          this.$modal.msgWarning(data.message || '未匹配到学生')
        }
      }).finally(() => {
        this.matchLoading = false
      })
    }
  }
}
</script>

<style>
/* 搜索区控件统一宽度由全局样式统一控制（ruoyi.scss：标签 90px、控件 240px） */
/* 考号匹配结果 */
.match-result {
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.8;
}
.match-result .match-ok {
  color: #67c23a;
}
.match-result .match-fail {
  color: #e6a23c;
}
/* 操作栏三行布局 */
.op-col {
  display: flex;
  flex-direction: column;
}
.op-col .op-row {
  display: flex;
  justify-content: center;
  white-space: nowrap;
}
.op-col .op-row + .op-row {
  margin-top: 2px;
  padding-top: 2px;
  border-top: 1px dashed #ebeef5;
}
.op-col .op-row .el-button {
  /* 一行四个按钮，间距按 280px 列宽留出余量 */
  margin: 0 3px;
  padding: 0;
}
/* 列表缩略图 */
.sheet-thumb-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
}
.sheet-thumb {
  width: 56px;
  height: 72px;
  border-radius: 4px;
  border: 1px solid #ebeef5;
  background: #f7f9fc;
}
.sheet-thumb-count {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}
.sheet-thumb-empty {
  color: #c0c4cc;
  font-size: 12px;
}
/* 上传弹窗 */
.photo-tip {
  font-size: 12px;
  color: #909399;
  background: #f4f7fb;
  border-left: 3px solid #409eff;
  border-radius: 0 6px 6px 0;
  padding: 7px 12px;
  margin-bottom: 12px;
}
.photo-tip i {
  color: #409eff;
  margin-right: 6px;
}
.photo-tip.warn {
  color: #c45656;
  background: #fef0f0;
  border-left: 3px solid #f56c6c;
}
.photo-tip.warn i {
  color: #f56c6c;
}
.photo-summary {
  margin-top: 10px;
  font-size: 13px;
  color: #606266;
  text-align: right;
}
.photo-summary b {
  color: #409eff;
  font-size: 16px;
  margin: 0 3px;
}
/* 识别结果 */
.recognize-history-tip {
  margin-bottom: 12px;
  padding: 8px 12px;
  font-size: 13px;
  color: #8a6d3b;
  background: #fdf6ec;
  border: 1px solid #faecd8;
  border-radius: 6px;
}
.recognize-summary {
  display: flex;
  align-items: center;
  background: linear-gradient(90deg, #ecf5ff 0%, #f0edff 100%);
  border: 1px solid #d9ecff;
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 14px;
}
.recognize-summary .r-item {
  font-size: 14px;
  color: #4a76d0;
  margin-right: 28px;
}
.recognize-summary b {
  font-size: 20px;
  color: #2f6fe4;
  margin: 0 4px;
}
.recognize-summary .r-mode {
  margin-left: auto;
  margin-right: 0;
  padding: 2px 10px;
  border-radius: 10px;
  font-size: 12px;
}
.recognize-summary .r-mode-auto {
  color: #529b2e;
  background: #f0f9eb;
  border: 1px solid #e1f3d8;
}
.recognize-summary .r-mode-manual {
  color: #b88230;
  background: #fdf6ec;
  border: 1px solid #faecd8;
}
.recognize-tip {
  font-size: 12px;
  color: #909399;
  background: #f4f7fb;
  border-left: 3px solid #e6a23c;
  border-radius: 0 6px 6px 0;
  padding: 6px 12px;
  margin-top: 12px;
}
.recognize-tip i {
  color: #e6a23c;
  margin-right: 6px;
}
/* 识别失败态：不展示任何历史明细，只给原因与下一步动作 */
.recognize-failed {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 16px 18px;
  border: 1px solid #f5c2c0;
  background: #fef2f2;
  border-radius: 8px;
}
.recognize-failed i {
  font-size: 20px;
  color: #f56c6c;
  line-height: 1.4;
}
.recognize-failed .rf-title {
  margin: 0 0 6px;
  font-size: 14px;
  font-weight: 500;
  color: #c45656;
}
.recognize-failed .rf-tip {
  margin: 0;
  font-size: 12px;
  color: #909399;
  line-height: 1.6;
}
/* 扫描仪扫描 */
/* 「双面」与「边扫边识别」单独占一行，窄屏时自动换行 */
.scan-switch-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
}
.scan-switch-row .el-form-item {
  margin-right: 24px;
}
.scan-toolbar {
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
}
.scan-status {
  margin-left: 12px;
  font-size: 12px;
}
.scan-status-idle {
  color: #f56c6c;
}
.scan-status-connecting {
  color: #e6a23c;
}
.scan-status-connected {
  color: #67c23a;
}
.scan-pages {
  margin-left: 12px;
  font-size: 13px;
}
.scan-body {
  display: flex;
  gap: 12px;
  align-items: stretch;
}
.scan-list-pane {
  width: 400px;
  flex: 0 0 400px;
}
.scan-preview-pane {
  flex: 1;
  min-width: 0;
  height: 500px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #f7f9fc;
  display: flex;
  flex-direction: column;
  align-items: stretch;
  padding: 8px;
  box-sizing: border-box;
}
.scan-preview-imgs {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 8px;
}
.scan-preview-cell {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.scan-preview-img {
  flex: 1;
  width: 100%;
  min-height: 0;
}
.scan-preview-img ::v-deep img {
  max-height: 100%;
}
.scan-preview-label {
  text-align: center;
  font-size: 12px;
  color: #909399;
  padding-top: 2px;
}
.scan-side-tag {
  font-size: 12px;
  color: #606266;
}
.scan-warn {
  margin: 0 0 8px;
  padding: 6px 10px;
  font-size: 12px;
  color: #e6a23c;
  background: #fdf6ec;
  border-radius: 4px;
}
.scan-preview-bar {
  margin-top: 6px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: #606266;
}
.scan-list-pane ::v-deep .scan-row-active td {
  background: #ecf5ff;
}
.scan-preview-pane .el-empty {
  margin: auto;
}
.block-tip-line {
  font-size: 12px;
  color: #909399;
  margin-bottom: 10px;
  line-height: 1.6;
}
.block-empty {
  font-size: 12px;
  color: #909399;
  padding: 16px 0;
}
.block-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.block-item {
  width: 220px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  overflow: hidden;
  background: #fff;
}
.block-item .el-image {
  width: 100%;
  height: 150px;
  display: block;
  background: #f5f7fa;
}
.block-caption {
  font-size: 12px;
  color: #606266;
  padding: 6px 8px;
  border-top: 1px solid #ebeef5;
}
</style>
