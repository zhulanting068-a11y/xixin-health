/* 患者端（HTML5 模拟微信小程序）：完整闭环 登录→建档→套餐→预约→报告→AI */
var X = window.Xixin;
var currentTab = 'home';
var state = {
  slots: [], pkgFilter: {}, selectedPkg: null, selectedDate: '', selectedTime: '',
  selectedExtras: [], aiRole: 'guide', aiMessages: []
};

async function doLogin() {
  try {
    var pid = Number(document.getElementById('loginPatient').value);
    var data = await X.api('/api/auth/patient/login', { method: 'POST', body: { patientId: pid } });
    X.setToken(data.token);
    X.setUser(data);
    await enterMain();
    X.toast('登录成功，欢迎 ' + data.realname);
  } catch (e) { X.toast(e.message, 'err'); }
}
function logout() {
  X.api('/api/auth/logout', { method: 'POST' }).catch(function () {});
  X.setToken(''); X.setUser('');
  document.getElementById('mainView').style.display = 'none';
  document.getElementById('loginView').style.display = '';
}
async function enterMain() {
  var u = X.getUser();
  document.getElementById('loginView').style.display = 'none';
  document.getElementById('mainView').style.display = '';
  document.getElementById('headerSub').textContent = (u.realname || '体检人') + ' · 档案 ' + u.patientId;
  await renderTab(currentTab);
}
document.getElementById('tabbar').addEventListener('click', function (e) {
  var b = e.target.closest('button[data-tab]');
  if (!b) return;
  document.querySelectorAll('#tabbar button').forEach(function (x) { x.classList.remove('active'); });
  b.classList.add('active');
  currentTab = b.dataset.tab;
  renderTab(currentTab);
});

async function renderTab(tab) {
  var box = document.getElementById('pageBody');
  box.innerHTML = '<div class="empty">加载中...</div>';
  try {
    if (tab === 'home') return await renderHome(box);
    if (tab === 'packages') return await renderPackages(box);
    if (tab === 'appointments') return await renderAppointments(box);
    if (tab === 'reports') return await renderReports(box);
    if (tab === 'ai') return await renderAi(box);
    if (tab === 'mine') return await renderMine(box);
  } catch (e) {
    box.innerHTML = '<div class="card">' + X.empty(e.message) + '</div>';
    if (e.message.indexOf('登录') >= 0) logout();
  }
}

/* ---------------- 首页 ---------------- */
async function renderHome(box) {
  var u = X.getUser();
  var apps = await X.api('/api/patient/appointments');
  var reports = await X.api('/api/patient/reports');
  box.innerHTML =
    '<div class="banner"><div style="font-size:17px;font-weight:700">您好，' + X.esc(u.realname) + '</div>' +
    '<div style="font-size:12px;opacity:.9;margin-top:4px">体检档案 ' + u.patientId + ' · 健康从一次认真体检开始</div></div>' +
    '<div class="grid cols-3">' +
      '<div class="card" style="text-align:center;padding:14px 6px" onclick="gotoTab(\'packages\')"><div style="font-size:22px">▤</div><div style="font-weight:600;margin-top:4px">选择套餐</div><div class="muted">12 个在售</div></div>' +
      '<div class="card" style="text-align:center;padding:14px 6px" onclick="gotoTab(\'appointments\')"><div style="font-size:22px">◷</div><div style="font-weight:600;margin-top:4px">我的预约</div><div class="muted">' + apps.filter(function (a) { return a.status === '待体检'; }).length + ' 个待体检</div></div>' +
      '<div class="card" style="text-align:center;padding:14px 6px" onclick="gotoTab(\'reports\')"><div style="font-size:22px">▣</div><div style="font-weight:600;margin-top:4px">体检报告</div><div class="muted">' + reports.length + ' 份已发布</div></div>' +
    '</div>' +
    '<div class="card"><h3>体检业务闭环</h3><div class="muted">' +
      '① 微信登录并完成实名建档 → ② 按性别/年龄筛选套餐并选加项 → ③ 选择未来 14 天号源提交预约 → ' +
      '④ 到院由护士登记生成体检号 → ⑤ 分科医生录入结果 → ⑥ 总检初审/终审 → ⑦ 报告发布后小程序查看与对比。' +
      '</div></div>' +
    '<div class="card"><h3>快捷咨询</h3><div class="muted" style="margin-bottom:8px">不确定选哪个套餐？问问 AI 导检助手。</div>' +
      '<button class="btn ghost" onclick="gotoTab(\'ai\')">✦ 进入 AI 健康助手</button></div>';
}
function gotoTab(t) {
  document.querySelector('#tabbar button[data-tab="' + t + '"]').click();
}

