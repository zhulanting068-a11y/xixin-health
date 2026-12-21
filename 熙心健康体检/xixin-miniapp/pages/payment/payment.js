var req = require('../../utils/request.js');
Page({
  data: { list: [], current: null },
  onLoad: function (options) {
    if (!req.requireLogin()) return;
    // 从预约页跳转时带 appointmentId，可先创建/获取支付单
    this.appointmentId = options.appointmentId || null;
  },
  onShow: function () {
    if (!req.requireLogin()) return;
    this.load();
  },
  load: function () {
    var that = this;
    req.request('/api/payment/list').then(function (list) {
      that.setData({ list: list });
      if (that.appointmentId) {
        var found = list.filter(function (p) { return p.appointmentId == that.appointmentId; })[0];
        if (found) that.setData({ current: found });
        else {
          req.request('/api/payment/create', 'POST', { appointmentId: Number(that.appointmentId) }).then(function (p) {
            that.setData({ current: p });
            that.load();
          });
        }
      }
    });
  },
  open: function (e) {
    this.setData({ current: this.data.list.filter(function (p) { return p.id == e.currentTarget.dataset.id; })[0] });
  },
  pay: function (e) {
    var that = this;
    var id = e.currentTarget.dataset.id;
    var method = e.currentTarget.dataset.method;
    wx.showModal({
      title: '确认支付',
      content: '使用「' + method + '」支付 ¥' + that.data.current.amount + '？',
      success: function (r) {
        if (!r.confirm) return;
        req.request('/api/payment/pay', 'POST', { paymentId: Number(id), method: method }).then(function (p) {
          wx.showToast({ title: '支付成功', icon: 'success' });
          that.setData({ current: p });
          that.load();
        });
      }
    });
  }
});
