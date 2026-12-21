var req = require('../../utils/request.js');
Page({
  data: {
    role: 'guide', mode: '本地规则引擎（离线可用）', input: '',
    messages: [{ who: '助手', text: '您好！我是熙心健康体检 AI 助手，可以解答预约、套餐、体检准备与报告解读问题。' }]
  },
  onShow: function () {
    if (!req.requireLogin()) return;
    var that = this;
    req.request('/api/ai/status').then(function (s) { that.setData({ mode: s.mode }); });
  },
  setRole: function (e) { this.setData({ role: e.currentTarget.dataset.role }); },
  onInput: function (e) { this.setData({ input: e.detail.value }); },
  quick: function (e) { this.setData({ input: e.currentTarget.dataset.q }); this.send(); },
  send: function () {
    var q = (this.data.input || '').trim();
    if (!q) return;
    var msgs = this.data.messages.concat([{ who: '用户', text: q }]);
    this.setData({ input: '', messages: msgs });
    var that = this;
    req.request('/api/ai/chat', 'POST', { role: this.data.role, message: q }).then(function (r) {
      that.setData({ messages: that.data.messages.concat([{ who: '助手', text: r.answer }]) });
    });
  }
});