/* ---------------- 套餐 ---------------- */
async function renderPackages(box) {
  var f = state.pkgFilter;
  var list = await X.api('/api/patient/packages' +
    (f.gender ? '?gender=' + encodeURIComponent(f.gender) : '') +
    (f.age ? (f.gender ? '&' : '?') + 'age=' + encodeURIComponent(f.age) : '') +
    (f.maxPrice ? (f.gender || f.age ? '&' : '?') + 'maxPrice=' + encodeURIComponent(f.maxPrice) : '') +
    (f.type ? ((f.gender || f.age || f.maxPrice) ? '&' : '?') + 'type=' + encodeURIComponent(f.type) : ''));
  box.innerHTML =
    '<div class="card"><h3>套餐筛选（FR-04 / BR-03）</h3>' +
    '<div class="grid cols-2">' +
      '<div><label>适用性别</label><select id="fGender"><option value="">不限</option><option value="男"' + (f.gender === '男' ? ' selected' : '') + '>男</option><option value="女"' + (f.gender === '女' ? ' selected' : '') + '>女</option></select></div>' +
      '<div><label>年龄</label><input id="fAge" type="number" placeholder="如 30" value="' + X.esc(f.age || '') + '"></div>' +
      '<div><label>最高价（元）</label><input id="fPrice" type="number" placeholder="如 1000" value="' + X.esc(f.maxPrice || '') + '"></div>' +
      '<div><label>套餐类型</label><select id="fType"><option value="">全部</option>' +
        ['入职', '常规', '深度', '专项'].map(function (t) { return '<option value="' + t + '"' + (f.type === t ? ' selected' : '') + '>' + t + '</option>'; }).join('') +
      '</select></div>' +
    '</div><div class="row" style="margin-top:10px"><button class="btn" onclick="applyPkgFilter()">查询套餐</button>' +
      '<button class="btn gray" onclick="state.pkgFilter={};renderTab(\'packages\')">重置</button></div></div>' +
    '<div id="pkgList">' + (list.length ? list.map(function (p) {
      return '<div class="card pkg-card" onclick="openPackage(' + p.id + ')">' +
        '<div class="between"><div><b>' + X.esc(p.name) + '</b> <span class="tag">' + X.esc(p.type) + '</span></div>' +
        '<span class="price">¥' + p.price.toFixed(0) + '</span></div>' +
        '<div class="muted" style="margin-top:6px">适用：' + X.esc(p.genderLimit) + ' · ' + X.esc(p.ageRange) + ' 岁 · 含 ' + p.itemCount + ' 项检查</div></div>';
    }).join('') : X.empty('没有符合条件的套餐')) + '</div>';
}
async function applyPkgFilter() {
  state.pkgFilter = {
    gender: document.getElementById('fGender').value,
    age: document.getElementById('fAge').value,
    maxPrice: document.getElementById('fPrice').value,
    type: document.getElementById('fType').value
  };
  await renderPackages(document.getElementById('pageBody'));
}
async function openPackage(id) {
  try {
    var p = await X.api('/api/patient/packages/' + id);
    state.selectedPkg = p;
    state.selectedExtras = [];
    state.selectedDate = '';
    state.selectedTime = '';
    state.slots = await X.api('/api/patient/slots?days=14');
    var u = X.getUser();
    var modal = X.modal(p.name + ' · 套餐详情与预约',
      '<div class="between"><span class="price">¥' + p.price.toFixed(0) + '</span>' +
      '<span class="tag">' + X.esc(p.genderLimit) + ' · ' + X.esc(p.type) + '</span></div>' +
      '<div class="muted" style="margin:8px 0">含 ' + p.items.length + ' 项：' +
        p.items.map(function (i) { return X.esc(i.name); }).join('、') + '</div>' +
      '<label>可选加项（实时计价，BR-04 自动校验互斥）</label>' +
      '<div style="max-height:120px;overflow:auto;border:1px solid var(--border);border-radius:8px;margin-bottom:10px">' +
        p.extraItems.map(function (i) {
          return '<label class="row" style="padding:6px 8px;border-bottom:1px solid var(--border);margin:0;color:var(--text)">' +
            '<input type="checkbox" style="width:auto" value="' + i.id + '" onchange="toggleExtra(this)"> ' +
            X.esc(i.name) + ' <span class="muted">¥' + i.price.toFixed(0) + (i.genderLimit !== '不限' ? ' · 限' + i.genderLimit : '') + '</span></label>';
        }).join('') + '</div>' +
      '<label>选择体检日期（未来 14 天）</label><div id="dateChips" class="row"></div>' +
      '<label style="margin-top:8px">选择时段（每时段 5 人，BR-01）</label><div id="timeChips" class="grid cols-2"></div>' +
      '<div class="between" style="margin-top:12px;padding-top:10px;border-top:1px solid var(--border)">' +
        '<b>合计：<span class="price" id="totalPrice">¥' + p.price.toFixed(0) + '</span></b>' +
        '<button class="btn" onclick="submitAppointment()">确认提交预约</button></div>',
      null);
    modal.dataset.pkg = id;
    renderDateChips();
  } catch (e) { X.toast(e.message, 'err'); }
}
function toggleExtra(el) {
  var id = Number(el.value);
  if (el.checked) state.selectedExtras.push(id);
  else state.selectedExtras = state.selectedExtras.filter(function (x) { return x !== id; });
  var sum = state.selectedPkg.price;
  state.selectedExtras.forEach(function (eid) {
    var it = state.selectedPkg.extraItems.find(function (x) { return x.id === eid; });
    if (it) sum += it.price;
  });
  document.getElementById('totalPrice').textContent = '¥' + sum.toFixed(0);
}
function renderDateChips() {
  var el = document.getElementById('dateChips');
  el.innerHTML = state.slots.map(function (d) {
    var active = state.selectedDate === d.date;
    return '<button class="slot-chip' + (active ? ' active' : '') + '" onclick="pickDate(\'' + d.date + '\')">' +
      d.date.slice(5) + '</button>';
  }).join('');
  renderTimeChips();
}
function pickDate(d) {
  state.selectedDate = d; state.selectedTime = '';
  renderDateChips();
}
function renderTimeChips() {
  var el = document.getElementById('timeChips');
  var day = state.slots.find(function (d) { return d.date === state.selectedDate; });
  if (!day) { el.innerHTML = '<div class="muted" style="grid-column:1/-1">请先选择体检日期</div>'; return; }
  el.innerHTML = day.slots.map(function (s) {
    var disabled = !s.available;
    var active = state.selectedTime === s.time;
    return '<button class="slot-chip' + (active ? ' active' : '') + (disabled ? ' disabled' : '') + '"' +
      (disabled ? ' disabled' : ' onclick="pickTime(\'' + s.time + '\')"') + '>' +
      X.esc(s.time) + '<div class="muted">余 ' + s.remain + '/' + s.capacity + '</div></button>';
  }).join('');
}
function pickTime(t) { state.selectedTime = t; renderTimeChips(); }
async function submitAppointment() {
  if (!state.selectedDate || !state.selectedTime) { X.toast('请选择体检日期与时段', 'err'); return; }
  try {
    var res = await X.api('/api/patient/appointments', {
      method: 'POST',
      body: {
        packageId: state.selectedPkg.id, extraItemIds: state.selectedExtras,
        examDate: state.selectedDate, timeSlot: state.selectedTime
      }
    });
    X.toast('预约成功！预约单号 ' + res.appointment.id);
    document.querySelector('.modal-mask').remove();
    gotoTab('appointments');
  } catch (e) { X.toast(e.message, 'err'); }
}

