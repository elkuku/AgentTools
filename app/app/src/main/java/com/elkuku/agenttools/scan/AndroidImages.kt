package com.elkuku.agenttools.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.elkuku.agenttools.R
import com.elkuku.agenttools.data.CUSTOM_MEDALS
import com.elkuku.agenttools.data.CustomMedalSync
import com.elkuku.agenttools.data.CustomMedalTier
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream

/** Where the custom medal images are, in the assets. */
const val CUSTOM_MEDAL_ASSETS = "custom_medals"

/** Where the custom medal images the app downloaded are (CustomMedalSync), in its files. */
fun customMedalImageDirectory(context: Context) = File(context.filesDir, "custom_medals")

/** The names of the bundled custom medal images, without ".webp". */
fun bundledCustomMedalImages(context: Context): Set<String> =
    context.assets.list(CUSTOM_MEDAL_ASSETS).orEmpty().map { it.removeSuffix(".webp") }.toSet()

/** The image of that name ([CustomMedalTier.imageName]): bundled, else downloaded. */
fun openCustomMedalImage(context: Context, name: String): InputStream = try {
    context.assets.open("$CUSTOM_MEDAL_ASSETS/$name.webp")
} catch (_: FileNotFoundException) {
    CustomMedalSync.imageFile(customMedalImageDirectory(context), name).inputStream()
}

/** Other medals in the Ingress medal grid that look like custom medals: compared, never reported. */
private val OTHER_MEDALS = listOf(
    R.drawable.unique_badge_core,
    R.drawable.unique_badge_dual_core,
    R.drawable.unique_badge_core_year3,
    R.drawable.unique_badge_quad_core,
    R.drawable.unique_badge_penta_core,
    R.drawable.unique_badge_simulacrum,
)

fun Bitmap.toArgbImage(): ArgbImage {
    val pixels = IntArray(width * height)
    getPixels(pixels, 0, width, 0, 0, width, height)
    return ArgbImage(width, height, pixels)
}

/** Decodes an image (PNG, JPEG, WebP...), or null if it is none. */
fun decodeArgbImage(input: InputStream): ArgbImage? = BitmapFactory.decodeStream(input)?.let { bitmap ->
    bitmap.toArgbImage().also { bitmap.recycle() }
}

/** A scanner for all custom medal tiers. Decodes about 200 images: call once, off the main thread. */
fun loadMedalScanner(context: Context): MedalScanner {
    val customMedals = CUSTOM_MEDALS.flatMap { medal -> medal.tierOrNone.map { CustomMedalTier(medal, it) } }
        .map { tier ->
            val image = openCustomMedalImage(context, tier.imageName).use(::decodeArgbImage)
            Reference(tier, MedalFeatures.ofReference(checkNotNull(image) { tier.imageName })!!)
        }
    val others = OTHER_MEDALS.mapNotNull { id ->
        context.resources.openRawResource(id).use(::decodeArgbImage)
            ?.let(MedalFeatures::ofReference)
            ?.let { Reference(null, it) }
    }
    return MedalScanner(customMedals + others)
}
