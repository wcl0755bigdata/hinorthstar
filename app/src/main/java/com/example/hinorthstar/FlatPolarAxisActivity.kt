package com.example.hinorthstar

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.hinorthstar.databinding.ActivityFlatPolarAxisBinding
import com.example.hinorthstar.service.AstronomyCalculator
import com.example.hinorthstar.service.LocationManager
import com.example.hinorthstar.service.SensorManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

/**
 * 躺对活动
 */
class FlatPolarAxisActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFlatPolarAxisBinding
    private lateinit var locationManager: LocationManager
    private lateinit var astronomyCalculator: AstronomyCalculator
    private lateinit var sensorManager: SensorManager
    private val timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    
    // 方位角锁定机制
    private var isAzimuthLocked = false
    private var lockCandidateFrames = 0

    private fun normalizeAngle180(angle: Double): Double {
        val rad = Math.toRadians(angle)
        return Math.toDegrees(atan2(sin(rad), cos(rad)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityFlatPolarAxisBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化服务
        locationManager = LocationManager(this)
        astronomyCalculator = AstronomyCalculator()
        sensorManager = SensorManager(this)

        // 设置返回按钮 - 返回到主界面
        binding.btnBack.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
            finish()
        }

        // 启动数据更新
        startDataUpdate()
    }

    override fun onStart() {
        super.onStart()
        locationManager.startLocationUpdates()
    }

    override fun onStop() {
        super.onStop()
        locationManager.stopLocationUpdates()
        sensorManager.stop()
    }

    /**
     * 启动实时数据更新循环
     */
    private fun startDataUpdate() {
        lifecycleScope.launch {
            while (true) {
                updatePolarAxisView()
                delay(33)  // 33ms更新一次（约30fps），更流畅的动画
            }
        }
    }

    /**
     * 更新对极轴视图
     */
    private fun updatePolarAxisView() {
        // 获取当前数据
        val location = locationManager.getCurrentLocation()
        val attitude = sensorManager.getCurrentAttitude()
        val currentTime = System.currentTimeMillis()

        // 计算北极星位置
        val polaris = astronomyCalculator.calculatePolarisPosition(
            location.latitude,
            location.longitude,
            currentTime
        )

        // 计算差异（设备指向 - 北极星位置）
        val magneticCorrection = MagneticCalibrationActivity.getMagneticCorrection(this)
        val correctedAzimuth = attitude.azimuth - magneticCorrection
        val rawAzimuthDiff = correctedAzimuth - polaris.polarisAzimuth
        var azimuthDiff = rawAzimuthDiff
        while (azimuthDiff > 180) azimuthDiff -= 360
        while (azimuthDiff < -180) azimuthDiff += 360
        
        val altitudeCorrection = CalibrationActivity.getAltitudeCorrection(this)
        val deviceAltitude = -attitude.pitch - altitudeCorrection
        val rawAltitudeDiff = deviceAltitude - polaris.polarisAltitude + 44.1
        var altitudeDiff = rawAltitudeDiff

        // 自动锁定/解锁逻辑（只根据方位角差异判断，不考虑高度角）
        val azimuthDiffAbs = kotlin.math.abs(azimuthDiff)
        val altitudeDiffAbs = kotlin.math.abs(altitudeDiff)
        val lockThreshold = 5.0
        val unlockAltitudeThreshold = 1.0  // 高度角差异<1°时解锁
        val lockRequiredFrames = 10   // 连续约0.33s满足条件才锁定

        if (isAzimuthLocked) {
            // 如果高度角差异接近0，解除锁定（已对准北极星）
            if (altitudeDiffAbs < unlockAltitudeThreshold) {
                isAzimuthLocked = false
                lockCandidateFrames = 0
                
                // 当高度角接近0时，计算手机Y轴在水平面的投影方向
                val rotationMatrix = sensorManager.getRotationMatrix()
                
                // 尝试多种轴的组合，找出真正指向北极星的方向
                // 测试Y轴 [3,4,5]
                val yAxisEast = rotationMatrix[3].toDouble()
                val yAxisNorth = rotationMatrix[4].toDouble()
                
                // 测试X轴 [0,1,2]
                val xAxisEast = rotationMatrix[0].toDouble()
                val xAxisNorth = rotationMatrix[1].toDouble()
                
                // 测试Z轴 [6,7,8]
                val zAxisEast = rotationMatrix[6].toDouble()
                val zAxisNorth = rotationMatrix[7].toDouble()
                
                // 测试反向Y轴（调试结果显示这个最接近0）
                val negYAxisEast = -rotationMatrix[3].toDouble()
                val negYAxisNorth = -rotationMatrix[4].toDouble()
                
                val yAxisAzimuth = Math.toDegrees(atan2(yAxisEast, yAxisNorth))
                val xAxisAzimuth = Math.toDegrees(atan2(xAxisEast, xAxisNorth))
                val zAxisAzimuth = Math.toDegrees(atan2(zAxisEast, zAxisNorth))
                val negYAxisAzimuth = Math.toDegrees(atan2(negYAxisEast, negYAxisNorth))
                
                // 调试输出
                android.util.Log.d("PolarAxis", "Y轴方位: $yAxisAzimuth, X轴方位: $xAxisAzimuth, Z轴方位: $zAxisAzimuth, 反向Y轴: $negYAxisAzimuth")
                android.util.Log.d("PolarAxis", "北极星方位: ${polaris.polarisAzimuth}, 磁偏角: $magneticCorrection")
                
        // 使用反向Y轴作为基准（调试显示最接近0）
                val yAxisAzimuthDiff = normalizeAngle180(
                    (negYAxisAzimuth - magneticCorrection) - polaris.polarisAzimuth
                )
                
                val xAxisAzimuthDiff = normalizeAngle180(
                    (xAxisAzimuth - magneticCorrection) - polaris.polarisAzimuth
                )
                
                val negYAxisAzimuthDiff = normalizeAngle180(
                    (negYAxisAzimuth - magneticCorrection) - polaris.polarisAzimuth
                )
                
                // 更新UI显示4个轴方向的差异
                binding.tvDebugYAxis.text = String.format("Y轴:%.1f°", yAxisAzimuthDiff)
                binding.tvDebugXAxis.text = String.format("X轴:%.1f°", xAxisAzimuthDiff)
                binding.tvDebugZAxis.text = String.format("Z轴:%.1f°", zAxisAzimuth)
                binding.tvDebugNegYAxis.text = String.format("反向Y:%.1f°", negYAxisAzimuthDiff)
                
                android.util.Log.d("PolarAxis", "Y轴差异: $yAxisAzimuthDiff, X轴差异: $xAxisAzimuthDiff, 反向Y轴差异: $negYAxisAzimuthDiff")

                // 只控制X轴方向（方位角差异），Y轴保持0（已对准高度）
                // 使用反向Y轴差异作为方位角差异
                azimuthDiff = negYAxisAzimuthDiff
                altitudeDiff = 0.0
            } else {
                // 保持锁定，强制方位角差异为0（严格对齐Y轴）
                azimuthDiff = 0.0
            }
        } else {
            if (azimuthDiffAbs < lockThreshold) {
                lockCandidateFrames += 1
            } else {
                lockCandidateFrames = 0
            }

            if (lockCandidateFrames >= lockRequiredFrames) {
                isAzimuthLocked = true
                azimuthDiff = 0.0
                lockCandidateFrames = 0
            }
        }

        // 计算最终总距离（角度）
        val totalDistance = sqrt(azimuthDiff * azimuthDiff + altitudeDiff * altitudeDiff)

        // 更新UI - 显示四舍五入的差异值
        binding.tvAzimuthDiff.text = String.format("%.1f°", azimuthDiff)
        binding.tvAltitudeDiff.text = String.format("%.1f°", altitudeDiff)

        binding.polarAxisView.updateCrosshairPosition(azimuthDiff, altitudeDiff, 30.0)

        // 根据距离改变信息栏背景色
        val distanceColor = when {
            totalDistance < 5 -> "极佳"    // 非常接近
            totalDistance < 10 -> "很好"  // 接近
            totalDistance < 20 -> "良好"  // 较好
            totalDistance < 45 -> "一般"  // 一般
            else -> "远离"                // 远离
        }

        binding.tvDistance.text = String.format("%.1f° - %s", totalDistance, distanceColor)

        // 调试数据
        binding.tvDebugLocation.text = String.format(
            "位置: %.5f, %.5f",
            location.latitude,
            location.longitude
        )
        binding.tvDebugAttitude.text = String.format(
            "姿态: 方位=%.1f°, 俯仰=%.1f°",
            attitude.azimuth,
            attitude.pitch
        )
        binding.tvDebugRoll.text = String.format(
            "翻滚: %.1f°",
            attitude.roll
        )
        binding.tvDebugPolaris.text = String.format(
            "北极星: 方位=%.1f°, 高度=%.1f°",
            polaris.polarisAzimuth,
            polaris.polarisAltitude
        )
        val readableTime = Instant.ofEpochMilli(currentTime)
            .atZone(ZoneId.systemDefault())
            .format(timeFormatter)
        binding.tvDebugTimestamp.text = String.format(
            "时间: %s",
            readableTime
        )
        binding.tvDebugCorrections.text = String.format(
            "校准: 磁偏=%.1f°, 高度=%.1f°",
            magneticCorrection,
            altitudeCorrection
        )
        binding.tvDebugDeviceAltitude.text = String.format(
            "设备高度角: %.1f°",
            deviceAltitude
        )
        binding.tvDebugRawDiff.text = String.format(
            "原始差值: 方位=%.1f°, 高度=%.1f° | 锁定:%s",
            rawAzimuthDiff,
            rawAltitudeDiff,
            if (isAzimuthLocked) "是" else "否"
        )
    }
}
