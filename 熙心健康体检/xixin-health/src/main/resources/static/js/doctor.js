/* 医生端（东软体检报告管理系统）：到检登记→分科录入→总检审核→发布/撤销 */
var X = window.Xixin;
var me = null;
var activeMenu = '';
var currentRecord = '';

var MENUS = [
  { id: 'critical', title: '危急值提醒', roles: ['登记护士', '分科医生', '总检医生', '系统管理员'] },
  { id: 'register', title: '到检登记', roles: ['登记护士', '总检医生', '系统管理员'] },
  { id: 'records', title: '待检与进度查询', roles: ['登记护士', '分科医生', '总检医生', '系统管理员'] },
  { id: 'entry', title: '分科结果录入', roles: ['分科医生', '总检医生', '系统管理员'] },
  { id: 'deptSummary', title: '科室小结生成', roles: ['分科医生', '总检医生', '系统管理员'] },
  { id: 'summary', title: '总检汇总与结论', roles: ['总检医生', '系统管理员'] },
  { id: 'audit', title: '总检审核与发布', roles: ['总检医生', '系统管理员'] },
  { id: 'reports', title: '报告打印与撤销', roles: ['总检医生', '系统管理员'] }
];

function fill(u) { document.getElementById('username').value = u; document.getElementById('password').value = '123'; }
async function login() {
  try {
    var d = await X.api('/api/auth/doctor/login', { method: 'POST', body: {
      username: document.getElementById('username').value,
      password: document.getElementById('password').value
    }});
    X.setToken(d.token); X.setUser(d); me = d;
    document.getElementById('loginView').style.display = 'none';
    document.getElementById('mainView').style.display = 'flex';
    document.getElementById('roleTag').textContent = d.role;
    document.getElementById('userInfo').textContent = d.name + ' (' + d.username + ' / ' + d.dept + ')';
    var allowed = MENUS.filter(function (m) { return m.roles.indexOf(d.role) >= 0; });
    activeMenu = allowed[0].id;
    document.getElementById('menu').innerHTML = allowed.map(function (m) {
      return '<button data-id="' + m.id + '" class="' + (m.id === activeMenu ? 'active' : '') + '" onclick="go(\'' + m.id + '\')">' +
        (m.id === 'critical' ? '🔴 ' : '') + m.title + '</button>';
    }).join('');
    await renderPage();
  } catch (e) { X.toast(e.message, 'err'); }
}
function logout() {
  X.api('/api/auth/logout', { method: 'POST' }).catch(function () {});
  X.setToken(''); X.setUser(''); me = null;
  document.getElementById('mainView').style.display = 'none';
  document.getElementById('loginView').style.display = 'flex';
}
document.getElementById('menu').addEventListener('click', function (e) {
  var b = e.target.closest('button[data-id]');
  if (b) go(b.dataset.id);
});
async function go(id) {
  activeMenu = id;
  document.querySelectorAll('#menu button').forEach(function (b) { b.classList.toggle('active', b.dataset.id === id); });
  await renderPage();
}
async function renderPage() {
  var m = MENUS.find(function (x) { return x.id === activeMenu; });
  document.getElementById('pageTitle').textContent = m.title;
  var box = document.getElementById('content');
  box.innerHTML = '<div class="empty">加载中...</div>';
  try {
    if (activeMenu === 'critical') return await renderCritical(box);
    if (activeMenu === 'register') return await renderRegister(box);
    if (activeMenu === 'records') return await renderRecords(box);
    if (activeMenu === 'entry') return await renderEntry(box);
    if (activeMenu === 'deptSummary') return await renderDeptSummary(box);
    if (activeMenu === 'summary') return await renderSummary(box);
    if (activeMenu === 'audit') return await renderAudit(box);
    if (activeMenu === 'reports') return await renderReports(box);
  } catch (e) {
    box.innerHTML = '<div class="card">' + X.empty(e.message) + '</div>';
    if (e.message.indexOf('登录') >= 0) logout();
  }
}
async function fetchRecords() { return await X.api('/api/doctor/records'); }
function recordOptions(list, selected) {
  return '<option value="">-- 请选择体检记录 --</option>' + list.map(function (r) {
    return '<option value="' + X.esc(r.id) + '"' + (r.id === selected ? ' selected' : '') + '>' +
      X.esc(r.id) + ' · ' + X.esc(r.patientName) + ' · ' + X.esc(r.status) + '</option>';
  }).join('');
}

