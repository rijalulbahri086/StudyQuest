package com.studyquest.app.ui.visualizers

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyquest.app.model.VisualAnimationData
import com.studyquest.app.model.VisualNode
import com.studyquest.app.model.VisualType
import com.studyquest.app.ui.theme.RpgBackground
import com.studyquest.app.ui.theme.RpgCyan
import com.studyquest.app.ui.theme.RpgEmerald
import com.studyquest.app.ui.theme.RpgGold
import com.studyquest.app.ui.theme.RpgPurple
import com.studyquest.app.ui.theme.RpgSurface
import com.studyquest.app.ui.theme.RpgSurfaceVariant
import com.studyquest.app.ui.theme.RpgTextPrimary
import com.studyquest.app.ui.theme.RpgTextSecondary

/**
 * Modular Real-Time Visual Canvas supporting:
 * - SCENE_2D: True 2D animated illustrations (Client-Server packets, Sorting bars, CPU cycle, Stack push/pop)
 * - TREE: Live Binary Search Tree / Hierarchy
 * - ARRAY_STACK: Memory index blocks
 * - FLOW_PIPELINE: Process flow
 */
@Composable
fun ConceptVisualizerCanvas(
    visual: VisualAnimationData,
    activeNodeId: String,
    visitedNodeIds: List<String>,
    stepIndex: Int = 0,
    pointerLabel: String = "",
    outputSoFar: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, RpgPurple.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = RpgSurface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = visual.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = RpgGold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = RpgPurple.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = when (visual.type) {
                            VisualType.SCENE_2D -> "ANIMASI 2D"
                            VisualType.TREE -> "LIVE TREE"
                            VisualType.ARRAY_STACK -> "LIVE MEMORI"
                            VisualType.FLOW_PIPELINE -> "LIVE FLOW"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = RpgCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            when (visual.type) {
                VisualType.SCENE_2D -> Scene2DVisualizer(
                    sceneKind = visual.sceneKind,
                    stepIndex = stepIndex
                )
                VisualType.TREE -> TreeVisualizer(
                    nodes = visual.nodes,
                    activeNodeId = activeNodeId,
                    visitedNodeIds = visitedNodeIds,
                    pointerLabel = pointerLabel
                )
                VisualType.ARRAY_STACK -> ArrayStackVisualizer(
                    nodes = visual.nodes,
                    activeNodeId = activeNodeId,
                    visitedNodeIds = visitedNodeIds,
                    pointerLabel = pointerLabel
                )
                VisualType.FLOW_PIPELINE -> FlowPipelineVisualizer(
                    nodes = visual.nodes,
                    activeNodeId = activeNodeId,
                    visitedNodeIds = visitedNodeIds
                )
            }

            if (outputSoFar.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "OUTPUT:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RpgTextSecondary
                    )
                    outputSoFar.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = RpgEmerald
                        ) {
                            Text(
                                text = item,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==================== TRUE 2D ANIMATED CANVAS SCENES ====================

@Composable
private fun Scene2DVisualizer(
    sceneKind: String,
    stepIndex: Int
) {
    when (sceneKind.uppercase()) {
        "SORTING_BARS" -> SortingBars2DScene(stepIndex)
        "CPU_CYCLE" -> CpuCycle2DScene(stepIndex)
        "STACK_QUEUE" -> StackPushPop2DScene(stepIndex)
        else -> ClientServer2DScene(stepIndex)
    }
}

@Composable
private fun ClientServer2DScene(stepIndex: Int) {
    val step = stepIndex.coerceIn(0, 3)
    val packetTargetX = when (step) {
        0 -> 0.34f // Flying Client -> Server
        1 -> 0.68f // Flying Server -> DB
        2 -> 0.50f // Returning DB -> Server
        else -> 0.16f // Arrived back at Client with 200 OK
    }
    val packetX by animateFloatAsState(
        targetValue = packetTargetX,
        animationSpec = tween(durationMillis = 700),
        label = "packetX"
    )
    val infinite = rememberInfiniteTransition(label = "ledBlink")
    val ledAlpha by infinite.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "ledA"
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(195.dp)
            .background(RpgBackground, RoundedCornerShape(12.dp))
    ) {
        val w = size.width
        val h = size.height
        val cy = h * 0.48f

        val clientX = w * 0.16f
        val serverX = w * 0.50f
        val dbX = w * 0.84f

        // Dashed network wire
        drawLine(
            color = RpgPurple.copy(alpha = 0.5f),
            start = Offset(clientX + 42f, cy),
            end = Offset(dbX - 42f, cy),
            strokeWidth = 5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
        )

        val labelPaint = android.graphics.Paint().apply {
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 26f
            isAntiAlias = true
            isFakeBoldText = true
            color = android.graphics.Color.WHITE
        }

        // 1. 2D Client (Laptop/Phone)
        val clientColor = if (step == 0 || step == 3) RpgCyan else RpgSurfaceVariant
        drawRoundRect(
            color = clientColor.copy(alpha = 0.25f),
            topLeft = Offset(clientX - 42f, cy - 38f),
            size = Size(84f, 64f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = clientColor,
            topLeft = Offset(clientX - 42f, cy - 38f),
            size = Size(84f, 64f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(3f)
        )
        drawRoundRect(
            color = clientColor,
            topLeft = Offset(clientX - 52f, cy + 28f),
            size = Size(104f, 10f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawContext.canvas.nativeCanvas.drawText("Client", clientX, cy + 68f, labelPaint)

        // 2. 2D Server Rack with blinking LEDs
        val serverColor = if (step == 1 || step == 2) RpgGold else RpgPurple
        drawRoundRect(
            color = serverColor.copy(alpha = 0.2f),
            topLeft = Offset(serverX - 40f, cy - 48f),
            size = Size(80f, 92f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = serverColor,
            topLeft = Offset(serverX - 40f, cy - 48f),
            size = Size(80f, 92f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(3f)
        )
        // Server slots + LEDs
        for (row in 0..2) {
            val ry = cy - 30f + row * 26f
            drawLine(RpgTextSecondary.copy(alpha = 0.5f), Offset(serverX - 24f, ry), Offset(serverX + 10f, ry), 4f)
            drawCircle(
                color = (if (row == 0) RpgEmerald else RpgGold).copy(alpha = ledAlpha),
                radius = 5f,
                center = Offset(serverX + 24f, ry)
            )
        }
        drawContext.canvas.nativeCanvas.drawText("API Server", serverX, cy + 72f, labelPaint)

        // 3. 2D Database Cylinder
        val dbColor = if (step == 1 || step == 2) RpgEmerald else RpgPurple
        drawRoundRect(
            color = dbColor.copy(alpha = 0.2f),
            topLeft = Offset(dbX - 36f, cy - 36f),
            size = Size(72f, 76f),
            cornerRadius = CornerRadius(18f, 18f)
        )
        drawOval(
            color = dbColor.copy(alpha = 0.45f),
            topLeft = Offset(dbX - 36f, cy - 46f),
            size = Size(72f, 22f)
        )
        drawOval(
            color = dbColor,
            topLeft = Offset(dbX - 36f, cy - 46f),
            size = Size(72f, 22f),
            style = Stroke(3f)
        )
        drawRoundRect(
            color = dbColor,
            topLeft = Offset(dbX - 36f, cy - 36f),
            size = Size(72f, 76f),
            cornerRadius = CornerRadius(18f, 18f),
            style = Stroke(3f)
        )
        drawContext.canvas.nativeCanvas.drawText("Database", dbX, cy + 70f, labelPaint)

        // 4. Flying 2D Data Packet
        val px = w * packetX
        val packetColor = if (step >= 2) RpgEmerald else RpgGold
        drawCircle(color = packetColor.copy(alpha = 0.28f), radius = 24f, center = Offset(px, cy - 58f))
        drawRoundRect(
            color = packetColor,
            topLeft = Offset(px - 22f, cy - 70f),
            size = Size(44f, 24f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        val pktPaint = android.graphics.Paint().apply {
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 20f
            isFakeBoldText = true
            color = android.graphics.Color.BLACK
        }
        val pktText = when (step) {
            0 -> "GET"
            1 -> "SQL"
            2 -> "DATA"
            else -> "200"
        }
        drawContext.canvas.nativeCanvas.drawText(pktText, px, cy - 51f, pktPaint)
    }
}

@Composable
private fun SortingBars2DScene(stepIndex: Int) {
    val step = stepIndex.coerceIn(0, 3)
    val states = listOf(
        listOf(42, 18, 35, 12, 28),
        listOf(18, 42, 12, 35, 28),
        listOf(12, 18, 28, 35, 42),
        listOf(12, 18, 28, 35, 42)
    )
    val values = states[step]
    val animatedHeights = values.mapIndexed { idx, v ->
        animateFloatAsState(targetValue = v / 48f, animationSpec = tween(550), label = "bar$idx").value
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .background(RpgBackground, RoundedCornerShape(12.dp))
    ) {
        val barCount = values.size
        val spacing = size.width / (barCount + 1)
        val barWidth = (spacing * 0.56f).coerceAtMost(64f)
        val baseY = size.height * 0.84f
        val maxH = size.height * 0.65f

        val textPaint = android.graphics.Paint().apply {
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 28f
            isFakeBoldText = true
            color = android.graphics.Color.WHITE
        }

        values.forEachIndexed { idx, value ->
            val cx = spacing * (idx + 1)
            val h = maxH * animatedHeights[idx]
            val color = when {
                step == 3 -> RpgEmerald
                step == 1 && (idx == 0 || idx == 1) -> RpgGold
                step == 2 && idx <= 2 -> RpgCyan
                else -> RpgPurple
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(cx - barWidth / 2f, baseY - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawContext.canvas.nativeCanvas.drawText("$value", cx, baseY - h - 10f, textPaint)
        }
    }
}

@Composable
private fun CpuCycle2DScene(stepIndex: Int) {
    val step = stepIndex.coerceIn(0, 3)
    val pulseTargetX = when (step) {
        0 -> 0.22f
        1 -> 0.52f
        2 -> 0.78f
        else -> 0.52f
    }
    val pulseX by animateFloatAsState(targetValue = pulseTargetX, animationSpec = tween(650), label = "cpuX")

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .background(RpgBackground, RoundedCornerShape(12.dp))
    ) {
        val w = size.width
        val h = size.height
        val cy = h * 0.52f

        val labelPaint = android.graphics.Paint().apply {
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 25f
            isFakeBoldText = true
            color = android.graphics.Color.WHITE
        }

        val blocks = listOf(
            Triple(w * 0.20f, "RAM", step == 0 || step == 3),
            Triple(w * 0.50f, "Control", step == 1),
            Triple(w * 0.80f, "ALU", step == 2)
        )

        drawLine(RpgPurple.copy(alpha = 0.5f), Offset(w * 0.20f, cy), Offset(w * 0.80f, cy), 6f)

        blocks.forEach { (bx, name, active) ->
            val col = if (active) RpgGold else RpgPurple
            drawRoundRect(
                color = col.copy(alpha = 0.22f),
                topLeft = Offset(bx - 48f, cy - 42f),
                size = Size(96f, 84f),
                cornerRadius = CornerRadius(14f, 14f)
            )
            drawRoundRect(
                color = col,
                topLeft = Offset(bx - 48f, cy - 42f),
                size = Size(96f, 84f),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(3.5f)
            )
            drawContext.canvas.nativeCanvas.drawText(name, bx, cy + 8f, labelPaint)
        }

        // Moving instruction orb
        drawCircle(color = RpgCyan, radius = 14f, center = Offset(w * pulseX, cy - 60f))
    }
}

@Composable
private fun StackPushPop2DScene(stepIndex: Int) {
    val step = stepIndex.coerceIn(0, 3)
    val popLift by animateFloatAsState(
        targetValue = if (step == 3) 48f else 0f,
        animationSpec = tween(550),
        label = "popLift"
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .background(RpgBackground, RoundedCornerShape(12.dp))
    ) {
        val cx = size.width / 2f
        val boxW = 140f
        val baseY = size.height * 0.88f

        // U-shaped Stack bucket
        drawLine(RpgPurple, Offset(cx - 86f, size.height * 0.18f), Offset(cx - 86f, baseY), 6f)
        drawLine(RpgPurple, Offset(cx + 86f, size.height * 0.18f), Offset(cx + 86f, baseY), 6f)
        drawLine(RpgPurple, Offset(cx - 86f, baseY), Offset(cx + 86f, baseY), 6f)

        val textPaint = android.graphics.Paint().apply {
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 26f
            isFakeBoldText = true
            color = android.graphics.Color.BLACK
        }

        val items = listOf("Data A" to RpgCyan, "Data B" to RpgEmerald, "Data C" to RpgGold)
        val visibleCount = when (step) {
            0 -> 1
            1 -> 2
            else -> 3
        }

        for (i in 0 until visibleCount) {
            val (label, col) = items[i]
            val lift = if (i == 2) popLift else 0f
            val topY = baseY - (i + 1) * 44f - lift
            drawRoundRect(
                color = col,
                topLeft = Offset(cx - boxW / 2f, topY),
                size = Size(boxW, 36f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawContext.canvas.nativeCanvas.drawText(label, cx, topY + 26f, textPaint)
        }
    }
}

// ==================== TREE, ARRAY, FLOW ====================

@Composable
private fun TreeVisualizer(
    nodes: List<VisualNode>,
    activeNodeId: String,
    visitedNodeIds: List<String>,
    pointerLabel: String
) {
    val infinite = rememberInfiniteTransition(label = "treePulse")
    val pulseRadius by infinite.animateFloat(
        initialValue = 26f,
        targetValue = 44f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "pulseR"
    )
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "pulseA"
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(215.dp)
            .background(RpgBackground, RoundedCornerShape(12.dp))
    ) {
        if (nodes.isEmpty()) return@Canvas

        val positions = mutableMapOf<String, Offset>()
        val root = nodes.firstOrNull { it.parentId == null } ?: nodes.first()

        fun place(node: VisualNode, x: Float, y: Float, dx: Float) {
            positions[node.id] = Offset(x, y)
            val children = nodes.filter { it.parentId == node.id }
            val left = children.firstOrNull { it.side.equals("L", true) }
            val right = children.firstOrNull { it.side.equals("R", true) }
            val others = children.filter { it != left && it != right }

            left?.let { place(it, x - dx, y + size.height * 0.30f, dx * 0.52f) }
            right?.let { place(it, x + dx, y + size.height * 0.30f, dx * 0.52f) }
            others.forEachIndexed { idx, child ->
                val offsetX = if (others.size == 1) 0f else (idx - (others.size - 1) / 2f) * dx
                place(child, x + offsetX, y + size.height * 0.30f, dx * 0.5f)
            }
        }

        place(root, size.width / 2f, size.height * 0.20f, size.width * 0.23f)

        nodes.forEachIndexed { idx, n ->
            if (n.id !in positions) {
                val x = (idx + 1) * (size.width / (nodes.size + 1))
                positions[n.id] = Offset(x, size.height * 0.5f)
            }
        }

        nodes.forEach { node ->
            val parentPos = node.parentId?.let { positions[it] }
            val myPos = positions[node.id]
            if (parentPos != null && myPos != null) {
                val isActiveEdge = node.id == activeNodeId || node.parentId == activeNodeId
                drawLine(
                    color = if (isActiveEdge) RpgGold else RpgSurfaceVariant,
                    start = parentPos,
                    end = myPos,
                    strokeWidth = if (isActiveEdge) 6f else 4f,
                    cap = StrokeCap.Round
                )
            }
        }

        val textPaint = android.graphics.Paint().apply {
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 34f
            isAntiAlias = true
            isFakeBoldText = true
        }
        val tagPaint = android.graphics.Paint().apply {
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 24f
            isAntiAlias = true
            isFakeBoldText = true
            color = android.graphics.Color.parseColor("#FACC15")
        }

        nodes.forEach { node ->
            val pos = positions[node.id] ?: return@forEach
            val isActive = node.id == activeNodeId
            val isVisited = node.id in visitedNodeIds

            if (isActive) {
                drawCircle(
                    color = RpgGold.copy(alpha = pulseAlpha),
                    radius = pulseRadius,
                    center = pos,
                    style = Stroke(width = 4f)
                )
            }

            val fill = when {
                isActive -> RpgGold
                isVisited -> RpgEmerald
                else -> RpgSurfaceVariant
            }
            val border = when {
                isActive -> Color.White
                isVisited -> RpgEmerald
                else -> RpgPurple
            }

            drawCircle(color = fill, radius = 28f, center = pos)
            drawCircle(color = border, radius = 28f, center = pos, style = Stroke(width = 3.5f))

            textPaint.color = if (isActive) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            drawContext.canvas.nativeCanvas.drawText(node.label.take(4), pos.x, pos.y + 11f, textPaint)

            if (isActive && pointerLabel.isNotBlank()) {
                drawContext.canvas.nativeCanvas.drawText("▼ $pointerLabel", pos.x, pos.y - 36f, tagPaint)
            }
        }
    }
}

@Composable
private fun ArrayStackVisualizer(
    nodes: List<VisualNode>,
    activeNodeId: String,
    visitedNodeIds: List<String>,
    pointerLabel: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(RpgBackground, RoundedCornerShape(12.dp))
            .horizontalScroll(rememberScrollState())
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        nodes.forEach { node ->
            val isActive = node.id == activeNodeId
            val isVisited = node.id in visitedNodeIds
            val borderColor = when {
                isActive -> RpgGold
                isVisited -> RpgEmerald
                else -> RpgPurple.copy(alpha = 0.6f)
            }
            val bgColor = when {
                isActive -> RpgGold.copy(alpha = 0.22f)
                isVisited -> RpgEmerald.copy(alpha = 0.2f)
                else -> RpgSurfaceVariant
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isActive && pointerLabel.isNotBlank()) "▼ $pointerLabel" else " ",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RpgGold
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    border = BorderStroke(if (isActive) 2.5.dp else 1.dp, borderColor),
                    modifier = Modifier.width(74.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = node.label,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isActive) RpgGold else RpgTextPrimary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (node.subLabel.isNotBlank()) {
                            Text(node.subLabel, fontSize = 10.sp, color = RpgTextSecondary, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowPipelineVisualizer(
    nodes: List<VisualNode>,
    activeNodeId: String,
    visitedNodeIds: List<String>
) {
    val infinite = rememberInfiniteTransition(label = "flowAnim")
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
        label = "flowGlow"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(RpgBackground, RoundedCornerShape(12.dp))
            .horizontalScroll(rememberScrollState())
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        nodes.forEachIndexed { idx, node ->
            val isActive = node.id == activeNodeId
            val isVisited = node.id in visitedNodeIds
            val border = when {
                isActive -> RpgGold.copy(alpha = glowAlpha)
                isVisited -> RpgEmerald
                else -> RpgPurple.copy(alpha = 0.5f)
            }
            val bg = when {
                isActive -> RpgGold.copy(alpha = 0.2f)
                isVisited -> RpgEmerald.copy(alpha = 0.18f)
                else -> RpgSurfaceVariant
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                border = BorderStroke(if (isActive) 2.5.dp else 1.dp, border),
                modifier = Modifier.width(106.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = node.label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (isActive) RpgGold else RpgTextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (node.subLabel.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = node.subLabel,
                            fontSize = 10.sp,
                            color = RpgTextSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (idx < nodes.lastIndex) {
                Text(
                    text = if (isActive) " ➔ " else " → ",
                    color = if (isActive) RpgGold.copy(alpha = glowAlpha) else RpgTextSecondary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            }
        }
    }
}
