# 构建和测试脚本（简化版）

## 步骤 1: 构建APK
```bash
cd c:\Users\god78\Documents\codearea\hiNorthstar
set JAVA_HOME=C:\Program Files\Java\jdk-17
gradlew.bat assembleDebug
```

## 步骤 2: 验证APK是否存在
```bash
dir app\build\outputs\apk\debug\app-debug.apk
```

## 步骤 3: 检查连接的设备
```bash
adb devices
```

## 步骤 4: 安装APK
```bash
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## 步骤 5: 启动应用 - 主界面
```bash
adb shell am start -n com.example.hinorthstar/.MainActivity
```

## 步骤 6: 启动应用 - 对极轴模式（有动画优化）
```bash
adb shell am start -n com.example.hinorthstar/.PolarAxisActivity
```

## 步骤 7: 启动应用 - 平对极轴模式（移除-47°补正）
```bash
adb shell am start -n com.example.hinorthstar/.FlatPolarAxisActivity
```

## 步骤 8: 查看日志
```bash
adb logcat | findstr "PolarAxisActivity\|FlatPolarAxisActivity\|CompassView"
```

## 关键测试点

1. **UI流畅性** (✅ 已优化)
   - 指南针指针应该平滑转动（之前不是）
   - 十字准星应该平滑跟随（之前突跳）
   - 更新频率从2fps → 30fps

2. **补正系数验证** (❓ 需要测试)
   - 原始: `deviceAltitude = -pitch - 47`
   - 新版: `deviceAltitude = -pitch`
   - **预期**: 十字准星位置向上移动约47°

3. **日志输出**
   - 应该看到 "=== 平对极轴调试信息 ===" 或 "=== 对极轴调试信息 ==="
   - 显示设备方向、北极星位置、差异等信息

---

## 常见问题

### Q1: 模拟器未启动
需要先启动Android模拟器，例如：
```bash
emulator -avd <模拟器名称>
```

### Q2: 构建失败 - Unable to delete directory
解决方案：
```bash
# 手动删除build目录
rmdir /s /q app\build

# 重新构建
gradlew.bat assembleDebug
```

### Q3: 应用安装失败
检查：
- 模拟器/设备是否在线: `adb devices`
- 包名是否正确: `com.example.hinorthstar`
- 是否已安装旧版本: `adb uninstall com.example.hinorthstar`

### Q4: 看不到日志
确保应用正在运行，然后：
```bash
# 清空旧日志
adb logcat -c

# 启动应用
adb shell am start -n com.example.hinorthstar/.PolarAxisActivity

# 查看日志
adb logcat *:S PolarAxisActivity:V
```

---

## 验证清单

- [ ] APK成功构建
- [ ] APK安装到设备
- [ ] 应用成功启动
- [ ] 指南针指针平滑转动 ✅
- [ ] 十字准星平滑跟随 ✅
- [ ] 十字准星位置偏移约47° (需验证补正是否必要)
- [ ] 日志输出正确的计算结果

---

**建议操作顺序：**
1. 先运行 `PolarAxisActivity` (对极轴) - 查看指针动画是否流畅
2. 再运行 `FlatPolarAxisActivity` (平对极轴) - 验证补正移除的影响
3. 对比两个Activity的表现

