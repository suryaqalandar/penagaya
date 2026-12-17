package com.penagaya.util

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

internal object PenaPissBook {
    private const val FILE = "piss-ktb-2015.sqlite"
    private const val DIGEST = "d7033d001c920f71f454ad91ebeac4661be23cc2132ee01f9aafaadda9fd5a16"
    private fun book(context: Context) = File(context.noBackupFilesDir, FILE)

    suspend fun install(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val target = book(context)
        val tmp = File.createTempFile("piss-", ".tmp", target.parentFile)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                tmp.outputStream().use { out ->
                    val buffer = ByteArray(32768)
                    var size = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        size += n
                        require(size <= 16L * 1024 * 1024)
                        digest.update(buffer, 0, n)
                        out.write(buffer, 0, n)
                    }
                }
            }
            require(digest.digest().joinToString("") { "%02x".format(it) } == DIGEST)
            android.system.Os.rename(tmp.path, target.path)
        } finally {
            tmp.delete()
        }
    }

    suspend fun search(context: Context, phrases: List<String>): List<PenaAiPiss.Article> = withContext(Dispatchers.IO) {
        val file = book(context)
        val wanted = phrases.map { PenaAiPiss.terms(it).take(4) }.filter { it.isNotEmpty() }.distinct()
        if (!file.isFile || wanted.isEmpty()) return@withContext emptyList()
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS).use { db ->
            val catalog = mutableListOf<PenaAiPiss.Entry>()
            db.rawQuery("SELECT id,title,url FROM entries", null).use { c ->
                while (c.moveToNext()) catalog.add(PenaAiPiss.Entry(c.getString(0), c.getString(1), c.getString(2), emptyList()))
            }
            PenaAiPiss.pick(catalog, wanted, 2).mapNotNull { entry ->
                db.rawQuery("SELECT page,last_page,substr(answer,1,2800) FROM entries WHERE id=?", arrayOf(entry.id)).use row@{ c ->
                    if (!c.moveToFirst() || PenaAiPiss.bannedLatin(c.getString(2))) return@row null
                    val first = c.getInt(0)
                    val last = c.getInt(1)
                    val pages = if (first == last) first.toString() else "$first–$last"
                    PenaAiPiss.Article("Kumpulan Tanya-Jawab Keagamaan (2015), hlm. $pages · ${entry.title}",
                        entry.url, c.getString(2), emptyList())
                }
            }
        }
    }
}
