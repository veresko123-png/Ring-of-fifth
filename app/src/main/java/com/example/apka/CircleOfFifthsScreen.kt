package com.example.apka

import android.graphics.Paint as NativePaint
import android.graphics.Path as NativePath
import android.graphics.RectF
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

private val majorKeys = listOf("C", "G", "D", "A", "E", "B", "F#", "Db", "Ab", "Eb", "Bb", "F")
private val minorKeys = listOf("Am", "Em", "Bm", "F#m", "C#m", "G#m", "D#m", "Bbm", "Fm", "Cm", "Gm", "Dm")
private val keySignatures = listOf("0", "1♯", "2♯", "3♯", "4♯", "5♯", "6♭", "5♭", "4♭", "3♭", "2♭", "1♭")

private val segmentColors = listOf(
    Color(0xFFE53935), // C  – červená
    Color(0xFFFF7043), // G  – oranžová
    Color(0xFFFFCA28), // D  – žltá
    Color(0xFF9CCC65), // A  – zelená
    Color(0xFF26A69A), // E  – tyrkys
    Color(0xFF26C6DA), // B  – azúrová
    Color(0xFF42A5F5), // F# – modrá
    Color(0xFF5C6BC0), // Db – indigová
    Color(0xFF7E57C2), // Ab – fialová
    Color(0xFFAB47BC), // Eb – purpurová
    Color(0xFFEC407A), // Bb – ružová
    Color(0xFFEF5350), // F  – červeno-ružová
)

fun playBubbleSound() {
    try {
        val sampleRate = 44100
        val durationMs = 55
        val numSamples = sampleRate * durationMs / 1000
        val samples = ShortArray(numSamples)
        var phase = 0.0
        for (i in 0 until numSamples) {
            val progress = i.toDouble() / numSamples
            val freq = 850.0 - 450.0 * progress   // 850 → 400 Hz
            val envelope = exp(-progress * 4.5)    // rýchly exponenciálny útlm
            phase += 2.0 * PI * freq / sampleRate
            samples[i] = (envelope * 0.45 * Short.MAX_VALUE * sin(phase)).toInt().toShort()
        }
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(numSamples * 2, minBuf))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        audioTrack.write(samples, 0, numSamples)
        audioTrack.play()
        Thread.sleep(durationMs.toLong() + 30)
        audioTrack.stop()
        audioTrack.release()
    } catch (_: Exception) { }
}

