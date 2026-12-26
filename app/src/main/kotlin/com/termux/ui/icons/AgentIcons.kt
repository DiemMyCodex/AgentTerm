package com.termux.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.termux.state.Agent

/** Additional 24x24 Lucide-style icons for agents, switcher, settings, and action tray. */
object AgentIcons {
    private val strokeBrush = SolidColor(Color.Black)

    private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                fillAlpha = 1f,
                stroke = strokeBrush,
                strokeAlpha = 1f,
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                strokeLineMiter = 4f,
                pathFillType = PathFillType.NonZero,
                pathBuilder = block
            )
        }.build()

    val Code: ImageVector by lazy {
        icon("Code") {
            moveTo(16f, 18f); lineTo(22f, 12f); lineTo(16f, 6f)
            moveTo(8f, 6f); lineTo(2f, 12f); lineTo(8f, 18f)
        }
    }

    val Sparkles: ImageVector by lazy {
        icon("Sparkles") {
            moveTo(12f, 3f); lineTo(13.8f, 8.2f); lineTo(19f, 10f); lineTo(13.8f, 11.8f)
            lineTo(12f, 17f); lineTo(10.2f, 11.8f); lineTo(5f, 10f); lineTo(10.2f, 8.2f); close()
            moveTo(19f, 3f); lineTo(19f, 7f)
            moveTo(17f, 5f); lineTo(21f, 5f)
            moveTo(5f, 17f); lineTo(5f, 21f)
            moveTo(3f, 19f); lineTo(7f, 19f)
        }
    }

    val Orbit: ImageVector by lazy {
        icon("Orbit") {
            moveTo(12f, 15f); curveTo(13.66f, 15f, 15f, 13.66f, 15f, 12f)
            curveTo(15f, 10.34f, 13.66f, 9f, 12f, 9f)
            curveTo(10.34f, 9f, 9f, 10.34f, 9f, 12f)
            curveTo(9f, 13.66f, 10.34f, 15f, 12f, 15f); close()
            moveTo(20f, 12f); curveTo(20f, 16.42f, 16.42f, 20f, 12f, 20f)
            curveTo(7.58f, 20f, 4f, 16.42f, 4f, 12f)
            curveTo(4f, 7.58f, 7.58f, 4f, 12f, 4f)
            moveTo(17f, 4f); lineTo(20f, 4f); lineTo(20f, 7f)
        }
    }

    val Cpu: ImageVector by lazy {
        icon("Cpu") {
            moveTo(7f, 6f); lineTo(17f, 6f); quadTo(18f, 6f, 18f, 7f)
            lineTo(18f, 17f); quadTo(18f, 18f, 17f, 18f)
            lineTo(7f, 18f); quadTo(6f, 18f, 6f, 17f)
            lineTo(6f, 7f); quadTo(6f, 6f, 7f, 6f); close()
            moveTo(9f, 9f); lineTo(15f, 9f); lineTo(15f, 15f); lineTo(9f, 15f); close()
            moveTo(9f, 2f); lineTo(9f, 6f); moveTo(15f, 2f); lineTo(15f, 6f)
            moveTo(9f, 18f); lineTo(9f, 22f); moveTo(15f, 18f); lineTo(15f, 22f)
            moveTo(2f, 9f); lineTo(6f, 9f); moveTo(2f, 15f); lineTo(6f, 15f)
            moveTo(18f, 9f); lineTo(22f, 9f); moveTo(18f, 15f); lineTo(22f, 15f)
        }
    }

    val Layers: ImageVector by lazy {
        icon("Layers") {
            moveTo(12f, 2f); lineTo(2f, 7f); lineTo(12f, 12f); lineTo(22f, 7f); close()
            moveTo(2f, 12f); lineTo(12f, 17f); lineTo(22f, 12f)
            moveTo(2f, 17f); lineTo(12f, 22f); lineTo(22f, 17f)
        }
    }

    val Sliders: ImageVector by lazy {
        icon("Sliders") {
            moveTo(4f, 6f); lineTo(20f, 6f)
            moveTo(4f, 12f); lineTo(20f, 12f)
            moveTo(4f, 18f); lineTo(20f, 18f)
            moveTo(9f, 4f); lineTo(9f, 8f)
            moveTo(15f, 10f); lineTo(15f, 14f)
            moveTo(11f, 16f); lineTo(11f, 20f)
        }
    }

    val Enter: ImageVector by lazy {
        icon("Enter") {
            moveTo(20f, 5f); lineTo(20f, 12f); quadTo(20f, 14f, 18f, 14f); lineTo(5f, 14f)
            moveTo(9f, 10f); lineTo(5f, 14f); lineTo(9f, 18f)
        }
    }

    val MoreGrid: ImageVector by lazy {
        icon("MoreGrid") {
            moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
            moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
            moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
            moveTo(14f, 14f); lineTo(20f, 14f); lineTo(20f, 20f); lineTo(14f, 20f); close()
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            moveTo(21f, 12f); curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
            curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f)
            curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f)
            curveTo(14.8f, 3f, 17.3f, 4.28f, 19f, 6.3f)
            moveTo(21f, 3f); lineTo(21f, 8f); lineTo(16f, 8f)
        }
    }

    val Folder: ImageVector by lazy {
        icon("Folder") {
            moveTo(20f, 20f); lineTo(4f, 20f); quadTo(2f, 20f, 2f, 18f)
            lineTo(2f, 6f); quadTo(2f, 4f, 4f, 4f); lineTo(9f, 4f)
            lineTo(11f, 7f); lineTo(20f, 7f); quadTo(22f, 7f, 22f, 9f)
            lineTo(22f, 18f); quadTo(22f, 20f, 20f, 20f); close()
        }
    }

    val Zap: ImageVector by lazy {
        icon("Zap") {
            moveTo(13f, 2f); lineTo(4f, 14f); lineTo(11f, 14f)
            lineTo(10f, 22f); lineTo(20f, 10f); lineTo(13f, 10f); close()
        }
    }

    fun forAgent(agent: Agent): ImageVector = when (agent) {
        Agent.OpenCode -> Code
        Agent.ClaudeCode -> Sparkles
        Agent.Agy -> Orbit
        Agent.Codex -> Cpu
        Agent.Shell -> Lucide.Terminal
    }
}
