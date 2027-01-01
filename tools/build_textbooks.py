# -*- coding: utf-8 -*-
"""把 Windows 版 English Star 的 data/*.txt 教材数据转换成安卓 assets/textbooks.json"""
import json, os, random

BASE = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DATA = os.path.join(BASE, "data")
OUT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "textbooks.json"))

GRADE_NAMES = {1: "一年级", 2: "二年级", 3: "三年级", 4: "四年级", 5: "五年级", 6: "六年级"}


def read_lines(path):
    with open(path, "r", encoding="utf-8-sig") as f:
        return [l.rstrip("\r\n") for l in f]


def parse_units(path, keep_tags):
    """解析带 #UNIT / @TAG 的教材文件，返回 [(title, {tag: [lines]})]"""
    units = []
    cur = None
    tag = None
    for line in read_lines(path):
        s = line.strip()
        if not s or s.startswith(";"):
            continue
        if s.startswith("#UNIT"):
            cur = (s[len("#UNIT"):].strip(), {})
            units.append(cur)
            tag = None
            continue
        if s.startswith("@"):
            tag = s[1:].strip()
            if cur is not None and tag in keep_tags:
                cur[1].setdefault(tag, [])
            continue
        if cur is not None and tag in keep_tags and tag in cur[1]:
            cur[1][tag].append(s)
    return units


def parse_cn_unit(title, sec):
    q = []
    for line in sec.get("QUIZ", []):
        p = line.split("|")
        if len(p) >= 3:
            try:
                ans = int(p[-1])
            except ValueError:
                ans = 0
            opts = p[1:-1]
            if 0 <= ans < len(opts):
                q.append([p[0], opts, ans, "正确答案是「%s」。" % opts[ans]])
    op = []
    for line in sec.get("OPEN", []):
        p = line.split("|", 1)
        op.append([p[0], p[1] if len(p) > 1 else ""])
    czi = []
    for line in sec.get("CZI", []):
        p = line.split("|")
        if len(p) >= 4:
            czi.append([p[0], p[1], p[2], p[3]])
    return {
        "title": title,
        "sum": sec.get("SUM", []),
        "how": sec.get("HOW", []),
        "words": czi,       # 字|拼音|部首|组词/提示
        "quiz": q,
        "open": op,
        "parts": [],
        "enWords": [],
    }


def parse_math_unit(title, sec):
    q = []
    for line in sec.get("QUIZ", []):
        p = line.split("|")
        if len(p) >= 3:
            try:
                ans = int(p[-1])
            except ValueError:
                ans = 0
            opts = p[1:-1]
            if 0 <= ans < len(opts):
                q.append([p[0], opts, ans, "正确答案是「%s」，再检查一遍计算过程。" % opts[ans]])
    return {
        "title": title,
        "sum": sec.get("SUM", []),
        "how": sec.get("HOW", []),
        "words": [],
        "quiz": q,
        "open": [],
        "parts": [],
        "enWords": [],
    }


def parse_text_parts(path):
    """解析 text3-6.txt：每单元由 @A_TEXT/@B_TEXT 里的 == 板块 == 分隔"""
    units = []
    cur = None
    tag = None
    for line in read_lines(path):
        s = line.strip()
        if not s or s.startswith(";"):
            continue
        if s.startswith("#UNIT"):
            cur = {"title": s[len("#UNIT"):].strip(), "parts": []}
            units.append(cur)
            tag = None
            continue
        if s.startswith("@"):
            tag = s[1:].strip()
            continue
        if cur is None or tag is None:
            continue
        left, _, right = s.rpartition("|")
        if left.startswith("==") and left.rstrip("=").strip():
            label = left.strip("= ").strip()
            if tag.startswith("B_"):
                label = "B · " + label
            elif tag.startswith("A_"):
                label = "A · " + label
            cur["parts"].append({"k": label, "lines": []})
        else:
            if not cur["parts"]:
                cur["parts"].append({"k": "课文", "lines": []})
            if "|" in s:
                en, zh = s.split("|", 1)
            else:
                en, zh = s, ""
            cur["parts"][-1]["lines"].append([en.strip(), zh.strip()])
    # 去掉空板块
    for u in units:
        u["parts"] = [p for p in u["parts"] if p["lines"]]
    return units


