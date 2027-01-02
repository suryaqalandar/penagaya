/*
 * Pembaca dan pengisi halaman e-Kinerja BKN untuk fitur SKP Penagaya.
 *
 * Halaman dikenali dari tulisannya, bukan dari alamat atau kelas CSS, supaya tetap jalan bila susunannya sedikit berubah.
 * Aturan tetap: hanya menekan tombol yang ada di IZIN, yang semuanya membuka halaman atau formulir. Hapus, Kirim, dan Ajukan tidak pernah ditekan.
 * OK ditekan pengguna sendiri, kecuali ia menyalakan OK Otomatis: lihat tekanOk, satu-satunya jalan untuk itu.
 */
window.__pgSkp = window.__pgSkp || (function () {
  var P = '\u0001', BLN = ['januari', 'februari', 'maret', 'april', 'mei', 'juni', 'juli', 'agustus', 'september', 'oktober', 'november', 'desember'];
  var IZIN = /^(skp|penilaian|pengisian bukti dukung( dan lihat hasil)?|kembali|tambah|edit|rencana aksi|tambah periode penilaian|tambah periode skp|deta?il skp|profil|tambah rhk|tambah indikator)$/i;
  var S = '[\\s\\u0001]', TGL = '(\\d{1,2})' + S + '+(' + BLN.join('|') + ')';
  var RENTANG = TGL + '(?:' + S + '+(\\d{4}))?' + S + '*(?:s' + S + '*/' + S + '*d|-|–)' + S + '*' + TGL + S + '+(\\d{4})';

  /*
   * Masih memuat: halamannya, datanya (paling lama ditunggu 15 detik), atau baru saja selesai sehingga isinya mungkin menyusul.
   * Berpindah halaman di tengahnya membuat e-Kinerja mengira sesinya habis lalu mengeluarkan pengguna. Hitungannya dari pantau.js;
   * bila perangkat tidak mendukungnya, cukup diberi jeda lebih lama sesudah halaman dibuka.
   */
  var lahir = Date.now();
  function memuat() {
    var n = Date.now(), j = window.__pgJaring, akhir = j ? j.reda : 0;
    try { performance.getEntriesByType('resource').forEach(function (r) { if (/fetch|xmlhttprequest/.test(r.initiatorType)) akhir = Math.max(akhir, performance.timeOrigin + r.responseEnd); }); } catch (e) {}
    return document.readyState !== 'complete' || (j ? j.jalan.some(function (s) { return n - s.t < 15000; }) : n - lahir < 3500) || n - lahir < 800 || n - akhir < 700;
  }

  function rapi(s) { return (s || '').replace(/\u0001/g, ' ').replace(/\s+/g, ' ').trim(); }
  function teks(e) { return rapi(sambung(e).isi); }
  function tampak(e) { return !!e && e.getClientRects().length > 0 && getComputedStyle(e).visibility !== 'hidden'; }
  function dua(n) { return (n < 10 ? '0' : '') + n; }
  function iso(h, b, t) { return t + '-' + dua(BLN.indexOf(b.toLowerCase()) + 1) + '-' + dua(+h); }

  /* Semua teks berurutan. Tiap simpul teks dipisah penanda, supaya "Triwulan 1" dan "1 Januari" tidak menyatu. */
  function sambung(akar, lewati) {
    var w = document.createTreeWalker(akar, NodeFilter.SHOW_TEXT, null), isi = '', simpul = [], n;
    while ((n = w.nextNode())) {
      var p = n.parentElement; if (!p || /^(SCRIPT|STYLE|NOSCRIPT|TEMPLATE)$/.test(p.tagName)) continue;
      if (!n.nodeValue.trim()) continue;
      if (lewati && lewati(p)) continue;
      simpul.push({ n: n, a: isi.length }); isi += n.nodeValue + P;
    }
    return { isi: isi, simpul: simpul };
  }
  function semuaTombol(akar) {
    return Array.prototype.filter.call((akar || document).querySelectorAll('a,button,input[type=button],input[type=submit],[role=button],.btn'), function (e) {
      return !e.querySelector('a,button,[role=button]');
    });
  }
  function nama(e) { return e.tagName === 'INPUT' ? rapi(e.value) : teks(e); }
  function rentang(isi) {
    var re = new RegExp(RENTANG, 'gi'), m, h = [];
    while ((m = re.exec(isi))) h.push({ a: iso(m[1], m[2], m[3] || m[6]), z: iso(m[4], m[5], m[6]), di: m.index, akhir: re.lastIndex, garis: !/s[\s\u0001]*\/[\s\u0001]*d/i.test(m[0]) });
    return h;
  }
  /* Halaman dibagi per rentang tanggal; tiap tombol milik rentang terakhir sebelum tombol itu. */
  function bagian(tanpaTombol) {
    var t = sambung(document.body, function (p) { return !p.getClientRects().length; }), r = rentang(t.isi);
    r.forEach(function (x, i) { x.isi = t.isi.slice(x.akhir, i + 1 < r.length ? r[i + 1].di : t.isi.length); x.tombol = []; });
    if (r.length && !tanpaTombol) semuaTombol().forEach(function (b) {
      var d = -1;
      for (var i = 0; i < t.simpul.length; i++) if (b.contains(t.simpul[i].n)) { d = t.simpul[i].a; break; }
      if (d < 0) return;
      for (var j = r.length - 1; j >= 0; j--) if (r[j].di <= d) { r[j].tombol.push(b); break; }
    });
    return r;
  }
  function punya(x, re) { return x.tombol.filter(function (b) { return re.test(nama(b)); })[0]; }

  var BUKTI = /^pengisian bukti dukung/i, NILAI = /^(sangat baik|baik|butuh perbaikan|kurang|sangat kurang)$/i;

  /* Butir rencana aksi: tulisannya sampai "Target : n". Satu RHK bisa punya beberapa. */
  function butirAksi(isi) {
    var h = [], re = /([\s\S]*?)Target[\s\u0001]*:[\s\u0001]*([^\u0001]+)/gi, m;
    while ((m = re.exec(isi))) { var t = rapi(m[1]).replace(/^[-•]\s*/, ''); if (t) h.push({ aksi: t, target: rapi(m[2]) }); }
    return h;
  }
  function kunci(s) { return (s || '').toLowerCase().replace(/[^\p{L}\p{N}]/gu, ''); }

  /* Tabel dengan sel gabungan diluruskan menjadi baris dan kolom penuh. Tabel halaman Rencana Aksi tidak punya kolom bukti. */
  function tabelBukti(untukAksi) {
    var ada = null;
    Array.prototype.forEach.call(document.querySelectorAll('table'), function (t) {
      if (ada) return;
      var kisi = [], sisa = [];
      Array.prototype.forEach.call(t.rows, function (tr, i) {
        var brs = kisi[i] = kisi[i] || [], k = 0;
        Array.prototype.forEach.call(tr.cells, function (c) {
          while (brs[k]) k++;
          var rs = c.rowSpan || (t.rows.length - i), cs = c.colSpan || 1;
          for (var y = 0; y < rs && i + y < t.rows.length; y++) for (var x = 0; x < cs; x++) (kisi[i + y] = kisi[i + y] || [])[k + x] = c;
          k += cs;
        });
      });
      for (var i = 0; i < Math.min(4, kisi.length); i++) {
        var kol = {};
        for (var x = 0; x < kisi[i].length; x++) {
          var s = kisi[i][x] ? teks(kisi[i][x]).toLowerCase() : '';
          if (/^no\b/.test(s)) kol.no = x; else if (/pimpinan|diintervensi/.test(s)) kol.pimpinan = x;
          else if (/^rencana hasil kerja/.test(s)) kol.rhk = x; else if (/^rencana aksi/.test(s)) kol.aksi = x;
          else if (/^aspek/.test(s)) kol.aspek = x; else if (/^(indikator|ukuran keberhasilan)/.test(s)) kol.indikator = x;
          else if (/^target/.test(s)) kol.target = x; else if (/^bukti dukung/.test(s)) kol.bukti = x;
          else if (/^realisasi/.test(s)) kol.realisasi = x; else if (/^(feedback|umpan balik|catatan)/.test(s)) kol.feedback = x;
        }
        if (untukAksi === 'detil') { if (kol.rhk != null && (kol.aspek != null && kol.target != null || kol.pimpinan != null && kol.indikator != null) && kol.bukti == null && kol.realisasi == null && kol.aksi == null) { ada = { kol: kol, kisi: kisi, mulai: i + 1, tabel: t }; break; } }
        else if (untukAksi ? kol.rhk != null && kol.aksi != null && kol.bukti == null && kol.realisasi == null && kol.aspek == null : kol.bukti != null && kol.realisasi != null && kol.rhk != null) { ada = { kol: kol, kisi: kisi, mulai: i + 1, tabel: t }; break; }
      }
    });
    return ada;
  }
  /* Teks sel yang tampak, tanpa tulisan tombolnya (formulir tersembunyi bisa berada di dalam sel). */
  function isiSel(c) {
    if (!c) return '';
    var b = semuaTombol(c).filter(function (b) { return /^(tambah|edit|hapus|info|ubah)$/i.test(nama(b)); });
    return sambung(c, function (p) { return !p.getClientRects().length || b.some(function (x) { return x.contains(p); }); }).isi;
  }
  /* Ada tombol pengisian yang tampak di sel ini. */
  function bisaDiisi(c) { return !!c && semuaTombol(c).some(function (b) { return tampak(b) && /^(tambah|edit|ubah)$/i.test(nama(b)); }); }
  function bacaRhk() {
    var t = tabelBukti(); if (!t) return null;
    var k = t.kol, hasil = [], kini = null, bag = '';
    for (var i = t.mulai; i < t.kisi.length; i++) {
      var b = t.kisi[i]; if (!b || !b[k.rhk]) continue;
      if (b[k.bukti] === b[k.rhk] || (k.aspek != null && b[k.aspek] === b[k.rhk]) || (k.indikator != null && b[k.indikator] === b[k.rhk])) { bag = teks(b[k.rhk]); continue; }
      var sel = b[k.rhk], isi = rapi(isiSel(sel)); if (!isi) continue;
      var no = k.no != null && b[k.no] ? teks(b[k.no]) : '';
      if (!kini || (kini._sel !== sel && (kini.rhk !== isi || kini.no !== no))) {
        var aksi = k.aksi != null ? isiSel(b[k.aksi]) : '', tg = [], re = /Target[\s\u0001]*:[\s\u0001]*([^\u0001]+)/gi, m;
        while ((m = re.exec(aksi))) tg.push(rapi(m[1]));
        kini = { _sel: sel, no: no, bagian: bag, rhk: isi, aksi: rapi(aksi.replace(/Target[\s\u0001]*:[\s\u0001]*[^\u0001]+/gi, ' ')).replace(/^- */, ''), adaAksi: k.aksi != null, target: tg, rencana: butirAksi(aksi), aspek: [] };
        hasil.push(kini);
      }
      var bk = [], cb = b[k.bukti];
      Array.prototype.forEach.call(cb.querySelectorAll('a'), function (a) {
        var s = teks(a); if (!s || !tampak(a) || /^(tambah|edit|hapus|ubah|info)$/i.test(s)) return;
        var h = a.getAttribute('href') || ''; bk.push({ nama: s, url: /^https?:/i.test(h) ? h : '' });
      });
      if (!bk.length) Array.prototype.forEach.call(cb.querySelectorAll('li'), function (l) { var s = rapi(isiSel(l)); if (s) bk.push({ nama: s, url: '' }); });
      var r = rapi(isiSel(b[k.realisasi])).replace(/^-$/, ''), p = r.match(/^(.*?)\s*\bberdasarkan\b\s*(.*)$/i);
      // Pendekatan kualitatif tidak punya aspek: indikator kedua dan seterusnya diberi nomor supaya tidak tertukar
      kini.aspek.push({ aspek: (k.aspek != null ? teks(b[k.aspek]).replace(/^-$/, '') : '') || (kini.aspek.length ? 'Indikator ' + (kini.aspek.length + 1) : ''), target: (k.target != null ? teks(b[k.target]) : '') || (k.indikator != null && (k.aspek == null || !teks(b[k.aspek])) ? teks(b[k.indikator]) : ''), bukti: bk, realisasi: p ? p[1] : r, sumber: p ? p[2] : '', catatan: k.feedback != null && b[k.feedback] ? rapi(isiSel(b[k.feedback])).replace(/^-$/, '') : '', tombol: (bk.length > 0 || bisaDiisi(cb)) && (!!r || bisaDiisi(b[k.realisasi])), _baris: b });
    }
    hasil.forEach(function (r) { if (r.aspek.length > 1 && !r.aspek[0].aspek) r.aspek[0].aspek = 'Indikator 1'; });
    return { rhk: hasil, kol: k };
  }

  /* Halaman Rencana Aksi: satu baris per RHK. Tulisan RHK berhenti sebelum rincian indikatornya. */
  function bacaAksi() {
    var t = tabelBukti(true); if (!t) return null;
    var k = t.kol, h = [];
    for (var i = t.mulai; i < t.kisi.length; i++) {
      var b = t.kisi[i]; if (!b || !b[k.rhk] || b[k.aksi] === b[k.rhk]) continue;
      var s = tanpaJenis(isiSel(b[k.rhk]).split(/Indikator[\s\u0001]*:/i)[0]); if (!s || h.some(function (x) { return x._sel === b[k.aksi]; })) continue;
      h.push({ no: k.no != null && b[k.no] ? teks(b[k.no]) : '', rhk: s, rencana: butirAksi(isiSel(b[k.aksi])), _sel: b[k.aksi] });
    }
    return h;
  }
  /* Halaman Detil SKP: semua RHK setahun dengan nomor aslinya. Hanya dibaca; tombol di sini tidak pernah ditekan. */
  function bacaDetil() {
    var t = tabelBukti('detil'); if (!t) return null;
    var k = t.kol, h = [], kini = null, bag = '';
    for (var i = t.mulai; i < t.kisi.length; i++) {
      var b = t.kisi[i]; if (!b || !b[k.rhk]) continue;
      if (b[k.aspek] === b[k.rhk] || b[k.target] === b[k.rhk] || b[k.indikator] === b[k.rhk]) { bag = teks(b[k.rhk]) || bag; continue; }
      var sel = b[k.rhk], isi = tanpaJenis(isiSel(sel)), no = k.no != null && b[k.no] ? teks(b[k.no]) : ''; if (!isi) continue;
      if (!kini || (kini._sel !== sel && (kini.rhk !== isi || kini.no !== no))) { kini = { _sel: sel, _baris: [], no: no, bagian: bag, rhk: isi, aspek: [], atasan: k.pimpinan != null ? rapi(isiSel(b[k.pimpinan]).split(/Indikator[\s\u0001]*:/i)[1] || '') : '' }; h.push(kini); }
      kini._baris.push(b);
      if (k.aspek != null) { if (b[k.aspek] !== b[k.target] && teks(b[k.aspek])) kini.aspek.push({ aspek: teks(b[k.aspek]), target: rapi(isiSel(b[k.target])) }); }
      // Pendekatan kualitatif: tanpa aspek, targetnya uraian. Penamaannya sama dengan di halaman bukti
      else { var u = rapi(isiSel(b[k.indikator])); if (u && !/^tambah indikator$/i.test(u)) kini.aspek.push({ aspek: kini.aspek.length ? 'Indikator ' + (kini.aspek.length + 1) : '', target: u }); }
    }
    h.forEach(function (r) { if (r.aspek.length > 1 && !r.aspek[0].aspek) r.aspek[0].aspek = 'Indikator 1'; });
    return h;
  }
  /* Masa SKP yang tertulis di Detil SKP: "1 JANUARI SD 31 DESEMBER TAHUN 2027". */
  function masaDetil() {
    var m = new RegExp('Periode' + S + '+Penilaian' + S + '*:?' + S + '*' + TGL + '(?:' + S + '+(?:tahun' + S + '+)?(\\d{4}))?' + S + '*(?:s' + S + '*/?' + S + '*d|-|–)' + S + '*' + TGL + S + '+(?:tahun' + S + '+)?(\\d{4})', 'i').exec(sambung(document.body, function (p) { return !p.getClientRects().length; }).isi);
    return m ? { a: iso(m[1], m[2], m[3] || m[6]), z: iso(m[4], m[5], m[6]) } : null;
  }
  var LAMPIRAN = /^(dukungan sumber daya|skema pertanggungjawaban|konsekuensi)$/i;
  /* Lampiran di Detil SKP: satu baris judul bertombol Edit untuk tiap bagian, lalu butir-butirnya. Null bila bagiannya belum tampil. */
  function bacaLampiran() {
    var h = [];
    Array.prototype.forEach.call(document.querySelectorAll('table'), function (t) {
      if (h.length) return; var kini = null;
      Array.prototype.forEach.call(t.rows, function (tr) {
        var s = rapi(isiSel(tr)).replace(/\s*:$/, '');
        if (LAMPIRAN.test(s)) { kini = { bagian: s, isi: [], _sel: tr }; h.push(kini); return; }
        // Butirnya: nomor di sel pertama, isinya di sel terakhir
        if (kini && tr.cells.length) { var x = rapi(isiSel(tr.cells[tr.cells.length - 1])); if (x && !/^\d+$/.test(x)) kini.isi.push(x); }
      });
    });
    return h.length ? h : null;
  }
  function bagianLampiran(n) { return (bacaLampiran() || []).filter(function (x) { return kunci(x.bagian) === kunci(n); })[0]; }
  /* Baris-baris satu RHK di Detil SKP. ke: urutan di antara RHK yang bunyinya sama persis. */
  function rhkDetil(rhk, ke) { return (bacaDetil() || []).filter(function (x) { return kunci(x.rhk) === kunci(rhk); })[ke || 0]; }

  /* Lencana jenis RHK (Individu, Tim Kerja, Bersama) ditulis di elemennya sendiri. Kata yang sama di ujung kalimat RHK tidak dibuang. */
  function tanpaJenis(s) { return rapi(s.replace(/\u0001\s*(individu|tim kerja|bersama)[\s\u0001]*$/i, '')); }
  function dasar(s) { return kunci(rapi(s).replace(/\s+(individu|tim kerja|bersama)$/i, '')); }
  /* ke: urutan di antara RHK yang bunyinya sama persis. */
  function selAksi(rhk, ke) {
    var l = bacaAksi() || [], x = l.filter(function (x) { return kunci(x.rhk) === kunci(rhk); }); if (!x.length) x = l.filter(function (x) { return dasar(x.rhk) === dasar(rhk); });
    return (x[ke || 0] || {})._sel;
  }

  /* Formulir yang sedang terbuka, dikenali dari judulnya. */
  function formulir() {
    var h = null;
    Array.prototype.forEach.call(document.querySelectorAll('h1,h2,h3,h4,h5,h6,div,span,p,strong'), function (e) {
      if (h || e.children.length > 1) return;
      // Saring murah dulu: menyusun teks lengkap tiap elemen terlalu berat untuk dibaca berulang
      var c = e.textContent; if (c.length > 400 || !/^\s*(tambah|edit|ubah)/i.test(c)) return;
      var s = teks(e), m = s.match(/^(Tambah|Edit|Ubah) (Bukti Dukung|Realisasi|Rencana Aksi|Periode Penilaian|SKP|RHK|Indikator|Lampiran)$/i);
      if (!m || !tampak(e) || e.closest('button,a')) return;
      for (var p = e.parentElement; p && p !== document.body; p = p.parentElement) {
        if (/^skp$/i.test(m[2])) {
          var tg = Array.prototype.filter.call(p.querySelectorAll('input'), function (x) { return tampak(x) && /^(date|text|)$/i.test(x.getAttribute('type') || ''); }), pd = Array.prototype.filter.call(p.querySelectorAll('select'), function (x) { return Array.prototype.some.call(x.options, function (o) { return /^(kuantitatif|kualitatif)\b/i.test(rapi(o.textContent)); }); })[0];
          if (tg.length >= 2 && /pendekatan/i.test(p.textContent) && /^tambah/i.test(m[1])) { h = { judul: s, jenis: 'skp', kolom: [tg[0], tg[1], pd || null], kotak: p }; return; }
          continue;
        }
        // Judul yang sama juga ditulis di kotak Petunjuk: formulirnya tidak pernah memuat tabel
        if (/^(rhk|indikator|lampiran)$/i.test(m[2])) {
          if (p.querySelector('table')) return;
          if (!Array.prototype.some.call(p.querySelectorAll('textarea'), tampak) || !semuaTombol(p).some(function (b) { return tampak(b) && /^(ok|simpan)$/i.test(nama(b)); })) continue;
          h = { judul: s, jenis: m[2].toLowerCase(), ubah: !/^tambah/i.test(m[1]), kolom: [], kotak: p }; return;
        }
        if (/periode/i.test(m[2])) {
          var pl = Array.prototype.filter.call(p.querySelectorAll('select'), function (x) { return x.options.length > 0; });
          if (pl.length) { h = { judul: s, jenis: 'periode', kolom: pl, kotak: p }; return; }
          continue;
        }
        var kolom = Array.prototype.filter.call(p.querySelectorAll('input,textarea'), function (i) { return tampak(i) && (i.tagName === 'TEXTAREA' || /^(text|url|search|number|)$/i.test(i.getAttribute('type') || '')); });
        if (kolom.length) { h = { judul: s, jenis: /realisasi/i.test(m[2]) ? 'realisasi' : /aksi/i.test(m[2]) ? 'aksi' : 'bukti', kolom: kolom, kotak: p }; return; }
      }
    });
    return h;
  }
  /* Label kolom: tulisan terakhir sebelum kolom itu yang memuat kata kunci. */
  function label(i, kotak) {
    var l = i.id && document.querySelector('label[for="' + i.id.replace(/["\\]/g, '\\$&') + '"]');
    if (l) return teks(l);
    var h = '';
    sambung(kotak).simpul.forEach(function (s) {
      if ((s.n.compareDocumentPosition(i) & 4) && /nama|link|tautan|realisasi|sumber|rencana aksi|target/i.test(s.n.nodeValue) && !/^(tambah|edit|ubah) /i.test(s.n.nodeValue.trim())) h = s.n.nodeValue.trim();
    });
    return h || i.getAttribute('placeholder') || i.name || '';
  }
  function pilihKolom(f) {
    var o = {};
    f.kolom.forEach(function (i) {
      var s = label(i, f.kotak);
      if (f.jenis === 'bukti') { if (/link|tautan|url/i.test(s)) o.url = o.url || i; else if (/nama/i.test(s)) o.nama = o.nama || i; }
      else if (f.jenis === 'aksi') { if (/target/i.test(s)) o.target = o.target || i; else if (/rencana|aksi/i.test(s)) o.aksi = o.aksi || i; }
      else { if (/sumber/i.test(s)) o.sumber = o.sumber || i; else if (/realisasi/i.test(s)) o.realisasi = o.realisasi || i; }
    });
    return o;
  }
  /* Kolom formulir Tambah RHK, Tambah Indikator, dan Edit Lampiran. */
  function kolomSusun(f) {
    var a = function (q) { return Array.prototype.filter.call(f.kotak.querySelectorAll(q), tampak); }, o = { uraian: a('textarea').length === 1 ? a('textarea')[0] : null }, pl = a('select');
    var punya = function (x, re) { return Array.prototype.some.call(x.options, function (y) { return re.test(rapi(y.textContent)); }); };
    o.pilih = pl.filter(function (x) { return punya(x, f.jenis === 'rhk' ? /^utama$/i : /^kuantitas$/i); })[0] || null;
    if (f.jenis === 'indikator') o.target = a('input').filter(function (i) { return /^(text|number|)$/i.test(i.getAttribute('type') || '') && !i.getAttribute('role') && /target/i.test(label(i, f.kotak)); })[0] || null;
    if (f.jenis === 'rhk') {
      // Kotak RHK atasan: bagian formulir yang judulnya menyebut atasan, tanpa kolom lainnya
      var c = a('input').concat(pl.filter(function (x) { return x !== o.pilih; })).filter(function (x) { return !/^(checkbox|radio|hidden|button|submit)$/i.test(x.type || ''); });
      c.forEach(function (x) {
        if (o.atasan) return; var k = x;
        while (k.parentElement && k.parentElement !== f.kotak && !k.parentElement.querySelector('textarea') && !(o.pilih && k.parentElement.contains(o.pilih))) k = k.parentElement;
        if (/atasan|pimpinan/i.test(k.textContent) || /atasan|pimpinan/i.test(label(x, f.kotak))) { o.atasan = x; o.kotakAtasan = k; }
      });
    }
    return o;
  }
  function daftarOpsi(k) { return Array.prototype.filter.call(k.querySelectorAll('[role=option]'), tampak); }
  /* RHK atasan yang sedang terpilih di formulir; kosong bila belum dipilih. */
  function atasanTerpilih(o) {
    if (!o.atasan) return ''; if (o.atasan.tagName === 'SELECT') { var x = o.atasan.options[o.atasan.selectedIndex]; return x && x.value ? rapi(x.textContent) : ''; }
    var s = rapi(sambung(o.kotakAtasan, function (p) { return !p.getClientRects().length || !!p.closest('[role=listbox],button'); }).isi);
    s = s.replace(/^rencana hasil kerja (atasan|pimpinan)( yang diintervensi)?\s*\*?\s*/i, '').replace(/\S+ is a required field|\S+ (wajib|harus) di(isi|pilih)/gi, '').trim();
    return /^(pilih|select|cari|search)\b.{0,40}$/i.test(s) ? '' : s;
  }
  /* Satu-satunya jalan memilih di daftar RHK atasan: hanya butir di dalam formulirnya, tidak pernah tombol. */
  function pilihOpsi(e) { if (e.getAttribute('role') !== 'option' || e.closest('button,a')) return; ['mousedown', 'mouseup'].forEach(function (n) { e.dispatchEvent(new MouseEvent(n, { bubbles: true, cancelable: true })); }); e.click(); }
  function pilihDi(sl, re) {
    var op = Array.prototype.filter.call(sl.options, function (o) { return !o.disabled && re.test(rapi(o.textContent)); })[0]; if (!op) return false;
    sl.value = op.value; op.selected = true; ['input', 'change'].forEach(function (n) { sl.dispatchEvent(new Event(n, { bubbles: true })); });
    return sl.options[sl.selectedIndex] === op;
  }
  function pas(s) { return new RegExp('^' + s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&') + '$', 'i'); }
  function tulis(i, v) {
    var pr = i.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
    i.focus(); Object.getOwnPropertyDescriptor(pr, 'value').set.call(i, v);
    ['input', 'keyup', 'change', 'blur'].forEach(function (n) { i.dispatchEvent(new Event(n, { bubbles: true })); });
    return i.value === v;
  }
  /* Tombol OK milik formulir ini saja. Null bila meragukan: ada lebih dari satu, atau sudah di luar formulir (memuat tabel). */
  function okFormulir(kotak) {
    for (var p = kotak; p && p !== document.body; p = p.parentElement) {
      if (p.querySelector('table')) return null;
      var o = semuaTombol(p).filter(function (b) { return tampak(b) && /^(ok|simpan)$/i.test(nama(b)); });
      if (o.length) return o.length === 1 && !o[0].disabled && o[0].getAttribute('aria-disabled') !== 'true' ? o[0] : null;
    }
    return null;
  }
  /* Beri bingkai pada tombol OK milik formulir, supaya jelas mana yang harus ditekan pengguna. Tidak pernah ditekan dari sini. */
  function tandaiOk(kotak) {
    for (var p = kotak; p && p !== document.body; p = p.parentElement) {
      var o = semuaTombol(p).filter(function (b) { return tampak(b) && /^(ok|simpan)$/i.test(nama(b)); })[0];
      if (o) { o.style.outline = '4px solid #F2A33A'; o.style.outlineOffset = '3px'; o.scrollIntoView({ block: 'nearest' }); return; }
    }
  }
  function klik(b) {
    if (!b) return 'tidak ada';
    if (!IZIN.test(nama(b))) return 'dilarang';
    b.scrollIntoView({ block: 'center' }); b.click(); return 'ok';
  }
  /* Selnya ada, tetapi e-Kinerja tidak memberi tombolnya (atau menyembunyikannya di layar ini). Yang tersembunyi tidak ditekan. */
  function klikDi(c, re) {
    var b = semuaTombol(c).filter(function (b) { return re.test(nama(b)); }), t = b.filter(tampak)[0];
    return t ? klik(t) : b.length ? 'tombol tersembunyi' : 'tanpa tombol';
  }
  function menuSkp() {
    return semuaTombol().filter(function (b) { return /^skp$/i.test(nama(b)); })[0];
  }
  function cariAspek(no, rhk, aspek) {
    var d = bacaRhk(); if (!d) return null;
    var r = d.rhk.filter(function (x) { return x.rhk === rhk && x.no === no; })[0]; if (!r) return null;
    var a = r.aspek.filter(function (x) { return x.aspek === aspek; })[0];
    return a && { bukti: a._baris[d.kol.bukti], realisasi: a._baris[d.kol.realisasi], isi: a };
  }
  function sorotSel(c) {
      Array.prototype.forEach.call(document.querySelectorAll('[data-pg-sorot]'), function (e) { e.removeAttribute('data-pg-sorot'); });
      if (!document.getElementById('__pgGaya')) { var g = document.createElement('style'); g.id = '__pgGaya'; g.textContent = '[data-pg-sorot]{outline:3px solid #1E6FB8!important;outline-offset:-3px;background:#EAF4FC!important}'; document.head.appendChild(g); }
      c.setAttribute('data-pg-sorot', ''); c.scrollIntoView({ block: 'center', inline: 'center' });
  }
  /* Judul pengumuman ditaruh di barisnya sendiri, bila di halamannya memang terpisah dari isinya. */
  function pisahJudul(e, s) {
    var w = document.createTreeWalker(e, NodeFilter.SHOW_TEXT), n, j = '';
    while (!j && (n = w.nextNode())) j = rapi(n.nodeValue);
    var sisa = s.slice(j.length).trim();
    return j.length > 20 && j.length < 120 && s.indexOf(j) === 0 && sisa.length > 20 && /^[A-Z]/.test(sisa) && !/[,;]$/.test(j) ? j + '\n' + sisa : s;
  }
  function pengumuman() {
    var h = '';
    Array.prototype.forEach.call(document.querySelectorAll('aside,div,p,section'), function (e) {
      if (h || !/^\s*pemberitahuan/i.test(e.textContent)) return; var s = teks(e); if (!/^pemberitahuan/i.test(s) || s.length >= 700 || s.length <= 30 || !tampak(e)) return;
      // Tiap paragraf di barisnya sendiri, asalkan semua tulisannya memang ada di paragraf itu
      var p = Array.prototype.filter.call(e.querySelectorAll('p'), function (x) { return teks(x); });
      h = p.length > 1 && rapi(p.map(teks).join(' ')) === s ? [pisahJudul(p[0], teks(p[0]))].concat(p.slice(1).map(teks)).join('\n') : pisahJudul(e, s);
    });
    return h;
  }

  return {
    baca: function () {
      var h = { jenis: 'LUAR', sibuk: memuat(), skp: [], periode: [], rhk: null, rentang: [], form: null, pengumuman: '', induk: [] };
      if (Array.prototype.some.call(document.querySelectorAll('input[type=password]'), tampak)) { h.jenis = 'MASUK'; return h; }
      /* Halaman pendek yang isinya memang menyatakan sesi habis; pengumuman panjang tidak dihitung. */
      var bd = document.body ? rapi(document.body.innerText || '') : '';
      /* Halaman depan untuk yang belum masuk. Sebentar lagi e-Kinerja sendiri yang melemparnya ke ASN Digital. */
      if (bd.length < 600 && /login melalui asn digital/i.test(bd)) { h.jenis = 'KELUAR'; return h; }
      if (bd.length < 600 && /(sesi|session)[^.]{0,40}(habis|berakhir|kedaluwarsa|kadaluarsa|expired)|page expired|unauthenticated/i.test(bd)) { h.jenis = 'SESI'; return h; }
      var t = semuaTombol().map(nama), ada = function (re) { return t.some(function (s) { return re.test(s); }); };
      var d = bacaRhk(), ak = d ? null : bacaAksi(), dt = d || ak ? null : bacaDetil();
      if (d) h.jenis = 'BUKTI'; else if (ak) h.jenis = 'AKSI';
      else if (dt) h.jenis = 'DETIL';
      else if (ada(/^tambah periode penilaian$/i) || ada(BUKTI)) h.jenis = 'PENILAIAN';
      else if (ada(/^deta?il skp$/i) || (menuSkp() && ada(/^tambah periode skp$/i))) h.jenis = 'DAFTAR';
      else if (menuSkp()) h.jenis = 'LAIN';
      if (h.jenis === 'LUAR') return h;
      h.pengumuman = pengumuman();
      var r = bagian(!!d || !!ak), f = formulir();
      if (h.jenis === 'DAFTAR') r.forEach(function (x) {
        var nl = !!punya(x, /^penilaian$/i); if (!nl && !punya(x, /^deta?il skp$/i)) return;
        // "Status Pegawai" bukan status SKP-nya. Status yang kosong ditulis "-", supaya tidak dikira sudah disetujui
        var m = rapi(x.isi).match(/\bStatus\s+(?!Pegawai\b)(?:(?!Keterangan\b)(.+?)\s+)?Keterangan/i), st = m ? m[1] || '-' : '', pd = rapi(x.isi).match(/\b(Kuantitatif|Kualitatif)\b/i);
        // SKP yang masih disusun ikut dicatat, walau belum bisa dinilai
        h.induk.push({ a: x.a, z: x.z, status: st, pendekatan: pd ? pd[1] : '', nilai: nl });
        if (nl) h.skp.push({ a: x.a, z: x.z, status: st });
      });
      if (h.jenis === 'PENILAIAN') r.forEach(function (x) {
        if (!punya(x, BUKTI)) { if (x.garis && !h.skp.length) h.skp.push({ a: x.a, z: x.z, status: '' }); return; }
        var m = new RegExp('Batas' + S + '*:?' + S + '*' + TGL + S + '+(\\d{4})', 'i').exec(x.isi), n = '';
        x.isi.split(P).forEach(function (s) { if (!n && NILAI.test(s.trim())) n = s.trim(); });
        h.periode.push({ a: x.a, z: x.z, batas: m ? iso(m[1], m[2], m[3]) : '', nilai: n });
      });
      if (d) {
        h.rhk = d.rhk.map(function (x) { return { no: x.no, bagian: x.bagian, rhk: x.rhk, aksi: x.aksi, adaAksi: x.adaAksi, target: x.target, rencana: x.rencana, aspek: x.aspek.map(function (a) { return { aspek: a.aspek, target: a.target, bukti: a.bukti, realisasi: a.realisasi, sumber: a.sumber, catatan: a.catatan, tombol: a.tombol }; }) }; });
        h.rentang = r.map(function (x) { return { a: x.a, z: x.z }; });
      }
      if (ak) { h.aksi = ak.map(function (x) { return { no: x.no, rhk: x.rhk, rencana: x.rencana }; }); h.rentang = r.map(function (x) { return { a: x.a, z: x.z }; }); }
      if (dt) {
        h.susunan = dt.map(function (x) { return { no: x.no, bagian: x.bagian, rhk: x.rhk, aspek: x.aspek }; }); h.atasan = dt.map(function (x) { return x.atasan; }); h.masa = masaDetil();
        var lp = bacaLampiran(); if (lp) h.lampiran = lp.map(function (x) { return { bagian: x.bagian, isi: x.isi }; });
      }
      if (f) { h.form = { judul: f.judul, jenis: f.jenis }; if (f.jenis === 'rhk') { var ka = kolomSusun(f); h.form.atasan = atasanTerpilih(ka); h.form.adaAtasan = !!ka.atasan; if (h.form.atasan && ka.kotakAtasan.style.outline) ka.kotakAtasan.style.outline = ''; } }
      return h;
    },
    menu: function () { return klik(menuSkp()); },
    kembali: function () { return klik(semuaTombol().filter(function (b) { return /^kembali$/i.test(nama(b)) && tampak(b); })[0]); },
    bukaSkp: function (a, z) { var x = bagian().filter(function (x) { return x.a === a && x.z === z && punya(x, /^penilaian$/i); })[0]; return x ? klik(punya(x, /^penilaian$/i)) : 'tidak ada'; },
    bukaPeriode: function (a, z) { var x = bagian().filter(function (x) { return x.a === a && x.z === z && punya(x, BUKTI); })[0]; return x ? klik(punya(x, BUKTI)) : 'tidak ada'; },
    bukaAksi: function (a, z) { var x = bagian().filter(function (x) { return x.a === a && x.z === z && punya(x, BUKTI); })[0]; return x ? klik(punya(x, /^rencana aksi$/i)) : 'tidak ada'; },
    /* Hanya membuka formulirnya; memilih lalu menyimpan tetap terlihat dan disetujui pengguna. */
    formPeriode: function () { if (formulir()) return 'formulir lain terbuka'; return klik(semuaTombol().filter(function (b) { return tampak(b) && /^tambah periode penilaian$/i.test(nama(b)); })[0]); },
    /* SKP tahun baru: hanya membuka formulirnya. */
    formSkp: function () { if (formulir()) return 'formulir lain terbuka'; return klik(semuaTombol().filter(function (b) { return tampak(b) && /^tambah periode skp$/i.test(nama(b)); })[0]); },
    sorotTambahSkp: function () { var b = semuaTombol().filter(function (b) { return /^tambah periode skp$/i.test(nama(b)); })[0]; if (!b) return 'tidak ada'; b.style.outline = '4px solid #1E6FB8'; b.style.outlineOffset = '4px'; b.scrollIntoView({ block: 'center' }); return 'ok'; },
    bukaDetil: function (a, z) { var x = bagian().filter(function (x) { return x.a === a && x.z === z && punya(x, /^deta?il skp$/i); })[0]; return x ? klik(punya(x, /^deta?il skp$/i)) : 'tidak ada'; },
    bukaProfil: function () { return klik(semuaTombol().filter(function (b) { return /^profil$/i.test(nama(b)); })[0]); },
    formAksi: function (rhk, ke) {
      if (formulir()) return 'formulir lain terbuka'; var c = selAksi(rhk, ke); if (!c) return 'tidak ada';
      return klikDi(c, /^tambah$/i);
    },
    sorotAksi: function (rhk, ke) { var c = selAksi(rhk, ke); if (!c) return 'tidak ada'; sorotSel(c); return 'ok'; },
    /* Detil SKP yang masih Draf: hanya membuka formulirnya. */
    formRhk: function () { if (formulir()) return 'formulir lain terbuka'; return klikDi(document.body, /^tambah rhk$/i); },
    formIndikator: function (rhk, ke) {
      if (formulir()) return 'formulir lain terbuka'; var x = rhkDetil(rhk, ke); if (!x) return 'tidak ada';
      var b = []; x._baris.forEach(function (r) { r.forEach(function (c) { if (c && c !== x._sel) semuaTombol(c).forEach(function (e) { if (/^tambah indikator$/i.test(nama(e)) && b.indexOf(e) < 0) b.push(e); }); }); });
      var t = b.filter(tampak)[0]; return t ? klik(t) : b.length ? 'tombol tersembunyi' : 'tanpa tombol';
    },
    formLampiran: function (n) { if (formulir()) return 'formulir lain terbuka'; var x = bagianLampiran(n); return x ? klikDi(x._sel, /^edit$/i) : 'tidak ada'; },
    sorotRhkBaru: function () { var b = semuaTombol().filter(function (b) { return tampak(b) && /^tambah rhk$/i.test(nama(b)); })[0]; if (!b) return 'tidak ada'; b.style.outline = '4px solid #1E6FB8'; b.style.outlineOffset = '3px'; b.scrollIntoView({ block: 'center' }); return 'ok'; },
    sorotDetil: function (rhk, ke) { var x = rhkDetil(rhk, ke); if (!x) return 'tidak ada'; sorotSel(x._sel); return 'ok'; },
    sorotLampiran: function (n) { var x = bagianLampiran(n); if (!x) return 'tidak ada'; sorotSel(x._sel); return 'ok'; },
    /* Pilih RHK atasan yang sama dengan RHK sebelumnya. Daftarnya perlu waktu untuk terbuka, jadi dipanggil berulang sampai "ok". */
    pilihAtasan: function (v) {
      var f = formulir(); if (!f || f.jenis !== 'rhk') return 'belum terbuka';
      var o = kolomSusun(f), cocok = function (s) { return kunci(s) === kunci(v) || kunci(s).slice(-kunci(v).length) === kunci(v); }; if (!o.atasan) return 'tidak ada';
      var kini = atasanTerpilih(o); if (kini) return cocok(kini) ? 'ok' : 'sudah dipilih';
      if (o.atasan.tagName === 'SELECT') { var y = Array.prototype.filter.call(o.atasan.options, function (x) { return cocok(x.textContent); }); return y.length === 1 && pilihDi(o.atasan, pas(rapi(y[0].textContent))) ? 'ok' : 'tidak ada'; }
      var l = daftarOpsi(o.kotakAtasan);
      if (!l.length) { o.atasan.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, cancelable: true })); o.atasan.focus(); return 'tunggu'; }
      var c = l.filter(function (x) { return cocok(teks(x)); });
      if (c.length === 1) { pilihOpsi(c[0]); o.atasan.blur(); return 'tunggu'; }
      o.atasan.blur(); return 'tidak ada';
    },
    /* Buka formulir satu aspek. ganti = ubah bukti yang sudah ada, bukan menambah. */
    bukaForm: function (no, rhk, aspek, jenis, ganti) {
      if (formulir()) return 'formulir lain terbuka';
      var s = cariAspek(no, rhk, aspek); if (!s) return 'tidak ada';
      if (jenis === 'bukti' && !ganti && s.isi.bukti.length) return 'sudah ada';
      var re = jenis === 'bukti' && !ganti ? /^tambah$/i : jenis === 'bukti' ? /^edit$/i : /^(edit|tambah)$/i;
      return klikDi(s[jenis], re);
    },
    /* Isi formulir yang terbuka. Tombol OK sengaja tidak disentuh di sini. */
    isi: function (jenis, v) {
      var f = formulir(); if (!f) return 'belum terbuka'; if (f.jenis !== jenis) return 'formulir lain terbuka';
      if (jenis === 'rhk' || jenis === 'indikator' || jenis === 'lampiran') {
        var q = kolomSusun(f); if (!q.uraian || (jenis === 'indikator' && !q.target)) return 'kolom tidak dikenal';
        if (jenis === 'lampiran') {
          if (kunci(f.kotak.textContent).indexOf(kunci(v.bagian)) < 0) return 'formulir lain terbuka';
          // Tulisan yang sudah ada tidak ditimpa
          if (rapi(q.uraian.value) && rapi(q.uraian.value) !== rapi(v.isi)) return 'sudah berisi';
        } else if (f.ubah) return 'formulir lain terbuka';
        var dipilih = jenis === 'lampiran' || (!!q.pilih && pilihDi(q.pilih, pas(jenis === 'rhk' ? v.jenis : v.aspek)));
        var w = tulis(q.uraian, jenis === 'rhk' ? v.rhk : jenis === 'indikator' ? v.indikator : v.isi) && (jenis !== 'indikator' || tulis(q.target, v.target));
        if (document.activeElement && document.activeElement.blur) document.activeElement.blur();
        if (jenis === 'rhk' && q.kotakAtasan && !atasanTerpilih(q)) { q.kotakAtasan.style.outline = '3px solid #F2A33A'; q.kotakAtasan.style.outlineOffset = '4px'; }
        f.kotak.scrollIntoView({ block: 'nearest' }); tandaiOk(f.kotak);
        return !w ? 'tidak tertulis' : dipilih ? 'ok' : 'pilih sendiri';
      }
      if (jenis === 'skp') {
        var c = new RegExp('^' + v.pendekatan + '\\b', 'i'), sl = f.kolom[2], op = sl && Array.prototype.filter.call(sl.options, function (o) { return !o.disabled && c.test(rapi(o.textContent)); })[0];
        if (sl && !op) return 'pilihan tidak ada';
        var tl = function (i, t) { return tulis(i, i.type === 'date' ? t : t.split('-').reverse().join('/')); }, w1 = tl(f.kolom[0], v.awal), w2 = tl(f.kolom[1], v.akhir);
        // Daftar pilihan buatan sendiri tidak dipaksa: pengguna yang memilihnya
        if (!sl) { tandaiOk(f.kotak); return w1 && w2 ? 'pilih sendiri' : 'tidak tertulis'; }
        sl.value = op.value; op.selected = true; ['input', 'change'].forEach(function (n) { sl.dispatchEvent(new Event(n, { bubbles: true })); });
        if (document.activeElement && document.activeElement.blur) document.activeElement.blur();
        tandaiOk(f.kotak); return w1 && w2 && sl.options[sl.selectedIndex] === op ? 'ok' : 'tidak tertulis';
      }
      if (jenis === 'periode') {
        var cari = new RegExp(v.cari, 'i'), cocok = [], pl = f.kolom[0], bersih = function (o) { return rapi(o.textContent).replace(/^\[[^\]]*\]\s*/, ''); };
        Array.prototype.forEach.call(pl.options, function (o) {
          var th = rapi(o.textContent).match(/20\d\d/g), nm = bersih(o);
          if (!o.disabled && cari.test(nm) && (!th || th.indexOf(String(v.tahun)) >= 0)) cocok.push({ o: o, n: nm.length });
        });
        if (!cocok.length) return 'pilihan tidak ada';
        cocok.sort(function (a, b) { return a.n - b.n; }); pl.value = cocok[0].o.value; cocok[0].o.selected = true;
        ['input', 'change'].forEach(function (n) { pl.dispatchEvent(new Event(n, { bubbles: true })); });
        tandaiOk(f.kotak); return pl.selectedIndex >= 0 && cari.test(bersih(pl.options[pl.selectedIndex])) ? 'ok' : 'tidak tertulis';
      }
      var k = pilihKolom(f), n = jenis === 'bukti' ? ['nama', 'url'] : jenis === 'aksi' ? ['aksi', 'target'] : ['realisasi', 'sumber'];
      for (var i = 0; i < n.length; i++) if (!k[n[i]]) return 'kolom tidak dikenal';
      var ok = n.map(function (x) { return tulis(k[x], v[x]); });
      if (document.activeElement && document.activeElement.blur) document.activeElement.blur();
      f.kotak.scrollIntoView({ block: 'nearest' }); tandaiOk(f.kotak);
      return ok.every(Boolean) ? 'ok' : 'tidak tertulis';
    },
    /*
     * OK Otomatis. Hanya menekan OK bila formulirnya masih yang tadi diisi, isinya persis sama dengan yang disiapkan pengguna,
     * dan tombolnya tidak meragukan. Membuat periode dan menambah RHK tidak termasuk: itu selalu ditekan pengguna sendiri.
     */
    tekanOk: function (jenis, v) {
      if (['bukti', 'realisasi', 'aksi', 'indikator', 'lampiran'].indexOf(jenis) < 0) return 'dilarang';
      var f = formulir(); if (!f || f.jenis !== jenis) return 'formulir lain terbuka';
      if (jenis === 'indikator' || jenis === 'lampiran') {
        var q = kolomSusun(f), sama = function (i, s) { return !!i && !!s && rapi(i.value) === rapi(s); };
        if (jenis === 'indikator' ? !(q.pilih && pas(v.aspek).test(rapi((q.pilih.options[q.pilih.selectedIndex] || {}).textContent)) && sama(q.uraian, v.indikator) && sama(q.target, v.target)) : !sama(q.uraian, v.isi)) return 'isian berubah';
      } else {
      var k = pilihKolom(f), n = jenis === 'bukti' ? ['nama', 'url'] : jenis === 'aksi' ? ['aksi', 'target'] : ['realisasi', 'sumber'];
      for (var i = 0; i < n.length; i++) if (!k[n[i]] || !v[n[i]] || rapi(k[n[i]].value) !== rapi(v[n[i]])) return 'isian berubah';
      }
      var o = okFormulir(f.kotak); if (!o) return 'tombol tidak yakin';
      o.click(); return 'ok';
    },
    sorot: function (no, rhk, aspek, jenis) {
      var s = cariAspek(no, rhk, aspek); if (!s) return 'tidak ada';
      sorotSel(s[jenis]); return 'ok';
    },
    sorotTambahPeriode: function () {
      var b = semuaTombol().filter(function (b) { return /^tambah periode penilaian$/i.test(nama(b)); })[0]; if (!b) return 'tidak ada';
      b.style.outline = '4px solid #1E6FB8'; b.style.outlineOffset = '4px'; b.scrollIntoView({ block: 'center' }); return 'ok';
    }
  };
})();
