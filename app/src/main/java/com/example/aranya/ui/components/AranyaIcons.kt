package com.example.aranya.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Self-contained custom vector icon definitions exactly matching the Aranya Figma design aesthetic.
 */
object AranyaIcons {

    val ArrowBack: ImageVector = ImageVector.Builder(
        name = "ArrowBack",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(15f, 18f)
            lineTo(9f, 12f)
            lineTo(15f, 6f)
        }
    }.build()

    val ArrowForward: ImageVector = ImageVector.Builder(
        name = "ArrowForward",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(9f, 6f)
            lineTo(15f, 12f)
            lineTo(9f, 18f)
        }
    }.build()

    val Send: ImageVector = ImageVector.Builder(
        name = "Send",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = SolidColor(Color.White),
            stroke = null
        ) {
            moveTo(2.01f, 21f)
            lineTo(23f, 12f)
            lineTo(2.01f, 3f)
            lineTo(2f, 10f)
            lineTo(17f, 12f)
            lineTo(2f, 14f)
            close()
        }
    }.build()

    val Search: ImageVector = ImageVector.Builder(
        name = "Search",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(11f, 19f)
            curveTo(15.418f, 19f, 19f, 15.418f, 19f, 11f)
            curveTo(19f, 6.582f, 15.418f, 3f, 11f, 3f)
            curveTo(6.582f, 3f, 3f, 6.582f, 3f, 11f)
            curveTo(3f, 15.418f, 6.582f, 19f, 11f, 19f)
            close()
            moveTo(21f, 21f)
            lineTo(16.65f, 16.65f)
        }
    }.build()

    val Check: ImageVector = ImageVector.Builder(
        name = "Check",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(5f, 12.5f)
            lineTo(9.5f, 17f)
            lineTo(19f, 7.5f)
        }
    }.build()

    val Info: ImageVector = ImageVector.Builder(
        name = "Info",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            close()
            moveTo(12f, 8f)
            verticalLineTo(8.01f)
            moveTo(12f, 12f)
            verticalLineTo(16f)
        }
    }.build()

    val Warning: ImageVector = ImageVector.Builder(
        name = "Warning",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 3f)
            lineTo(2f, 20f)
            horizontalLineTo(22f)
            close()
            moveTo(12f, 9f)
            verticalLineTo(13f)
            moveTo(12f, 17f)
            verticalLineTo(17.01f)
        }
    }.build()

    val Refresh: ImageVector = ImageVector.Builder(
        name = "Refresh",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(20f, 11f)
            curveTo(19.5f, 7f, 16f, 4f, 12f, 4f)
            curveTo(7.58f, 4f, 4f, 7.58f, 4f, 12f)
            curveTo(4f, 16.42f, 7.58f, 20f, 12f, 20f)
            curveTo(15.5f, 20f, 18.5f, 17.5f, 19.5f, 14f)
            moveTo(20f, 4f)
            verticalLineTo(11f)
            horizontalLineTo(13f)
        }
    }.build()

    val LocationOn: ImageVector = ImageVector.Builder(
        name = "LocationOn",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 2f)
            curveTo(8.13f, 2f, 5f, 5.13f, 5f, 9f)
            curveTo(5f, 14.25f, 12f, 22f, 12f, 22f)
            curveTo(12f, 22f, 19f, 14.25f, 19f, 9f)
            curveTo(19f, 5.13f, 15.87f, 2f, 12f, 2f)
            close()
            moveTo(12f, 11.5f)
            curveTo(10.62f, 11.5f, 9.5f, 10.38f, 9.5f, 9f)
            curveTo(9.5f, 7.62f, 10.62f, 6.5f, 12f, 6.5f)
            curveTo(13.38f, 6.5f, 14.5f, 7.62f, 14.5f, 9f)
            curveTo(14.5f, 10.38f, 13.38f, 11.5f, 12f, 11.5f)
            close()
        }
    }.build()

    val Home: ImageVector = ImageVector.Builder(
        name = "Home",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3f, 9.5f)
            lineTo(12f, 3f)
            lineTo(21f, 9.5f)
            verticalLineTo(20f)
            curveTo(21f, 20.55f, 20.55f, 21f, 20f, 21f)
            horizontalLineTo(4f)
            curveTo(3.45f, 21f, 3f, 20.55f, 3f, 20f)
            close()
            moveTo(9f, 21f)
            verticalLineTo(12f)
            horizontalLineTo(15f)
            verticalLineTo(21f)
        }
    }.build()

    val Leaf: ImageVector = ImageVector.Builder(
        name = "Leaf",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(20.5f, 3.5f)
            curveTo(16f, 3f, 7f, 6f, 4.5f, 13f)
            curveTo(2.8f, 17.5f, 6.5f, 20.5f, 11f, 19.5f)
            curveTo(18f, 17f, 21f, 8f, 20.5f, 3.5f)
            close()
            moveTo(4.5f, 19.5f)
            lineTo(13f, 11f)
        }
    }.build()

    val SettingsGear: ImageVector = ImageVector.Builder(
        name = "SettingsGear",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 15f)
            curveTo(13.66f, 15f, 15f, 13.66f, 15f, 12f)
            curveTo(15f, 10.34f, 13.66f, 9f, 12f, 9f)
            curveTo(10.34f, 9f, 9f, 10.34f, 9f, 12f)
            curveTo(9f, 13.66f, 10.34f, 15f, 12f, 15f)
            close()
            moveTo(19.4f, 15f)
            curveTo(19.5f, 14.5f, 19.6f, 13.9f, 19.6f, 13.4f)
            curveTo(19.6f, 12.9f, 19.5f, 12.3f, 19.4f, 11.8f)
            lineTo(21.5f, 10.2f)
            curveTo(21.7f, 10f, 21.8f, 9.7f, 21.6f, 9.4f)
            lineTo(19.6f, 6f)
            curveTo(19.5f, 5.7f, 19.2f, 5.6f, 18.9f, 5.7f)
            lineTo(16.4f, 6.7f)
            curveTo(15.6f, 6.1f, 14.8f, 5.6f, 13.9f, 5.3f)
            lineTo(13.5f, 2.6f)
            curveTo(13.5f, 2.3f, 13.2f, 2f, 12.9f, 2f)
            lineTo(10.9f, 2f)
            curveTo(10.6f, 2f, 10.4f, 2.3f, 10.3f, 2.6f)
            lineTo(10f, 5.3f)
            curveTo(9.1f, 5.6f, 8.3f, 6.1f, 7.5f, 6.7f)
            lineTo(5f, 5.7f)
            curveTo(4.7f, 5.6f, 4.4f, 5.7f, 4.3f, 6f)
            lineTo(2.3f, 9.4f)
            curveTo(2.1f, 9.7f, 2.2f, 10f, 2.4f, 10.2f)
            lineTo(4.5f, 11.8f)
            curveTo(4.4f, 12.3f, 4.3f, 12.9f, 4.3f, 13.4f)
            curveTo(4.3f, 13.9f, 4.4f, 14.5f, 4.5f, 15f)
            lineTo(2.4f, 16.6f)
            curveTo(2.2f, 16.8f, 2.1f, 17.1f, 2.3f, 17.4f)
            lineTo(4.3f, 20.8f)
            curveTo(4.4f, 21.1f, 4.7f, 21.2f, 5f, 21.1f)
            lineTo(7.5f, 20.1f)
            curveTo(8.3f, 20.7f, 9.1f, 21.2f, 10f, 21.5f)
            lineTo(10.3f, 24.2f)
            curveTo(10.4f, 24.5f, 10.6f, 24.7f, 10.9f, 24.7f)
            lineTo(12.9f, 24.7f)
            curveTo(13.2f, 24.7f, 13.5f, 24.5f, 13.5f, 24.2f)
            lineTo(13.9f, 21.5f)
            curveTo(14.8f, 21.2f, 15.6f, 20.7f, 16.4f, 20.1f)
            lineTo(18.9f, 21.1f)
            curveTo(19.2f, 21.2f, 19.5f, 21.1f, 19.6f, 20.8f)
            lineTo(21.6f, 17.4f)
            curveTo(21.8f, 17.1f, 21.7f, 16.8f, 21.5f, 16.6f)
            close()
        }
    }.build()

    val ShieldCheck: ImageVector = ImageVector.Builder(
        name = "ShieldCheck",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 3f)
            lineTo(4f, 6.5f)
            verticalLineTo(11f)
            curveTo(4f, 16.5f, 7.5f, 20.5f, 12f, 22f)
            curveTo(16.5f, 20.5f, 20f, 16.5f, 20f, 11f)
            verticalLineTo(6.5f)
            lineTo(12f, 3f)
            close()
            moveTo(9f, 12f)
            lineTo(11f, 14f)
            lineTo(15f, 10f)
        }
    }.build()

    val Compass: ImageVector = ImageVector.Builder(
        name = "Compass",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            close()
            moveTo(16.24f, 7.76f)
            lineTo(14.12f, 14.12f)
            lineTo(7.76f, 16.24f)
            lineTo(9.88f, 9.88f)
            close()
        }
    }.build()

    val Sparkle: ImageVector = ImageVector.Builder(
        name = "Sparkle",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 2f)
            curveTo(12f, 7f, 17f, 12f, 22f, 12f)
            curveTo(17f, 12f, 12f, 17f, 12f, 22f)
            curveTo(12f, 17f, 7f, 12f, 2f, 12f)
            curveTo(7f, 12f, 12f, 7f, 12f, 2f)
            close()
        }
    }.build()

    val Download: ImageVector = ImageVector.Builder(
        name = "Download",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 3f)
            verticalLineTo(15f)
            moveTo(12f, 15f)
            lineTo(7f, 10f)
            moveTo(12f, 15f)
            lineTo(17f, 10f)
            moveTo(4f, 19f)
            horizontalLineTo(20f)
        }
    }.build()

    val Sliders: ImageVector = ImageVector.Builder(
        name = "Sliders",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 21f)
            verticalLineTo(14f)
            moveTo(4f, 10f)
            verticalLineTo(3f)
            moveTo(12f, 21f)
            verticalLineTo(12f)
            moveTo(12f, 8f)
            verticalLineTo(3f)
            moveTo(20f, 21f)
            verticalLineTo(16f)
            moveTo(20f, 12f)
            verticalLineTo(3f)
            moveTo(1f, 14f)
            horizontalLineTo(7f)
            moveTo(9f, 8f)
            horizontalLineTo(15f)
            moveTo(17f, 16f)
            horizontalLineTo(23f)
        }
    }.build()

    val StorageDrive: ImageVector = ImageVector.Builder(
        name = "StorageDrive",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 6f)
            curveTo(4f, 4f, 8f, 3f, 12f, 3f)
            curveTo(16f, 3f, 20f, 4f, 20f, 6f)
            curveTo(20f, 8f, 16f, 9f, 12f, 9f)
            curveTo(8f, 9f, 4f, 8f, 4f, 6f)
            close()
            moveTo(4f, 12f)
            curveTo(4f, 14f, 8f, 15f, 12f, 15f)
            curveTo(16f, 15f, 20f, 14f, 20f, 12f)
            moveTo(4f, 18f)
            curveTo(4f, 20f, 8f, 21f, 12f, 21f)
            curveTo(16f, 21f, 20f, 20f, 20f, 18f)
            moveTo(4f, 6f)
            verticalLineTo(18f)
            moveTo(20f, 6f)
            verticalLineTo(18f)
        }
    }.build()

    val Trail: ImageVector = ImageVector.Builder(
        name = "Trail",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 19f)
            curveTo(7f, 19f, 7f, 13f, 11f, 13f)
            curveTo(15f, 13f, 15f, 7f, 20f, 7f)
            moveTo(20f, 7f)
            lineTo(16f, 7f)
            moveTo(4f, 19f)
            lineTo(8f, 19f)
        }
    }.build()

    val Translate: ImageVector = ImageVector.Builder(
        name = "Translate",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(5f, 8f)
            lineTo(11f, 8f)
            moveTo(8f, 5f)
            lineTo(8f, 8f)
            curveTo(8f, 12f, 6f, 15f, 4f, 17f)
            moveTo(6.5f, 12f)
            curveTo(8f, 13.5f, 10f, 15f, 12f, 15.5f)
            moveTo(14f, 19f)
            lineTo(18f, 9f)
            lineTo(22f, 19f)
            moveTo(15.2f, 16.5f)
            lineTo(20.8f, 16.5f)
        }
    }.build()

    val BookDoc: ImageVector = ImageVector.Builder(
        name = "BookDoc",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 19.5f)
            curveTo(4f, 18.12f, 5.12f, 17f, 6.5f, 17f)
            horizontalLineTo(20f)
            moveTo(4f, 19.5f)
            curveTo(4f, 20.88f, 5.12f, 22f, 6.5f, 22f)
            horizontalLineTo(20f)
            moveTo(4f, 19.5f)
            verticalLineTo(4.5f)
            curveTo(4f, 3.12f, 5.12f, 2f, 6.5f, 2f)
            horizontalLineTo(20f)
            verticalLineTo(22f)
        }
    }.build()

    val Globe: ImageVector = ImageVector.Builder(
        name = "Globe",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            close()
            moveTo(2f, 12f)
            horizontalLineTo(22f)
            moveTo(12f, 2f)
            curveTo(14.5f, 5f, 16f, 8.5f, 16f, 12f)
            curveTo(16f, 15.5f, 14.5f, 19f, 12f, 22f)
            curveTo(9.5f, 19f, 8f, 15.5f, 8f, 12f)
            curveTo(8f, 8.5f, 9.5f, 5f, 12f, 2f)
            close()
        }
    }.build()

    val Stop: ImageVector = ImageVector.Builder(
        name = "Stop",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = SolidColor(Color.White),
            stroke = null
        ) {
            moveTo(7f, 7f)
            horizontalLineTo(17f)
            verticalLineTo(17f)
            horizontalLineTo(7f)
            close()
        }
    }.build()

    val Camera: ImageVector = ImageVector.Builder("Camera", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(4f, 7f); horizontalLineTo(8f); lineTo(9.5f, 5f); horizontalLineTo(14.5f); lineTo(16f, 7f); horizontalLineTo(20f)
            curveTo(21.1f, 7f, 22f, 7.9f, 22f, 9f); verticalLineTo(18f); curveTo(22f, 19.1f, 21.1f, 20f, 20f, 20f)
            horizontalLineTo(4f); curveTo(2.9f, 20f, 2f, 19.1f, 2f, 18f); verticalLineTo(9f); curveTo(2f, 7.9f, 2.9f, 7f, 4f, 7f)
            moveTo(12f, 10f); curveTo(14.2f, 10f, 16f, 11.8f, 16f, 14f); curveTo(16f, 16.2f, 14.2f, 18f, 12f, 18f)
            curveTo(9.8f, 18f, 8f, 16.2f, 8f, 14f); curveTo(8f, 11.8f, 9.8f, 10f, 12f, 10f)
        }
    }.build()

    val Gallery: ImageVector = ImageVector.Builder("Gallery", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(4f, 4f); horizontalLineTo(20f); curveTo(21.1f, 4f, 22f, 4.9f, 22f, 6f); verticalLineTo(18f)
            curveTo(22f, 19.1f, 21.1f, 20f, 20f, 20f); horizontalLineTo(4f); curveTo(2.9f, 20f, 2f, 19.1f, 2f, 18f)
            verticalLineTo(6f); curveTo(2f, 4.9f, 2.9f, 4f, 4f, 4f); close(); moveTo(2f, 16f); lineTo(8f, 10f); lineTo(12f, 14f)
            lineTo(15f, 11f); lineTo(22f, 18f); moveTo(16f, 8f); verticalLineTo(8.01f)
        }
    }.build()

    val Document: ImageVector = ImageVector.Builder("Document", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(6f, 3f); horizontalLineTo(14f); lineTo(19f, 8f); verticalLineTo(21f); horizontalLineTo(6f); close()
            moveTo(14f, 3f); verticalLineTo(8f); horizontalLineTo(19f); moveTo(9f, 13f); horizontalLineTo(16f); moveTo(9f, 17f); horizontalLineTo(16f)
        }
    }.build()

    val ChevronDown: ImageVector = ImageVector.Builder(
        name = "ChevronDown",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(6f, 9f)
            lineTo(12f, 15f)
            lineTo(18f, 9f)
        }
    }.build()

    val Close: ImageVector = ImageVector.Builder(
        name = "Close",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(18f, 6f)
            lineTo(6f, 18f)
            moveTo(6f, 6f)
            lineTo(18f, 18f)
        }
    }.build()

    val Bookmark: ImageVector = ImageVector.Builder(
        name = "Bookmark",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(19f, 21f)
            lineTo(12f, 16f)
            lineTo(5f, 21f)
            verticalLineTo(5f)
            curveTo(5f, 3.9f, 5.9f, 3f, 7f, 3f)
            horizontalLineTo(17f)
            curveTo(18.1f, 3f, 19f, 3.9f, 19f, 5f)
            close()
        }
    }.build()

    val BookmarkFilled: ImageVector = ImageVector.Builder(
        name = "BookmarkFilled",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = SolidColor(Color.Black),
            stroke = null
        ) {
            moveTo(19f, 21f)
            lineTo(12f, 16f)
            lineTo(5f, 21f)
            verticalLineTo(5f)
            curveTo(5f, 3.9f, 5.9f, 3f, 7f, 3f)
            horizontalLineTo(17f)
            curveTo(18.1f, 3f, 19f, 3.9f, 19f, 5f)
            close()
        }
    }.build()

    val Pause: ImageVector = ImageVector.Builder(
        name = "Pause",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(9f, 5f)
            verticalLineTo(19f)
            moveTo(15f, 5f)
            verticalLineTo(19f)
        }
    }.build()

    val Play: ImageVector = ImageVector.Builder(
        name = "Play",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(7f, 5f)
            lineTo(19f, 12f)
            lineTo(7f, 19f)
            close()
        }
    }.build()

    val User: ImageVector = ImageVector.Builder(
        name = "User",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(20f, 21f)
            verticalLineTo(19f)
            curveTo(20f, 16.79f, 18.21f, 15f, 16f, 15f)
            horizontalLineTo(8f)
            curveTo(5.79f, 15f, 4f, 16.79f, 4f, 19f)
            verticalLineTo(21f)
            moveTo(12f, 11f)
            curveTo(14.21f, 11f, 16f, 9.21f, 16f, 7f)
            curveTo(16f, 4.79f, 14.21f, 3f, 12f, 3f)
            curveTo(9.79f, 3f, 8f, 4.79f, 8f, 7f)
            curveTo(8f, 9.21f, 9.79f, 11f, 12f, 11f)
            close()
        }
    }.build()

    val Trash: ImageVector = ImageVector.Builder(
        name = "Trash",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3f, 6f)
            horizontalLineTo(21f)
            moveTo(8f, 6f)
            verticalLineTo(4f)
            curveTo(8f, 3.45f, 8.45f, 3f, 9f, 3f)
            horizontalLineTo(15f)
            curveTo(15.55f, 3f, 16f, 3.45f, 16f, 4f)
            verticalLineTo(6f)
            moveTo(19f, 6f)
            verticalLineTo(20f)
            curveTo(19f, 20.55f, 18.55f, 21f, 18f, 21f)
            horizontalLineTo(6f)
            curveTo(5.45f, 21f, 5f, 20.55f, 5f, 20f)
            verticalLineTo(6f)
            moveTo(10f, 11f)
            verticalLineTo(17f)
            moveTo(14f, 11f)
            verticalLineTo(17f)
        }
    }.build()

    val ChevronUp: ImageVector = ImageVector.Builder(
        name = "ChevronUp",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(18f, 15f)
            lineTo(12f, 9f)
            lineTo(6f, 15f)
        }
    }.build()

    val MapFold: ImageVector = ImageVector.Builder(
        name = "MapFold",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3f, 6f)
            lineTo(9f, 3f)
            lineTo(15f, 6f)
            lineTo(21f, 3f)
            verticalLineTo(18f)
            lineTo(15f, 21f)
            lineTo(9f, 18f)
            lineTo(3f, 21f)
            close()
            moveTo(9f, 3f)
            verticalLineTo(18f)
            moveTo(15f, 6f)
            verticalLineTo(21f)
        }
    }.build()

    val Layers: ImageVector = ImageVector.Builder(
        name = "Layers",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 2f)
            lineTo(2f, 7f)
            lineTo(12f, 12f)
            lineTo(22f, 7f)
            close()
            moveTo(2f, 12f)
            lineTo(12f, 17f)
            lineTo(22f, 12f)
            moveTo(2f, 17f)
            lineTo(12f, 22f)
            lineTo(22f, 17f)
        }
    }.build()

    val Crosshair: ImageVector = ImageVector.Builder(
        name = "Crosshair",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 2f)
            verticalLineTo(5f)
            moveTo(12f, 19f)
            verticalLineTo(22f)
            moveTo(2f, 12f)
            horizontalLineTo(5f)
            moveTo(19f, 12f)
            horizontalLineTo(22f)
            moveTo(12f, 19f)
            curveTo(15.866f, 19f, 19f, 15.866f, 19f, 12f)
            curveTo(19f, 8.134f, 15.866f, 5f, 12f, 5f)
            curveTo(8.134f, 5f, 5f, 8.134f, 5f, 12f)
            curveTo(5f, 15.866f, 8.134f, 19f, 12f, 19f)
            close()
            moveTo(12f, 14f)
            curveTo(13.105f, 14f, 14f, 13.105f, 14f, 12f)
            curveTo(14f, 10.895f, 13.105f, 10f, 12f, 10f)
            curveTo(10.895f, 10f, 10f, 10.895f, 10f, 12f)
            curveTo(10f, 13.105f, 10.895f, 14f, 12f, 14f)
            close()
        }
    }.build()

    val Plus: ImageVector = ImageVector.Builder(
        name = "Plus",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(12f, 5f)
            verticalLineTo(19f)
            moveTo(5f, 12f)
            horizontalLineTo(19f)
        }
    }.build()

    val Minus: ImageVector = ImageVector.Builder(
        name = "Minus",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(5f, 12f)
            horizontalLineTo(19f)
        }
    }.build()

    val RouteArrow: ImageVector = ImageVector.Builder(
        name = "RouteArrow",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 2f)
            lineTo(22f, 12f)
            lineTo(12f, 22f)
            lineTo(2f, 12f)
            close()
            moveTo(9f, 15f)
            verticalLineTo(11f)
            curveTo(9f, 10.45f, 9.45f, 10f, 10f, 10f)
            horizontalLineTo(15f)
            moveTo(13f, 8f)
            lineTo(15.5f, 10f)
            lineTo(13f, 12f)
        }
    }.build()
}
