package cl.duoc.zaror.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Ingreso o gasto de la Junta de Vecinos. Los montos son ficticios, en pesos chilenos. */
@Entity(tableName = "movimientos")
data class Movimiento(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val tipo: TipoMovimiento,
    val concepto: String,
    val monto: Int,
    val fecha: String,        // formato AAAA-MM-DD
    val comprobante: String? = null   // nombre del archivo de la foto (null = sin comprobante)
)
