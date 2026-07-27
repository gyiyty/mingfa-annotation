from math import atan2, cos, pi, sin
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "docs" / "assets" / "diagrams"
OUT.mkdir(parents=True, exist_ok=True)

WIDTH, HEIGHT = 1920, 1080
SX, SY = WIDTH / 16, HEIGHT / 9
REGULAR = Path("C:/Windows/Fonts/msyh.ttc")
BOLD = Path("C:/Windows/Fonts/msyhbd.ttc")

COLORS = {
    "ink": "#17212B", "blue": "#2563A6", "teal": "#168079", "gold": "#C58A19",
    "red": "#B94A48", "paper": "#F7F9FA", "line": "#8A99A8", "white": "#FFFFFF",
    "light_blue": "#E8F1FA", "light_teal": "#E6F4F1", "light_gold": "#FFF4D9",
    "light_red": "#FBE9E8",
}


def font(size, bold=False):
    source = BOLD if bold and BOLD.exists() else REGULAR
    return ImageFont.truetype(str(source), round(size * 1.42))


class Plot:
    def __init__(self, image):
        self.image = image
        self.draw = ImageDraw.Draw(image)

    @staticmethod
    def point(x, y):
        return round(x * SX), round((9 - y) * SY)

    def text(self, x, y, value, ha="left", va="center", fontsize=10, weight="normal", color="#000000", **_):
        anchors = {
            ("left", "top"): "lt", ("center", "top"): "mt", ("right", "top"): "rt",
            ("left", "center"): "lm", ("center", "center"): "mm", ("right", "center"): "rm",
            ("left", "bottom"): "lb", ("center", "bottom"): "mb", ("right", "bottom"): "rb",
        }
        anchor = anchors.get((ha, va), "lm")
        self.draw.multiline_text(self.point(x, y), value, font=font(fontsize, weight == "bold"), fill=color,
                                 anchor=anchor, align=ha, spacing=max(4, round(fontsize * 0.65)))

    def plot(self, xs, ys, linestyle="-", color="#000000", linewidth=1):
        start, end = self.point(xs[0], ys[0]), self.point(xs[1], ys[1])
        if linestyle == "--":
            segments = 18
            for index in range(0, segments, 2):
                a = index / segments
                b = min((index + 1) / segments, 1)
                p1 = (round(start[0] + (end[0] - start[0]) * a), round(start[1] + (end[1] - start[1]) * a))
                p2 = (round(start[0] + (end[0] - start[0]) * b), round(start[1] + (end[1] - start[1]) * b))
                self.draw.line([p1, p2], fill=color, width=max(1, round(linewidth * 2)))
        else:
            self.draw.line([start, end], fill=color, width=max(1, round(linewidth * 2)))


def canvas(title, subtitle=""):
    image = Image.new("RGB", (WIDTH, HEIGHT), COLORS["paper"])
    ax = Plot(image)
    ax.text(0.6, 8.45, title, fontsize=24, weight="bold", color=COLORS["ink"], va="top")
    if subtitle:
        ax.text(0.62, 7.92, subtitle, fontsize=11, color="#5D6A75", va="top")
    return image, ax


def box(ax, x, y, w, h, title, body="", face=None, edge=None, title_size=13, body_size=10):
    face = face or COLORS["white"]
    edge = edge or COLORS["line"]
    left, top = ax.point(x, y + h)
    right, bottom = ax.point(x + w, y)
    ax.draw.rounded_rectangle([left, top, right, bottom], radius=10, fill=face, outline=edge, width=3)
    ax.text(x + w / 2, y + h - 0.22, title, ha="center", va="top", fontsize=title_size,
            weight="bold", color=COLORS["ink"])
    if body:
        ax.text(x + w / 2, y + h / 2 - 0.1, body, ha="center", va="center", fontsize=body_size,
                color="#374552")


