# 北极星指向仪 - 技术实现细节

## 系统架构

```
┌─────────────────────────────────────────────────┐
│              Android 应用 (API 24+)             │
├──────────────────────┬──────────────────────────┤
│                      │                          │
│   UI层 (Activities)  │   Services层             │
│                      │                          │
│  ┌─────────────────┐ │ ┌─────────────────────┐ │
│  │  MainActivity   │ │ │ LocationManager     │ │
│  │  (控制器)       │─┼─│ (GPS定位)           │ │
│  │                 │ │ │                     │ │
│  │ • 数据绑定      │ │ └──────────┬──────────┘ │
│  │ • UI更新        │ │            │            │
│  │ • 权限处理      │ │    ┌───────▼───────┐   │
│  └────────┬────────┘ │    │  GPS芯片      │   │
│           │          │    │  (设备硬件)   │   │
│    ┌──────▼────────┐ │    └───────────────┘   │
│    │  Data Models  │ │                        │
│    │               │ │  ┌─────────────────────┐
│    │ • AstronomyD..│─┼─│ AstronomyCalculator│
│    │ • LocationD..│ │ │ (天文计算引擎)      │
│    │ • DeviceAttit│ │ │                     │
│    └───────────────┘ │ │ • 恒星时计算       │
│                      │ │ • 坐标系转换       │
│  ┌─────────────────┐ │ │ • 角度计算         │
│  │  Layout XML     │ │ └──────────┬──────────┘
│  │  (activity_main)│ │            │
│  │                 │ │    ┌───────▼───────────┐
│  └─────────────────┘ │    │   系统时间API    │
│                      │    └───────────────────┘
│                      │
│                      │  ┌─────────────────────┐
│                      │  │  SensorManager      │
│                      │  │  (传感器管理)      │
│                      │  │                     │
│                      │  │ • 加速度计          │
│                      │  │ • 磁力计            │
│                      │  │ • 旋转矩阵变换      │
│                      │  └──────────┬──────────┘
│                      │             │
│                      │     ┌───────▼───────────┐
│                      │     │ 传感器芯片(硬件) │
│                      │     └───────────────────┘
└─────────────────────────────────────────────────┘
```

## 核心算法详解

### 1. 北极星位置计算算法

#### 输入
- 用户纬度 (Lat)
- 用户经度 (Lng)
- 当前时间戳 (Timestamp)

#### 步骤1：计算儒略日 (Julian Day Number)
```kotlin
val a = (14 - month) / 12
val y = year + 4800 - a
val m = month + 12 * a - 3
val jdn = day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
val ut = (hour + minute / 60.0 + second / 3600.0) / 24.0
val jd = jdn + ut
```

**为什么需要**: 恒星时计算需要基于儒略日，这是标准的天文时间系统

#### 步骤2：计算格林威治恒星时 (Greenwich Sidereal Time)
```kotlin
val t = (jd - 2451545.0) / 36525.0
var gst = 67310.54841 +
    (876600.0 * 3600.0 + 8640184.812866) * t +
    0.093104 * t * t -
    6.2e-6 * t * t * t
gst = (gst / 3600.0) % 24.0
```

**为什么需要**: 格林威治恒星时是计算任何地点恒星时的基准

#### 步骤3：计算当地恒星时 (Local Sidereal Time)
```kotlin
var lst = (gst * 15.0 + longitude) % 360.0
```

**转换说明**:
- 恒星时以小时制，1小时 = 15°
- 加上用户经度得到当地恒星时

#### 步骤4：计算北极星的时角 (Hour Angle)
```kotlin
val hourAngle = lst - polarisRA  // polarisRA = 37.95°
```

**北极星坐标** (已知常数):
- 赤经 (RA) = 2h 31m 49s ≈ 37.95°
- 赤纬 (Dec) = +89° 15' 51" ≈ 89.264°

#### 步骤5：球面坐标系变换
从赤道坐标系转到地平坐标系：

```kotlin
// 转换为弧度
val latRad = Math.toRadians(latitude)
val decRad = Math.toRadians(polarisDec)
val hourAngleRad = Math.toRadians(hourAngle)

// 计算高度角 (Altitude)
val sinAlt = sin(decRad) * sin(latRad) + 
             cos(decRad) * cos(latRad) * cos(hourAngleRad)
val altitude = Math.toDegrees(asin(sinAlt.coerceIn(-1.0, 1.0)))

// 计算方位角 (Azimuth)
val sinAz = -sin(hourAngleRad) * cos(decRad) / cos(Math.toRadians(altitude))
val cosAz = (sin(decRad) - sin(Math.toRadians(altitude)) * sin(latRad)) /
            (cos(Math.toRadians(altitude)) * cos(latRad))

var azimuth = Math.toDegrees(atan2(sinAz, cosAz))
azimuth = (azimuth + 360) % 360
```

