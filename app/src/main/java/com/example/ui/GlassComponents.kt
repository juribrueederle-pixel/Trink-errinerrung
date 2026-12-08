package com.example.ui

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DimViolet
import com.example.ui.theme.GlassBorderAccent
import com.example.ui.theme.GlassBorderBottom
import com.example.ui.theme.GlassBorderTop
import com.example.ui.theme.GlassFillBottom
import com.example.ui.theme.GlassFillTop
import com.example.ui.theme.LavenderBright
import com.example.ui.theme.MagentaOrchid
import com.example.ui.theme.PlumAbyss
import com.example.ui.theme.PlumSurface
import com.example.ui.theme.PlumVoid
import com.example.ui.theme.VioletPrimary

@Composable
fun AmbientGlassBackdrop(isActive: Boolean, modifier: Modifier = Modifier) {
  val infiniteTransition = rememberInfiniteTransition(label = "ambient_drift")
  val drift by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 9000),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "orb_drift",
    )

  val orbAlpha by
    animateColorAsState(
      targetValue =
        if (isActive) VioletPrimary.copy(alpha = 0.28f) else MagentaOrchid.copy(alpha = 0.16f),
      animationSpec = tween(durationMillis = 600),
      label = "orb_alpha",
    )

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(PlumVoid, PlumAbyss, PlumVoid),
          )
        )
  ) {
    val blurModifier =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
          renderEffect = RenderEffect.createBlurEffect(90f, 90f, Shader.TileMode.CLAMP)
            .asComposeRenderEffect()
        }
      } else {
        Modifier
      }

    Box(
      modifier =
        Modifier.fillMaxSize().then(blurModifier).drawBehind {
          val topOrbCenter =
            Offset(
              x = size.width * (0.22f + 0.10f * drift),
              y = size.height * (0.16f + 0.04f * drift),
            )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(orbAlpha, Color.Transparent),
                center = topOrbCenter,
                radius = size.width * 0.74f,
              ),
            radius = size.width * 0.74f,
            center = topOrbCenter,
          )

          val midOrbCenter =
            Offset(
              x = size.width * (0.85f - 0.10f * drift),
              y = size.height * (0.56f - 0.05f * drift),
            )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(MagentaOrchid.copy(alpha = 0.22f), Color.Transparent),
                center = midOrbCenter,
                radius = size.width * 0.68f,
              ),
            radius = size.width * 0.68f,
            center = midOrbCenter,
          )

          val bottomOrbCenter =
            Offset(
              x = size.width * 0.45f,
              y = size.height * 0.92f,
            )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(VioletPrimary.copy(alpha = 0.14f), Color.Transparent),
                center = bottomOrbCenter,
                radius = size.width * 0.58f,
              ),
            radius = size.width * 0.58f,
            center = bottomOrbCenter,
          )
        }
    )
  }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 28.dp,
  highlighted: Boolean = false,
  content: @Composable BoxScope.() -> Unit,
) {
  val shape: Shape = RoundedCornerShape(cornerRadius)
  val borderBrush =
    Brush.linearGradient(
      colors =
        if (highlighted) {
          listOf(LavenderBright.copy(alpha = 0.46f), GlassBorderAccent, GlassBorderBottom)
        } else {
          listOf(GlassBorderTop, GlassBorderAccent, GlassBorderBottom)
        }
    )

  Box(
    modifier =
      modifier
        .clip(shape)
        .background(PlumSurface.copy(alpha = 0.60f))
        .background(
          Brush.linearGradient(
            colors = listOf(GlassFillTop, GlassFillBottom),
          )
        )
        .border(BorderStroke(1.dp, borderBrush), shape),
    content = content,
  )
}

@Composable
fun StatusGlassPill(
  isActive: Boolean,
  activeText: String,
  pausedText: String,
  modifier: Modifier = Modifier,
) {
  val dotColor by
    animateColorAsState(
      targetValue = if (isActive) LavenderBright else DimViolet,
      animationSpec = tween(350),
      label = "status_dot_color",
    )

  Surface(
    modifier = modifier,
    shape = CircleShape,
    color =
      if (isActive) VioletPrimary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f),
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (isActive) LavenderBright.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.12f),
      ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier =
          Modifier.size(8.dp)
            .clip(CircleShape)
            .background(dotColor)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = if (isActive) activeText else pausedText,
        style = MaterialTheme.typography.labelMedium,
        color = if (isActive) LavenderBright else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
