package com.sistema.sistematicket.model

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios")
data class Usuario(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val nombre: String,
    val correo: String,
    val clave: String,

    @ColumnInfo(defaultValue = "'SOLICITANTE'")
    val rol: String = "SOLICITANTE"
)
