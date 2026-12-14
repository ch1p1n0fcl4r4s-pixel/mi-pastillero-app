package mx.tecnm.mipastillero.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Base de datos local. Todo se guarda en el teléfono, así la app funciona
 * igual con o sin internet.
 */
class PastilleroDbHelper(context: Context) :
    SQLiteOpenHelper(context, NOMBRE_BD, null, VERSION_BD) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        // necesario para que el ON DELETE CASCADE funcione
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $T_MEDICAMENTOS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL,
                dosis TEXT NOT NULL,
                notas TEXT NOT NULL DEFAULT '',
                horarios TEXT NOT NULL,
                existencias INTEGER,
                activo INTEGER NOT NULL DEFAULT 1,
                creado TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE $T_TOMAS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                medicamento_id INTEGER NOT NULL
                    REFERENCES $T_MEDICAMENTOS(id) ON DELETE CASCADE,
                fecha TEXT NOT NULL,
                hora TEXT NOT NULL,
                estado TEXT NOT NULL,
                UNIQUE (medicamento_id, fecha, hora)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_tomas_fecha ON $T_TOMAS(fecha)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Solo existe la versión 1. Cuando cambie el esquema, aquí van las migraciones.
    }

    companion object {
        const val NOMBRE_BD = "pastillero.db"
        const val VERSION_BD = 1
        const val T_MEDICAMENTOS = "medicamentos"
        const val T_TOMAS = "tomas"
    }
}
