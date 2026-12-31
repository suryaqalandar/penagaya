package com.penagaya.util

import com.sun.net.httpserver.HttpServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.File
import java.net.InetSocketAddress
import java.security.MessageDigest

/** Unduhan pembaruan lewat server tiruan: utuh, diteruskan sesudah terputus, dan menolak berkas rusak. */
class UnduhPembaruanTest {
    private val isi = ByteArray(700_000) { (it * 31 % 251).toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(isi).joinToString("") { "%02x".format(it) }
    private lateinit var server: HttpServer
    private val permintaan = mutableListOf<String?>()
    private var putusDi = -1
    private var dukungLanjut = true
    private val f: File = File.createTempFile("apk", ".part").apply { delete() }

    @Before fun nyalakan() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/lama") { it.responseHeaders.add("Location", "/apk"); it.sendResponseHeaders(302, -1); it.close() }
            createContext("/apk") { x ->
                val r = x.requestHeaders.getFirst("Range"); permintaan += r
                val mulai = if (dukungLanjut) r?.removePrefix("bytes=")?.removeSuffix("-")?.toInt() ?: 0 else 0
                x.sendResponseHeaders(if (mulai > 0) 206 else 200, (isi.size - mulai).toLong())
                val akhir = if (putusDi > 0) putusDi else isi.size
                try { x.responseBody.write(isi, mulai, akhir - mulai); x.responseBody.flush() } finally { runCatching { x.close() } }
            }
            start()
        }
    }
    @After fun matikan() { server.stop(0); f.delete() }
    private fun alamat(p: String = "/lama") = "http://127.0.0.1:${server.address.port}$p"

    @Test fun terunduhUtuhLewatPengalihan() {
        val kabar = mutableListOf<Pair<Long, Long>>()
        UnduhPembaruan.ambil(alamat(), f, isi.size.toLong()) { a, b -> kabar += a to b }
        assertArrayEquals(isi, f.readBytes()); assertEquals(isi.size.toLong() to isi.size.toLong(), kabar.last())
        assertTrue(UnduhPembaruan.utuh(f, isi.size.toLong(), sha)); assertTrue(UnduhPembaruan.utuh(f, isi.size.toLong(), ""))
    }

    @Test fun terputusLaluDiteruskan() {
        putusDi = 300_000
        assertThrows(java.io.IOException::class.java) { UnduhPembaruan.ambil(alamat("/apk"), f, isi.size.toLong()) { _, _ -> } }
        val ada = f.length(); assertTrue(ada in 1..300_000)
        putusDi = -1; UnduhPembaruan.ambil(alamat("/apk"), f, isi.size.toLong()) { _, _ -> }
        assertEquals("bytes=$ada-", permintaan.last()); assertArrayEquals(isi, f.readBytes())
    }

    @Test fun serverTanpaLanjutanMengulangDariAwal() {
        f.writeBytes(isi.copyOf(1000)); dukungLanjut = false
        UnduhPembaruan.ambil(alamat("/apk"), f, isi.size.toLong()) { _, _ -> }
        assertArrayEquals(isi, f.readBytes())
    }

    @Test fun berkasRusakDitolak() {
        f.writeBytes(isi.copyOf().also { it[5] = 0x7f }); assertFalse(UnduhPembaruan.utuh(f, isi.size.toLong(), sha))
        f.writeBytes(isi.copyOf(10)); assertFalse(UnduhPembaruan.utuh(f, isi.size.toLong(), sha))
    }
}
