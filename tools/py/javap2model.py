"""Rebuilds a ModelBase constructor from `javap -c -p` output (1.12 SRG names) as 1.7.10 SRG Java source.
Handles: textureWidth/Height, new ModelRenderer(this, u, v), setRotationPoint, addBox(FFFIIIF), setRotateAngle /
direct rotateAngle puts, addChild, mirror. Usage: javap2model.py javap.txt ClassName out.java package"""
import re, sys
txt = open(sys.argv[1], encoding='utf-8', errors='replace').read()
cls, out, pkg = sys.argv[2], sys.argv[3], sys.argv[4]
m = re.search(r'public [\w.]+\.' + cls + r'\(\);\s*\n\s*Code:\n(.*?)\n\n', txt, re.S)
code = m.group(1).splitlines()
consts = {}
for line in txt.splitlines():
    mm = re.match(r'\s*#(\d+) = (Float|Integer|Double)\s+(\S+)', line)
    if mm: consts[mm.group(1)] = mm.group(3).rstrip('fd')
stack = []
lines = []
fields = []
def pop(n):
    global stack
    v = stack[-n:] if n else []
    stack = stack[:-n] if n else stack
    return v
for raw in code:
    mm = re.match(r'\s*\d+: (\w+)\s*(.*)', raw)
    if not mm: continue
    op, arg = mm.group(1), mm.group(2)
    if op in ('aload_0',):
        stack.append('this')
    elif op.startswith('fconst_'):
        stack.append(op[-1] + '.0F')
    elif op.startswith('iconst_'):
        stack.append('-1' if op.endswith('m1') else op[-1])
    elif op in ('bipush', 'sipush'):
        stack.append(arg.split()[0])
    elif op in ('ldc', 'ldc_w'):
        c = re.search(r'// (float|int) (\S+)', arg)
        stack.append(c.group(2).rstrip('f') + ('F' if c.group(1) == 'float' else ''))
    elif op == 'new':
        stack.append('NEW')
    elif op == 'dup':
        stack.append(stack[-1])
    elif op == 'getfield':
        f = re.search(r'Field (?:[\w/$]+\.)?(\w+):', arg).group(1)
        o = stack.pop()
        stack.append('this.' + f if o == 'this' else o + '.' + f)
    elif op == 'putfield':
        f = re.search(r'Field (?:[\w/$]+\.)?(\w+):', arg).group(1)
        v = stack.pop(); o = stack.pop()
        tgt = ('this.' + f) if o == 'this' else (o + '.' + f)
        tgt = tgt.replace('.field_78090_t', '.field_78090_t').replace('.textureWidth', '.field_78090_t').replace('.textureHeight', '.field_78089_u')
        for a, b in (('.rotateAngleX', '.field_78795_f'), ('.rotateAngleY', '.field_78796_g'), ('.rotateAngleZ', '.field_78808_h'), ('.mirror', '.field_78809_i')):
            tgt = tgt.replace(a, b)
        if v.startswith('new ModelRenderer'):
            fields.append(f)
        lines.append('        %s = %s;' % (tgt, v))
    elif op == 'invokespecial' and 'ModelRenderer."<init>":(Lnet/minecraft/client/model/ModelBase;)V' in arg:
        pop(1)  # this
        stack.pop()
        stack[-1] = 'new ModelRenderer(this)'
    elif op == 'invokespecial' and 'ModelBox."<init>"' in arg:
        a = pop(11)
        stack.pop(); stack.pop()  # dup + NEW
        stack.append('BOX(%s)' % ', '.join(a))
    elif op == 'invokeinterface' and 'List.add' in arg:
        b = stack.pop(); stack.pop()
        lines.append('        box(%s);' % b[4:-1])
        stack.append('true')
    elif op == 'invokespecial' and 'ModelRenderer."<init>"' in arg:
        u, v = pop(2); pop(1)  # this
        stack.pop()  # the dup copy of NEW
        stack[-1] = 'new ModelRenderer(this, %s, %s)' % (u, v)
    elif op == 'invokespecial':
        # super() etc
        n = len(re.search(r'\((.*?)\)', arg).group(1).replace('L', '').split(';')) if False else 0
        if stack and stack[-1] == 'this': stack.pop()
    elif op == 'invokevirtual':
        name = re.search(r'Method (?:[\w/$]+\.)?(\w+):\((.*?)\)', arg)
        meth, sig = name.group(1), name.group(2)
        nargs = len(re.findall(r'L[^;]+;|[FIZDJ]', sig))
        args = pop(nargs); obj = stack.pop()
        rename = {'func_78793_a': 'func_78793_a', 'setRotationPoint': 'func_78793_a', 'func_78790_a': 'func_78790_a', 'addBox': 'func_78790_a',
                  'func_78792_a': 'func_78792_a', 'addChild': 'func_78792_a', 'func_78784_a': 'func_78784_a'}
        if meth in ('setRotateAngle', 'setRotation', 'setRotationAngle'):
            lines.append('        %s.field_78795_f = %s; %s.field_78796_g = %s; %s.field_78808_h = %s;' % (args[0], args[1], args[0], args[2], args[0], args[3]))
        else:
            meth = rename.get(meth, meth)
            if meth in ('func_78790_a',) and len(args) == 6: args.append('0.0F')
            lines.append('        %s.%s(%s);' % (obj, meth, ', '.join(args)))
            if 'ModelRenderer;' in arg.split(')')[-1]: stack.append(obj)
    elif op == 'pop':
        if stack: stack.pop()
    elif op == 'return':
        break
src = '''package %s;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

/** Rebuilt from the 3.9.6 bytecode of %s (javap2model.py). */
@SideOnly(Side.CLIENT)
public class %s extends ModelBase {
%s

    public %s() {
%s
    }

    /** 1.12 Blockbench cube: ModelBox(renderer, u, v, x, y, z, w, h, d, inflate, mirror). */
    private static void box(ModelRenderer r, int u, int v, float x, float y, float z, int w, int h, int d, float inflate, boolean mirror) {
        boolean m = r.field_78809_i;
        r.field_78809_i = mirror;
        r.field_78804_l.add(new net.minecraft.client.model.ModelBox(r, u, v, x, y, z, w, h, d, inflate));
        r.field_78809_i = m;
    }
}
''' % (pkg, cls, cls, '\n'.join('    public ModelRenderer %s;' % f for f in fields), cls, '\n'.join(lines))
src = src.replace('this.textureWidth', 'this.field_78090_t').replace('this.textureHeight', 'this.field_78089_u')
open(out, 'w', encoding='utf-8').write(src)
print(cls, len(fields), 'parts', len(lines), 'lines')
