#!/usr/bin/env python3
"""Minimal Java class-file reader (up to major 69 / Java 25).

Used only to READ the pinned 26.4 client.jar bytecode so that constants and
control flow can be checked against the pseudocode. It emits a readable
disassembly of selected methods; no Mojang source is copied into the mod.
"""
import struct
import sys
import zipfile
from pathlib import Path

CONSTANT_TAGS = {
    1: "Utf8", 3: "Integer", 4: "Float", 5: "Long", 6: "Double",
    7: "Class", 8: "String", 9: "Fieldref", 10: "Methodref",
    11: "InterfaceMethodref", 12: "NameAndType", 15: "MethodHandle",
    16: "MethodType", 17: "Dynamic", 18: "InvokeDynamic", 19: "Module",
    20: "Package",
}


class Reader:
    def __init__(self, b): self.b, self.i = b, 0
    def u1(self): v = self.b[self.i]; self.i += 1; return v
    def u2(self): v = struct.unpack_from(">H", self.b, self.i)[0]; self.i += 2; return v
    def u4(self): v = struct.unpack_from(">I", self.b, self.i)[0]; self.i += 4; return v
    def take(self, n): v = self.b[self.i:self.i+n]; self.i += n; return v


def parse_constant_pool(r):
    count = r.u2()
    cp = {}
    i = 1
    while i < count:
        tag = r.u1()
        t = CONSTANT_TAGS.get(tag, "?%d" % tag)
        if t == "Utf8":
            n = r.u2(); cp[i] = ("Utf8", r.take(n).decode("utf-8", "replace"))
        elif t in ("Integer", "Float"):
            cp[i] = (t, struct.unpack(">i" if t == "Integer" else ">f", r.take(4))[0])
        elif t in ("Long", "Double"):
            cp[i] = (t, struct.unpack(">q" if t == "Long" else ">d", r.take(8))[0]); i += 1
        elif t in ("Class", "String", "MethodType", "Module", "Package"):
            cp[i] = (t, r.u2())
        elif t in ("Fieldref", "Methodref", "InterfaceMethodref", "NameAndType", "Dynamic", "InvokeDynamic"):
            cp[i] = (t, (r.u2(), r.u2()))
        elif t == "MethodHandle":
            cp[i] = (t, (r.u1(), r.u2()))
        else:
            raise ValueError("unknown cp tag %d at %d" % (tag, i))
        i += 1
    return cp


def cp_str(cp, idx, depth=0):
    if idx not in cp or depth > 3: return "#%d" % idx
    t, v = cp[idx]
    if t == "Utf8": return v
    if t == "Class": return cp_str(cp, v, depth+1)
    if t == "String": return '"' + cp_str(cp, v, depth+1) + '"'
    if t in ("Integer", "Float", "Long", "Double"): return repr(v)
    if t in ("Fieldref", "Methodref", "InterfaceMethodref"):
        c, nt = v
        return cp_str(cp, c, depth+1) + "." + cp_str(cp, nt, depth+1)
    if t == "NameAndType":
        n, d = v
        return cp_str(cp, n, depth+1) + ":" + cp_str(cp, d, depth+1)
    return "%s#%s" % (t, v)


def parse_class(b):
    r = Reader(b)
    assert r.u4() == 0xCAFEBABE
    minor, major = r.u2(), r.u2()
    cp = parse_constant_pool(r)
    access = r.u2(); this_class = r.u2(); super_class = r.u2()
    interfaces = [r.u2() for _ in range(r.u2())]
    fields = []
    for _ in range(r.u2()):
        acc, name, desc = r.u2(), r.u2(), r.u2()
        nattr = r.u2()
        for _a in range(nattr):
            an = r.u2(); ln = r.u4(); r.take(ln)
        fields.append((acc, cp_str(cp, name), cp_str(cp, desc)))
    methods = []
    for _ in range(r.u2()):
        acc, name, desc = r.u2(), r.u2(), r.u2()
        attrs = {}
        for _a in range(r.u2()):
            an = r.u2(); ln = r.u4(); data = r.take(ln)
            attrs[cp_str(cp, an)] = data
        methods.append((acc, cp_str(cp, name), cp_str(cp, desc), attrs))
    return dict(major=major, cp=cp, this=cp_str(cp, this_class), fields=fields,
                methods=methods)


