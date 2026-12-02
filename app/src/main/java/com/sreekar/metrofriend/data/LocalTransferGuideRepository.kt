package com.sreekar.metrofriend.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import com.sreekar.metrofriend.stations.TransferKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max

class LocalTransferGuideRepository(context: Context) : TransferGuideRepository {
    private val appContext = context.applicationContext
    private val root = File(appContext.filesDir, "guides").apply { mkdirs() }
    private val photos = File(root, "photos").apply { mkdirs() }
    private val captures = File(root, "captures").apply { mkdirs() }
    private val dataFile = File(root, "guides.json")
    private val lock = Any()
    private val _guides = MutableStateFlow(load())
    override val guides: StateFlow<Map<String, List<GuideStep>>> = _guides.asStateFlow()

    override fun save(key: TransferKey, steps: List<GuideStep>) {
        synchronized(lock) {
            val updated = _guides.value.toMutableMap()
            if (steps.isEmpty()) updated.remove(key.id) else updated[key.id] = steps
            runCatching { dataFile.writeText(encode(updated)) }
            _guides.value = updated
            removeUnusedPhotos(updated)
        }
    }

    override fun newCaptureFile(): File = File(captures, "capture-${UUID.randomUUID()}.jpg")

    override suspend fun storePhoto(capture: File): String? = withContext(Dispatchers.IO) {
        try {
            if (capture.length() == 0L) return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(capture.path, bounds)
            val largest = max(bounds.outWidth, bounds.outHeight)
            if (largest <= 0) return@withContext null
            var sample = 1
            while (largest / (sample * 2) >= MAX_PHOTO_PX) sample *= 2
            val decoded = BitmapFactory.decodeFile(capture.path, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: return@withContext null
            val rotated = rotateForExif(decoded, capture)
            val scale = MAX_PHOTO_PX.toFloat() / max(rotated.width, rotated.height)
            val finalBitmap = if (scale < 1f) {
                rotated.scale((rotated.width * scale).toInt(), (rotated.height * scale).toInt())
            } else {
                rotated
            }
            val name = "step-${UUID.randomUUID()}.jpg"
            File(photos, name).outputStream().use { finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            name
        } finally {
            capture.delete()
        }
    }

    override fun photoFile(name: String): File = File(photos, name)

    override suspend fun export(): File = withContext(Dispatchers.IO) {
        val folder = File(appContext.cacheDir, "exports").apply { mkdirs() }
        folder.listFiles()?.forEach { it.delete() }
        val stamp = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.ENGLISH).format(Date())
        val zip = File(folder, "metrofriend-guides-$stamp.zip")
        val current = _guides.value
        ZipOutputStream(zip.outputStream()).use { out ->
            out.putNextEntry(ZipEntry("guides.json"))
            out.write(encode(current).toByteArray())
            out.closeEntry()
            current.values.flatten().mapNotNull { it.photo }.distinct().forEach { name ->
                val file = photoFile(name)
                if (file.exists()) {
                    out.putNextEntry(ZipEntry("photos/$name"))
                    file.inputStream().use { it.copyTo(out) }
                    out.closeEntry()
                }
            }
        }
        zip
    }

    private fun rotateForExif(bitmap: Bitmap, source: File): Bitmap {
        val orientation = runCatching {
            ExifInterface(source.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
    }

    private fun removeUnusedPhotos(current: Map<String, List<GuideStep>>) {
        val used = current.values.flatten().mapNotNull { it.photo }.toSet()
        photos.listFiles()?.filter { it.name !in used }?.forEach { it.delete() }
    }

    private fun encode(map: Map<String, List<GuideStep>>): String {
        val root = JSONObject().put("version", 1)
        val guides = JSONObject()
        map.forEach { (key, steps) ->
            val array = JSONArray()
            steps.forEach { step ->
                array.put(JSONObject().put("id", step.id).put("text", step.text).put("photo", step.photo ?: JSONObject.NULL))
            }
            guides.put(key, array)
        }
        return root.put("guides", guides).toString(2)
    }

    private fun load(): Map<String, List<GuideStep>> = runCatching {
        if (!dataFile.exists()) return@runCatching emptyMap()
        val guides = JSONObject(dataFile.readText()).getJSONObject("guides")
        guides.keys().asSequence().associateWith { key ->
            val array = guides.getJSONArray(key)
            List(array.length()) { i ->
                val o = array.getJSONObject(i)
                GuideStep(o.getString("id"), o.getString("text"), if (o.isNull("photo")) null else o.getString("photo"))
            }
        }
    }.getOrDefault(emptyMap())

    private companion object {
        const val MAX_PHOTO_PX = 1600
        const val JPEG_QUALITY = 82
    }
}