/* ---------------- 危急值提醒（FR-28 / BR-09） ---------------- */
async function renderCritical(box) {
  var list = await X.api('/api/doctor/critical-alerts');
  box.innerHTML = '<div class="card"><div class="between"><h3>🔴 危急值与异常结果提醒（置顶）</h3>' +
    '<span class="tag red">共 ' + list.length + ' 条</span></div>' +
    '<div class="muted" style="margin-bottom:10px">命中危急值规则与偏高/偏低的结果按危急优先排序，录入与总检环节同步提示。</div>' +
    (list.length ? '<div class="table-wrap"><table><tr><th>体检号</th><th>项目</th><th>结果</th><th>标识</th><th>录入时间</th><th>记录状态</th></tr>' +
      list.map(function (a) {
        return '<tr><td>' + X.esc(a.recordId) + '</td><td>' + X.esc(a.itemName) + '</td><td>' + X.esc(a.value) + ' ' + X.esc(a.unit) +
          '</td><td>' + X.flagTag(a.flag) + '</td><td>' + X.esc(a.checkedAt) + '</td><td>' + X.statusTag(a.status) + '</td></tr>';
      }).join('') + '</table></div>' : X.empty('当前无异常提醒')) + '</div>';
}

/* ---------------- 到检登记（FR-17） ---------------- */
async function renderRegister(box) {
  var pending = await X.api('/api/doctor/pending-appointments');
  box.innerHTML = '<div class="card"><h3>到检登记 · 生成体检号（FR-17）</h3>' +
    '<div class="row"><input id="apptId" type="number" style="width:180px" placeholder="输入预约单号，如 10001">' +
    '<button class="btn" onclick="doCheckIn()">核对并登记</button></div>' +
    '<div class="muted" style="margin-top:6px">登记后生成形如 TJ20261218xxx 的体检号与条码，并打印体检指引单。</div></div>' +
    '<div class="card"><h3>待体检预约清单</h3>' +
    (pending.length ? '<div class="table-wrap"><table><tr><th>预约单号</th><th>患者</th><th>套餐</th><th>预约日期时段</th><th>操作</th></tr>' +
      pending.map(function (a) {
        return '<tr><td><b>' + a.id + '</b></td><td>' + X.esc(a.patientName) + ' (' + a.patientId + ')</td>' +
          '<td>' + X.esc(a.packageName) + '</td><td>' + X.esc(a.examDate) + ' ' + X.esc(a.timeSlot) + '</td>' +
          '<td><button class="btn sm" onclick="checkInById(' + a.id + ')">到检登记</button></td></tr>';
      }).join('') + '</table></div>' : X.empty('暂无待体检预约')) + '</div>';
}
function checkInById(id) { document.getElementById('apptId').value = id; doCheckIn(); }
async function doCheckIn() {
  var id = Number(document.getElementById('apptId').value);
  if (!id) return X.toast('请输入预约单号', 'err');
  try {
    var r = await X.api('/api/doctor/check-in', { method: 'POST', body: { appointmentId: id } });
    X.modal('到检登记成功 · 体检指引单',
      '<p>体检号：<b style="font-size:18px;color:var(--brand)">' + X.esc(r.record.id) + '</b></p>' +
      '<p class="muted">预约单 ' + id + ' · 体检日期 ' + X.esc(r.record.examDate) + ' · 状态 ' + X.esc(r.record.status) + '</p>' +
      '<div style="border:1px dashed var(--border);padding:12px;margin-top:10px">' +
      '请持本人身份证至各科室依次完成检查；抽血与腹部超声需空腹。<br>条码：| ||| ' + X.esc(r.record.id) + ' ||| |</div>', null);
    X.toast('登记成功，体检号 ' + r.record.id);
    await renderPage();
  } catch (e) { X.toast(e.message, 'err'); }
}

