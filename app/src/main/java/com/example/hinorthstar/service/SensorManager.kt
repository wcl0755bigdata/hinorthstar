package com.example.hinorthstar.service

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager as AndroidSensorManager
import com.example.hinorthstar.data.DeviceAttitude
import com.example.hinorthstar.data.LocationData
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * 传感器管理器
 * 使用TYPE_ROTATION_VECTOR传感器（融合加速度计、磁力计、陀螺仪）
 * 避免了直接使用加速度计+磁力计导致的磁偏角问题
 */
class SensorManager(context: Context) : SensorEventListener {
    
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as AndroidSensorManager
    
    // 使用旋转向量传感器代替加速度计+磁力计组合
    private val rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    
    // 备选方案：如果设备没有旋转向量传感器，使用加速度计和磁力计
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    
    private var accelerometerData = FloatArray(3)
    private var magnetometerData = FloatArray(3)
    private var rotationMatrix = FloatArray(9)
    private var orientationAngles = FloatArray(3)
    
    private var currentAttitude = DeviceAttitude()
    private var attitudeListener: ((DeviceAttitude) -> Unit)? = null
    private var magneticDeclinationManager: MagneticDeclinationManager? = null
    private var currentLocation: LocationData? = null
    
    init {
        // 优先使用旋转向量传感器
        rotationVectorSensor?.let {
            sensorManager.registerListener(this, it, AndroidSensorManager.SENSOR_DELAY_UI)
        } ?: run {
            // 备选方案：使用加速度计+磁力计
            accelerometer?.let {
                sensorManager.registerListener(this, it, AndroidSensorManager.SENSOR_DELAY_UI)
            }
            magnetometer?.let {
                sensorManager.registerListener(this, it, AndroidSensorManager.SENSOR_DELAY_UI)
            }
        }
        
        magneticDeclinationManager = MagneticDeclinationManager()
    }
    
    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                // 使用旋转向量传感器的路径
                handleRotationVector(event.values)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                // 备选方案：加速度计数据
                System.arraycopy(event.values, 0, accelerometerData, 0, 3)
                updateAttitudeFromAccelAndMag()
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                // 备选方案：磁场数据
                System.arraycopy(event.values, 0, magnetometerData, 0, 3)
                updateAttitudeFromAccelAndMag()
            }
        }
    }
    
    /**
     * 使用旋转向量传感器计算设备姿态
     */
    private fun handleRotationVector(rotationVector: FloatArray) {
        // 将旋转向量转换为旋转矩阵
        AndroidSensorManager.getRotationMatrixFromVector(rotationMatrix, rotationVector)
        
        // 从旋转矩阵获取方向角
        AndroidSensorManager.getOrientation(rotationMatrix, orientationAngles)
        
        val azimuth = Math.toDegrees(orientationAngles[0].toDouble()).let {
            (it + 360) % 360
        }
        val pitch = Math.toDegrees(orientationAngles[1].toDouble())
        var roll = Math.toDegrees(orientationAngles[2].toDouble())
        
        // 归一化roll到-180到180范围（正确处理多圈缠绕）
        while (roll > 180.0) roll -= 360.0
        while (roll <= -180.0) roll += 360.0
        
        // 计算真北方位角
        currentLocation?.let {
            magneticDeclinationManager?.updateDeclination(it)
        }
        val trueNorthAzimuth = magneticDeclinationManager?.getMagneticToTrueNorth(azimuth) ?: azimuth
        val declination = magneticDeclinationManager?.getDeclination() ?: 0f
        
        currentAttitude = DeviceAttitude(
            azimuth = azimuth,
            pitch = pitch,
            roll = roll,
            trueNorthAzimuth = trueNorthAzimuth,
            magneticDeclination = declination,
            timestamp = System.currentTimeMillis()
        )
        
        attitudeListener?.invoke(currentAttitude)
    }
    
    /**
     * 备选方案：使用加速度计+磁力计计算姿态
     */
    private fun updateAttitudeFromAccelAndMag() {
        val success = AndroidSensorManager.getRotationMatrix(
            rotationMatrix, null, accelerometerData, magnetometerData
        )
        
        if (success) {
            AndroidSensorManager.getOrientation(rotationMatrix, orientationAngles)
            
            val azimuth = Math.toDegrees(orientationAngles[0].toDouble()).let {
                (it + 360) % 360
            }
            val pitch = Math.toDegrees(orientationAngles[1].toDouble())
            var roll = Math.toDegrees(orientationAngles[2].toDouble())
            
            // 归一化roll到-180到180范围（正确处理多圈缠绕）
            while (roll > 180.0) roll -= 360.0
            while (roll <= -180.0) roll += 360.0
            
            // 计算真北方位角
            currentLocation?.let {
                magneticDeclinationManager?.updateDeclination(it)
            }
            val trueNorthAzimuth = magneticDeclinationManager?.getMagneticToTrueNorth(azimuth) ?: azimuth
            val declination = magneticDeclinationManager?.getDeclination() ?: 0f
            
            currentAttitude = DeviceAttitude(
                azimuth = azimuth,
                pitch = pitch,
                roll = roll,
                trueNorthAzimuth = trueNorthAzimuth,
                magneticDeclination = declination,
                timestamp = System.currentTimeMillis()
            )
            
            attitudeListener?.invoke(currentAttitude)
        }
    }
    
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // 传感器精度变化回调
    }
    
    fun getCurrentAttitude(): DeviceAttitude = currentAttitude

    /**
     * 获取当前旋转矩阵（设备坐标系 -> 世界坐标系）
     */
    fun getRotationMatrix(): FloatArray = rotationMatrix.clone()
    
    fun setAttitudeListener(listener: (DeviceAttitude) -> Unit) {
        this.attitudeListener = listener
    }
    
    /**
     * 更新当前位置，用于计算磁偏角
     */
    fun updateLocation(location: LocationData) {
        currentLocation = location
        magneticDeclinationManager?.updateDeclination(location)
    }
    
    fun stop() {
        sensorManager.unregisterListener(this)
    }
    
    fun start() {
        rotationVectorSensor?.let {
            sensorManager.registerListener(this, it, AndroidSensorManager.SENSOR_DELAY_UI)
        } ?: run {
            accelerometer?.let {
                sensorManager.registerListener(this, it, AndroidSensorManager.SENSOR_DELAY_UI)
            }
            magnetometer?.let {
                sensorManager.registerListener(this, it, AndroidSensorManager.SENSOR_DELAY_UI)
            }
        }
    }
}
