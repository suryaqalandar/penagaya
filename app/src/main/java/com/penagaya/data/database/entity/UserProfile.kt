package com.penagaya.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val nip: String,
    val position: String,
    val rank: String,
    val group: String,
    val pejabatKuaName: String = "",
    val pejabatKuaNip: String = "",
    val pejabatKuaJabatan: String = "",
    val lokasi: String = "",
    val penyuluhName: String = "",
    val penyuluhNip: String = "",
    val jabatanPegawai: String = ""
)