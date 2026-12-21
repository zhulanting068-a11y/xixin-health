var req = require('../../utils/request.js');
Page({
  data: {
    pkg: null, rawDays: [], days: [], slots: [], selectedDate: '', selectedTime: '',
    extraIds: [], total: 0
  },
  onLoad: function (options) {
    var that = this;
    req.request('/api/patient/packages/' + options.id).then(function (p) {
      that.setData({ pkg: p, total: p.price });
    });
    req.request('/api/patient/slots?days=14').then(function (days) {
      var list = days.map(function (d) { return { date: d.date, short: d.date.slice(5) }; });
      that.setData({ rawDays: days, days: list });
      if (list.length) that.pickDate({ currentTarget: { dataset: { date: list[0].date } } });
    });
  },
  onExtras: function (e) {
    var ids = e.detail.value.map(Number);
    var sum = this.data.pkg.price;
    ids.forEach(function (id) {
      var it = this.data.pkg.extraItems.find(function (x) { return x.id === id; });
      if (it) sum += it.price;
    }, this);
    this.setData({ extraIds: ids, total: sum });
  },
  pickDate: function (e) {
    var d = e.currentTarget.dataset.date;
    var found = this.data.rawDays.find(function (x) { return x.date === d; });
    this.setData({ selectedDate: d, selectedTime: '', slots: found ? found.slots : [] });
  },
  pickTime: function (e) {
    if (this.data.selectedDate) this.setData({ selectedTime: e.currentTarget.dataset.time });
  },
  submit: function () {
    if (!this.data.selectedDate || !this.data.selectedTime) {
      return wx.showToast({ title: '请选择日期与时段', icon: 'none' });
    }
    var that = this;
    req.request('/api/patient/appointments', 'POST', {
      packageId: this.data.pkg.id,
      extraItemIds: this.data.extraIds,
      examDate: this.data.selectedDate,
      timeSlot: this.data.selectedTime
    }).then(function (res) {
      wx.showToast({ title: '预约成功，请支付', icon: 'success' });
      var aid = res && res.appointment && res.appointment.id;
      setTimeout(function () {
        wx.navigateTo({ url: '/pages/payment/payment' + (aid ? '?appointmentId=' + aid : '') });
      }, 600);
    });
  }
});
