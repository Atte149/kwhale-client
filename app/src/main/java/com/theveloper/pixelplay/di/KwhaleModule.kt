package com.theveloper.pixelplay.di

import com.theveloper.pixelplay.data.kwhale.KwhaleRepository
import com.theveloper.pixelplay.data.network.kwhale.KwhaleApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import timber.log.Timber
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class KwhaleRetrofit

/**
 * Interceptor that rewrites the request host to the KWhale server URL.
 * The base URL in Retrofit is a placeholder (localhost); this interceptor
 * replaces it with the actual server URL stored in KwhaleRepository's
 * SharedPreferences at runtime.
 */
class KwhaleUrlInterceptor(
    private val prefs: android.content.SharedPreferences
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val baseUrl = prefs.getString("base_url", null)

        if (baseUrl.isNullOrBlank()) {
            return chain.proceed(original)
        }

        val targetHost = try {
            baseUrl.trimEnd('/').toHttpUrl()
        } catch (e: Exception) {
            Timber.w(e, "KwhaleUrlInterceptor: invalid base_url=$baseUrl")
            return chain.proceed(original)
        }

        val newUrl = original.url.newBuilder()
            .scheme(targetHost.scheme)
            .host(targetHost.host)
            .port(targetHost.port)
            .build()

        val token = prefs.getString("token", null)
        val isLoginRequest = original.url.encodedPath.endsWith("api/auth/login")
        val newRequest = original.newBuilder()
            .url(newUrl)
            .apply {
                if (!token.isNullOrBlank() && !isLoginRequest && original.header("Authorization") == null) {
                    header("Authorization", "Bearer $token")
                }
            }
            .build()

        return chain.proceed(newRequest)
    }
}

@Module
@InstallIn(SingletonComponent::class)
object KwhaleModule {

    @Provides
    @Singleton
    @KwhaleRetrofit
    fun provideKwhaleRetrofit(
        baseOkHttpClient: OkHttpClient,
        @ApplicationContext context: android.content.Context
    ): Retrofit {
        val prefs = context.getSharedPreferences("kwhale_prefs_plain", android.content.Context.MODE_PRIVATE)

        val kwhaleClient = baseOkHttpClient.newBuilder()
            .addInterceptor(KwhaleUrlInterceptor(prefs))
            .build()

        return Retrofit.Builder()
            .baseUrl("http://localhost:19000/")
            .client(kwhaleClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideKwhaleApiService(@KwhaleRetrofit retrofit: Retrofit): KwhaleApiService {
        return retrofit.create(KwhaleApiService::class.java)
    }
}
