#!/usr/bin/env python3
"""Memperbaiki letak tanda baca Al-Qur'an di font Amiri 1.000 (lisensi SIL OFL).

Di versi aslinya tanda waqaf (U+06D6..U+06DC) tidak punya titik sambung, jadi melayang sampai menindih
baris di atasnya, dan tanda madd (U+0653) menumpuk di atas alif kecil (U+0670). Ya dan ha di awal kata yang
memikul alif kecil (yaa ayyuhaa, haa-ulaa') diberi sambungan pendek seperti di mushaf supaya harakatnya tidak berdesakan.

Pakai: python3 tools/perbaiki_amiri.py asli.ttf hasil.ttf
"""
import copy
import sys
from fontTools.ttLib import TTFont
from fontTools.ttLib.tables import otTables as ot
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.pens.transformPen import TransformPen

SKALA = 0.78          # tanda waqaf dikecilkan sedikit supaya tidak menyita jarak baris
CELAH = 70            # jarak tanda waqaf dari harakat di bawahnya
DASAR = 860           # tinggi tanda waqaf yang berdiri sendiri setelah spasi


def anchor(x, y):
    a = ot.Anchor(); a.Format = 1; a.XCoordinate, a.YCoordinate = round(x), round(y); return a


def tambah_tanda(cakupan, larik, urut, nama, x, y):
    if nama in cakupan.glyphs: return
    r = ot.MarkRecord(); r.Class = 0; r.MarkAnchor = anchor(x, y)
    isi = list(zip(cakupan.glyphs, larik.MarkRecord)) + [(nama, r)]
    isi.sort(key=lambda t: urut[t[0]])
    cakupan.glyphs = [n for n, _ in isi]; larik.MarkRecord = [m for _, m in isi]; larik.MarkCount = len(isi)


def sambungan(f, awal, fatha, alif, madd, pendek, panjang):
    """[awal] + fathah + alif kecil -> alif kecilnya dipikul sambungan pendek; hanya bentuk glif, teksnya tidak berubah."""
    g = f['GSUB'].table; urut = f.getReverseGlyphMap(); daftar = g.LookupList.Lookup
    def ganti(tatwil):
        l = ot.Lookup(); l.LookupType = 2; l.LookupFlag = 0
        m = ot.MultipleSubst(); m.mapping = {alif: [tatwil, alif]}; l.SubTable = [m]; l.SubTableCount = 1; daftar.append(l); return len(daftar) - 1
    rantai = ot.Lookup(); rantai.LookupType = 6; rantai.LookupFlag = 0
    def cakup(n):
        c = ot.Coverage(); c.glyphs = sorted(n, key=lambda x: urut[x]); return c
    def aturan(depan, tujuan):
        c = ot.ChainContextSubst(); c.Format = 3
        c.BacktrackCoverage = [cakup([fatha]), cakup(awal)]; c.InputCoverage = [cakup([alif])]; c.LookAheadCoverage = [cakup([x]) for x in depan]
        r = ot.SubstLookupRecord(); r.SequenceIndex = 0; r.LookupListIndex = tujuan
        c.SubstLookupRecord = [r]
        c.BacktrackGlyphCount, c.InputGlyphCount, c.LookAheadGlyphCount, c.SubstCount = 2, 1, len(depan), 1
        return c
    # Tanda madd lebih lebar dari alif kecil, jadi sambungannya lebih panjang
    rantai.SubTable = [aturan([madd], ganti(panjang)), aturan([], ganti(pendek))]; rantai.SubTableCount = 2
    daftar.append(rantai); g.LookupList.LookupCount = len(daftar)
    fitur = [x.Feature for x in g.FeatureList.FeatureRecord if x.FeatureTag == 'calt']
    assert fitur
    for x in fitur: x.LookupListIndex = x.LookupListIndex + [len(daftar) - 1]; x.LookupCount = len(x.LookupListIndex)


