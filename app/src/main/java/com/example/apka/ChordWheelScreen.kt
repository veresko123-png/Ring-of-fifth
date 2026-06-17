package com.example.apka

import android.graphics.Paint as NativePaint
import android.graphics.Path as NativePath
import android.graphics.RectF
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private enum class ChordQuality { MAJOR, MINOR, DIM }

private data class DiatonicChord(
    val semitone: Int,
    val quality: ChordQuality,
    val roman: String
)

private val majorDiatonics = listOf(
    DiatonicChord(0,  ChordQuality.MAJOR, "I"),
    DiatonicChord(2,  ChordQuality.MINOR, "ii"),
    DiatonicChord(4,  ChordQuality.MINOR, "iii"),
    DiatonicChord(5,  ChordQuality.MAJOR, "IV"),
    DiatonicChord(7,  ChordQuality.MAJOR, "V"),
    DiatonicChord(9,  ChordQuality.MINOR, "vi"),
    DiatonicChord(11, ChordQuality.DIM,   "vii°"),
)

private val minorDiatonics = listOf(
    DiatonicChord(0,  ChordQuality.MINOR, "i"),
    DiatonicChord(2,  ChordQuality.DIM,   "ii°"),
    DiatonicChord(3,  ChordQuality.MAJOR, "III"),
    DiatonicChord(5,  ChordQuality.MINOR, "iv"),
    DiatonicChord(7,  ChordQuality.MINOR, "v"),
    DiatonicChord(8,  ChordQuality.MAJOR, "VI"),
    DiatonicChord(10, ChordQuality.MAJOR, "VII"),
)

private fun chordDisplayName(rootSemitone: Int, quality: ChordQuality): String {
    val root = noteNames[rootSemitone % 12]
    return when (quality) {
        ChordQuality.MAJOR -> root
        ChordQuality.MINOR -> "${root}m"
        ChordQuality.DIM   -> "${root}°"
    }
}

private fun chordNotesList(rootSemitone: Int, quality: ChordQuality): List<String> {
    val intervals = when (quality) {
        ChordQuality.MAJOR -> intArrayOf(0, 4, 7)
        ChordQuality.MINOR -> intArrayOf(0, 3, 7)
        ChordQuality.DIM   -> intArrayOf(0, 3, 6)
    }
    return intervals.map { noteNames[(rootSemitone + it) % 12] }
}

