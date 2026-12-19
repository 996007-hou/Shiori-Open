package org.skepsun.kototoro.reader.translate.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import org.skepsun.kototoro.core.LocalizedAppContext
import org.skepsun.kototoro.core.image.BitmapDecoderCompat
import org.skepsun.kototoro.core.prefs.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import androidx.core.net.toFile
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MlKitReaderOcrEngine @Inject constructor(
    @LocalizedAppContext private val context: Context,
    private val settings: AppSettings,
) : ReaderOcrService, ReaderTextRecognizer {

    override suspend fun recognize(request: OcrRequest): List<OcrTextBlock> =
        throw UnsupportedOperationException("Google OCR is unavailable in this build")

    override suspend fun recognize(sourceUri: android.net.Uri, regions: List<TextRegion>): List<OcrTextBlock> =
        throw UnsupportedOperationException("Google OCR is unavailable in this build")

    override suspend fun recognize(bitmap: Bitmap, regions: List<TextRegion>): List<OcrTextBlock> =
        throw UnsupportedOperationException("Google OCR is unavailable in this build")
}
