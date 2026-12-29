/*
 * Tampilan Ringkas e-Kinerja untuk layar HP.
 *
 * Hanya gaya dan penanda (data-pg-*). Isi halaman tidak dipindah, diubah, atau dihapus, dan tidak ada tombol yang ditekan dari sini.
 * skp.js membaca halaman yang sama, jadi tulisan yang disamarkan tetap harus punya kotak (jangan display:none pada tulisan):
 * tulisan tanpa kotak dianggap tidak ada. Sel yang memang disembunyikan e-Kinerja tetap tersembunyi.
 */
window.__pgHp = window.__pgHp || (function () {
  var LEBAR = '(max-width:640px)', SAMAR = 'position:absolute!important;width:1px!important;height:1px!important;min-height:0!important;margin:0!important;padding:0!important;overflow:hidden!important;clip-path:inset(50%)!important;white-space:nowrap!important;border:0!important;';
  var CSS = `
:root{--pb:#1f5f83;--pm:#e6f1f7;--pt:#16303d;--pr:#5d727d;--pg:#dbe5ea;--pj:#a4540b}
[data-pg-samar]{${SAMAR}}
[data-pg-info]{display:-webkit-box!important;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden!important;position:static!important;height:auto!important;text-align:left!important;font-size:13.5px!important;line-height:20px!important;margin-top:0!important;margin-bottom:12px!important;padding:0!important;border:solid #fdeedd!important;border-width:9px 14px!important;background:#fdeedd!important;color:var(--pj)!important;border-radius:14px!important;box-shadow:none!important;cursor:pointer}
[data-pg-info=form]{background:var(--pm)!important;border-color:var(--pm)!important;color:var(--pb)!important}
[data-pg-info] :is(p,div,span,b,strong){display:inline!important;color:inherit!important;margin:0!important;padding:0!important;font-size:inherit!important;background:none!important}
[data-pg-info][data-pg-buka]{-webkit-line-clamp:30}
[data-pg-lega]{margin-left:var(--pg-m,0)!important;margin-right:var(--pg-m,0)!important;width:auto!important;max-width:none!important}
[data-pg-lepas]{overflow:visible!important;padding-left:0!important;padding-right:0!important;background:none!important;box-shadow:none!important;border:0!important}
[data-pg-pita]{display:block!important}
[data-pg-b]{display:inline-flex!important;align-items:center;justify-content:center;gap:6px;min-height:42px!important;height:auto!important;padding:4px 20px!important;margin:4px 8px 4px 0!important;border-radius:22px!important;font-size:14.5px!important;line-height:18px!important;font-weight:500!important;text-align:center;border:1px solid transparent!important;box-shadow:none!important;background:var(--pm)!important;color:var(--pb)!important}
[data-pg-b=utama]{background:var(--pb)!important;color:#fff!important}
[data-pg-b=putih]{background:#fff!important;border-color:var(--pg)!important}
[data-pg-b=awas]{background:#fff!important;color:#b3352c!important;border-color:#eccac7!important}
[data-pg-b=lebar]{display:flex!important;box-sizing:border-box!important;width:calc(100% - 2 * var(--pg-m,0px))!important;margin:0 var(--pg-m,0) 14px!important;background:#fff!important;border-color:var(--pg)!important}
[data-pg-tab]{display:flex!important;flex-wrap:nowrap!important;gap:4px;margin:8px 0 12px!important;padding:4px!important;background:var(--pm)!important;border-radius:22px;border:0!important;list-style:none}
[data-pg-tab]>*{flex:1 1 auto;margin:0!important}
[data-pg-tab] a,[data-pg-tab] button{display:block!important;width:100%;text-align:center;padding:8px 6px!important;margin:0!important;border:0!important;box-shadow:none!important;border-radius:18px!important;font-size:13px!important;line-height:19px!important;color:var(--pr)!important;background:none!important}
[data-pg-tab] a::after,[data-pg-tab] a::before{content:none!important}
[data-pg-tab] :is(a,button).active,[data-pg-tab] .active>a{background:#fff!important;color:var(--pb)!important;font-weight:500!important}

table[data-pg-t],table[data-pg-t]>tbody{display:block!important;width:100%!important;min-width:0!important;border:0!important;background:none!important}
table[data-pg-t] tr[data-pg-kepala]{${SAMAR}display:block!important}
table[data-pg-t] tr{display:grid!important;grid-template-columns:34px 1fr auto;gap:12px;background:#fff!important;border:solid var(--pg)!important;border-width:0 1px!important;padding:14px!important;margin:0!important}
table[data-pg-t] tr[data-pg-awal]{border-top-width:1px!important;border-radius:18px 18px 0 0;margin-top:14px!important;scroll-margin-top:62px}
table[data-pg-t] tr[data-pg-akhir]{border-bottom-width:1px!important;border-radius:0 0 18px 18px}
table[data-pg-t] tr[data-pg-awal][data-pg-akhir]{border-radius:18px}
table[data-pg-t] tr:not([data-pg-awal]){border-top-width:1px!important}
table[data-pg-t] tr[data-pg-judul]{display:block!important;background:none!important;border:0!important;padding:18px 4px 0!important}
td[data-pg-k]{display:block!important;border:0!important;padding:0!important;margin:0!important;width:auto!important;min-width:0!important;max-width:none!important;height:auto!important;text-align:left!important;color:var(--pt)!important;font-size:15px!important;line-height:22px!important;overflow-wrap:anywhere;background:none;order:9;grid-column:1/4}
td[data-pg-k][data-pg-tiada]{display:none!important}
td[data-pg-k][data-pg-hampa]{${SAMAR}}
td[data-pg-k]::before{content:none!important}
td[data-pg-l]::before{content:attr(data-pg-l)!important;display:block!important;position:static!important;float:none!important;width:auto!important;padding:0!important;font-size:12.5px!important;line-height:18px!important;font-weight:400!important;color:var(--pr)!important;margin:0 0 2px!important;text-align:left!important;text-transform:none!important}
td[data-pg-k=no]{grid-column:1;grid-row:1;order:0;width:34px!important;height:34px!important;border-radius:10px;background:var(--pm)!important;color:var(--pb)!important;text-align:center!important;line-height:34px!important;font-weight:500}
td[data-pg-k=rhk]{grid-column:2/4;grid-row:1;order:0;font-size:16px!important;line-height:23px!important;font-weight:500}
td[data-pg-k=pimpinan]{order:1}td[data-pg-k=rencana]{order:2}td[data-pg-k=indikator]{order:5}td[data-pg-k=bukti]{order:6}td[data-pg-k=realisasi]{order:7}td[data-pg-k=feedback]{order:8}
td[data-pg-k=aspek]{order:3;grid-column:1/3;font-size:16px!important;font-weight:500;align-self:center}
td[data-pg-k=target]{order:4;grid-column:3;justify-self:end;align-self:center;background:var(--pm)!important;color:var(--pb)!important;border-radius:20px;padding:4px 13px!important;font-size:14px!important}
td[data-pg-k=target]::before{display:inline!important;color:inherit!important;font-size:14px!important}
tr[data-pg-awal]>td[data-pg-k=aspek],tr[data-pg-awal]>td[data-pg-k=target]{margin-top:12px!important}
td[data-pg-k=indikator],td[data-pg-k=pimpinan],td[data-pg-k=rencana]{color:var(--pr)!important;font-size:14px!important;line-height:20px!important}
td[data-pg-lipat]{position:relative;padding-right:28px!important;cursor:pointer}
td[data-pg-lipat]:not([data-pg-buka]){display:-webkit-box!important;-webkit-box-orient:vertical;-webkit-line-clamp:2;overflow:hidden!important}
td[data-pg-lipat]::after{content:"";position:absolute;right:6px;top:24px;width:8px;height:8px;border:solid var(--pb);border-width:0 1.8px 1.8px 0;transform:rotate(45deg)}
td[data-pg-lipat][data-pg-buka]::after{transform:rotate(225deg);top:29px}
td[data-pg-k=bukti],td[data-pg-k=realisasi]{display:flex!important;flex-wrap:wrap;align-items:center;gap:4px 10px}
td[data-pg-k=bukti]::before,td[data-pg-k=realisasi]::before{flex:0 0 100%;order:-3;margin:0!important}
td[data-pg-k=bukti]>br,td[data-pg-k=realisasi]>br{display:none}
td[data-pg-k]>[data-pg-daftar]{flex:0 0 100%;order:-1;margin:0!important;padding:0!important;list-style:none!important}
td[data-pg-k=bukti]>[data-pg-aks],td[data-pg-k=realisasi]>[data-pg-aks]{order:3;margin:0!important}
td[data-pg-kosong]::after{content:"Belum diisi";order:1;flex:1 1 auto;color:var(--pj);font-size:14px}
td[data-pg-k=bukti] li{margin:0 0 6px!important;padding:0!important}
td[data-pg-k=bukti] a:not([data-pg-b]){display:-webkit-box!important;-webkit-box-orient:vertical;-webkit-line-clamp:2;overflow:hidden;margin-bottom:6px;color:#1769b5!important;line-height:21px}
td[data-pg-k=bukti] li>br{display:none}
td[data-pg-k=feedback]{background:#f1f7f3!important;border-radius:12px;padding:10px 12px!important;font-size:14px!important}
td[data-pg-k=feedback] :is(ul,ol){margin:0!important;padding:0!important;list-style:none!important}

table[data-pg-t=aksi] tr{row-gap:0}
table[data-pg-t=aksi] td[data-pg-k=rencana]{color:var(--pt)!important;font-size:15px!important;line-height:22px!important;border-top:1px solid var(--pg)!important;padding-top:12px!important}
table[data-pg-t=aksi] td[data-pg-k=rencana] :is(ol,ul){margin:0!important;padding:0!important;list-style:none!important}
[data-pg-jenis]+br{display:none}
[data-pg-jenis]{display:block!important;width:fit-content!important;background:var(--pm)!important;color:var(--pb)!important;border-radius:12px!important;padding:2px 10px!important;margin:6px 0!important;font-size:12.5px!important;line-height:18px!important;font-weight:400!important}
[data-pg-ind]{list-style:none!important;position:relative;background:#fff;margin:4px 0 0 -46px!important;padding:0!important;font-size:14px;line-height:20px;font-weight:400;color:var(--pr)}
[data-pg-ind=tutup]{margin-top:-23px!important}
[data-pg-ind]>li{position:relative;padding:9px 96px 9px 0!important;margin:0!important;border-top:1px solid var(--pg);white-space:nowrap;overflow:hidden;text-overflow:ellipsis;cursor:pointer}
[data-pg-ind]>li>:is(b,strong):first-child{color:var(--pt);font-weight:500!important}
[data-pg-ind]>li:not([data-pg-buka])>br{display:none}
[data-pg-ind]>li::after{content:attr(data-pg-target);position:absolute;right:0;top:6px;background:var(--pm);color:var(--pb);border-radius:14px;padding:3px 11px;font-size:13px}
[data-pg-ind]>li[data-pg-buka]{white-space:normal}

table[data-pg-t=nilai] tr{grid-template-columns:repeat(4,1fr);gap:10px 6px}
table[data-pg-t=nilai] tr:not([data-pg-awal]){background:#f8fbfc!important}
table[data-pg-t=nilai] td[data-pg-k]{grid-column:auto;order:0}
table[data-pg-t=nilai] td[data-pg-k=periode],table[data-pg-t=nilai] td[data-pg-k=tombol]{grid-column:1/-1}
table[data-pg-t=nilai] td[data-pg-k=nilai]{font-weight:500;font-size:14px!important;line-height:19px!important;align-self:end}
table[data-pg-t=nilai] td[data-pg-k=tombol]{display:grid!important;grid-template-columns:1fr 1fr;gap:8px;margin-top:4px!important}
table[data-pg-t=nilai] td[data-pg-k=tombol] br{display:none}
table[data-pg-t=nilai] td[data-pg-k=tombol] [data-pg-b]{margin:0!important;padding:4px 10px!important;width:auto!important}
table[data-pg-t=nilai] td[data-pg-k=tombol] [data-pg-b=utama]{grid-column:1/-1;order:-1;min-height:48px!important;border-radius:24px!important;font-size:15px!important}
table[data-pg-t=nilai] td[data-pg-k=periode] [data-pg-b]{min-height:38px!important;font-size:13.5px!important;padding:4px 14px!important}

[data-pg-rata]{display:contents!important}
[data-pg-kartu]{background:#fff!important;border:1px solid var(--pg)!important;border-radius:18px!important;box-shadow:none!important;padding:16px 14px!important;margin-top:0!important;margin-bottom:14px!important;position:relative;height:auto!important}
[data-pg-kartu=skp]{display:grid!important;grid-template-columns:repeat(12,minmax(0,1fr));gap:10px 8px;cursor:pointer}
[data-pg-kartu=skp]::before{content:attr(data-pg-tahun)!important;display:block!important;grid-column:1/8;order:-5;font-size:18px;line-height:26px;font-weight:500;color:var(--pt)}
[data-pg-kartu=skp]::after{content:"Lihat rincian"!important;display:block!important;order:5;grid-column:1/-1;text-align:center;color:var(--pb);font-size:14px;line-height:20px;padding-top:4px}
[data-pg-kartu=skp][data-pg-buka]::after{content:"Tutup rincian"!important}
[data-pg-kartu=skp] [data-pg-sisa]{grid-column:1/-1;order:12;margin:0!important}
[data-pg-n],[data-pg-v]{display:block!important;width:auto!important;max-width:none!important;margin:0!important;padding:0!important;font-size:14px!important;line-height:20px!important;font-weight:400!important}
[data-pg-n]{grid-column:1/5;order:9;color:var(--pr)!important}[data-pg-v]{grid-column:5/13;order:9;color:var(--pt)!important}
[data-pg-v]:empty::after{content:"-"}
[data-pg-kartu=skp]:not([data-pg-buka])>[data-pg-n],[data-pg-kartu=skp]:not([data-pg-buka]) [data-pg-n],[data-pg-kartu=skp]:not([data-pg-buka]) [data-pg-v=rinci],[data-pg-n=inti],[data-pg-n=status]{${SAMAR}}
[data-pg-v=inti]{grid-column:1/-1;order:-3;color:var(--pr)!important}
[data-pg-v=status]{grid-column:8/13;order:-4;justify-self:end;align-self:center}
[data-pg-v=inti],[data-pg-v=inti] *{background:none!important;color:var(--pr)!important;padding:0!important;margin:0!important;font-size:14px!important;font-weight:400!important;text-align:left}
[data-pg-v=rinci] *{background:none!important;color:inherit!important;padding:0!important;margin:0!important;font-size:inherit!important;font-weight:400!important}
[data-pg-v=status]{background:#e3f5ea!important;color:#1c6b40!important;border-radius:14px!important;padding:3px 11px!important;font-size:12.5px!important}
[data-pg-v=status] *{background:none!important;color:inherit!important;padding:0!important;margin:0!important;font-size:inherit!important;font-weight:400!important}
[data-pg-kartu=skp] [data-pg-b]{grid-column:span 6;margin:0!important;padding:4px 8px!important;width:auto!important;order:1}
[data-pg-kartu=skp] [data-pg-b=utama]{grid-column:1/-1;order:0;min-height:48px!important;border-radius:24px!important;font-size:15px!important}
[data-pg-kartu=skp] :is([data-pg-b=putih],[data-pg-b=awas]){order:2}
[data-pg-kartu=profil]{padding:0!important;cursor:pointer}
[data-pg-kartu=profil] [data-pg-kepala]{padding:13px 40px 13px 14px!important;margin:0!important;border:0!important;background:none!important;font-size:15px!important;line-height:20px!important;color:var(--pt)!important}
[data-pg-kartu=profil] [data-pg-kepala] *{margin:0!important;padding:0!important;font-size:15px!important;line-height:20px!important}
[data-pg-kartu=profil] [data-pg-polos]{padding:0!important;margin:0!important;border:0!important}
[data-pg-kartu=profil][data-pg-buka] [data-pg-badan]{padding-left:14px!important;padding-right:14px!important}
[data-pg-kartu=profil]:not([data-pg-buka]) [data-pg-badan]{${SAMAR}}
[data-pg-kartu=profil]::after{content:""!important;position:absolute;right:20px;top:18px;width:8px;height:8px;border:solid var(--pb);border-width:0 1.8px 1.8px 0;transform:rotate(45deg)}
[data-pg-kartu=profil][data-pg-buka]::after{transform:rotate(225deg);top:23px}
[data-pg-galat]{font-size:0!important;line-height:0!important}
[data-pg-galat]::after{content:attr(data-pg-galat);display:block;font-size:14px;line-height:20px;color:#b3352c;margin-top:6px}
`;
  var KOL = [[/^no\b/, 'no', ''], [/pimpinan|diintervensi/, 'pimpinan', 'RHK Pimpinan'], [/^rencana hasil kerja/, 'rhk', ''], [/^rencana aksi/, 'rencana', 'Rencana Aksi'], [/^aspek/, 'aspek', ''], [/^indikator/, 'indikator', 'Indikator'], [/^target/, 'target', 'Target '], [/^bukti dukung/, 'bukti', 'Bukti Dukung'], [/^realisasi/, 'realisasi', 'Realisasi'], [/^(feedback|umpan balik|catatan)/, 'feedback', 'Catatan Atasan']];
  var LABEL = /^(periode|pendekatan|unit kerja|status pegawai|status|keterangan|jabatan|jenis pegawai) *:?$/i, SEL_FORM = '[role=dialog],[class*=modal],form';
  var gaya = null, nyala = false, mata = null, tunda = 0;

  function rapi(s) { return (s || '').replace(/\s+/g, ' ').trim(); }
  function semua(e, s) { return Array.prototype.slice.call(e.querySelectorAll(s)); }
  /* Pasang atau cabut penanda. Nilainya hanya ditulis bila berubah. */
  function beri(e, n, v) { n = 'data-pg-' + n; if (v == null || v === false) { if (e.hasAttribute(n)) e.removeAttribute(n); } else { v = v === true ? '' : String(v); if (e.getAttribute(n) !== v) e.setAttribute(n, v); } }
  function tombol(akar) { return semua(akar, 'a,button,[role=button],.btn').filter(function (b) { var f = b.closest(SEL_FORM); return !b.querySelector('a,button,[role=button]') && !(f && f !== akar && akar.contains(f)); }); }
  /* Isi tanpa tulisan tombol dan formulir di dalamnya. */
  function isi(c) {
    var w = document.createTreeWalker(c, NodeFilter.SHOW_TEXT), n, h = '';
    while ((n = w.nextNode())) { var p = n.parentElement; if (/^(SCRIPT|STYLE)$/.test(p.tagName)) continue; var f = p.closest(SEL_FORM); if (p.closest('[data-pg-b]') || (f && c.contains(f) && f !== c)) continue; h += n.nodeValue + ' '; }
    return rapi(h).replace(/^-$/, '');
  }
  function terluar(e) { var s = rapi(e.textContent); while (e.parentElement && e.parentElement !== document.body && rapi(e.parentElement.textContent) === s) e = e.parentElement; return e; }
  function rupa(b, lain) { var s = rapi(b.textContent).toLowerCase(); beri(b, 'b', /^(hapus|ajukan keberatan)/.test(s) ? 'awas' : lain && lain.test(s) ? 'utama' : 'biasa'); }
  function kisi(t) {
    var h = [];
    Array.prototype.forEach.call(t.rows, function (tr, i) {
      var k = 0; h[i] = h[i] || [];
      Array.prototype.forEach.call(tr.cells, function (c) { while (h[i][k]) k++; var rs = c.rowSpan || (t.rows.length - i); for (var y = 0; y < rs && i + y < t.rows.length; y++) for (var x = 0; x < (c.colSpan || 1); x++) (h[i + y] = h[i + y] || [])[k + x] = c; k += c.colSpan || 1; });
    });
    return h;
  }

  /* Tabel periode di halaman Penilaian: satu kartu tiap periode. */
  function nilai(t, r, judul) {
    beri(t, 't', 'nilai'); var awal = null;
    Array.prototype.forEach.call(t.rows, function (tr, i) {
      beri(tr, 'kepala', i <= r); if (i <= r) return;
      var isian = tr.cells.length === judul.length; if (!isian) awal = tr; beri(tr, 'awal', !isian); beri(tr, 'akhir', isian);
      Array.prototype.forEach.call(tr.cells, function (c, j) {
        var tb = isian && judul[j] === 'aksi', b = tombol(c); beri(c, 'k', tb ? 'tombol' : isian ? 'nilai' : 'periode'); beri(c, 'l', isian && !tb ? rapi(t.rows[r].cells[j].textContent) : null);
        b.forEach(function (x) { rupa(x, /^pengisian bukti dukung/); if (!isian && x.getAttribute('data-pg-b') === 'biasa') beri(x, 'b', 'putih'); if (tb) for (var p = x.parentElement; p !== c; p = p.parentElement) beri(p, 'rata', true); });
        beri(c, 'hampa', !isian && !b.length && !isi(c));
      });
    });
    return true;
  }
  function tabel(t) {
    if (t.closest(SEL_FORM) || !t.rows.length) return false;
    var g = kisi(t), r = -1, kol = [];
    for (var i = 0; i < Math.min(4, t.rows.length); i++) {
      var s = (g[i] || []).map(function (c) { return c ? rapi(c.textContent).toLowerCase() : ''; });
      if (s.indexOf('aksi') >= 0 && s.some(function (x) { return /^perilaku kerja/.test(x); })) return nilai(t, i, s);
      kol = s.map(function (x) { return KOL.filter(function (k) { return k[0].test(x); })[0] || [0, 'lain', x]; });
      if (kol.length > 2 && kol.some(function (k) { return k[1] === 'rhk'; })) { r = i; break; }
    }
    if (r < 0) return false;
    var di = function (n) { return kol.findIndex(function (k) { return k[1] === n; }); }, iR = di('rhk'), iB = di('bukti'), aksi = iB < 0 && di('realisasi') < 0 && di('aspek') < 0 && di('rencana') >= 0, iP = [iB, di('aspek'), di('indikator'), aksi ? di('rencana') : -1].filter(function (x) { return x >= 0; });
    beri(t, 't', aksi ? 'aksi' : 'bukti'); var lama = null, akhir = null;
    Array.prototype.forEach.call(t.rows, function (tr, i) {
      beri(tr, 'kepala', i <= r); if (i <= r) return;
      var b = g[i] || [], judul = !b[iR] || iP.some(function (x) { return b[x] === b[iR]; }); beri(tr, 'judul', judul); beri(tr, 'awal', !judul && b[iR] !== lama); beri(tr, 'akhir', false); beri(tr, 'perlu', false);
      if (judul || b[iR] !== lama) { if (akhir) beri(akhir, 'akhir', true); akhir = null; }
      if (judul) { Array.prototype.forEach.call(tr.cells, function (c) { beri(c, 'k', 'lain'); beri(c, 'hampa', !isi(c)); }); lama = null; return; }
      lama = b[iR]; akhir = tr;
      kol.forEach(function (k, x) {
        var c = b[x], n = k[1]; if (!c || c.parentNode !== tr) return; beri(c, 'k', n); beri(c, 'l', k[2] || null);
        var bt = tombol(c).filter(function (a) { return /^(tambah|edit|hapus|info|ubah)$/i.test(rapi(a.textContent)); }); bt.forEach(function (a) { rupa(a, null); });
        var ada = isi(c), wajib = n === 'bukti' || n === 'realisasi';
        if (n === 'bukti' && !ada) bt.forEach(function (a) { rupa(a, /^tambah$/); });
        if (wajib) Array.prototype.forEach.call(c.children, function (e) { if (e.matches(SEL_FORM)) return; beri(e, 'daftar', !e.hasAttribute('data-pg-b') && !!isi(e)); beri(e, 'aks', e.hasAttribute('data-pg-b') || (!isi(e) && !!e.querySelector('[data-pg-b]'))); });
        beri(c, 'kosong', wajib && !ada); if (wajib && !ada && !c.hasAttribute('data-pg-tiada')) beri(tr, 'perlu', true);
        beri(c, 'hampa', !wajib && !ada && !bt.length); beri(c, 'lipat', !aksi && /^(pimpinan|rencana|indikator)$/.test(n) && !!ada && !bt.length);
        if (n === 'rencana' && !aksi) { var tg = ada.match(/Target\s*:\s*(\S+)\s*$/i); if (tg) beri(c, 'l', 'Rencana Aksi, target ' + tg[1]); }
        if (aksi && n === 'rhk') indikator(c);
        if (aksi && n === 'rencana' && !ada) { beri(tr, 'perlu', true); bt.forEach(function (a) { rupa(a, /^tambah$/); }); beri(c, 'hampa', false); }
      });
    });
    if (akhir) beri(akhir, 'akhir', true);
    return true;
  }
  /* Rincian indikator di halaman Rencana Aksi: satu baris tiap indikator, targetnya di kanan. */
  function indikator(c) {
    semua(c, '*').forEach(function (e) { if (!e.children.length && /^(individu|tim|tim kerja|bersama)$/i.test(rapi(e.textContent))) beri(e, 'jenis', true); });
    var o = c.querySelector('ol,ul'); if (!o || !/target tahunan/i.test(o.textContent)) return;
    var w = document.createTreeWalker(c, NodeFilter.SHOW_TEXT), n, tutup = false;
    while ((n = w.nextNode())) if (/^\s*indikator\s*:?\s*$/i.test(n.nodeValue)) { if (n.parentElement === o.parentElement) tutup = true; else beri(n.parentElement, 'samar', true); break; }
    beri(o, 'ind', tutup ? 'tutup' : true);
    Array.prototype.forEach.call(o.children, function (l) { var m = l.textContent.match(/Target Tahunan\s*:\s*(.+)/i); beri(l, 'target', m ? rapi(m[1]) : '-'); });
  }
  /* Bingkai yang memuat tabel dilepas supaya seluruh lebar layar terpakai. Penggulung halaman tidak disentuh. */
  function bingkai(t) {
    var h = [];
    for (var e = t.parentElement; e && e !== document.body; e = e.parentElement) {
      var g = getComputedStyle(e); if (/auto|scroll/.test(g.overflowY) && e.scrollHeight > e.clientHeight + 4 && e.scrollWidth <= e.clientWidth + 4) break;
      h.push(e); if (g.boxShadow !== 'none') return h;
    }
    return h.filter(function (e) { return /auto|scroll/.test(getComputedStyle(e).overflowX); }).slice(0, 1);
  }
  function lega(e) { var k = e.getBoundingClientRect(), d = Math.round(Math.min(k.left, document.documentElement.clientWidth - k.right) - 12); beri(e, 'lega', d > 0 && d < 60); if (d > 0 && d < 60) e.style.setProperty('--pg-m', -d + 'px'); }

  function daftar(ukur) {
    tombol(document.body).forEach(function (b) {
      var s = rapi(b.textContent); if (/^tambah periode skp$/i.test(s)) { if (ukur) lega(b); return beri(b, 'b', 'lebar'); }
      if (!/^deta?il skp$/i.test(s)) return;
      var k = b.parentElement; while (k && k !== document.body && !/periode[\s\S]*pendekatan[\s\S]*jabatan/i.test(k.textContent)) k = k.parentElement;
      if (!k || k === document.body || (k.textContent.match(/pendekatan/ig) || []).length !== 1) return;
      k = terluar(k); if (ukur) return lega(k);
      var th = k.textContent.match(/20\d\d/), pakai = []; beri(k, 'kartu', 'skp'); beri(k, 'tahun', 'SKP ' + (th ? th[0] : ''));
      tombol(k).forEach(function (a) { rupa(a, /^penilaian$/); if (/^edit$/i.test(rapi(a.textContent))) beri(a, 'b', 'putih'); pakai.push(a); });
      semua(k, '*').forEach(function (l) {
        if (l.children.length || !LABEL.test(rapi(l.textContent)) || l.closest('[data-pg-b]')) return;
        while (l.parentElement !== k && l.parentElement.children.length === 1 && rapi(l.parentElement.textContent) === rapi(l.textContent)) l = l.parentElement;
        var j = rapi(l.textContent).replace(/ *:$/, '').toLowerCase(); j = j === 'periode' ? 'inti' : j === 'status' ? 'status' : 'rinci';
        beri(l, 'n', j); pakai.push(l); var v = l.nextElementSibling;
        if (v && !v.hasAttribute('data-pg-b') && !LABEL.test(rapi(v.textContent)) && !v.querySelector('[data-pg-b]')) { beri(v, 'v', j); pakai.push(v); }
      });
      pakai.forEach(function (e) { for (var p = e.parentElement; p && p !== k; p = p.parentElement) beri(p, 'rata', true); });
      semua(k, '*').forEach(function (e) { if ((e.parentElement === k || e.parentElement.hasAttribute('data-pg-rata')) && pakai.indexOf(e) < 0 && !e.hasAttribute('data-pg-rata')) { beri(e, 'sisa', true); beri(e, 'samar', !rapi(e.textContent)); } });
    });
    semua(document, 'h1,h2,h3,h4,h5,h6').forEach(function (h) {
      if (!/^data profil$/i.test(rapi(h.textContent)) || h.closest(SEL_FORM)) return;
      var k = h, jalur = []; while (k.parentElement && k.parentElement !== document.body) { jalur.push(k); k = k.parentElement; if (ukur && getComputedStyle(k).boxShadow !== 'none') break; if (!ukur && k.hasAttribute('data-pg-profil')) break; }
      if (ukur) { if (getComputedStyle(k).boxShadow !== 'none') { beri(k, 'profil', true); lega(k); } return; }
      if (!k.hasAttribute('data-pg-profil')) return; beri(k, 'kartu', 'profil'); var sudah = false;
      jalur.forEach(function (e) { for (var s = e.nextElementSibling; s; s = s.nextElementSibling) { beri(s, 'badan', true); sudah = true; } if (e === h) beri(e, 'kepala', true); else beri(e, 'polos', true); });
    });
  }
  function pemberitahuan(ukur) {
    var e = semua(document, 'div,p,section').filter(function (e) { var c = e.textContent; return c.length < 900 && /^\s*pemberitahuan/i.test(c) && rapi(c).length > 30 && !e.querySelector('a,button,input'); })[0];
    if (!e) return; e = terluar(e); if (ukur) lega(e); else beri(e, 'info', true);
  }
  /* Formulir: catatan panjang diringkas, dan pesan galat mentah berbahasa Inggris diganti bahasanya. */
  function formulir() {
    semua(document, SEL_FORM).forEach(function (f) {
      if (f.parentElement && f.parentElement.closest(SEL_FORM)) return;
      semua(f, '[class*=alert]').forEach(function (e) { if (!e.querySelector('input,select,textarea,a,button') && rapi(e.textContent).length > 60 && !(e.parentElement.closest('[data-pg-info]'))) beri(e, 'info', 'form'); });
      semua(f, 'div,span,p,small,label').forEach(function (e) {
        if (e.children.length) return; var m = rapi(e.textContent).match(/^(\w+) (must be a|is a required field|is required)/i);
        beri(e, 'galat', m ? m[1].replace(/_/g, ' ').replace(/([a-z])([A-Z])/g, '$1 $2').toLowerCase().replace(/^./, function (h) { return h.toUpperCase(); }) + ' belum diisi' : null);
      });
    });
  }
  /* Pita nomor untuk melompat. Tulisannya di dalam shadow DOM, jadi tidak terbaca sebagai isi halaman. */
  function pita(t) {
    var a = semua(t, 'tr[data-pg-awal]'), tw = t.getAttribute('data-pg-t') === 'nilai', d = t.__pgPita, isiP = a.map(function (tr, i) {
      if (tw) { var m = rapi(tr.textContent).match(/triwulan\s*(\d)/i), b = tr.textContent.match(/(januari|februari|maret|april|mei|juni|juli|agustus|september|oktober|november|desember)/i); return /final|tahunan/i.test(tr.textContent.slice(0, 80)) ? 'Final' : m ? 'TW ' + m[1] : b ? b[1].slice(0, 3) : String(i + 1); }
      var n = tr.querySelector('[data-pg-k=no]'), k = false; for (var x = tr; x; x = x.nextElementSibling) { if (x.hasAttribute('data-pg-perlu')) k = true; if (x.hasAttribute('data-pg-akhir')) break; }
      return (rapi(n && n.textContent) || String(i + 1)) + (k ? '*' : '');
    }), kunci = isiP.join('|');
    if (a.length < 3) { if (d) d.remove(); return; }
    var w = t; while (w.parentElement !== document.body && w.parentElement.hasAttribute('data-pg-guling')) w = w.parentElement;
    if (!d) { d = t.__pgPita = document.createElement('div'); d.setAttribute('data-pg-pita', ''); d.style.cssText = 'display:none;position:sticky;top:0;z-index:50;margin:4px -12px 0'; d.attachShadow({ mode: 'open' }); d.__pgT = t; }
    if (d.nextElementSibling !== w) w.parentElement.insertBefore(d, w);
    if (d.__pgKunci === kunci) return; d.__pgKunci = kunci;
    var s = d.shadowRoot; s.innerHTML = '<style>div{display:flex;gap:8px;overflow-x:auto;padding:8px 14px;background:#f5f8fb;scrollbar-width:none}div::-webkit-scrollbar{display:none}button{flex:none;min-width:40px;height:40px;padding:0 10px;border-radius:12px;border:1px solid #dbe5ea;background:#fff;color:#16303d;font:500 15px Inter,Roboto,sans-serif;position:relative}.k::after{content:"";position:absolute;right:5px;top:5px;width:8px;height:8px;border-radius:4px;background:#e07b1a}</style><div></div>';
    isiP.forEach(function (n, i) { var b = document.createElement('button'), k = /\*$/.test(n); b.type = 'button'; b.textContent = n.replace('*', ''); if (k) { b.className = 'k'; b.setAttribute('aria-label', b.textContent + ', belum lengkap'); } b.onclick = function () { var tr = semua(t, 'tr[data-pg-awal]')[i]; if (tr) tr.scrollIntoView({ behavior: 'smooth', block: 'start' }); }; s.lastChild.appendChild(b); });
  }

  function susun() {
    if (!nyala || !document.body) return;
    if (!gaya || !gaya.isConnected) { gaya = document.createElement('style'); gaya.id = '__pgHp'; gaya.textContent = CSS; document.head.appendChild(gaya); }
    // Diukur tanpa gaya ini dulu: sel yang disembunyikan e-Kinerja, dan ruang kosong di tepi layar
    gaya.media = 'not all';
    var kecil = window.matchMedia(LEBAR).matches, t = semua(document, 'table').filter(tabel);
    if (kecil) {
      t.forEach(function (x) {
        semua(x, 'td').forEach(function (c) { beri(c, 'tiada', getComputedStyle(c).display === 'none'); });
        bingkai(x).forEach(function (e) { beri(e, 'lepas', true); if (/auto|scroll|hidden/.test(getComputedStyle(e).overflowX)) beri(e, 'guling', true); if (getComputedStyle(e).boxShadow !== 'none') lega(e); });
      });
      pemberitahuan(true); daftar(true);
    }
    gaya.media = LEBAR;
    semua(document, '[data-pg-pita]').forEach(function (d) { if (!d.__pgT || !d.__pgT.isConnected) d.remove(); });
    pemberitahuan(); daftar(); formulir();
    semua(document, 'ul,nav,div').forEach(function (u) { if (u.children.length === 2 && u.textContent.length < 200 && /^pelaksanaan kinerja pemantauan dan evaluasi$/i.test(rapi(u.children[0].textContent + ' ' + u.children[1].textContent))) beri(u, 'tab', true); });
    t.forEach(function (x) { tabel(x); pita(x); });
  }
  function jadwal() { if (!tunda) tunda = setTimeout(function () { tunda = 0; try { susun(); } catch (e) { mati(); } }, 120); }
  function mati() { nyala = false; if (mata) { mata.disconnect(); mata = null; } if (gaya) gaya.media = 'not all'; }
  document.addEventListener('click', function (e) {
    if (!nyala || !e.target.closest || e.target.closest('a,button,input,select,textarea,label,[role=button]')) return;
    var c = e.target.closest('[data-pg-lipat],[data-pg-info],[data-pg-ind]>li,[data-pg-kartu]'); if (c) c.toggleAttribute('data-pg-buka');
  });
  window.addEventListener('resize', function () { if (nyala) jadwal(); });
  return {
    atur: function (ya) {
      if (!ya) { mati(); return 'mati'; }
      nyala = true; if (!mata) { mata = new MutationObserver(jadwal); mata.observe(document.documentElement, { childList: true, subtree: true }); }
      try { susun(); } catch (e) { mati(); return 'gagal'; } return 'nyala';
    }
  };
})();
