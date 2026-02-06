package com.example.hinorthstar

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.hinorthstar.databinding.ActivityCalibrationBinding
import com.example.hinorthstar.service.AstronomyCalculator
import com.example.hinorthstar.service.LocationManager
import com.example.hinorthstar.service.SensorManager

/**
 * 校准活动 - 允许用户标定设备仰角补正值
 * 
 * 原理：
 * 1. 用户使用Star Walk 2等专业星图软件对准北极星
 * 2. 记录此时的设备Pitch值和北极星实际仰角
 * 3. 计算补正值 = 设备仰角 - 北极星仰角
 * 4. 保存补正值供后续使用
 */
class CalibrationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCalibrationBinding
    private lateinit var locationManager: LocationManager
    private lateinit var astronomyCalculator: AstronomyCalculator
    private lateinit var sensorManager: SensorManager
    
    private var calibrationSamples = mutableListOf<Double>()

    companion object {
        private const val PREFS_NAME = "hiNorthstar_prefs"
        private const val KEY_ALTITUDE_CORRECTION = "altitude_correction"
        private const val DEFAULT_CORRECTION = 44.0 // 默认补正值
        
        /**
         * 获取保存的补正值
         */
        fun getAltitudeCorrection(context: Context): Double {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getFloat(KEY_ALTITUDE_CORRECTION, DEFAULT_CORRECTION.toFloat()).toDouble()
        }
        
        /**
         * 保存补正值
         */
        fun saveAltitudeCorrection(context: Context, correction: Double) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putFloat(KEY_ALTITUDE_CORRECTION, correction.toFloat()).apply()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCalibrationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 初始化服务
        locationManager = LocationManager(this)
        astronomyCalculator = AstronomyCalculator()
        sensorManager = SensorManager(this)

        setupUI()
    }

    private fun setupUI() {
        // 显示当前补正值
        val currentCorrection = getAltitudeCorrection(this)
        binding.tvCurrentCorrection.text = "当前补正值: %.1f°".format(currentCorrection)

        // 开始校准按钮
        binding.btnStartCalibration.setOnClickListener {
            startCalibration()
        }

        // 记录样本按钮
        binding.btnRecordSample.setOnClickListener {
            recordCalibrationSample()
        }

        // 完成校准按钮
        binding.btnFinishCalibration.setOnClickListener {
            finishCalibration()
        }

        // 重置按钮
        binding.btnReset.setOnClickListener {
            resetToDefault()
        }

        // 返回按钮
        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun startCalibration() {
        calibrationSamples.clear()
        
        binding.tvInstructions.text = """
            校准步骤：
            1. 打开Star Walk 2或其他专业星图软件
            2. 调整手机姿态使北极星位于屏幕正中心
            3. 保持姿态稳定，点击"记录样本"按钮
            4. 重复2-3次以提高准确度
            5. 点击"完成校准"保存结果
            
            当前样本数: 0
        """.trimIndent()
        
        binding.btnRecordSample.isEnabled = true
        binding.btnFinishCalibration.isEnabled = false
    }

    private fun recordCalibrationSample() {
        val location = locationManager.getCurrentLocation()
        val attitude = sensorManager.getCurrentAttitude()
        val currentTime = System.currentTimeMillis()

        // 计算北极星实际位置
        val polaris = astronomyCalculator.calculatePolarisPosition(
            location.latitude,
            location.longitude,
            currentTime
        )

        // 计算补正值
        // deviceAltitude_raw = -pitch
        // correction = deviceAltitude_raw - polaris.altitude
        val deviceAltitudeRaw = -attitude.pitch
        val correction = deviceAltitudeRaw - polaris.polarisAltitude
        
        calibrationSamples.add(correction)
        
        binding.tvInstructions.text = """
            校准步骤：
            1. 打开Star Walk 2或其他专业星图软件
            2. 调整手机姿态使北极星位于屏幕正中心
            3. 保持姿态稳定，点击"记录样本"按钮
            4. 重复2-3次以提高准确度
            5. 点击"完成校准"保存结果
            
            当前样本数: ${calibrationSamples.size}
            
            本次测量：
            - 设备Pitch: %.1f°
            - 原始仰角: %.1f°
            - 北极星仰角: %.1f°
            - 计算补正值: %.1f°
            
            平均补正值: %.1f°
        """.trimIndent().format(
            attitude.pitch,
            deviceAltitudeRaw,
            polaris.polarisAltitude,
            correction,
            calibrationSamples.average()
        )
        
        if (calibrationSamples.size >= 2) {
            binding.btnFinishCalibration.isEnabled = true
        }
    }

    private fun finishCalibration() {
        if (calibrationSamples.isEmpty()) {
            return
        }
        
        // 计算平均值
        val averageCorrection = calibrationSamples.average()
        
        // 保存补正值
        saveAltitudeCorrection(this, averageCorrection)
        
        binding.tvCurrentCorrection.text = "当前补正值: %.1f°".format(averageCorrection)
        
        binding.tvInstructions.text = """
            ✓ 校准完成！
            
            基于 ${calibrationSamples.size} 次测量
            新的补正值: %.1f°
            
            补正值已保存，将在所有对极轴功能中生效。
            
            科学解释：
            这个补正值反映了：
            1. 设备传感器坐标系与天球坐标系的固有偏差
            2. 用户使用设备时的自然姿态角度
            3. 传感器的系统性标定误差
            
            建议定期重新校准以保持精度。
        """.trimIndent().format(averageCorrection)
        
        binding.btnRecordSample.isEnabled = false
        binding.btnFinishCalibration.isEnabled = false
    }

    private fun resetToDefault() {
        saveAltitudeCorrection(this, DEFAULT_CORRECTION)
        binding.tvCurrentCorrection.text = "当前补正值: %.1f°".format(DEFAULT_CORRECTION)
        
        binding.tvInstructions.text = """
            已重置为默认值: %.1f°
            
            这是基于初始测试确定的参考值。
            建议进行校准以获得更准确的结果。
        """.trimIndent().format(DEFAULT_CORRECTION)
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
}
