/* 系统管理端：统计看板、基础数据维护、账号权限、操作日志（zzj/123） */
var X = window.Xixin;
var activeMenu = 'stats';

async function login() {
  try {
    var d = await X.api('/api/auth/admin/login', { method: 'POST', body: {
      username: document.getElementById('username').value,
      password: document.getElementById('password').value
    }});
    X.setToken(d.token); X.setUser(d);
    document.getElementById('loginView').style.display = 'none';
    document.getElementById('mainView').style.display = 'flex';
    document.getElementById('adminTag').textContent = d.name + ' (' + d.username + ')';
    await renderPage();
  } catch (e) { X.toast(e.message, 'err'); }
}
function logout() {
  X.api('/api/auth/logout', { method: 'POST' }).catch(function () {});
  X.setToken(''); X.setUser('');
  document.getElementById('mainView').style.display = 'none';
  document.getElementById('loginView').style.display = 'flex';
}
function go(id) {
  activeMenu = id;
  document.querySelectorAll('#menu button').forEach(function (b) { b.classList.toggle('active', b.dataset.id === id); });
  renderPage();
}
async function renderPage() {
  var titles = { stats: '业务统计', base: '基础数据维护', accounts: '账号与权限', logs: '操作日志审计' };
  document.getElementById('pageTitle').textContent = titles[activeMenu];
  var box = document.getElementById('content');
  box.innerHTML = '<div class="empty">加载中...</div>';
  try {
    if (activeMenu === 'stats') return await renderStats(box);
    if (activeMenu === 'base') return await renderBase(box);
    if (activeMenu === 'accounts') return await renderAccounts(box);
    if (activeMenu === 'logs') return await renderLogs(box);
  } catch (e) {
    box.innerHTML = '<div class="card">' + X.empty(e.message) + '</div>';
    if (e.message.indexOf('登录') >= 0) logout();
  }
}
function bars(map) {
  var entries = Object.keys(map || {}).map(function (k) { return [k, map[k]]; });
  var max = Math.max.apply(null, entries.map(function (e) { return e[1]; }).concat([1]));
  return entries.map(function (e) {
    return '<div class="bar-row"><span class="name">' + X.esc(e[0]) + '</span>' +
      '<div class="bar-track"><div class="bar-fill" style="width:' + (e[1] * 100 / max) + '%"></div></div>' +
      '<span class="val">' + e[1] + '</span></div>';
  }).join('');
}
async function renderStats(box) {
  var s = await X.api('/api/admin/statistics');
  box.innerHTML = '<div class="grid cols-4">' +
    [['患者档案', s.patients], ['预约总数', s.appointments], ['待体检预约', s.waitingAppointments], ['体检记录', s.examRecords],
     ['已发布报告', s.publishedReports], ['结果明细数', s.resultCount], ['异常结果', s.abnormalCount], ['危急值', s.criticalCount]
    ].map(function (x) {
      return '<div class="stat"><div class="lbl">' + x[0] + '</div><div class="num">' + x[1] + '</div></div>';
    }).join('') + '</div>' +
    '<div class="grid cols-2" style="margin-top:14px">' +
      '<div class="card"><h3>科室工作量（结果录入数）</h3>' + bars(s.deptWorkload) + '</div>' +
      '<div class="card"><h3>套餐预约分布</h3>' + bars(s.packageDistribution) +
      '<div class="muted" style="margin-top:10px">异常检出率：<b>' + s.abnormalRate + '%</b>（不含未录入项目）</div></div>' +
    '</div>';
}
async function renderBase(box) {
  var d = await X.api('/api/admin/base-data');
  box.innerHTML = '<div class="card"><h3>新增套餐（FR-30）</h3>' +
    '<div class="grid cols-4">' +
      '<div><label>套餐名称</label><input id="npName" placeholder="如 教师健康体检套餐"></div>' +
      '<div><label>类型</label><select id="npType"><option>常规</option><option>入职</option><option>深度</option><option>专项</option></select></div>' +
      '<div><label>价格（元）</label><input id="npPrice" type="number" value="599"></div>' +
      '<div><label>适用性别</label><select id="npGender"><option>不限</option><option>男</option><option>女</option></select></div>' +
    '</div><div style="margin-top:10px"><button class="btn" onclick="addPackage()">保存新套餐</button></div></div>' +
    '<div class="card"><h3>在售套餐（' + d.packages.length + ' 个）</h3><div class="table-wrap" style="max-height:320px;overflow:auto">' +
      '<table><tr><th>编号</th><th>名称</th><th>类型</th><th>适用性别</th><th>年龄</th><th>价格</th><th>项目数</th></tr>' +
      d.packages.map(function (p) {
        return '<tr><td>' + p.id + '</td><td>' + X.esc(p.name) + '</td><td>' + X.esc(p.type) + '</td><td>' + X.esc(p.genderLimit) +
          '</td><td>' + p.ageMin + '-' + p.ageMax + '</td><td>¥' + p.price.toFixed(0) + '</td><td>' + p.itemIds.length + '</td></tr>';
      }).join('') + '</table></div></div>' +
    '<div class="grid cols-2"><div class="card"><h3>危急值规则（5 条）</h3>' +
      '<table><tr><th>项目</th><th>下限</th><th>上限</th></tr>' + d.criticalRules.map(function (c) {
        return '<tr><td>' + X.esc(c.itemName) + '</td><td>' + c.low + '</td><td>' + c.high + '</td></tr>';
      }).join('') + '</table></div>' +
      '<div class="card"><h3>体检项目（' + d.items.length + ' 项，展示前 30）</h3><div class="table-wrap" style="max-height:260px;overflow:auto">' +
      '<table><tr><th>编号</th><th>编码</th><th>名称</th><th>科室</th><th>类型</th><th>参考</th></tr>' +
      d.items.slice(0, 30).map(function (i) {
        return '<tr><td>' + i.id + '</td><td>' + X.esc(i.code) + '</td><td>' + X.esc(i.name) + '</td><td>' + X.esc(i.dept) +
          '</td><td>' + X.esc(i.type) + '</td><td>' + X.esc(i.refRange) + '</td></tr>';
      }).join('') + '</table></div></div></div>';
}
async function addPackage() {
  try {
    await X.api('/api/admin/packages', { method: 'POST', body: {
      name: document.getElementById('npName').value,
      type: document.getElementById('npType').value,
      price: Number(document.getElementById('npPrice').value),
      genderLimit: document.getElementById('npGender').value
    }});
    X.toast('套餐新增成功');
    await renderPage();
  } catch (e) { X.toast(e.message, 'err'); }
}
async function renderAccounts(box) {
  var list = await X.api('/api/admin/accounts');
  box.innerHTML = '<div class="card"><h3>账号与权限（10 个账号，密码统一 123）</h3>' +
    '<div class="table-wrap"><table><tr><th>工号</th><th>账号</th><th>姓名</th><th>角色</th><th>科室</th><th>入口</th><th>权限范围</th></tr>' +
    list.map(function (a) {
      return '<tr><td>' + a.id + '</td><td><b>' + X.esc(a.username) + '</b></td><td>' + X.esc(a.name) +
        '</td><td><span class="tag">' + X.esc(a.role) + '</span></td><td>' + X.esc(a.dept) + '</td><td>' + X.esc(a.entry) +
        '</td><td class="muted">' + X.esc((a.permissions || []).join(' / ')) + '</td></tr>';
    }).join('') + '</table></div></div>';
}
async function renderLogs(box) {
  var list = await X.api('/api/admin/logs');
  box.innerHTML = '<div class="card"><div class="between"><h3>操作日志（最近 ' + list.length + ' 条）</h3>' +
    '<button class="btn ghost sm" onclick="renderPage()">刷新</button></div>' +
    '<div class="table-wrap" style="max-height:600px;overflow:auto"><table><tr><th>时间</th><th>操作人</th><th>动作</th><th>对象</th><th>详情</th></tr>' +
    list.map(function (l) {
      return '<tr><td class="muted">' + X.esc(l.time) + '</td><td>' + X.esc(l.operator) + '</td><td><span class="tag">' + X.esc(l.action) +
        '</span></td><td>' + X.esc(l.target) + '</td><td>' + X.esc(l.detail) + '</td></tr>';
    }).join('') + '</table></div></div>';
}

if (X.getToken() && X.getUser() && X.getUser().role === '系统管理员') {
  document.getElementById('loginView').style.display = 'none';
  document.getElementById('mainView').style.display = 'flex';
  document.getElementById('adminTag').textContent = X.getUser().name + ' (' + X.getUser().username + ')';
  renderPage();
}
