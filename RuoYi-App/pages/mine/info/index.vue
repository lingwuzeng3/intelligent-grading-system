<template>
  <view class="container mine-info-page">
    <view class="mine-info-header">
      <view class="mine-info-header__title">基本资料</view>
      <view class="mine-info-header__action" @click="goEdit">
        <uni-icons type="compose" size="14" color="#1f6fb8" />
        <text class="mine-info-header__action-text">编辑</text>
      </view>
    </view>
    <view class="mine-info-card">
      <view v-for="item in infoRows" :key="item.label" class="mine-info-row">
        <view class="mine-info-row__icon" :style="{ color: item.color }">
          <uni-icons :type="item.icon" size="18" color="inherit" />
        </view>
        <view class="mine-info-row__main">
          <view class="mine-info-row__label">{{ item.label }}</view>
          <view class="mine-info-row__value" :class="{ 'mine-info-row__value--phone': item.phone }" @click="callPhone(item, $event)">{{ item.value || '-' }}</view>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
  import { getUserProfile } from "@/api/system/user"
  import { dialPhone, isPhoneLikeField } from "@/utils/phoneDialer"

  export default {
    data() {
      return {
        user: {},
        roleGroup: "",
        postGroup: ""
      }
    },
    computed: {
      infoRows() {
        return [
          { label: '昵称', value: this.user.nickName, icon: 'person', color: '#1f6fb8' },
          { label: '手机号码', value: this.user.phonenumber, icon: 'phone', color: '#1f6fb8', phone: isPhoneLikeField('phonenumber', '手机号码', this.user.phonenumber) },
          { label: '邮箱', value: this.user.email, icon: 'email', color: '#1f6fb8' },
          { label: '岗位', value: this.postGroup, icon: 'auth', color: '#1f6fb8' },
          { label: '角色', value: this.roleGroup, icon: 'staff', color: '#1f6fb8' },
          { label: '创建日期', value: this.user.createTime, icon: 'calendar', color: '#1f6fb8' }
        ]
      }
    },
    onLoad() {
      this.getUser()
    },
    onShow() {
      this.getUser()
    },
    methods: {
      getUser() {
        getUserProfile().then(response => {
          this.user = response.data
          this.roleGroup = response.roleGroup
          this.postGroup = response.postGroup
        })
      },
      callPhone(item, event) {
        if (!item || !item.phone) return
        if (event && event.stopPropagation) event.stopPropagation()
        dialPhone(item.value)
      },
      goEdit() {
        this.$tab.navigateTo('/pages/mine/info/edit')
      }
    }
  }
</script>

<style lang="scss" scoped>
  page {
    background-color: #f5f7fb;
  }

  .mine-info-page {
    min-height: 100vh;
    padding: 6px 6px 24px;
    background: #f5f7fb;
  }

  .mine-info-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 4px 8px 8px;
  }

  .mine-info-header__title {
    font-size: 13px;
    font-weight: 600;
    color: #6b7c90;
  }

  .mine-info-header__action {
    display: flex;
    align-items: center;
    gap: 3px;
    padding: 3px 8px;
    border-radius: 12px;
    background: rgba(31, 111, 184, 0.08);
  }

  .mine-info-header__action-text {
    font-size: 12px;
    color: #1f6fb8;
  }

  .mine-info-card {
    border: 1px solid #e7edf4;
    border-radius: 6px;
    background: #ffffff;
    box-shadow: none;
    overflow: hidden;
  }

  .mine-info-row {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 14px;
    border-bottom: 1px solid #eef2f6;
  }

  .mine-info-row:last-child {
    border-bottom: 0;
  }

  .mine-info-row__icon {
    width: 34px;
    height: 34px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 0;
    background: transparent;
    box-shadow: none;
  }

  .mine-info-row__main {
    flex: 1 1 auto;
    min-width: 0;
  }

  .mine-info-row__label {
    color: #7f8a99;
    font-size: 12px;
    line-height: 18px;
  }

  .mine-info-row__value {
    margin-top: 3px;
    color: #243042;
    font-size: 14px;
    line-height: 20px;
    font-weight: 600;
    word-break: break-all;
  }

  .mine-info-row__value--phone {
    color: #1f6fb8;
    font-weight: 650;
    text-decoration: underline;
    text-decoration-thickness: 1px;
    text-underline-offset: 3px;
  }
</style>
