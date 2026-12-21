# -*- coding: utf-8 -*-
"""熙心健康体检管理系统：完整业务闭环端到端演示（真实 HTTP 调用）"""
import json, urllib.request, urllib.error, sys, time

B = 'http://127.0.0.1:8091'
PASS, FAIL = [], []

def call(method, path, body=None, token=None):
    data = json.dumps(body, ensure_ascii=False).encode('utf-8') if body is not None else None
    req = urllib.request.Request(B + path, data=data, method=method)
    req.add_header('Content-Type', 'application/json')
    if token:
        req.add_header('X-Token', token)
    try:
        with urllib.request.urlopen(req, timeout=15) as r:
            raw = r.read().decode('utf-8')
            st = r.status
    except urllib.error.HTTPError as e:
        raw = e.read().decode('utf-8')
        st = e.code
    except Exception as e:
        return {'code': -1, 'message': str(e), '_raw': ''}
    try:
        return json.loads(raw)
    except Exception:
        return {'code': st, '_raw': raw}

def step(no, name, resp, code=200, contains=None, brief=None):
    c = resp.get('code')
    d = resp.get('data')
    ok = (c == code) and (contains is None or contains in (resp.get('message') or '') + json.dumps(d, ensure_ascii=False))
    if brief is None:
        if isinstance(d, list):
            brief = '共 %d 条' % len(d)
        elif isinstance(d, dict):
            brief = json.dumps(d, ensure_ascii=False)[:150]
        elif resp.get('_raw'):
            brief = '文本 %d 字符' % len(resp['_raw'])
        else:
            brief = resp.get('message') or ''
    print('[%s] %-38s code=%-4s %s | %s' % (str(no), name, c, 'OK' if ok else 'FAIL', brief))
    (PASS if ok else FAIL).append(name)
    if not ok:
        print('     -> ' + json.dumps(resp, ensure_ascii=False)[:400])
    return d

def login_doctor(u):
    return call('POST', '/api/auth/doctor/login', {'username': u, 'password': '123'})['data']['token']

print('=' * 100)
print('熙心健康体检管理系统 · 完整业务闭环演示')
print('=' * 100)

# ---------- 0. 健康检查与三端登录 ----------
h = call('GET', '/api/health')
step(0, '健康检查 /api/health', h, brief='status=%s, 套餐=%s, 项目=%s, 患者=%s' % (
    h['data']['status'], h['data']['packages'], h['data']['items'], h['data']['patients']))

wx_code = 'wx_e2e_' + str(int(time.time()))
pl = call('POST', '/api/auth/patient/login', {'code': wx_code, 'patientId': 9999999})
pt_data = step(1, '患者端微信授权登录（新用户）', pl)
pt, pid = pt_data['token'], pt_data['patientId']
print('     -> 新患者 patientId=%s, isNewUser=%s' % (pid, pt_data['isNewUser']))

nurse = login_doctor('nurse')
chief1 = login_doctor('chief1')
chief2 = login_doctor('chief2')
doctor1 = login_doctor('doctor1')
at = call('POST', '/api/auth/admin/login', {'username': 'zzj', 'password': '123'})['data']['token']
dept_tokens = {'内科': login_doctor('doctor1'), '外科': login_doctor('doctor2'),
               '检验科': login_doctor('doctor3'), '影像科': login_doctor('doctor4'),
               '五官科': login_doctor('doctor5'), '心电科': login_doctor('doctor6')}
print('[02] 医生端/管理端登录                     OK | nurse, chief1, chief2, 6 名分科医生, zzj')

# ---------- 1. 实名建档（BR-02 前置） ----------
bad = call('POST', '/api/patient/appointments',
           {'packageId': 1, 'extraItemIds': [], 'examDate': '2026-12-25', 'timeSlot': '上午 08:00-09:00'}, pt)
step(3, 'BR-02 未实名提交预约应被拒绝', bad, code=400, contains='实名建档')

# 每次演示生成唯一身份证（顺序码末位为奇数 -> 男），避免重复建档冲突
seq = (int(time.time()) % 500) * 2 + 1
idcard = '11010119920307' + '%03d' % seq + '9'
sp = call('POST', '/api/patient/profile',
          {'name': '闭环演示患者', 'idCard': idcard, 'phone': '13900009999'}, pt)
