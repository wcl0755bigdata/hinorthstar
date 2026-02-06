# 北极星指向仪 - 编译和运行指南

## 应用功能说明

本应用是一个实时北极星追踪工具，具有以下主要功能：

### 核心功能
1. **实时GPS定位** - 获取设备的精确经纬度
2. **北极星位置计算** - 根据位置和时间计算北极星在天空中的精确位置（方位角和高度角）
3. **设备姿态检测** - 通过加速度计和磁力计获取手机的方向和倾斜角度
4. **差异对比显示** - 实时显示手机指向与北极星之间的角度差异

## 系统要求

- Android SDK: API 24+ (Android 7.0+)
- Gradle 8.1.1
- Java 8+
- Android Studio 2023.1 或更新版本（推荐）

## 本地编译步骤

### 方式一：使用Android Studio（推荐）

1. **打开项目**
   ```
   在Android Studio中选择 File > Open > 选择hiNorthstar文件夹
   ```

2. **等待Gradle同步**
   - Android Studio会自动下载所需的Gradle和依赖库
   - 首次同步可能需要几分钟

3. **启动模拟器**
   - 在Android Studio中：Tools > Device Manager > Create Device
   - 或直接用已有模拟器

4. **编译和运行**
   - 点击Run按钮（绿色三角形）或按 Shift+F10
   - 或在Android Studio终端运行：`./gradlew installDebug`

### 方式二：使用命令行

#### Windows:
```batch
# 进入项目目录
cd C:\Users\god78\Documents\codearea\hiNorthstar

# 编译APK
gradlew.bat assembleDebug

# 安装到连接的设备或模拟器
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

#### Linux/Mac:
```bash
# 进入项目目录
cd ~/Documents/codearea/hiNorthstar

# 编译APK
./gradlew assembleDebug

# 安装到连接的设备或模拟器
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 模拟器中运行

### 启动模拟器的方式：

**通过Android Studio:**
```
Tools > Device Manager > 选择已创建的设备 > 启动
```

**通过命令行（需要Android SDK）:**
```batch
# Windows
%ANDROID_HOME%\emulator\emulator -avd <模拟器名称>

# Linux/Mac
$ANDROID_HOME/emulator/emulator -avd <模拟器名称>
```

### 常见模拟器名称（Android Studio默认）:
- `Pixel_4_API_30`
- `Pixel_5_API_31`
- `Pixel_6_API_33`
- `Pixel_6_API_34`

## 故障排除

### 1. SDK版本不兼容错误

**错误信息:** "This version only understands SDK XML versions up to X..."

**解决:**
- 更新Android SDK: `Tools > SDK Manager > 检查更新`
- 或更新build.gradle中的SDK版本

### 2. Gradle找不到错误

**错误信息:** "Could not find or load main class org.gradle.wrapper.GradleWrapperMain"

**解决:**
```bash
# 重新下载gradle-wrapper.jar
cd gradle/wrapper
curl -L -o gradle-wrapper.jar "https://raw.githubusercontent.com/gradle/gradle/master/gradle/wrapper/gradle-wrapper.jar"
```

### 3. ANDROID_HOME未设置

**错误信息:** "SDK location not found..."

**解决 - Windows:**
```batch
# 设置环境变量
set ANDROID_HOME=C:\Users\<用户名>\AppData\Local\Android\Sdk
set PATH=%PATH%;%ANDROID_HOME%\platform-tools
```

**解决 - Linux/Mac:**
```bash
# 添加到 ~/.bashrc 或 ~/.zshrc
export ANDROID_HOME=~/Android/Sdk
export PATH=$PATH:$ANDROID_HOME/platform-tools
```

### 4. ADB连接问题

**检查已连接的设备:**
```bash
adb devices
```

**重启ADB:**
```bash
adb kill-server
adb start-server
```

## 应用界面说明

### 主界面包含4个信息卡片：

1. **位置信息卡片（蓝色）**
   - 显示实时GPS获取的纬度、经度和精度

2. **北极星数据卡片（绿色）**
   - 显示计算出的北极星方位角（0-360°）
   - 显示北极星高度角（-90到+90°）

3. **设备姿态卡片（绿色）**
   - 显示手机的方位角（指向，0°=北）
   - 显示手机的高度角（俯仰）
   - 显示手机的翻滚角

4. **差异数据卡片（红色）**
   - 显示手机方位与北极星的角度差
   - 显示手机俯仰与北极星高度的差
   - 实时状态提示

## 权限说明

应用需要以下权限：

| 权限 | 用途 |
|------|------|
| ACCESS_FINE_LOCATION | GPS精确定位 |
| ACCESS_COARSE_LOCATION | 网络定位辅助 |
| INTERNET | 可选（未来扩展） |

**首次运行时会弹出权限请求对话框，需要用户同意。**

## 天文计算说明

### 北极星位置计算算法：

1. **获取设备位置** - GPS获取用户的纬度和经度
2. **获取当前时间** - 系统时间用于恒星时计算
3. **计算格林威治恒星时** - 基于儒略日和时间计算
4. **计算当地恒星时** - 考虑用户的经度偏差
5. **计算时角** - 当地恒星时减去北极星赤经
6. **球面坐标转换** - 使用赤道坐标系转本地水平坐标系
7. **得到方位角和高度角** - 最终输出结果

### 精度说明：

- **GPS精度**: 通常±5-15米
- **方位角精度**: ±1-2度（手机磁力计限制）
- **高度角精度**: ±1-2度（手机加速度计限制）
- **北极星计算精度**: ±0.1度（非常精确）

## 开发注意事项

### 源代码结构：

```
app/src/main/
├── java/com/example/hinorthstar/
│   ├── MainActivity.kt              # 主活动（UI和业务逻辑）
│   ├── data/
│   │   ├── AstronomyData.kt         # 北极星数据
│   │   ├── LocationData.kt          # 位置数据
│   │   └── DeviceAttitude.kt        # 设备姿态
│   └── service/
│       ├── AstronomyCalculator.kt   # 天文计算引擎
│       ├── LocationManager.kt       # GPS管理
│       └── SensorManager.kt         # 传感器管理
└── res/
    ├── layout/activity_main.xml     # UI布局
    └── values/strings.xml, themes.xml, dimens.xml
```

### 主要类说明：

#### AstronomyCalculator
```kotlin
fun calculatePolarisPosition(
    latitude: Double,
    longitude: Double,
    timestamp: Long
): AstronomyData
```
计算给定位置和时间的北极星位置。

#### LocationManager
获取实时GPS位置数据，自动更新。

#### SensorManager
监听加速度计和磁力计，计算设备姿态。

## 未来可能的功能扩展

- [ ] 支持其他导航星（例如：参宿四、北河三）
- [ ] 保存观测历史数据
- [ ] 显示星图
- [ ] 支持不同的坐标系统
- [ ] 云服务同步
- [ ] 离线模式

## 许可证

MIT License - 自由使用和修改

## 联系方式

如有问题或建议，请提交Issue或Pull Request。

---

**最后更新**: 2026年1月22日
**版本**: 1.0
**作者**: hiNorthstar Team
