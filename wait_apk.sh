#!/bin/bash
# Wait for APK to be generated
count=0
while [ $count -lt 180 ]; do
    if [ -f "c:/Users/god78/Documents/codearea/hiNorthstar/app/build/outputs/apk/debug/app-debug.apk" ]; then
        echo "APK已成功生成！"
        ls -lh c:/Users/god78/Documents/codearea/hiNorthstar/app/build/outputs/apk/debug/app-debug.apk
        exit 0
    fi
    count=$((count + 1))
    echo "等待中... ($count/180秒)"
    sleep 1
done
echo "超时: APK未能在规定时间内生成"
exit 1
