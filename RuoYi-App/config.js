// 应用全局配置
module.exports = {
  // 后端服务地址（真机调试请用电脑局域网 IP；localhost 在手机上指向手机自身，会报「接口连接异常」）
  // baseUrl: 'http://localhost:8887',
  baseUrl: 'http://abc.efejy.com/igs-api',
  // 应用信息
  appInfo: {
    // 应用名称
    name: "智能阅卷系统",
    // 应用版本
    version: "1.0.0",
    // 应用logo
    logo: "/static/logo.png",
    // 官方网站
    site_url: "",
    // 政策协议
    agreements: [{
        title: "隐私协议",
        content: "本系统用于教师在线阅卷与成绩分析。用户信息仅用于登录、权限校验和阅卷操作记录。"
      },
      {
        title: "用户服务协议",
        content: "账号仅限授权教师使用。请按所授班级与科目的阅卷权限进行打分、复核和成绩查看。"
      }
    ]
  }
}
