var req = require('../../utils/request.js');
Page({
  data: { profile: {}, family: [], name: '', idCard: '', phone: '' },
  onShow: function () {
    if (!req.requireLogin()) return;
    var that = this;
    req.request('/api/patient/profile').then(function (p) { that.setData({ profile: p }); });
    req.request('/api/patient/family').then(function (f) { that.setData({ family: f }); });
  },
  onName: function (e) { this.setData({ name: e.detail.value }); },
  onCard: function (e) { this.setData({ idCard: e.detail.value }); },
  onPhone: function (e) { this.setData({ phone: e.detail.value }); },
  saveProfile: function () {
    var that = this;
    req.request('/api/patient/profile', 'POST', {
      name: this.data.name, idCard: this.data.idCard, phone: this.data.phone
    }).then(function () {
      wx.showToast({ title: '实名建档成功', icon: 'success' });
      that.onShow();
    });
  },
  viewFamily: function (e) {
    var pid = e.currentTarget.dataset.id;
    req.request('/api/patient/reports?patientId=' + pid).then(function (list) {
      wx.showModal({
        title: '家庭成员报告（' + list.length + ' 份）',
        content: list.length ? list.map(function (r) { return '#' + r.id + ' ' + r.examDate + ' ' + r.conclusion; }).join('\n') : '暂无已发布报告',
        showCancel: false
      });
    });
  },
  goPay: function () { wx.navigateTo({ url: '/pages/payment/payment' }); },
  logout: function () {
    wx.removeStorageSync('xixin_token');
    wx.removeStorageSync('xixin_user');
    wx.redirectTo({ url: '/pages/login/login' });
  }
});