def arrow(ax, start, end, label="", color=None, rad=0.0, width=1.6):
    color = color or COLORS["line"]
    p1, p2 = ax.point(*start), ax.point(*end)
    ax.draw.line([p1, p2], fill=color, width=max(2, round(width * 2.2)))
    angle = atan2(p2[1] - p1[1], p2[0] - p1[0])
    length = 16
    points = [
        p2,
        (round(p2[0] - length * cos(angle - pi / 6)), round(p2[1] - length * sin(angle - pi / 6))),
        (round(p2[0] - length * cos(angle + pi / 6)), round(p2[1] - length * sin(angle + pi / 6))),
    ]
    ax.draw.polygon(points, fill=color)
    if label:
        mx, my = (start[0] + end[0]) / 2, (start[1] + end[1]) / 2
        offset = 0.22 if rad >= 0 else -0.28
        position = ax.point(mx, my + offset)
        label_font = font(9)
        bounds = ax.draw.textbbox(position, label, font=label_font, anchor="mm")
        ax.draw.rounded_rectangle([bounds[0] - 5, bounds[1] - 3, bounds[2] + 5, bounds[3] + 3],
                                  radius=3, fill=COLORS["paper"])
        ax.draw.text(position, label, font=label_font, fill=color, anchor="mm")


def save(image, name):
    image.save(OUT / name, format="PNG", optimize=True)


def architecture():
    image, ax = canvas("系统总体架构", "浏览器、应用服务、事实数据与派生索引分层；审计与重试贯穿写入链路")
    layers = [
        (6.65, "表示层", "Vue 3 · TypeScript · Element Plus\nPinia · Router · ECharts", COLORS["light_blue"], COLORS["blue"]),
        (5.05, "接口与安全层", "Spring Security · CSRF · RBAC · 服务端会话\nValidation · 限流 · 统一异常 · OpenAPI", COLORS["light_gold"], COLORS["gold"]),
        (3.45, "业务服务层", "用户 · 法律 · 模板版本 · 任务 · 标注\n审核 · 导出 · 审计 · 检索同步", COLORS["light_teal"], COLORS["teal"]),
    ]
    for y, title, body, face, edge in layers:
        box(ax, 1.2, y, 13.6, 1.15, title, body, face, edge, 14, 11)
    box(ax, 1.2, 1.15, 6.45, 1.55, "MongoDB 8.0", "唯一事实来源\n业务数据 · 审计事件 · 重试任务", COLORS["white"], COLORS["teal"], 14, 10)
    box(ax, 8.35, 1.15, 6.45, 1.55, "Elasticsearch 8.18", "派生全文索引\nSmartCN 中文分词 · 相关度排序", COLORS["white"], COLORS["blue"], 14, 10)
    arrow(ax, (4.45, 3.43), (4.45, 2.74), "事务写入", COLORS["teal"])
    arrow(ax, (11.55, 3.43), (11.55, 2.74), "同步 / 持久化重试", COLORS["blue"])
    save(image, "architecture.png")


def state_machine():
    image, ax = canvas("标注任务状态机", "所有迁移均由服务端策略校验；退回后保留历史版本和审核意见")
    states = [
        (0.8, "ASSIGNED", "已分配", COLORS["light_blue"], COLORS["blue"]),
        (4.2, "IN_PROGRESS", "标注中", COLORS["light_gold"], COLORS["gold"]),
        (7.6, "SUBMITTED", "待审核", COLORS["light_teal"], COLORS["teal"]),
        (11.0, "APPROVED", "已通过", COLORS["white"], COLORS["teal"]),
    ]
    for x, code, label, face, edge in states:
        box(ax, x, 4.45, 2.25, 1.35, code, label, face, edge, 12, 10)
    arrow(ax, (3.05, 5.12), (4.2, 5.12), "首次保存")
    arrow(ax, (6.45, 5.12), (7.6, 5.12), "提交")
    arrow(ax, (9.85, 5.12), (11.0, 5.12), "审核通过")
    box(ax, 7.75, 2.1, 2.0, 1.15, "REJECTED", "已退回", COLORS["light_red"], COLORS["red"], 12, 10)
    arrow(ax, (8.72, 4.42), (8.72, 3.28), "审核退回", COLORS["red"])
    arrow(ax, (7.72, 2.65), (5.35, 4.42), "修订", COLORS["red"], rad=-0.15)
    ax.text(8.0, 1.25, "version 字段检测自动保存冲突 · Review 记录审核意见 · AuditEvent 记录操作者与时间",
            ha="center", fontsize=11, color="#52606D")
    save(image, "task-state-machine.png")