@Composable
fun CircleOfFifthsScreen() {
    var rotation by remember { mutableStateOf(0f) }
    var lastAngle by remember { mutableStateOf(0f) }
    val view = LocalView.current
    val isInitial = remember { mutableStateOf(true) }

    val selectedIndex = (((-rotation / 30f).roundToInt() % 12) + 12) % 12

    LaunchedEffect(selectedIndex) {
        if (isInitial.value) {
            isInitial.value = false
            return@LaunchedEffect
        }
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        launch(Dispatchers.IO) { playBubbleSound() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F1A)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))

        // Info karta s aktuálnou tóninou
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF1E1E3A)
        ) {
            Row(
                modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KeyInfoItem("DUR", majorKeys[selectedIndex], Color.White)
                Box(modifier = Modifier.width(1.dp).height(44.dp).background(Color(0xFF333355)))
                KeyInfoItem("MOL", minorKeys[selectedIndex], Color(0xFFBBBBFF))
                Box(modifier = Modifier.width(1.dp).height(44.dp).background(Color(0xFF333355)))
                KeyInfoItem("TÓNINA", keySignatures[selectedIndex], Color(0xFFAABBCC))
            }
        }

        Spacer(Modifier.height(10.dp))

        // Koleso kruhu kvínt
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val canvasSize = minOf(maxWidth, maxHeight)
            Canvas(
                modifier = Modifier
                    .size(canvasSize)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                lastAngle = atan2(
                                    (offset.y - cy).toDouble(),
                                    (offset.x - cx).toDouble()
                                ).toFloat() * (180f / PI.toFloat())
                            },
                            onDrag = { change, _ ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val currentAngle = atan2(
                                    (change.position.y - cy).toDouble(),
                                    (change.position.x - cx).toDouble()
                                ).toFloat() * (180f / PI.toFloat())
                                var delta = currentAngle - lastAngle
                                if (delta > 180f) delta -= 360f
                                if (delta < -180f) delta += 360f
                                rotation += delta
                                lastAngle = currentAngle
                            }
                        )
                    }
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = minOf(cx, cy) - 2f

                val nativeCanvas = drawContext.canvas.nativeCanvas

                val outerR = maxR
                val majorInnerR = maxR * 0.665f
                val minorInnerR = maxR * 0.445f
                val sigInnerR = maxR * 0.285f

                nativeCanvas.save()
                nativeCanvas.rotate(rotation, cx, cy)

                // Segmenty
                for (i in 0..11) {
                    val baseAngle = -90f + i * 30f
                    val start = baseAngle - 13.5f
                    val sweep = 27f
                    val col = segmentColors[i]
                    val isSelected = i == selectedIndex
                    val paint = NativePaint().apply { isAntiAlias = true }

                    // Vonkajší prsteň – dur tóniny
                    paint.color = col.toArgb()
                    drawNativeRingSegment(nativeCanvas, cx, cy, majorInnerR, outerR, start, sweep, paint)

                    // Stredný prsteň – mol tóniny
                    paint.color = col.copy(alpha = if (isSelected) 0.85f else 0.60f).toArgb()
                    drawNativeRingSegment(nativeCanvas, cx, cy, minorInnerR, majorInnerR - 1f, start, sweep, paint)

                    // Vnútorný prsteň – predznamenania
                    paint.color = col.copy(alpha = if (isSelected) 0.52f else 0.28f).toArgb()
                    drawNativeRingSegment(nativeCanvas, cx, cy, sigInnerR, minorInnerR - 1f, start, sweep, paint)

                    // Biely zvýrazňovací lem pre aktívny segment – orezaný na hranice segmentu
                    if (isSelected) {
                        val wedgeClip = NativePath().apply {
                            arcTo(RectF(cx - outerR, cy - outerR, cx + outerR, cy + outerR), start, sweep, true)
                            arcTo(RectF(cx - sigInnerR, cy - sigInnerR, cx + sigInnerR, cy + sigInnerR), start + sweep, -sweep, false)
                            close()
                        }
                        nativeCanvas.save()
                        nativeCanvas.clipPath(wedgeClip)
                        val hlPaint = NativePaint().apply {
                            isAntiAlias = true
                            style = NativePaint.Style.STROKE
                            strokeWidth = maxR * 0.028f
                            color = android.graphics.Color.argb(230, 255, 255, 255)
                        }
                        drawNativeRingSegment(nativeCanvas, cx, cy, majorInnerR, outerR, start, sweep, hlPaint)
                        drawNativeRingSegment(nativeCanvas, cx, cy, minorInnerR, majorInnerR - 1f, start, sweep, hlPaint)
                        drawNativeRingSegment(nativeCanvas, cx, cy, sigInnerR, minorInnerR - 1f, start, sweep, hlPaint)
                        nativeCanvas.restore()
                    }
                }

                // Stred
                nativeCanvas.drawCircle(
                    cx, cy, sigInnerR - 2f,
                    NativePaint().apply {
                        isAntiAlias = true
                        color = android.graphics.Color.rgb(10, 10, 22)
                    }
                )

                // Paints pre text
                val majorPaint = NativePaint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.WHITE
                    textAlign = NativePaint.Align.CENTER
                    textSize = maxR * 0.125f
                    typeface = Typeface.DEFAULT_BOLD
                }
                val minorPaint = NativePaint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.argb(215, 200, 200, 255)
                    textAlign = NativePaint.Align.CENTER
                    textSize = maxR * 0.082f
                    typeface = Typeface.DEFAULT
                }
                val sigPaint = NativePaint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.argb(195, 170, 185, 200)
                    textAlign = NativePaint.Align.CENTER
                    textSize = maxR * 0.070f
                    typeface = Typeface.DEFAULT
                }

                for (i in 0..11) {
                    val angle = -90f + i * 30f
                    val isSelected = i == selectedIndex

                    val useMajorPaint = if (isSelected) NativePaint(majorPaint).apply {
                        textSize = maxR * 0.138f
                        color = android.graphics.Color.WHITE
                    } else majorPaint

                    val useMinorPaint = if (isSelected) NativePaint(minorPaint).apply {
                        color = android.graphics.Color.WHITE
                        textSize = maxR * 0.090f
                    } else minorPaint

                    val useSigPaint = if (isSelected) NativePaint(sigPaint).apply {
                        color = android.graphics.Color.argb(255, 210, 225, 240)
                    } else sigPaint

                    drawTextInRingSegment(nativeCanvas, majorKeys[i], cx, cy, (outerR + majorInnerR) / 2f, angle, useMajorPaint)
                    drawTextInRingSegment(nativeCanvas, minorKeys[i], cx, cy, (majorInnerR + minorInnerR) / 2f, angle, useMinorPaint)
                    drawTextInRingSegment(nativeCanvas, keySignatures[i], cx, cy, (minorInnerR + sigInnerR) / 2f, angle, useSigPaint)
                }

                nativeCanvas.restore()

                // Indikátor (fixný) – trojuholník ukazujúci dole
                val indPaint = NativePaint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.WHITE
                    style = NativePaint.Style.FILL
                }
                val tipY = cy - outerR + 3f
                val triPath = NativePath().apply {
                    moveTo(cx, tipY)
                    lineTo(cx - 15f, tipY - 28f)
                    lineTo(cx + 15f, tipY - 28f)
                    close()
                }
                nativeCanvas.drawPath(triPath, indPaint)

                val shadowPaint = NativePaint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.argb(60, 255, 255, 255)
                    style = NativePaint.Style.STROKE
                    strokeWidth = 2f
                }
                nativeCanvas.drawLine(cx - 20f, tipY - 1f, cx + 20f, tipY - 1f, shadowPaint)
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Potiahnutím prstom otočte kruh",
            color = Color(0xFF444466),
            fontSize = 13.sp
        )
        Spacer(Modifier.height(16.dp))
    }
}

