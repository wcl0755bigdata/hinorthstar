package com.example.hinorthstar.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

/**
 * 对极轴视图 - 显示北极星位置和设备瞄准十字
 * 
 * 中心圆点代表北极星位置（固定）
 * 移动的十字准星代表设备当前指向位置
 * 十字准星移到中心圆点时表示设备正对北极星
 */
class PolarAxisView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // 北极星相对于中心的位置（单位：像素）- 固定在中心
    private var polarisOffsetX = 0f
    private var polarisOffsetY = 0f

    // 设备瞄准十字相对于中心的位置（单位：像素）- 会移动
    private var crosshairOffsetX = 0f
    private var crosshairOffsetY = 0f
    
    // 目标位置（用于平滑过渡）
    private var targetCrosshairX = 0f
    private var targetCrosshairY = 0f
    private val smoothingFactor = 0.25f  // 平滑因子（0-1），值越大过渡越快

    // 绘制工具
    private val polarisPointPaint = Paint().apply {
        color = Color.parseColor("#FF4081")  // 亮粉色 - 北极星
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val polarisCirclePaint = Paint().apply {
        color = Color.parseColor("#FF4081")
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
    }

    private val crosshairPaint = Paint().apply {
        color = Color.parseColor("#00BCD4")  // 青色 - 瞄准十字
        style = Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
        strokeCap = Paint.Cap.ROUND
    }

    private val gridPaint = Paint().apply {
        color = Color.parseColor("#CCCCCC")
        style = Paint.Style.STROKE
        strokeWidth = 1f
        isAntiAlias = true
    }

    private val centerCrossPaint = Paint().apply {
        color = Color.parseColor("#999999")
        style = Paint.Style.STROKE
        strokeWidth = 2f
        isAntiAlias = true
    }

    private val radiusPaint = Paint().apply {
        color = Color.parseColor("#FFEB3B")  // 黄色 - 半径圆圈
        style = Paint.Style.STROKE
        strokeWidth = 2f
        isAntiAlias = true
    }

    // 圆形背景
    private val backgroundPaint = Paint().apply {
        color = Color.parseColor("#F5F5F5")
        style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // 确保使用整个View的中心点
        val centerX = width / 2f
        val centerY = height / 2f
        
        // 使用较小的尺寸计算半径，确保圆形不会被裁剪
        val minDimension = minOf(width, height)
        val radius = minDimension / 2.5f

        // 绘制背景圆形 - 以真实中心为中心
        canvas.drawCircle(centerX, centerY, radius, backgroundPaint)

        // 绘制外边框
        canvas.drawCircle(centerX, centerY, radius, polarisCirclePaint)

        // 绘制网格 - 十字线（正中心）
        val gridSize = radius / 2
        canvas.drawLine(
            centerX - gridSize, centerY,
            centerX + gridSize, centerY,
            gridPaint
        )
        canvas.drawLine(
            centerX, centerY - gridSize,
            centerX, centerY + gridSize,
            gridPaint
        )

        // 绘制网格 - 45度线
        val diagonalSize = gridSize * 0.7f
        val angle45 = Math.PI / 4
        canvas.drawLine(
            centerX - (diagonalSize * cos(angle45)).toFloat(),
            centerY - (diagonalSize * sin(angle45)).toFloat(),
            centerX + (diagonalSize * cos(angle45)).toFloat(),
            centerY + (diagonalSize * sin(angle45)).toFloat(),
            gridPaint
        )
        canvas.drawLine(
            centerX - (diagonalSize * cos(angle45)).toFloat(),
            centerY + (diagonalSize * sin(angle45)).toFloat(),
            centerX + (diagonalSize * cos(angle45)).toFloat(),
            centerY - (diagonalSize * sin(angle45)).toFloat(),
            gridPaint
        )

        // 绘制同心圆（半径参考）
        canvas.drawCircle(centerX, centerY, radius * 0.5f, radiusPaint)
        canvas.drawCircle(centerX, centerY, radius * 0.75f, radiusPaint)

        // 绘制中心十字（固定位置，作为参考）- 确保在正中心
        val centerCrossSize = 20f
        canvas.drawLine(
            centerX - centerCrossSize, centerY,
            centerX + centerCrossSize, centerY,
            centerCrossPaint
        )
        canvas.drawLine(
            centerX, centerY - centerCrossSize,
            centerX, centerY + centerCrossSize,
            centerCrossPaint
        )

        // 绘制北极星圆点（固定在屏幕正中心）
        // 使用更明显的视觉效果确保用户能清楚看到中心位置
        canvas.drawCircle(centerX, centerY, 15f, polarisPointPaint)  // 填充圆
        canvas.drawCircle(centerX, centerY, 15f, polarisCirclePaint) // 外圈
        canvas.drawCircle(centerX, centerY, 8f, Paint().apply {     // 内圈高亮
            color = Color.WHITE
            style = Paint.Style.FILL
            isAntiAlias = true
        })

        // 绘制设备瞄准十字（会移动）
        val crosshairX = centerX + crosshairOffsetX
        val crosshairY = centerY + crosshairOffsetY
        val crosshairSize = 25f

        // 主十字
        canvas.drawLine(
            crosshairX - crosshairSize, crosshairY,
            crosshairX + crosshairSize, crosshairY,
            crosshairPaint
        )
        canvas.drawLine(
            crosshairX, crosshairY - crosshairSize,
            crosshairX, crosshairY + crosshairSize,
            crosshairPaint
        )

        // 角落标记
        val cornerSize = 15f
        val corners = listOf(
            Pair(-cornerSize, -cornerSize),
            Pair(cornerSize, -cornerSize),
            Pair(-cornerSize, cornerSize),
            Pair(cornerSize, cornerSize)
        )

        for ((dx, dy) in corners) {
            val offsetDist = 8f
            if (dx < 0 && dy < 0) {
                canvas.drawLine(
                    crosshairX + dx, crosshairY + dy - offsetDist,
                    crosshairX + dx, crosshairY + dy,
                    crosshairPaint
                )
                canvas.drawLine(
                    crosshairX + dx - offsetDist, crosshairY + dy,
                    crosshairX + dx, crosshairY + dy,
                    crosshairPaint
                )
            } else if (dx > 0 && dy < 0) {
                canvas.drawLine(
                    crosshairX + dx, crosshairY + dy - offsetDist,
                    crosshairX + dx, crosshairY + dy,
                    crosshairPaint
                )
                canvas.drawLine(
                    crosshairX + dx + offsetDist, crosshairY + dy,
                    crosshairX + dx, crosshairY + dy,
                    crosshairPaint
                )
            } else if (dx < 0 && dy > 0) {
                canvas.drawLine(
                    crosshairX + dx, crosshairY + dy + offsetDist,
                    crosshairX + dx, crosshairY + dy,
                    crosshairPaint
                )
                canvas.drawLine(
                    crosshairX + dx - offsetDist, crosshairY + dy,
                    crosshairX + dx, crosshairY + dy,
                    crosshairPaint
                )
            } else {
                canvas.drawLine(
                    crosshairX + dx, crosshairY + dy + offsetDist,
                    crosshairX + dx, crosshairY + dy,
                    crosshairPaint
                )
                canvas.drawLine(
                    crosshairX + dx + offsetDist, crosshairY + dy,
                    crosshairX + dx, crosshairY + dy,
                    crosshairPaint
                )
            }
        }

        // 绘制距离线（连接十字和圆点的线）
        if (crosshairOffsetX != 0f || crosshairOffsetY != 0f) {
            canvas.drawLine(
                centerX, centerY,
                crosshairX, crosshairY,
                Paint().apply {
                    color = Color.parseColor("#FFB74D")
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    isAntiAlias = true
                    pathEffect = android.graphics.DashPathEffect(
                        floatArrayOf(10f, 10f), 0f
                    )
                }
            )
        }
    }

    /**
     * 更新十字准星位置
     * 
     * @param azimuthDiff 方位角差异 (度数)  设备方位 - 北极星方位。正值表示设备指向东边（右边），负值表示指向西边（左边）
     * @param altitudeDiff 高度角差异 (度数)  设备仰角 - 北极星仰角。正值表示设备指向上方，负值表示指向下方
     * @param maxAngle 最大显示角度（默认30度，用于缩放显示）
     */
    fun updateCrosshairPosition(
        azimuthDiff: Double,
        altitudeDiff: Double,
        maxAngle: Double = 30.0
    ) {
        val radius = minOf(width, height) / 2.5f
        
        // 根据角度差异计算十字准星相对于中心的目标偏移量
        // 使用clamp限制确保十字准星始终在合理范围内
        // 方位角差异 -> 水平偏移（X轴）正值向右
        val horizontalRatio = (azimuthDiff.coerceIn(-maxAngle, maxAngle) / maxAngle).toFloat()
        // 高度角差异 -> 竖直偏移（Y轴）正值向上（屏幕坐标系Y轴向下，所以取反）
        val verticalRatio = (altitudeDiff.coerceIn(-maxAngle, maxAngle) / maxAngle).toFloat()
        
        // 计算目标位置
        targetCrosshairX = horizontalRatio * radius * 0.9f
        targetCrosshairY = -verticalRatio * radius * 0.9f  // 取反，适应屏幕坐标系
        
        // 使用线性插值实现平滑过渡
        crosshairOffsetX += (targetCrosshairX - crosshairOffsetX) * smoothingFactor
        crosshairOffsetY += (targetCrosshairY - crosshairOffsetY) * smoothingFactor
        
        invalidate()
    }

    /**
     * 重置位置
     */
    fun reset() {
        crosshairOffsetX = 0f
        crosshairOffsetY = 0f
        invalidate()
    }
}