/* ---------------- 预约记录 ---------------- */
async function renderAppointments(box) {
  var list = await X.api('/api/patient/appointments');
  box.innerHTML = '<div class="card"><div class="between"><h3>我的预约（FR-07~10）</h3>' +
    '<button class="btn sm" onclick="gotoTab(\'packages\')">+ 新建预约</button></div>' +
    (list.length ? list.map(function (a) {
      return '<div style="border-top:1px solid var(--border);padding:12px 0">' +
        '<div class="between"><b>' + X.esc(a.packageName) + '</b>' + X.statusTag(a.status) + '</div>' +
        '<div class="muted" style="margin:4px 0">预约单 ' + a.id + ' · ' + X.esc(a.examDate) + ' ' + X.esc(a.timeSlot) + '</div>' +
        '<div class="between"><span class="price" style="font-size:15px">¥' + Number(a.totalPrice).toFixed(0) + '</span>' +
        (a.status === '待体检' ? '<div class="row">' +
          '<button class="btn gray sm" onclick="doCancel(' + a.id + ')">取消预约</button>' +
          '<button class="btn ghost sm" onclick="openReschedule(' + a.id + ')">改约</button></div>' : '') +
        '</div></div>';
    }).join('') : X.empty('暂无预约，先去挑选套餐吧')) + '</div>';
}
async function doCancel(id) {
  X.modal('取消预约', '<p>确认取消预约单 <b>' + id + '</b> 吗？取消后号源将立即释放，且不可恢复。</p>', async function () {
    await X.api('/api/patient/appointments/' + id + '/cancel', { method: 'POST' });
    X.toast('已取消预约，名额已释放');
    await renderTab('appointments');
  });
}
async function openReschedule(id) {
  state.slots = await X.api('/api/patient/slots?days=14');
  state.selectedDate = ''; state.selectedTime = '';
  X.modal('改约（每张预约单限一次）',
    '<label>新体检日期</label><div id="rDate" class="row"></div>' +
    '<label style="margin-top:8px">新时段</label><div id="rTime" class="grid cols-2"></div>', null);
  document.getElementById('rDate').innerHTML = state.slots.map(function (d) {
    return '<button class="slot-chip" onclick="pickRescheduleDate(\'' + d.date + '\')">' + d.date.slice(5) + '</button>';
  }).join('');
  document.getElementById('rTime').innerHTML = '<div class="muted">请先选择日期</div>';
  document.querySelector('.modal-mask [data-ok]');
  var body = document.querySelector('.modal .m-body');
  var btn = document.createElement('button');
  btn.className = 'btn'; btn.style.marginTop = '12px'; btn.textContent = '确认改约';
  btn.onclick = async function () {
    if (!state.selectedDate || !state.selectedTime) return X.toast('请选择新日期与时段', 'err');
    try {
      await X.api('/api/patient/appointments/' + id + '/reschedule', { method: 'POST',
        body: { examDate: state.selectedDate, timeSlot: state.selectedTime } });
      document.querySelector('.modal-mask').remove();
      X.toast('改约成功');
      await renderTab('appointments');
    } catch (e) { X.toast(e.message, 'err'); }
  };
  body.appendChild(btn);
}
function pickRescheduleDate(d) {
  state.selectedDate = d; state.selectedTime = '';
  document.querySelectorAll('#rDate .slot-chip').forEach(function (b) { b.classList.remove('active'); });
  document.getElementById('rDate').querySelector('[onclick*="' + d + '"]').classList.add('active');
  var day = state.slots.find(function (x) { return x.date === d; });
  document.getElementById('rTime').innerHTML = day.slots.map(function (s) {
    return '<button class="slot-chip' + (!s.available ? ' disabled' : '') + '"' +
      (!s.available ? ' disabled' : ' onclick="pickRescheduleTime(\'' + s.time + '\')"') + '>' +
      X.esc(s.time) + '<div class="muted">余 ' + s.remain + '</div></button>';
  }).join('');
}
function pickRescheduleTime(t) {
  state.selectedTime = t;
  document.querySelectorAll('#rTime .slot-chip').forEach(function (b) { b.classList.remove('active'); });
  document.getElementById('rTime').querySelector('[onclick*="' + t + '"]').classList.add('active');
}

