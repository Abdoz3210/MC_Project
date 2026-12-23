package com.lafamilia.app.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Line icons for photos and voice notes (camera, gallery, mic, pause, trash). The core icon
 * set has none of these, so they are drawn here, 24 x 24 like the rest.
 */
object MediaIcons {
    val Message = line("message", "M4 5h16v11H9l-5 4z")
    val Mail = line("mail", "M3 5h18v14H3z M3 7l9 6 9-6")
    val Phone = line("phone", "M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A17 17 0 0 1 3 6a2 2 0 0 1 2-2z")
    val Camera = line("camera", "M4 8h3l2-3h6l2 3h3v11H4z M15.5 13a3.5 3.5 0 1 1-7 0a3.5 3.5 0 1 1 7 0")
    val Gallery = line("gallery", "M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z M11 10a2 2 0 1 1-4 0a2 2 0 1 1 4 0 M21 17l-5-5-9 8")
    val Mic = line("mic", "M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3z M5 11a7 7 0 0 0 14 0 M12 18v3")
    val Trash = line("trash", "M4 7h16 M9 7V4h6v3 M6 7l1 13h10l1-13")
    val Attach = line("attach", "M12 5v14 M5 12h14")
    val Pause = filled("pause", "M7 5h3.5v14H7z M13.5 5H17v14h-3.5z")
    val Play = filled("play", "M8 5l11 7-11 7z")

    private fun line(name: String, d: String) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = PathParser().parsePathString(d).toNodes(),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }.build()

    private fun filled(name: String, d: String) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        addPath(pathData = PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color.Black))
    }.build()
}
