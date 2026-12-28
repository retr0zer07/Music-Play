package com.spheremusic.app.data

import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioDownloadTest {
    private val audio = ByteArray(200_000) { (it * 31).toByte() }
    private val target = File.createTempFile("sphere", ".part")
    private val requests = CopyOnWriteArrayList<List<String>>()
    private val server = ServerSocket(0, 50, InetAddress.getLoopbackAddress())

    @After
    fun cleanUp() {
        server.close()
        target.delete()
    }

    @Test
    fun resumesAfterTheConnectionDrops() {
        serve(
            response("200 OK", audio.size, audio.copyOf(80_000), "ETag: \"v1\""),
            { request ->
                val from = request.first { it.startsWith("Range:") }.substringAfter("bytes=").substringBefore('-').toInt()
                response(
                    "206 Partial Content", audio.size - from, audio.copyOfRange(from, audio.size),
                    "ETag: \"v1\"", "Content-Range: bytes $from-${audio.size - 1}/${audio.size}",
                )(request)
            },
        )

        assertEquals(AudioFormat.MP3, download())
        assertArrayEquals(audio, target.readBytes())
        assertTrue(requests[1].contains("If-Range: \"v1\""))
    }

    @Test
    fun restartsWhenTheFileChangedOrCannotBeResumed() {
        val updated = audio.reversedArray()
        serve(
            response("200 OK", audio.size, audio.copyOf(80_000), "ETag: \"v1\""),
            response("200 OK", updated.size, updated, "ETag: \"v2\""),
        )

        download()
        assertArrayEquals(updated, target.readBytes())
    }

    @Test
    fun failsInsteadOfKeepingTruncatedAudio() {
        serve(*Array(6) { response("200 OK", audio.size, audio.copyOf(1_000)) })

        assertThrows(IOException::class.java) { download() }
        assertEquals(6, requests.size)
    }

    @Test
    fun doesNotRetryMissingFilesOrWebPages() {
        serve(
            response("404 Not Found", 0, ByteArray(0)),
            response("200 OK", 6, "<html>".toByteArray(), type = "text/html"),
        )

        assertThrows(PermanentDownloadException::class.java) { download() }
        assertThrows(PermanentDownloadException::class.java) { download() }
        assertEquals(2, requests.size)
    }

    @Test
    fun recognizesAudioButNotPlaylists() {
        assertEquals(AudioFormat.FLAC, AudioFormat.resolve("audio/x-flac; charset=binary", "/stream/1"))
        assertEquals(AudioFormat.OGG, AudioFormat.resolve("application/octet-stream", "/a/b.OGG"))
        assertNull(AudioFormat.resolve("audio/mpegurl", "/a/list.mp3"))
        assertNull(AudioFormat.resolve(null, "/a/file"))
    }

    @Test
    fun writesReadableId3Tag() {
        val cover = byteArrayOf(0xff.toByte(), 0xd8.toByte(), 1, 2)
        val tag = Id3Tag.build("Canción ñ", "Ana", "", cover)
        target.writeBytes(audio)
        assertFalse(Id3Tag.isPresent(target))
        target.writeBytes(tag + audio)
        assertTrue(Id3Tag.isPresent(target))

        val declared = tag.slice(6..9).fold(0) { size, byte -> (size shl 7) or byte.toInt() }
        assertEquals(tag.size - 10, declared)
        val text = "Canción ñ".toByteArray(Charsets.UTF_16LE)
        assertArrayEquals(text, tag.copyOfRange(10 + 10 + 3, 10 + 10 + 3 + text.size))
        assertArrayEquals(cover, tag.copyOfRange(tag.size - cover.size, tag.size))
    }

    @Test
    fun buildsSafeFileNames() {
        assertEquals("AC DC - Qué? no".replace("?", ""), audioFileName("AC/DC", "Qué no..."))
        assertEquals("Audio", audioFileName("", "///"))
    }

    private fun download(): AudioFormat = runBlocking {
        ResumableDownload("http://127.0.0.1:${server.localPort}/song", target, retryDelayMs = 1).run { _, _ -> }
    }

    private fun serve(vararg responses: (List<String>) -> ByteArray) {
        thread(isDaemon = true) {
            for (respond in responses) {
                val socket = try { server.accept() } catch (_: IOException) { return@thread }
                socket.use {
                    val request = it.getInputStream().bufferedReader().lineSequence().takeWhile(String::isNotEmpty).toList()
                    requests += request
                    it.getOutputStream().apply { write(respond(request)); flush() }
                }
            }
        }
    }

    private fun response(
        status: String, length: Int, body: ByteArray, vararg headers: String, type: String = "audio/mpeg",
    ): (List<String>) -> ByteArray = {
        val head = listOf("HTTP/1.1 $status", "Content-Type: $type", "Content-Length: $length", "Connection: close") + headers
        (head.joinToString("\r\n") + "\r\n\r\n").toByteArray() + body
    }
}
