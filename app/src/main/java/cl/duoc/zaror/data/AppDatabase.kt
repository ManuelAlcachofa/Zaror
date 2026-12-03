package cl.duoc.zaror.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.Reserva
import cl.duoc.zaror.model.Usuario

@Database(
    entities = [Usuario::class, Reserva::class, Movimiento::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDao
    abstract fun reservaDao(): ReservaDao
    abstract fun movimientoDao(): MovimientoDao

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null

        private val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE movimientos ADD COLUMN comprobante TEXT")
            }
        }

        fun obtener(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "zaror.db"
                )
                    // 3 -> 4 conserva los datos (solo agrega la columna del comprobante).
                    .addMigrations(MIGRACION_3_4)
                    // Cualquier otra subida de versión recrea la base (las tablas quedan vacías).
                    .fallbackToDestructiveMigration()
                    .addCallback(DatosIniciales)
                    .build()
                    .also { instancia = it }
            }
    }

    /**
     * Carga datos FICTICIOS de ejemplo cuando no existe ninguna cuenta de directiva.
     * Se hace en onOpen (y no en onCreate) porque onCreate no se ejecuta cuando Room
     * recrea las tablas por una migración destructiva. Como la app no permite eliminar
     * ni degradar a la última directiva, en una base sana esta carga ocurre una sola vez.
     */
    private object DatosIniciales : Callback() {

        override fun onOpen(db: SupportSQLiteDatabase) {
            val sinDirectiva = db.query("SELECT COUNT(*) FROM usuarios WHERE rol = 'DIRECTIVA'").use {
                it.moveToFirst() && it.getInt(0) == 0
            }
            if (sinDirectiva) cargarDatosDeEjemplo(db)
        }

        private fun cargarDatosDeEjemplo(db: SupportSQLiteDatabase) {
            // OR REPLACE: si alguien registró antes un usuario con el mismo nombre, se reemplaza.
            db.execSQL(
                "INSERT OR REPLACE INTO usuarios (nombreUsuario, clave, nombre, rol) VALUES " +
                    "('vecina1', '1234', 'Vecina Demo 1', 'VECINO'), " +
                    "('vecino2', '1234', 'Vecino Demo 2', 'VECINO'), " +
                    "('secretaria', '1234', 'Secretaría Demo', 'DIRECTIVA'), " +
                    "('tesorero', '1234', 'Tesorería Demo', 'TESORERIA')"
            )
            // Los ids se buscan por nombre de usuario, porque pueden no ser 1 y 2.
            db.execSQL(
                "INSERT INTO reservas (usuarioId, vecino, fecha, horaInicio, horaFin, motivo, estado) VALUES " +
                    "((SELECT id FROM usuarios WHERE nombreUsuario = 'vecina1'), " +
                    "'Vecina Demo 1', '2026-12-05', '15:00', '20:00', 'Cumpleaños', 'CONFIRMADA'), " +
                    "((SELECT id FROM usuarios WHERE nombreUsuario = 'vecino2'), " +
                    "'Vecino Demo 2', '2026-12-12', '10:00', '14:00', 'Reunión de comité', 'PENDIENTE')"
            )
            db.execSQL(
                "INSERT INTO movimientos (tipo, concepto, monto, fecha) VALUES " +
                    "('INGRESO', 'Arriendo sede 05-12', 40000, '2026-12-05'), " +
                    "('GASTO', 'Cuenta de luz', 18500, '2026-11-03'), " +
                    "('GASTO', 'Cuenta de agua', 12300, '2026-11-04')"
            )
        }
    }
}