step(4, 'FR-02 实名建档（身份证推算性别/年龄）', sp)
prof = step(5, 'FR-02 档案查询（脱敏）', call('GET', '/api/patient/profile', token=pt),
            brief=None)

# ---------- 2. 套餐与加项 ----------
pkgs = step(6, 'FR-04 套餐筛选 gender=男 age=34',
            call('GET', '/api/patient/packages?gender=%E7%94%B7&age=34', token=pt))
detail = step(7, 'FR-05 套餐详情 GET /packages/1', call('GET', '/api/patient/packages/1', token=pt))
pkg_groups = set(i.get('excludeGroup') for i in detail['items'] if i.get('excludeGroup'))
extra = None
for it in detail['extraItems']:
    if it.get('genderLimit') in (None, '不限') and it.get('excludeGroup') not in pkg_groups:
        extra = it
        break
extra_ids = [extra['id']] if extra else []
print('     -> 选套餐「%s」￥%s，加项「%s」(id=%s)' % (
    detail['name'], detail['price'], extra['name'] if extra else '无', extra_ids))

# ---------- 3. 号源与预约 ----------
slots = step(8, 'FR-06 号源查询 /slots?days=14', call('GET', '/api/patient/slots?days=14', token=pt))
day = slot = None
for d in slots:
    for s in d['slots']:
        if s['remain'] >= 2 and day is None:
            day, slot, remain = d['date'], s['time'], s['remain']
print('     -> 选号源 %s %s（余位 %s）' % (day, slot, remain))
sub = call('POST', '/api/patient/appointments',
           {'packageId': 1, 'extraItemIds': extra_ids, 'examDate': day, 'timeSlot': slot}, pt)
ap = step(9, 'FR-07 提交预约（BR-01 原子预扣）', sub)['appointment']
print('     -> 预约单 %s，金额 ￥%s，状态 %s' % (ap['id'], ap['totalPrice'], ap['status']))
dup = call('POST', '/api/patient/appointments',
           {'packageId': 1, 'extraItemIds': [], 'examDate': day, 'timeSlot': slot}, pt)
step(10, 'BR-02 同日重复预约应被拒绝', dup, code=400, contains='当日已有预约')
step(11, 'FR-10 我的预约', call('GET', '/api/patient/appointments', token=pt))

# ---------- 4. 到检登记 ----------
pend = step(12, 'FR-17 待体检预约清单', call('GET', '/api/doctor/pending-appointments', token=nurse))
assert any(x['id'] == ap['id'] for x in pend), '新预约未出现在待检清单'
ci = call('POST', '/api/doctor/check-in', {'appointmentId': ap['id']}, nurse)
rec = step(13, 'FR-17 护士到检登记', ci)['record']
rid = rec['id']
print('     -> 生成体检号 %s，状态 %s' % (rid, rec['status']))

# ---------- 5. 分科结果录入（BR-09 / 5.4 权限） ----------
rd = step(14, 'FR-18 体检记录明细', call('GET', '/api/doctor/records/' + rid, token=chief1))
items = rd['items']
bd = call('GET', '/api/admin/base-data', token=at)['data']
item_map = {i['id']: i for i in bd['items']}
rules = {c['itemName']: c for c in bd['criticalRules']}

wrong_dept = next((i for i in items if i['dept'] != '内科'), None)
if wrong_dept:
    r = call('POST', '/api/doctor/results',
             {'recordId': rid, 'itemId': wrong_dept['itemId'], 'value': '1'}, doctor1)
    step(15, '5.4 分科医生越权录他科应被拒绝', r, code=403, contains='只能录入本科室')

