package com.shawon.focuslock.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AppIcons {

    private fun outlineIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()
    }

    private fun ImageVector.Builder.strokePath(pathBlock: PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = pathBlock,
        )
    }

    val Home: ImageVector by lazy {
        outlineIcon("Home") {
            strokePath {
                moveTo(3.5f, 10.5f); lineTo(12f, 3.5f); lineTo(20.5f, 10.5f)
                moveTo(6f, 9.5f); lineTo(6f, 19.5f); lineTo(10f, 19.5f)
                lineTo(10f, 14.5f); lineTo(14f, 14.5f); lineTo(14f, 19.5f)
                lineTo(18f, 19.5f); lineTo(18f, 9.5f)
            }
        }
    }

    val Progress: ImageVector by lazy {
        outlineIcon("Progress") {
            strokePath {
                moveTo(5f, 19.5f); lineTo(19f, 19.5f)
                moveTo(7.5f, 19.5f); lineTo(7.5f, 13f)
                moveTo(12f, 19.5f); lineTo(12f, 7f)
                moveTo(16.5f, 19.5f); lineTo(16.5f, 10.5f)
            }
        }
    }

    val Trophy: ImageVector by lazy {
        outlineIcon("Trophy") {
            strokePath {
                moveTo(8f, 4f); lineTo(16f, 4f); lineTo(16f, 10f)
                curveTo(16f, 12.8f, 14.2f, 14.8f, 12f, 14.8f)
                curveTo(9.8f, 14.8f, 8f, 12.8f, 8f, 10f); close()
                moveTo(8f, 6f); lineTo(5.5f, 6f)
                curveTo(5.5f, 9f, 6.2f, 10.8f, 8f, 11.2f)
                moveTo(16f, 6f); lineTo(18.5f, 6f)
                curveTo(18.5f, 9f, 17.8f, 10.8f, 16f, 11.2f)
                moveTo(12f, 14.8f); lineTo(12f, 18.8f)
                moveTo(8.5f, 19.5f); lineTo(15.5f, 19.5f)
            }
        }
    }

    val Leaf: ImageVector by lazy {
        outlineIcon("Leaf") {
            strokePath {
                moveTo(19.5f, 4.5f)
                curveTo(13.5f, 4.5f, 7f, 6.5f, 5.5f, 13f)
                curveTo(5f, 15.2f, 5.8f, 17.5f, 7.2f, 18.8f)
                curveTo(8.5f, 19.2f, 11.2f, 19.2f, 13.5f, 18f)
                curveTo(18.2f, 15.6f, 19.5f, 10f, 19.5f, 4.5f); close()
                moveTo(5.5f, 18.5f)
                curveTo(8.5f, 14.8f, 12.2f, 11.5f, 16f, 8.8f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        outlineIcon("Sun") {
            strokePath {
                moveTo(12f, 8f)
                curveTo(14.21f, 8f, 16f, 9.79f, 16f, 12f)
                curveTo(16f, 14.21f, 14.21f, 16f, 12f, 16f)
                curveTo(9.79f, 16f, 8f, 14.21f, 8f, 12f)
                curveTo(8f, 9.79f, 9.79f, 8f, 12f, 8f); close()
                moveTo(12f, 3f); lineTo(12f, 5f)
                moveTo(12f, 19f); lineTo(12f, 21f)
                moveTo(3f, 12f); lineTo(5f, 12f)
                moveTo(19f, 12f); lineTo(21f, 12f)
                moveTo(5.6f, 5.6f); lineTo(7.1f, 7.1f)
                moveTo(16.9f, 16.9f); lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f); lineTo(16.9f, 7.1f)
                moveTo(7.1f, 16.9f); lineTo(5.6f, 18.4f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        outlineIcon("Moon") {
            strokePath {
                moveTo(19.5f, 14.2f)
                curveTo(18.5f, 14.7f, 17.3f, 15f, 16f, 15f)
                curveTo(11.6f, 15f, 8f, 11.4f, 8f, 7f)
                curveTo(8f, 5.7f, 8.3f, 4.5f, 8.8f, 3.5f)
                curveTo(5.6f, 4.8f, 3.5f, 7.9f, 3.5f, 11.5f)
                curveTo(3.5f, 16.5f, 7.5f, 20.5f, 12.5f, 20.5f)
                curveTo(16.1f, 20.5f, 19.2f, 18.4f, 20.5f, 15.2f); close()
            }
        }
    }

    val Clock: ImageVector by lazy {
        outlineIcon("Clock") {
            strokePath {
                moveTo(12f, 3.5f)
                curveTo(16.69f, 3.5f, 20.5f, 7.31f, 20.5f, 12f)
                curveTo(20.5f, 16.69f, 16.69f, 20.5f, 12f, 20.5f)
                curveTo(7.31f, 20.5f, 3.5f, 16.69f, 3.5f, 12f)
                curveTo(3.5f, 7.31f, 7.31f, 3.5f, 12f, 3.5f); close()
                moveTo(12f, 7.5f); lineTo(12f, 12f); lineTo(15.2f, 13.8f)
            }
        }
    }

    val Timer: ImageVector by lazy {
        outlineIcon("Timer") {
            strokePath {
                moveTo(9.5f, 3f); lineTo(14.5f, 3f)
                moveTo(12f, 3f); lineTo(12f, 5.5f)
                moveTo(12f, 5.5f)
                curveTo(16.14f, 5.5f, 19.5f, 8.86f, 19.5f, 13f)
                curveTo(19.5f, 17.14f, 16.14f, 20.5f, 12f, 20.5f)
                curveTo(7.86f, 20.5f, 4.5f, 17.14f, 4.5f, 13f)
                curveTo(4.5f, 8.86f, 7.86f, 5.5f, 12f, 5.5f); close()
                moveTo(12f, 9.5f); lineTo(12f, 13f); lineTo(14.5f, 14.5f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        outlineIcon("Shield") {
            strokePath {
                moveTo(12f, 3.2f); lineTo(19f, 6.2f); lineTo(19f, 11.4f)
                curveTo(19f, 15.8f, 15.9f, 19.4f, 12f, 20.8f)
                curveTo(8.1f, 19.4f, 5f, 15.8f, 5f, 11.4f)
                lineTo(5f, 6.2f); close()
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        outlineIcon("ShieldCheck") {
            strokePath {
                moveTo(12f, 3.2f); lineTo(19f, 6.2f); lineTo(19f, 11.4f)
                curveTo(19f, 15.8f, 15.9f, 19.4f, 12f, 20.8f)
                curveTo(8.1f, 19.4f, 5f, 15.8f, 5f, 11.4f)
                lineTo(5f, 6.2f); close()
                moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15.2f, 9.8f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        outlineIcon("Settings") {
            strokePath {
                moveTo(12f, 8.8f)
                curveTo(13.77f, 8.8f, 15.2f, 10.23f, 15.2f, 12f)
                curveTo(15.2f, 13.77f, 13.77f, 15.2f, 12f, 15.2f)
                curveTo(10.23f, 15.2f, 8.8f, 13.77f, 8.8f, 12f)
                curveTo(8.8f, 10.23f, 10.23f, 8.8f, 12f, 8.8f); close()
                moveTo(12f, 3f); lineTo(12f, 5.2f)
                moveTo(12f, 18.8f); lineTo(12f, 21f)
                moveTo(3f, 12f); lineTo(5.2f, 12f)
                moveTo(18.8f, 12f); lineTo(21f, 12f)
                moveTo(5.6f, 5.6f); lineTo(7.2f, 7.2f)
                moveTo(16.8f, 16.8f); lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f); lineTo(16.8f, 7.2f)
                moveTo(7.2f, 16.8f); lineTo(5.6f, 18.4f)
            }
        }
    }

    val Palette: ImageVector by lazy {
        outlineIcon("Palette") {
            strokePath {
                moveTo(12f, 3.5f)
                curveTo(7.3f, 3.5f, 3.5f, 7.3f, 3.5f, 12f)
                curveTo(3.5f, 16.7f, 7.3f, 20.5f, 12f, 20.5f)
                curveTo(13.4f, 20.5f, 14.3f, 19.6f, 14.3f, 18.5f)
                curveTo(14.3f, 17.7f, 13.9f, 17.2f, 13.9f, 16.4f)
                curveTo(13.9f, 15.5f, 14.7f, 14.8f, 15.7f, 14.8f)
                lineTo(17.5f, 14.8f)
                curveTo(19.2f, 14.8f, 20.5f, 13.5f, 20.5f, 11.7f)
                curveTo(20.5f, 7.2f, 16.7f, 3.5f, 12f, 3.5f); close()
                moveTo(8.2f, 11.5f); lineTo(8.3f, 11.5f)
                moveTo(10.5f, 8f); lineTo(10.6f, 8f)
                moveTo(14.8f, 8.2f); lineTo(14.9f, 8.2f)
            }
        }
    }

    val Database: ImageVector by lazy {
        outlineIcon("Database") {
            strokePath {
                moveTo(5f, 6.5f)
                curveTo(5f, 4.8f, 8.1f, 3.5f, 12f, 3.5f)
                curveTo(15.9f, 3.5f, 19f, 4.8f, 19f, 6.5f)
                curveTo(19f, 8.2f, 15.9f, 9.5f, 12f, 9.5f)
                curveTo(8.1f, 9.5f, 5f, 8.2f, 5f, 6.5f); close()
                moveTo(5f, 6.5f); lineTo(5f, 17.5f)
                curveTo(5f, 19.2f, 8.1f, 20.5f, 12f, 20.5f)
                curveTo(15.9f, 20.5f, 19f, 19.2f, 19f, 17.5f)
                lineTo(19f, 6.5f)
                moveTo(5f, 12f)
                curveTo(5f, 13.7f, 8.1f, 15f, 12f, 15f)
                curveTo(15.9f, 15f, 19f, 13.7f, 19f, 12f)
            }
        }
    }

    val Sliders: ImageVector by lazy {
        outlineIcon("Sliders") {
            strokePath {
                moveTo(4f, 7f); lineTo(13f, 7f); moveTo(17f, 7f); lineTo(20f, 7f); moveTo(15f, 5f); lineTo(15f, 9f)
                moveTo(4f, 12f); lineTo(7f, 12f); moveTo(11f, 12f); lineTo(20f, 12f); moveTo(9f, 10f); lineTo(9f, 14f)
                moveTo(4f, 17f); lineTo(14f, 17f); moveTo(18f, 17f); lineTo(20f, 17f); moveTo(16f, 15f); lineTo(16f, 19f)
            }
        }
    }

    val Tower: ImageVector by lazy {
        outlineIcon("Tower") {
            strokePath {
                moveTo(5f, 20f); lineTo(19f, 20f)
                moveTo(6.5f, 20f); lineTo(6.5f, 16f); lineTo(17.5f, 16f); lineTo(17.5f, 20f)
                moveTo(8f, 16f); lineTo(8f, 12f); lineTo(16f, 12f); lineTo(16f, 16f)
                moveTo(9.5f, 12f); lineTo(9.5f, 8f); lineTo(14.5f, 8f); lineTo(14.5f, 12f)
                moveTo(12f, 4.5f); lineTo(12f, 8f)
            }
        }
    }

    val Grid: ImageVector by lazy {
        outlineIcon("Grid") {
            strokePath {
                moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
                moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
                moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
                moveTo(14f, 14f); lineTo(20f, 14f); lineTo(20f, 20f); lineTo(14f, 20f); close()
            }
        }
    }

    val Routine: ImageVector by lazy {
        outlineIcon("Routine") {
            strokePath {
                moveTo(5f, 4.5f); lineTo(19f, 4.5f); lineTo(19f, 20f); lineTo(5f, 20f); close()
                moveTo(8.5f, 2.8f); lineTo(8.5f, 6f)
                moveTo(15.5f, 2.8f); lineTo(15.5f, 6f)
                moveTo(5f, 9.2f); lineTo(19f, 9.2f)
                moveTo(9.2f, 14f); lineTo(11.2f, 16f); lineTo(15f, 12f)
            }
        }
    }

    val Flame: ImageVector by lazy {
        outlineIcon("Flame") {
            strokePath {
                moveTo(12f, 3f)
                curveTo(15f, 7f, 18f, 9.5f, 18f, 13.8f)
                curveTo(18f, 17.8f, 15.3f, 21f, 12f, 21f)
                curveTo(8.7f, 21f, 6f, 17.8f, 6f, 13.8f)
                curveTo(6f, 11.5f, 7.2f, 9.8f, 8.2f, 8.8f)
                curveTo(8.3f, 10.6f, 9.4f, 11.4f, 9.4f, 11.4f)
                curveTo(10.5f, 9.2f, 11f, 6.2f, 12f, 3f); close()
            }
        }
    }

    val Parachute: ImageVector by lazy {
        outlineIcon("Parachute") {
            strokePath {
                moveTo(4f, 11f)
                curveTo(4f, 6.5f, 7.6f, 3.5f, 12f, 3.5f)
                curveTo(16.4f, 3.5f, 20f, 6.5f, 20f, 11f); close()
                moveTo(4f, 11f); lineTo(12f, 18.5f)
                moveTo(20f, 11f); lineTo(12f, 18.5f)
                moveTo(12f, 11f); lineTo(12f, 18.5f)
                moveTo(10f, 20.5f); lineTo(14f, 20.5f)
            }
        }
    }

    val Warning: ImageVector by lazy {
        outlineIcon("Warning") {
            strokePath {
                moveTo(12f, 4f); lineTo(20.5f, 19.2f); lineTo(3.5f, 19.2f); close()
                moveTo(12f, 10f); lineTo(12f, 13.8f)
                moveTo(12f, 16.5f); lineTo(12f, 16.7f)
            }
        }
    }

    val Back: ImageVector by lazy {
        outlineIcon("Back") {
            strokePath {
                moveTo(19f, 12f); lineTo(5f, 12f)
                moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        outlineIcon("ChevronRight") {
            strokePath {
                moveTo(9.5f, 6.5f); lineTo(15f, 12f); lineTo(9.5f, 17.5f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        outlineIcon("Plus") {
            strokePath {
                moveTo(12f, 5.5f); lineTo(12f, 18.5f)
                moveTo(5.5f, 12f); lineTo(18.5f, 12f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        outlineIcon("Minus") {
            strokePath {
                moveTo(5.5f, 12f); lineTo(18.5f, 12f)
            }
        }
    }

    val Close: ImageVector by lazy {
        outlineIcon("Close") {
            strokePath {
                moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
            }
        }
    }

    val Check: ImageVector by lazy {
        outlineIcon("Check") {
            strokePath {
                moveTo(5f, 12.5f); lineTo(9.8f, 17.2f); lineTo(19f, 7.5f)
            }
        }
    }

    val Search: ImageVector by lazy {
        outlineIcon("Search") {
            strokePath {
                moveTo(11f, 4.2f)
                curveTo(14.76f, 4.2f, 17.8f, 7.24f, 17.8f, 11f)
                curveTo(17.8f, 14.76f, 14.76f, 17.8f, 11f, 17.8f)
                curveTo(7.24f, 17.8f, 4.2f, 14.76f, 4.2f, 11f)
                curveTo(4.2f, 7.24f, 7.24f, 4.2f, 11f, 4.2f); close()
                moveTo(16f, 16f); lineTo(19.8f, 19.8f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        outlineIcon("Trash") {
            strokePath {
                moveTo(4.5f, 7f); lineTo(19.5f, 7f)
                moveTo(9f, 4f); lineTo(15f, 4f)
                moveTo(6.8f, 7f); lineTo(7.7f, 19.8f); lineTo(16.3f, 19.8f); lineTo(17.2f, 7f)
                moveTo(10.5f, 11f); lineTo(10.5f, 16.2f)
                moveTo(13.5f, 11f); lineTo(13.5f, 16.2f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        outlineIcon("Edit") {
            strokePath {
                moveTo(4.5f, 19.5f); lineTo(8.5f, 18.6f); lineTo(18.6f, 8.5f); lineTo(15.5f, 5.4f); lineTo(5.4f, 15.5f); close()
                moveTo(13.5f, 7.4f); lineTo(16.6f, 10.5f)
            }
        }
    }

    val More: ImageVector by lazy {
        outlineIcon("More") {
            strokePath {
                moveTo(5.5f, 12f); lineTo(5.6f, 12f)
                moveTo(12f, 12f); lineTo(12.1f, 12f)
                moveTo(18.5f, 12f); lineTo(18.6f, 12f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        outlineIcon("Lock") {
            strokePath {
                moveTo(6f, 11f); lineTo(18f, 11f); lineTo(18f, 19.8f); lineTo(6f, 19.8f); close()
                moveTo(8.6f, 11f); lineTo(8.6f, 7.6f)
                curveTo(8.6f, 5.6f, 10.1f, 4.2f, 12f, 4.2f)
                curveTo(13.9f, 4.2f, 15.4f, 5.6f, 15.4f, 7.6f)
                lineTo(15.4f, 11f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        outlineIcon("Bell") {
            strokePath {
                moveTo(6f, 15.8f); lineTo(6f, 10.5f)
                curveTo(6f, 7.2f, 8.7f, 4.5f, 12f, 4.5f)
                curveTo(15.3f, 4.5f, 18f, 7.2f, 18f, 10.5f)
                lineTo(18f, 15.8f); lineTo(19.8f, 17.8f); lineTo(4.2f, 17.8f); close()
                moveTo(10f, 20f); lineTo(14f, 20f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        outlineIcon("Refresh") {
            strokePath {
                moveTo(19.2f, 12f)
                curveTo(19.2f, 15.98f, 15.98f, 19.2f, 12f, 19.2f)
                curveTo(8.02f, 19.2f, 4.8f, 15.98f, 4.8f, 12f)
                curveTo(4.8f, 8.02f, 8.02f, 4.8f, 12f, 4.8f)
                curveTo(14.4f, 4.8f, 16.5f, 5.9f, 17.9f, 7.7f)
                moveTo(18.3f, 4.2f); lineTo(18f, 7.8f); lineTo(14.4f, 7.8f)
            }
        }
    }

    val Info: ImageVector by lazy {
        outlineIcon("Info") {
            strokePath {
                moveTo(12f, 3.5f)
                curveTo(16.69f, 3.5f, 20.5f, 7.31f, 20.5f, 12f)
                curveTo(20.5f, 16.69f, 16.69f, 20.5f, 12f, 20.5f)
                curveTo(7.31f, 20.5f, 3.5f, 16.69f, 3.5f, 12f)
                curveTo(3.5f, 7.31f, 7.31f, 3.5f, 12f, 3.5f); close()
                moveTo(12f, 11f); lineTo(12f, 16f)
                moveTo(12f, 8f); lineTo(12f, 8.2f)
            }
        }
    }

    val Help: ImageVector by lazy {
        outlineIcon("Help") {
            strokePath {
                moveTo(12f, 3.5f)
                curveTo(16.69f, 3.5f, 20.5f, 7.31f, 20.5f, 12f)
                curveTo(20.5f, 16.69f, 16.69f, 20.5f, 12f, 20.5f)
                curveTo(7.31f, 20.5f, 3.5f, 16.69f, 3.5f, 12f)
                curveTo(3.5f, 7.31f, 7.31f, 3.5f, 12f, 3.5f); close()
                moveTo(9.8f, 9.2f)
                curveTo(9.8f, 8.0f, 10.75f, 7.1f, 12f, 7.1f)
                curveTo(13.25f, 7.1f, 14.2f, 7.95f, 14.2f, 9.1f)
                curveTo(14.2f, 10.25f, 13.1f, 10.8f, 12.2f, 11.4f)
                curveTo(12f, 11.6f, 12f, 12.0f, 12f, 13.2f)
                moveTo(12f, 16.4f); lineTo(12f, 16.6f)
            }
        }
    }

    val Flashlight: ImageVector by lazy {
        outlineIcon("Flashlight") {
            strokePath {
                moveTo(8f, 3.5f); lineTo(16f, 3.5f); lineTo(15f, 8f); lineTo(13.5f, 10f)
                lineTo(13.5f, 20.2f); lineTo(10.5f, 20.2f); lineTo(10.5f, 10f); lineTo(9f, 8f); close()
                moveTo(12f, 13f); lineTo(12f, 15f)
            }
        }
    }

    val Play: ImageVector by lazy {
        outlineIcon("Play") {
            strokePath {
                moveTo(8f, 5.2f); lineTo(18.5f, 12f); lineTo(8f, 18.8f); close()
            }
        }
    }

    val Share: ImageVector by lazy {
        outlineIcon("Share") {
            strokePath {
                moveTo(18f, 5f)
                curveTo(19.1f, 5f, 20f, 5.9f, 20f, 7f)
                curveTo(20f, 8.1f, 19.1f, 9f, 18f, 9f)
                curveTo(16.9f, 9f, 16f, 8.1f, 16f, 7f)
                curveTo(16f, 5.9f, 16.9f, 5f, 18f, 5f); close()
                moveTo(6f, 10f)
                curveTo(7.1f, 10f, 8f, 10.9f, 8f, 12f)
                curveTo(8f, 13.1f, 7.1f, 14f, 6f, 14f)
                curveTo(4.9f, 14f, 4f, 13.1f, 4f, 12f)
                curveTo(4f, 10.9f, 4.9f, 10f, 6f, 10f); close()
                moveTo(18f, 15f)
                curveTo(19.1f, 15f, 20f, 15.9f, 20f, 17f)
                curveTo(20f, 18.1f, 19.1f, 19f, 18f, 19f)
                curveTo(16.9f, 19f, 16f, 18.1f, 16f, 17f)
                curveTo(16f, 15.9f, 16.9f, 15f, 18f, 15f); close()
                moveTo(7.8f, 11.1f); lineTo(16.2f, 7.9f)
                moveTo(7.8f, 12.9f); lineTo(16.2f, 16.1f)
            }
        }
    }

    val Community: ImageVector by lazy {
        outlineIcon("Community") {
            strokePath {
                moveTo(9f, 11f)
                curveTo(10.66f, 11f, 12f, 9.66f, 12f, 8f)
                curveTo(12f, 6.34f, 10.66f, 5f, 9f, 5f)
                curveTo(7.34f, 5f, 6f, 6.34f, 6f, 8f)
                curveTo(6f, 9.66f, 7.34f, 11f, 9f, 11f); close()
                moveTo(3.5f, 19f)
                curveTo(3.5f, 15.96f, 5.96f, 14f, 9f, 14f)
                curveTo(12.04f, 14f, 14.5f, 15.96f, 14.5f, 19f)
                moveTo(15.5f, 11f)
                curveTo(16.88f, 11f, 18f, 9.88f, 18f, 8.5f)
                curveTo(18f, 7.12f, 16.88f, 6f, 15.5f, 6f)
                moveTo(16.5f, 14.5f)
                curveTo(18.7f, 14.8f, 20.5f, 16.4f, 20.5f, 19f)
            }
        }
    }
}