/* ---------------- 报告 ---------------- */
async function renderReports(box) {
  var list = await X.api('/api/patient/reports');
  box.innerHTML = '<div class="card"><h3>已发布报告（FR-11 / BR-07）</h3>' +
    (list.length ? list.map(function (r) {
      return '<div class="between" style="border-top:1px solid var(--border);padding:12px 0">' +
        '<div><b>报告 #' + r.id + '</b> <span class="tag green">v' + r.version + '</span>' +
        '<div class="muted">体检日期 ' + X.esc(r.examDate) + ' · 体检号 ' + X.esc(r.recordId) + '</div>' +
        '<div class="muted" style="margin-top:2px">' + X.esc(r.conclusion) + '</div></div>' +
        '<button class="btn sm" onclick="openReport(' + r.id + ')">查看详情</button></div>';
    }).join('') : X.empty('暂无已发布报告')) + '</div>' +
    '<div class="card"><h3>历史指标对比（FR-13 / BR-10）</h3>' +
    '<div class="row"><select id="cmpItem" style="flex:1">' +
      [1, 2, 3, 4, 5, 7, 8, 10, 11, 13].map(function (i) {
        return '<option value="' + i + '">项目 ' + i + '</option>';
      }).join('') + '</select><button class="btn" onclick="loadCompare()">查看趋势</button></div>' +
    '<div id="cmpResult" style="margin-top:10px"></div></div>';
}
async function openReport(id) {
  try {
    var r = await X.api('/api/patient/reports/' + id);
    X.modal('体检报告 #' + id + '（v' + r.version + '）',
      '<div class="muted">发布时间：' + X.esc(r.publishTime) + ' · 体检号：' + X.esc(r.recordId) + '</div>' +
      '<h4 style="margin:10px 0 4px">总检综述</h4><div>' + X.esc(r.summary) + '</div>' +
      '<h4 style="margin:10px 0 4px">体检结论</h4><div>' + X.esc(r.conclusion) + '</div>' +
      '<h4 style="margin:10px 0 4px">健康建议</h4><pre style="font-family:inherit;white-space:pre-wrap">' + X.esc(r.advice) + '</pre>' +
      '<h4 style="margin:10px 0 4px">检查结果明细（' + r.details.length + ' 项）</h4>' +
      '<div class="table-wrap" style="max-height:220px;overflow:auto"><table><tr><th>科室</th><th>项目</th><th>结果</th><th>参考</th><th>标识</th></tr>' +
      r.details.map(function (d) {
        return '<tr><td>' + X.esc(d.dept) + '</td><td>' + X.esc(d.name) + '</td><td>' + X.esc(d.value) + ' ' + X.esc(d.unit) +
          '</td><td>' + X.esc(d.refRange) + '</td><td>' + X.flagTag(d.flag) + '</td></tr>';
      }).join('') + '</table></div>' +
      '<div class="row" style="margin-top:12px"><a class="btn ghost sm" href="/api/patient/reports/' + id + '/download">下载报告</a>' +
      '<a class="btn gray sm" target="_blank" href="/api/patient/reports/' + id + '/print">打印 / 另存 PDF</a></div>', null);
  } catch (e) { X.toast(e.message, 'err'); }
}
async function loadCompare() {
  var itemId = Number(document.getElementById('cmpItem').value);
  try {
    var d = await X.api('/api/patient/compare?itemId=' + itemId);
    document.getElementById('cmpResult').innerHTML = d.series.length ?
      '<div class="muted">' + X.esc(d.itemName) + '（' + X.esc(d.unit) + '，参考 ' + X.esc(d.refRange) + '）最近 ' + d.series.length + ' 次</div>' +
      '<table style="margin-top:6px"><tr><th>体检日期</th><th>结果</th><th>标识</th></tr>' +
      d.series.map(function (s) {
        return '<tr><td>' + X.esc(s.examDate) + '</td><td>' + X.esc(s.value) + '</td><td>' + X.flagTag(s.flag) + '</td></tr>';
      }).join('') + '</table>' : X.empty('暂无该指标的历史结果');
  } catch (e) { X.toast(e.message, 'err'); }
}