/* ---------------- 待检与进度（FR-18） ---------------- */
async function renderRecords(box) {
  var list = await fetchRecords();
  box.innerHTML = '<div class="card"><div class="between"><h3>待检与进度查询（FR-18）</h3>' +
    '<div class="row"><input id="kw" style="width:180px" placeholder="体检号/姓名/日期" onkeydown="if(event.key===\'Enter\')renderPage()">' +
    '<select id="st" style="width:130px" onchange="renderPage()"><option value="">全部状态</option>' +
      ['待检', '在检', '待总检', '待审核', '待终审', '待发布', '已发布'].map(function (s) {
        return '<option value="' + s + '"' + (s === (document.getElementById('st') ? document.getElementById('st').value : '') ? ' selected' : '') + '>' + s + '</option>';
      }).join('') + '</select><button class="btn sm" onclick="renderPage()">查询</button></div></div>' +
    (list.length ? '<div class="table-wrap"><table><tr><th>体检号</th><th>姓名</th><th>体检日期</th><th>状态</th><th>结果进度</th><th>科室进度</th><th>操作</th></tr>' +
      list.map(function (r) {
        var prog = Object.keys(r.deptProgress || {}).map(function (k) { return k + ':' + r.deptProgress[k]; }).join(' / ');
        return '<tr><td><b>' + X.esc(r.id) + '</b></td><td>' + X.esc(r.patientName) + '</td><td>' + X.esc(r.examDate) +
          '</td><td>' + X.statusTag(r.status) + '</td><td>' + r.resultCount + ' / ' + r.expectedCount + '</td>' +
          '<td class="muted">' + X.esc(prog) + '</td><td><button class="btn ghost sm" onclick="showRecordDetail(\'' + X.esc(r.id) + '\')">明细</button></td></tr>';
      }).join('') + '</table></div>' : X.empty('暂无体检记录')) + '</div>';
}
async function showRecordDetail(id) {
  var d = await X.api('/api/doctor/records/' + encodeURIComponent(id));
  X.modal('体检记录明细 · ' + id,
    '<div class="muted">项目完成 ' + d.filled + '/' + d.total + ' · 状态见进度查询</div>' +
    '<div class="table-wrap" style="max-height:380px;overflow:auto;margin-top:8px"><table><tr><th>科室</th><th>项目</th><th>结果</th><th>参考范围</th><th>标识</th></tr>' +
    d.items.map(function (i) {
      return '<tr><td>' + X.esc(i.dept) + '</td><td>' + X.esc(i.name) + '</td><td>' + X.esc(i.value) + ' ' + X.esc(i.unit) +
        '</td><td>' + X.esc(i.refRange) + '</td><td>' + X.flagTag(i.flag) + '</td></tr>';
    }).join('') + '</table></div>', null);
}