def main(asal, hasil):
    f = TTFont(asal); urut = f.getReverseGlyphMap(); peta = f.getBestCmap(); glif = f.getGlyphSet(); gl = f['glyf']
    waqaf = [peta[u] for u in range(0x06D6, 0x06DD) if u in peta]
    for n in waqaf:
        # Yang ditulis setelah spasi tidak menempel pada huruf, jadi letak bawaannya sendiri juga harus pas:
        # setinggi harakat dan tepat di tengah spasinya
        geser = f['hmtx'][peta[0x20]][0] / 2 - SKALA * (gl[n].xMin + gl[n].xMax) / 2
        turun = DASAR - SKALA * gl[n].yMin
        pena = TTGlyphPen(None); glif[n].draw(TransformPen(pena, (SKALA, 0, 0, SKALA, geser, turun))); g = pena.glyph(); g.recalcBounds(gl); gl[n] = g
        f['hmtx'][n] = (f['hmtx'][n][0], g.xMin)
    letak = {n: ((gl[n].xMin + gl[n].xMax) / 2, gl[n].yMin - CELAH) for n in waqaf}
    madd, alif = peta[0x0653], peta[0x0670]
    look = f['GPOS'].table.LookupList.Lookup; saring = f['GDEF'].table.MarkGlyphSetsDef.Coverage
    dasar = atas = kecil = False
    for l in look:
        for s in l.SubTable:
            s = getattr(s, 'ExtSubTable', s)
            if l.LookupType == 4 and s.ClassCount == 1 and madd in s.MarkCoverage.glyphs:      # harakat atas di atas huruf
                for n in waqaf: tambah_tanda(s.MarkCoverage, s.MarkArray, urut, n, *letak[n])
                dasar = True
            if l.LookupType == 6 and l.LookupFlag & 16:
                bawah = s.Mark2Coverage.glyphs; set_ = saring[l.MarkFilteringSet].glyphs
                if peta[0x064E] in bawah and alif in s.Mark1Coverage.glyphs:                    # harakat atas di atas harakat atas
                    for n in waqaf: tambah_tanda(s.Mark1Coverage, s.Mark1Array, urut, n, *letak[n])
                    # Sukun bulat, sukun, tanwin iqlab, dan madd juga bisa memikul tanda waqaf
                    pikul = [peta[u] for u in (0x0652, 0x06DF, 0x065E, 0x0653) if u in peta] + [n for n in ('sukunround-ar', 'sukun-ar') if n in urut]
                    isi = dict(zip(bawah, s.Mark2Array.Mark2Record))
                    for n in dict.fromkeys(pikul):
                        if n in isi: continue
                        x = ot.Mark2Record(); x.Mark2Anchor = [anchor((gl[n].xMin + gl[n].xMax) / 2, gl[n].yMax + 20)]; isi[n] = x
                        if n not in set_: set_.append(n)
                    s.Mark2Coverage.glyphs = sorted(isi, key=lambda n: urut[n]); s.Mark2Array.Mark2Record = [isi[n] for n in s.Mark2Coverage.glyphs]; s.Mark2Array.Mark2Count = len(isi)
                    set_ += [n for n in waqaf if n not in set_]; atas = True
                elif alif in bawah and peta[0x064E] not in bawah:                                 # tanda di atas alif kecil
                    for n in waqaf: tambah_tanda(s.Mark1Coverage, s.Mark1Array, urut, n, *letak[n])
                    tambah_tanda(s.Mark1Coverage, s.Mark1Array, urut, madd, -42, 787)
                    set_ += [n for n in waqaf + [madd] if n not in set_]; kecil = True
                set_.sort(key=lambda n: urut[n])
    awal = [n for n in ('yeh-ar.init', 'yeh-ar.init.Wide', 'heh-ar.init') if n in urut]
    sambungan(f, awal, peta[0x064E], alif, madd, peta[0x0640], next(n for n in ('kashida-ar.3', 'kashida-ar.2') if n in urut))
    assert dasar and atas and kecil, 'susunan font tidak dikenali'
    f.save(hasil); print(hasil, len(waqaf), 'tanda waqaf')


if __name__ == '__main__':
    main(*sys.argv[1:3])