flags = {}
for idx, i in enumerate(items):
    it = item_map.get(i['itemId'], {})
    name, typ = i['name'], i['type']
    low, high = it.get('refLow'), it.get('refHigh')
    ru = rules.get(name)
    if typ != '数值':
        v = '未见异常'
    elif ru and ('crit' not in flags):
        v = str(ru['high'] + 5); flags['crit'] = name
    elif name not in rules and high is not None and ('high' not in flags):
        v = str(high + 1); flags['high'] = name
    elif name not in rules and low is not None and ('low' not in flags):
        v = str(low - 1); flags['low'] = name
    elif low is not None and high is not None:
        v = str((low + high) / 2)
    else:
        v = '1'
    tok = dept_tokens.get(i['dept'], chief1)
    r = call('POST', '/api/doctor/results', {'recordId': rid, 'itemId': i['itemId'], 'value': v}, tok)
    if r.get('code') != 200:
        print('     !! 录入失败 item=%s %s -> %s' % (i['itemId'], name, r))
        FAIL.append('录入结果 %s' % name)
    else:
        flags.setdefault('detail', []).append('%s=%s(%s)' % (name, v, r['data']['flag']))
print('[16] 分科录入全部 %d 项                     OK | %s' % (len(items), '; '.join(flags.get('detail', [])[:6]) + ' ...'))
print('     -> BR-09 造出：危急=%s / 偏高=%s / 偏低=%s' % (
    flags.get('crit'), flags.get('high'), flags.get('low')))
if not flags.get('crit'):
    FAIL.append('BR-09 危急值未覆盖')
step(17, 'FR-18 录入完成后状态', call('GET', '/api/doctor/records/' + rid, token=chief1),
     brief='filled/total 应为 %d/%d' % (rd['total'], rd['total']))
alerts = step(18, 'FR-28 危急值/异常置顶提醒', call('GET', '/api/doctor/critical-alerts', token=chief1))
print('     -> 首条 = %s %s(%s)' % (alerts[0]['itemName'], alerts[0]['value'], alerts[0]['flag']))

# ---------- 6. 科室小结与总检 ----------
depts = list(dict.fromkeys(i['dept'] for i in items))
for d in depts:
    s = call('POST', '/api/doctor/dept-summary', {'recordId': rid, 'dept': d}, dept_tokens.get(d, chief1))
    if s.get('code') != 200:
        FAIL.append('科室小结 ' + d)
print('[19] FR-20 各科室小结生成                   OK | %d 个科室：%s' % (len(depts), '、'.join(depts)))
sv = step(20, 'FR-22 总检汇总（异常排序）', call('GET', '/api/doctor/summary/' + rid, token=chief1))
print('     -> filled=%s/%s, 异常 %d 项，科室小结 %d 条, missing=%s' % (
    sv['filled'], sv['total'], len(sv['abnormal']), len(sv['deptSummaries']), sv['missing']))

early = call('POST', '/api/doctor/publish', {'recordId': rid}, chief1)
step(21, 'BR-06 无总检结论时发布应被拒绝', early, code=400, contains='请先完成总检结论与审核')

con = call('POST', '/api/doctor/conclusion', {'recordId': rid}, chief1)
cd = step(22, 'FR-23 总检结论（自动生成综述/结论/建议）', con)
rep_id = cd['reportId']
print('     -> 报告 %s：%s' % (rep_id, cd['conclusion'][:60]))
early2 = call('POST', '/api/doctor/publish', {'recordId': rid}, chief1)
step('22b', 'BR-06 两级审核前发布应被拒绝', early2, code=400, contains='禁止发布')
step(23, 'FR-24 初审 level=1', call('POST', '/api/doctor/audit',
     {'recordId': rid, 'level': 1, 'pass': True, 'opinion': '初审通过'}, chief1))
step(24, 'FR-24 终审 level=2', call('POST', '/api/doctor/audit',
     {'recordId': rid, 'level': 2, 'pass': True, 'opinion': '终审通过'}, chief2))
pub = call('POST', '/api/doctor/publish', {'recordId': rid}, chief1)
step(25, 'FR-25/BR-06 报告发布', pub)
print('     -> 报告状态 %s，发布时间 %s' % (pub['data']['report']['status'], pub['data']['report']['publishTime']))

# ---------- 7. 患者端查看 ----------
rp = step(26, 'FR-11 患者端已发布报告列表', call('GET', '/api/patient/reports', token=pt))
mine = [x for x in rp if x['id'] == rep_id]
assert mine, '新发布报告未出现在患者端'
detail_r = step(27, 'FR-12 报告详情（BR-07 权限）', call('GET', '/api/patient/reports/%d' % rep_id, token=pt))
print('     -> 版本 v%s，明细 %d 项，结论：%s' % (
    detail_r['version'], len(detail_r['details']), detail_r['conclusion'][:50]))
