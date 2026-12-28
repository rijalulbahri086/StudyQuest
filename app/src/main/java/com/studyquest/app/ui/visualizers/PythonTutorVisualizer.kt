package com.studyquest.app.ui.visualizers

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.LastPage
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyquest.app.model.CodeStep
import com.studyquest.app.model.CodeWalkthroughData
import com.studyquest.app.model.TutorFrame
import com.studyquest.app.model.TutorHeapObject
import com.studyquest.app.ui.theme.RpgBackground
import com.studyquest.app.ui.theme.RpgCrimson
import com.studyquest.app.ui.theme.RpgCyan
import com.studyquest.app.ui.theme.RpgEmerald
import com.studyquest.app.ui.theme.RpgGold
import com.studyquest.app.ui.theme.RpgPurple
import com.studyquest.app.ui.theme.RpgSurface
import com.studyquest.app.ui.theme.RpgSurfaceVariant
import com.studyquest.app.ui.theme.RpgTextPrimary
import com.studyquest.app.ui.theme.RpgTextSecondary
import kotlin.math.roundToInt

/**
 * Python Tutor-inspired interactive code execution visualizer:
 * 1. Source code with dual execution arrows (Green = just executed, Red = next to execute)
 * 2. Step slider + First / Prev / Auto-Run / Next / Last controls
 * 3. Frames (Call Stack) <-> Objects (Heap Memory) diagram with live 2D curved pointer arrows
 * 4. Print Output console
 * 5. Active step explanation with optional manual Voice Narrator
 */
@Composable
fun PythonTutorStage(
    codeWalk: CodeWalkthroughData,
    stepIndex: Int,
    isAutoRunning: Boolean,
    onStepChange: (Int) -> Unit,
    onToggleAutoRun: () -> Unit,
    onSpeakStep: (CodeStep) -> Unit
) {
    val steps = codeWalk.steps
    if (steps.isEmpty()) return
    val clampedIdx = stepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[clampedIdx]

    // Fallback: synthesize a Global frame from memoryWatch if frames is empty
    val effectiveFrames = remember(step) {
        if (step.frames.isNotEmpty()) {
            step.frames
        } else if (step.memoryWatch.isNotEmpty()) {
            listOf(TutorFrame(name = "Global frame", variables = step.memoryWatch, isActive = true))
        } else {
            listOf(TutorFrame(name = "Global frame", variables = emptyMap(), isActive = true))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. CODE PANEL WITH DUAL EXECUTION ARROWS (Python Tutor Style)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, RpgPurple.copy(alpha = 0.55f)),
            colors = CardDefaults.cardColors(containerColor = RpgSurface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${codeWalk.title} (${codeWalk.language})",
                        fontWeight = FontWeight.Bold,
                        color = RpgGold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Step ${clampedIdx + 1} / ${steps.size}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = RpgCyan,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Legend for Green & Red arrows
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("→ baru dieksekusi", fontSize = 10.sp, color = RpgEmerald, fontWeight = FontWeight.SemiBold)
                    Text("→ baris aktif/berikutnya", fontSize = 10.sp, color = RpgCrimson, fontWeight = FontWeight.SemiBold)
                }

                Spacer(Modifier.height(4.dp))

                codeWalk.codeLines.forEachIndexed { lineIdx, lineText ->
                    val isNextLine = lineIdx == step.lineIndex
                    val isPrevLine = lineIdx == step.prevLineIndex && lineIdx != step.lineIndex
                    val rowBg = when {
                        isNextLine -> RpgCrimson.copy(alpha = 0.22f)
                        isPrevLine -> RpgEmerald.copy(alpha = 0.16f)
                        else -> Color.Transparent
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg, RoundedCornerShape(6.dp))
                            .clickable {
                                val found = steps.indexOfFirst { it.lineIndex == lineIdx }
                                if (found >= 0) onStepChange(found)
                            }
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${lineIdx + 1}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = RpgTextSecondary,
                            modifier = Modifier.width(20.dp)
                        )
                        Text(
                            text = when {
                                isNextLine -> "→ "
                                isPrevLine -> "→ "
                                else -> "  "
                            },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isNextLine) RpgCrimson else RpgEmerald,
                            modifier = Modifier.width(18.dp)
                        )
                        Text(
                            text = lineText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = if (isNextLine) FontWeight.Bold else FontWeight.Normal,
                            color = if (isNextLine) Color.White else RpgTextPrimary,
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        )
                    }
                }

                // Step Slider
                if (steps.size > 1) {
                    Spacer(Modifier.height(6.dp))
                    Slider(
                        value = clampedIdx.toFloat(),
                        onValueChange = { onStepChange(it.roundToInt()) },
                        valueRange = 0f..steps.lastIndex.toFloat(),
                        steps = (steps.size - 2).coerceAtLeast(0),
                        colors = SliderDefaults.colors(
                            thumbColor = RpgGold,
                            activeTrackColor = RpgPurple,
                            inactiveTrackColor = RpgSurfaceVariant
                        )
                    )
                }

                // Navigation Controls: First | Prev | Play/Pause | Next | Last
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onStepChange(0) },
                        enabled = clampedIdx > 0,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier.weight(0.7f)
                    ) { Icon(Icons.Default.FirstPage, contentDescription = "First", modifier = Modifier.size(16.dp)) }

                    OutlinedButton(
                        onClick = { onStepChange((clampedIdx - 1).coerceAtLeast(0)) },
                        enabled = clampedIdx > 0,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("◀ Prev", fontSize = 11.sp) }

                    Button(
                        onClick = onToggleAutoRun,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RpgPurple),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Icon(
                            if (isAutoRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(if (isAutoRunning) "Pause" else "Play", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onStepChange((clampedIdx + 1).coerceAtMost(steps.lastIndex)) },
                        enabled = clampedIdx < steps.lastIndex,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Next ▶", fontSize = 11.sp) }

                    OutlinedButton(
                        onClick = { onStepChange(steps.lastIndex) },
                        enabled = clampedIdx < steps.lastIndex,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier.weight(0.7f)
                    ) { Icon(Icons.Default.LastPage, contentDescription = "Last", modifier = Modifier.size(16.dp)) }
                }
            }
        }

        // 2. FRAMES (CALL STACK) <-> OBJECTS (HEAP) WITH 2D POINTER ARROWS
        FramesAndObjectsDiagram(
            frames = effectiveFrames,
            heapObjects = step.heapObjects
        )

        // 3. PRINT OUTPUT CONSOLE
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, RpgEmerald.copy(alpha = 0.45f)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0D14))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "PRINT OUTPUT",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RpgEmerald,
                    fontFamily = FontFamily.Monospace
                )
                if (step.outputSoFar.isEmpty()) {
                    Text(
                        text = "(belum ada output)",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = RpgTextSecondary
                    )
                } else {
                    step.outputSoFar.forEach { outLine ->
                        Text(
                            text = "> $outLine",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = RpgEmerald
                        )
                    }
                }
            }
        }

        // 4. ACTIVE STEP EXPLANATION
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = RpgSurface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = step.title,
                        fontWeight = FontWeight.Bold,
                        color = RpgGold,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onSpeakStep(step) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Bacakan Penjelasan Baris",
                            tint = RpgCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = step.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = RpgTextPrimary
                )
            }
        }
    }
}

