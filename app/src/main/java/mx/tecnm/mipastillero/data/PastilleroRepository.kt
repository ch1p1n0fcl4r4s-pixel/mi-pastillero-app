package mx.tecnm.mipastillero.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mx.tecnm.mipastillero.data.PastilleroDbHelper.Companion.T_MEDICAMENTOS
import mx.tecnm.mipastillero.data.PastilleroDbHelper.Companion.T_TOMAS
import mx.tecnm.mipastillero.util.PlanDeTomas
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Único punto de acceso a los datos. Los ViewModels y los receivers
 * no tocan SQLite directamente, solo hablan con esta clase.
 */
class PastilleroRepository private constructor(context: Context) {

    private val dbHelper = PastilleroDbHelper(context.applicationContext)

    // ---------- Medicamentos ----------

    suspend fun obtenerMedicamentos(): List<Medicamento> = withContext(Dispatchers.IO) {
        dbHelper.readableDatabase
            .query(T_MEDICAMENTOS, null, null, null, null, null, "nombre COLLATE NOCASE")
            .use { cursor ->
                val lista = mutableListOf<Medicamento>()
                while (cursor.moveToNext()) lista.add(cursor.aMedicamento())
                lista
            }
    }

    suspend fun obtenerMedicamento(id: Long): Medicamento? = withContext(Dispatchers.IO) {
        dbHelper.readableDatabase
            .query(T_MEDICAMENTOS, null, "id = ?", arrayOf(id.toString()), null, null, null)
            .use { cursor -> if (cursor.moveToFirst()) cursor.aMedicamento() else null }
    }

    /** Inserta si el id es 0, si no actualiza. Regresa el id del medicamento. */
    suspend fun guardar(med: Medicamento): Long = withContext(Dispatchers.IO) {
        val valores = ContentValues().apply {
            put("nombre", med.nombre.trim())
            put("dosis", med.dosis.trim())
            put("notas", med.notas.trim())
            put("horarios", PlanDeTomas.horariosATexto(med.horarios))
            if (med.existencias == null) putNull("existencias") else put("existencias", med.existencias)
            put("activo", if (med.activo) 1 else 0)
        }
        val db = dbHelper.writableDatabase
        if (med.id == 0L) {
            valores.put("creado", med.creado.toString())
            db.insertOrThrow(T_MEDICAMENTOS, null, valores)
        } else {
            db.update(T_MEDICAMENTOS, valores, "id = ?", arrayOf(med.id.toString()))
            med.id
        }
    }

    suspend fun eliminar(id: Long) = withContext(Dispatchers.IO) {
        dbHelper.writableDatabase.delete(T_MEDICAMENTOS, "id = ?", arrayOf(id.toString()))
        Unit
    }

    // ---------- Tomas ----------

    suspend fun estadoDeToma(medId: Long, fecha: LocalDate, hora: LocalTime): EstadoToma? =
        withContext(Dispatchers.IO) {
            leerEstado(dbHelper.readableDatabase, medId, fecha, hora)
        }

