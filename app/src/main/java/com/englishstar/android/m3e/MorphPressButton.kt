package com.englishstar.android.m3e

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.englishstar.android.ui.LocalHapticsEnabled

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MorphPressButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    icon: ImageVector? = null,
    height: Dp? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val view = LocalView.current
    val hapticsOn = LocalHapticsEnabled.current

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val hovered by interaction.collectIsHoveredAsState()

    val morph = remember { Morph(MaterialShapes.Pill, MaterialShapes.Cookie9Sided) }

    val morphProgress by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = motion.defaultSpatialSpec<Float>(),
        label = "morphProgress"
    )
    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            pressed -> 0.94f
            hovered -> 1.02f
            else -> 1f
        },
        animationSpec = motion.fastSpatialSpec<Float>(),
        label = "pressScale"
    )

    val shape: Shape = remember(morph, morphProgress) { MorphShape(morph, morphProgress) }
    val finalContentColor = if (enabled) contentColor else colors.onSurface.copy(alpha = 0.38f)
    val container = if (enabled) containerColor else colors.onSurface.copy(alpha = 0.12f)

    CompositionLocalProvider(LocalContentColor provides finalContentColor) {
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .then(if (height != null) Modifier.height(height) else Modifier)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .focusRing(visible = focused && enabled, shape = shape, color = colors.primary)
                .clip(shape)
                .background(container)
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = {
                        if (hapticsOn) {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        }
                        onClick()
                    }
                )
                .then(
                    if (contentDescription != null) {
                        Modifier.semantics { this.contentDescription = contentDescription }
                    } else Modifier
                )
                .padding(PaddingValues(horizontal = 28.dp, vertical = 16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
private class MorphShape(
    private val morph: Morph,
    private val progress: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = morph.toPath(progress.coerceIn(0f, 1f), Path())
        val matrix = Matrix().apply {
            scale(size.width / 2f, size.height / 2f, 1f)
        }
        path.transform(matrix)
        path.translate(size.center - path.getBounds().center)
        return Outline.Generic(path)
    }
}

private fun Modifier.focusRing(visible: Boolean, shape: Shape, color: Color, width: Dp = 2.dp): Modifier =
    if (!visible) this else this.drawWithContent {
        drawContent()
        val outline = shape.createOutline(size, layoutDirection, this)
        val stroke = Stroke(width = width.toPx())
        when (outline) {
            is Outline.Generic -> drawPath(outline.path, color = color, style = stroke)
            is Outline.Rounded -> drawPath(
                Path().apply { addRoundRect(outline.roundRect) },
                color = color,
                style = stroke
            )
            is Outline.Rectangle -> drawRect(
                color = color,
                topLeft = outline.rect.topLeft,
                size = outline.rect.size,
                style = stroke
            )
        }
    }
