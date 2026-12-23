package com.lafamilia.app.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lafamilia.app.ui.theme.LocalStyle

/** The app logo as a rounded badge: the chosen style's launcher icon (Bayt: the house with a speech-bubble door). */
@Composable
fun BaytLogo(size: Dp, modifier: Modifier = Modifier, ring: Color? = null) {
    val shape = RoundedCornerShape(size * 0.27f)
    Box(
        modifier
            .size(size)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(LocalStyle.current.logo)
            .then(if (ring != null) Modifier.border(3.dp, ring, shape) else Modifier)
    ) {
        // Decorative: the app name is always written next to it.
        Image(painterResource(LocalStyle.current.logoArt), contentDescription = null, modifier = Modifier.fillMaxSize())
    }
}
