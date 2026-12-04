package cl.duoc.zaror.data.remoto

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Endpoints del microservicio de finanzas (Spring Boot). */
interface FinanzasApi {

    @GET("api/movimientos")
    suspend fun listar(): List<MovimientoDto>

    @POST("api/movimientos")
    suspend fun crear(@Body movimiento: MovimientoDto): MovimientoDto

    companion object {
        /** La dirección la elige el usuario, por eso el cliente se arma en cada sincronización. */
        fun crear(urlBase: String): FinanzasApi {
            val cliente = OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl(urlBase)
                .client(cliente)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(FinanzasApi::class.java)
        }
    }
}
