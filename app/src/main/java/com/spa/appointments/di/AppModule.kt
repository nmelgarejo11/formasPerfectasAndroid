package com.spa.appointments.di

import android.content.Context
import com.spa.appointments.core.security.TokenStorage
import com.spa.appointments.data.remote.ApiService
import com.spa.appointments.data.remote.AuthApiService
import com.spa.appointments.data.remote.AuthInterceptor
import com.spa.appointments.data.remote.TokenAuthenticator
import com.squareup.moshi.Moshi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Singleton
import javax.inject.Named
import com.spa.appointments.BuildConfig
import com.spa.appointments.data.repository.FinancieroRepositoryImpl
import com.spa.appointments.data.repository.GastoRepositoryImpl
import com.spa.appointments.data.repository.MetodoPagoRepositoryImpl
import com.spa.appointments.data.repository.TemaRepositoryImpl
import com.spa.appointments.domain.repository.AdministracionRepository
import com.spa.appointments.domain.repository.AdministracionRepositoryImpl
import com.spa.appointments.domain.repository.FinancieroRepository
import com.spa.appointments.domain.repository.GastoRepository
import com.spa.appointments.domain.repository.MetodoPagoRepository
import com.spa.appointments.domain.repository.TemaRepository

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    private const val BASE_URL = BuildConfig.BASE_URL

    // ---------- Moshi ----------
    @Provides
    @Singleton
    fun provideMoshi(): Moshi =
        Moshi.Builder()
            .add(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()

    // ---------- Coroutine Dispatcher ----------
    @Provides
    @Singleton
    fun provideIoDispatcher(): kotlinx.coroutines.CoroutineDispatcher =
        kotlinx.coroutines.Dispatchers.IO

    // ---------- Token Storage ----------
    @Provides
    @Singleton
    fun provideTokenStorage(
        @ApplicationContext context: Context
    ): TokenStorage = TokenStorage(context)

    // ---------- OkHttp SIN Auth (Login / Refresh) ----------
    @Provides
    @Singleton
    @Named("noAuth")
    fun provideNoAuthOkHttp(): OkHttpClient =
        OkHttpClient.Builder()
            // Timeouts explícitos: el refresh corre bloqueante dentro del Authenticator
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
            .writeTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
            .build()

    // ---------- Auth API ----------
    @Provides
    @Singleton
    fun provideAuthApi(
        @Named("noAuth") okHttp: OkHttpClient,
        moshi: Moshi
    ): AuthApiService =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AuthApiService::class.java)

    // ---------- OkHttp CON Auth ----------
    @Provides
    @Singleton
    fun provideAuthOkHttp(
        tokenStorage: TokenStorage,
        authApi: AuthApiService
    ): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStorage))
            .authenticator(TokenAuthenticator(authApi, tokenStorage))
            .build()

    // ---------- API protegida ----------
    @Provides
    @Singleton
    fun provideApi(
        okHttp: OkHttpClient,
        moshi: Moshi
    ): ApiService =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ApiService::class.java)

    // API pública (sin token) — para contacto y otros endpoints públicos
    @Provides
    @Singleton
    @Named("publicApi")
    fun providePublicApi(
        @Named("noAuth") okHttp: OkHttpClient,
        moshi: Moshi
    ): ApiService =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ApiService::class.java)

    // ---------- Gasto Repository ----------
    @Provides
    @Singleton
    fun provideGastoRepository(
        api: ApiService
    ): GastoRepository {
        return GastoRepositoryImpl(api)
    }

    @Provides @Singleton
    fun provideFinancieroRepository(api: ApiService): FinancieroRepository =
        FinancieroRepositoryImpl(api)

    @Provides
    @Singleton
    fun provideTemaRepository(
        api: ApiService
    ): TemaRepository {
        return TemaRepositoryImpl(api)
    }

    // ---------- MetodoPago Repository ----------
    @Provides
    @Singleton
    fun provideMetodoPagoRepository(
        api: ApiService
    ): MetodoPagoRepository {
        return MetodoPagoRepositoryImpl(api)
    }

    // core/di/AdministracionModule.kt
    @Module
    @InstallIn(SingletonComponent::class)
    object AdministracionModule {

        @Provides
        @Singleton
        fun provideAdministracionRepository(api: ApiService): AdministracionRepository =
            AdministracionRepositoryImpl(api)
    }
}
