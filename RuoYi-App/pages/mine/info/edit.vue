<template>
  <view class="mine-edit-page">
    <view class="mine-edit-panel">
      <uni-forms ref="form" :model="user" labelWidth="82px">
        <uni-forms-item label="用户昵称" name="nickName">
          <uni-easyinput v-model="user.nickName" placeholder="请输入您的昵称" />
        </uni-forms-item>
        <uni-forms-item label="手机号码" name="phonenumber">
          <uni-easyinput v-model="user.phonenumber" placeholder="请输入您的手机号码" />
        </uni-forms-item>
        <uni-forms-item label="邮箱" name="email">
          <uni-easyinput v-model="user.email" placeholder="请输入您的邮箱" />
        </uni-forms-item>
        <uni-forms-item label="性别" name="sex" required>
          <uni-data-checkbox v-model="user.sex" :localdata="sexs" />
        </uni-forms-item>
      </uni-forms>
      <button class="mine-edit-submit" @click="submit">保存资料</button>
    </view>
  </view>
</template>

<script>
  import { getUserProfile } from "@/api/system/user"
  import { updateUserProfile } from "@/api/system/user"

  export default {
    data() {
      return {
        user: {
          nickName: "",
          phonenumber: "",
          email: "",
          sex: ""
        },
        sexs: [{
          text: '男',
          value: "0"
        }, {
          text: '女',
          value: "1"
        }],
        rules: {
          nickName: {
            rules: [{
              required: true,
              errorMessage: '您填写用户昵称'
            }]
          },
          phonenumber: {
            rules: [{
              required: true,
              errorMessage: '您填写手机号码'
            }, {
              pattern: /^1[3|4|5|6|7|8|9][0-9]\d{8}$/,
              errorMessage: '请输入正确的手机号码'
            }]
          },
          email: {
            rules: [{
              required: true,
              errorMessage: '您填写邮箱地址'
            }, {
              format: 'email',
              errorMessage: '请输入正确的邮箱地址'
            }]
          }
        }
      }
    },
    onLoad() {
      this.getUser()
    },
    onReady() {
      this.$refs.form.setRules(this.rules)
    },
    methods: {
      getUser() {
        getUserProfile().then(response => {
          this.user = response.data
        })
      },
      submit(ref) {
        this.$refs.form.validate().then(res => {
          updateUserProfile(this.user).then(response => {
            this.$store.dispatch('GetInfo').then(() => {
              this.$modal.msgSuccess("修改成功")
            })
          })
        })
      }
    }
  }
</script>

<style lang="scss" scoped>
  page {
    background-color: #f5f7fb;
  }

  .mine-edit-page {
    min-height: 100vh;
    padding: 8px 8px 24px;
    background: #f5f7fb;
  }

  .mine-edit-panel {
    padding: 10px;
    border: 1px solid #e7edf4;
    border-radius: 6px;
    background: #ffffff;
  }

  .mine-edit-submit {
    width: 100%;
    height: 44px;
    line-height: 44px;
    margin-top: 12px;
    border: 1px solid rgba(31, 111, 184, 0.24);
    border-radius: 6px;
    background: #ffffff;
    color: #1f6fb8;
    font-size: 15px;
    font-weight: 600;
  }

  .mine-edit-submit::after {
    border: 0;
  }
</style>
