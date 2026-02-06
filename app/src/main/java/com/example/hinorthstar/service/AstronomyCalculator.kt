package com.example.hinorthstar.service

import android.location.Location
import com.example.hinorthstar.data.AstronomyData
import kotlin.math.*

class AstronomyCalculator {
    
    /**
     * 计算北极星在给定时间和位置的方位角和高度角
     * 考虑北极星距离北天极约0.7°的实际情况
     */
    fun calculatePolarisPosition(latitude: Double, longitude: Double, timestamp: Long = System.currentTimeMillis()): AstronomyData {
        // 北极星（Polaris A）的坐标（J2000.0历元）
        // 赤经：02h 31m 49.0s ≈ 37.954°
        // 赤纬：+89° 15' 51" ≈ 89.2642°
        val polarisRA = 37.954  // 赤经（度）
        val polarisDec = 89.2642  // 赤纬（度）
        
        try {
            // 计算当地恒星时
            val lst = calculateLocalSiderealTime(longitude, timestamp)
            
            // 计算时角（Hour Angle）
            val ha = lst - polarisRA  // 度数
            
            // 转换为弧度进行三角计算
            val latRad = Math.toRadians(latitude)
            val decRad = Math.toRadians(polarisDec)
            val haRad = Math.toRadians(ha)
            
            // 计算高度角（Altitude）
            val sinAlt = sin(decRad) * sin(latRad) + 
                         cos(decRad) * cos(latRad) * cos(haRad)
            val altitude = Math.toDegrees(asin(sinAlt.coerceIn(-1.0, 1.0)))
            
            // 计算方位角（Azimuth）
            // 标准天文方位角：0°=N, 90°=E, 180°=S, 270°=W
            val sinHa = sin(haRad)
            val cosHa = cos(haRad)
            val sinLat = sin(latRad)
            val cosLat = cos(latRad)
            val tanDec = tan(decRad)
            
            val y = -sinHa
            val x = cosHa * sinLat - tanDec * cosLat
            val azimuthRad = atan2(y, x)
            var azimuth = Math.toDegrees(azimuthRad)
            // 转换为标准方位角范围 0-360
            azimuth = (azimuth + 360) % 360
            
            return AstronomyData(
                polarisAzimuth = azimuth,
                polarisAltitude = altitude,
                timestamp = timestamp
            )
        } catch (e: Exception) {
            e.printStackTrace()
            // 如果计算失败，返回简化值
            return AstronomyData(
                polarisAzimuth = 0.0,
                polarisAltitude = latitude,
                timestamp = timestamp
            )
        }
    }
    
    /**
     * 计算当地恒星时（Local Sidereal Time）
     */
    private fun calculateLocalSiderealTime(longitude: Double, timestamp: Long): Double {
        val calendar = java.util.Calendar.getInstance().apply {
            timeInMillis = timestamp
        }
        
        val year = calendar.get(java.util.Calendar.YEAR)
        val month = calendar.get(java.util.Calendar.MONTH) + 1
        val day = calendar.get(java.util.Calendar.DAY_OF_MONTH)
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        val minute = calendar.get(java.util.Calendar.MINUTE)
        val second = calendar.get(java.util.Calendar.SECOND)
        
        // 计算儒略日
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        val jdn = day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        
        // 计算时间部分（UTC）
        val ut = (hour + minute / 60.0 + second / 3600.0) / 24.0
        val jd = jdn.toDouble() + ut
        
        // 计算格林威治恒星时（Greenwich Sidereal Time）
        val t = (jd - 2451545.0) / 36525.0
        var gst = 67310.54841 +
                  (876600.0 * 3600.0 + 8640184.812866) * t +
                  0.093104 * t * t -
                  6.2e-6 * t * t * t
        
        // 转换为小时（0-24）
        gst = (gst / 3600.0) % 24.0
        if (gst < 0) gst += 24.0
        
        // 转换为度数（1小时 = 15°）并加上经度
        var lst = (gst * 15.0 + longitude) % 360.0
        if (lst < 0) lst += 360.0
        
        return lst
    }
}
