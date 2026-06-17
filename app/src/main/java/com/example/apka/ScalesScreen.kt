package com.example.apka

import android.graphics.Paint as NativePaint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Shared music data (used also by FretboardScreen)
val noteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
// String order top→bottom: high E, B, G, D, A, low E
val openStrings = intArrayOf(4, 11, 7, 2, 9, 4)

data class Scale(val name: String, val intervals: IntArray)

val scales = listOf(
    Scale("Dur (Ionická)",        intArrayOf(0, 2, 4, 5, 7, 9, 11)),
    Scale("Prirodzená mol",       intArrayOf(0, 2, 3, 5, 7, 8, 10)),
    Scale("Pentatonika dur",      intArrayOf(0, 2, 4, 7, 9)),
    Scale("Pentatonika mol",      intArrayOf(0, 3, 5, 7, 10)),
    Scale("Blues",                intArrayOf(0, 3, 5, 6, 7, 10)),
    Scale("Dorická",              intArrayOf(0, 2, 3, 5, 7, 9, 10)),
    Scale("Frýgická",             intArrayOf(0, 1, 3, 5, 7, 8, 10)),
    Scale("Mixolydická",          intArrayOf(0, 2, 4, 5, 7, 9, 10)),
    Scale("Harmonická mol",       intArrayOf(0, 2, 3, 5, 7, 8, 11)),
    Scale("Melodická mol",        intArrayOf(0, 2, 3, 5, 7, 9, 11)),
)

@Composable
fun ScalesScreen() {
    var selectedRoot by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F1A))
    ) {
        Spacer(Modifier.height(8.dp))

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
                        .clickable { selectedRoot = idx },
                    contentAlignment = Alignment.Center
                ) {
                    Text(name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(scales) { scale ->
                ScaleCard(scale = scale, rootNote = selectedRoot)
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun ScaleCard(scale: Scale, rootNote: Int) {
    val scaleNotes = remember(rootNote, scale.name) {
        scale.intervals.map { (rootNote + it) % 12 }.toSet()
    }
    // Box-1 position: root on low E (openStrings[5] = 4)
    val startFret = remember(rootNote) {
        var f = (rootNote - openStrings[5] + 12) % 12
        if (f == 0) f = 12
        f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1A1A2E), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            "${noteNames[rootNote]} ${scale.name}",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        MiniFretboard(
            rootNote = rootNote,
            scaleNotes = scaleNotes,
            startFret = startFret,
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
        )
    }
}

@Composable
fun MiniFretboard(
    rootNote: Int,
    scaleNotes: Set<Int>,
    startFret: Int,
    modifier: Modifier = Modifier
) {
    val numFrets = 5
    val numStrings = 6

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padL = 30f
        val padR = 8f
        val padT = 10f
        val padB = 20f

        val fretW = (w - padL - padR) / numFrets
        val stringSp = (h - padT - padB) / (numStrings - 1)
        val dotR = minOf(fretW * 0.27f, stringSp * 0.37f)
        val nc = drawContext.canvas.nativeCanvas

        // Nut / position border
        val isAtNut = startFret == 1
        drawLine(
            color = if (isAtNut) Color(0xFFCCCCDD) else Color(0xFF444455),
            start = Offset(padL, padT),
            end = Offset(padL, h - padB),
            strokeWidth = if (isAtNut) 5f else 2f
        )
        for (f in 1..numFrets) {
            drawLine(
                Color(0xFF3A3A55),
                Offset(padL + f * fretW, padT),
                Offset(padL + f * fretW, h - padB),
                strokeWidth = 1.5f
            )
        }
        for (s in 0 until numStrings) {
            val y = padT + s * stringSp
            drawLine(
                Color(0xFF556677),
                Offset(padL, y),
                Offset(w - padR, y),
                strokeWidth = 1f + s * 0.35f
            )
        }

        // Fret number labels
        val labelPaint = NativePaint().apply {
            isAntiAlias = true
            color = android.graphics.Color.argb(110, 160, 160, 190)
            textSize = dotR * 1.1f
            textAlign = NativePaint.Align.CENTER
            typeface = Typeface.DEFAULT
        }
        for (f in 0 until numFrets) {
            nc.drawText("${startFret + f}", padL + (f + 0.5f) * fretW, h - 2f, labelPaint)
        }

        // Note dots
        val notePaint = NativePaint().apply {
            isAntiAlias = true
            textAlign = NativePaint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        for (s in 0 until numStrings) {
            val y = padT + s * stringSp
            for (f in 0 until numFrets) {
                val note = (openStrings[s] + startFret + f) % 12
                if (note in scaleNotes) {
                    val x = padL + (f + 0.5f) * fretW
                    val isRoot = note == rootNote
                    notePaint.style = NativePaint.Style.FILL
                    notePaint.color = if (isRoot)
                        android.graphics.Color.rgb(220, 70, 70)
                    else
                        android.graphics.Color.rgb(75, 75, 195)
                    nc.drawCircle(x, y, dotR, notePaint)
                    notePaint.color = android.graphics.Color.WHITE
                    notePaint.textSize = dotR * if (noteNames[note].length > 1) 0.70f else 0.86f
                    nc.drawText(noteNames[note], x, y + notePaint.textSize * 0.38f, notePaint)
                }
            }
        }
    }
}
