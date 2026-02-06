package com.example.hinorthstar.service

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager as AndroidLocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.hinorthstar.data.LocationData
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.tasks.CancellationTokenSource

class LocationManager(private val context: Context) {
    
    private val fusedLocationClient: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context)
    private val androidLocationManager = context.getSystemService(Context.LOCATION_SERVICE) as? AndroidLocationManager
    private var currentLocation = LocationData(latitude = 39.9, longitude = 116.4)  // 默认北京坐标用于测试
    private var locationListener: ((LocationData) -> Unit)? = null
    
    init {
        // 初始化时尝试获取最后已知位置
        if (hasLocationPermission()) {
            loadLastKnownLocation()
        }
    }
    
    @SuppressLint("MissingPermission")
    private fun loadLastKnownLocation() {
        try {
            // 尝试从GPS Provider获取
            val gpsLocation = androidLocationManager?.getLastKnownLocation(AndroidLocationManager.GPS_PROVIDER)
            if (gpsLocation != null) {
                updateLocation(gpsLocation)
                return
            }
            
            // 如果GPS没有，尝试网络定位
            val networkLocation = androidLocationManager?.getLastKnownLocation(AndroidLocationManager.NETWORK_PROVIDER)
            if (networkLocation != null) {
                updateLocation(networkLocation)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    fun startLocationUpdates() {
        // 检查权限
        if (!hasLocationPermission()) {
            return
        }
        
        try {
            // 先加载最后已知位置
            loadLastKnownLocation()
            
            val locationRequest = LocationRequest.Builder(5000).apply {
                setMaxUpdateDelayMillis(10000)
                setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY)
            }.build()
            
            val cancellationTokenSource = CancellationTokenSource()
            
            fusedLocationClient.getCurrentLocation(
                locationRequest.priority,
                cancellationTokenSource.token
            ).addOnSuccessListener { location ->
                location?.let {
                    updateLocation(it)
                }
            }.addOnFailureListener { _ ->
                // 如果高精度定位失败，尝试使用网络位置
                tryNetworkLocation()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    @SuppressLint("MissingPermission")
    private fun tryNetworkLocation() {
        try {
            val location = androidLocationManager?.getLastKnownLocation(AndroidLocationManager.NETWORK_PROVIDER)
            location?.let {
                updateLocation(it)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun updateLocation(location: Location) {
        currentLocation = LocationData(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracy = location.accuracy,
            timestamp = location.time
        )
        locationListener?.invoke(currentLocation)
    }
    
    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    fun stopLocationUpdates() {
        // 停止位置更新
    }
    
    fun getCurrentLocation(): LocationData = currentLocation
    
    fun setLocationListener(listener: (LocationData) -> Unit) {
        this.locationListener = listener
    }
}