# bytecode lengths (0x00..0xc9); variable-length handled separately
FIXED = {}
for op in range(0x00, 0x10): FIXED[op] = 0
FIXED.update({0x10:1,0x11:1,0x12:1,0x13:2,0x14:2,0x15:1,0x16:1,0x17:1,0x18:1,
 0x19:1,0x1a:1,0x1b:1,0x1c:1,0x1d:1,0x36:1,0x37:1,0x38:1,0x39:1,0x3a:1,
 0x84:2,0x99:2,0x9a:2,0x9b:2,0x9c:2,0x9d:2,0x9e:2,0x9f:2,0xa0:2,0xa1:2,
 0xa2:2,0xa3:2,0xa4:2,0xa5:2,0xa6:2,0xa7:2,0xa8:2,0xa9:2,0xb2:2,0xb3:2,
 0xb4:2,0xb5:2,0xb6:2,0xb7:2,0xb8:2,0xb9:4,0xba:4,0xbb:2,0xbc:1,0xbd:2,
 0xc0:2,0xc1:2,0xc6:2,0xc7:2,0xc8:4})
for op in range(0x1e, 0x36): FIXED[op] = 0
for op in range(0x3b, 0x84): FIXED[op] = 0
for op in range(0x85, 0x99): FIXED[op] = 0
for op in range(0xac, 0xb2): FIXED[op] = 0
FIXED.update({0xc2:2,0xc3:2,0xc4:0,0xc5:3,0xc6:2,0xc7:2,0xc8:4,0xc9:2})


def disasm(code, cp):
    r = Reader(code)
    out = []
    while r.i < len(code):
        pc = r.i
        op = r.u1()
        if op == 0xaa:  # tableswitch
            pad = (4 - (r.i % 4)) % 4; r.take(pad)
            default, low, high = struct.unpack(">iii", r.take(12))
            n = high - low + 1
            jumps = struct.unpack(">%di" % n, r.take(4*n))
            out.append("%4d tableswitch default=%d low=%d high=%d jumps=%s" %
                       (pc, pc+default, low, high, [pc+j for j in jumps]))
            continue
        if op == 0xab:  # lookupswitch
            pad = (4 - (r.i % 4)) % 4; r.take(pad)
            default, n = struct.unpack(">ii", r.take(8))
            pairs = struct.unpack(">%di" % (2*n), r.take(8*n))
            out.append("%4d lookupswitch default=%d pairs=%s" %
                       (pc, pc+default, [(pairs[2*i], pc+pairs[2*i+1]) for i in range(n)]))
            continue
        if op == 0xc4:  # wide
            op2 = r.u1(); idx = r.u2(); extra = r.take(2) if op2 == 0x84 else b""
            out.append("%4d wide %d #%d" % (pc, op2, idx)); continue
        n = FIXED.get(op)
        if n is None:
            out.append("%4d UNKNOWN 0x%02x" % (pc, op)); break
        raw = r.take(n)
        extra = ""
        if op in (0x12, 0x13, 0x14, 0xb2, 0xb3, 0xb4, 0xb5, 0xb6, 0xb7, 0xb8, 0xb9, 0xba, 0xbb, 0xbd, 0xc0, 0xc1, 0xc5):
            idx = raw[0] if len(raw) == 1 else struct.unpack(">H", raw[:2])[0]
            extra = " " + cp_str(cp, idx)
        elif op in (0x10, 0x15, 0x16, 0x17, 0x18, 0x19, 0x36, 0x37, 0x38, 0x39, 0x3a, 0xa9, 0xbc):
            extra = " %d" % raw[0]
        elif op in (0x11, 0x84, 0x99, 0x9a, 0x9b, 0x9c, 0x9d, 0x9e, 0x9f, 0xa0, 0xa1, 0xa2,
                    0xa3, 0xa4, 0xa5, 0xa6, 0xa7, 0xa8, 0xc6, 0xc7, 0xc8):
            v = struct.unpack(">h", raw[:2])[0] if len(raw) >= 2 else raw[0]
            extra = " %d" % v
        elif op == 0xb9 or op == 0xba:
            pass
        out.append("%4d 0x%02x%s" % (pc, op, extra))
    return out


def dump(jar, cls, method_filter=None, show_code=True):
    z = zipfile.ZipFile(jar)
    c = parse_class(z.read(cls + ".class"))
    print("== %s (major %d) ==" % (c["this"], c["major"]))
    for acc, name, desc, attrs in c["methods"]:
        if method_filter and method_filter not in name and method_filter not in desc:
            continue
        print("  METHOD %s %s" % (name, desc))
        if show_code and "Code" in attrs:
            r = Reader(attrs["Code"])
            max_stack, max_locals, clen = r.u2(), r.u2(), r.u4()
            code = r.take(clen)
            for line in disasm(code, c["cp"]): print("    " + line)


if __name__ == "__main__":
    jar = sys.argv[1]
    cls = sys.argv[2]
    mf = sys.argv[3] if len(sys.argv) > 3 else None
    dump(jar, cls, mf)
