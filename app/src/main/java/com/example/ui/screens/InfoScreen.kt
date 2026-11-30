package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.SensorHardwareInfo
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedRed
import com.example.ui.theme.LocalInstrumentPalette
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(
    hardwareInfo: SensorHardwareInfo,
    isFlashlightAvailable: Boolean,
    onBack: () -> Unit
) {
    val palette = LocalInstrumentPalette.current

    Scaffold(
        containerColor = palette.chassisBg,
        topBar = {
            TopAppBar(
                title = { Text("Info & Honest Limits", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("info_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.panelSurface,
                    titleContentColor = palette.textPrimary,
                    navigationIconContentColor = palette.textPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionCard(title = "HONEST LIMITS — FOR INDICATION ONLY") {
                Text(
                    text = "Green means a stronger magnetic field, red means weaker. This is field strength only, not a health reading.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.traceAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Gauss Power is a consumer-grade magnetic field indicator built on your smartphone's internal magnetometer.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = LedAmber
                )
                Spacer(modifier = Modifier.height(8.dp))
                LimitBullet("Consumer Accuracy: Smartphone magnetometers are typically accurate only within a few microtesla (µT) and usually saturate around ±2000 µT (±20 Gauss). Readings are FOR INDICATION ONLY.")
                LimitBullet("Strong Magnet Warning: Placing strong neodymium or industrial magnets directly against the phone can saturate or temporarily disturb the sensor and compass calibration. Keep strong magnets at a safe distance.")
                LimitBullet("What This App Cannot Do: Gauss Power CANNOT detect hidden electrical wires, hidden cameras, listening bugs, ghosts, paranormal activity, or any safety hazard.")
                LimitBullet("What The Colours Mean: Green and STRONG mean a stronger magnetic field near the phone, red and WEAK mean little or none. This is only field strength. It is not a health measurement, and the ECG shape is a visual effect, not a heart or blood-flow reading.")
                LimitBullet("Never for Safety-Critical Work: Do not use this app for electrical safety verification, medical implant clearance (e.g. pacemakers), industrial compliance, or navigation.")
                LimitBullet("AC Mode Note: Per-axis AC RMS and FFT frequency estimates depend on your phone's maximum sensor sample rate (often 50–100 Hz) and are strictly FOR INDICATION ONLY.")
            }

            SectionCard(title = "100% OFFLINE PRIVACY GUARANTEE") {
                Text(
                    text = "Gauss Power requests NO INTERNET permission, contains NO ads, NO analytics, NO telemetry, and NO network libraries. All saved readings, calibration constants, and preferences remain strictly on your device unless you explicitly share an exported CSV via the Android system share sheet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }

            SectionCard(title = "DETECTED HARDWARE SENSOR") {
                SpecRow("Magnetometer Present", if (hardwareInfo.hasMagnetometer) "Yes" else "No")
                SpecRow("Sensor Name", hardwareInfo.sensorName)
                SpecRow("Vendor", hardwareInfo.sensorVendor)
                SpecRow("Reported Max Range", String.format(Locale.US, "±%.0f µT (%.1f G)", hardwareInfo.maxRangeUt, hardwareInfo.maxRangeUt / 100f))
                SpecRow("Reported Resolution", String.format(Locale.US, "%.4f µT", hardwareInfo.resolutionUt))
                SpecRow("Uncalibrated Sensor", if (hardwareInfo.hasUncalibratedMagnetometer) "Supported" else "Unavailable")
                SpecRow("Torch Blink Capable", if (isFlashlightAvailable) "Yes (zero camera permission)" else "No")
            }

            SectionCard(title = "UNITS & CONVERSIONS") {
                Text(
                    text = "• 1 Gauss (G) = 100 microtesla (µT) = 1,000 milligauss (mG)\n" +
                        "• 1 milligauss (mG) = 0.1 microtesla (µT)\n" +
                        "• Earth's natural magnetic field is typically 25–65 µT (0.25–0.65 G).\n" +
                        "• Magnitude = √(x² + y² + z²); Baseline mode shows |magnitude − baseline|.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }

            Text(
                text = "Gauss Power · Pure Offline Hardware Tester",
                style = MaterialTheme.typography.labelSmall,
                color = LedRed.copy(alpha = 0f) // subtle bottom breathing space
            )
        }
    }
}

@Composable
private fun LimitBullet(text: String) {
    val palette = LocalInstrumentPalette.current
    Text(
        text = "• $text",
        style = MaterialTheme.typography.bodySmall,
        color = palette.textPrimary,
        modifier = Modifier.padding(vertical = 3.dp)
    )
}

@Composable
private fun SpecRow(label: String, value: String) {
    val palette = LocalInstrumentPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Text(value, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
    }
}