**坐标转换公式说明**:
- sin(h) = sin(δ)·sin(φ) + cos(δ)·cos(φ)·cos(H)
- tan(A) = -sin(H) / (sin(δ)·cos(φ) - cos(δ)·sin(φ)·cos(H))

其中：
- h = 高度角
- δ = 赤纬
- φ = 观测地纬度
- H = 时角
- A = 方位角

#### 输出
```kotlin
return AstronomyData(
    polarisAzimuth = azimuth,      // 0-360°
    polarisAltitude = altitude,    // -90到+90°
    timestamp = timestamp
)
```

### 2. 设备姿态获取算法

#### 传感器融合
```kotlin
// 获取传感器数据
val accelerometerData: FloatArray    // 3轴加速度 (m/s²)
val magnetometerData: FloatArray     // 3轴磁场 (μT)

// 计算旋转矩阵 (9x9矩阵)
val success = SensorManager.getRotationMatrix(
    rotationMatrix,      // 输出：9元素数组
    null,                // 可选：加速度倾斜修正矩阵
    accelerometerData,   // 输入：加速度计数据
    magnetometerData     // 输入：磁力计数据
)

// 从旋转矩阵获取欧拉角
SensorManager.getOrientation(
    rotationMatrix,      // 输入：旋转矩阵
    orientationAngles    // 输出：3元素数组 [azimuth, pitch, roll]
)

// 转换为度数并规范化
val azimuth = Math.toDegrees(orientationAngles[0]).let {
    (it + 360) % 360  // 确保在0-360范围
}
val pitch = Math.toDegrees(orientationAngles[1])
val roll = Math.toDegrees(orientationAngles[2])
```

#### 传感器精度说明

| 传感器 | 范围 | 精度 | 频率 |
|------|------|------|------|
| 加速度计 | ±3g~±16g | ±0.01m/s² | 50-200Hz |
| 磁力计 | ±1200μT | ±0.3μT | 10-50Hz |

**融合原理**:
- 加速度计提供重力方向 → 俯仰和翻滚角
- 磁力计提供地磁方向 → 方位角
- Android框架自动融合两个传感器数据

### 3. 差异计算算法

```kotlin
// 计算方位角差异
fun calculateAngleDifference(azimuth1: Double, azimuth2: Double): Double {
    var diff = azimuth1 - azimuth2
    // 规范化到-180到180范围
    if (diff > 180) diff -= 360
    if (diff < -180) diff += 360
    return diff
}

// 应用中的使用
val azimuthDiff = calculateAngleDifference(
    polaris.polarisAzimuth,   // 北极星方位角
    attitude.azimuth           // 设备方位角
)

val altitudeDiff = polaris.polarisAltitude - attitude.pitch
```

**角度规范化说明**:
```
原始差异: -250°  →  (-250 + 360) = 110° ✓
原始差异: 200°   →  (200 - 360) = -160° ✓
原始差异: 45°    →  45° (无需调整) ✓
```

## 数据流

```
GPS模块
  ↓ (纬度, 经度, 精度)
LocationManager
  ↓ (LocationData)
MainActivity
  ↓ 
AstronomyCalculator + 系统时间
  ↓ (计算北极星位置)
AstronomyData (方位角, 高度角)
  ↓
MainActivity
  ↓
UI更新 - 北极星数据卡片

传感器芯片
  ↓ (加速度, 磁场)
SensorManager
  ↓ (融合处理)
DeviceAttitude (方位角, 俯仰, 翻滚)
  ↓
MainActivity
  ↓
UI更新 - 设备姿态卡片

北极星数据 + 设备姿态
  ↓ (计算差异)
差异数据 (方位差, 高度差)
  ↓
UI更新 - 差异数据卡片
```

## 关键类和接口

### AstronomyCalculator
```kotlin
class AstronomyCalculator {
    fun calculatePolarisPosition(
        latitude: Double,
        longitude: Double,
        timestamp: Long = System.currentTimeMillis()
    ): AstronomyData {
        // 完整的北极星位置计算
    }
    
    private fun calculateLocalSiderealTime(
        longitude: Double,
        timestamp: Long
    ): Double {
        // 恒星时计算
    }
}
```

### LocationManager
```kotlin
class LocationManager(context: Context) {
    fun startLocationUpdates() {
        // 启动GPS定位
    }
    
    fun getCurrentLocation(): LocationData {
        // 获取最后已知位置
    }
    
    fun setLocationListener(listener: (LocationData) -> Unit) {
        // 设置位置更新监听器
    }
}
```

### SensorManager
```kotlin
class SensorManager(context: Context) : SensorEventListener {
    fun setAttitudeListener(listener: (DeviceAttitude) -> Unit) {
        // 设置姿态更新监听器
    }
    
    fun getCurrentAttitude(): DeviceAttitude {
        // 获取最新设备姿态
    }
    
    override fun onSensorChanged(event: SensorEvent?) {
        // 传感器数据变化时调用
        // 自动计算旋转矩阵和欧拉角
    }
}
```