@Composable
private fun FramesAndObjectsDiagram(
    frames: List<TutorFrame>,
    heapObjects: List<TutorHeapObject>
) {
    // Store coordinates relative to container to draw live 2D pointer arrows from Frame vars -> Heap objects
    val pointerSources = remember(frames, heapObjects) { mutableStateMapOf<String, Pair<Offset, String>>() }
    val objectTargets = remember(frames, heapObjects) { mutableStateMapOf<String, Offset>() }
    val containerOrigin = remember { mutableStateMapOf<String, Offset>() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, RpgCyan.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = RpgSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords: LayoutCoordinates ->
                    containerOrigin["root"] = coords.positionInRoot()
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // LEFT COLUMN: FRAMES (Call Stack)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Frames (Call Stack)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RpgCyan
                    )
                    frames.forEachIndexed { fIdx, frame ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (frame.isActive) RpgPurple.copy(alpha = 0.22f) else RpgBackground,
                            border = BorderStroke(
                                width = if (frame.isActive) 1.5.dp else 1.dp,
                                color = if (frame.isActive) RpgGold else RpgSurfaceVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = frame.name,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (frame.isActive) RpgGold else RpgTextSecondary
                                )
                                if (frame.variables.isEmpty()) {
                                    Text(" (kosong)", fontSize = 10.sp, color = RpgTextSecondary)
                                } else {
                                    frame.variables.forEach { (varName, varValue) ->
                                        val isRef = varValue.startsWith("ref:")
                                        val targetId = if (isRef) varValue.removePrefix("ref:") else ""
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(RpgSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = varName,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                color = RpgTextPrimary
                                            )
                                            if (isRef) {
                                                Text(
                                                    text = "●",
                                                    color = RpgGold,
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.onGloballyPositioned { coords ->
                                                        val pos = coords.positionInRoot()
                                                        pointerSources["$fIdx:$varName"] = Offset(
                                                            pos.x + coords.size.width / 2f,
                                                            pos.y + coords.size.height / 2f
                                                        ) to targetId
                                                    }
                                                )
                                            } else {
                                                Text(
                                                    text = varValue,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = RpgEmerald
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // RIGHT COLUMN: OBJECTS (Heap Memory)
                if (heapObjects.isNotEmpty()) {
                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Objects (Heap)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RpgGold
                        )
                        heapObjects.forEach { obj ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RpgBackground,
                                border = BorderStroke(1.dp, RpgCyan.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        val pos = coords.positionInRoot()
                                        objectTargets[obj.id] = Offset(
                                            pos.x,
                                            pos.y + coords.size.height / 2f
                                        )
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${obj.type}: ${obj.label}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RpgCyan
                                    )
                                    obj.fields.forEach { (k, v) ->
                                        val displayVal = if (v.startsWith("ref:")) "→ ${v.removePrefix("ref:")}" else v
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(k, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = RpgTextSecondary)
                                            Text(
                                                text = displayVal,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (v.startsWith("ref:")) RpgGold else RpgTextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2D CURVED POINTER ARROWS OVERLAY (Frames -> Objects)
            Canvas(modifier = Modifier.matchParentSize()) {
                val origin = containerOrigin["root"] ?: return@Canvas
                pointerSources.values.forEach { (startRoot, targetId) ->
                    val endRoot = objectTargets[targetId] ?: return@forEach
                    val start = Offset(startRoot.x - origin.x, startRoot.y - origin.y)
                    val end = Offset(endRoot.x - origin.x, endRoot.y - origin.y)
                    val midX = (start.x + end.x) / 2f

                    val path = Path().apply {
                        moveTo(start.x, start.y)
                        cubicTo(midX, start.y, midX, end.y, end.x - 4f, end.y)
                    }
                    drawPath(
                        path = path,
                        color = RpgGold,
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                    )
                    // Arrowhead
                    drawCircle(color = RpgGold, radius = 5f, center = Offset(end.x - 2f, end.y))
                }
            }
        }
    }
}
