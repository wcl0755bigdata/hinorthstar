package com.example.hinorthstar.service

import android.hardware.GeomagneticField
import com.example.hinorthstar.data.LocationData
import kotlin.math.abs

/**
 * 磁偏角管理器
 * 使用Android内置的GeomagneticField模型计算当前位置的磁偏角
 * 将磁北方向修正为真北方向
 */
class MagneticDeclinationManager {

    private var currentDeclination: Float = 0f
    private var lastLocation: LocationData? = null

    /**
     * 更新当前位置的磁偏角
     * @param location 当前位置信息（纬度、经度）
     */
    fun updateDeclination(location: LocationData) {
        // 避免频繁重新计算，只在位置变化超过100米时更新
        if (lastLocation != null) {
            val distance = calculateDistance(
                lastLocation!!.latitude, lastLocation!!.longitude,
                location.latitude, location.longitude
            )
            if (distance < 100) return // 距离太近，不更新
        }

        try {
            val geomagneticField = GeomagneticField(
                location.latitude.toFloat(),
                location.longitude.toFloat(),
                0f, // 高度（海平面）
                System.currentTimeMillis()
            )
            currentDeclination = geomagneticField.declination
            lastLocation = location
        } catch (e: Exception) {
            e.printStackTrace()
            currentDeclination = 0f
        }
    }

    /**
     * 将磁北方向转换为真北方向
     * @param magneticAzimuth 磁北方向角度（0-360）
     * @return 真北方向角度（0-360）
     */
    fun getMagneticToTrueNorth(magneticAzimuth: Double): Double {
        val trueAzimuth = magneticAzimuth + currentDeclination
        return when {
            trueAzimuth >= 360 -> trueAzimuth - 360
            trueAzimuth < 0 -> trueAzimuth + 360
            else -> trueAzimuth
        }
    }

    /**
     * 获取当前位置的磁偏角
     * @return 磁偏角（度数，正值表示真北在磁北东侧）
     */
    fun getDeclination(): Float = currentDeclination

    /**
     * 计算两点之间的距离（简化公式，适合短距离）
     * @return 距离（米）
     */
    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val latDiff = abs(lat2 - lat1)
        val lonDiff = abs(lon2 - lon1)
        // 粗略估算：1度纬度约111km，1度经度约111km * cos(纬度)
        val metersPerDegree = 111000
        return kotlin.math.sqrt(
            (latDiff * metersPerDegree) * (latDiff * metersPerDegree) +
            (lonDiff * metersPerDegree * kotlin.math.cos(Math.toRadians(lat1))) *
            (lonDiff * metersPerDegree * kotlin.math.cos(Math.toRadians(lat1)))
        )
    }
}
