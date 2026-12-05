package com.eujc.cantiques.core.data

import okhttp3.Dns
import okhttp3.OkHttpClient
import java.net.InetAddress
import java.util.concurrent.TimeUnit

class RotatingDns(private val shiftOffset: Int) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        val all = Dns.SYSTEM.lookup(hostname)
        if (all.size <= 1 || shiftOffset == 0) return all
        val shift = ((shiftOffset % all.size) + all.size) % all.size
        return all.drop(shift) + all.take(shift)
    }
}

object CantiquesHttpClient {
    val baseClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(45, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    val media3Client: OkHttpClient by lazy {
        baseClient.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS)
            .build()
    }

    fun clientForAttempt(
        attempt: Int,
        connectTimeoutSec: Long = 15L,
        readTimeoutSec: Long = 20L,
        callTimeoutSec: Long = 45L,
    ): OkHttpClient {
        val builder = baseClient.newBuilder()
            .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
            .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
            .callTimeout(callTimeoutSec, TimeUnit.SECONDS)
        if (attempt > 0) {
            builder.dns(RotatingDns(attempt))
        }
        return builder.build()
    }
}
