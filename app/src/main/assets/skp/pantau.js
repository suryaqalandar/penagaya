/*
 * Menghitung permintaan data halaman BKN yang masih berjalan, untuk memuat() di skp.js. Dipasang sebelum skrip halamannya jalan.
 * Hanya menghitung: alamat, isi, dan jawabannya tidak dibaca, tidak dicatat, dan tidak diubah.
 */
(function () {
  if (window.__pgJaring) return;
  var j = { jalan: [], reda: 0 };
  function mulai() { var s = { t: Date.now() }; j.jalan.push(s); return function () { var i = j.jalan.indexOf(s); if (i >= 0) { j.jalan.splice(i, 1); j.reda = Date.now(); } }; }
  try {
    var kirim = XMLHttpRequest.prototype.send, ambil = window.fetch;
    XMLHttpRequest.prototype.send = function () { this.addEventListener('loadend', mulai()); return kirim.apply(this, arguments); };
    if (ambil) window.fetch = function () { var s = mulai(), h = ambil.apply(this, arguments); h.then(s, s); return h; };
    Object.defineProperty(window, '__pgJaring', { value: j, enumerable: false });
  } catch (e) {}
})();
