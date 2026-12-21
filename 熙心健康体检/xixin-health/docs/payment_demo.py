# -*- coding: utf-8 -*-
"""熙心健康体检管理系统：预约支付闭环端到端演示（真实 HTTP 调用）"""
import json, urllib.request, urllib.error, time
from urllib.parse import quote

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
            return json.loads(r.read().decode('utf-8'))
    except urllib.error.HTTPError as e:
        return json.loads(e.read().decode('utf-8'))
    except Exception as e:
        return {'code': -1, 'message': str(e)}


def step(no, name, resp, code=200):
    ok = resp.get('code') == code
    (PASS if ok else FAIL).append(name)
    print('[%s] %-34s code=%-4s %s | %s' % (no, name, resp.get('code'),
          'OK' if ok else 'FAIL', str(resp.get('data'))[:110]))
    if not ok:
        print('     -> ' + json.dumps(resp, ensure_ascii=False)[:300])
    return resp.get('data')


print('=' * 96)
print('熙心健康体检管理系统 · 预约支付闭环演示')
print('=' * 96)

tk = call('POST', '/api/auth/patient/login', {'code': 'wx_pay_' + str(int(time.time())), 'patientId': 9999999})
t = tk['data']['token']
pid = tk['data']['patientId']
step('1', '患者微信登录', tk)

# 用唯一身份证避免重复建档冲突（18 位：6+8+3+1）
card = '11010119920307' + '%03d' % (pid % 1000) + '9'
step('2', '实名建档', call('POST', '/api/patient/profile',
     {'name': '支付测试', 'idCard': card, 'phone': '13900000011'}, t))

appt = call('POST', '/api/patient/appointments',
            {'packageId': 2, 'extraItemIds': [], 'examDate': '2026-12-28', 'timeSlot': '上午 08:00-09:00'}, t)
d = step('3', '提交预约(自动建待支付单)', appt)
aid = d['appointment']['id']

lst = call('GET', '/api/payment/list', None, t)
step('4', '查询我的支付单', lst)
mine = [x for x in lst['data'] if x['appointmentId'] == aid]
payid = mine[0]['id'] if mine else -1
print('     预约单 %s -> 支付单 %s 状态 %s 金额 ￥%s' %
      (aid, payid, mine[0]['status'] if mine else '-', mine[0]['amount'] if mine else '-'))

step('5', '支付单详情', call('GET', '/api/payment/' + str(payid), None, t))
step('6', '模拟微信支付', call('POST', '/api/payment/pay', {'paymentId': payid, 'method': '微信支付'}, t))
step('7', '重复支付被拒(应400)', call('POST', '/api/payment/pay', {'paymentId': payid}, t), 400)
step('8', '支付后状态=已支付', call('GET', '/api/payment/list?status=' + quote('已支付'), None, t))
step('9', '取消预约(联动退款)', call('POST', '/api/patient/appointments/' + str(aid) + '/cancel', {}, t))
ref = call('GET', '/api/payment/list?status=' + quote('已退款'), None, t)
step('10', '退款记录', ref)

# 课程别名路径（预约取消后仍有支付单，create 幂等返回）
step('11', '课程别名 /pay/list', call('GET', '/pay/list', None, t))
step('12', '课程别名 /pay/detail', call('GET', '/pay/detail/' + str(payid), None, t))

print('=' * 96)
print('演示结束：通过 %d 项，失败 %d 项' % (len(PASS), len(FAIL)))
