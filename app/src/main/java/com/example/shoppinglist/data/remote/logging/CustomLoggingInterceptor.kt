package com.example.shoppinglist.data.remote.logging

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.internal.platform.Platform
import okhttp3.internal.toLongOrDefault
import okio.Buffer
import okio.GzipSource
import java.io.EOFException
import java.io.IOException
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class CustomLoggingInterceptor(private val logger: (String) -> Unit) : Interceptor {
    @Volatile private var headersToRedact = setOf<String>()
    @Volatile private var level = Level.NONE



    enum class Level {
        NONE,
        BASIC,
        HEADERS,
        BODY
    }

    fun setLevel(level: Int) {
        this.level = when(level) {
            0 -> Level.NONE
            1 -> Level.BASIC
            2 -> Level.HEADERS
            3 -> Level.BODY
            else -> Level.NONE
        }
    }

    fun redactHeader(name: String) {
        headersToRedact = headersToRedact + name.lowercase()
    }

    @Throws(IOException::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        val level = this.level

        val request = chain.request()
        if (level == Level.NONE) {
            return chain.proceed(request)
        }

        val logBody = level == Level.BODY
        val logHeaders = level == Level.HEADERS || logBody

        val requestBody = request.body

        var connection = chain.connection()
        var requestStartMessage = (
                "--> ${request.method} ${request.url}"
                        + if (connection != null) " ${connection.protocol()}" else ""
                )

        if (!logHeaders && requestBody != null) {
            requestStartMessage += " (${requestBody.contentLength()}-byte body)"
        }
        logger(requestStartMessage)

        if (logHeaders) {
            if (requestBody != null) {

                requestBody.contentType()?.let {
                    logger("Content-Type: $it")
                }
                if (requestBody.contentLength() != -1L) {
                    logger("Content-Length: ${requestBody.contentLength()}")
                }
            }

            val headers = request.headers
            for (i in 0 until headers.size) {
                val name = headers.name(i)

                if (!"Content-Type".equals(name, ignoreCase = true) &&
                    !"Content-Length".equals(name, ignoreCase = true)) {
                    logHeader(headers, i)
                }
            }

            val log = if (logBody && requestBody != null) {
                val buffer = Buffer()
                requestBody.writeTo(buffer)

                val contentType = requestBody.contentType()
                val charset: Charset =
                    contentType?.charset(StandardCharsets.UTF_8) ?: StandardCharsets.UTF_8

                if (buffer.isProbablyUtf8()) {
                    logger(buffer.readString(charset))
                } else {
                    logger(
                        "binary "
                                + requestBody.contentLength()
                                + "-byte body omitted"
                    )
                }
            } else {

            }
        }

        val startNs = System.nanoTime()
        val response: Response
        try {
            response = chain.proceed(request)
        } catch (e: Exception) {
            logger("<-- HTTP FAILED: $e")
            throw e
        }

        val tookMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs)

        val responseBody = response.body!!
        val contentLength = responseBody.contentLength()
        val bodySize = if (contentLength != -1L) "$contentLength-byte" else "unknown-length"
        logger(
            "<-- ${response.code}${if (response.message.isEmpty()) "" else ' ' + response.message} ${
                response.request.url
            } (${tookMs}ms${if (bodySize != "") ", $bodySize body" else ""})"
        )

        if (logHeaders) {
            val headers = response.headers
            for (i in 0 until headers.size) {
                logHeader(headers, i)
            }

            if (logBody && Level.BODY == level) {
                val source = responseBody.source()
                source.request(Long.MAX_VALUE)
                var buffer = source.buffer

                var gzippedLength: Long? = null
                if ("gzip".equals(headers["Content-Encoding"], ignoreCase = true)) {
                    gzippedLength = buffer.size
                    GzipSource(buffer.clone()).use { gzippedResponseBody ->
                        buffer = Buffer()
                        buffer.writeAll(gzippedResponseBody)
                    }
                }

                val contentType = responseBody.contentType()
                val charset: Charset =
                    contentType?.charset(StandardCharsets.UTF_8) ?: StandardCharsets.UTF_8

                if (!buffer.isProbablyUtf8()) {
                    logger(
                        "<-- END HTTP (binary ${buffer.size}-byte body omitted)"
                    )
                    return response
                }

                if (contentLength != 0L) {
                    logger(buffer.clone().readString(charset))
                }

                if (gzippedLength != null) {
                    logger("<-- END HTTP (${buffer.size}-byte, $gzippedLength-gzipped-byte body)")
                } else {
                    logger("<-- END HTTP (${buffer.size}-byte body)")
                }
            }
        }

        return response
    }

    private fun logHeader(headers: okhttp3.Headers, i: Int) {
        val value = if (headers.name(i).lowercase() in headersToRedact) {
            "██"
        } else {
            headers.value(i)
        }
        logger(headers.name(i) + ": " + value)
    }

    private fun Buffer.isProbablyUtf8(): Boolean {
        try {
            val prefix = Buffer()
            val byteCount = size.coerceAtMost(64)
            copyTo(prefix, 0, byteCount)
            for (i in 0 until 16) {
                if (prefix.exhausted()) {
                    break
                }
                val codePoint = prefix.readUtf8CodePoint()
                if (Character.isISOControl(codePoint) && !Character.isWhitespace(codePoint)) {
                    return false
                }
            }
        } catch (_: EOFException) {

        }

        return true
    }
}