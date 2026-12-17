package com.kyant.backdrop.shadow

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import com.kyant.backdrop.internal.ShapeProvider
import com.kyant.backdrop.internal.blur
import com.kyant.backdrop.isRenderEffectSupported
import kotlin.math.ceil

internal class ShadowElement(
    val shapeProvider: ShapeProvider,
    val shadow: () -> Shadow?
) : ModifierNodeElement<ShadowNode>() {

    override fun create(): ShadowNode {
        return ShadowNode(shapeProvider, shadow)
    }

    override fun update(node: ShadowNode) {
        node.shapeProvider.shapeBlock = shapeProvider.shapeBlock
        node.shadow = shadow
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "shadow"
        properties["shapeProvider"] = shapeProvider
        properties["shadow"] = shadow
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ShadowElement) return false

        if (shapeProvider != other.shapeProvider) return false
        if (shadow != other.shadow) return false

        return true
    }

    override fun hashCode(): Int {
        var result = shapeProvider.hashCode()
        result = 31 * result + shadow.hashCode()
        return result
    }
}

internal class ShadowNode(
    var shapeProvider: ShapeProvider,
    var shadow: () -> Shadow?
) : DrawModifierNode, Modifier.Node() {

    override val shouldAutoInvalidate: Boolean = false

    private var shadowLayer: GraphicsLayer? = null
    private var blurLayer: GraphicsLayer? = null

    private val paint = Paint()

    private var recordedOutline: Outline? = null
    private var recordedSize: IntSize = IntSize.Zero
    private var recordedShadow: Shadow? = null
    private var recordedDensity = 0f
    private var prevBlurRadius = Float.NaN
    private var recordedBlurScale = 1f
    private var tlPath: Path? = null
    private var tlRx = Float.NaN
    private var tlRy = Float.NaN
    private var trPath: Path? = null
    private var trRx = Float.NaN
    private var trRy = Float.NaN
    private var brPath: Path? = null
    private var brRx = Float.NaN
    private var brRy = Float.NaN
    private var blPath: Path? = null
    private var blRx = Float.NaN
    private var blRy = Float.NaN

    override fun ContentDrawScope.draw() {
        val shadow = shadow() ?: return drawContent()

        val gpuBlurLayer = blurLayer
        if (gpuBlurLayer != null || shadowLayer != null) {
            val size = size
            val density: Density = this
            val layoutDirection = layoutDirection

            val radius = shadow.radius.toPx()
            val offsetX = shadow.offset.x.toPx()
            val offsetY = shadow.offset.y.toPx()
            val shadowSize = IntSize(
                ceil(size.width + radius * 4f + offsetX).toInt().coerceAtLeast(1),
                ceil(size.height + radius * 4f + offsetY).toInt().coerceAtLeast(1)
            )
            val outline = shapeProvider.shape.createOutline(size, layoutDirection, density)
            val useGpuBlur = isRenderEffectSupported() && gpuBlurLayer != null && radius > 0f

            // Re-recording rasterizes the blurred mask again, so a shadow whose outline didn't change keeps its layer.
            if (outline != recordedOutline || shadowSize != recordedSize || shadow != recordedShadow || density.density != recordedDensity) {
                recordedOutline = outline
                recordedSize = shadowSize
                recordedShadow = shadow
                recordedDensity = density.density
                if (useGpuBlur) {
                    val layer = gpuBlurLayer
                    paint.color = shadow.color
                    paint.blur(0f)
                    // Large soft drop shadows have only low spatial frequencies, so blurring a downsampled mask
                    // preserves identical softness while avoiding multi-megapixel GPU blur passes during sheet drags.
                    val blurScale = if (radius > 8f) (8f / radius).coerceAtLeast(0.25f) else 1f
                    recordedBlurScale = blurScale
                    val effRadius = radius * blurScale
                    val rawGpuW = ceil(shadowSize.width * blurScale).toInt().coerceAtLeast(1)
                    val rawGpuH = ceil(shadowSize.height * blurScale).toInt().coerceAtLeast(1)
                    // Bucket to 64px blocks so animated sheet resizes reuse cached Skia/hwui render targets instead of reallocating DMA buffers every frame.
                    val gpuSize = IntSize(
                        ((rawGpuW + 63) / 64) * 64,
                        ((rawGpuH + 63) / 64) * 64
                    )
                    if (prevBlurRadius != effRadius) {
                        layer.renderEffect = BlurEffect(effRadius, effRadius, TileMode.Decal)
                        prevBlurRadius = effRadius
                    }
                    layer.record(gpuSize) {
                        scale(blurScale, blurScale, pivot = Offset.Zero) {
                            translate(radius * 2f + offsetX, radius * 2f + offsetY) {
                                drawContext.canvas.drawOutline(outline, paint)
                            }
                        }
                    }
                } else {
                    val targetShadowLayer = shadowLayer ?: requireGraphicsContext().createGraphicsLayer().apply {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }.also { shadowLayer = it }
                    configurePaint(shadow)
                    targetShadowLayer.record(shadowSize) {
                        translate(radius * 2f + offsetX, radius * 2f + offsetY) {
                            val canvas = drawContext.canvas
                            canvas.drawOutline(outline, paint)
                            canvas.translate(-offsetX, -offsetY)
                            canvas.drawOutline(outline, ShadowMaskPaint)
                            canvas.translate(offsetX, offsetY)
                        }
                    }
                }
            }

            if (useGpuBlur) {
                val layer = gpuBlurLayer
                layer.alpha = shadow.alpha
                layer.blendMode = shadow.blendMode
                drawGpuShadowMasked(outline, radius, shadowSize, layer)
            } else {
                shadowLayer?.let { targetShadowLayer ->
                    targetShadowLayer.alpha = shadow.alpha
                    targetShadowLayer.blendMode = shadow.blendMode
                    translate(-radius * 2f, -radius * 2f) {
                        drawLayer(targetShadowLayer)
                    }
                }
            }
        }

        drawContent()
    }

    /**
     * Excludes the interior outline without an inverse full-screen ClipOp.Difference path, preventing Skia's CPU
     * ClipStack mask upload while cutting out exact rounded corners via small static origin-anchored spandrels.
     */
    private fun DrawScope.drawGpuShadowMasked(
        outline: Outline,
        radius: Float,
        shadowSize: IntSize,
        layer: GraphicsLayer
    ) {
        val canvas = drawContext.canvas
        val minX = -radius * 2f
        val minY = -radius * 2f
        val maxX = minX + shadowSize.width
        val maxY = minY + shadowSize.height
        val invScale = 1f / recordedBlurScale

        fun drawBand(left: Float, top: Float, right: Float, bottom: Float) {
            if (right <= left || bottom <= top) return
            // Skip strips completely outside the visible DrawScope surface margins if negative offset collapsed them.
            canvas.save()
            canvas.clipRect(left, top, right, bottom)
            translate(minX, minY) {
                scale(invScale, invScale, pivot = Offset.Zero) {
                    drawLayer(layer)
                }
            }
            canvas.restore()
        }

        fun drawSpandrel(path: Path, tx: Float, ty: Float) {
            canvas.save()
            canvas.translate(tx, ty)
            canvas.clipPath(path)
            canvas.translate(-tx, -ty)
            translate(minX, minY) {
                scale(invScale, invScale, pivot = Offset.Zero) {
                    drawLayer(layer)
                }
            }
            canvas.restore()
        }

        when (outline) {
            is Outline.Rectangle -> {
                val r = outline.rect
                drawBand(minX, minY, maxX, r.top)
                drawBand(minX, r.bottom, maxX, maxY)
                drawBand(minX, r.top, r.left, r.bottom)
                drawBand(r.right, r.top, maxX, r.bottom)
            }

            is Outline.Rounded -> {
                val rr = outline.roundRect
                drawBand(minX, minY, maxX, rr.top)
                drawBand(minX, rr.bottom, maxX, maxY)
                drawBand(minX, rr.top, rr.left, rr.bottom)
                drawBand(rr.right, rr.top, maxX, rr.bottom)

                val halfW = rr.width * 0.5f
                val halfH = rr.height * 0.5f
                val tlX = rr.topLeftCornerRadius.x.coerceAtMost(halfW)
                val tlY = rr.topLeftCornerRadius.y.coerceAtMost(halfH)
                if (tlX > 0f && tlY > 0f) {
                    val p = if (tlPath != null && tlRx == tlX && tlRy == tlY) tlPath!! else {
                        tlRx = tlX
                        tlRy = tlY
                        (tlPath ?: Path().also { tlPath = it }).apply {
                            rewind()
                            moveTo(0f, 0f)
                            lineTo(tlX, 0f)
                            arcTo(Rect(0f, 0f, tlX * 2f, tlY * 2f), -90f, -90f, false)
                            close()
                        }
                    }
                    drawSpandrel(p, rr.left, rr.top)
                }

                val trX = rr.topRightCornerRadius.x.coerceAtMost(halfW)
                val trY = rr.topRightCornerRadius.y.coerceAtMost(halfH)
                if (trX > 0f && trY > 0f) {
                    val p = if (trPath != null && trRx == trX && trRy == trY) trPath!! else {
                        trRx = trX
                        trRy = trY
                        (trPath ?: Path().also { trPath = it }).apply {
                            rewind()
                            moveTo(0f, 0f)
                            lineTo(trX, 0f)
                            lineTo(trX, trY)
                            arcTo(Rect(-trX, 0f, trX, trY * 2f), 0f, -90f, false)
                            close()
                        }
                    }
                    drawSpandrel(p, rr.right - trX, rr.top)
                }

                val brX = rr.bottomRightCornerRadius.x.coerceAtMost(halfW)
                val brY = rr.bottomRightCornerRadius.y.coerceAtMost(halfH)
                if (brX > 0f && brY > 0f) {
                    val p = if (brPath != null && brRx == brX && brRy == brY) brPath!! else {
                        brRx = brX
                        brRy = brY
                        (brPath ?: Path().also { brPath = it }).apply {
                            rewind()
                            moveTo(brX, 0f)
                            lineTo(brX, brY)
                            lineTo(0f, brY)
                            arcTo(Rect(-brX, -brY, brX, brY), 90f, -90f, false)
                            close()
                        }
                    }
                    drawSpandrel(p, rr.right - brX, rr.bottom - brY)
                }

                val blX = rr.bottomLeftCornerRadius.x.coerceAtMost(halfW)
                val blY = rr.bottomLeftCornerRadius.y.coerceAtMost(halfH)
                if (blX > 0f && blY > 0f) {
                    val p = if (blPath != null && blRx == blX && blRy == blY) blPath!! else {
                        blRx = blX
                        blRy = blY
                        (blPath ?: Path().also { blPath = it }).apply {
                            rewind()
                            moveTo(0f, 0f)
                            arcTo(Rect(0f, -blY, blX * 2f, blY), 180f, -90f, false)
                            lineTo(0f, blY)
                            close()
                        }
                    }
                    drawSpandrel(p, rr.left, rr.bottom - blY)
                }
            }

            is Outline.Generic -> {
                canvas.save()
                canvas.clipPath(outline.path, ClipOp.Difference)
                translate(minX, minY) {
                    scale(invScale, invScale, pivot = Offset.Zero) {
                        drawLayer(layer)
                    }
                }
                canvas.restore()
            }
        }
    }

    override fun onAttach() {
        val graphicsContext = requireGraphicsContext()
        if (isRenderEffectSupported()) {
            blurLayer =
                graphicsContext.createGraphicsLayer().apply {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        } else {
            shadowLayer =
                graphicsContext.createGraphicsLayer().apply {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        }
    }

    override fun onDetach() {
        val graphicsContext = requireGraphicsContext()
        shadowLayer?.let { layer ->
            graphicsContext.releaseGraphicsLayer(layer)
            shadowLayer = null
        }
        blurLayer?.let { layer ->
            graphicsContext.releaseGraphicsLayer(layer)
            blurLayer = null
        }
        recordedOutline = null
        recordedSize = IntSize.Zero
        recordedShadow = null
        recordedDensity = 0f
        prevBlurRadius = Float.NaN
        recordedBlurScale = 1f
        tlPath = null
        tlRx = Float.NaN
        tlRy = Float.NaN
        trPath = null
        trRx = Float.NaN
        trRy = Float.NaN
        brPath = null
        brRx = Float.NaN
        brRy = Float.NaN
        blPath = null
        blRx = Float.NaN
        blRy = Float.NaN
    }

    private fun DrawScope.configurePaint(shadow: Shadow) {
        paint.color = shadow.color
        paint.blur(shadow.radius.toPx())
    }
}

private val ShadowMaskPaint = Paint().apply {
    blendMode = BlendMode.Clear
}
