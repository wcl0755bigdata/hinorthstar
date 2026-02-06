#!/bin/bash
# 设置GPS坐标
{
    sleep 2
    echo "geo fix 116.407396 39.904211 100"
    sleep 1
    echo "exit"
} | telnet localhost 5554
