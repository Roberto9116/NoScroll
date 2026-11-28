package com.noscroll.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.noscroll.app.R
import com.noscroll.app.data.SocialApp

/**
 * Official brand marks as Android vector drawables, placed on compact brand tiles.
 * The marks are not hand-drawn: each one uses the real Simple Icons path.
 */
@Composable
fun SocialBrandLogo(
    app: SocialApp,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val radius = size * 0.24f
    val shape = RoundedCornerShape(radius)
    when (app) {
        SocialApp.YOUTUBE -> BrandTile(
            modifier = modifier,
            size = size,
            shape = shape,
            background = Color.White
        ) {
            BrandImage(
                resource = R.drawable.ic_brand_youtube,
                size = size * 0.84f
            )
        }

        SocialApp.TIKTOK -> BrandTile(
            modifier = modifier,
            size = size,
            shape = shape,
            background = Color(0xFF050505)
        ) {
            val noteSize = size * 0.66f
            BrandImage(
                resource = R.drawable.ic_brand_tiktok,
                size = noteSize,
                tint = Color(0xFF25F4EE),
                modifier = Modifier.offset(x = (-1.2).dp, y = 1.2.dp)
            )
            BrandImage(
                resource = R.drawable.ic_brand_tiktok,
                size = noteSize,
                tint = Color(0xFFFE2C55),
                modifier = Modifier.offset(x = 1.2.dp, y = (-1.2).dp)
            )
            BrandImage(
                resource = R.drawable.ic_brand_tiktok,
                size = noteSize,
                tint = Color.White
            )
        }

        SocialApp.INSTAGRAM -> {
            val extentPx = with(LocalDensity.current) { size.toPx() }
            val brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFEDA75),
                    Color(0xFFFA7E1E),
                    Color(0xFFD62976),
                    Color(0xFF962FBF),
                    Color(0xFF4F5BD5)
                ),
                start = Offset(0f, extentPx),
                end = Offset(extentPx, 0f)
            )
            BrandTile(
                modifier = modifier,
                size = size,
                shape = shape,
                brush = brush
            ) {
                BrandImage(
                    resource = R.drawable.ic_brand_instagram,
                    size = size * 0.58f,
                    tint = Color.White
                )
            }
        }

        SocialApp.FACEBOOK -> BrandTile(
            modifier = modifier,
            size = size,
            shape = shape,
            background = Color.White
        ) {
            BrandImage(
                resource = R.drawable.ic_brand_facebook,
                size = size * 0.86f
            )
        }

        SocialApp.X -> BrandTile(
            modifier = modifier,
            size = size,
            shape = shape,
            background = Color(0xFF050505),
            border = true
        ) {
            BrandImage(
                resource = R.drawable.ic_brand_x,
                size = size * 0.54f,
                tint = Color.White
            )
        }
    }
}

@Composable
private fun BrandTile(
    modifier: Modifier,
    size: Dp,
    shape: RoundedCornerShape,
    background: Color? = null,
    brush: Brush? = null,
    border: Boolean = false,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(
                when {
                    brush != null -> Modifier.background(brush)
                    background != null -> Modifier.background(background)
                    else -> Modifier
                }
            )
            .then(
                if (border) {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.18f), shape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun BrandImage(
    resource: Int,
    size: Dp,
    tint: Color? = null,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(resource),
        contentDescription = null,
        modifier = modifier.size(size),
        colorFilter = tint?.let { ColorFilter.tint(it) }
    )
}
