package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.CrtVoid

/**
 * Static fixed-bunker CRT backdrop — zero animations, zero mobile van imagery.
 */
@Composable
fun StaticBunkerBackdrop(
    useBunkerArt: Boolean = true,
    modifier: Modifier = Modifier,
    contentDescription: String = "Búnker fijo Frecuencia Cero 1986"
) {
    Box(modifier = modifier.background(CrtVoid)) {
        Image(
            painter = painterResource(id = if (useBunkerArt) R.drawable.img_scene_bunker else R.drawable.img_scene_wasteland),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            alpha = 0.24f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to CrtVoid.copy(alpha = 0.72f),
                        0.5f to CrtVoid.copy(alpha = 0.85f),
                        1f to CrtVoid.copy(alpha = 0.98f)
                    )
                )
        )
    }
}