@Composable
fun ChordWheelScreen() {
    var selectedRoot by remember { mutableIntStateOf(0) }
    var isMajor by remember { mutableStateOf(true) }
    var selectedChordIdx by remember { mutableIntStateOf(0) }
    val view = LocalView.current
    val isInitial = remember { mutableStateOf(true) }

    val diatonics = if (isMajor) majorDiatonics else minorDiatonics

    LaunchedEffect(selectedChordIdx) {
        if (isInitial.value) { isInitial.value = false; return@LaunchedEffect }
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        launch(Dispatchers.IO) { playBubbleSound() }
    }
    val selChord = diatonics[selectedChordIdx]
    val chordRoot = (selectedRoot + selChord.semitone) % 12

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F1A)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))

        // Root selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            noteNames.forEachIndexed { idx, name ->
                val sel = idx == selectedRoot
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(
                            if (sel) Color(0xFF7B68EE) else Color(0xFF1E1E3A),
                            CircleShape
                        )
                        .clickable { selectedRoot = idx; selectedChordIdx = 0 },
                    contentAlignment = Alignment.Center
                ) {
                    Text(name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Dur / Mol toggle
        Row(
            modifier = Modifier
                .background(Color(0xFF1A1A2E), RoundedCornerShape(10.dp))
                .padding(3.dp)
        ) {
            listOf(true to "DUR", false to "MOL").forEach { (maj, label) ->
                Box(
                    modifier = Modifier
                        .background(
                            if (isMajor == maj) Color(0xFF7B68EE) else Color.Transparent,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { isMajor = maj; selectedChordIdx = 0 }
                        .padding(horizontal = 26.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Wheel
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val canvasSize = minOf(maxWidth, maxHeight)
            ChordWheelCanvas(
                keyRoot = selectedRoot,
                isMajor = isMajor,
                diatonics = diatonics,
                selectedIdx = selectedChordIdx,
                onSelect = { selectedChordIdx = it },
                modifier = Modifier.size(canvasSize)
            )
        }

        // Info card for selected chord
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF1E1E3A)
        ) {
            Row(
                modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    selChord.roman,
                    color = Color(0xFF888899),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        chordDisplayName(chordRoot, selChord.quality),
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        chordNotesList(chordRoot, selChord.quality).joinToString(" – "),
                        color = Color(0xFFBBBBFF),
                        fontSize = 16.sp
                    )
                }
                Text(
                    when (selChord.quality) {
                        ChordQuality.MAJOR -> "dur"
                        ChordQuality.MINOR -> "mol"
                        ChordQuality.DIM   -> "zním."
                    },
                    color = Color(0xFF888899),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ChordWheelCanvas(
    keyRoot: Int,
    isMajor: Boolean,
    diatonics: List<DiatonicChord>,
    selectedIdx: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var w by remember { mutableStateOf(0f) }
    var h by remember { mutableStateOf(0f) }

    Canvas(
        modifier = modifier.pointerInput(diatonics) {
            detectTapGestures { offset ->
                val cx = w / 2f
                val cy = h / 2f
                val maxR = minOf(cx, cy) - 4f
                val innerR = maxR * 0.36f
                val dx = offset.x - cx
                val dy = offset.y - cy
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < innerR || dist > maxR) return@detectTapGestures
                var angle = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                if (angle < 0) angle += 360f
                val segAngle = 360f / diatonics.size
                val idx = (((angle + 90f) / segAngle).toInt() % diatonics.size)
                onSelect(idx)
            }
        }
    ) {
        w = size.width
        h = size.height
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = minOf(cx, cy) - 4f
        val innerR = maxR * 0.36f
        val nc = drawContext.canvas.nativeCanvas

        val segCount = diatonics.size
        val segAngle = 360f / segCount
        val gap = 1.2f

        for (i in 0 until segCount) {
            val startAngle = -90f + i * segAngle - segAngle / 2f + gap / 2f
            val sweep = segAngle - gap
            val chord = diatonics[i]
            val isSelected = i == selectedIdx

            val baseColor = when (chord.quality) {
                ChordQuality.MAJOR -> Color(0xFF7B68EE)
                ChordQuality.MINOR -> Color(0xFF4488CC)
                ChordQuality.DIM   -> Color(0xFF7A5A9A)
            }

            val fillAlpha = if (isSelected) 1f else 0.40f
            val segFill = NativePaint().apply {
                isAntiAlias = true
                color = baseColor.copy(alpha = fillAlpha).toArgb()
                style = NativePaint.Style.FILL
            }
            val segPath = NativePath().apply {
                arcTo(RectF(cx - maxR, cy - maxR, cx + maxR, cy + maxR), startAngle, sweep, true)
                arcTo(RectF(cx - innerR, cy - innerR, cx + innerR, cy + innerR), startAngle + sweep, -sweep, false)
                close()
            }
            nc.drawPath(segPath, segFill)

            if (isSelected) {
                val hlPaint = NativePaint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.argb(220, 255, 255, 255)
                    style = NativePaint.Style.STROKE
                    strokeWidth = maxR * 0.022f
                }
                nc.save()
                nc.clipPath(segPath)
                nc.drawPath(segPath, hlPaint)
                nc.restore()
            }

            // Label text (chord name + roman)
            val midAngleDeg = -90f + i * segAngle
            val midRad = (midAngleDeg * PI / 180.0).toFloat()
            val textR = (innerR + maxR) / 2f
            val tx = cx + textR * cos(midRad)
            val ty = cy + textR * sin(midRad)

            val chordRoot = (keyRoot + chord.semitone) % 12
            val name = chordDisplayName(chordRoot, chord.quality)

            val namePaint = NativePaint().apply {
                isAntiAlias = true
                color = android.graphics.Color.argb(if (isSelected) 255 else 180, 255, 255, 255)
                textAlign = NativePaint.Align.CENTER
                textSize = maxR * 0.112f
                typeface = Typeface.DEFAULT_BOLD
            }
            val romanPaint = NativePaint().apply {
                isAntiAlias = true
                color = android.graphics.Color.argb(if (isSelected) 200 else 120, 200, 200, 255)
                textAlign = NativePaint.Align.CENTER
                textSize = maxR * 0.070f
                typeface = Typeface.DEFAULT
            }

            nc.save()
            nc.translate(tx, ty)
            nc.rotate(midAngleDeg + 90f)
            val nameH = (namePaint.descent() - namePaint.ascent())
            nc.drawText(name, 0f, -nameH * 0.05f, namePaint)
            nc.drawText(chord.roman, 0f, nameH * 0.82f, romanPaint)
            nc.restore()
        }

        // Center circle
        val centerFill = NativePaint().apply {
            isAntiAlias = true
            color = android.graphics.Color.rgb(15, 15, 28)
            style = NativePaint.Style.FILL
        }
        nc.drawCircle(cx, cy, innerR - 2f, centerFill)

        val keyPaint = NativePaint().apply {
            isAntiAlias = true
            color = android.graphics.Color.WHITE
            textAlign = NativePaint.Align.CENTER
            textSize = innerR * 0.50f
            typeface = Typeface.DEFAULT_BOLD
        }
        val subPaint = NativePaint().apply {
            isAntiAlias = true
            color = android.graphics.Color.argb(150, 170, 170, 220)
            textAlign = NativePaint.Align.CENTER
            textSize = innerR * 0.26f
            typeface = Typeface.DEFAULT
        }
        val totalH = keyPaint.textSize + subPaint.textSize * 1.3f
        nc.drawText(noteNames[keyRoot], cx, cy - totalH / 2f + keyPaint.textSize * 0.75f, keyPaint)
        nc.drawText(if (isMajor) "DUR" else "MOL", cx, cy - totalH / 2f + keyPaint.textSize + subPaint.textSize * 1.1f, subPaint)
    }
}
