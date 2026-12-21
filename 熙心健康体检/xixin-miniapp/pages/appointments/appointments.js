var req = require('../../utils/request.js');
Page({
  data: {
    list: [], rescheduleId: null,
    rawDays: [], dateLabels: [], dateIdx: 0, timeLabels: [], timeIdx: 0
  },
  onShow: function () { if (req.requireLogin()) this.load(); },
  load: function () {
    var that = this;
    req.request('/api/patient/appointments').then(function (list) {
      // 附带缴费状态
      req.request('/api/payment/list').then(function (pays) {
        var map = {};
        pays.forEach(function (p) { map[p.appointmentId] = p.status; });
        list.forEach(function (a) { a.payStatus = map[a.id] || '待支付'; });
        that.setData({ list: list });
      }).catch(function () {
        list.forEach(function (a) { a.payStatus = '待支付'; });
        that.setData({ list: list });
      });
    });
  },
  goPay: function (e) {
    wx.navigateTo({ url: '/pages/payment/payment?appointmentId=' + e.currentTarget.dataset.id });
  },
  cancel: function (e) {
    var id = e.currentTarget.dataset.id;
    var that = this;
    wx.showModal({
      title: '取消预约', content: '确认取消预约单 ' + id + '？名额将立即释放。',
      success: function (r) {
        if (!r.confirm) return;
        req.request('/api/patient/appointments/' + id + '/cancel', 'POST').then(function () {
          wx.showToast({ title: '已取消', icon: 'success' });
          that.load();
        });
      }
    });
  },
  openReschedule: function (e) {
    var that = this;
    req.request('/api/patient/slots?days=14').then(function (days) {
      that.setData({
        rescheduleId: e.currentTarget.dataset.id,
        rawDays: days,
        dateLabels: days.map(function (d) { return d.date; }),
        dateIdx: 0,
        timeLabels: days[0].slots.filter(function (s) { return s.available; }).map(function (s) { return s.time + '（余' + s.remain + '）'; }),
        timeIdx: 0
      });
    });
  },
  onDate: function (e) {
    var i = Number(e.detail.value);
    var day = this.data.rawDays[i];
    this.setData({
      dateIdx: i,
      timeLabels: day.slots.filter(function (s) { return s.available; }).map(function (s) { return s.time + '（余' + s.remain + '）'; }),
      timeIdx: 0
    });
  },
  onTime: function (e) { this.setData({ timeIdx: Number(e.detail.value) }); },
  confirmReschedule: function () {
    var day = this.data.rawDays[this.data.dateIdx];
    var slot = day.slots.filter(function (s) { return s.available; })[this.data.timeIdx];
    if (!slot) return;
    var that = this;
    req.request('/api/patient/appointments/' + this.data.rescheduleId + '/reschedule', 'POST', {
      examDate: day.date, timeSlot: slot.time
    }).then(function () {
      wx.showToast({ title: '改约成功', icon: 'success' });
      that.setData({ rescheduleId: null });
      that.load();
    });
  },
  closeReschedule: function () { this.setData({ rescheduleId: null }); }
});
