package com.shadow.storyvault.data.local

import android.database.CursorWindow
import android.database.sqlite.SQLiteCursor
import android.os.CancellationSignal
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.SupportSQLiteQuery
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory

/**
 * Android lee cada fila a través de una ventana de 2 MB y falla si no cabe. Quien pegue una novela
 * entera en un acontecimiento o una nota no podría volver a abrir su historia. Aquí la ventana es
 * mayor; el sistema solo reserva lo que cada consulta llena.
 */
class WideCursorFactory(
    private val inner: SupportSQLiteOpenHelper.Factory = FrameworkSQLiteOpenHelperFactory()
) : SupportSQLiteOpenHelper.Factory {
    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper =
        Helper(inner.create(configuration))

    private class Helper(private val helper: SupportSQLiteOpenHelper) : SupportSQLiteOpenHelper by helper {
        private var last: Database? = null

        override val writableDatabase get() = wrap(helper.writableDatabase)
        override val readableDatabase get() = wrap(helper.readableDatabase)

        // La misma base, el mismo envoltorio: Room compara instancias.
        @Synchronized
        private fun wrap(db: SupportSQLiteDatabase): SupportSQLiteDatabase =
            last?.takeIf { it.db === db } ?: Database(db).also { last = it }
    }

    private class Database(val db: SupportSQLiteDatabase) : SupportSQLiteDatabase by db {
        override fun query(query: String) = db.query(query).widen()
        override fun query(query: String, bindArgs: Array<out Any?>) = db.query(query, bindArgs).widen()
        override fun query(query: SupportSQLiteQuery) = db.query(query).widen()
        override fun query(query: SupportSQLiteQuery, cancellationSignal: CancellationSignal?) =
            db.query(query, cancellationSignal).widen()

        private fun <C : android.database.Cursor> C.widen(): C = apply {
            if (this is SQLiteCursor) window = CursorWindow("storyvault", WINDOW_BYTES)
        }
    }

    private companion object {
        const val WINDOW_BYTES = 24L * 1024 * 1024
    }
}
