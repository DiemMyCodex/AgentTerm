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

/** Monochrome 24x24 Lucide-style icons with 1.5dp stroke. */
object Lucide {
    private val strokeBrush = SolidColor(Color.Black)

    private fun lucideIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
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

    val Plus: ImageVector by lazy {
        lucideIcon("Plus") {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }

    val Image: ImageVector by lazy {
        lucideIcon("Image") {
            moveTo(5f, 3f); lineTo(19f, 3f); quadTo(21f, 3f, 21f, 5f)
            lineTo(21f, 19f); quadTo(21f, 21f, 19f, 21f)
            lineTo(5f, 21f); quadTo(3f, 21f, 3f, 19f)
            lineTo(3f, 5f); quadTo(3f, 3f, 5f, 3f)
            moveTo(9f, 9f); curveTo(9.83f, 9f, 10.5f, 8.33f, 10.5f, 7.5f)
            curveTo(10.5f, 6.67f, 9.83f, 6f, 9f, 6f)
            curveTo(8.17f, 6f, 7.5f, 6.67f, 7.5f, 7.5f)
            curveTo(7.5f, 8.33f, 8.17f, 9f, 9f, 9f)
            moveTo(21f, 15f); lineTo(16f, 10f); lineTo(5f, 21f)
        }
    }

    val Paperclip: ImageVector by lazy {
        lucideIcon("Paperclip") {
            moveTo(21.44f, 11.05f)
            lineTo(12.25f, 20.24f)
            curveTo(10.0f, 22.49f, 6.36f, 22.49f, 4.11f, 20.24f)
            curveTo(1.86f, 17.99f, 1.86f, 14.35f, 4.11f, 12.10f)
            lineTo(13.30f, 2.91f)
            curveTo(14.80f, 1.41f, 17.23f, 1.41f, 18.73f, 2.91f)
            curveTo(20.23f, 4.41f, 20.23f, 6.84f, 18.73f, 8.34f)
            lineTo(9.53f, 17.53f)
            curveTo(8.78f, 18.28f, 7.57f, 18.28f, 6.82f, 17.53f)
            curveTo(6.07f, 16.78f, 6.07f, 15.57f, 6.82f, 14.82f)
            lineTo(15.30f, 6.34f)
        }
    }

    val ArrowUp: ImageVector by lazy {
        lucideIcon("ArrowUp") {
            moveTo(12f, 19f); lineTo(12f, 5f)
            moveTo(6f, 11f); lineTo(12f, 5f); lineTo(18f, 11f)
        }
    }

    val ArrowDown: ImageVector by lazy {
        lucideIcon("ArrowDown") {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(6f, 13f); lineTo(12f, 19f); lineTo(18f, 13f)
        }
    }

    val ArrowLeft: ImageVector by lazy {
        lucideIcon("ArrowLeft") {
            moveTo(19f, 12f); lineTo(5f, 12f)
            moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
        }
    }

    val ArrowRight: ImageVector by lazy {
        lucideIcon("ArrowRight") {
            moveTo(5f, 12f); lineTo(19f, 12f)
            moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f)
        }
    }

    val ClipboardPaste: ImageVector by lazy {
        lucideIcon("ClipboardPaste") {
            moveTo(15f, 2f); lineTo(9f, 2f); lineTo(9f, 6f); lineTo(15f, 6f); close()
            moveTo(15f, 4f); lineTo(18f, 4f); quadTo(20f, 4f, 20f, 6f); lineTo(20f, 20f)
            quadTo(20f, 22f, 18f, 22f); lineTo(6f, 22f); quadTo(4f, 22f, 4f, 20f)
            lineTo(4f, 6f); quadTo(4f, 4f, 6f, 4f); lineTo(9f, 4f)
            moveTo(9f, 14f); lineTo(15f, 14f)
            moveTo(12f, 11f); lineTo(15f, 14f); lineTo(12f, 17f)
        }
    }