def deployment():
    image, ax = canvas("容器化部署图", "Ubuntu 24.04 WSL2 中使用 Docker Compose 一键启动，只有必要端口绑定到本机回环地址")
    box(ax, 0.8, 3.0, 2.5, 2.8, "用户浏览器", "Chrome / Edge\nHttpOnly 会话 Cookie\nCSRF 双提交", COLORS["white"], COLORS["blue"], 14, 10)
    box(ax, 4.0, 1.15, 11.1, 5.9, "Docker Compose 网络", "", COLORS["white"], COLORS["line"], 15, 10)
    box(ax, 4.6, 4.45, 3.0, 1.65, "frontend", "Nginx · Vue 静态资源\n127.0.0.1:8088", COLORS["light_blue"], COLORS["blue"])
    box(ax, 8.1, 4.45, 3.0, 1.65, "backend", "Java 21 · Spring Boot\n容器内 8080", COLORS["light_gold"], COLORS["gold"])
    box(ax, 5.45, 1.8, 3.0, 1.55, "MongoDB", "8.0.28 · 持久卷\n唯一事实来源", COLORS["light_teal"], COLORS["teal"])
    box(ax, 10.1, 1.8, 3.7, 1.55, "Elasticsearch", "8.18.1 · SmartCN\n持久卷 · 派生索引", COLORS["light_blue"], COLORS["blue"])
    arrow(ax, (3.3, 4.4), (4.6, 5.2), "HTTP")
    arrow(ax, (7.6, 5.2), (8.1, 5.2), "/api/v1")
    arrow(ax, (9.2, 4.42), (7.2, 3.38), "Mongo 协议", COLORS["teal"])
    arrow(ax, (10.4, 4.42), (11.8, 3.38), "REST", COLORS["blue"])
    save(image, "deployment.png")


def domain_model():
    image, ax = canvas("核心领域模型", "任务保存模板快照，标注与审核均带版本和审计信息")
    items = {
        "User": (0.5, 5.4, "id · role\npasswordHash · lock"),
        "Law": (4.1, 5.4, "title · authority\nstatus · keywords"),
        "Article": (7.7, 5.4, "lawId · articleNo\ncontent · searchStatus"),
        "SchemaVersion": (11.3, 5.4, "version · fields\nactive · scope"),
        "Task": (2.3, 2.25, "assigneeId · status\nschemaSnapshot · version"),
        "Annotation": (6.1, 2.25, "taskId · values\narticleId · version"),
        "Review": (9.9, 2.25, "taskId · decision\ncomment · reviewer"),
        "AuditEvent": (13.0, 2.25, "actor · action\ntarget · traceId"),
    }
    palette = [COLORS["blue"], COLORS["teal"], COLORS["gold"]]
    for index, (name, (x, y, body)) in enumerate(items.items()):
        box(ax, x, y, 2.5, 1.5, name, body, COLORS["white"], palette[index % 3], 12, 9)
    arrow(ax, (1.75, 5.38), (3.25, 3.78), "1 : N")
    arrow(ax, (5.35, 5.38), (8.0, 5.38), "1 : N")
    arrow(ax, (12.55, 5.38), (4.25, 3.78), "快照", COLORS["gold"], rad=0.1)
    arrow(ax, (4.8, 3.0), (6.1, 3.0), "1 : N")
    arrow(ax, (8.6, 3.0), (9.9, 3.0), "1 : N")
    arrow(ax, (12.4, 3.0), (13.0, 3.0), "记录")
    save(image, "domain-model.png")


