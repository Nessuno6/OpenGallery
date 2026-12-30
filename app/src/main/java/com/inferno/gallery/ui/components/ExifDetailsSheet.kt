@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)
package com.inferno.gallery.ui.components

import androidx.compose.ui.res.stringResource

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import com.drew.imaging.ImageMetadataReader
import com.drew.metadata.Directory
import com.drew.metadata.Metadata
import com.drew.metadata.Tag
import java.io.BufferedInputStream
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import com.inferno.gallery.data.model.ExifStripAction
import com.inferno.gallery.ui.utils.ExifStripperHelper
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.exifinterface.media.ExifInterface
import com.inferno.gallery.ui.GalleryItem
import com.inferno.gallery.ui.theme.MotionTokens
import com.inferno.gallery.ui.theme.ShapeEdgeTop
import com.inferno.gallery.ui.theme.ShapeExtraLarge
import com.inferno.gallery.ui.theme.ShapeFull
import com.inferno.gallery.ui.theme.ShapeLarge
import com.inferno.gallery.ui.theme.ShapeMedium
import com.inferno.gallery.ui.theme.ShapeSmall
import com.inferno.gallery.ui.theme.TechnicalParamLabelStyle
import com.inferno.gallery.ui.theme.TechnicalParamValueStyle
import com.inferno.gallery.ui.utils.formatEpochMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import android.graphics.Bitmap
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.bitmapConfig
import coil3.request.crossfade
import androidx.compose.ui.layout.ContentScale
import com.inferno.gallery.data.db.DatabaseProvider
import androidx.compose.ui.res.vectorResource
import com.inferno.gallery.R
import com.inferno.gallery.data.si.SiDescription
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiChip
import com.inferno.gallery.ui.oneui.OneUiDialog
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiSectionLabel
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiTextButton
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.people.OneUiSheetHandle
import com.inferno.gallery.ui.people.PersonAvatarImage
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor


// ── Detailed EXIF Data Model ──────────────────────────────────────────────────

data class DeepExifTag(
    val category: String,
    val tag: String,
    val value: String
)

data class DetailedExifData(
    // File & Format
    val fileName: String,
    val fileSizeBytes: Long,
    val mimeType: String?,
    val formatDescription: String,
    val dateCreated: Long?,
    val dateModified: Long?,
    val storagePath: String,
    val albumName: String,

    // Resolution & Geometry
    val width: Int,
    val height: Int,
    val resolutionString: String,
    val megapixelsString: String,
    val aspectRatioString: String,
    val colorSpace: String?,
    val orientation: String?,
    val isUltraHdr: Boolean = false,

    // Camera & Optics
    val cameraMaker: String?,
    val cameraModel: String?,
    val lensModel: String?,
    val software: String?,
    val aperture: String?,
    val iso: String?,
    val shutterSpeed: String?,
    val focalLength: String?,
    val focalLength35mm: String?,
    val flash: String?,
    val whiteBalance: String?,
    val exposureMode: String?,
    val meteringMode: String?,

    // GPS & Location
    val latitude: Double?,
    val longitude: Double?,
    val altitude: Double?,
    val formattedCoordinates: String?,

    // Video Specific (if video)
    val isVideo: Boolean,
    val durationMs: Long?,
    val bitrate: Long?,

    // All extracted raw tags
    val allTags: List<DeepExifTag>,
    val hasSensitiveMetadata: Boolean = true
)

private fun isSensitiveMetadataCategory(category: String): Boolean {
    return category.startsWith("Exif", ignoreCase = true) ||
        category.startsWith("GPS", ignoreCase = true) ||
        category.startsWith("MakerNote", ignoreCase = true) ||
        category.startsWith("XMP", ignoreCase = true) ||
        category.startsWith("IPTC", ignoreCase = true) ||
        category.startsWith("Photoshop", ignoreCase = true) ||
        category.startsWith("Thumbnail", ignoreCase = true) ||
        category.startsWith("Color & ICC", ignoreCase = true)
}

private fun mapDirectoryCategory(rawName: String): String {
    val lower = rawName.lowercase(Locale.ROOT)
    return when {
        lower.contains("subifd") -> "Exif SubIFD (Optics & Shot)"
        lower.contains("ifd0") -> "Exif IFD0 (Device & Hardware)"
        lower.contains("gps") -> "GPS & Location"
        lower.contains("makernote") -> {
            val brand = rawName.replace("Makernote", "", ignoreCase = true)
                .replace("Maker Note", "", ignoreCase = true).trim()
            if (brand.isNotBlank()) "MakerNote ($brand)" else "MakerNote"
        }
        lower.contains("xmp") -> "XMP & Computational Photo"
        lower.contains("icc") -> "Color & ICC Profile"
        lower.contains("iptc") -> "IPTC & Editorial"
        lower.contains("photoshop") -> "Photoshop & Adjustments"
        lower.contains("mp4") || lower.contains("quicktime") -> "Video & Audio Tracks"
        lower.contains("thumbnail") -> "Thumbnail Metadata"
        lower.contains("file type") || lower.contains("file") -> "File & Format"
        else -> rawName.trim()
    }
}

// ── Extraction Helper ─────────────────────────────────────────────────────────

