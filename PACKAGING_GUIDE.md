# Android 应用打包指南

## 快速开始

### 方式一：使用自动打包脚本（推荐）

#### Windows 批处理脚本
```bash
# 双击运行或在命令行执行
auto_package.bat
```

#### PowerShell 脚本
```powershell
# 在 PowerShell 中执行
.\auto_package.ps1
```

### 方式二：使用 Gradle 命令

#### 打包 Debug 版本
```bash
# Windows
gradlew.bat assembleDebug

# Linux/Mac
./gradlew assembleDebug
```
输出位置: `app/build/outputs/apk/debug/app-debug.apk`

#### 打包 Release 版本
```bash
# Windows
gradlew.bat assembleRelease

# Linux/Mac
./gradlew assembleRelease
```
输出位置: `app/build/outputs/apk/release/app-release-unsigned.apk`

#### 同时打包所有版本
```bash
# Windows
gradlew.bat assemble

# Linux/Mac
./gradlew assemble
```

### 方式三：使用 VS Code 任务

在 VS Code 中按 `Ctrl+Shift+P`，输入 `Tasks: Run Task`，选择 `Build APK`

## 打包选项说明

### 1. Debug 版本
- **用途**: 开发和调试
- **特点**: 
  - 包含调试信息
  - 使用 debug keystore 签名
  - 文件较大
  - 可以直接安装到设备
- **输出**: `app-debug.apk`

### 2. Release 版本
- **用途**: 正式发布
- **特点**: 
  - 移除调试信息
  - 代码经过优化
  - 需要签名才能发布到应用商店
- **输出**: `app-release-unsigned.apk` (未签名) 或 `app-release.apk` (已签名)

## 清理构建

如果遇到构建问题，可以先清理再构建：

```bash
# Windows
gradlew.bat clean
gradlew.bat assembleDebug

# 或一条命令
gradlew.bat clean assembleDebug
```

## Release 版本签名配置

要发布到应用商店，需要对 Release 版本进行签名。

### 1. 生成签名密钥

```bash
keytool -genkey -v -keystore my-release-key.keystore -alias my-key-alias -keyalg RSA -keysize 2048 -validity 10000
```

### 2. 配置签名信息

在 `app/build.gradle` 中添加：

```gradle
android {
    signingConfigs {
        release {
            storeFile file("path/to/my-release-key.keystore")
            storePassword "your-keystore-password"
            keyAlias "my-key-alias"
            keyPassword "your-key-password"
        }
    }
    
    buildTypes {
        release {
            signingConfig signingConfigs.release
            minifyEnabled true
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }
}
```

**注意**: 不要将密钥和密码提交到版本控制系统！

### 3. 使用 gradle.properties（更安全）

在项目根目录创建 `gradle.properties` (不要提交到 Git):

```properties
RELEASE_STORE_FILE=path/to/my-release-key.keystore
RELEASE_STORE_PASSWORD=your-keystore-password
RELEASE_KEY_ALIAS=my-key-alias
RELEASE_KEY_PASSWORD=your-key-password
```

在 `app/build.gradle` 中使用：

```gradle
android {
    signingConfigs {
        release {
            storeFile file(RELEASE_STORE_FILE)
            storePassword RELEASE_STORE_PASSWORD
            keyAlias RELEASE_KEY_ALIAS
            keyPassword RELEASE_KEY_PASSWORD
        }
    }
}
```

## 常见问题

### 1. 构建失败
- 清理项目: `gradlew.bat clean`
- 检查 JDK 版本 (需要 JDK 8 或更高)
- 检查 Android SDK 是否正确安装

### 2. 内存不足
在 `gradle.properties` 中增加内存：
```properties
org.gradle.jvmargs=-Xmx2048m -XX:MaxPermSize=512m
```

### 3. 网络问题
如果 Gradle 下载依赖失败，可以配置国内镜像。在 `build.gradle` 中：

```gradle
allprojects {
    repositories {
        maven { url 'https://maven.aliyun.com/repository/google' }
        maven { url 'https://maven.aliyun.com/repository/public' }
        google()
        mavenCentral()
    }
}
```

## 输出文件说明

### Debug APK
- 位置: `app/build/outputs/apk/debug/app-debug.apk`
- 已签名，可直接安装
- 适合开发测试

### Release APK
- 位置: `app/build/outputs/apk/release/app-release-unsigned.apk` (未签名)
- 位置: `app/build/outputs/apk/release/app-release.apk` (已签名)
- 需要签名才能发布

## 自动化集成

### GitHub Actions 示例

创建 `.github/workflows/build.yml`:

```yaml
name: Android Build

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]

jobs:
  build:
    runs-on: ubuntu-latest
    
    steps:
    - uses: actions/checkout@v3
    
    - name: Set up JDK 11
      uses: actions/setup-java@v3
      with:
        java-version: '11'
        distribution: 'temurin'
    
    - name: Grant execute permission for gradlew
      run: chmod +x gradlew
    
    - name: Build Debug APK
      run: ./gradlew assembleDebug
    
    - name: Upload APK
      uses: actions/upload-artifact@v3
      with:
        name: app-debug
        path: app/build/outputs/apk/debug/app-debug.apk
```

## 版本管理

在 `app/build.gradle` 中管理版本：

```gradle
android {
    defaultConfig {
        applicationId "com.example.hinorthstar"
        versionCode 1      // 每次发布递增
        versionName "1.0"  // 显示给用户的版本号
    }
}
```

## 资源

- [Android 官方文档 - 构建应用](https://developer.android.com/studio/build)
- [Gradle 用户指南](https://docs.gradle.org/current/userguide/userguide.html)
- [Android 应用签名](https://developer.android.com/studio/publish/app-signing)
