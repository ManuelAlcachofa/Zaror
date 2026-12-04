package cl.duoc.zaror.data.remoto

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

/** API pública y gratuita con los indicadores económicos de Chile. */
interface MindicadorApi {
    @GET("api")
    suspend fun obtener(): RespuestaIndicadoresDto
}

/** Cliente Retrofit único para toda la app. */
object ClienteApi {

    val mindicador: MindicadorApi by lazy {
        val cliente = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://mindicador.cl/")
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MindicadorApi::class.java)
    }
}
