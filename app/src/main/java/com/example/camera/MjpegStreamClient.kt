package com.example.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

class MjpegStreamClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    suspend fun probeIpWebcamLoopback(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress("127.0.0.1", 8080), 300)
                true
            }
        }.getOrDefault(false)
    }

    suspend fun testStreamEndpoint(url: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("HTTP ${resp.code}: ${resp.message}")
                }
                val contentType = resp.header("Content-Type") ?: "stream"
                "Connected ($contentType)"
            }
        }
    }

    fun streamFrames(url: String): Flow<Bitmap> = flow {
        val req = Request.Builder().url(url).build()
        client.newCall(req).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Stream returned HTTP ${response.code}")
            }
            val input = response.body?.byteStream() ?: throw IllegalStateException("Empty stream body")
            val buffer = ByteArray(16 * 1024)
            val frameBuffer = ByteArrayOutputStream(64 * 1024)
            var inJpeg = false
            var prevByte = -1

            while (currentCoroutineContext().isActive) {
                val read = input.read(buffer)
                if (read <= 0) break
                for (i in 0 until read) {
                    val b = buffer[i].toInt() and 0xFF
                    if (!inJpeg) {
                        if (prevByte == 0xFF && b == 0xD8) {
                            frameBuffer.reset()
                            frameBuffer.write(0xFF)
                            frameBuffer.write(0xD8)
                            inJpeg = true
                        }
                    } else {
                        frameBuffer.write(b)
                        if (prevByte == 0xFF && b == 0xD9) {
                            val bytes = frameBuffer.toByteArray()
                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bmp != null) {
                                emit(bmp)
                            }
                            inJpeg = false
                        }
                    }
                    prevByte = b
                }
            }
        }
    }.flowOn(Dispatchers.IO)
}
