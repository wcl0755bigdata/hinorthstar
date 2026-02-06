package com.example.hinorthstar.data

data class AstronomyData(
    val polarisAzimuth: Double = 0.0,      // 北极星方位角 (0-360 degrees)
    val polarisAltitude: Double = 0.0,     // 北极星高度角 (degrees, -90 to 90)
    val timestamp: Long = System.currentTimeMillis()
)

data class LocationData(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracy: Float = 0f,
    val timestamp: Long = System.currentTimeMillis()
)

data class DeviceAttitude(
    val azimuth: Double = 0.0,             // 设备方位角 (0-360 degrees, 磁北)
    val pitch: Double = 0.0,               // 设备俯仰角 (高度角, -90 to 90)
    val roll: Double = 0.0,                // 设备翻滚角
    val trueNorthAzimuth: Double = 0.0,    // 真北方位角 (0-360 degrees)
    val magneticDeclination: Float = 0f,   // 磁偏角 (度数)
    val timestamp: Long = System.currentTimeMillis()
)

data class DifferenceData(
    val azimuthDifference: Double = 0.0,   // 方位角差异
    val altitudeDifference: Double = 0.0,  // 高度角差异
    val timestamp: Long = System.currentTimeMillis()
)