### MainActivity
```kotlin
class MainActivity : AppCompatActivity() {
    private lateinit var locationManager: LocationManager
    private lateinit var astronomyCalculator: AstronomyCalculator
    private lateinit var sensorManager: SensorManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        // 初始化所有服务
        // 启动数据更新循环
    }
    
    private fun startDataUpdate() {
        // 每2秒更新一次所有数据
        // 使用lifecycleScope确保正确的生命周期管理
    }
    
    private fun updateAllData() {
        // 获取位置、计算北极星、获取姿态、计算差异
        // 更新UI
    }
}
```

## 线程模型

```
主线程 (UI Thread)
├─ onCreate()
├─ startDataUpdate()
│  └─ lifecycleScope.launch {
│     ├─ updateAllData() [运行在主线程]
│     ├─ delay(2000)
│     └─ 循环...
│  }
├─ updateLocationUI()
├─ updatePolarisUI()
├─ updateAttitudeUI()
└─ updateDifferenceUI()

后台服务
├─ LocationManager
│  └─ GPS模块 (独立硬件)
│
└─ SensorManager
   ├─ onSensorChanged() [可能在不同线程]
   └─ 但数据在主线程中读取
```

## 性能优化

### 更新频率权衡

```
更新频率: 2秒一次

为什么2秒？
├─ GPS更新频率: 1-2秒 (硬件限制)
├─ 传感器频率: 50-200Hz (足够快)
├─ 显示刷新率: 60Hz (足够平滑)
└─ 电池消耗: 合理平衡
```

### 内存优化

```kotlin
// 复用对象避免频繁创建
private var currentAttitude = DeviceAttitude()
private var rotationMatrix = FloatArray(9)

// 每次更新时修改而不是创建新对象
currentAttitude = DeviceAttitude(
    azimuth = newAzimuth,
    pitch = newPitch,
    roll = newRoll,
    timestamp = System.currentTimeMillis()
)
```

## 网络通信（未来功能）

```
应用 (本地)
  ↓
[可选] 云同步服务
  ↓
用户账户 (云端)

用于：
- 保存观测历史
- 分享观测数据
- 获取天文数据更新
```

## 错误处理

### 位置获取失败
```
检查顺序：
1. GPS硬件可用？
2. GPS权限已授予？
3. GPS信号强度？
4. 是否室内？

解决方案：
- 进入室外
- 清除遮挡物
- 禁用/启用GPS
```

### 传感器不可用
```
检查：
1. 设备有加速度计？
2. 设备有磁力计？

处理：
- 某些虚拟机没有传感器
- 物理设备通常都有
```

### 时间误差
```
影响：恒星时计算依赖准确的时间

校准：
- 使用NTP同步时间
- 或使用服务器时间 (未实现)
```

## 测试策略

### 单元测试
```kotlin
// 测试天文计算
@Test
fun testPolarisCalculation() {
    val calculator = AstronomyCalculator()
    val result = calculator.calculatePolarisPosition(39.0, 116.0)
    
    assertTrue(result.polarisAzimuth >= 0)
    assertTrue(result.polarisAzimuth <= 360)
    assertTrue(result.polarisAltitude >= -90)
    assertTrue(result.polarisAltitude <= 90)
}
```

### 集成测试
```kotlin
// 测试UI更新
@Test
fun testUIUpdate() {
    // 1. 获取位置
    // 2. 计算北极星
    // 3. 获取姿态
    // 4. 验证UI显示
}
```

### 手动测试
```
场景1: 室外GPS定位
- 确认精度 < 20米
- 确认数据更新

场景2: 传感器数据
- 旋转手机
- 验证方位角变化
- 验证俯仰角变化

场景3: 端到端
- 显示的差异
- 调整手机
- 差异减小至最小
```

## 已知限制

1. **磁力计干扰**
   - 金属物体影响精度
   - 强磁场导致错误
   - 室内精度下降

2. **GPS冷启动**
   - 首次定位需要30秒+
   - 热启动快速但仍需5-10秒

3. **设备限制**
   - 虚拟机无GPS和传感器
   - 低端设备性能受限

4. **时间精度**
   - 依赖系统时间准确
   - 时间误差导致计算误差

5. **高纬度地区**
   - 北极星很高（接近天顶）
   - 计算稳定性降低

## 未来改进方向

- [ ] 支持离线模式 (缓存已知位置)
- [ ] 多星支持 (其他导航星)
- [ ] 云数据备份
- [ ] 实时数据显示图表
- [ ] AR增强现实显示
- [ ] 预测轨迹
- [ ] 天气集成

---

**文档更新**: 2026年1月22日
**技术栈**: Kotlin, AndroidX, MVVM
**API级别**: 24-34