/* ---------------- 分科结果录入（FR-19 / BR-09） ---------------- */
async function renderEntry(box) {
  var list = await fetchRecords();
  var detail = await loadEntryDetail();
  box.innerHTML = '<div class="card"><div class="row"><label style="margin:0">体检记录</label>' +
    '<select id="entryRecord" style="width:320px" onchange="currentRecord=this.value;renderPage()">' + recordOptions(list, currentRecord) + '</select>' +
    '<span class="muted">当前科室：' + X.esc(me.dept) + '（分科医生仅可录入本科室项目）</span></div></div>' +
    (detail ? '<div class="card"><div class="between"><h3>结果录入 · ' + X.esc(detail.id) + '</h3>' +
      '<span class="muted">已完成 ' + detail.filled + ' / ' + detail.total + ' 项</span></div>' +
      '<div class="table-wrap"><table><tr><th>科室</th><th>项目</th><th>类型/参考</th><th>结果值</th><th>标识</th><th>操作</th></tr>' +
      detail.items.map(function (i) {
        var editable = me.role !== '分科医生' || i.dept === me.dept;
        return '<tr><td>' + X.esc(i.dept) + '</td><td>' + X.esc(i.name) + '</td>' +
          '<td class="muted">' + X.esc(i.type) + ' · ' + X.esc(i.refRange) + ' ' + X.esc(i.unit) + '</td>' +
          '<td><input style="width:110px" id="val_' + i.itemId + '" value="' + X.esc(i.value) + '"' + (editable ? '' : ' disabled') +
          ' placeholder="录入结果" onkeydown="if(event.key===\'Enter\')saveOne(\'' + X.esc(detail.id) + '\',' + i.itemId + ')"></td>' +
          '<td>' + X.flagTag(i.flag) + '</td>' +
          '<td>' + (editable ? '<button class="btn sm" onclick="saveOne(\'' + X.esc(detail.id) + '\',' + i.itemId + ')">保存</button>' : '<span class="muted">非本科室</span>') + '</td></tr>';
      }).join('') + '</table></div></div>' : '');
}
async function loadEntryDetail() {
  if (!currentRecord) {
    var list = await fetchRecords();
    if (list.length) currentRecord = list[0].id;
    else return null;
  }
  return await X.api('/api/doctor/records/' + encodeURIComponent(currentRecord));
}
async function saveOne(recordId, itemId) {
  var v = document.getElementById('val_' + itemId).value;
  try {
    var r = await X.api('/api/doctor/results', { method: 'POST', body: { recordId: recordId, itemId: itemId, value: v } });
    X.toast('结果已保存：' + r.flag);
    await renderPage();
  } catch (e) { X.toast(e.message, 'err'); }
}

/* ---------------- 科室小结（FR-20） ---------------- */
async function renderDeptSummary(box) {
  var list = await fetchRecords();
  var dept = me.role === '分科医生' ? me.dept : '内科';
  box.innerHTML = '<div class="card"><h3>科室小结生成（FR-20）</h3>' +
    '<div class="row"><select id="dsRecord" style="width:300px" onchange="currentRecord=this.value">' + recordOptions(list, currentRecord) + '</select>' +
    '<select id="dsDept" style="width:140px">' + ['内科', '外科', '检验科', '影像科', '五官科', '心电科'].map(function (d) {
      return '<option value="' + d + '"' + (d === dept ? ' selected' : '') + '>' + d + '</option>';
    }).join('') + '</select></div>' +
    '<div class="field" style="margin-top:10px"><label>小结内容（留空自动生成，可编辑后提交）</label>' +
    '<textarea id="dsText" rows="3" placeholder="留空则由系统依据本科室结果与知识库自动生成"></textarea></div>' +
    '<button class="btn" onclick="saveDeptSummary()">生成 / 提交科室小结</button>' +
    '<div id="dsResult" style="margin-top:12px"></div></div>';
}
async function saveDeptSummary() {
  try {
    var r = await X.api('/api/doctor/dept-summary', { method: 'POST', body: {
      recordId: document.getElementById('dsRecord').value,
      dept: document.getElementById('dsDept').value,
      custom: document.getElementById('dsText').value
    }});
    document.getElementById('dsResult').innerHTML = '<div class="card" style="background:#f0fdfa"><b>科室小结：</b>' + X.esc(r.summary) + '</div>';
    X.toast('科室小结已保存');
  } catch (e) { X.toast(e.message, 'err'); }
}

