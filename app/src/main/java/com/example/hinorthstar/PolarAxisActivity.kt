package com.example.hinorthstar

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.hinorthstar.databinding.ActivityPolarAxisBinding
import com.example.hinorthstar.service.AstronomyCalculator
import com.example.hinorthstar.service.LocationManager
import com.example.hinorthstar.service.SensorManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sqrt
import kotlin.math.atan2

/**
 * 对极轴活动
 */
class PolarAxisActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPolarAxisBinding
    private lateinit var locationManager: LocationManager
    private lateinit var astronomyCalculator: AstronomyCalculator
    private lateinit var sensorManager: SensorManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityPolarAxisBinding.inflate(layoutInflater)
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
        var azimuthDiff = correctedAzimuth - polaris.polarisAzimuth
        while (azimuthDiff > 180) azimuthDiff -= 360
        while (azimuthDiff < -180) azimuthDiff += 360
        
        val altitudeCorrection = CalibrationActivity.getAltitudeCorrection(this)
        val deviceAltitude = -attitude.pitch - altitudeCorrection
        var altitudeDiff = deviceAltitude - polaris.polarisAltitude

        // 计算总距离（角度）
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
        
        // 添加调试信息 - 显示4个轴方向的计算结果
        val rotationMatrix = sensorManager.getRotationMatrix()
        
        // 测试Y轴 [3,4,5]
        val yAxisEast = rotationMatrix[3].toDouble()
        val yAxisNorth = rotationMatrix[4].toDouble()
        
        // 测试X轴 [0,1,2]
        val xAxisEast = rotationMatrix[0].toDouble()
        val xAxisNorth = rotationMatrix[1].toDouble()
        
        // 测试Z轴 [6,7,8]
        val zAxisEast = rotationMatrix[6].toDouble()
        val zAxisNorth = rotationMatrix[7].toDouble()
        
        // 测试反向Y轴
        val negYAxisEast = -rotationMatrix[3].toDouble()
        val negYAxisNorth = -rotationMatrix[4].toDouble()
        
        val yAxisAzimuth = Math.toDegrees(atan2(yAxisEast, yAxisNorth))
        val xAxisAzimuth = Math.toDegrees(atan2(xAxisEast, xAxisNorth))
        val zAxisAzimuth = Math.toDegrees(atan2(zAxisEast, zAxisNorth))
        val negYAxisAzimuth = Math.toDegrees(atan2(negYAxisEast, negYAxisNorth))
        
        // 计算与北极星的差异
        val yAxisAzimuthDiff = normalizeAngle180(
            (yAxisAzimuth - magneticCorrection) - polaris.polarisAzimuth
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
    }
    
    /**
     * 归一化角度到-180到180范围，避免±180°跳变
     */
    private fun normalizeAngle180(angle: Double): Double {
        var result = angle % 360.0
        if (result > 180.0) result -= 360.0
        if (result <= -180.0) result += 360.0
        return result
    }
}
