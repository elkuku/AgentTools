package com.elkuku.agenttools

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import com.elkuku.agenttools.scan.ArgbImage
import com.elkuku.agenttools.scan.decodeArgbImage

/** Ingress stats are a few KB; stop reading shared files well above that. */
private const val MAX_SHARED_BYTES = 256 * 1024

/**
 * Reads an ACTION_SEND intent: the text in EXTRA_TEXT, or else the file in EXTRA_STREAM.
 * Returns null for other intents or when nothing could be read. Blocking: call off the main thread.
 */
fun readSharedText(intent: Intent, resolver: ContentResolver): String? {
    if (intent.action != Intent.ACTION_SEND) return null

    val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        ?: IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let { readText(it, resolver) }

    return text?.takeIf { it.isNotBlank() }
}

/** The server takes files of up to 5 million characters. */
private const val MAX_IMPORT_BYTES = 5_000_000

/** The text of a file picked for the import; null when it cannot be read or is too big. Blocking: call off the main thread. */
fun readImportFile(uri: Uri, resolver: ContentResolver): String? = readText(uri, resolver, MAX_IMPORT_BYTES)?.removePrefix("\uFEFF")

private fun readText(uri: Uri, resolver: ContentResolver, maxBytes: Int = MAX_SHARED_BYTES): String? = try {
    resolver.openInputStream(uri)?.use { input ->
        val bytes = input.readNBytesCompat(maxBytes + 1)
        if (bytes.size > maxBytes) null else bytes.toString(Charsets.UTF_8)
    }
} catch (_: Exception) {
    // SecurityException (no read grant), FileNotFoundException, IOException
    null
}

/** InputStream.readNBytes needs API 33. */
private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    while (out.size() < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

/** Screenshots are a few MB; skip anything far bigger. */
private const val MAX_SHARED_IMAGE_BYTES = 30L * 1024 * 1024

/** Images shared with ACTION_SEND or ACTION_SEND_MULTIPLE. */
fun isSharedImages(intent: Intent): Boolean =
    (intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_SEND_MULTIPLE) &&
        intent.type?.startsWith("image/") == true

/** Decodes the shared images, skipping those that can't be read. Blocking: call off the main thread. */
fun readSharedImages(intent: Intent, resolver: ContentResolver): List<ArgbImage> {
    val uris = if (intent.action == Intent.ACTION_SEND_MULTIPLE) {
        IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
    } else {
        listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
    }
    return uris.mapNotNull { uri ->
        try {
            val size = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1
            if (size > MAX_SHARED_IMAGE_BYTES) null else resolver.openInputStream(uri)?.use(::decodeArgbImage)
        } catch (_: Exception) {
            // SecurityException (no read grant), FileNotFoundException, IOException
            null
        }
    }
}
