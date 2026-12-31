"""Menjaga jarak antarharakat di font Amiri.

Tiap bentuk huruf punya satu titik sambung harakat atas. Bila titik dua huruf bersebelahan terlalu dekat (lam-ya, lam-ha-mim,
ha-jim), harakatnya bersentuhan. Di sini dihitung jarak titik itu untuk setiap pasangan bentuk huruf, lalu harakat kanan
digeser sedikit ke kanan dan harakat kiri sedikit ke kiri sampai berjarak [CELAH]. Hurufnya sendiri tidak bergeser.
"""
from fontTools.pens.basePen import BasePen
from fontTools.ttLib.tables import otTables as ot

CELAH = 30     # jarak kosong terkecil antarharakat (satuan font, 1000 per em)
LANGKAH = 40   # ketelitian pengelompokan huruf
SEMPIT = 300   # huruf yang lebih sempit dari ini biasanya diapit dua harakat rapat: harakatnya sendiri diam, yang di luar menepi
BATAS = 40     # geseran terbesar untuk satu pasangan, supaya harakat tidak pernah keluar dari hurufnya

# Harakat yang lebarnya mirip dijadikan satu kelompok
INDUK = {
    'baris': ['fatha-ar', 'damma-ar', 'fathatan-ar', 'dammatan-ar', 'openfathatan-ar', 'opendammatan-ar', 'dammainverted-ar', 'fathatwodots-ar', 'alefabove-ar', 'madda-ar'],
    'sukun': ['sukun-ar', 'sukunround-ar', 'sukunoval-ar', 'hahabove-ar'],
    'syaddah': ['shadda-ar'],
}
ANAK = ['fatha-ar.small', 'damma-ar.small', 'fathatan-ar.small', 'dammatan-ar.small', 'openfathatan-ar.small', 'opendammatan-ar.small', 'alefabove-ar', 'madda-ar']


def _garis(gs, n):
    pol = []

    class P(BasePen):
        def _moveTo(q, p): pol.append([p])
        def _lineTo(q, p): pol[-1].append(p)
        def _curveToOne(q, a, b, c):
            o = pol[-1][-1]
            for i in range(1, 5):
                t = i / 4; pol[-1].append(tuple((1-t)**3*o[j] + 3*(1-t)**2*t*a[j] + 3*(1-t)*t*t*b[j] + t**3*c[j] for j in (0, 1)))
    gs[n].draw(P(gs)); return pol


