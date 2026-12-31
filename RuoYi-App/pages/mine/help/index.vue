<template>
  <view class="help-page">
    <view v-for="(group, gi) in groups" :key="gi" class="group">
      <view class="group__title">
        <uni-icons type="help" size="16" color="#1f6fb8"></uni-icons>
        <text>{{ group.title }}</text>
      </view>
      <view class="group__list">
        <view
          v-for="(item, i) in group.items"
          :key="i"
          class="qa"
          hover-class="qa--hover"
          @click="openAnswer(item)"
        >
          <view class="qa__question">{{ item.q }}</view>
          <uni-icons type="right" size="13" color="#c2cbd6"></uni-icons>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
const GROUPS = [
  {
    title: '阅卷打分',
    items: [
      {
        q: '为什么我看不到阅卷任务？',
        a: '任务由阅卷组长在 PC 端【阅卷任务设置】生成后才下发。若已生成仍看不到，请确认：1) 你是否被分配到该题组；2) 任务是否已到开启时间；3) 你的账号是否具备阅卷权限。'
      },
      {
        q: '手机上的分数如何给？',
        a: '进入任务后，在底部评分板点选分数，或用数字键盘输入（支持 0.5 分），也可直接点"一半/满分"快捷分档。点"提交并下一份"后自动进入下一份。'
      },
      {
        q: '打错了还能改吗？',
        a: '可以。在任务列表中点已完成的任务可回评，改分需要填写理由，系统会记录复核留痕。'
      },
      {
        q: 'AI 建议分可以直接用吗？',
        a: '可以点"采纳"使用 AI 建议分；采纳后若手动修改，分数来源会记为教师改分，便于教研追溯。'
      }
    ]
  },
  {
    title: '拍照上传答题卡',
    items: [
      {
        q: '拍照需要注意什么？',
        a: '答题卡四角完整入框，避免阴影与反光，尽量正对拍摄。上传前会自动压缩，不影响识别。'
      },
      {
        q: '提示"未匹配到考生"怎么办？',
        a: '说明考号没识别出来。可到【识别核对】页面按学号或姓名手工认领，或重拍一张更清晰的照片。'
      },
      {
        q: '一张卡有多页怎么传？',
        a: '同一份答题卡的多页可一次选中多张图片上传，系统会合并为一张答题卡。'
      }
    ]
  },
  {
    title: '成绩与账号',
    items: [
      {
        q: '成绩分析里的数据从哪里来？',
        a: '来自 PC 端【成绩汇总】的一键汇总结果。若数据未更新，请提醒管理员在 PC 端重新汇总。'
      },
      {
        q: '为什么成绩只能看不能改？',
        a: '移动端定位是"随时查看"，改分、汇总、导出等覆盖性操作统一在 PC 端完成，避免误操作。'
      },
      {
        q: '如何修改密码？',
        a: '【我的】-【修改密码】，输入原密码与新密码即可。忘记密码请联系学校管理员重置。'
      }
    ]
  }
]

export default {
  data() {
    return {
      groups: GROUPS
    }
  },
  methods: {
    openAnswer(item) {
      const title = encodeURIComponent(item.q)
      const content = encodeURIComponent(item.a)
      this.$tab.navigateTo(`/pages/common/textview/index?title=${title}&content=${content}`)
    }
  }
}
</script>

<style lang="scss" scoped>
page {
  background: #f4f6fa;
}

.help-page {
  min-height: 100vh;
  padding: 12px 12px 24px;
  background: #f4f6fa;
}

.group {
  margin-bottom: 14px;
}

.group__title {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 0 4px 8px;
  font-size: 14px;
  font-weight: 600;
  color: #1d2b3d;
}

.group__list {
  border-radius: 12px;
  overflow: hidden;
  background: #ffffff;
  box-shadow: 0 2px 10px rgba(24, 60, 96, 0.05);
}

.qa {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 13px 14px;
  border-bottom: 1px solid #f2f5f9;
}

.qa:last-child {
  border-bottom: 0;
}

.qa--hover {
  background: #f7fafe;
}

.qa__question {
  flex: 1;
  min-width: 0;
  font-size: 13px;
  line-height: 19px;
  color: #33445a;
}
</style>