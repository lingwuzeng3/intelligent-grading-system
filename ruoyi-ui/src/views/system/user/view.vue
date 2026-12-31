<template>
  <el-drawer title="用户信息详情" :visible.sync="visible" direction="rtl" size="560px" append-to-body :before-close="handleClose" custom-class="detail-drawer">
    <div v-loading="loading" class="drawer-content">
      <h4 class="section-header">基本信息</h4>
      <table class="detail-table">
        <tr>
          <td class="detail-label">用户名称</td>
          <td class="detail-value">{{ info.nickName }}</td>
          <td class="detail-label">归属部门</td>
          <td class="detail-value">{{ (info.dept && info.dept.deptName) }}</td>
        </tr>
        <tr>
          <td class="detail-label">手机号码</td>
          <td class="detail-value">{{ info.phonenumber }}</td>
          <td class="detail-label">邮箱</td>
          <td class="detail-value">{{ info.email }}</td>
        </tr>
        <tr>
          <td class="detail-label">登录账号</td>
          <td class="detail-value">{{ info.userName }}</td>
          <td class="detail-label">用户状态</td>
          <td class="detail-value"><el-tag size="small" :type="info.status === '0' ? 'success' : 'danger'">{{ info.status === '0' ? '正常' : '停用' }}</el-tag></td>
        </tr>
        <tr>
          <td class="detail-label">岗位</td>
          <td class="detail-value">{{ postNames || '无岗位' }}</td>
          <td class="detail-label">用户性别</td>
          <td class="detail-value">{{ sexLabel }}</td>
        </tr>
        <tr>
          <td class="detail-label">角色</td>
          <td class="detail-value" colspan="3">{{ roleNames || '无角色' }}</td>
        </tr>
      </table>
      <h4 class="section-header">其他信息</h4>
      <table class="detail-table">
        <tr>
          <td class="detail-label">创建者</td>
          <td class="detail-value">{{ info.createBy }}</td>
          <td class="detail-label">创建时间</td>
          <td class="detail-value">{{ info.createTime }}</td>
        </tr>
        <tr>
          <td class="detail-label">更新者</td>
          <td class="detail-value">{{ info.updateBy }}</td>
          <td class="detail-label">更新时间</td>
          <td class="detail-value">{{ info.updateTime }}</td>
        </tr>
        <tr>
          <td class="detail-label">最后登录IP</td>
          <td class="detail-value">{{ info.loginIp }}</td>
          <td class="detail-label">最后登录时间</td>
          <td class="detail-value">{{ info.loginDate }}</td>
        </tr>
        <tr>
          <td class="detail-label">备注</td>
          <td class="detail-value" colspan="3">{{ info.remark }}</td>
        </tr>
      </table>
    </div>
  </el-drawer>
</template>

<script>
import { getUser } from '@/api/system/user'

export default {
  name: 'UserViewDrawer',
  dicts: ['sys_user_sex'],
  data() {
    return {
      visible: false,
      loading: false,
      info: {},
      postOptions: [],
      roleOptions: []
    }
  },
  computed: {
    sexLabel() {
      return this.selectDictLabel(this.dict.type.sys_user_sex, this.info.sex) || '-'
    },
    postNames() {
      if (!this.postOptions.length) return ''
      const ids = this.info.postIds || []
      return this.postOptions.filter(p => ids.includes(p.postId)).map(p => p.postName).join('、') || ''
    },
    roleNames() {
      if (!this.roleOptions.length) return ''
      const ids = this.info.roleIds || []
      return this.roleOptions.filter(r => ids.includes(r.roleId)).map(r => r.roleName).join('、') || ''
    }
  },
  methods: {
    open(userId) {
      this.visible = true
      this.loading = true
      getUser(userId).then(res => {
        this.info = res.data || {}
        this.postOptions = res.posts || []
        this.roleOptions = res.roles || []
        this.info.postIds = res.postIds || []
        this.info.roleIds = res.roleIds || []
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
.drawer-content { padding: 20px 24px 24px; }
.section-header { margin: 0 0 12px; padding-left: 10px; font-size: 14px; font-weight: 600; line-height: 1; color: #303133; border-left: 4px solid #409eff; }
</style>
