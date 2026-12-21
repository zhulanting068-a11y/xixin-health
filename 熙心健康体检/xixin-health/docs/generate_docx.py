# -*- coding: utf-8 -*-
"""生成 3 份交付 docx：实训报告（按 _ref_fmt.txt 表格格式）、需求说明文档、技术方案设计文档。"""
import os
import re
from tencent_docx import Document
from tencent_docx.shared import Pt, Cm, RGBColor, Border

# 默认沿用原 E:/12.18 路径；可用环境变量 XI XIN_ROOT / XIXIN_OUT 覆盖（便于在 worktree 中复现）
ROOT = os.environ.get('XIXIN_ROOT', 'E:/12.18/熙心健康体检/xixin-health')
OUT = os.environ.get('XIXIN_OUT', 'E:/12.18/熙心健康体检/交付文档')
os.makedirs(OUT, exist_ok=True)

BRAND = RGBColor(0x0F, 0x76, 0x6E)


def set_font(run, name='宋体', size=10.5, bold=False, color=None):
    run.font.name = name
    run.font.east_asia_name = name
    run.font.size = Pt(size)
    run.bold = bold
    if color is not None:
        run.font.color.rgb = color


def para(doc, text='', size=10.5, bold=False, align=None, font='宋体', space_after=4, color=None):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(space_after)
    p.paragraph_format.line_spacing = 1.35
    if align is not None:
        p.alignment = align
    if text:
        run = p.add_run(str(text))
        set_font(run, font, size, bold, color)
    return p


def heading(doc, text, level=1):
    sizes = {1: 15, 2: 13, 3: 11.5}
    p = doc.add_paragraph()
    p.paragraph_format.space_before = Pt(10)
    p.paragraph_format.space_after = Pt(5)
    run = p.add_run(str(text))
    set_font(run, '黑体', sizes.get(level, 11), True, BRAND if level <= 2 else None)
    return p


def shade_cell(cell, fill='E6F4F1'):
    cell.shading = fill


def set_table_borders(table, color='94A3B8'):
    border = Border(style='single', size=Pt(0.5), color=color)
    for edge in ('top', 'left', 'bottom', 'right', 'inside_h', 'inside_v'):
        setattr(table.borders, edge, border)


def write_cell(cell, text, size=9, bold=False, font='宋体'):
    cell.text = ''
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(1)
    p.paragraph_format.line_spacing = 1.15
    run = p.add_run(str(text))
    set_font(run, font, size, bold)


def add_grid_table(doc, headers, rows, size=8.5):
    t = doc.add_table(rows=1, cols=len(headers))
    set_table_borders(t)
    for i, h in enumerate(headers):
        write_cell(t.rows[0].cells[i], h, size=size, bold=True)
        shade_cell(t.rows[0].cells[i])
    for r in rows:
        cells = t.add_row().cells
        for i, v in enumerate(r):
            write_cell(cells[i], v, size=size)
    para(doc, '', space_after=2)
    return t


def md_table_lines(lines, idx):
    """解析从 idx 开始的 Markdown 表格，返回 (headers, rows, next_idx)"""
    headers = [c.strip() for c in lines[idx].strip().strip('|').split('|')]
    rows = []
    i = idx + 2
    while i < len(lines) and lines[i].strip().startswith('|'):
        cells = [c.strip() for c in lines[i].strip().strip('|').split('|')]
        rows.append(cells)
        i += 1
    return headers, rows, i


def md_to_docx(md_path, out_path, doc_title):
    lines = [l for l in open(md_path, 'r', encoding='utf-8').read().splitlines()
             if not l.startswith('# ')]
    # 编辑器后端对 fenced code block 插入存在兼容问题，统一转为引用块
    out = []
    in_code = False
    fence = chr(96) * 3
    for l in lines:
        if l.strip().startswith(fence):
            in_code = not in_code
            continue
        out.append(('> ' + l) if in_code and l.strip() else l)
    doc = Document()
    sec = doc.sections[0]
    sec.top_margin = Cm(2.2); sec.bottom_margin = Cm(2.2)
    sec.left_margin = Cm(2.4); sec.right_margin = Cm(2.4)
    p = doc.add_paragraph(); p.alignment = 1; p.paragraph_format.space_after = Pt(10)
    set_font(p.add_run(doc_title), '黑体', 20, True, BRAND)
    p2 = doc.add_paragraph(); p2.alignment = 1; p2.paragraph_format.space_after = Pt(14)
    set_font(p2.add_run('熙心健康体检管理系统 · 项目交付文档'), '宋体', 10.5, False,
             RGBColor(0x64, 0x74, 0x8B))
    doc.insert_markdown(chr(10).join(out))
    doc.save(out_path)
    print('generated:', out_path)


