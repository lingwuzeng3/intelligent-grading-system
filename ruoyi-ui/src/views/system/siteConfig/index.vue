<template>
  <div class="site-config-page">
    <div class="site-config-header">
      <div>
        <h2 class="page-title">站点配置</h2>
        <p class="page-desc">统一维护登录页、公开首页、页脚、Logo、备案与联系方式。</p>
      </div>
      <div class="header-actions">
        <el-button size="mini" icon="el-icon-refresh" @click="loadConfig">刷新</el-button>
        <el-button
          v-hasPermi="['system:siteconfig:edit']"
          size="mini"
          type="primary"
          icon="el-icon-check"
          :loading="submitLoading"
          @click="handleSubmit"
        >
          保存配置
        </el-button>
      </div>
    </div>

    <el-form ref="form" v-loading="loading" :model="form" :rules="rules" label-width="120px" class="site-config-form">
      <div class="config-panel">
        <div class="panel-title">基础信息</div>
        <el-row :gutter="20">
          <el-col :xs="24" :md="12">
            <el-form-item label="站点名称" prop="siteName">
              <el-input v-model="form.siteName" maxlength="100" placeholder="请输入站点名称" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="站点简称" prop="siteShortName">
              <el-input v-model="form.siteShortName" maxlength="100" placeholder="请输入站点简称" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :xs="24" :md="12">
            <el-form-item label="站点 Logo" prop="logo">
              <image-upload v-model="form.logo" :limit="1" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="站点图标" prop="favicon">
              <image-upload v-model="form.favicon" :limit="1" />
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <div class="config-panel">
        <div class="panel-title">登录页配置</div>
        <el-row :gutter="20">
          <el-col :xs="24" :md="12">
            <el-form-item label="登录主标题" prop="loginTitle">
              <el-input v-model="form.loginTitle" maxlength="100" placeholder="请输入登录页主标题" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="登录副标题" prop="loginSubtitle">
              <el-input v-model="form.loginSubtitle" maxlength="200" placeholder="请输入登录页副标题" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :xs="24" :md="12">
            <el-form-item label="说明标题" prop="loginCaption">
              <el-input v-model="form.loginCaption" maxlength="100" placeholder="请输入登录页说明标题" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="联系电话" prop="loginFooterPhone">
              <el-input v-model="form.loginFooterPhone" maxlength="50" placeholder="请输入登录页联系电话" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :xs="24" :md="12">
            <el-form-item label="底部版权" prop="loginFooterCopyright">
              <el-input v-model="form.loginFooterCopyright" maxlength="255" placeholder="请输入登录页版权文案" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="技术支持" prop="loginFooterSupport">
              <el-input v-model="form.loginFooterSupport" maxlength="100" placeholder="请输入技术支持文案" />
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <div class="config-panel">
        <div class="panel-title">公开页配置</div>
        <el-row :gutter="20">
          <el-col :xs="24" :md="12">
            <el-form-item label="主按钮文案" prop="publicActionText">
              <el-input v-model="form.publicActionText" maxlength="50" placeholder="例如：进入平台" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="首页主标题" prop="publicHomeTitle">
              <el-input v-model="form.publicHomeTitle" maxlength="100" placeholder="请输入公开首页主标题" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="24">
            <el-form-item label="首页简介" prop="publicHeroDescription">
              <el-input
                v-model="form.publicHeroDescription"
                type="textarea"
                :rows="5"
                maxlength="1000"
                show-word-limit
                placeholder="支持换行，公开首页会按段落展示"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :xs="24" :md="12">
            <el-form-item label="项目区标题" prop="publicProjectSectionTitle">
              <el-input v-model="form.publicProjectSectionTitle" maxlength="100" placeholder="请输入项目展示区标题" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="公共页脚版权" prop="publicFooterCopyright">
              <el-input v-model="form.publicFooterCopyright" maxlength="255" placeholder="请输入公共页脚版权" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :xs="24" :md="12">
            <el-form-item label="ICP备案号" prop="publicFooterRecordNo">
              <el-input v-model="form.publicFooterRecordNo" maxlength="100" placeholder="请输入ICP备案号" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="公安备案号" prop="publicFooterPoliceNo">
              <el-input v-model="form.publicFooterPoliceNo" maxlength="100" placeholder="请输入公安备案号" />
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <div class="config-panel">
        <div class="panel-title">联系方式</div>
        <el-row :gutter="20">
          <el-col :xs="24" :md="12">
            <el-form-item label="联系人" prop="contactPerson">
              <el-input v-model="form.contactPerson" maxlength="50" placeholder="请输入联系人" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="联系电话" prop="contactPhone">
              <el-input v-model="form.contactPhone" maxlength="50" placeholder="请输入联系电话" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :xs="24" :md="12">
            <el-form-item label="联系邮箱" prop="contactEmail">
              <el-input v-model="form.contactEmail" maxlength="100" placeholder="请输入联系邮箱" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="联系微信" prop="contactWechat">
              <el-input v-model="form.contactWechat" maxlength="100" placeholder="请输入联系微信" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="联系地址" prop="contactAddress">
          <el-input v-model="form.contactAddress" maxlength="255" placeholder="请输入联系地址" />
        </el-form-item>
      </div>

      <div class="config-panel">
        <div class="panel-title">状态设置</div>
        <el-row :gutter="20">
          <el-col :xs="24" :md="8">
            <el-form-item label="排序" prop="sort">
              <el-input-number v-model="form.sort" :min="0" :max="9999" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio label="0">正常</el-radio>
                <el-radio label="1">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="默认配置" prop="isDefault">
              <el-radio-group v-model="form.isDefault">
                <el-radio label="Y">是</el-radio>
                <el-radio label="N">否</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="请输入备注" />
        </el-form-item>
      </div>
    </el-form>
  </div>
