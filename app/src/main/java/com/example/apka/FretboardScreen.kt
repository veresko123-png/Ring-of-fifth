package com.example.apka

import android.content.res.Configuration
import android.graphics.Paint as NativePaint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Portrait (vertical): Low E left → High E right
private val fbOpenStrings  = intArrayOf(4, 9, 2, 7, 11, 4)
private val fbStringLabels = listOf("E", "A", "D", "G", "B", "e")
private val fbStringThick  = floatArrayOf(3.2f, 2.4f, 1.8f, 1.3f, 0.9f, 0.65f)

// Landscape (horizontal): High E top → Low E bottom  (reuses openStrings from ScalesScreen)
private val lsStringLabels = listOf("e", "B", "G", "D", "A", "E")
private val lsStringThick  = floatArrayOf(0.65f, 0.9f, 1.3f, 1.8f, 2.4f, 3.2f)

private val markerFrets = setOf(3, 5, 7, 9, 12)

@Composable
fun FretboardScreen() {
    var root by remember { mutableIntStateOf(0) }
    var scaleIdx by remember { mutableIntStateOf(0) }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val scaleNotes = remember(root, scaleIdx) {
        scales[scaleIdx].intervals.map { (root + it) % 12 }.toSet()
    }

    if (isLandscape) {
        LandscapeLayout(root, scaleNotes, scaleIdx, { root = it }, { scaleIdx = it })
    } else {
        PortraitLayout(root, scaleNotes, scaleIdx, { root = it }, { scaleIdx = it })
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// LANDSCAPE  –  compact selectors on top, horizontal fretboard fills the rest
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun LandscapeLayout(
    root: Int, scaleNotes: Set<Int>, scaleIdx: Int,
    onRoot: (Int) -> Unit, onScale: (Int) -> Unit
) {
    Column(Modifier.fillMaxSize().background(Color(0xFF0F0F1A))) {

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            noteNames.forEachIndexed { i, name ->
                val sel = i == root
                Box(
                    Modifier.size(30.dp)
                        .background(if (sel) Color(0xFFFF6B6B) else Color(0xFF1E1E3A), CircleShape)
                        .clickable { onRoot(i) },
                    contentAlignment = Alignment.Center
                ) { Text(name, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
            }
        }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            scales.forEachIndexed { i, scale ->
                val sel = i == scaleIdx
                Box(
                    Modifier.background(
                        if (sel) Color(0xFF7B68EE) else Color(0xFF1E1E3A),
                        RoundedCornerShape(6.dp)
                    ).clickable { onScale(i) }.padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        scale.name.split(" ").first(),
                        color = Color.White, fontSize = 10.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        HorizontalFretboard(
            root, scaleNotes,
            Modifier.fillMaxSize().padding(start = 4.dp, end = 4.dp, bottom = 4.dp)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// PORTRAIT  –  selectors + legend + vertical scrollable fretboard
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PortraitLayout(
    root: Int, scaleNotes: Set<Int>, scaleIdx: Int,
    onRoot: (Int) -> Unit, onScale: (Int) -> Unit
) {
    Column(Modifier.fillMaxSize().background(Color(0xFF0F0F1A))) {
        Spacer(Modifier.height(8.dp))

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            noteNames.forEachIndexed { i, name ->
                val sel = i == root
                Box(
                    Modifier.size(38.dp)
                        .background(if (sel) Color(0xFFFF6B6B) else Color(0xFF1E1E3A), CircleShape)
                        .clickable { onRoot(i) },
                    contentAlignment = Alignment.Center
                ) { Text(name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            scales.forEachIndexed { i, scale ->
                val sel = i == scaleIdx
                Box(
                    Modifier.background(
                        if (sel) Color(0xFF7B68EE) else Color(0xFF1E1E3A),
                        RoundedCornerShape(8.dp)
                    ).clickable { onScale(i) }.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        scale.name.split(" ").first(),
                        color = Color.White, fontSize = 12.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FbLegend(Color(0xFFDC5050), "Root")
            FbLegend(Color(0xFF4B4BC3), "Scale tone")
            FbLegend(Color(0xFF1E1E32), "Other")
        }

        Spacer(Modifier.height(6.dp))

        Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
            VerticalFretboard(root, scaleNotes, Modifier.fillMaxWidth().height(900.dp))
        }
    }
}

@Composable
private fun FbLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).background(color, CircleShape))
        Spacer(Modifier.width(4.dp))
        Text(label, color = Color(0xFF888899), fontSize = 12.sp)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// HORIZONTAL FRETBOARD  (landscape)
// strings top→bottom: high e, B, G, D, A, E   (uses openStrings from ScalesScreen)
// frets left→right: open strings | nut | fret 1 … 12
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HorizontalFretboard(rootNote: Int, scaleNotes: Set<Int>, modifier: Modifier) {
    val numStrings = 6
    val numFrets   = 12
    val numCols    = numFrets + 1   // col 0 = open strings

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val padL = 32f     // string labels
        val padR = 8f
        val padT = 8f
        val padB = 22f     // fret numbers

        val colW     = (w - padL - padR) / numCols
        val stringSp = (h - padT - padB) / (numStrings - 1)
        val dotR     = minOf(colW * 0.36f, stringSp * 0.40f)
        val nc       = drawContext.canvas.nativeCanvas

        fun sy(s: Int) = padT + s * stringSp
        fun cx(col: Int) = padL + (col + 0.5f) * colW
        val nutX = padL + colW

        // Inlay markers
        val inlayPaint = NativePaint().apply {
            isAntiAlias = true; style = NativePaint.Style.FILL
            color = android.graphics.Color.argb(38, 200, 200, 255)
        }
        for (f in 1..numFrets) {
            if (f in markerFrets) {
                val x = cx(f)
                if (f == 12) {
                    nc.drawCircle(x, padT + stringSp * 1.5f, dotR * 0.38f, inlayPaint)
                    nc.drawCircle(x, padT + stringSp * 3.5f, dotR * 0.38f, inlayPaint)
                } else {
                    nc.drawCircle(x, padT + stringSp * 2.5f, dotR * 0.38f, inlayPaint)
                }
            }
        }

        // Nut
        drawLine(Color(0xFFBBBBCC), Offset(nutX, padT - 4f), Offset(nutX, h - padB + 4f), 5f)

        // Fret lines
        for (f in 2..numCols) {
            val x = padL + f * colW
            drawLine(Color(0xFF3E3E58), Offset(x, padT - 4f), Offset(x, h - padB + 4f), 1.5f)
        }

        // String lines
        for (s in 0 until numStrings) {
            drawLine(Color(0xFF7A8B9C), Offset(padL, sy(s)), Offset(w - padR, sy(s)), lsStringThick[s])
        }

        // String labels (left)
        val lblPaint = NativePaint().apply {
            isAntiAlias = true; textAlign = NativePaint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD; textSize = dotR * 0.88f
        }
        for (s in 0 until numStrings) {
            val note = openStrings[s] % 12
            lblPaint.color = when {
                note == rootNote   -> android.graphics.Color.argb(240, 255, 255, 255)
                note in scaleNotes -> android.graphics.Color.argb(180, 210, 210, 255)
                else               -> android.graphics.Color.argb(100, 150, 150, 180)
            }
            nc.drawText(lsStringLabels[s], padL * 0.44f, sy(s) + lblPaint.textSize * 0.38f, lblPaint)
        }

        // Fret numbers (bottom)
        val fretNumPaint = NativePaint().apply {
            isAntiAlias = true; textAlign = NativePaint.Align.CENTER
            typeface = Typeface.DEFAULT; textSize = dotR * 0.78f
        }
        for (f in 1..numFrets) {
            fretNumPaint.color = if (f in markerFrets)
                android.graphics.Color.argb(190, 200, 200, 255)
            else
                android.graphics.Color.argb(85, 150, 150, 180)
            nc.drawText("$f", cx(f), h - 2f, fretNumPaint)
        }
        fretNumPaint.color = android.graphics.Color.argb(85, 150, 150, 180)
        nc.drawText("o", cx(0), h - 2f, fretNumPaint)

        // Note dots
        val notePaint = NativePaint().apply {
            isAntiAlias = true; textAlign = NativePaint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        for (s in 0 until numStrings) {
            val openNote = openStrings[s]   // high E→low E
            val y = sy(s)
            for (col in 0 until numCols) {
                val note   = (openNote + col) % 12
                val isRoot = note == rootNote
                val inScale = note in scaleNotes
                val x = cx(col)
                val r = if (col == 0) dotR * 0.80f else dotR

                notePaint.style = NativePaint.Style.FILL
                notePaint.color = when {
                    isRoot  -> android.graphics.Color.rgb(220, 80, 80)
                    inScale -> android.graphics.Color.rgb(75, 75, 195)
                    else    -> android.graphics.Color.rgb(28, 28, 48)
                }
                nc.drawCircle(x, y, r, notePaint)
                notePaint.color = when {
                    isRoot  -> android.graphics.Color.WHITE
                    inScale -> android.graphics.Color.argb(230, 200, 200, 255)
                    else    -> android.graphics.Color.argb(58, 150, 150, 180)
                }
                notePaint.textSize = r * if (noteNames[note].length > 1) 0.65f else 0.82f
                nc.drawText(noteNames[note], x, y + notePaint.textSize * 0.38f, notePaint)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// VERTICAL FRETBOARD  (portrait)
// strings left→right: Low E, A, D, G, B, high e
// frets top→bottom: open strings | nut | fret 1 … 12
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun VerticalFretboard(rootNote: Int, scaleNotes: Set<Int>, modifier: Modifier) {
    val numStrings = 6
    val numFrets   = 12

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val padL = 46f
        val padR = 14f
        val padT = 52f
        val padB = 20f

        val fretH    = (h - padT - padB) / numFrets
        val stringSp = (w - padL - padR) / (numStrings - 1)
        val dotR     = minOf(stringSp * 0.30f, fretH * 0.34f)
        val nc       = drawContext.canvas.nativeCanvas

        fun sx(s: Int)    = padL + s * stringSp
        fun fretTopY(f: Int) = padT + f * fretH
        fun fretMidY(f: Int) = fretTopY(f) + fretH / 2f

        // String header labels
        val hdrPaint = NativePaint().apply {
            isAntiAlias = true; textAlign = NativePaint.Align.CENTER
            textSize = dotR * 1.1f; typeface = Typeface.DEFAULT_BOLD
        }
        for (s in 0 until numStrings) {
            val note = fbOpenStrings[s] % 12
            hdrPaint.color = when {
                note == rootNote   -> android.graphics.Color.argb(220, 255, 255, 255)
                note in scaleNotes -> android.graphics.Color.argb(180, 200, 200, 255)
                else               -> android.graphics.Color.argb(100, 150, 150, 180)
            }
            nc.drawText(fbStringLabels[s], sx(s), 20f + hdrPaint.textSize * 0.4f, hdrPaint)
        }

        // Open string dots
        val openDotR = dotR * 0.80f
        val openDotY = padT - openDotR - 5f
        val notePaint = NativePaint().apply {
            isAntiAlias = true; textAlign = NativePaint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        for (s in 0 until numStrings) {
            val note   = fbOpenStrings[s] % 12
            val isRoot = note == rootNote
            val inScale = note in scaleNotes
            val x = sx(s)
            notePaint.style = NativePaint.Style.FILL
            notePaint.color = when {
                isRoot  -> android.graphics.Color.rgb(220, 80, 80)
                inScale -> android.graphics.Color.rgb(75, 75, 195)
                else    -> android.graphics.Color.rgb(30, 30, 50)
            }
            nc.drawCircle(x, openDotY, openDotR, notePaint)
            notePaint.color = if (inScale || isRoot) android.graphics.Color.WHITE
                              else android.graphics.Color.argb(70, 150, 150, 180)
            notePaint.textSize = openDotR * if (noteNames[note].length > 1) 0.66f else 0.82f
            nc.drawText(noteNames[note], x, openDotY + notePaint.textSize * 0.38f, notePaint)
        }

        // Nut
        drawLine(Color(0xFFCCCCDD), Offset(padL - 8f, padT), Offset(w - padR, padT), 6f)

        // Fret lines
        for (f in 1..numFrets) {
            drawLine(Color(0xFF3E3E58), Offset(padL - 8f, fretTopY(f)), Offset(w - padR, fretTopY(f)), 1.5f)
        }

        // String lines
        for (s in 0 until numStrings) {
            drawLine(Color(0xFF7A8B9C), Offset(sx(s), padT), Offset(sx(s), h - padB), fbStringThick[s])
        }

        // Fret numbers + inlay dots (left side)
        val fretNumPaint = NativePaint().apply {
            isAntiAlias = true; textAlign = NativePaint.Align.RIGHT
            typeface = Typeface.DEFAULT; textSize = fretH * 0.28f
        }
        val inlayPaint = NativePaint().apply {
            isAntiAlias = true; style = NativePaint.Style.FILL
            color = android.graphics.Color.argb(50, 200, 200, 255)
        }
        for (f in 1..numFrets) {
            val y = fretMidY(f - 1)
            val isMark = f in markerFrets
            fretNumPaint.color = if (isMark)
                android.graphics.Color.argb(210, 200, 200, 255)
            else
                android.graphics.Color.argb(100, 150, 150, 180)
            nc.drawText("$f", padL - dotR * 0.6f, y + fretNumPaint.textSize * 0.38f, fretNumPaint)

            if (isMark) {
                val mx = padL + (numStrings - 1) * stringSp / 2f
                if (f == 12) {
                    nc.drawCircle(mx - stringSp * 0.9f, y, dotR * 0.35f, inlayPaint)
                    nc.drawCircle(mx + stringSp * 0.9f, y, dotR * 0.35f, inlayPaint)
                } else {
                    nc.drawCircle(mx, y, dotR * 0.38f, inlayPaint)
                }
            }
        }

        // Note dots
        for (s in 0 until numStrings) {
            val openNote = fbOpenStrings[s]
            val x = sx(s)
            for (f in 1..numFrets) {
                val note   = (openNote + f) % 12
                val isRoot = note == rootNote
                val inScale = note in scaleNotes
                val y = fretMidY(f - 1)

                notePaint.style = NativePaint.Style.FILL
                notePaint.color = when {
                    isRoot  -> android.graphics.Color.rgb(220, 80, 80)
                    inScale -> android.graphics.Color.rgb(75, 75, 195)
                    else    -> android.graphics.Color.rgb(28, 28, 48)
                }
                nc.drawCircle(x, y, dotR, notePaint)
                notePaint.color = when {
                    isRoot  -> android.graphics.Color.WHITE
                    inScale -> android.graphics.Color.argb(230, 200, 200, 255)
                    else    -> android.graphics.Color.argb(65, 150, 150, 180)
                }
                notePaint.textSize = dotR * if (noteNames[note].length > 1) 0.65f else 0.82f
                nc.drawText(noteNames[note], x, y + notePaint.textSize * 0.38f, notePaint)
            }
        }
    }
}
