var req = require('../../utils/request.js');
Page({
  data: { list: [] },
  onShow: function () {
    if (!req.requireLogin()) return;
    var that = this;
    req.request('/api/patient/reports').then(function (list) { that.setData({ list: list }); });
  },
  openDetail: function (e) {
    wx.navigateTo({ url: '/pages/reportDetail/reportDetail?id=' + e.currentTarget.dataset.id });
  }
});