private fun drawNativeRingSegment(
    canvas: android.graphics.Canvas,
    cx: Float, cy: Float,
    innerR: Float, outerR: Float,
    startAngle: Float, sweepAngle: Float,
    paint: NativePaint
) {
    val path = NativePath()
    path.arcTo(RectF(cx - outerR, cy - outerR, cx + outerR, cy + outerR), startAngle, sweepAngle, true)
    path.arcTo(RectF(cx - innerR, cy - innerR, cx + innerR, cy + innerR), startAngle + sweepAngle, -sweepAngle, false)
    path.close()
    canvas.drawPath(path, paint)
}

private fun drawTextInRingSegment(
    canvas: android.graphics.Canvas,
    text: String,
    cx: Float, cy: Float,
    radius: Float,
    angleDeg: Float,
    paint: NativePaint
) {
    val rad = (angleDeg * PI / 180.0).toFloat()
    val x = cx + radius * cos(rad)
    val y = cy + radius * sin(rad)
    canvas.save()
    canvas.translate(x, y)
    canvas.rotate(angleDeg + 90f)
    val baseline = (paint.descent() - paint.ascent()) / 2f - paint.descent()
    canvas.drawText(text, 0f, baseline, paint)
    canvas.restore()
}

@Composable
private fun KeyInfoItem(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color(0xFF666688), fontSize = 10.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(2.dp))
        Text(value, color = valueColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