def use_cases():
    image, ax = canvas("角色与核心用例", "最小权限 RBAC：管理员负责治理与审核，标注员仅操作分配给自己的任务")
    box(ax, 0.65, 2.25, 2.2, 4.0, "管理员", "用户管理\n法律与条文管理\n模板版本管理\n任务分配与审核\n导出与审计\n统计面板", COLORS["light_gold"], COLORS["gold"], 15, 11)
    box(ax, 13.15, 2.25, 2.2, 4.0, "标注员", "个人信息\n任务列表\n全文检索\n文档/条文标注\n自动保存与提交\n退回后修订", COLORS["light_blue"], COLORS["blue"], 15, 11)
    shared = [(4.2, 5.4, "登录与改密"), (7.1, 5.4, "法律全文检索"), (10.0, 5.4, "查看操作历史"),
              (5.65, 3.15, "标注任务闭环"), (8.55, 3.15, "权限与审计保护")]
    for x, y, label in shared:
        box(ax, x, y, 2.35, 1.05, label, "", COLORS["white"], COLORS["teal"], 11, 9)
    for target in [(4.2, 5.92), (7.1, 5.92), (5.65, 3.67), (8.55, 3.67)]:
        arrow(ax, (2.85, 4.6), target, color=COLORS["gold"])
    for target in [(6.55, 5.92), (10.0, 5.92), (8.0, 3.67), (10.9, 3.67)]:
        arrow(ax, (13.15, 4.6), target, color=COLORS["blue"])
    save(image, "use-cases.png")


def sequence():
    image, ax = canvas("标注自动保存与冲突处理时序", "客户端携带 version；服务端以乐观锁拒绝覆盖，并返回统一 traceId 错误")
    actors = [(1.4, "标注员"), (5.0, "Vue 工作台"), (8.7, "AnnotationService"), (12.6, "MongoDB")]
    for x, label in actors:
        box(ax, x - 0.85, 6.65, 1.7, 0.75, label, "", COLORS["white"], COLORS["blue"], 11, 9)
        ax.plot([x, x], [1.25, 6.62], linestyle="--", color="#A8B2BC", linewidth=1)
    events = [(6.1, 1.4, 5.0, "编辑字段"), (5.45, 5.0, 8.7, "PUT 标注值 + version"),
              (4.8, 8.7, 12.6, "条件更新"), (4.15, 12.6, 8.7, "新 version"),
              (3.5, 8.7, 5.0, "200 + 已保存"), (2.85, 5.0, 8.7, "过期 version 再次保存"),
              (2.2, 8.7, 5.0, "409 CONFLICT + traceId"), (1.55, 5.0, 1.4, "提示刷新/合并")]
    for y, start, end, label in events:
        color = COLORS["red"] if "409" in label or "过期" in label else COLORS["teal"]
        arrow(ax, (start, y), (end, y), label, color=color)
    save(image, "autosave-sequence.png")


def stride():
    image, ax = canvas("STRIDE 威胁建模与控制", "每类威胁均映射到实现措施和自动化/手工测试证据")
    rows = [
        ("S", "身份仿冒", "BCrypt 12 · 登录锁定 · 服务端会话", COLORS["light_blue"], COLORS["blue"]),
        ("T", "数据篡改", "CSRF · Validation · 乐观锁 · 审计", COLORS["light_teal"], COLORS["teal"]),
        ("R", "行为抵赖", "AuditEvent · 操作者/时间/IP/traceId", COLORS["light_gold"], COLORS["gold"]),
        ("I", "信息泄露", "RBAC · 日志脱敏 · HttpOnly · 导出权限", COLORS["light_red"], COLORS["red"]),
        ("D", "拒绝服务", "登录/导出限流 · 文件大小限制", COLORS["light_blue"], COLORS["blue"]),
        ("E", "权限提升", "方法级授权 · 任务归属校验 · IDOR 测试", COLORS["light_teal"], COLORS["teal"]),
    ]
    for index, (code, threat, control, face, edge) in enumerate(rows):
        y = 6.95 - index * 1.02
        box(ax, 1.0, y, 1.0, 0.72, code, "", face, edge, 15, 9)
        box(ax, 2.25, y, 3.0, 0.72, threat, "", COLORS["white"], edge, 11, 9)
        box(ax, 5.5, y, 9.4, 0.72, control, "", COLORS["white"], edge, 10, 9)
    save(image, "stride.png")


if __name__ == "__main__":
    architecture()
    state_machine()
    deployment()
    domain_model()
    use_cases()
    sequence()
    stride()
    print(f"已生成 7 张图表：{OUT}")
