package cl.duoc.zaror.data.remoto

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Endpoints del microservicio Spring Boot (repositorio backend_zaror). */
interface ServidorApi {

    @GET("api/usuarios")
    suspend fun listarUsuarios(): List<UsuarioDto>

    @POST("api/usuarios")
    suspend fun crearUsuario(@Body usuario: UsuarioDto): UsuarioDto

    @GET("api/reservas")
    suspend fun listarReservas(): List<ReservaDto>

    @POST("api/reservas")
    suspend fun crearReserva(@Body reserva: ReservaDto): ReservaDto

    @GET("api/movimientos")
    suspend fun listarMovimientos(): List<MovimientoDto>

    @POST("api/movimientos")
    suspend fun crearMovimiento(@Body movimiento: MovimientoDto): MovimientoDto

    companion object {
        /** La dirección la elige el usuario, por eso el cliente se arma en cada sincronización. */
        fun crear(urlBase: String): ServidorApi {
            val cliente = OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl(urlBase)
                .client(cliente)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ServidorApi::class.java)
        }
    }
}