suspend fun extractDetailedExif(context: Context, item: GalleryItem): DetailedExifData = withContext(Dispatchers.IO) {
    val uri = item.uri
    val allTagsList = mutableListOf<DeepExifTag>()
    val seenTagKeys = mutableSetOf<String>()

    fun addTag(category: String, tag: String, value: String) {
        val cleanCat = category.trim()
        val cleanTag = tag.trim()
        val cleanVal = value.trim()
        if (cleanVal.isBlank()) return
        val key = "${cleanCat.lowercase(Locale.ROOT)}_${cleanTag.lowercase(Locale.ROOT)}"
        if (seenTagKeys.add(key)) {
            allTagsList.add(DeepExifTag(cleanCat, cleanTag, cleanVal))
        }
    }

    var make: String? = null
    var model: String? = null
    var lensModel: String? = null
    var software: String? = null
    var aperture: String? = null
    var iso: String? = null
    var shutterSpeed: String? = null
    var focalLength: String? = null
    var focalLength35mm: String? = null
    var flash: String? = null
    var whiteBalance: String? = null
    var exposureMode: String? = null
    var meteringMode: String? = null
    var colorSpaceStr: String? = null
    var orientationStr: String? = null
    var lat: Double? = null
    var lng: Double? = null
    var alt: Double? = null
    var dateCreatedParsed: Long? = null
    var imgW = 0
    var imgH = 0

    // 1. Surgical deep metadata extraction via Drew Noakes metadata-extractor
    try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedInputStream(stream).use { buffered ->
                val metadata = ImageMetadataReader.readMetadata(buffered)
                for (directory in metadata.directories) {
                    val category = mapDirectoryCategory(directory.name)
                    for (tag in directory.tags) {
                        val tagName = tag.tagName?.trim() ?: "Tag 0x${Integer.toHexString(tag.tagType)}"
                        val desc = tag.description?.trim()
                        if (!desc.isNullOrBlank()) {
                            addTag(category, tagName, desc)

                            // Pick up high-value metadata values directly with rich decoded descriptions
                            when {
                                category.contains("SubIFD") && tagName.contains("Flash", ignoreCase = true) && flash == null -> flash = desc
                                category.contains("SubIFD") && tagName.contains("White Balance", ignoreCase = true) && whiteBalance == null -> whiteBalance = desc
                                category.contains("SubIFD") && tagName.contains("Exposure Mode", ignoreCase = true) && exposureMode == null -> exposureMode = desc
                                category.contains("SubIFD") && tagName.contains("Metering Mode", ignoreCase = true) && meteringMode == null -> meteringMode = desc
                                category.contains("SubIFD") && (tagName.contains("Lens Model", ignoreCase = true) || tagName.contains("Lens Specification", ignoreCase = true)) && lensModel == null -> lensModel = desc
                                category.contains("Color") && tagName.contains("Profile Description", ignoreCase = true) && colorSpaceStr == null -> colorSpaceStr = desc
                            }
                        }
                    }
                }
            }
        }
    } catch (_: Exception) {}

    // 2. Video track, codec & color standard extraction via MediaMetadataRetriever (if video)
    var videoDurationMs: Long? = null
    var videoBitrate: Long? = null
    if (item.isVideo) {
        try {
            MediaMetadataRetriever().use { retriever ->
                retriever.setDataSource(context, uri)
                val cat = "Video & Audio Tracks"

                videoDurationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                videoBitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull()
                if (imgW <= 0) imgW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                if (imgH <= 0) imgH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0

                fun addVideoTag(tag: String, keyCode: Int, transform: ((String) -> String)? = null) {
                    retriever.extractMetadata(keyCode)?.trim()?.takeIf { it.isNotBlank() }?.let { v ->
                        val display = transform?.invoke(v) ?: v
                        addTag(cat, tag, display)
                    }
                }

                addVideoTag(context.getString(R.string.exif_vtag_duration), MediaMetadataRetriever.METADATA_KEY_DURATION) { ms ->
                    val sec = (ms.toLongOrNull() ?: 0L) / 1000
                    String.format(Locale.US, "%02d:%02d (%s ms)", sec / 60, sec % 60, ms)
                }
                addVideoTag(context.getString(R.string.exif_vtag_resolution), MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH) { w ->
                    val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT) ?: "?"
                    "$w × $h px"
                }
                addVideoTag(context.getString(R.string.exif_vtag_bitrate), MediaMetadataRetriever.METADATA_KEY_BITRATE) { bps ->
                    val kbps = (bps.toLongOrNull() ?: 0L) / 1000
                    "$kbps kbps"
                }
                addVideoTag(context.getString(R.string.exif_vtag_rotation), MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) { "${it}°" }
                addVideoTag(context.getString(R.string.exif_vtag_mime), MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                addVideoTag(context.getString(R.string.exif_vtag_fps), MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE) { "${it} fps" }
                addVideoTag(context.getString(R.string.exif_vtag_date), MediaMetadataRetriever.METADATA_KEY_DATE)
                addVideoTag(context.getString(R.string.exif_vtag_location), MediaMetadataRetriever.METADATA_KEY_LOCATION)
                addVideoTag(context.getString(R.string.exif_vtag_tracks), MediaMetadataRetriever.METADATA_KEY_NUM_TRACKS)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    addVideoTag(context.getString(R.string.exif_vtag_color_std), MediaMetadataRetriever.METADATA_KEY_COLOR_STANDARD)
                    addVideoTag(context.getString(R.string.exif_vtag_color_transfer), MediaMetadataRetriever.METADATA_KEY_COLOR_TRANSFER)
                    addVideoTag(context.getString(R.string.exif_vtag_color_range), MediaMetadataRetriever.METADATA_KEY_COLOR_RANGE)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    addVideoTag(context.getString(R.string.exif_vtag_frame_count), MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)
                }
            }
        } catch (_: Exception) {}
    }

    // 3. AndroidX ExifInterface for standard fields & GPS coordinates
    try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)

            if (make == null) make = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim()
            if (model == null) model = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim()
            if (lensModel == null) lensModel = exif.getAttribute(ExifInterface.TAG_LENS_MODEL)?.trim()
            if (software == null) software = exif.getAttribute(ExifInterface.TAG_SOFTWARE)?.trim()

            if (aperture == null) {
                val fNum = exif.getAttributeDouble(ExifInterface.TAG_F_NUMBER, 0.0)
                aperture = if (fNum > 0.0) {
                    "f/${formatCleanDecimal(fNum)}"
                } else {
                    exif.getAttribute(ExifInterface.TAG_F_NUMBER)?.trim()?.takeIf { it.isNotBlank() }?.let { raw ->
                        val parsed = parseExifRationalOrDouble(raw)
                        if (parsed != null && parsed > 0.0) "f/${formatCleanDecimal(parsed)}" else "f/$raw"
                    }
                }
            }
            if (iso == null) {
                iso = exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
                    ?.trim()
                    ?.removePrefix("ISO")
                    ?.removePrefix("iso")
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
            }

            val exposureTime = exif.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, 0.0)
            if (exposureTime > 0.0 && shutterSpeed == null) {
                shutterSpeed = when {
                    exposureTime < 1.0 -> "1/${(1.0 / exposureTime).roundToInt().coerceAtLeast(1)}s"
                    else -> "${formatCleanDecimal(exposureTime)}s"
                }
            }

            if (focalLength == null) {
                val flVal = exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, 0.0)
                focalLength = if (flVal > 0.0) {
                    "${formatCleanDecimal(flVal, maxDecimals = 1)} mm"
                } else {
                    exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH)?.trim()?.let { raw ->
                        val parsed = parseExifRationalOrDouble(raw)
                        if (parsed != null && parsed > 0.0) "${formatCleanDecimal(parsed, maxDecimals = 1)} mm" else null
                    }
                }
            }
            if (focalLength35mm == null) {
                val fl35 = exif.getAttributeInt(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, 0)
                focalLength35mm = if (fl35 > 0) "$fl35 mm" else null
            }

            val flashVal = exif.getAttributeInt(ExifInterface.TAG_FLASH, -1)
            if (flashVal != -1 && flash == null) {
                flash = context.getString(if (flashVal and 1 != 0) R.string.exif_flash_fired else R.string.exif_flash_no_fire)
            }

            val wbVal = exif.getAttributeInt(ExifInterface.TAG_WHITE_BALANCE, -1)
            if (wbVal != -1 && whiteBalance == null) {
                whiteBalance = context.getString(
                    if (wbVal == ExifInterface.WHITE_BALANCE_AUTO.toInt()) R.string.exif_val_auto
                    else R.string.exif_val_manual
                )
            }

            val expModeVal = exif.getAttributeInt(ExifInterface.TAG_EXPOSURE_MODE, -1)
            if (expModeVal != -1 && exposureMode == null) {
                exposureMode = context.getString(
                    when (expModeVal) {
                        ExifInterface.EXPOSURE_MODE_AUTO.toInt() -> R.string.exif_exp_auto
                        ExifInterface.EXPOSURE_MODE_MANUAL.toInt() -> R.string.exif_exp_manual
                        else -> R.string.exif_exp_bracket
                    }
                )
            }

            val meterVal = exif.getAttributeInt(ExifInterface.TAG_METERING_MODE, -1)
            if (meterVal != -1 && meteringMode == null) {
                meteringMode = context.getString(
                    when (meterVal) {
                        1 -> R.string.exif_meter_avg
                        2 -> R.string.exif_meter_center
                        3 -> R.string.exif_meter_spot
                        4 -> R.string.exif_meter_multispot
                        5 -> R.string.exif_meter_pattern
                        6 -> R.string.exif_meter_partial
                        else -> R.string.exif_meter_other
                    }
                )
            }

            val csVal = exif.getAttributeInt(ExifInterface.TAG_COLOR_SPACE, -1)
            if (csVal != -1 && colorSpaceStr == null) {
                colorSpaceStr = if (csVal == 1) "sRGB" else "Adobe RGB"
            }

            val orientVal = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED)
            orientationStr = when (orientVal) {
                ExifInterface.ORIENTATION_NORMAL -> context.getString(R.string.exif_orient_normal_0)
                ExifInterface.ORIENTATION_ROTATE_90 -> context.getString(R.string.exif_orient_cw_90)
                ExifInterface.ORIENTATION_ROTATE_180 -> "180°"
                ExifInterface.ORIENTATION_ROTATE_270 -> context.getString(R.string.exif_orient_cw_270)
                else -> context.getString(R.string.exif_orient_normal)
            }

            if (imgW <= 0) imgW = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)
            if (imgH <= 0) imgH = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)

            val latLong = exif.latLong
            if (latLong != null && latLong.size >= 2) {
                lat = latLong[0]
                lng = latLong[1]
            }
            alt = exif.getAltitude(0.0).takeIf { it != 0.0 }

            val dateOrigStr = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
            if (dateOrigStr != null) {
                try {
                    val sdf = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
                    dateCreatedParsed = sdf.parse(dateOrigStr)?.time
                } catch (_: Exception) {}
            }
        }
    } catch (_: Exception) {}

    // Fallback image dimensions from BitmapFactory or MediaStore if EXIF was empty
    if (imgW <= 0 || imgH <= 0) {
        try {
            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                android.graphics.BitmapFactory.decodeStream(it, null, opts)
            }
            imgW = opts.outWidth
            imgH = opts.outHeight
        } catch (_: Exception) {}
    }

    val resStr = if (imgW > 0 && imgH > 0) "$imgW × $imgH px" else context.getString(R.string.exif_unknown_resolution)
    val mpStr = if (imgW > 0 && imgH > 0) {
        val mp = (imgW.toLong() * imgH.toLong()) / 1_000_000.0
        String.format(Locale.US, "%.1f MP", mp)
    } else ""

    val aspectStr = if (imgW > 0 && imgH > 0) {
        val gcd = computeGcd(imgW, imgH)
        val wRatio = imgW / gcd
        val hRatio = imgH / gcd
        if (wRatio <= 20 && hRatio <= 20) "$wRatio:$hRatio" else String.format(Locale.US, "%.2f:1", imgW.toFloat() / imgH.toFloat())
    } else ""

    val extension = item.name.substringAfterLast(".", "").uppercase(Locale.US)
    val formatDesc = when {
        item.isVideo -> context.getString(R.string.exif_fmt_video, extension)
        extension in listOf("JPG", "JPEG") -> context.getString(R.string.exif_fmt_jpeg)
        extension == "PNG" -> context.getString(R.string.exif_fmt_png)
        extension == "WEBP" -> context.getString(R.string.exif_fmt_webp)
        extension == "HEIC" -> context.getString(R.string.exif_fmt_heic)
        extension in listOf("DNG", "RAW", "CR2", "NEF") -> context.getString(R.string.exif_fmt_raw)
        extension == "GIF" -> context.getString(R.string.exif_fmt_gif)
        else -> context.getString(R.string.exif_fmt_file, extension)
    }

    val album = item.path.substringBeforeLast("/", "").substringAfterLast("/", "Gallery")

    val finalLat = lat
    val finalLng = lng
    val formattedCoords = if (finalLat != null && finalLng != null) {
        val latDir = if (finalLat >= 0) "N" else "S"
        val lngDir = if (finalLng >= 0) "E" else "W"
        "${String.format(Locale.US, "%.5f", kotlin.math.abs(finalLat))}° $latDir, ${String.format(Locale.US, "%.5f", kotlin.math.abs(finalLng))}° $lngDir"
    } else null

    val isGainmapPresent = allTagsList.any {
        it.tag.contains("GainMap", ignoreCase = true) ||
        it.value.contains("GainMap", ignoreCase = true) ||
        it.value.contains("hdr-gain-map", ignoreCase = true) ||
        it.value.contains("hdrgm", ignoreCase = true)
    }

    // Populate fallback tags from ExifInterface & file metadata so Deep Metadata Inspector
    // is never empty ("0") when metadata-extractor skips an Ultra HDR / gainmap stream.
    make?.let { addTag("Exif IFD0 (Device & Hardware)", "Make", it) }
    model?.let { addTag("Exif IFD0 (Device & Hardware)", "Model", it) }
    software?.let { addTag("Exif IFD0 (Device & Hardware)", "Software", it) }
    orientationStr?.let { addTag("Exif IFD0 (Device & Hardware)", "Orientation", it) }
    lensModel?.let { addTag("Exif SubIFD (Optics & Shot)", "Lens Model", it) }
    aperture?.let { addTag("Exif SubIFD (Optics & Shot)", "Aperture", it) }
    shutterSpeed?.let { addTag("Exif SubIFD (Optics & Shot)", "Exposure Time", it) }
    iso?.let { addTag("Exif SubIFD (Optics & Shot)", "ISO Speed Ratings", it) }
    focalLength?.let { addTag("Exif SubIFD (Optics & Shot)", "Focal Length", it) }
    focalLength35mm?.let { addTag("Exif SubIFD (Optics & Shot)", "Focal Length (35mm)", it) }
    flash?.let { addTag("Exif SubIFD (Optics & Shot)", "Flash", it) }
    whiteBalance?.let { addTag("Exif SubIFD (Optics & Shot)", "White Balance", it) }
    exposureMode?.let { addTag("Exif SubIFD (Optics & Shot)", "Exposure Mode", it) }
    meteringMode?.let { addTag("Exif SubIFD (Optics & Shot)", "Metering Mode", it) }
    colorSpaceStr?.let { addTag("Color & ICC Profile", "Color Space", it) }
    formattedCoords?.let { addTag("GPS & Location", "Coordinates", it) }
    alt?.let { addTag("GPS & Location", "Altitude", "${formatCleanDecimal(it, maxDecimals = 1)} m") }
    addTag("File & Format", "File Name", item.name)
    addTag("File & Format", "Format", formatDesc)
    if (imgW > 0 && imgH > 0) addTag("File & Format", "Dimensions", resStr)
    addTag("File & Format", "File Size", formatDetailedSize(item.size))

    val hasSensitive = allTagsList.any { isSensitiveMetadataCategory(it.category) } ||
        make != null || model != null || lensModel != null || software != null ||
        aperture != null || iso != null || shutterSpeed != null || focalLength != null ||
        lat != null || lng != null || dateCreatedParsed != null

    DetailedExifData(
        fileName = item.name,
        fileSizeBytes = item.size,
        mimeType = if (item.isVideo) "video/*" else "image/${extension.lowercase()}",
        formatDescription = formatDesc,
        dateCreated = dateCreatedParsed ?: (if (item.dateAdded > 0) item.dateAdded * 1000L else item.dateModified * 1000L),
        dateModified = if (item.dateModified > 0) item.dateModified * 1000L else item.dateAdded * 1000L,
        storagePath = item.path,
        albumName = album,
        width = imgW,
        height = imgH,
        resolutionString = resStr,
        megapixelsString = mpStr,
        aspectRatioString = aspectStr,
        colorSpace = colorSpaceStr,
        orientation = orientationStr,
        isUltraHdr = isGainmapPresent,
        cameraMaker = make,
        cameraModel = model,
        lensModel = lensModel,
        software = software,
        aperture = aperture,
        iso = iso,
        shutterSpeed = shutterSpeed,
        focalLength = focalLength,
        focalLength35mm = focalLength35mm,
        flash = flash,
        whiteBalance = whiteBalance,
        exposureMode = exposureMode,
        meteringMode = meteringMode,
        latitude = lat,
        longitude = lng,
        altitude = alt,
        formattedCoordinates = formattedCoords,
        isVideo = item.isVideo,
        durationMs = videoDurationMs,
        bitrate = videoBitrate,
        allTags = allTagsList,
        hasSensitiveMetadata = hasSensitive
    )
}

