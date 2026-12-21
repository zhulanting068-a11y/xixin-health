/** 微信小程序统一请求封装：wx.login -> code -> token -> X-Token 注入
 *  支持多地址自动回退与超时控制：内网穿透 HTTPS -> 局域网 IP -> localhost */
function request(path, method, data) {
  return new Promise(function (resolve, reject) {
    var app = getApp();
    var token = wx.getStorageSync('xixin_token') || '';
    var header = { 'Content-Type': 'application/json' };
    if (token) header['X-Token'] = token;
    var bases = (app && app.globalData && app.globalData.apiBases) || [];
    var idx = (app && app.globalData && app.globalData.apiBaseIndex) || 0;
    var currentBase = (app && app.globalData && app.globalData.apiBase) || bases[idx] || '';
    var isHttps = /^https:\/\//.test(currentBase);
    wx.request({
      url: currentBase + path,
      method: method || 'GET',
      data: data || {},
      header: header,
      // 连不上时不能干等默认 60 秒：公网隧道给 8 秒（经公网中转略慢），局域网/localhost 给 4 秒
      timeout: isHttps ? 8000 : 4000,
      success: function (res) {
        var body = res.data || {};
        if (body.code === 200) return resolve(body.data);
        if (body.code === 401) {
          wx.removeStorageSync('xixin_token');
          wx.removeStorageSync('xixin_user');
        }
        wx.showToast({ title: body.message || body.msg || '请求失败', icon: 'none' });
        reject(new Error(body.message || '请求失败'));
      },
      fail: function (err) {
        // 当前地址连不上时，自动切换到下一个候选地址继续尝试
        var next = idx + 1;
        if (next < bases.length) {
          app.globalData.apiBaseIndex = next;
          app.globalData.apiBase = bases[next];
          console.warn('[xixin] ' + currentBase + ' 连接失败，切换为 ' + app.globalData.apiBase);
          request(path, method, data).then(resolve, reject);
          return;
        }
        console.error('[xixin] 无法连接 ' + currentBase + path, err);
        wx.showToast({ title: '连不上服务端：检查网络或隧道是否在线', icon: 'none', duration: 2500 });
        reject(new Error('网络异常'));
      }
    });
  });
}
function requireLogin() {
  if (!wx.getStorageSync('xixin_token')) {
    wx.redirectTo({ url: '/pages/login/login' });
    return false;
  }
  return true;
}
module.exports = { request: request, requireLogin: requireLogin };