/* ---------------- 总检汇总与结论（FR-22 / FR-23） ---------------- */
async function renderSummary(box) {
  var list = await fetchRecords();
  if (!currentRecord && list.length) currentRecord = list[0].id;
  var view = currentRecord ? await X.api('/api/doctor/summary/' + encodeURIComponent(currentRecord)) : null;
  box.innerHTML = '<div class="card"><div class="row"><label style="margin:0">体检记录</label>' +
    '<select id="sumRecord" style="width:320px" onchange="currentRecord=this.value;renderPage()">' + recordOptions(list, currentRecord) + '</select></div></div>' +
    (view ? '<div class="card"><div class="between"><h3>总检汇总 · ' + X.esc(view.recordId) + '</h3>' +
      '<span class="tag ' + (view.missing > 0 ? 'amber' : 'green') + '">结果 ' + view.filled + '/' + view.total + '，缺失 ' + view.missing + '</span></div>' +
      '<h4 style="margin:8px 0">异常项（危急 → 偏高/偏低 → 一般异常）</h4>' +
      (view.abnormal.length ? '<table><tr><th>科室</th><th>项目</th><th>结果</th><th>标识</th></tr>' +
        view.abnormal.map(function (a) {
          return '<tr><td>' + X.esc(a.dept) + '</td><td>' + X.esc(a.name) + '</td><td>' + X.esc(a.value) + ' ' + X.esc(a.unit) +
            '</td><td>' + X.flagTag(a.flag) + '</td></tr>';
        }).join('') + '</table>' : X.empty('未见异常项')) +
      '<h4 style="margin:12px 0 6px">总检结论与建议（留空自动依据知识库生成）</h4>' +
      '<div class="field"><label>总检综述</label><textarea id="cSummary" rows="2"></textarea></div>' +
      '<div class="field"><label>体检结论</label><textarea id="cConclusion" rows="2"></textarea></div>' +
      '<div class="field"><label>健康建议</label><textarea id="cAdvice" rows="3"></textarea></div>' +
      '<button class="btn" onclick="saveConclusion()">保存总检结论</button></div>' : '');
}
async function saveConclusion() {
  try {
    var r = await X.api('/api/doctor/conclusion', { method: 'POST', body: {
      recordId: currentRecord,
      summary: document.getElementById('cSummary').value,
      conclusion: document.getElementById('cConclusion').value,
      advice: document.getElementById('cAdvice').value
    }});
    X.toast('总检结论已保存，报告 #' + r.reportId + ' 进入待审核');
    await go('audit');
  } catch (e) { X.toast(e.message, 'err'); }
}

/* ---------------- 总检审核与发布（FR-24 / FR-25 / BR-06） ---------------- */
async function renderAudit(box) {
  var list = await fetchRecords();
  if (!currentRecord && list.length) currentRecord = list[0].id;
  box.innerHTML = '<div class="card"><h3>总检审核与报告发布（初审 → 终审 → 发布）</h3>' +
    '<div class="row" style="margin-bottom:12px"><select id="auditRecord" style="width:320px" onchange="currentRecord=this.value;renderPage()">' +
      recordOptions(list, currentRecord) + '</select></div>' +
    '<div class="row">' +
      '<button class="btn ghost" onclick="doAudit(1,true)">初审通过</button>' +
      '<button class="btn ghost" onclick="doAudit(2,true)">终审通过</button>' +
      '<button class="btn gray" onclick="doAudit(1,false)">审核退回</button>' +
      '<button class="btn" onclick="doPublish()">发布报告至小程序</button></div>' +
    '<div class="muted" style="margin-top:10px">BR-06：全部项目有结果且初审、终审均通过后方可发布；否则列出缺失项并拒绝。</div></div>';
}
async function doAudit(level, pass) {
  var opinion = pass ? '' : '请补充或复核异常项目结果';
  try {
    var r = await X.api('/api/doctor/audit', { method: 'POST', body: {
      recordId: currentRecord, level: level, pass: pass, opinion: opinion
    }});
    X.toast(pass ? '第 ' + level + ' 级审核通过：' + (r.reportStatus || '') : '已退回科室修改');
    await renderPage();
  } catch (e) { X.toast(e.message, 'err'); }
}
async function doPublish() {
  try {
    var r = await X.api('/api/doctor/publish', { method: 'POST', body: { recordId: currentRecord } });
    X.toast('发布成功！报告 #' + r.report.id + ' 已对患者端可见');
    await renderPage();
  } catch (e) { X.toast(e.message, 'err'); }
}