    val FileText: ImageVector by lazy {
        lucideIcon("FileText") {
            moveTo(14f, 2f); lineTo(6f, 2f); quadTo(4f, 2f, 4f, 4f)
            lineTo(4f, 20f); quadTo(4f, 22f, 6f, 22f); lineTo(18f, 22f)
            quadTo(20f, 22f, 20f, 20f); lineTo(20f, 8f); close()
            moveTo(14f, 2f); lineTo(14f, 8f); lineTo(20f, 8f)
            moveTo(8f, 13f); lineTo(16f, 13f)
            moveTo(8f, 17f); lineTo(13f, 17f)
        }
    }

    val X: ImageVector by lazy {
        lucideIcon("X") {
            moveTo(18f, 6f); lineTo(6f, 18f)
            moveTo(6f, 6f); lineTo(18f, 18f)
        }
    }

    val Check: ImageVector by lazy {
        lucideIcon("Check") {
            moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        lucideIcon("ChevronRight") {
            moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
        }
    }

    val Copy: ImageVector by lazy {
        lucideIcon("Copy") {
            moveTo(9f, 9f); lineTo(20f, 9f); quadTo(22f, 9f, 22f, 11f)
            lineTo(22f, 20f); quadTo(22f, 22f, 20f, 22f); lineTo(11f, 22f)
            quadTo(9f, 22f, 9f, 20f); close()
            moveTo(5f, 15f); lineTo(4f, 15f); quadTo(2f, 15f, 2f, 13f)
            lineTo(2f, 4f); quadTo(2f, 2f, 4f, 2f); lineTo(13f, 2f)
            quadTo(15f, 2f, 15f, 4f); lineTo(15f, 5f)
        }
    }

    val Pencil: ImageVector by lazy {
        lucideIcon("Pencil") {
            moveTo(17f, 3f); lineTo(21f, 7f); lineTo(8f, 20f); lineTo(3f, 21f); lineTo(4f, 16f); close()
            moveTo(14f, 6f); lineTo(18f, 10f)
        }
    }

    val Terminal: ImageVector by lazy {
        lucideIcon("Terminal") {
            moveTo(4f, 17f); lineTo(10f, 11f); lineTo(4f, 5f)
            moveTo(12f, 19f); lineTo(20f, 19f)
        }
    }

    val Key: ImageVector by lazy {
        lucideIcon("Key") {
            moveTo(15.5f, 7.5f); curveTo(15.5f, 9.99f, 13.49f, 12f, 11f, 12f)
            curveTo(8.51f, 12f, 6.5f, 9.99f, 6.5f, 7.5f)
            curveTo(6.5f, 5.01f, 8.51f, 3f, 11f, 3f)
            curveTo(13.49f, 3f, 15.5f, 5.01f, 15.5f, 7.5f)
            moveTo(14.5f, 10.5f); lineTo(21f, 17f)
            moveTo(18f, 14f); lineTo(20f, 12f)
            moveTo(20f, 16f); lineTo(22f, 14f)
        }
    }

    val Trash: ImageVector by lazy {
        lucideIcon("Trash") {
            moveTo(3f, 6f); lineTo(21f, 6f)
            moveTo(8f, 6f); lineTo(8f, 4f); lineTo(16f, 4f); lineTo(16f, 6f)
            moveTo(19f, 6f); lineTo(18f, 20f); quadTo(18f, 21f, 17f, 21f)
            lineTo(7f, 21f); quadTo(6f, 21f, 6f, 20f); lineTo(5f, 6f)
        }
    }

    val Shield: ImageVector by lazy {
        lucideIcon("Shield") {
            moveTo(12f, 22f)
            curveTo(12f, 22f, 20f, 18f, 20f, 12f)
            lineTo(20f, 5f)
            lineTo(12f, 2f)
            lineTo(4f, 5f)
            lineTo(4f, 12f)
            curveTo(4f, 18f, 12f, 22f, 12f, 22f)
            close()
        }
    }

    val ShieldAlert: ImageVector by lazy {
        lucideIcon("ShieldAlert") {
            moveTo(12f, 22f)
            curveTo(12f, 22f, 20f, 18f, 20f, 12f)
            lineTo(20f, 5f)
            lineTo(12f, 2f)
            lineTo(4f, 5f)
            lineTo(4f, 12f)
            curveTo(4f, 18f, 12f, 22f, 12f, 22f)
            close()
            moveTo(12f, 8f); lineTo(12f, 12f)
            moveTo(12f, 16f); lineTo(12.01f, 16f)
        }
    }
}
