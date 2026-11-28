"""WoD: copies WoDBetweenlandsBackport sources into this project and renames SRG members (func_*/field_*) to MCP names.

Usage: python -I tools/srg2mcp.py <submod src dir> <target java dir>
Only identifiers in code are renamed; string and char literals are left alone (reflection by SRG name keeps working
in the reobfuscated jar). Names without an MCP name stay SRG (the dev workspace keeps them too).
Writes tools/srg2mcp-report.txt with the counts and the names that had no MCP name.
"""
import csv, os, re, sys

CSV = os.path.expanduser('~/.gradle/caches/minecraft/net/minecraftforge/forge/1.7.10-10.13.4.1614-1.7.10/unpacked/conf/')
names = {}
for f in ('methods.csv', 'fields.csv'):
    with open(CSV + f, encoding='utf-8') as h:
        for row in csv.DictReader(h):
            names[row['searge']] = row['name']

SRG = re.compile(r'\b(?:func|field)_\d+_[A-Za-z]+_?\b')
# Inner classes the SRG compile jar had no InnerClasses entry for, written with '$' in the submod
INNER = [('ISound$AttenuationType', 'ISound.AttenuationType')]


def convert(code, stats, missing):
    out, i, n = [], 0, len(code)
    seg_start = 0

    def flush(end):
        seg = code[seg_start:end]

        def rep(m):
            s = m.group(0)
            if s in names:
                stats['renamed'] += 1
                return names[s]
            missing.add(s)
            return s
        seg = SRG.sub(rep, seg)
        for a, b in INNER:
            seg = seg.replace(a, b)
        out.append(seg)

    while i < n:
        c = code[i]
        if c == '/' and i + 1 < n and code[i + 1] == '/':
            j = code.find('\n', i)
            j = n if j < 0 else j
            i = j
            continue
        if c == '/' and i + 1 < n and code[i + 1] == '*':
            j = code.find('*/', i + 2)
            i = n if j < 0 else j + 2
            continue
        if c in '"\'':
            flush(i)
            j = i + 1
            while j < n and code[j] != c:
                j += 2 if code[j] == '\\' else 1
            out.append(code[i:j + 1])
            i = j + 1
            seg_start = i
            continue
        i += 1
    flush(n)
    return ''.join(out)


def main():
    src, dst = sys.argv[1], sys.argv[2]
    stats = {'files': 0, 'renamed': 0}
    missing = set()
    for root, _, files in os.walk(src):
        for f in files:
            if not f.endswith('.java'):
                continue
            p = os.path.join(root, f)
            rel = os.path.relpath(p, src)
            code = open(p, encoding='utf-8').read()
            new = convert(code, stats, missing)
            q = os.path.join(dst, rel)
            os.makedirs(os.path.dirname(q), exist_ok=True)
            open(q, 'w', encoding='utf-8', newline='').write(new)
            stats['files'] += 1
    rep = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'srg2mcp-report.txt')
    with open(rep, 'w', encoding='utf-8') as h:
        h.write('files %d, renamed %d, without MCP name %d\n' % (stats['files'], stats['renamed'], len(missing)))
        for s in sorted(missing):
            h.write(s + '\n')
    print(open(rep, encoding='utf-8').readline().strip())


main()