/* ---------------- 报告打印与撤销（FR-26 / FR-27 / BR-08） ---------------- */
async function renderReports(box) {
  var recs = await fetchRecords();
  var rows = [];
  for (var i = 0; i < recs.length; i++) {
    try {
      var d = await X.api('/api/doctor/records/' + encodeURIComponent(recs[i].id));
      if (d.filled > 0) rows.push(recs[i]);
    } catch (e) {}
  }
  box.innerHTML = '<div class="card"><h3>报告打印、补打与撤销修订（FR-26~27 / BR-08）</h3>' +
    (rows.length ? '<div class="table-wrap"><table><tr><th>体检号</th><th>姓名</th><th>状态</th><th>操作</th></tr>' +
      rows.map(function (r) {
        return '<tr><td>' + X.esc(r.id) + '</td><td>' + X.esc(r.patientName) + '</td><td>' + X.statusTag(r.status) +
          '</td><td><button class="btn ghost sm" onclick="openReportOps(\'' + X.esc(r.id) + '\')">报告操作</button></td></tr>';
      }).join('') + '</table></div>' : X.empty('暂无报告')) + '</div>';
}
async function openReportOps(recordId) {
  // 通过报告文本接口验证是否已生成报告；用发布接口返回信息定位报告编号
  var view = await X.api('/api/doctor/summary/' + encodeURIComponent(recordId));
  X.modal('报告操作 · ' + recordId,
    '<p class="muted">已录入 ' + view.filled + '/' + view.total + ' 项，异常 ' + view.abnormal.length + ' 项。</p>' +
    '<div class="field"><label>报告编号（撤销/打印）</label><input id="opReportId" type="number" placeholder="如 5001"></div>' +
    '<div class="field"><label>撤销原因（仅撤销已发布报告时填写）</label><input id="opReason" placeholder="如：结果录入有误需修订"></div>' +
    '<div class="row"><button class="btn ghost" onclick="doPrint()">打印 / 补打</button>' +
    '<button class="btn danger" onclick="doWithdraw()">撤销已发布报告</button></div>', null);
}
async function doPrint() {
  var id = Number(document.getElementById('opReportId').value);
  if (!id) return X.toast('请输入报告编号', 'err');
  try {
    var r = await X.api('/api/doctor/reports/' + id + '/print', { method: 'POST' });
    X.toast('打印成功，累计第 ' + r.printCount + ' 次');
  } catch (e) { X.toast(e.message, 'err'); }
}
async function doWithdraw() {
  var id = Number(document.getElementById('opReportId').value);
  var reason = document.getElementById('opReason').value;
  if (!id) return X.toast('请输入报告编号', 'err');
  try {
    await X.api('/api/doctor/reports/' + id + '/withdraw', { method: 'POST', body: { reason: reason } });
    X.toast('报告已撤销，版本号加 1 并回到审核前状态');
    document.querySelector('.modal-mask').remove();
    await renderPage();
  } catch (e) { X.toast(e.message, 'err'); }
}

if (X.getToken() && X.getUser() && X.getUser().role && X.getUser().role !== '系统管理员') {
  me = X.getUser();
  document.getElementById('loginView').style.display = 'none';
  document.getElementById('mainView').style.display = 'flex';
  document.getElementById('roleTag').textContent = me.role;
  document.getElementById('userInfo').textContent = me.name + ' (' + me.username + ' / ' + me.dept + ')';
  var allowed = MENUS.filter(function (m) { return m.roles.indexOf(me.role) >= 0; });
  activeMenu = allowed[0].id;
  document.getElementById('menu').innerHTML = allowed.map(function (m) {
    return '<button data-id="' + m.id + '" class="' + (m.id === activeMenu ? 'active' : '') + '" onclick="go(\'' + m.id + '\')">' +
      (m.id === 'critical' ? '🔴 ' : '') + m.title + '</button>';
  }).join('');
  renderPage();
}
