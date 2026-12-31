<template>
  <view class="ims-page pwd-page">
    <view class="pwd-header">
      <view class="pwd-title">修改密码</view>
      <view class="pwd-desc">您设置 6-20 位新密码，修改成功后使用新密码登录。</view>
    </view>

    <view class="pwd-card">
      <uni-forms ref="form" :value="user" labelWidth="0">
        <view class="pwd-field">
          <view class="pwd-field__label">旧密码</view>
          <uni-forms-item name="oldPassword" label="">
            <uni-easyinput type="password" v-model="user.oldPassword" placeholder="请输入您的旧密码" />
          </uni-forms-item>
        </view>
        <view class="pwd-field">
          <view class="pwd-field__label">新密码</view>
          <uni-forms-item name="newPassword" label="">
            <uni-easyinput type="password" v-model="user.newPassword" placeholder="请输入您的新密码" />
          </uni-forms-item>
        </view>
        <view class="pwd-field">
          <view class="pwd-field__label">确认密码</view>
          <uni-forms-item name="confirmPassword" label="">
            <uni-easyinput type="password" v-model="user.confirmPassword" placeholder="请再次输入新密码" />
          </uni-forms-item>
        </view>
        <button class="pwd-submit" @click="submit">确认修改</button>
      </uni-forms>
    </view>
  </view>
</template>

<script>
  import { updateUserPwd } from "@/api/system/user"

  export default {
    data() {
      return {
        user: {
          oldPassword: undefined,
          newPassword: undefined,
          confirmPassword: undefined
        },
        rules: {
          oldPassword: {
            rules: [{
              required: true,
              errorMessage: '您填写旧密码'
            }]
          },
          newPassword: {
            rules: [{
                required: true,
                errorMessage: '您填写新密码',
              },
              {
                minLength: 6,
                maxLength: 20,
                errorMessage: '请输入 6 到 20 个字符的新密码'
              }
            ]
          },
          confirmPassword: {
            rules: [{
                required: true,
                errorMessage: '您再次输入新密码'
              }, {
                validateFunction: (rule, value, data) => data.newPassword === value,
                errorMessage: '您确认两次输入的新密码一致'
              }
            ]
          }
        }
      }
    },
    onReady() {
      this.$refs.form.setRules(this.rules)
    },
    methods: {
      submit() {
        this.$refs.form.validate().then(res => {
          updateUserPwd(this.user.oldPassword, this.user.newPassword).then(response => {
            this.$modal.msgSuccess("修改成功")
          })
        })
      }
    }
  }
</script>

<style lang="scss" scoped>
  page {
    background-color: #f4f8fc;
  }

  .pwd-page {
    min-height: 100vh;
    padding-top: 12px;
    padding-bottom: 24px;
  }

  .pwd-header {
    padding: 12px 4px 16px;
  }

  .pwd-title {
    color: #17385c;
    font-size: 22px;
    line-height: 30px;
    font-weight: 700;
  }

  .pwd-desc {
    margin-top: 6px;
    color: #6f7f92;
    font-size: 13px;
    line-height: 20px;
  }

  .pwd-card {
    padding: 18px 16px 20px;
    border: 1px solid #dfeaf5;
    border-radius: 6px;
    background: #ffffff;
  }

  .pwd-field {
    margin-bottom: 12px;
  }

  .pwd-field__label {
    margin-bottom: 8px;
    color: #243042;
    font-size: 14px;
    line-height: 20px;
    font-weight: 600;
  }

  .pwd-field ::v-deep .uni-forms-item {
    margin-bottom: 0;
  }

  .pwd-field ::v-deep .uni-easyinput__content {
    min-height: 44px;
    border-color: #dfeaf5 !important;
    border-radius: 6px !important;
    background: #fbfdff !important;
  }

  .pwd-submit {
    height: 44px;
    line-height: 44px;
    margin-top: 8px;
    border: 1px solid rgba(31, 125, 183, 0.46);
    border-radius: 6px;
    background: rgba(31, 125, 183, 0.04);
    color: #1f7db7;
    font-size: 15px;
    font-weight: 600;
  }

  .pwd-submit::after {
    border: 0;
  }
</style>