/* ---------------- AI 助手 ---------------- */
async function renderAi(box) {
  var st = await X.api('/api/ai/status');
  box.innerHTML = '<div class="card"><div class="between"><h3>✦ AI 健康助手</h3><span class="tag">' + X.esc(st.mode) + '</span></div>' +
    '<div class="tabs" id="aiRoles">' +
      [['guide', '导检助手'], ['report', '报告解读'], ['health', '健康咨询']].map(function (r) {
        return '<button class="' + (state.aiRole === r[0] ? 'active' : '') + '" onclick="setAiRole(\'' + r[0] + '\')">' + r[1] + '</button>';
      }).join('') + '</div>' +
    '<div class="chat-box" id="chatBox"></div>' +
    '<div class="row"><input id="aiInput" style="flex:1" placeholder="输入问题，如：怎么预约体检？" onkeydown="if(event.key===\'Enter\')sendAi()">' +
    '<button class="btn" onclick="sendAi()">发送</button></div>' +
    '<div class="row" style="margin-top:8px">' +
      ['如何预约体检？', '体检前要空腹吗？', '报告什么时候出？', '指标偏高怎么办？'].map(function (q) {
        return '<button class="btn gray sm" onclick="quickAsk(\'' + q + '\')">' + q + '</button>';
      }).join('') + '</div></div>';
  state.aiMessages = [];
  addChat('助手', '您好！我是熙心健康体检 AI 助手，可为您解答预约、套餐、报告解读与健康建议。');
}
function setAiRole(r) { state.aiRole = r; renderTab('ai'); }
function addChat(who, text) {
  state.aiMessages.push({ who: who, text: text });
  var b = document.getElementById('chatBox');
  if (!b) return;
  b.innerHTML = state.aiMessages.map(function (m) {
    return '<div class="msg ' + (m.who === '用户' ? 'user' : '') + '"><div class="bubble">' + X.esc(m.text) + '</div></div>';
  }).join('');
  b.scrollTop = b.scrollHeight;
}
function quickAsk(q) { document.getElementById('aiInput').value = q; sendAi(); }
async function sendAi() {
  var inp = document.getElementById('aiInput');
  var msg = inp.value.trim();
  if (!msg) return;
  inp.value = '';
  addChat('用户', msg);
  try {
    var r = await X.api('/api/ai/chat', { method: 'POST', body: { role: state.aiRole, message: msg } });
    addChat('助手', r.answer);
  } catch (e) { addChat('助手', '抱歉，' + e.message); }
}

