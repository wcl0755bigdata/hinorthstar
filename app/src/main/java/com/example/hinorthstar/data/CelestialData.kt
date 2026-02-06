package com.example.hinorthstar.data

/**
 * 天体数据 - 北极星位置
 * @param azimuth 方位角（0-360度，0表示北方）
 * @param altitude 高度角（-90到90度，正值表示在地平线上方）
 * @param timestamp 计算时间
 */
data class CelestialData(
    val azimuth: Double = 0.0,
    val altitude: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis(),
    val isValid: Boolean = false
)