other = call('GET', '/api/patient/reports/%d' % rep_id, token=call(
    'POST', '/api/auth/patient/login', {'patientId': 2026001})['data']['token'])
step(28, 'BR-07 他人查看报告应被拒绝', other, code=403, contains='无权查看')
comp = step(29, 'FR-13/BR-10 同指标历史对比',
            call('GET', '/api/patient/compare?itemId=%d' % items[0]['itemId'], token=pt))
print('     -> %s 共 %d 次记录' % (comp['itemName'], len(comp['series'])))
dl = call('GET', '/api/patient/reports/%d/download' % rep_id, token=pt)
pr = call('GET', '/api/patient/reports/%d/print' % rep_id, token=pt)
step(30, 'FR-14 报告文本下载', dl, brief='纯文本 %d 字符' % len(dl.get('_raw', '')))
step(31, 'FR-14 可打印 HTML 报告', pr, brief='HTML %d 字符' % len(pr.get('_raw', '')))

# ---------- 8. 管理端数据一致性与日志 ----------
st = step(32, 'FR-29 管理端业务统计', call('GET', '/api/admin/statistics', token=at))
logs = step(33, '操作日志审计 /api/admin/logs', call('GET', '/api/admin/logs', token=at))
acts = {}
for l in logs:
    acts[l.get('action', '')] = acts.get(l.get('action', ''), 0) + 1
print('     -> 日志 %d 条；本次关键动作：%s' % (len(logs), {k: v for k, v in acts.items() if k in
      ('实名建档', '提交预约', '到检登记', '录入结果', '总检结论', '总检审核', '报告发布', '撤销报告')}))

# ---------- 9. 撤销重审（BR-08）后重新发布 ----------
wd = call('POST', '/api/doctor/reports/%d/withdraw' % rep_id,
          {'reason': '演示：补充复查结论后重新发布'}, chief1)
step(34, 'FR-27/BR-08 撤销已发布报告', wd)
rp2 = call('GET', '/api/patient/reports', token=pt)
step(35, '撤销后患者端不可见该报告', rp2, brief='剩余 %d 份报告' % len(rp2['data']),
     code=200)
assert not [x for x in rp2['data'] if x['id'] == rep_id], '撤销后报告仍对患者可见'
con2 = call('POST', '/api/doctor/conclusion',
            {'recordId': rid, 'summary': '复查后综述：指标已复核',
             'conclusion': '复查结论：危急值已临床复核，建议随访',
             'advice': '1. 按医嘱复查；\n2. 规律作息；\n3. 定期体检。'}, chief2)
step(36, '重新出具总检结论（可编辑）', con2)
call('POST', '/api/doctor/audit', {'recordId': rid, 'level': 1, 'pass': True}, chief1)
call('POST', '/api/doctor/audit', {'recordId': rid, 'level': 2, 'pass': True}, chief2)
pub2 = call('POST', '/api/doctor/publish', {'recordId': rid}, chief1)
step(37, '重新审核并发布（v2）', pub2)
rp3 = call('GET', '/api/patient/reports', token=pt)
v2 = [x for x in rp3['data'] if x['id'] == rep_id]
step(38, 'BR-08 版本留痕校验', rp3, brief='报告 v%s 重新对患者可见' % (v2[0]['version'] if v2 else '?'))
assert v2 and v2[0]['version'] == 2, '版本号未升至 v2'
step(39, 'FR-26 报告打印留痕', call('POST', '/api/doctor/reports/%d/print' % rep_id, token=chief1))

print('=' * 100)
print('演示结束：通过 %d 项，失败 %d 项' % (len(PASS), len(FAIL)))
if FAIL:
    print('失败项：', FAIL)
    sys.exit(1)
print('闭环：微信登录→实名建档→套餐+加项→预约→到检登记→分科录入(危急值)→科室小结→总检结论→初审/终审→发布→患者查看/对比/下载→撤销重审→v2 重新发布')