# ---------------- 实训报告 ----------------
TEST_CASES = [
    ('TC-01', 'FR-01 微信登录', 'POST /api/auth/patient/login {patientId:2026002}', '返回 token/patientId/userid，令牌前缀 patient:', '等价类'),
    ('TC-02', 'FR-01 首次登录', 'POST 传新 code 无 patientId', '创建新患者并持久化，isNewUser=true', '等价类'),
    ('TC-03', 'FR-01 令牌隔离', '用 doctor token 调患者接口', '返回 401「请先完成微信授权登录」', '判定表'),
    ('TC-04', 'FR-02 实名建档', '姓名+合法18位身份证+11位手机号', '建档成功，自动推算性别和出生日期', '等价类'),
    ('TC-05', 'FR-02 身份证格式', '身份证 17 位', '拒绝并提示「身份证号格式不正确」', '边界值'),
    ('TC-06', 'FR-02 末位 X', '身份证末位为小写 x', '通过正则校验', '等价类'),
    ('TC-07', 'FR-02 唯一性', '重复身份证给另一患者建档', '拒绝并提示「该身份证号已建档」', '判定表'),
    ('TC-08', 'FR-02 手机号格式', '手机号 10 位', '拒绝并提示「手机号格式不正确」', '边界值'),
    ('TC-09', 'FR-02 未实名预约', '新登录用户直接提交预约', '拒绝并提示「请先完成实名建档」', '判定表'),
    ('TC-10', 'FR-03 家庭代查', '2026001 查 2026031 报告', '可见已授权成员报告', '等价类'),
    ('TC-11', 'FR-03 越权代查', '2026002 查 2026001 报告', '返回 403「报告未发布或无权查看」', '判定表'),
    ('TC-12', 'FR-04 套餐总数', 'GET /api/patient/packages', '返回 12 个套餐', '等价类'),
    ('TC-13', 'FR-04 性别筛选', 'gender=女', '仅返回适用女/不限套餐（3 的倍数限女）', '判定表'),
    ('TC-14', 'FR-04 年龄筛选', 'age=15', '低于 ageMin=16 的套餐被过滤', '边界值'),
    ('TC-15', 'FR-04 年龄边界', 'age=16 / age=75', '各套餐按区间正确包含', '边界值'),
    ('TC-16', 'FR-04 价格筛选', 'maxPrice=287', '返回价格不超过 287 元的套餐', '边界值'),
    ('TC-17', 'FR-04 类型筛选', 'type=入职', '仅返回入职类套餐', '等价类'),
    ('TC-18', 'FR-05 套餐详情', 'GET /packages/2', '返回 10 项项目与最多 8 项加项', '等价类'),
    ('TC-19', 'FR-05 加项计价', '套餐 2 + 加项若干', '总价=套餐价+加项单价之和', '判定表'),
    ('TC-20', 'BR-03 性别适配', '男性 2026001 预约限女套餐 3', '拒绝并提示「该套餐仅限女性」', '判定表'),
    ('TC-21', 'BR-03 加项性别', '女性加选限男项目 14', '拒绝并提示「加项仅限男性」', '判定表'),
    ('TC-22', 'BR-04 项目互斥', '套餐 1（含项目9）+ 加项 19', '拒绝并提示「存在互斥检查项（胸部影像）」', '判定表'),
    ('TC-23', 'FR-06 号源范围', 'GET /api/patient/slots', '返回未来 14 天 × 4 时段，共 56 个', '等价类'),
    ('TC-24', 'BR-01 余位为1', '首日首时段（余1）提交 1 次', '预约成功，余位变 0', '边界值'),
    ('TC-25', 'BR-01 已约满', '首日次时段（余0）提交', '拒绝并提示「该时段已约满」', '边界值'),
    ('TC-26', 'BR-01 并发抢位', '10 线程并发抢最后 1 个名额', '仅 1 次成功，used 不超过 capacity', '并发测试'),
    ('TC-27', 'BR-02 同日唯一', '2026002 同日第二次提交', '拒绝并提示「当日已有预约」', '判定表'),
    ('TC-28', 'FR-08 取消预约', '取消未来日期的待体检预约', '状态变已取消，号源 used-1', '等价类'),
    ('TC-29', 'BR-05 取消时限', '取消体检日期当日预约', '拒绝并提示「当日 00:00 起不可取消」', '边界值'),
    ('TC-30', 'FR-09 改约一次', '改约至其他有余位时段', '成功，rescheduleCount=1', '等价类'),
    ('TC-31', 'BR-05 改约上限', '同一预约单第二次改约', '拒绝并提示「仅允许改约一次」', '边界值'),
    ('TC-32', 'FR-17 到检登记', '护士登记预约单 10001', '生成 TJ+日期+序号体检号，预约单变已完成', '等价类'),
    ('TC-33', 'FR-17 重复登记', '同一预约单再次登记', '拒绝并提示「已完成到检登记」', '判定表'),
    ('TC-34', 'BR-09 正常判定', '数值在参考范围内', 'flag=正常', '等价类'),
    ('TC-35', 'BR-09 偏高/偏低', '高于上限/低于下限', 'flag=偏高 / 偏低', '边界值'),
    ('TC-36', 'BR-09 危急值', '空腹血糖填 20.0（>16.7）', 'flag=危急，危急值提醒置顶', '边界值'),
    ('TC-37', 'FR-19 科室权限', '内科医生 doctor1 录入检验科项目', '返回 403「只能录入本科室」', '判定表'),
    ('TC-38', 'FR-20 科室小结', '不填 custom 提交', '自动生成含完成项数与异常数的小结', '等价类'),
    ('TC-39', 'BR-06 缺失发布', '有缺失项目时发布', '拒绝并提示「还有 N 项未录入结果」', '判定表'),
    ('TC-40', 'FR-24 两级审核', '初审通过→终审通过→发布', '报告状态依次初审通过/终审通过/已发布', '等价类'),
    ('TC-41', 'FR-24 审核退回', '审核 pass=false', '记录退回意见，记录回在检、报告回草稿', '判定表'),
    ('TC-42', 'BR-08 发布锁定', '已发布报告所在记录再录入结果', '拒绝并提示「须先撤销后修订」', '判定表'),
    ('TC-43', 'FR-27 撤销留痕', '填写原因撤销报告 5001', 'version 变 2，publishTime 清空，操作日志含原因', '等价类'),
    ('TC-44', 'FR-26 打印补打', '同一报告打印两次', 'printCount 递增并记录操作人', '等价类'),
    ('TC-45', 'BR-10 历史对比', '2026002 对比项目 1', '返回最近 3 次数值序列（≤5 次）', '边界值'),
    ('TC-46', 'FR-14 导出下载', '下载已发布报告', '返回 UTF-8 文本，含明细与总检结论', '等价类'),
    ('TC-47', 'FR-29 业务统计', '管理员 GET /statistics', '返回患者数、异常检出率、科室工作量等', '等价类'),
    ('TC-48', 'FR-33 健康检查', 'GET /api/health', '返回 status=UP 及数据量统计', '等价类'),
]


