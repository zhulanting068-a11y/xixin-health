App({
  globalData: {
    // 后端地址列表（按顺序自动尝试，见 utils/request.js）：
    // 第 1 项：内网穿透公网 HTTPS 地址，手机用 5G / 任意 Wi-Fi 都能访问（隧道重启后地址会变，需替换）。
    // 第 2 项：电脑局域网 IPv4，与电脑同一 Wi-Fi 时更快（换网络后用 ipconfig 查新 IPv4 替换）。
    // 第 3 项：localhost，供微信开发者工具模拟器兜底；上线时只保留已备案的 HTTPS 正式域名。
    apiBases: ['https://1972502cdda131.app.lhr.life', 'http://10.100.96.20:8091', 'http://localhost:8091'],
    apiBaseIndex: 0,
    apiBase: 'https://1972502cdda131.app.lhr.life',
    user: null
  },
  onLaunch: function () {
    var user = wx.getStorageSync('xixin_user');
    if (user) this.globalData.user = user;
  }
});
