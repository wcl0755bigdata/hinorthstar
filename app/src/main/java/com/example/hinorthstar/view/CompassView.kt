package com.example.hinorthstar.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

/**
 * 精美的指南针视图
 * 显示指向真北的指针，带有指南针刻度和方向标记
 */
class CompassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var azimuth = 0f  // 设备方向（磁北）, 0-360度
    private var trueNorthAzimuth = 0f  // 真北方向, 0-360度
    
    // 目标方向（用于平滑过渡）
    private var targetTrueNorthAzimuth = 0f
    private val needleSmoothingFactor = 0.15f  // 指针平滑因子
    
    // 画笔
    private val paintCompass = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F5F5F5")
        style = Paint.Style.FILL
    }

    private val paintBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#333333")
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    private val paintDial = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#666666")
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }

    private val paintText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#333333")
        textAlign = Paint.Align.CENTER
        textSize = 32f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }

    private val paintTextSmall = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#666666")
        textAlign = Paint.Align.CENTER
        textSize = 14f
    }

    private val paintNeedle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E53935")  // 红色指针（北）
        style = Paint.Style.FILL
    }

    private val paintNeedleShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFE0E0")  // 浅红色阴影
        style = Paint.Style.FILL
    }

    private val paintSouthNeedle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4CAF50")  // 绿色指针（南）
        style = Paint.Style.FILL
    }

    private val paintCenter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#333333")
        style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        val centerX = width / 2f
        val centerY = height / 2f
        val radius = (width.coerceAtMost(height) / 2f) - 20

        // 绘制指南针背景圆
        canvas.drawCircle(centerX, centerY, radius, paintCompass)
        canvas.drawCircle(centerX, centerY, radius, paintBorder)

        // 绘制刻度和方向标记
        drawDialMarks(canvas, centerX, centerY, radius)

        // 绘制指针
        drawNeedle(canvas, centerX, centerY, radius)

        // 绘制中心圆
        canvas.drawCircle(centerX, centerY, 15f, paintCenter)
    }

    /**
     * 绘制指南针的刻度和方向标记
     */
    private fun drawDialMarks(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        for (i in 0 until 360 step 10) {
            val angle = Math.toRadians(i.toDouble())
            
            if (i % 90 == 0) {
                // 主方向标记（N、E、S、W）
                val outerRadius = radius - 10
                val innerRadius = radius - 35
                val startX = centerX + (outerRadius * sin(angle)).toFloat()
                val startY = centerY - (outerRadius * cos(angle)).toFloat()
                val endX = centerX + (innerRadius * sin(angle)).toFloat()
                val endY = centerY - (innerRadius * cos(angle)).toFloat()
                
                paintDial.strokeWidth = 3f
                canvas.drawLine(startX, startY, endX, endY, paintDial)
                
                // 绘制方向文字
                val textRadius = radius - 50
                val textX = centerX + (textRadius * sin(angle)).toFloat()
                val textY = centerY - (textRadius * cos(angle)).toFloat()
                
                val direction = when (i) {
                    0 -> "N"      // 北
                    90 -> "E"     // 东
                    180 -> "S"    // 南
                    270 -> "W"    // 西
                    else -> ""
                }
                
                if (direction.isNotEmpty()) {
                    if (direction == "N") {
                        paintText.color = Color.parseColor("#E53935")  // 北方红色
                        paintText.textSize = 36f
                    } else {
                        paintText.color = Color.parseColor("#333333")
                        paintText.textSize = 28f
                    }
                    canvas.drawText(direction, textX, textY + 12, paintText)
                }
            } else if (i % 30 == 0) {
                // 次要方向标记
                val outerRadius = radius - 10
                val innerRadius = radius - 25
                val startX = centerX + (outerRadius * sin(angle)).toFloat()
                val startY = centerY - (outerRadius * cos(angle)).toFloat()
                val endX = centerX + (innerRadius * sin(angle)).toFloat()
                val endY = centerY - (innerRadius * cos(angle)).toFloat()
                
                paintDial.strokeWidth = 2f
                canvas.drawLine(startX, startY, endX, endY, paintDial)
            } else {
                // 微小刻度
                val outerRadius = radius - 10
                val innerRadius = radius - 18
                val startX = centerX + (outerRadius * sin(angle)).toFloat()
                val startY = centerY - (outerRadius * cos(angle)).toFloat()
                val endX = centerX + (innerRadius * sin(angle)).toFloat()
                val endY = centerY - (innerRadius * cos(angle)).toFloat()
                
                paintDial.strokeWidth = 1f
                canvas.drawLine(startX, startY, endX, endY, paintDial)
            }
        }
    }

    /**
     * 绘制指向真北的指针
     */
    private fun drawNeedle(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        val needleLength = radius - 30
        val needleWidth = 12f
        
        // 将设备方向和真北结合：相对角度 = 真北方向 - 设备方向
        // 这样指针总是指向真北
        val rotation = trueNorthAzimuth  // 直接使用真北方向
        val radians = Math.toRadians(rotation.toDouble())
        
        // 北方指针（红色）
        val northTipX = centerX + (needleLength * sin(radians)).toFloat()
        val northTipY = centerY - (needleLength * cos(radians)).toFloat()
        
        // 南方指针（绿色）
        val southRadians = Math.toRadians(((rotation + 180) % 360).toDouble())
        val southTipX = centerX + ((needleLength - 20) * sin(southRadians)).toFloat()
        val southTipY = centerY - ((needleLength - 20) * cos(southRadians)).toFloat()
        
        // 绘制北方指针（红色）
        val northPath = Path().apply {
            moveTo(centerX, centerY - needleWidth / 2)  // 左边
            lineTo(northTipX, northTipY)                 // 尖端
            lineTo(centerX, centerY + needleWidth / 2)   // 右边
            close()
        }
        canvas.drawPath(northPath, paintNeedleShadow)  // 阴影
        canvas.drawPath(northPath, paintNeedle)         // 主针
        
        // 绘制南方指针（绿色）
        val southPath = Path().apply {
            moveTo(centerX - needleWidth / 3, centerY)
            lineTo(southTipX, southTipY)
            lineTo(centerX + needleWidth / 3, centerY)
            close()
        }
        canvas.drawPath(southPath, paintSouthNeedle)
    }

    /**
     * 更新指南针方向
     * @param newTrueNorthAzimuth 真北方位角（0-360度）
     * @param newAzimuth 设备当前方向（0-360度，用于旋转整个指南针）
     */
    fun setDirection(newTrueNorthAzimuth: Float, newAzimuth: Float = 0f) {
        targetTrueNorthAzimuth = newTrueNorthAzimuth
        this.azimuth = newAzimuth
        
        // 计算最短路径（考虑角度环绕）
        var diff = targetTrueNorthAzimuth - trueNorthAzimuth
        if (diff > 180) diff -= 360
        if (diff < -180) diff += 360
        
        // 平滑过渡
        trueNorthAzimuth = (trueNorthAzimuth + diff * needleSmoothingFactor) % 360
        
        invalidate()  // 触发重绘
    }

    /**
     * 只更新真北方向
     */
    fun setTrueNorthAzimuth(angle: Float) {
        targetTrueNorthAzimuth = angle % 360
        
        // 计算最短路径（考虑角度环绕）
        var diff = targetTrueNorthAzimuth - trueNorthAzimuth
        if (diff > 180) diff -= 360
        if (diff < -180) diff += 360
        
        // 平滑过渡
        trueNorthAzimuth = (trueNorthAzimuth + diff * needleSmoothingFactor) % 360
        
        invalidate()
    }
}