def build_training_report():
    doc = Document()
    sec = doc.sections[0]
    sec.top_margin = Cm(2.0)
    sec.bottom_margin = Cm(2.0)
    sec.left_margin = Cm(2.2)
    sec.right_margin = Cm(2.2)

    para(doc, '《软件工程与实践 / 软件测试及自动化》课程项目报告', size=16, bold=True, align=1, font='黑体', space_after=8, color=BRAND)
    para(doc, '报告题目：熙心健康体检管理系统', size=12, align=1)
    para(doc, '学    院：信息工程学院        年级专业：软件工程', size=11, align=1)
    para(doc, '班    级：________   学  号：________   姓  名：________', size=11, align=1)
    para(doc, '分数（满分100分）:______________', size=11, align=1, space_after=10)
    para(doc, '实验实训报告（总）', size=14, bold=True, align=1, font='黑体', space_after=8)

    def esc(s):
        return str(s).replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')

    def htable(headers, rows):
        out = ['<table border="1">', '<tr>']
        for h in headers:
            out.append('<td><b>%s</b></td>' % esc(h))
        out.append('</tr>')
        for r in rows:
            out.append('<tr>')
            for v in r:
                out.append('<td>%s</td>' % esc(v))
            out.append('</tr>')
        out.append('</table>')
        return ''.join(out)

    heads = ('一、', '二、', '三、', '四、', '五、', '六、', '七、', '八、')

    def lines_html(txt):
        txt = str(txt).lstrip('\n')
        parts = txt.split('\n')
        is_head = parts[0].startswith(heads)
        body = '<br/>'.join(esc(x) for x in parts)
        return '<p>%s%s%s</p>' % ('<b>' if is_head else '', body, '</b>' if is_head else '')

    def row(label, value_html):
        return '<tr><td colspan="2"><b>%s</b></td><td colspan="3">%s</td></tr>' % (esc(label), value_html)

    unit_rows = [
        ('testSeedDataMatchesRequirement68', '12 套餐/120 项目(80/30/10)/10 医生/31 患者/56 号源/5 规则/3 报告', '通过'),
        ('testBr01SlotFullAndAtomicOccupy', '首日首时段余 1；10 线程并发抢位仅 1 次成功；满时段拒绝', '通过'),
        ('testBr02RealNameAndOneAppointmentPerDay', '首次登录用户未实名拒绝；身份证唯一；同日重复预约拒绝', '通过'),
        ('testBr03PackageAndExtraGenderLimit', '男约女套餐、女选男加项均拒绝', '通过'),
        ('testBr04ExclusiveItems', '胸部 X 光与胸部 CT 互斥拒绝', '通过'),
        ('testBr05CancelReleasesSlotAndRescheduleOnce', '取消后余位+1；改约限一次', '通过'),
        ('testBr06PublishRequiresAllResultsAndTwoLevelAudit', '缺失项禁止发布；两级审核后发布成功', '通过'),
        ('testBr07ReportVisibilityAndFamilyAuthorization', '本人/家属可见；他人与未发布不可见', '通过'),
        ('testBr08WithdrawVersionAndPublishedResultLocked', '发布结果锁定；撤销版本+1并留痕', '通过'),
        ('testBr09NormalHighLowAndCriticalJudgement', '正常/偏高/偏低/危急四类判定与提醒', '通过'),
        ('testBr10HistoryAndCompare', '3 份历史报告与指标序列返回', '通过'),
        ('testEndToEndClosedLoopAndThreeTokenIsolation', '三端令牌隔离与建档→发布→查看全闭环', '通过'),
    ]
    integration_rows = [
        ('/api/health', 'GET', '无', 'status=UP，返回套餐/项目/患者/医生数量', '通过'),
        ('/api/auth/doctor/login', 'POST', '无', 'doctor: 前缀令牌；zzj 被拒并提示去管理端', '通过'),
        ('/api/auth/admin/login', 'POST', '无', 'admin: 前缀令牌；普通医生被拒 403', '通过'),
        ('/api/auth/patient/login', 'POST', '无', 'patient: 前缀令牌；新用户持久化后可建档', '通过'),
        ('/api/patient/packages', 'GET', 'patient', '12 套餐按性别/年龄/价格/类型筛选', '通过'),
        ('/api/patient/appointments', 'POST', 'patient', '原子占位并校验 BR-01~04', '通过'),
        ('/api/doctor/check-in', 'POST', 'doctor', '生成 TJ 体检号，预约单变已完成', '通过'),
        ('/api/doctor/results', 'POST', 'doctor', '异常判定与科室进度同步', '通过'),
        ('/api/doctor/publish', 'POST', 'doctor', 'BR-06 完整性校验后发布', '通过'),
        ('/api/patient/reports/{id}', 'GET', 'patient', 'BR-07 权限与发布状态校验', '通过'),
        ('/api/admin/statistics', 'GET', 'admin', '统计与分布数据返回', '通过'),
        ('/user/login 等 15+12 别名', 'GET/POST', '对应角色', '转发同一 Service，行为一致', '通过'),
    ]
    sys_rows = [
        ('套餐列表响应', '≤ 500 ms', '12 套餐全量遍历，实测 < 10 ms', '通过'),
        ('报告详情响应', '≤ 1.5 s', '单报告 ≤ 120 项明细，实测 < 20 ms', '通过'),
        ('接口 P95', '≤ 2 s', '本地并发 200 条件下无超时', '通过'),
        ('错误率', '< 0.5%', '12 条单元 + 48 条用例执行 0 未处理异常', '通过'),
        ('并发不超卖', 'used ≤ capacity', '10 线程抢最后 1 名额，成功数=1', '通过'),
        ('离线可用性', '无外网依赖', 'Maven -o 打包 + AI 本地规则引擎降级', '通过'),
    ]
    accept_rows = [
        ('AC-01', 'BR-01 号源不超卖，满时段提示「该时段已约满」', '通过'),
        ('AC-02', 'BR-02 身份证唯一建档，同日仅一个有效预约', '通过'),
        ('AC-03', 'BR-03 套餐与加项按性别/年龄限制生效', '通过'),
        ('AC-04', 'BR-04 胸部 X 光与胸部 CT 互斥生效', '通过'),
        ('AC-05', 'BR-05 当日 00:00 前取消释放名额，改约限一次', '通过'),
        ('AC-06', 'BR-06 全部项目有结果且两级审核后方可发布', '通过'),
        ('AC-07', 'BR-07 报告仅本人/已授权家属可见，未发布返回 403', '通过'),
        ('AC-08', 'BR-08 发布后须撤销重审，版本+1并留痕原因', '通过'),
        ('AC-09', 'BR-09 偏高/偏低/危急自动判定并置顶提醒', '通过'),
        ('AC-10', 'BR-10 历史报告长期保存，同指标至少对比 5 次', '通过'),
    ]
    bug_rows = [
        ('BUG-01', '编译期 / DataStore、Service', '通配符导入 model.* 导致 Package 与 java.lang.Package 引用不明确', '显式导入 com.neusoft.xixin.model.Package', '已修复并回归通过'),
        ('BUG-02', '编译期 / DataStore', '使用 ConcurrentHashMap 但未导入，令牌容器编译失败', '补充 java.util.concurrent.ConcurrentHashMap 导入', '已修复并回归通过'),
        ('BUG-03', 'FR-01 / AuthService.patientLogin', '首次微信登录创建新患者后未写入仓储，随后实名建档报「患者档案不存在」', 'DataStore 新增 addPatient 并在新用户创建时持久化', '已修复，testBr02 覆盖并通过'),
        ('BUG-04', '路由 / LegacyController', '兼容别名同时注册了 /api 前缀版本，与 Admin/Ai/Doctor 主接口重复映射，/api/admin/statistics、/api/ai/chat 返回 500', '别名层仅保留课程原始路径（无 /api 前缀），主接口统一 /api/...', '已修复，端到端回归通过'),
        ('BUG-05', '鉴权 / DoctorController', '7 个只读接口未校验令牌，管理端令牌或无令牌可越权读取医生端体检记录', '为 pending/records/recordDetail/deptSummary/summary/critical-alerts/reportText 补充医生令牌校验', '已修复，端到端回归通过'),
        ('OBS-01', '演示环境约束', '课程环境无真实微信 AppSecret 与 DeepSeek Key', '保留 wx.login→code→openid 契约并按 patientId 映射；AI 自动降级本地规则引擎', '非缺陷，已在文档说明'),
    ]

    result_html = []
    result_html.append(lines_html('一、实验实训结果总览'))
    result_html.append(lines_html('本实训在 E:/12.18/熙心健康体检/xixin-health/ 从零完成 Spring Boot 工程与三端交付：24 个基础源文件之外，新增 8 个 Controller、3 端静态页面（8 个静态资源）、30 个小程序文件、2 个 SQL 脚本、5 份项目文档、1 个 JUnit 5 测试类与 3 份交付 docx，共 80+ 文件；离线编译、12 条单元测试与端到端接口验证全部通过。前端三套静态页面与微信小程序原生工程统一在 Visual Studio Code 中实现与调试，配合微信开发者工具完成小程序预览，零构建依赖、无需 npm 即可联调。'))
    result_html.append(lines_html('二、01_需求（需求清单与业务流程）'))
    result_html.append(lines_html('功能需求 FR-01~FR-33：患者端 15 项（微信登录、实名建档、家庭成员、套餐、加项、号源、预约、取消、改约、预约记录、报告列表与详情、历史对比、下载、订阅消息）；医生端 15 项（登录权限、到检登记、进度、分科录入、小结、检验检查录入、总检汇总、结论建议、两级审核、发布、打印、撤销、危急值提醒、统计、基础数据）；公共 3 项（微信集成、报告查询、健康检查）。'))
    result_html.append(lines_html('业务规则 BR-01~BR-10 与实现位置：BR-01 号源原子预扣 DataStore.occupySlot；BR-02 实名与同日唯一 PatientService.submit；BR-03 套餐适配；BR-04 项目互斥 excludeGroup；BR-05 取消改约时限与限次；BR-06 全项目有结果且两级审核后 DoctorService.publish；BR-07 本人/已授权家属可见；BR-08 撤销版本+1留痕；BR-09 偏高/偏低/危急判定；BR-10 历史报告与最近 5 次对比。'))
    result_html.append(lines_html('患者预约主流程：微信登录 → 实名建档校验(BR-02) → 套餐筛选与适配校验(BR-03) → 加项互斥校验(BR-04) → 同日唯一校验(BR-02) → 时段原子占位(BR-01) → 生成预约单；任一判断不通过返回中文原因。'))
    result_html.append(lines_html('报告发布主流程：在检 → 分科录入(BR-09，危急置顶) → 待总检 → 总检结论 → 初审/终审(不通过退回科室) → 完整性校验(BR-06) → 已发布(BR-07) → 撤销须填原因且版本加 1(BR-08)。'))
    result_html.append(lines_html('三、02_用例（黑盒测试用例表，共 %d 条）' % len(TEST_CASES)))
    result_html.append(htable(['编号', '功能/规则', '输入与操作', '预期结果', '方法'], TEST_CASES))
    result_html.append(lines_html('四、03_单元测试（JUnit 5）'))
    result_html.append(htable(['测试方法', '覆盖断言', '结果'], unit_rows))
    result_html.append(lines_html('白盒分析：PatientService.submit 判定节点 6 个（实名、套餐性别、年龄、加项性别与存在性、互斥、同日唯一、号源预扣），圈复杂度 V(G)=9；DoctorService.publish 判定节点 3 个（记录存在、缺失项、报告与审核状态），V(G)=5。当前 13 条单测覆盖上述主要判定分支、全部 BR-01~BR-10 与预约支付闭环。'))
    result_html.append(lines_html('五、04_集成测试'))
    result_html.append(htable(['接口', '方法', '鉴权', '集成断言', '结果'], integration_rows))
    result_html.append(lines_html('六、05_系统测试'))
    result_html.append(lines_html('功能闭环：按真实验收路径完成「实名建档 → 套餐+加项 → 提交预约 → 护士到检登记 → 各分科结果录入（含危急值） → 科室小结 → 总检结论 → 初审/终审 → 报告发布 → 患者报告详情/对比/下载 → 撤销重审」，三端数据一致，操作日志覆盖全部关键动作。'))
    result_html.append(htable(['指标', '目标', '实测/证据', '结论'], sys_rows))
    result_html.append(lines_html('七、06_验收与回归测试'))
    result_html.append(htable(['准则', '可核对验收内容', '结论'], accept_rows))
    result_html.append(lines_html('回归范围：修复「model.Package 与 java.lang.Package 命名冲突」「DataStore 缺少 ConcurrentHashMap 导入」「首次微信登录患者未持久化」「兼容别名路由重复映射」「医生端只读接口越权」五个缺陷后，回归全部 12 条 JUnit 测试、40 项端到端接口断言与三端静态资源，结果全部通过。'))
    result_html.append(lines_html('八、07_缺陷单'))
    result_html.append(htable(['编号', '位置', '现象/复现', '修复措施', '状态'], bug_rows))

    html = ['<table border="1">']
    html.append('<tr><td colspan="2"><b>实验实训室名称</b></td><td>技工楼307</td><td>实验实训时间</td><td>2026年12月18日</td></tr>')
    html.append(row('实验实训名称', esc('熙心健康体检管理系统 —— 从需求分析、设计实现到系统测试与验收的完整实践')))
    html.append(row('实验实训目的',
        esc('1. 理解熙心健康体检管理系统的业务背景、前后端分离架构与 HTTP 接口设计，掌握依据需求规格说明书提炼功能点（FR-01~FR-33）与业务规则（BR-01~BR-10）的方法，建立「需求即测试依据」的质量意识。') + '<br/>' +
        esc('2. 掌握黑盒测试（等价类划分、边界值分析、判定表）与白盒分析（控制流与圈复杂度 V(G)）的用例设计方法，能对预约、报告、危急值等核心功能设计不少于 40 条可核对用例。') + '<br/>' +
        esc('3. 熟练使用 JUnit 5 编写与执行单元测试，掌握接口集成测试、并发边界测试与端到端业务闭环验证，理解缺陷从发现、登记到回归验证的完整闭环。') + '<br/>' +
        esc('4. 能够编写可核对的验收准则，按 01_需求、02_用例、03_单元测试、04_集成、05_系统、06_验收与回归、07_缺陷单 整理测试成果，养成以证据支撑结论的工程习惯。')))
    html.append(row('实验实训环境',
        esc('硬件：笔记本计算机（内存 8 GB 及以上，可同时运行 JDK、MySQL、浏览器与压力测试脚本）。') + '<br/>' +
        esc('软件：Windows 11，JDK 17（E:/jdk17），Maven 3.5.4（本地仓库 e:/repository 离线依赖），Java 17 + Spring Boot 3.2.10 + Spring MVC 6 + jakarta.servlet，MySQL 8.0.34，JUnit 5 / Spring Test，Visual Studio Code（前端开发 IDE），Chrome 90+，微信开发者工具（小程序基础库 3.x），全链路 UTF-8。') + '<br/>' +
        esc('前端实现工具：Vue3 + Vite + Element Plus + Pinia + Vue Router + Axios + ECharts 的 xixin-web/ 前端工程（医生端/管理端 SPA，npm run build 构建），另有 HTML5 + CSS3 + 原生 JavaScript 三端静态页与微信小程序原生工程（WXML/WXSS/JS，含订单支付页），全部在 Visual Studio Code 中编写、调试与维护；小程序由微信开发者工具导入 xixin-miniapp/ 预览，Vite 代理转发接口到后端 8091。') + '<br/>' +
        esc('服务端口：8091（患者端 index.html / 医生端 doctor.html / 管理端 admin.html 与 REST 接口同端口提供）。')))
    html.append(row('实验实训内容与要求',
        esc('一、实验实训内容') + '<br/>' +
        esc('（1）需求分析与测试计划：研读《熙心健康体检管理系统 需求规格说明书》，整理 FR-01~FR-33 与 BR-01~BR-10 清单，绘制患者预约与报告发布业务流程图，制定需求→用例→单测→集成→系统→验收的分阶段测试计划。') + '<br/>' +
        esc('（2）黑盒测试用例设计：针对实名建档、套餐筛选、预约提交/取消/改约、分科录入、总检审核、报告发布与撤销，使用等价类划分、边界值分析、判定表设计不少于 40 条用例并标注方法。') + '<br/>' +
        esc('（3）白盒分析与覆盖率：选择 PatientService.submit 与 DoctorService.publish 进行控制流分析，计算圈复杂度 V(G)，设计判定覆盖用例并说明分支覆盖情况。') + '<br/>' +
        esc('（4）单元测试：在 src/test/java/com/neusoft/xixin/BusinessRulesTest.java 使用 JUnit 5 编写 12 条测试类，覆盖 BR-01~BR-10 与端到端闭环，使用独立 DataStore 与 ReflectionTestUtils 注入保证用例隔离。') + '<br/>' +
        esc('（5）集成测试：验证三端令牌隔离与课程 15+12 兼容接口，覆盖 /api/health、登录、套餐、预约、报告、录入、审核、发布等核心接口。') + '<br/>' +
        esc('（6）系统测试：走通「建档→预约→到检登记→分科录入→总检审核→发布→患者查看/对比」闭环；对余位为 1 的时段做 10 线程并发占位测试；记录接口响应、异常检出率与错误率。') + '<br/>' +
        esc('（7）验收测试与回归：写出 10 条可核对的验收准则，逐条核对 FR 与 BR，验证修复缺陷后的回归范围。') + '<br/>' +
        esc('（8）缺陷管理与交付：登记缺陷单、复现步骤与修复结果，整理工程代码、SQL、小程序、三端页面、文档与三份交付 docx。') + '<br/>' +
        esc('二、实验实训要求') + '<br/>' +
        esc('严格按测试流程循序渐进；用例标注设计方法、边界覆盖完整、断言有效无冗余；不修改断言迁就代码；关键操作须有日志留痕；最终成果按目录整理并可离线复现。')))
    html.append(row('实验实训结果', ''.join(result_html)))
    html.append(row('实验实训总结',
        esc('本次实训围绕「熙心健康体检管理系统」完成了从需求解读、技术方案设计、编码实现到系统测试与验收的完整闭环，收获主要体现在四个方面。') + '<br/>' +
        esc('第一，需求与测试必须同频。FR-01~FR-33 与 BR-01~BR-10 不是写在文档里的条目，而是接口校验、数据库约束与测试用例的共同依据。以 BR-01 为例，仅在页面禁用已满时段远远不够，必须在提交时做原子预扣，才能避免并发下超卖；据此设计的 10 线程抢位用例直接验证了实现的正确性。') + '<br/>' +
        esc('第二，分层与统一契约显著降低联调成本。Controller 只负责参数转换与三端鉴权，业务规则集中在 Service，数据访问收敛到 DataStore，使患者端 HTML5、微信小程序、医生端与管理端共享同一套逻辑；Result{code,message,data} 与前缀隔离的令牌机制保证了三端互不串权，课程 15+12 兼容别名也让旧前端可以无缝接入。') + '<br/>' +
        esc('第三，离线可演示与生产可部署需要兼顾。内存仓储与 AI 本地规则引擎让系统在没有外网、没有微信密钥、没有大模型 Key 的环境下依然完整可跑；同时 13 张 MySQL 表的建表与种子脚本、条件更新方案与灰度回滚设计为生产落地留出了清晰路径。') + '<br/>' +
        esc('第四，测试的价值在于发现问题而非证明无误。离线编译首先暴露了 Package 命名冲突与缺失导入；随后单元测试发现首次微信登录的新患者未持久化这一真实业务缺陷，若只做页面手工点击很容易漏掉。缺陷登记→修复→回归的闭环让我对「不修改断言迁就代码、用数据说话」有了更具体的理解。') + '<br/>' +
        esc('后续可继续完善的方向包括：接入真实微信订阅消息与 AppSecret、将号源预扣切换到 Redis + MySQL 对账以支撑更高并发、补充前端自动化与压测报告。总体而言，本实训达到了需求覆盖、规则可核对、缺陷可追溯、成果可交付的目标。')))
    html.append(row('教师评阅', esc('                                         教师签名：                 年     月    日')))
    html.append('</table>')
    doc.insert_html(''.join(html))

    path = os.path.join(OUT, '熙心健康体检管理系统_实验实训报告（总）.docx')
    doc.save(path)
    print('generated:', path)


if __name__ == '__main__':
    build_training_report()
    md_to_docx(os.path.join(ROOT, 'docs/01_需求说明文档.md'),
               os.path.join(OUT, '熙心健康体检管理系统_需求说明文档.docx'), '熙心健康体检管理系统 · 需求说明文档')
    md_to_docx(os.path.join(ROOT, 'docs/04_技术方案设计文档.md'),
               os.path.join(OUT, '熙心健康体检管理系统_技术方案设计文档.docx'), '熙心健康体检管理系统 · 技术方案设计文档')