</template>

<script>
import { getActiveSiteConfig, updateSiteConfig, addSiteConfig } from "@/api/system/siteConfig";
import ImageUpload from "@/components/ImageUpload";

export default {
  name: "SiteConfig",
  components: { ImageUpload },
  data() {
    return {
      loading: false,
      submitLoading: false,
      form: this.createDefaultForm(),
      rules: {
        siteName: [
          { required: true, message: "请输入站点名称", trigger: "blur" }
        ],
        loginTitle: [
          { required: true, message: "请输入登录页主标题", trigger: "blur" }
        ],
        publicFooterCopyright: [
          { required: true, message: "请输入公共页脚版权", trigger: "blur" }
        ]
      }
    };
  },
  created() {
    this.loadConfig();
  },
  methods: {
    createDefaultForm() {
      return {
        id: undefined,
        siteName: "",
        siteShortName: "",
        logo: "",
        favicon: "",
        loginTitle: "",
        loginSubtitle: "",
        loginCaption: "",
        loginFooterCopyright: "",
        loginFooterSupport: "",
        loginFooterPhone: "",
        publicActionText: "",
        publicHomeTitle: "",
        publicHeroDescription: "",
        publicProjectSectionTitle: "",
        publicFooterCopyright: "",
        publicFooterRecordNo: "",
        publicFooterPoliceNo: "",
        contactPerson: "",
        contactPhone: "",
        contactEmail: "",
        contactWechat: "",
        contactAddress: "",
        sort: 0,
        status: "0",
        isDefault: "N",
        remark: ""
      };
    },
    loadConfig() {
      this.loading = true;
      getActiveSiteConfig()
        .then((res) => {
          if (res.data) {
            this.form = { ...this.createDefaultForm(), ...res.data };
          }
        })
        .catch(() => {
          this.$modal.msgError("加载站点配置失败，请检查权限或联系管理员");
        })
        .finally(() => {
          this.loading = false;
        });
    },
    handleSubmit() {
      this.$refs.form.validate((valid) => {
        if (!valid) return;
        const payload = {
          ...this.form,
          sort: Number(this.form.sort || 0)
        };
        this.submitLoading = true;
        const requestApi = payload.id ? updateSiteConfig : addSiteConfig;
        requestApi(payload)
          .then(() => {
            this.$modal.msgSuccess("站点配置保存成功");
            this.loadConfig();
          })
          .finally(() => {
            this.submitLoading = false;
          });
      });
    }
  }
};
</script>

<style lang="scss" scoped>
.site-config-page {
  padding: 20px;
}

.site-config-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}

.page-title {
  margin: 0 0 8px;
  color: #303133;
  font-size: 22px;
  font-weight: 600;
}

.page-desc {
  margin: 0;
  color: #909399;
  font-size: 13px;
}

.header-actions {
  display: inline-flex;
  gap: 10px;
}

.site-config-form {
  display: grid;
  gap: 18px;
}

.config-panel {
  padding: 22px 22px 10px;
  background: #fff;
  border: 1px solid #ebeef5;
  border-radius: 8px;
}

.panel-title {
  margin-bottom: 18px;
  color: #303133;
  font-size: 16px;
  font-weight: 600;
  padding-bottom: 12px;
  border-bottom: 1px solid #ebeef5;
}

@media (max-width: 768px) {
  .site-config-page {
    padding: 12px;
  }

  .site-config-header {
    flex-direction: column;
  }
}
</style>
