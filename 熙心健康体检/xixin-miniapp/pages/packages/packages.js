var req = require('../../utils/request.js');
Page({
  data: { genders: ['不限', '男', '女'], genderIdx: 0, age: '', maxPrice: '', list: [] },
  onShow: function () {
    if (!req.requireLogin()) return;
    this.load();
  },
  onGender: function (e) { this.setData({ genderIdx: Number(e.detail.value) }); },
  onAge: function (e) { this.setData({ age: e.detail.value }); },
  onPrice: function (e) { this.setData({ maxPrice: e.detail.value }); },
  load: function () {
    var that = this;
    var q = [];
    if (this.data.genderIdx > 0) q.push('gender=' + (this.data.genderIdx === 1 ? '男' : '女'));
    if (this.data.age) q.push('age=' + this.data.age);
    if (this.data.maxPrice) q.push('maxPrice=' + this.data.maxPrice);
    req.request('/api/patient/packages' + (q.length ? '?' + q.join('&') : ''))
      .then(function (list) { that.setData({ list: list }); });
  },
  openDetail: function (e) {
    wx.navigateTo({ url: '/pages/packageDetail/packageDetail?id=' + e.currentTarget.dataset.id });
  }
});
