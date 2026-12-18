import sys
import os


def strip_comments(src):
    out = []
    i = 0
    n = len(src)
    state = "code"
    while i < n:
        c = src[i]
        nxt = src[i + 1] if i + 1 < n else ""
        if state == "code":
            if c == '"':
                state = "string"
                out.append(c)
                i += 1
            elif c == "'":
                state = "char"
                out.append(c)
                i += 1
            elif c == "/" and nxt == "/":
                state = "line_comment"
                i += 2
            elif c == "/" and nxt == "*":
                state = "block_comment"
                i += 2
            else:
                out.append(c)
                i += 1
        elif state == "string":
            out.append(c)
            if c == "\\":
                if i + 1 < n:
                    out.append(src[i + 1])
                    i += 2
                else:
                    i += 1
            elif c == '"':
                state = "code"
                i += 1
            else:
                i += 1
        elif state == "char":
            out.append(c)
            if c == "\\":
                if i + 1 < n:
                    out.append(src[i + 1])
                    i += 2
                else:
                    i += 1
            elif c == "'":
                state = "code"
                i += 1
            else:
                i += 1
        elif state == "line_comment":
            if c == "\n":
                out.append(c)
                state = "code"
            i += 1
        elif state == "block_comment":
            if c == "*" and nxt == "/":
                state = "code"
                i += 2
            else:
                if c == "\n":
                    out.append(c)
                i += 1
    return "".join(out)


def clean_blank_lines(text):
    lines = text.split("\n")
    result = []
    blank = 0
    for line in lines:
        if line.strip() == "":
            blank += 1
            if blank <= 1:
                result.append("")
        else:
            blank = 0
            result.append(line.rstrip())
    return "\n".join(result)


def main():
    root = sys.argv[1]
    count = 0
    for dirpath, _, filenames in os.walk(root):
        for name in filenames:
            if not name.endswith(".java"):
                continue
            path = os.path.join(dirpath, name)
            with open(path, "r", encoding="utf-8") as f:
                src = f.read()
            stripped = strip_comments(src)
            stripped = clean_blank_lines(stripped)
            if stripped != src:
                with open(path, "w", encoding="utf-8", newline="\n") as f:
                    f.write(stripped)
                count += 1
    print("stripped files:", count)


if __name__ == "__main__":
    main()