    /**
     * Guarda que una toma se tomó u omitió. Si se marca como tomada,
     * descuenta una pastilla de las existencias (solo la primera vez).
     */
    suspend fun registrarToma(medId: Long, fecha: LocalDate, hora: LocalTime, estado: EstadoToma) =
        withContext(Dispatchers.IO) {
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                val anterior = leerEstado(db, medId, fecha, hora)
                val valores = ContentValues().apply {
                    put("medicamento_id", medId)
                    put("fecha", fecha.toString())
                    put("hora", PlanDeTomas.horaATexto(hora))
                    put("estado", estado.name)
                }
                db.insertWithOnConflict(T_TOMAS, null, valores, SQLiteDatabase.CONFLICT_REPLACE)

                if (estado == EstadoToma.TOMADA && anterior != EstadoToma.TOMADA) {
                    ajustarExistencias(db, medId, -1)
                } else if (anterior == EstadoToma.TOMADA && estado != EstadoToma.TOMADA) {
                    ajustarExistencias(db, medId, +1)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

    /** Borra el registro de una toma (botón "Deshacer"). */
    suspend fun deshacerToma(medId: Long, fecha: LocalDate, hora: LocalTime) =
        withContext(Dispatchers.IO) {
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                val anterior = leerEstado(db, medId, fecha, hora)
                db.delete(
                    T_TOMAS,
                    "medicamento_id = ? AND fecha = ? AND hora = ?",
                    arrayOf(medId.toString(), fecha.toString(), PlanDeTomas.horaATexto(hora))
                )
                if (anterior == EstadoToma.TOMADA) ajustarExistencias(db, medId, +1)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

    suspend fun tomasDelDia(fecha: LocalDate): List<TomaDelDia> {
        val meds = obtenerMedicamentos()
        val registros = registrosDeFecha(fecha)
        return PlanDeTomas.tomasDelDia(fecha, meds, registros, LocalDateTime.now())
    }

    /** Resumen de los últimos [dias] días, del más reciente al más antiguo. */
    suspend fun resumenUltimosDias(dias: Int): List<ResumenDia> {
        val meds = obtenerMedicamentos()
        val hoy = LocalDate.now()
        val ahora = LocalDateTime.now()
        return (0 until dias).map { atras ->
            val fecha = hoy.minusDays(atras.toLong())
            PlanDeTomas.resumirDia(fecha, meds, registrosDeFecha(fecha), ahora)
        }
    }

    // ---------- Auxiliares ----------

    private suspend fun registrosDeFecha(fecha: LocalDate): Map<Pair<Long, LocalTime>, EstadoToma> =
        withContext(Dispatchers.IO) {
            dbHelper.readableDatabase.query(
                T_TOMAS, arrayOf("medicamento_id", "hora", "estado"),
                "fecha = ?", arrayOf(fecha.toString()), null, null, null
            ).use { c ->
                val mapa = mutableMapOf<Pair<Long, LocalTime>, EstadoToma>()
                while (c.moveToNext()) {
                    val clave = c.getLong(0) to PlanDeTomas.textoAHora(c.getString(1))
                    mapa[clave] = EstadoToma.valueOf(c.getString(2))
                }
                mapa
            }
        }

    private fun leerEstado(db: SQLiteDatabase, medId: Long, fecha: LocalDate, hora: LocalTime): EstadoToma? =
        db.query(
            T_TOMAS, arrayOf("estado"),
            "medicamento_id = ? AND fecha = ? AND hora = ?",
            arrayOf(medId.toString(), fecha.toString(), PlanDeTomas.horaATexto(hora)),
            null, null, null
        ).use { c -> if (c.moveToFirst()) EstadoToma.valueOf(c.getString(0)) else null }

    private fun ajustarExistencias(db: SQLiteDatabase, medId: Long, cambio: Int) {
        // MAX(..., 0) para no quedar en negativo; si existencias es NULL se queda en NULL
        db.execSQL(
            "UPDATE $T_MEDICAMENTOS SET existencias = MAX(existencias + ?, 0) " +
                "WHERE id = ? AND existencias IS NOT NULL",
            arrayOf<Any>(cambio, medId)
        )
    }

    private fun Cursor.aMedicamento(): Medicamento {
        val colExistencias = getColumnIndexOrThrow("existencias")
        return Medicamento(
            id = getLong(getColumnIndexOrThrow("id")),
            nombre = getString(getColumnIndexOrThrow("nombre")),
            dosis = getString(getColumnIndexOrThrow("dosis")),
            notas = getString(getColumnIndexOrThrow("notas")) ?: "",
            horarios = PlanDeTomas.textoAHorarios(getString(getColumnIndexOrThrow("horarios"))),
            existencias = if (isNull(colExistencias)) null else getInt(colExistencias),
            activo = getInt(getColumnIndexOrThrow("activo")) == 1,
            creado = LocalDateTime.parse(getString(getColumnIndexOrThrow("creado")))
        )
    }

    companion object {
        @Volatile
        private var instancia: PastilleroRepository? = null

        fun get(context: Context): PastilleroRepository =
            instancia ?: synchronized(this) {
                instancia ?: PastilleroRepository(context).also { instancia = it }
            }
    }
}