def parse_en_words(path):
    """grade*.txt：每单元 @A_WORDS/@B_WORDS 里的 单词|中文|词性"""
    units = parse_units(path, {"WORDS", "A_WORDS", "B_WORDS"})
    out = []
    for title, sec in units:
        ws = []
        for line in sec.get("WORDS", []) + sec.get("A_WORDS", []) + sec.get("B_WORDS", []):
            p = line.split("|")
            if len(p) >= 2:
                ws.append([p[0], p[1], p[2] if len(p) > 2 else ""])
        out.append({"title": title, "words": ws})
    return out


def build_en(g):
    units = []
    gpath = os.path.join(DATA, "grade%d.txt" % g)
    tpath = os.path.join(DATA, "text%d.txt" % g)
    gw = parse_en_words(gpath)
    if os.path.exists(tpath):
        tp = parse_text_parts(tpath)
        for i, u in enumerate(tp):
            words = gw[i]["words"] if i < len(gw) else []
            # 按板块把课文再分组：Part A / Part B 由板块顺序自然呈现
            units.append({
                "title": u["title"],
                "sum": ["共 %d 个板块，先听读对话，再认读单词。" % len(u["parts"])],
                "how": [
                    "先跟读 Let's talk 对话 2 遍，再看着中文说英文。",
                    "单词按「看—读—遮住回想」三步记，每天 6 个。",
                ],
                "words": [],
                "quiz": [],
                "open": [],
                "parts": u["parts"],
                "enWords": words,
            })
    else:
        # 1-2 年级启蒙
        raw = parse_units(gpath, {"TEXT", "WORDS"})
        for title, sec in raw:
            lines = []
            for s in sec.get("TEXT", []):
                en, zh = (s.split("|", 1) + [""])[:2]
                lines.append([en.strip(), zh.strip()])
            ws = []
            for s in sec.get("WORDS", []):
                p = s.split("|")
                if len(p) >= 2:
                    ws.append([p[0], p[1], p[2] if len(p) > 2 else ""])
            units.append({
                "title": title,
                "sum": ["英语启蒙单元（非教材）：先听读句子，再认单词。"],
                "how": ["跟着读句子，边读边做动作，每天 5 分钟。", "单词只要求听懂、会说，不要求默写。"],
                "words": [],
                "quiz": [],
                "open": [],
                "parts": [{"k": "课文", "lines": lines}] if lines else [],
                "enWords": ws,
            })
    # 根据单词自动生成 8~10 道小测
    pool = []
    for u in units:
        for w in u["enWords"]:
            if w[0].isalpha() and w[1]:
                pool.append(w)
    rnd = random.Random(100 + g)
    rnd.shuffle(pool)
    quizzes = []
    used = set()
    zh_all = [w[1] for w in pool]
    for w in pool:
        if len(quizzes) >= 10:
            break
        if w[0].lower() in used:
            continue
        used.add(w[0].lower())
        distract = []
        for z in zh_all:
            if z != w[1] and z not in distract:
                distract.append(z)
            if len(distract) >= 3:
                break
        if len(distract) < 3:
            continue
        opts = distract + [w[1]]
        rnd.shuffle(opts)
        ans = opts.index(w[1])
        quizzes.append([w[0], opts, ans, "「%s」的意思是：%s。" % (w[0], w[1])])
    for u in units:
        u["enQuiz"] = quizzes
    return units, quizzes


def main():
    grades = []
    for g in range(1, 7):
        cn_raw = parse_units(os.path.join(DATA, "cn%d.txt" % g), {"SUM", "HOW", "CZI", "QUIZ", "OPEN"})
        cn = [parse_cn_unit(t, s) for t, s in cn_raw]
        en_units, en_all_quiz = build_en(g)
        # 英语小测按年级一份，挂到每个单元上会重复，因此单独放 grade 级
        for u in en_units:
            u.pop("enQuiz", None)
        math = {}
        for key, fname in (("jj", "mathjj%d.txt"), ("rj", "mathrj%d.txt")):
            raw = parse_units(os.path.join(DATA, fname % g), {"SUM", "HOW", "QUIZ"})
            math[key] = [parse_math_unit(t, s) for t, s in raw]
        grades.append({
            "g": g,
            "name": GRADE_NAMES[g],
            "cn": cn,
            "math": math,
            "en": en_units,
            "enQuiz": en_all_quiz,
        })
        print("grade", g, "cn", len(cn), "math jj/rj", len(math["jj"]), len(math["rj"]), "en", len(en_units), "enQuiz", len(en_all_quiz))

    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump({"grades": grades}, f, ensure_ascii=False, separators=(",", ":"))
    print("written", OUT, os.path.getsize(OUT), "bytes")


if __name__ == "__main__":
    main()
