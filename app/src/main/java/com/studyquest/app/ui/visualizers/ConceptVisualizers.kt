package com.studyquest.app.ui.visualizers

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
 * Modular Real-Time Visual Canvas supporting TREE, ARRAY_STACK, and FLOW_PIPELINE.
 * Driven live by either Animation Steps or Line-by-Line Code Execution Steps!
 */
@Composable
fun ConceptVisualizerCanvas(
    visual: VisualAnimationData,
    activeNodeId: String,
    visitedNodeIds: List<String>,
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
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseR"
    )
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseA"
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(215.dp)
            .background(RpgBackground, RoundedCornerShape(12.dp))
    ) {
        if (nodes.isEmpty()) return@Canvas

        // Compute positions recursively starting from root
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

        // Fallback layout if any node was disconnected
        nodes.forEachIndexed { idx, n ->
            if (n.id !in positions) {
                val x = (idx + 1) * (size.width / (nodes.size + 1))
                positions[n.id] = Offset(x, size.height * 0.5f)
            }
        }

        // Draw edges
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

        // Draw nodes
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
            drawContext.canvas.nativeCanvas.drawText(
                node.label.take(4),
                pos.x,
                pos.y + 11f,
                textPaint
            )

            if (isActive && pointerLabel.isNotBlank()) {
                drawContext.canvas.nativeCanvas.drawText(
                    "▼ $pointerLabel",
                    pos.x,
                    pos.y - 36f,
                    tagPaint
                )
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
                            Text(
                                text = node.subLabel,
                                fontSize = 10.sp,
                                color = RpgTextSecondary,
                                maxLines = 1
                            )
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
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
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