internal fun parseExifRationalOrDouble(raw: String): Double? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val slashIdx = trimmed.indexOf('/')
    if (slashIdx > 0 && slashIdx < trimmed.lastIndex) {
        val num = trimmed.substring(0, slashIdx).trim().toDoubleOrNull() ?: return null
        val den = trimmed.substring(slashIdx + 1).trim().toDoubleOrNull() ?: return null
        if (den == 0.0) return null
        return num / den
    }
    return trimmed.toDoubleOrNull()
}

internal fun formatCleanDecimal(value: Double, maxDecimals: Int = 2): String {
    val pattern = "%.${maxDecimals}f"
    return String.format(Locale.US, pattern, value)
        .trimEnd('0')
        .trimEnd('.')
}

internal fun formatCameraDisplayName(maker: String?, model: String?): String {
    fun stripRedundantParen(s: String): String {
        val trimmed = s.trim()
        val match = Regex("""^(.+?)\s*\(([^)]+)\)$""").matchEntire(trimmed) ?: return trimmed
        val base = match.groupValues[1].trim()
        val inner = match.groupValues[2].trim()
        return if (base.equals(inner, ignoreCase = true)) base else trimmed
    }

    val cleanMaker = maker?.let(::stripRedundantParen)?.takeIf { it.isNotBlank() }
    val cleanModel = model?.let(::stripRedundantParen)?.takeIf { it.isNotBlank() }
    return when {
        cleanMaker == null && cleanModel == null -> ""
        cleanMaker == null -> cleanModel!!
        cleanModel == null -> cleanMaker
        cleanModel.contains(cleanMaker, ignoreCase = true) -> cleanModel
        cleanMaker.contains(cleanModel, ignoreCase = true) -> cleanMaker
        // Some OEM/GCam EXIF headers swap Make & Model (e.g. Make="I2214", Model="vivo")
        cleanMaker.any { it.isDigit() } && cleanModel.none { it.isDigit() } -> "$cleanModel $cleanMaker"
        else -> "$cleanMaker $cleanModel"
    }
}

