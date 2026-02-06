package com.example.hinorthstar

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.hinorthstar.databinding.ActivityMagneticCalibrationBinding
import com.example.hinorthstar.service.AstronomyCalculator
import com.example.hinorthstar.service.LocationManager
import com.example.hinorthstar.service.SensorManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 磁偏角校准活动
 * 用于校准设备磁罗盘的方位角偏差
 */
class MagneticCalibrationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMagneticCalibrationBinding
    private lateinit var locationManager: LocationManager
    private lateinit var astronomyCalculator: AstronomyCalculator
    private lateinit var sensorManager: SensorManager
    private lateinit var preferences: SharedPreferences

    private var isCalibrating = false
    private val calibrationSamples = mutableListOf<Double>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMagneticCalibrationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化服务
        locationManager = LocationManager(this)
        astronomyCalculator = AstronomyCalculator()
        sensorManager = SensorManager(this)
        preferences = getSharedPreferences("calibration", MODE_PRIVATE)

        // 设置按钮监听
        binding.btnStart.setOnClickListener { startCalibration() }
        binding.btnRecord.setOnClickListener { recordSample() }
        binding.btnFinish.setOnClickListener { finishCalibration() }
        binding.btnReset.setOnClickListener { resetCalibration() }
        binding.btnBack.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
            finish()
        }

        // 显示当前校准值
        val currentCorrection = getMagneticCorrection(this)
        binding.tvCurrentCorrection.text = "当前磁偏角补正: %.1f°".format(currentCorrection)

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
                if (isCalibrating) {
                    updateCalibrationView()
                }
                delay(100)
            }
        }
    }

    /**
     * 更新校准信息
     */
    private fun updateCalibrationView() {
        val location = locationManager.getCurrentLocation()
        val attitude = sensorManager.getCurrentAttitude()
        val currentTime = System.currentTimeMillis()

        // 计算北极星位置
        val polaris = astronomyCalculator.calculatePolarisPosition(
            location.latitude,
            location.longitude,
            currentTime
        )

        val deviceAzimuth = attitude.azimuth
        val polarisAzimuth = polaris.polarisAzimuth

        binding.tvDeviceAzimuth.text = "设备方位角: %.1f°".format(deviceAzimuth)
        binding.tvPolarisAzimuth.text = "北极星方位角: %.1f°".format(polarisAzimuth)

        // 计算当前采样差异
        val sampleCount = calibrationSamples.size
        if (sampleCount > 0) {
            val avgDiff = calibrationSamples.average()
            binding.tvSampleCount.text = "已采样: %d次 | 平均磁偏: %.1f°".format(sampleCount, avgDiff)
        } else {
            binding.tvSampleCount.text = "已采样: 0次"
        }
    }

    /**
     * 开始校准
     */
    private fun startCalibration() {
        isCalibrating = true
        calibrationSamples.clear()

        binding.tvStatus.text = """
            校准模式已开启

            请使用Star Walk 2对准北极星
            确保设备水平且稳定
            然后点击"记录"按钮
        """.trimIndent()
        binding.btnRecord.isEnabled = true
        binding.btnFinish.isEnabled = false
        binding.btnStart.isEnabled = false
    }

    /**
     * 记录当前样本
     */
    private fun recordSample() {
        val location = locationManager.getCurrentLocation()
        val attitude = sensorManager.getCurrentAttitude()
        val currentTime = System.currentTimeMillis()

        val polaris = astronomyCalculator.calculatePolarisPosition(
            location.latitude,
            location.longitude,
            currentTime
        )

        val deviceAzimuth = attitude.azimuth
        val polarisAzimuth = polaris.polarisAzimuth

        // 计算磁偏差值（设备方位 - 北极星方位）
        var diff = deviceAzimuth - polarisAzimuth
        while (diff > 180) diff -= 360
        while (diff < -180) diff += 360

        calibrationSamples.add(diff)

        binding.tvStatus.text = """
            已记录第 ${calibrationSamples.size} 个样本
            
            继续对准北极星或点击"完成校准"
        """.trimIndent()

        if (calibrationSamples.size >= 3) {
            binding.btnFinish.isEnabled = true
        }
    }

    /**
     * 完成校准
     */
    private fun finishCalibration() {
        if (calibrationSamples.isEmpty()) {
            binding.tvStatus.text = "未记录任何样本！"
            return
        }

        isCalibrating = false

        // 计算平均值
        val avgCorrection = calibrationSamples.average()
        saveAltitudeCorrection(this, avgCorrection)

        binding.tvStatus.text = """
            校准完成！
            
            磁偏角补正值: %.1f°
            采样次数: %d
            
            返回主界面应用修正
        """.trimIndent().format(avgCorrection, calibrationSamples.size)

        binding.btnRecord.isEnabled = false
        binding.btnFinish.isEnabled = false
        binding.btnStart.isEnabled = true

        binding.tvCurrentCorrection.text = "当前磁偏角补正: %.1f°".format(avgCorrection)
    }

    /**
     * 重置校准
     */
    private fun resetCalibration() {
        isCalibrating = false
        calibrationSamples.clear()

        binding.tvStatus.text = "已重置所有数据"
        binding.tvSampleCount.text = "已采样: 0次"
        binding.btnRecord.isEnabled = false
        binding.btnFinish.isEnabled = false
        binding.btnStart.isEnabled = true
    }

    companion object {
        private const val PREF_MAGNETIC_CORRECTION = "magnetic_correction"
        private const val DEFAULT_CORRECTION = 0.0

        fun getMagneticCorrection(context: android.content.Context): Double {
            val prefs = context.getSharedPreferences("calibration", MODE_PRIVATE)
            return prefs.getFloat(PREF_MAGNETIC_CORRECTION, DEFAULT_CORRECTION.toFloat()).toDouble()
        }

        fun saveMagneticCorrection(context: android.content.Context, correction: Double) {
            val prefs = context.getSharedPreferences("calibration", MODE_PRIVATE)
            prefs.edit().putFloat(PREF_MAGNETIC_CORRECTION, correction.toFloat()).apply()
        }

        fun saveAltitudeCorrection(context: android.content.Context, correction: Double) {
            val prefs = context.getSharedPreferences("calibration", MODE_PRIVATE)
            prefs.edit().putFloat(PREF_MAGNETIC_CORRECTION, correction.toFloat()).apply()
        }
    }
}
