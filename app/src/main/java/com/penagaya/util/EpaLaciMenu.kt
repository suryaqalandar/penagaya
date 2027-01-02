package com.penagaya.util

/**
 * Tombol garis dua di kiri atas e-PA (tampilan ponsel) membuka laci menu.
 *
 * Situs e-PA memakai laci dari Flux, tetapi skrip Flux yang dipasang di servernya tidak memuat komponen `ui-sidebar`,
 * sehingga tombolnya tidak berbuat apa-apa di peramban mana pun. Skrip ini menggantikannya dengan penanda yang sama
 * seperti aslinya, jadi gaya halamannya tetap dari e-PA. Bila situsnya sudah memuat komponen itu, skrip ini diam saja.
 */
object EpaLaciMenu {
    const val SKRIP = """
(function(){
  if (window.__penagayaLaci) return; window.__penagayaLaci = 1;
  var M = 'data-flux-sidebar-on-mobile', T = 'data-flux-sidebar-collapsed-mobile', C = 'data-flux-sidebar-cloak';
  var lebar = window.matchMedia('(min-width: 1024px)'), kali = 0;
  function asli(){ return !!(window.customElements && customElements.get('ui-sidebar')); }
  function laci(){ return document.querySelector('[data-flux-sidebar]'); }
  function semua(f){ Array.prototype.forEach.call(document.querySelectorAll('[data-flux-sidebar],[data-flux-sidebar-backdrop]'), f); }
  function terbuka(){ var s = laci(); return !!s && s.hasAttribute(M) && !s.hasAttribute(T) && !s.hasAttribute(C); }
  function buka(){
    var s = laci(); if (!s) return;
    semua(function(e){ e.setAttribute(T, ''); e.setAttribute(M, ''); e.removeAttribute(C); });
    s.getBoundingClientRect();
    semua(function(e){ e.removeAttribute(T); });
    s.removeAttribute('inert'); s.setAttribute('role', 'dialog'); s.setAttribute('aria-modal', 'true'); s.setAttribute('aria-label', 'Menu');
  }
  function tutup(){
    var s = laci(); if (!s) return;
    semua(function(e){ if (e.hasAttribute(M)) e.setAttribute(T, ''); });
    lepas(s); s.setAttribute('inert', '');
  }
  function lepas(s){ ['role', 'aria-modal', 'aria-label', 'inert'].forEach(function(a){ s.removeAttribute(a); }); }
  function ganti(){ if (terbuka()) tutup(); else buka(); }
  document.addEventListener('flux-sidebar-toggle', function(){ if (asli() || lebar.matches) return; kali++; ganti(); });
  document.addEventListener('click', function(e){
    if (asli() || lebar.matches || !e.target || !e.target.closest) return;
    if (e.target.closest('[data-flux-sidebar-backdrop]')) { tutup(); return; }
    if (e.target.closest('[data-flux-sidebar-toggle]')) {
      var n = kali; setTimeout(function(){ if (n === kali) ganti(); }, 0); return;
    }
    if (terbuka() && e.target.closest('[data-flux-sidebar] a[href]')) setTimeout(tutup, 0);
  }, true);
  document.addEventListener('keydown', function(e){ if (e.key === 'Escape' && !asli() && terbuka()) tutup(); });
  function saatLebar(){
    if (asli() || !lebar.matches) return;
    semua(function(e){ e.removeAttribute(M); e.removeAttribute(T); }); var s = laci(); if (s) lepas(s);
  }
  if (lebar.addEventListener) lebar.addEventListener('change', saatLebar); else if (lebar.addListener) lebar.addListener(saatLebar);
})();
"""
}
