var req = require('../../utils/request.js');
Page({
  data: {
    index: 1,
    logging: false,
    patients: [
      { id: 2026001, label: '2026001 张伟体检（含授权家属）' },
      { id: 2026002, label: '2026002 李芳体检（3 份历史报告）' },
      { id: 2026003, label: '2026003 王娜体检' },
      { id: 2026005, label: '2026005 陈静体检' }
    ]
  },
  onPick: function (e) { this.setData({ index: Number(e.detail.value) }); },
  needLogin: function () {
    wx.showToast({ title: '请先点击「微信一键登录」', icon: 'none' });
  },
  // 登录成功统一收尾：写入 token / 用户信息并进入套餐页
  finishLogin: function (user) {
    wx.setStorageSync('xixin_token', user.token);
    wx.setStorageSync('xixin_user', user);
    getApp().globalData.user = user;
    this.setData({ logging: false });
    wx.showToast({ title: '欢迎 ' + user.realname, icon: 'success' });
    setTimeout(function () { wx.switchTab({ url: '/pages/packages/packages' }); }, 500);
  },
  runLogin: function (code, pid) {
    var that = this;
    this.setData({ logging: true });
    req.request('/api/auth/patient/login', 'POST', { code: code, patientId: pid })
      .then(function (user) { that.finishLogin(user); })
      .catch(function () { that.setData({ logging: false }); });
  },
  doLogin: function () {
    var that = this;
    if (this.data.logging) return;
    var pid = this.data.patients[this.data.index].id;
    var started = false;
    var timer = null;
    function start(code) {
      if (started) return;
      started = true;
      clearTimeout(timer);
      that.runLogin(code || ('wx_demo_' + pid), pid);
    }
    // 先给按钮反馈，避免真机 wx.login 迟迟不回调时看起来「点了没反应」
    this.setData({ logging: true });
    // 3 秒兜底：真机弱网或授权异常导致 wx.login 不回调时，直接用演示 code 登录
    timer = setTimeout(function () {
      console.warn('[xixin] wx.login 超时，改用演示 code 继续登录');
      start('wx_demo_' + pid);
    }, 3000);
    wx.login({
      success: function (res) { start(res.code || ('wx_demo_' + pid)); },
      fail: function () { start('wx_demo_' + pid); }
    });
  },
  // 演示登录：不依赖 wx.login / 微信授权，直接按所选患者档案登录（真机授权异常时的兜底入口）
  demoLogin: function () {
    if (this.data.logging) return;
    var pid = this.data.patients[this.data.index].id;
    this.runLogin('wx_demo_' + pid, pid);
  }
});
