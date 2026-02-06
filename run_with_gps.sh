#!/bin/bash

# 设置Android SDK路径
export ANDROID_SDK_ROOT="/c/Users/god78/AppData/Local/Android/Sdk"
ADB="$ANDROID_SDK_ROOT/platform-tools/adb.exe"

# 设置GPS坐标 - 北京（纬度39.9042，经度116.4074）
echo "设置GPS位置：北京..."
$ADB emu geo fix 116.4074 39.9042 100

# 等待GPS信号稳定
sleep 2

# 验证应用是否运行
echo "检查应用状态..."
$ADB shell pidof com.example.hinorthstar > /dev/null && echo "✓ 应用正在运行" || echo "✗ 应用未运行"

# 显示应用日志
echo ""
echo "应用日志："
$ADB logcat --pid=$(($ADB shell pidof com.example.hinorthstar)) com.example.hinorthstar:V *:S 2>/dev/null | head -20 &
LOGCAT_PID=$!

sleep 5

# 停止logcat
kill $LOGCAT_PID 2>/dev/null

echo ""
echo "✓ 应用已启动，GPS已设置为北京坐标"
echo "模拟器窗口中应该显示："
echo "  - GPS坐标：39.9042°N, 116.4074°E"
echo "  - 北极星位置（方位角、高度角）"
echo "  - 设备姿态（方位角、俯仰角、滚转角）"
echo "  - 与北极星的角度差异"
