import gzip, io, sys, json, collections

END, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTE_A, STRING, LIST, COMPOUND, INT_A, LONG_A = range(13)


class R:
    def __init__(self, data):
        self.d = data
        self.i = 0

    def u1(self):
        v = self.d[self.i]; self.i += 1; return v

    def i1(self):
        v = self.u1(); return v - 256 if v > 127 else v

    def i2(self):
        v = int.from_bytes(self.d[self.i:self.i + 2], 'big', signed=True); self.i += 2; return v

    def i4(self):
        v = int.from_bytes(self.d[self.i:self.i + 4], 'big', signed=True); self.i += 4; return v

    def i8(self):
        v = int.from_bytes(self.d[self.i:self.i + 8], 'big', signed=True); self.i += 8; return v

    def f4(self):
        import struct
        v = struct.unpack('>f', self.d[self.i:self.i + 4])[0]; self.i += 4; return v

    def f8(self):
        import struct
        v = struct.unpack('>d', self.d[self.i:self.i + 8])[0]; self.i += 8; return v

    def s(self):
        n = int.from_bytes(self.d[self.i:self.i + 2], 'big'); self.i += 2
        v = self.d[self.i:self.i + n].decode('utf-8', 'replace'); self.i += n; return v

    def payload(self, t):
        if t == BYTE: return self.i1()
        if t == SHORT: return self.i2()
        if t == INT: return self.i4()
        if t == LONG: return self.i8()
        if t == FLOAT: return self.f4()
        if t == DOUBLE: return self.f8()
        if t == BYTE_A:
            n = self.i4(); v = list(self.d[self.i:self.i + n]); self.i += n; return v
        if t == STRING: return self.s()
        if t == LIST:
            et = self.u1(); n = self.i4()
            return [self.payload(et) for _ in range(n)]
        if t == COMPOUND:
            out = {}
            while True:
                tt = self.u1()
                if tt == END: return out
                k = self.s()
                out[k] = self.payload(tt)
        if t == INT_A:
            n = self.i4(); return [self.i4() for _ in range(n)]
        if t == LONG_A:
            n = self.i4(); return [self.i8() for _ in range(n)]
        raise ValueError('bad tag %d' % t)


path = sys.argv[1]
raw = open(path, 'rb').read()
data = gzip.decompress(raw) if raw[:2] == b'\x1f\x8b' else raw
r = R(data)
t = r.u1()
name = r.s()
root = r.payload(t)

print('根标签:', name, '| DataVersion:', root.get('DataVersion'))
print('尺寸 size:', root.get('size'), '| palette 条目数:', len(root.get('palette', [])))

palette = [p.get('Name') for p in root.get('palette', [])]
print('\n--- 方块种类 ---')
for n, c in collections.Counter(palette).items():
    print(' ', n)

foreign = [p for p in palette if p and not (p.startswith('minecraft:') or p.startswith('better-z1:'))]
print('\n外来命名空间方块:', foreign if foreign else '无')

print('\n--- 方块实体（箱子/刷怪笼等）---')
for be in root.get('blocks', []):
    if 'nbt' in be:
        print(' 位置', be['pos'], '| id =', be['nbt'].get('id'))
        if be['nbt'].get('id') == 'minecraft:spawner':
            print('   SpawnData =', json.dumps(be['nbt'].get('SpawnData'), ensure_ascii=False))
            print('   SpawnCount =', be['nbt'].get('SpawnCount'), ' RequiredPlayerRange =', be['nbt'].get('RequiredPlayerRange'))
        if be['nbt'].get('id') == 'minecraft:chest':
            print('   LootTable =', be['nbt'].get('LootTable'), '| 已有物品 =', len(be['nbt'].get('Items', [])))

ents = root.get('entities', [])
print('\n--- 实体 ---', len(ents), '个')
for e in ents:
    print(' ', e.get('nbt', {}).get('id'), 'pos =', e.get('pos'))
