var req = require('../../utils/request.js');
var app = getApp();
Page({
  data: { report: null, compare: null, reportId: null },
  onLoad: function (options) {
    var that = this;
    var id = options.id;
    this.setData({ reportId: id });
    req.request('/api/patient/reports/' + id).then(function (r) { that.setData({ report: r }); });
  },
  download: function () {
    var token = wx.getStorageSync('xixin_token') || '';
    wx.downloadFile({
      url: app.globalData.apiBase + '/api/patient/reports/' + this.data.reportId + '/download',
      header: { 'X-Token': token },
      success: function (res) {
        if (res.statusCode === 200) {
          wx.saveFile({
            tempFilePath: res.tempFilePath,
            success: function (saved) {
              wx.showModal({ title: '下载成功', content: '报告已保存到本地：' + saved.savedFilePath, showCancel: false });
            }
          });
        } else {
          wx.showToast({ title: '下载失败（' + res.statusCode + '）', icon: 'none' });
        }
      }
    });
  },
  loadCompare: function () {
    var that = this;
    var first = this.data.report && this.data.report.details[0];
    if (!first) return;
    req.request('/api/patient/compare?itemId=' + first.itemId).then(function (c) {
      that.setData({ compare: c });
    });
  }
});
