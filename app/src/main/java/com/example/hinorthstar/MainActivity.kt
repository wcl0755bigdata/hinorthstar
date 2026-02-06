package com.example.hinorthstar

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.hinorthstar.databinding.ActivityMainBinding
import com.example.hinorthstar.service.AstronomyCalculator
import com.example.hinorthstar.service.LocationManager
import com.example.hinorthstar.service.SensorManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var locationManager: LocationManager
    private lateinit var astronomyCalculator: AstronomyCalculator
    private lateinit var sensorManager: SensorManager

    companion object {
        private const val PERMISSION_REQUEST_CODE = 100
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 设置按钮监听器
        binding.btnPolarAxis.setOnClickListener {
            val intent = Intent(this, PolarAxisActivity::class.java)
            startActivity(intent)
        }

        binding.btnFlatPolarAxis.setOnClickListener {
            val intent = Intent(this, FlatPolarAxisActivity::class.java)
            startActivity(intent)
        }

        binding.btnCalibration.setOnClickListener {
            val intent = Intent(this, CalibrationActivity::class.java)
            startActivity(intent)
        }

        binding.btnMagneticCalibration.setOnClickListener {
            val intent = Intent(this, MagneticCalibrationActivity::class.java)
            startActivity(intent)
        }

        binding.btnRefresh.setOnClickListener {
            updateAllData()
        }

        // 延迟初始化服务以确保UI先显示
        binding.statusText.text = "初始化中..."
        lifecycleScope.launch {
            try {
                locationManager = LocationManager(this@MainActivity)
                astronomyCalculator = AstronomyCalculator()
                sensorManager = SensorManager(this@MainActivity)
                
                // 检查权限
                requestLocationPermissions()
                
                // 启动数据更新循环
                startDataUpdate()
            } catch (e: Exception) {
                binding.statusText.text = "初始化错误: ${e.message}"
            }
        }
    }

    private fun requestLocationPermissions() {
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        val permissionsToRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }.toTypedArray()

        if (permissionsToRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, permissionsToRequest, PERMISSION_REQUEST_CODE)
        } else {
            locationManager.startLocationUpdates()
        }
    }

    private fun startDataUpdate() {
        lifecycleScope.launch {
            while (true) {
                updateAllData()
                delay(500)  // 改为500ms更新，避免卡顿
            }
        }
    }

    private fun updateAllData() {
        try {
            updateStatus("计算中...")

            val location = locationManager.getCurrentLocation()
            val attitude = sensorManager.getCurrentAttitude()
            
            // 更新传感器位置信息，用于计算磁偏角
            sensorManager.updateLocation(location)

            // 更新位置UI
            updateLocationUI(location)

            // 计算北极星位置
            val polaris = astronomyCalculator.calculatePolarisPosition(
                location.latitude,
                location.longitude
            )
            updatePolarisUI(polaris)

            // 更新设备姿态UI
            updateAttitudeUI(attitude)

            // 计算并显示差异
            if (location.latitude != 0.0 && attitude.azimuth >= 0) {
                val azimuthDiff = calculateAngleDifference(
                    polaris.polarisAzimuth,
                    attitude.trueNorthAzimuth  // 使用真北方位角进行对比
                )
                val altitudeDiff = polaris.polarisAltitude - attitude.pitch

                updateDifferenceUI(azimuthDiff, altitudeDiff)
                updateStatus("就绪")
            } else {
                updateStatus("数据获取中...")
            }

        } catch (e: Exception) {
            e.printStackTrace()
            updateStatus("错误: ${e.message}")
        }
    }

    private fun updateLocationUI(location: com.example.hinorthstar.data.LocationData) {
        binding.latitudeText.text = String.format("纬度: %.6f°", location.latitude)
        binding.longitudeText.text = String.format("经度: %.6f°", location.longitude)
        binding.accuracyText.text = String.format("精度: %.1f 米", location.accuracy)
    }

    private fun updatePolarisUI(polaris: com.example.hinorthstar.data.AstronomyData) {
        binding.polarisAzimuthText.text = String.format("北极星方位角: %.1f°", polaris.polarisAzimuth)
        binding.polarisAltitudeText.text = String.format("北极星高度角: %.1f°", polaris.polarisAltitude)
    }

    private fun updateAttitudeUI(attitude: com.example.hinorthstar.data.DeviceAttitude) {
        binding.deviceAzimuthText.text = String.format("设备方位角(磁北): %.1f°", attitude.azimuth)
        binding.deviceAltitudeText.text = String.format("设备高度角(俯仰): %.1f°", attitude.pitch)
        binding.deviceRollText.text = String.format("设备翻滚角: %.1f°", attitude.roll)
        
        // 显示真北方位角和磁偏角
        binding.trueNorthAzimuthText.text = String.format("真北方位角: %.1f°", attitude.trueNorthAzimuth)
        binding.magneticDeclinationText.text = String.format("磁偏角: %.2f°", attitude.magneticDeclination)
        
        // 更新指南针方向，指向真北
        updateCompass(attitude.trueNorthAzimuth.toFloat())
    }
    
    /**
     * 更新指南针方向
     * @param trueNorthAzimuth 真北方位角（0-360，0度指向北方）
     */
    private fun updateCompass(trueNorthAzimuth: Float) {
        binding.root.findViewById<com.example.hinorthstar.view.CompassView>(R.id.compass_view)?.setTrueNorthAzimuth(trueNorthAzimuth)
    }

    private fun calculateAngleDifference(azimuth1: Double, azimuth2: Double): Double {
        var diff = azimuth1 - azimuth2
        if (diff > 180) diff -= 360
        if (diff < -180) diff += 360
        return diff
    }

    private fun updateDifferenceUI(azimuthDiff: Double, altitudeDiff: Double) {
        binding.azimuthDifferenceText.text = String.format("方位角差异: %.1f°", abs(azimuthDiff))
        binding.altitudeDifferenceText.text = String.format("高度角差异: %.1f°", abs(altitudeDiff))

        val status = if (abs(azimuthDiff) < 5 && abs(altitudeDiff) < 5) {
            "✓ 已对准"
        } else {
            "方位差: ${String.format("%.1f°", abs(azimuthDiff))} | 高度差: ${String.format("%.1f°", abs(altitudeDiff))}"
        }
        binding.statusText.text = status
    }

    private fun updateStatus(status: String) {
        binding.statusText.text = status
    }

    override fun onStart() {
        super.onStart()
        locationManager.startLocationUpdates()
        sensorManager.start()  // 重新启动传感器监听
        sensorManager.setAttitudeListener { attitude ->
            // 传感器数据更新
        }
    }

    override fun onStop() {
        super.onStop()
        locationManager.stopLocationUpdates()
        sensorManager.stop()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                locationManager.startLocationUpdates()
                binding.statusText.text = "权限已授予，位置获取中..."
            } else {
                binding.statusText.text = "位置权限被拒绝，无法获取位置信息"
            }
        }
    }
}