def _tepi(titik, pita=10):
    """Tepi kiri dan kanan di tiap ketinggian."""
    kiri, kanan = {}, {}
    for pol in titik:
        for (x0, y0), (x1, y1) in zip(pol, pol[1:] + pol[:1]):
            n = max(1, int(abs(y1 - y0) // 4))
            for i in range(n + 1):
                t = i / n; x = x0 + (x1 - x0) * t; y = round((y0 + (y1 - y0) * t) / pita)
                kiri[y] = min(kiri.get(y, 9e9), x); kanan[y] = max(kanan.get(y, -9e9), x)
    return kiri, kanan


def pasang(f):
    gpos = f['GPOS'].table; urut = f.getReverseGlyphMap(); gs = f.getGlyphSet(); gdef = f['GDEF'].table
    daftar = gpos.LookupList.Lookup
    jangkar, titik = {}, {}
    # Titik sambung harakat atas: aturan terakhir yang memuat hurufnya yang berlaku
    for l in daftar:
        if l.LookupType != 4: continue
        for s in l.SubTable:
            s = getattr(s, 'ExtSubTable', s)
            kelas = {r.Class: 1 for n, r in zip(s.MarkCoverage.glyphs, s.MarkArray.MarkRecord) if n == 'fatha-ar'}
            if not kelas: continue
            k = next(iter(kelas))
            for n, r in zip(s.MarkCoverage.glyphs, s.MarkArray.MarkRecord):
                if r.Class == k: jangkar[n] = (r.MarkAnchor.XCoordinate, r.MarkAnchor.YCoordinate)
            for b, r in zip(s.BaseCoverage.glyphs, s.BaseArray.BaseRecord):
                if r.BaseAnchor[k] is not None: titik[b] = r.BaseAnchor[k].XCoordinate
    ada = {j: [n for n in ns if n in urut and n in jangkar] for j, ns in INDUK.items()}; ada = {j: ns for j, ns in ada.items() if ns}
    anak = [n for n in ANAK if n in urut]

    def geser(n, dx, dy): return [[(x + dx, y + dy) for x, y in q] for q in _garis(gs, n)]
    def bentuk(j):
        hasil = []
        for n in ada[j]:
            t = geser(n, -jangkar[n][0], -jangkar[n][1])
            if j == 'syaddah': t += geser('fatha-ar.small', 200 - jangkar[n][0], 51 - jangkar[n][1])   # letak fathah kecil di atas syaddah
            hasil.append(_tepi(t))
        return hasil
    rupa = {j: bentuk(j) for j in ada}
    def perlu(a, b):
        """Jarak titik terkecil supaya harakat kanan [a] dan kiri [b] tidak bersentuhan."""
        m = -999
        for ka, _ in rupa[a]:
            for _, kb in rupa[b]:
                for y, x in ka.items():
                    for dy in range(-(CELAH // 10), CELAH // 10 + 1):
                        if y + dy in kb: m = max(m, kb[y + dy] - x + max(0, CELAH ** 2 - (dy * 10) ** 2) ** .5)
        return m
    T = {(a, b): perlu(a, b) for a in ada for b in ada}
    # p = titik ke tepi kiri huruf kanan, q = tepi kanan ke titik huruf kiri; jarak titik = p + q
    p = dict(titik); q = {b: f['hmtx'][b][0] - x for b, x in titik.items()}; maks = max(T.values())
    qmin, pmin = min(q.values()), min(p.values())
    kp = {b: int((v - pmin) // LANGKAH) for b, v in p.items() if v + qmin < maks}; kq = {b: int((v - qmin) // LANGKAH) for b, v in q.items() if v + pmin < maks}
    kp = {b: min(k, int((maks - qmin - pmin) // LANGKAH)) for b, k in kp.items()}
    # Kelompok = (jarak titik, sempit atau tidak)
    sempit = {b: f['hmtx'][b][0] < SEMPIT for b in titik}
    kp = {b: (k, sempit[b]) for b, k in kp.items()}; kq = {b: (k, sempit[b]) for b, k in kq.items()}
    np_, nq = sorted(set(kp.values())), sorted(set(kq.values()))
    jenis = list(ada)

    # Saringan: hanya harakat atas; kasrah dan titik bawah dilewati
    atas = sorted({n for ns in ada.values() for n in ns} | set(anak), key=lambda n: urut[n])
    c = ot.Coverage(); c.glyphs = atas; gdef.MarkGlyphSetsDef.Coverage.append(c); gdef.MarkGlyphSetsDef.MarkSetCount = len(gdef.MarkGlyphSetsDef.Coverage); saring = len(gdef.MarkGlyphSetsDef.Coverage) - 1
    geseran = {}
    def tunggal(dx, dy=0):
        if (dx, dy) not in geseran:
            v = ot.ValueRecord(); v.XPlacement = dx; v.YPlacement = dy; s = ot.SinglePos(); s.Format = 1; s.ValueFormat = 3; s.Value = v; cv = ot.Coverage(); cv.glyphs = atas; s.Coverage = cv
            l = ot.Lookup(); l.LookupType = 1; l.LookupFlag = 0; l.SubTable = [s]; l.SubTableCount = 1; daftar.append(l); geseran[dx, dy] = len(daftar) - 1
        return geseran[dx, dy]
    def kelas(d):
        k = ot.ClassDef(); k.classDefs = {n: v for n, v in d.items() if v}; return k
    J = {j: i + 1 for i, j in enumerate(jenis)}; A = len(jenis) + 1; awal = A + 1
    tanda = {n: J[j] for j, ns in ada.items() for n in ns}
    # Alif kecil dan madd bisa menjadi anak sekaligus induk; kelasnya tetap kelas induknya
    anakSaja = {n: A for n in anak if n not in tanda}
    sebagaiAnak = [A] + [J['baris']]
    lq = {b: awal + nq.index(k) for b, k in kq.items()}
    def d_(i, j, a, b):
        D = (pmin + i[0] * LANGKAH + LANGKAH / 2) + (qmin + j[0] * LANGKAH + LANGKAH / 2)
        d = T[a, b] - D
        return 0 if d <= 4 else min(BATAS, d)
    def rantai(kiri):
        """kiri=False: menggeser harakat kanan ke kanan; kiri=True: menggeser harakat kiri ke kiri."""
        # Satu subtabel untuk tiap kelompok huruf kanan, supaya tidak melewati batas ukuran tabel
        l = ot.Lookup(); l.LookupType = 8; l.LookupFlag = 16; l.MarkFilteringSet = saring; l.SubTable = []; n = 0
        for i in np_:
            s, k = bagian(kiri, i)
            if k: l.SubTable.append(s); n += k
        l.SubTableCount = len(l.SubTable); return l, n
    def bagian(kiri, i):
        lp = {b: awal for b, k in kp.items() if k == i}
        s = ot.ChainContextPos(); s.Format = 2
        belakang = {**lp, **tanda, **anakSaja}; masuk = {**(lq if kiri else lp), **tanda}; depan = {**lq, **tanda, **anakSaja}
        s.BacktrackClassDef, s.InputClassDef, s.LookAheadClassDef = kelas(belakang), kelas(masuk), kelas(depan)
        cv = ot.Coverage(); cv.glyphs = sorted(lq if kiri else lp, key=lambda n: urut[n]); s.Coverage = cv
        himpun = {}
        for nj, j in enumerate(nq):
            # Bagian geseran untuk harakat kanan dan kiri
            for a in jenis:
                for b in jenis:
                    bagi = 1 if j[1] and not i[1] else 0 if i[1] and not j[1] else 0.5
                    # Sama-sama sempit: syaddah yang lebar diam, harakat tetangganya yang punya sela yang menepi
                    if bagi == 0.5 and a != b and 'syaddah' in (a, b): bagi = 1 if b == 'syaddah' else 0
                    if kiri: bagi = 1 - bagi
                    x = 10 * round(d_(i, j, a, b) * bagi / 10)
                    if x <= 0: continue
                    for an in [None] + (sebagaiAnak if a == 'syaddah' else [J['baris']] if a == 'baris' else []):
                        r = ot.ChainPosClassRule(); u = ot.PosLookupRecord()
                        sisip = [] if an is None else [an]
                        if kiri: r.Backtrack = sisip + [J[a], awal]; r.Input = [J[b]]; r.LookAhead = []; u.SequenceIndex = 1; u.LookupListIndex = tunggal(-x); kunci = awal + nj
                        else: r.Backtrack = []; r.Input = [J[a]]; r.LookAhead = sisip + [awal + nj, J[b]]; u.SequenceIndex = 1; u.LookupListIndex = tunggal(x); kunci = awal
                        r.PosLookupRecord = [u]; himpun.setdefault(kunci, []).append(r)
        if not himpun: return None, 0
        s.ChainPosClassSet = []
        for k in range(max(max(masuk.values()), max(himpun)) + 1):
            if k in himpun:
                h = ot.ChainPosClassSet(); h.ChainPosClassRule = himpun[k]; s.ChainPosClassSet.append(h)
            else: s.ChainPosClassSet.append(None)
        return s, sum(map(len, himpun.values()))
    def sebelum_madd():
        """Madd pada huruf آ menyatu dengan hurufnya, jadi harakat sebelumnya yang naik ke atasnya."""
        s = ot.ChainContextPos(); s.Format = 3; tetap = lambda n: setattr(c := ot.Coverage(), 'glyphs', sorted(n, key=lambda x: urut[x])) or c
        s.BacktrackCoverage = []; s.InputCoverage = [tetap(tanda)]; s.LookAheadCoverage = [tetap([n for n in urut if n.split('.')[0] == 'alefMadda-ar'])]
        u = ot.PosLookupRecord(); u.SequenceIndex = 0; u.LookupListIndex = tunggal(30, 120); s.PosLookupRecord = [u]
        l = ot.Lookup(); l.LookupType = 8; l.LookupFlag = 16; l.MarkFilteringSet = saring; l.SubTable = [s]; l.SubTableCount = 1; return l
    madd = sebelum_madd()
    ra, na = rantai(False); rb, nb = rantai(True)
    baru = [len(daftar), len(daftar) + 1, len(daftar) + 2]; daftar += [ra, rb, madd]; gpos.LookupList.LookupCount = len(daftar)
    for x in gpos.FeatureList.FeatureRecord:
        if x.FeatureTag == 'mkmk': x.Feature.LookupListIndex = sorted(x.Feature.LookupListIndex + baru); x.Feature.LookupCount = len(x.Feature.LookupListIndex)
    gdef.Version = max(gdef.Version, 0x00010002)
    print('jarak harakat:', len(np_), 'x', nq and len(nq), 'kelompok huruf,', na + nb, 'aturan,', len(geseran), 'geseran')
