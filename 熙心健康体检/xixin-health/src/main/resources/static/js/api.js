/** 统一请求封装：自动注入 X-Token，统一解包 Result{code,message,data} */
(function (global) {
  var TOKEN_KEY = 'xixin_token';
  function getToken() { return localStorage.getItem(TOKEN_KEY) || ''; }
  function setToken(t) {
    if (t) localStorage.setItem(TOKEN_KEY, t); else localStorage.removeItem(TOKEN_KEY);
  }
  function getUser() {
    try { return JSON.parse(localStorage.getItem('xixin_user') || 'null'); } catch (e) { return null; }
  }
  function setUser(u) {
    if (u) localStorage.setItem('xixin_user', JSON.stringify(u)); else localStorage.removeItem('xixin_user');
  }
  function toast(msg, type) {
    var old = document.querySelector('.toast');
    if (old) old.remove();
    var el = document.createElement('div');
    el.className = 'toast ' + (type || 'ok');
    el.textContent = msg || '';
    document.body.appendChild(el);
    setTimeout(function () { if (el.parentNode) el.remove(); }, 3000);
  }
  async function api(path, options) {
    options = options || {};
    var headers = { 'Content-Type': 'application/json' };
    var token = getToken();
    if (token) headers['X-Token'] = token;
    var opt = {
      method: options.method || 'GET',
      headers: headers,
      body: options.body ? JSON.stringify(options.body) : undefined
    };
    var resp;
    try { resp = await fetch(path, opt); }
    catch (e) { throw new Error('无法连接服务端，请确认 8091 端口已启动'); }
    var json;
    try { json = await resp.json(); }
    catch (e) { throw new Error('服务端返回格式异常（HTTP ' + resp.status + '）'); }
    if (json.code !== 200) {
      if (json.code === 401 && path.indexOf('/login') < 0) setToken('');
      throw new Error(json.message || json.msg || '请求失败');
    }
    return json.data;
  }
  function esc(s) {
    return String(s == null ? '' : s)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  }
  function flagTag(flag) {
    var cls = flag === '危急' || flag === '偏高' || flag === '偏低' ? 'red'
      : flag === '正常' ? 'green' : 'gray';
    return '<span class="tag ' + cls + '">' + esc(flag) + '</span>';
  }
  function statusTag(s) {
    var cls = s === '已发布' || s === '待体检' || s === '终审通过' ? 'green'
      : s === '已取消' || s === '草稿' ? 'gray'
      : s === '在检' || s === '待审核' || s === '待总检' ? 'amber' : '';
    return '<span class="tag ' + cls + '">' + esc(s) + '</span>';
  }
  function empty(text) {
    return '<div class="empty"><div class="icon">◌</div>' + esc(text || '暂无数据') + '</div>';
  }
  function modal(title, contentHtml, onOk) {
    var mask = document.createElement('div');
    mask.className = 'modal-mask';
    mask.innerHTML = '<div class="modal"><div class="between"><h3>' + esc(title) + '</h3>' +
      '<button class="btn gray sm" data-close>关闭</button></div><div class="m-body">' + contentHtml + '</div>' +
      (onOk ? '<div class="row" style="justify-content:flex-end;margin-top:14px"><button class="btn gray" data-close>取消</button><button class="btn" data-ok>确认</button></div>' : '') +
      '</div>';
    document.body.appendChild(mask);
    mask.querySelectorAll('[data-close]').forEach(function (b) { b.onclick = function () { mask.remove(); }; });
    mask.onclick = function (e) { if (e.target === mask) mask.remove(); };
    var ok = mask.querySelector('[data-ok]');
    if (ok) ok.onclick = async function () {
      try { await onOk(mask); mask.remove(); } catch (e) { toast(e.message, 'err'); }
    };
    return mask;
  }
  global.Xixin = {
    api: api, toast: toast, esc: esc, getToken: getToken, setToken: setToken,
    getUser: getUser, setUser: setUser, flagTag: flagTag, statusTag: statusTag,
    empty: empty, modal: modal
  };
})(window);