private fun formatVideoDurationText(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    else String.format(Locale.US, "%d:%02d", mins, secs)
}

private fun formatBitrateText(bps: Long): String {
    return if (bps >= 1_000_000L) {
        "${formatCleanDecimal(bps / 1_000_000.0, maxDecimals = 1)} Mbps"
    } else {
        "${(bps / 1000L).coerceAtLeast(1L)} kbps"
    }
}

private fun computeGcd(a: Int, b: Int): Int {
    var n1 = a
    var n2 = b
    while (n2 != 0) {
        val temp = n2
        n2 = n1 % n2
        n1 = temp
    }
    return if (n1 > 0) n1 else 1
}

// ── ExifDetailsSheet Composable ───────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExifDetailsSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    galleryItem: GalleryItem?,
    exifData: DetailedExifData?,
    isUltraHdr: Boolean = false,
    onPersonClick: ((Long) -> Unit)? = null,
    onStripComplete: ((Uri?, Boolean) -> Unit)? = null,
    siDescription: SiDescription? = null
) {
    if (!isOpen || galleryItem == null) return
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeepMetadataSheet by remember { mutableStateOf(false) }
    var showStripConfirmDialog by remember { mutableStateOf(false) }
    var isStripping by remember { mutableStateOf(false) }
    var localExifData by remember(exifData) { mutableStateOf(exifData) }

    val settingsRepo = remember { com.inferno.gallery.data.SettingsRepository.getInstance(context) }
    val stripActionPreference by settingsRepo.exifStripActionFlow.collectAsState(initial = ExifStripAction.ASK_EVERY_TIME)

    val db = remember { DatabaseProvider.getDatabase(context) }
    val resolvedMediaId by produceState<Long?>(initialValue = galleryItem.id.toLongOrNull(), galleryItem) {
        val directId = galleryItem.id.toLongOrNull()
        if (directId != null && directId > 0) {
            value = directId
        } else {
            value = withContext(Dispatchers.IO) {
                db.mediaDao().getMediaByUri(galleryItem.uri.toString())?.id
                    ?: db.mediaDao().getMediaByPath(galleryItem.path)?.id
            }
        }
    }
    val peopleInPhoto by remember(resolvedMediaId) {
        if (resolvedMediaId != null) db.faceDao().observePeopleForMedia(resolvedMediaId!!)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    LaunchedEffect(resolvedMediaId, galleryItem.uri, peopleInPhoto.isEmpty()) {
        val mid = resolvedMediaId ?: return@LaunchedEffect
        if (galleryItem.isVideo) return@LaunchedEffect
        if (peopleInPhoto.isNotEmpty()) return@LaunchedEffect
        if (com.inferno.gallery.data.ai.FaceScanHelper.scannedSessionIds.contains(mid)) return@LaunchedEffect

        withContext(Dispatchers.IO) {
            val faceEnabled = settingsRepo.faceRecognitionEnabledFlow.first()
            val engine = com.inferno.gallery.data.ai.FaceRecognitionEngine.getInstance(context)
            if (faceEnabled && engine.isModelDownloaded()) {
                com.inferno.gallery.data.ai.FaceScanHelper.scannedSessionIds.add(mid)
                val clusteringManager = com.inferno.gallery.data.ai.FaceClusteringManager.getInstance(context)
                com.inferno.gallery.data.ai.FaceScanHelper.scanSingleMedia(
                    context = context,
                    mediaId = mid,
                    filePath = galleryItem.path,
                    uri = galleryItem.uri,
                    database = db,
                    engine = engine,
                    clusteringManager = clusteringManager
                )
            }
        }
    }

    val onTriggerStrip = {
        when (stripActionPreference) {
            ExifStripAction.ASK_EVERY_TIME -> {
                showStripConfirmDialog = true
            }
            ExifStripAction.SAVE_AS_COPY -> {
                coroutineScope.launch {
                    isStripping = true
                    val result = withContext(Dispatchers.IO) {
                        ExifStripperHelper.stripSaveCopy(context, galleryItem)
                    }
                    isStripping = false
                    when (result) {
                        is ExifStripperHelper.StripResult.Success -> {
                            Toast.makeText(context, resources.getString(R.string.exif_strip_success_copy), Toast.LENGTH_SHORT).show()
                            onStripComplete?.invoke(result.newUri, true)
                        }
                        is ExifStripperHelper.StripResult.Error -> {
                            Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            ExifStripAction.OVERWRITE_ORIGINAL -> {
                coroutineScope.launch {
                    isStripping = true
                    val result = withContext(Dispatchers.IO) {
                        ExifStripperHelper.stripOverwrite(context, galleryItem)
                    }
                    isStripping = false
                    when (result) {
                        is ExifStripperHelper.StripResult.Success -> {
                            Toast.makeText(context, resources.getString(R.string.exif_strip_success_overwrite), Toast.LENGTH_SHORT).show()
                            val refreshed = withContext(Dispatchers.IO) {
                                extractDetailedExif(context, galleryItem)
                            }
                            localExifData = refreshed
                            onStripComplete?.invoke(galleryItem.uri, false)
                        }
                        is ExifStripperHelper.StripResult.Error -> {
                            Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    if (showStripConfirmDialog) {
        StripExifConfirmationDialog(
            onDismiss = { showStripConfirmDialog = false },
            onConfirm = { action, rememberChoice ->
                showStripConfirmDialog = false
                coroutineScope.launch {
                    if (rememberChoice) {
                        settingsRepo.setExifStripAction(action)
                    }
                    isStripping = true
                    val result = withContext(Dispatchers.IO) {
                        if (action == ExifStripAction.SAVE_AS_COPY) {
                            ExifStripperHelper.stripSaveCopy(context, galleryItem)
                        } else {
                            ExifStripperHelper.stripOverwrite(context, galleryItem)
                        }
                    }
                    isStripping = false
                    when (result) {
                        is ExifStripperHelper.StripResult.Success -> {
                            val msg = if (result.isCopy) resources.getString(R.string.exif_strip_success_copy)
                                      else resources.getString(R.string.exif_strip_success_overwrite)
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            if (!result.isCopy) {
                                val refreshed = withContext(Dispatchers.IO) {
                                    extractDetailedExif(context, galleryItem)
                                }
                                localExifData = refreshed
                            }
                            onStripComplete?.invoke(result.newUri ?: galleryItem.uri, result.isCopy)
                        }
                        is ExifStripperHelper.StripResult.Error -> {
                            Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        )
    }

    val isHdr = isUltraHdr || localExifData?.isUltraHdr == true
    val copyFieldValue: (String, String) -> Unit = { label, value ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, resources.getString(R.string.exif_field_copied, label), Toast.LENGTH_SHORT).show()
    }

    val c = OneUi.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { OneUiSheetHandle() }
    ) {
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        val isScrolled by remember {
            derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // ── Pinned Header ───────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.exif_details_title),
                        style = OneUi.type.subpageTitle,
                        color = c.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = galleryItem.name,
                            style = OneUi.type.listSecondary,
                            color = c.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(OneUiShapes.Mini)
                                .clickable {
                                    copyFieldValue(resources.getString(R.string.exif_details_title), galleryItem.name)
                                }
                        )
                        if (isHdr) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.accent.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.badge_ultra_hdr),
                                    style = OneUi.type.navLabel.copy(fontWeight = FontWeight.SemiBold),
                                    color = c.accent
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainer)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Close),
                        contentDescription = stringResource(R.string.action_close),
                        tint = c.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (isScrolled) {
                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 24.dp)
            ) {
                // ── Dedicated System Intelligence Card ───────────────────────
                val hasSiContent = siDescription != null && (
                    siDescription.shortDescription.isNotBlank() ||
                        siDescription.bodyText.isNotBlank() ||
                        siDescription.tagList.isNotEmpty()
                    )
                if (hasSiContent && siDescription != null) {
                    item(key = "exif_system_intelligence") {
                        OneUiCardGroup {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF8A5CFF).copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = OneUiIcons.painter(OneUiIcons.SparkleAi),
                                            contentDescription = null,
                                            tint = c.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "System Intelligence",
                                        style = OneUi.type.sectionHeader.copy(fontSize = 16.sp),
                                        color = c.onSurface
                                    )
                                }

                                if (siDescription.shortDescription.isNotBlank()) {
                                    Text(
                                        text = siDescription.shortDescription,
                                        style = OneUi.type.body,
                                        color = c.onSurface
                                    )
                                }

                                if (siDescription.tagList.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        siDescription.tagList.take(10).forEach { tag ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(c.surfaceContainer)
                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = tag,
                                                    style = OneUi.type.caption.copy(fontWeight = FontWeight.Medium),
                                                    color = c.onSurface
                                                )
                                            }
                                        }
                                    }
                                }

                                if (siDescription.bodyText.isNotBlank()) {
                                    HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Indexed OCR text",
                                            style = OneUi.type.sectionLabel,
                                            color = c.onSurfaceVariant
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(c.surfaceContainer)
                                                .recoilClickable(RecoilKind.Button, CircleShape) {
                                                    copyFieldValue("OCR text", siDescription.bodyText)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = ImageVector.vectorResource(R.drawable.ic_ms_content_copy), // ONEUI-FALLBACK: content_copy
                                                contentDescription = stringResource(R.string.action_copy),
                                                tint = c.onSurface,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    SelectionContainer {
                                        Text(
                                            text = siDescription.bodyText,
                                            style = OneUi.type.listSecondary.copy(lineHeight = 19.sp),
                                            color = c.onSurface,
                                            maxLines = 8,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Camera & Shot Hero Card ──────────────────────────────────
                val cameraDisplayName = formatCameraDisplayName(
                    localExifData?.cameraMaker,
                    localExifData?.cameraModel
                )
                val heroMetrics = buildList {
                    localExifData?.aperture?.let { add(it to resources.getString(R.string.exif_stat_aperture)) }
                    localExifData?.shutterSpeed?.let { add(it to resources.getString(R.string.exif_stat_shutter)) }
                    localExifData?.iso?.let { add(it to resources.getString(R.string.exif_stat_iso)) }
                    (localExifData?.focalLength35mm ?: localExifData?.focalLength)?.let {
                        add(it to resources.getString(R.string.exif_stat_focal))
                    }
                }
                val videoHeroMetrics = if (galleryItem.isVideo) {
                    buildList {
                        localExifData?.durationMs?.takeIf { it > 0L }?.let {
                            add(formatVideoDurationText(it) to resources.getString(R.string.exif_label_duration))
                        }
                        if ((localExifData?.width ?: 0) > 0 && (localExifData?.height ?: 0) > 0) {
                            add("${localExifData!!.width}×${localExifData!!.height}" to resources.getString(R.string.exif_dimensions))
                        }
                        localExifData?.bitrate?.takeIf { it > 0L }?.let {
                            add(formatBitrateText(it) to resources.getString(R.string.exif_label_bitrate))
                        }
                    }
                } else emptyList()

                val activeHeroStats = if (galleryItem.isVideo && videoHeroMetrics.isNotEmpty()) videoHeroMetrics else heroMetrics
                val summaryMeta = listOfNotNull(
                    localExifData?.megapixelsString?.takeIf { !galleryItem.isVideo && it.isNotBlank() },
                    formatDetailedSize(galleryItem.size)
                ).joinToString(" · ")

                if (cameraDisplayName.isNotBlank() || activeHeroStats.isNotEmpty()) {
                    item(key = "exif_hero_strip") {
                        OneUiCardGroup {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = cameraDisplayName.ifBlank {
                                            localExifData?.formatDescription ?: stringResource(
                                                if (galleryItem.isVideo) R.string.exif_media_video else R.string.exif_media_image
                                            )
                                        },
                                        style = OneUi.type.listPrimary.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = c.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    if (summaryMeta.isNotBlank()) {
                                        Text(
                                            text = summaryMeta,
                                            style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                                            color = c.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }

                                if (activeHeroStats.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        activeHeroStats.forEach { (statVal, statLabel) ->
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(OneUiShapes.TileSmall)
                                                    .background(c.surfaceContainer)
                                                    .recoilClickable(RecoilKind.Button, OneUiShapes.TileSmall) {
                                                        copyFieldValue(statLabel, statVal)
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = statVal,
                                                    style = OneUi.type.chip.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = c.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = statLabel,
                                                    style = OneUi.type.caption,
                                                    color = c.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ── People in this photo ─────────────────────────────────────
                if (peopleInPhoto.isNotEmpty()) {
                    item(key = "exif_people_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OneUiSectionLabel(
                                text = if (peopleInPhoto.size == 1) stringResource(R.string.exif_people_in_photo)
                                else "${stringResource(R.string.exif_people_in_photo_plural)} · ${peopleInPhoto.size}"
                            )
                            OneUiCardGroup {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    items(peopleInPhoto, key = { it.faceId }) { person ->
                                        val hasTarget = person.personId != null
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(68.dp)
                                                .clip(OneUiShapes.TileSmall)
                                                .recoilClickable(RecoilKind.Card, OneUiShapes.TileSmall, enabled = hasTarget) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onDismiss()
                                                    person.personId?.let { onPersonClick?.invoke(it) }
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(OneUiShapes.TileSmall)
                                            ) {
                                                PersonAvatarImage(
                                                    coverCropPath = person.cropPath,
                                                    personName = person.name,
                                                    contentDescription = person.name ?: stringResource(R.string.person_fallback),
                                                    fallbackIconSize = 26.dp,
                                                    requestSizePx = 160
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = person.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed),
                                                style = OneUi.type.caption.copy(
                                                    fontWeight = if (!person.name.isNullOrBlank()) FontWeight.Medium else FontWeight.Normal
                                                ),
                                                color = if (!person.name.isNullOrBlank()) c.onSurface else c.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Grouped Specs Card (Tap any row to copy) ─────────────────
                val specRows = buildList {
                    val createdDate = localExifData?.dateCreated
                    val modifiedDate = localExifData?.dateModified ?: (galleryItem.dateModified * 1000L)
                    val isModifiedDifferent = createdDate != null && kotlin.math.abs(modifiedDate - createdDate) > 60_000L

                    if (createdDate != null) {
                        add(resources.getString(R.string.exif_date_taken) to formatFullTimestamp(createdDate))
                    }
                    if (isModifiedDifferent || createdDate == null) {
                        add(resources.getString(R.string.exif_date_modified) to formatFullTimestamp(modifiedDate))
                    }

                    val resStr = localExifData?.resolutionString
                    val aspectStr = localExifData?.aspectRatioString
                    val dimValue = if (!resStr.isNullOrBlank()) {
                        val cleanRes = resStr.removeSuffix(" px")
                        if (!aspectStr.isNullOrBlank()) "$cleanRes · $aspectStr" else cleanRes
                    } else if ((localExifData?.width ?: 0) > 0 && (localExifData?.height ?: 0) > 0) {
                        "${localExifData!!.width} × ${localExifData!!.height}"
                    } else null
                    if (dimValue != null) {
                        add(resources.getString(R.string.exif_dimensions) to dimValue)
                    }

                    add(
                        resources.getString(R.string.exif_file_size) to
                            "${formatDetailedSize(galleryItem.size)} (${String.format(Locale.US, "%,d", galleryItem.size)} B)"
                    )

                    val colorSpace = localExifData?.colorSpace
                    val formatDesc = localExifData?.formatDescription ?: resources.getString(
                        if (galleryItem.isVideo) R.string.exif_media_video else R.string.exif_media_image
                    )
                    val formatParts = listOfNotNull(
                        colorSpace?.takeIf { !galleryItem.isVideo },
                        formatDesc,
                        if (isHdr) resources.getString(R.string.badge_ultra_hdr) else null
                    ).joinToString(" · ")
                    add(resources.getString(R.string.exif_label_format) to formatParts)

                    if (galleryItem.isVideo) {
                        localExifData?.durationMs?.takeIf { it > 0L }?.let {
                            add(resources.getString(R.string.exif_label_duration) to formatVideoDurationText(it))
                        }
                        localExifData?.bitrate?.takeIf { it > 0L }?.let {
                            add(resources.getString(R.string.exif_label_bitrate) to formatBitrateText(it))
                        }
                    } else {
                        localExifData?.lensModel?.takeIf { it.isNotBlank() }?.let {
                            add(resources.getString(R.string.exif_lens_label) to it)
                        }
                        val focal = localExifData?.focalLength
                        val focal35 = localExifData?.focalLength35mm
                        val focalDisplay = when {
                            focal != null && focal35 != null && focal != focal35 ->
                                resources.getString(R.string.exif_focal_equiv, focal, focal35)
                            focal != null -> focal
                            else -> focal35
                        }
                        if (focalDisplay != null) {
                            add(resources.getString(R.string.exif_focal_length) to focalDisplay)
                        }
                        val flashWb = listOfNotNull(
                            localExifData?.flash?.takeIf { it.isNotBlank() },
                            localExifData?.whiteBalance?.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        if (flashWb.isNotBlank()) {
                            add(resources.getString(R.string.exif_label_flash_wb) to flashWb)
                        }
                        localExifData?.software?.takeIf { it.isNotBlank() }?.let {
                            add(resources.getString(R.string.exif_label_software) to it)
                        }
                    }
                }

                item(key = "exif_specs_grouped") {
                    Column {
                        OneUiSectionLabel(
                            text = stringResource(
                                if (galleryItem.isVideo) R.string.exif_section_video_specs
                                else R.string.exif_section_photo_optics
                            )
                        )
                        OneUiCardGroup {
                            specRows.forEachIndexed { idx, (label, value) ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .recoilClickable(RecoilKind.List, RectangleShape) {
                                                copyFieldValue(label, value)
                                            }
                                            .padding(horizontal = 20.dp, vertical = 13.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = label,
                                            style = OneUi.type.listSecondary,
                                            color = c.onSurfaceVariant,
                                            modifier = Modifier.padding(end = 12.dp)
                                        )
                                        Text(
                                            text = value,
                                            style = OneUi.type.listSecondary.copy(
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = c.onSurface,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (idx < specRows.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 20.dp),
                                            thickness = 0.5.dp,
                                            color = c.divider
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ── GPS Location Card ────────────────────────────────────────
                val gpsLat = localExifData?.latitude
                val gpsLng = localExifData?.longitude
                val gpsFormatted = localExifData?.formattedCoordinates
                if (gpsLat != null && gpsLng != null && !gpsFormatted.isNullOrBlank()) {
                    item(key = "exif_gps_location") {
                        val altSuffix = localExifData?.altitude?.let { " · ${formatCleanDecimal(it, maxDecimals = 0)} m" } ?: ""
                        OneUiCardGroup {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .recoilClickable(RecoilKind.List, RectangleShape) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Coordinates", gpsFormatted))
                                        Toast.makeText(context, resources.getString(R.string.exif_coords_copied), Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(c.accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = OneUiIcons.painter(OneUiIcons.Location),
                                        contentDescription = null,
                                        tint = c.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.exif_section_location),
                                        style = OneUi.type.listPrimary.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                                        color = c.onSurface
                                    )
                                    Text(
                                        text = gpsFormatted + altSuffix,
                                        style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                                        color = c.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OneUiTextButton(
                                    text = stringResource(R.string.exif_open_map),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val geoUri = Uri.parse(
                                            "geo:$gpsLat,$gpsLng?q=$gpsLat,$gpsLng(${Uri.encode(galleryItem.name)})"
                                        )
                                        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
                                        try {
                                            context.startActivity(mapIntent)
                                        } catch (_: Exception) {
                                            Toast.makeText(context, resources.getString(R.string.exif_no_map_app), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // ── Storage Path Card ────────────────────────────────────────
                item(key = "exif_storage_path") {
                    val albumLabel = localExifData?.albumName
                        ?: galleryItem.path.substringBeforeLast("/", "").substringAfterLast("/", "Device")
                    OneUiCardGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.exif_section_storage, albumLabel),
                                    style = OneUi.type.sectionLabel,
                                    color = c.onSurfaceVariant
                                )
                                SelectionContainer {
                                    Text(
                                        text = galleryItem.path,
                                        style = OneUi.type.listSecondary.copy(
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 17.sp
                                        ),
                                        color = c.onSurface
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(c.surfaceContainer)
                                    .recoilClickable(RecoilKind.Button, CircleShape) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("File Path", galleryItem.path))
                                        Toast.makeText(context, resources.getString(R.string.exif_path_copied), Toast.LENGTH_SHORT).show()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_content_copy), // ONEUI-FALLBACK: content_copy
                                    contentDescription = stringResource(R.string.exif_copy_path),
                                    tint = c.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // ── Privacy Clean Status Card ────────────────────────────────
                if (localExifData?.hasSensitiveMetadata == false && !galleryItem.isVideo) {
                    item(key = "exif_clean_banner") {
                        OneUiCardGroup {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    painter = OneUiIcons.painter(OneUiIcons.Check),
                                    contentDescription = null,
                                    tint = c.positive,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.exif_clean_banner),
                                    style = OneUi.type.listSecondary.copy(fontWeight = FontWeight.Medium),
                                    color = c.onSurface
                                )
                            }
                        }
                    }
                }

                // ── Bottom Capsule Actions ───────────────────────────────────
                val isImageOnly = !galleryItem.isVideo
                val canStrip = localExifData?.hasSensitiveMetadata != false
                val tagCount = localExifData?.allTags?.size ?: 0
                if (isImageOnly || tagCount > 0) {
                    item(key = "exif_bottom_actions") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isImageOnly) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .clip(CircleShape)
                                        .background(c.negative.copy(alpha = 0.14f))
                                        .recoilClickable(RecoilKind.Button, CircleShape, enabled = !isStripping && canStrip) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onTriggerStrip()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isStripping) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = c.negative
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.exif_strip_metadata_btn),
                                            style = OneUi.type.button,
                                            color = c.negative.copy(alpha = if (canStrip) 1f else 0.4f),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            if (tagCount > 0) {
                                OneUiCapsuleButton(
                                    text = stringResource(R.string.exif_all_tags_count, tagCount),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showDeepMetadataSheet = true
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Deep Metadata Inspector Modal ─────────────────────────────────────────
    if (showDeepMetadataSheet && localExifData != null) {
        DeepMetadataInspectorSheet(
            allTags = localExifData!!.allTags,
            onDismiss = { showDeepMetadataSheet = false }
        )
    }
}

// ── Strip EXIF Confirmation Dialog ───────────────────────────────────────────

@Composable
fun StripExifConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: (action: ExifStripAction, rememberChoice: Boolean) -> Unit
) {
    val c = OneUi.colors
    var selectedOption by remember { mutableStateOf(ExifStripAction.SAVE_AS_COPY) }
    var rememberChoice by remember { mutableStateOf(false) }

    OneUiDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.dialog_exif_strip_title),
        buttons = {
            OneUiTextButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss
            )
            if (selectedOption == ExifStripAction.OVERWRITE_ORIGINAL) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.negative)
                        .recoilClickable(RecoilKind.Button, CircleShape) {
                            onConfirm(selectedOption, rememberChoice)
                        }
                        .padding(horizontal = 20.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = stringResource(R.string.exif_strip_btn_overwrite),
                        style = OneUi.type.button,
                        color = OneUiGray.G01
                    )
                }
            } else {
                OneUiAccentButton(
                    text = stringResource(R.string.exif_strip_btn_copy),
                    onClick = { onConfirm(selectedOption, rememberChoice) }
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.dialog_exif_strip_desc),
                style = OneUi.type.body,
                color = c.onSurfaceVariant
            )

            OneUiCardGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .recoilClickable(RecoilKind.List, RectangleShape) {
                            selectedOption = ExifStripAction.SAVE_AS_COPY
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedOption == ExifStripAction.SAVE_AS_COPY,
                        onClick = { selectedOption = ExifStripAction.SAVE_AS_COPY }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.dialog_exif_strip_option_copy),
                            style = OneUi.type.body.copy(fontWeight = FontWeight.Medium),
                            color = c.onSurface
                        )
                        Text(
                            text = stringResource(R.string.dialog_exif_strip_option_copy_sub),
                            style = OneUi.type.listSecondary,
                            color = c.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = c.divider
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .recoilClickable(RecoilKind.List, RectangleShape) {
                            selectedOption = ExifStripAction.OVERWRITE_ORIGINAL
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedOption == ExifStripAction.OVERWRITE_ORIGINAL,
                        onClick = { selectedOption = ExifStripAction.OVERWRITE_ORIGINAL }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.dialog_exif_strip_option_overwrite),
                            style = OneUi.type.body.copy(fontWeight = FontWeight.Medium),
                            color = c.onSurface
                        )
                        Text(
                            text = stringResource(R.string.dialog_exif_strip_option_overwrite_sub),
                            style = OneUi.type.listSecondary,
                            color = c.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(OneUiShapes.Mini)
                    .clickable { rememberChoice = !rememberChoice }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = rememberChoice,
                    onCheckedChange = { rememberChoice = it }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.dialog_exif_strip_remember),
                    style = OneUi.type.listSecondary,
                    color = c.onSurface
                )
            }
        }
    }
}

// ── Deep Metadata Inspector Modal Sheet ──────────────────────────────────────

@Composable
private fun DeepMetadataInspectorSheet(
    allTags: List<DeepExifTag>,
    onDismiss: () -> Unit
) {
    val c = OneUi.colors
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val haptic = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val categories = remember(allTags) {
        allTags.map { it.category }.distinct()
    }

    val filteredTags = remember(searchQuery, selectedCategory, allTags) {
        allTags.filter { item ->
            (selectedCategory == null || item.category.equals(selectedCategory, ignoreCase = true)) &&
                (searchQuery.isBlank() ||
                    item.tag.contains(searchQuery, ignoreCase = true) ||
                    item.value.contains(searchQuery, ignoreCase = true) ||
                    item.category.contains(searchQuery, ignoreCase = true))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { OneUiSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .padding(horizontal = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = stringResource(R.string.exif_deep_metadata_title),
                        style = OneUi.type.subpageTitle,
                        color = c.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                    val hasSensitiveTags = remember(allTags) { allTags.any { isSensitiveMetadataCategory(it.category) } }
                    Text(
                        text = stringResource(
                            if (hasSensitiveTags) R.string.exif_tags_available else R.string.exif_tags_clean_only,
                            filteredTags.size
                        ),
                        style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                        color = c.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OneUiCapsuleButton(
                    text = stringResource(R.string.exif_copy_all),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val formattedDump = filteredTags.joinToString("\n") { "[${it.category}] ${it.tag} = ${it.value}" }
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("EXIF Dump", formattedDump))
                        Toast.makeText(context, resources.getString(R.string.exif_all_copied), Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // One UI search pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(c.surface)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Search),
                    contentDescription = null,
                    tint = c.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = OneUi.type.body.copy(color = c.onSurface),
                    cursorBrush = SolidColor(c.accent),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.exif_filter_tags),
                                    style = OneUi.type.body,
                                    color = c.onSurfaceVariant
                                )
                            }
                            inner()
                        }
                    }
                )
                if (searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .recoilClickable(RecoilKind.Button, CircleShape) { searchQuery = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Close),
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = c.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    OneUiChip(
                        text = stringResource(R.string.exif_chip_all, allTags.size),
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null }
                    )
                }
                items(categories) { category ->
                    val count = remember(category, allTags) {
                        allTags.count { it.category.equals(category, ignoreCase = true) }
                    }
                    val displayCat = localizeExifCategory(category)
                    val isSelected = selectedCategory == category
                    OneUiChip(
                        text = "$displayCat ($count)",
                        selected = isSelected,
                        onClick = { selectedCategory = if (isSelected) null else category }
                    )
                }
            }

            if (filteredTags.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            stringResource(R.string.exif_empty_search, searchQuery)
                        } else {
                            stringResource(R.string.exif_empty_category)
                        },
                        style = OneUi.type.body,
                        color = c.onSurfaceVariant
                    )
                }
            } else {
                OneUiCardGroup(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        itemsIndexed(filteredTags, key = { index, tag -> "${tag.category}_${tag.tag}_$index" }) { index, tagItem ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText(tagItem.tag, tagItem.value))
                                            Toast.makeText(context, resources.getString(R.string.toast_tag_copied, tagItem.tag), Toast.LENGTH_SHORT).show()
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText(tagItem.tag, "[${tagItem.category}] ${tagItem.tag} = ${tagItem.value}"))
                                            Toast.makeText(context, resources.getString(R.string.toast_tag_entry_copied, tagItem.tag), Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    .padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = tagItem.tag,
                                        style = OneUi.type.listSecondary.copy(fontWeight = FontWeight.SemiBold),
                                        color = c.onSurface,
                                        modifier = Modifier.width(135.dp),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = tagItem.value,
                                        style = OneUi.type.listSecondary.copy(
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 16.sp
                                        ),
                                        color = c.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (index < filteredTags.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    thickness = 0.5.dp,
                                    color = c.divider
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// ── Reusable Component Helpers ────────────────────────────────────────────────

@Composable
fun DetailKeyValueRowTight(
    label: String,
    value: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    labelWidth: androidx.compose.ui.unit.Dp = 100.dp
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.5.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier
                    .size(16.dp)
                    .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(labelWidth),
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DetailKeyValueRow(
    label: String,
    value: String,
    icon: ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MetricBadgeBlock(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = ShapeMedium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExposureBadge(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = ShapeMedium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = label.uppercase(),
                    style = TechnicalParamLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = value,
                    style = TechnicalParamValueStyle,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatFullTimestamp(timestamp: Long): String =
    formatEpochMillis(timestamp, "dd MMMM yyyy, hh:mm:ss a")

private fun formatDetailedSize(sizeBytes: Long): String {
    return when {
        sizeBytes < 1024 -> "$sizeBytes B"
        sizeBytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", sizeBytes / 1024.0)
        sizeBytes < 1024 * 1024 * 1024 -> String.format(Locale.US, "%.2f MB", sizeBytes / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB", sizeBytes / (1024.0 * 1024.0 * 1024.0))
    }
}

@Composable
private fun localizeExifCategory(category: String): String = when {
    category == "Exif SubIFD (Optics & Shot)" -> stringResource(R.string.exif_cat_subifd)
    category == "Exif IFD0 (Device & Hardware)" -> stringResource(R.string.exif_cat_ifd0)
    category == "GPS & Location" -> stringResource(R.string.exif_cat_gps)
    category == "MakerNote" -> stringResource(R.string.exif_cat_makernote)
    category.startsWith("MakerNote (") && category.endsWith(")") ->
        stringResource(R.string.exif_cat_makernote_brand, category.removePrefix("MakerNote (").removeSuffix(")"))
    category == "XMP & Computational Photo" -> stringResource(R.string.exif_cat_xmp)
    category == "Color & ICC Profile" -> stringResource(R.string.exif_cat_icc)
    category == "IPTC & Editorial" -> stringResource(R.string.exif_cat_iptc)
    category == "Photoshop & Adjustments" -> stringResource(R.string.exif_cat_photoshop)
    category == "Video & Audio Tracks" -> stringResource(R.string.exif_cat_video_audio)
    category == "Thumbnail Metadata" -> stringResource(R.string.exif_cat_thumbnail)
    category == "File & Format" -> stringResource(R.string.exif_cat_file_format)
    else -> category
}