/* ---------------- 我的 / 实名建档 / 家属 ---------------- */
async function renderMine(box) {
  var p = await X.api('/api/patient/profile');
  var fam = await X.api('/api/patient/family');
  var realnamed = p.idCard && p.idCard.length >= 18;
  box.innerHTML =
    '<div class="card"><h3>个人档案' + (realnamed ? ' <span class="tag green">已实名</span>' : ' <span class="tag amber">待实名</span>') + '</h3>' +
      '<div class="muted">档案编号：' + p.id + ' · 姓名：' + X.esc(p.name) + '</div>' +
      '<div class="muted">身份证：' + X.esc(p.idCard) + ' · 性别：' + X.esc(p.gender) + '</div>' +
      '<div class="muted">出生日期：' + X.esc(p.birthDate) + ' · 手机号：' + X.esc(p.phone) + '</div>' +
      (realnamed ? '' : '<div style="margin-top:12px;padding-top:10px;border-top:1px solid var(--border)">' +
        '<b>实名建档（FR-02）</b><div class="field" style="margin-top:8px"><label>真实姓名</label><input id="pName" placeholder="请输入姓名"></div>' +
        '<div class="field"><label>18 位身份证号</label><input id="pCard" placeholder="自动推算性别与出生日期"></div>' +
        '<div class="field"><label>11 位手机号</label><input id="pPhone" placeholder="请输入手机号"></div>' +
        '<button class="btn" onclick="saveProfile()">提交实名建档</button></div>') +
    '</div>' +
    '<div class="card"><h3>家庭成员（FR-03）</h3>' +
      (fam.length ? fam.map(function (m) {
        return '<div class="between" style="border-top:1px solid var(--border);padding:8px 0">' +
          '<div><b>' + X.esc(m.name) + '</b> <span class="tag green">已授权</span>' +
          '<div class="muted">' + X.esc(m.gender) + ' · ' + X.esc(m.idCard) + '</div></div>' +
          '<button class="btn ghost sm" onclick="viewFamilyReports(' + m.id + ')">查看报告</button></div>';
      }).join('') : X.empty('暂无已授权家庭成员')) + '</div>';
}
async function saveProfile() {
  try {
    await X.api('/api/patient/profile', { method: 'POST', body: {
      name: document.getElementById('pName').value,
      idCard: document.getElementById('pCard').value,
      phone: document.getElementById('pPhone').value
    }});
    X.toast('实名建档成功，性别与年龄已自动推算');
    await renderTab('mine');
  } catch (e) { X.toast(e.message, 'err'); }
}
async function viewFamilyReports(pid) {
  try {
    var list = await X.api('/api/patient/reports?patientId=' + pid);
    X.modal('家庭成员已授权报告',
      list.length ? list.map(function (r) {
        return '<div class="between" style="border-bottom:1px solid var(--border);padding:8px 0"><div><b>报告 #' + r.id +
          '</b><div class="muted">' + X.esc(r.examDate) + ' · ' + X.esc(r.conclusion) + '</div></div>' +
          '<button class="btn sm" onclick="openReport(' + r.id + ')">查看</button></div>';
      }).join('') : X.empty('该成员暂无已发布报告'), null);
  } catch (e) { X.toast(e.message, 'err'); }
}

/* 启动：已登录直接进入 */
if (X.getToken() && X.getUser()) { enterMain(); }
