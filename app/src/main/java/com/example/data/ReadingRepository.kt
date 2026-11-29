package com.example.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.domain.MagneticMath
import com.example.domain.MagneticUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReadingRepository(
    private val dao: SavedReadingDao
) {
    val allReadings: Flow<List<SavedReadingEntity>> = dao.getAllReadings()

    fun searchReadings(query: String): Flow<List<SavedReadingEntity>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) dao.getAllReadings() else dao.searchReadings(trimmed)
    }

    suspend fun saveReading(reading: SavedReadingEntity): Long = dao.insertReading(reading)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun deleteAll() = dao.deleteAll()

    /**
     * Build a CSV file inside the app's private cache directory and expose a read-only
     * FileProvider content URI for the Android system share sheet (zero storage permissions needed).
     */
    suspend fun exportReadingsToCsvUri(
        context: Context,
        readings: List<SavedReadingEntity>
    ): Uri = withContext(Dispatchers.IO) {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(exportsDir, "gauss_power_readings_$stamp.csv")
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)

        val sb = StringBuilder()
        sb.appendLine("timestamp,mode,level,signal_gauss,signal_ut,magnitude_ut,baseline_ut,x_ut,y_ut,z_ut,ac_rms_ut,unit,note")
        for (r in readings) {
            val ts = isoFormatter.format(Date(r.timestampMillis))
            val signalGauss = MagneticMath.convertFromMicroTesla(r.signalUt, MagneticUnit.GAUSS)
            val escapedNote = escapeCsv(r.note)
            sb.appendLine(
                String.format(
                    Locale.US,
                    "%s,%s,%s,%.4f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%s,%s",
                    ts,
                    escapeCsv(r.modeName),
                    escapeCsv(r.levelName),
                    signalGauss,
                    r.signalUt,
                    r.magnitudeUt,
                    r.baselineUt,
                    r.xUt,
                    r.yUt,
                    r.zUt,
                    r.acRmsUt,
                    escapeCsv(r.unitName),
                    escapedNote
                )
            )
        }
        outFile.writeText(sb.toString(), Charsets.UTF_8)

        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
    }

    private fun escapeCsv(raw: String): String {
        val clean = raw.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(',') || clean.contains('"')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
