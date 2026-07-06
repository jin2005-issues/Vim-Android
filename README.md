# 📱 Vim Android App

从源代码交叉编译的完整版 Vim 编辑器 for Android (ARM64)

## 📋 版本信息

- **Vim 版本**: 9.0.2000
- **APK 版本**: 1.0
- **最低 Android**: API 21 (Android 5.0+)
- **架构**: ARM64 (aarch64)

## ✨ 功能特性

- ✅ Vim9 脚本支持
- ✅ 多字节/Unicode 支持
- ✅ 内置终端
- ✅ Cscope 集成
- ✅ 差异比较 (diff)
- ✅ 代码折叠 (folding)
- ✅ 拼写检查 (spell)
- ✅ 文本对象 (textobj)
- ✅ 虚拟编辑 (virtualedit)
- ✅ 持久撤销 (persistent_undo)
- ✅ 200+ 语法高亮

## 📦 下载 APK

### Release 页面
直接下载 APK: [vim-android-arm64.apk](https://github.com/jin2005-issues/vim-android-app/releases)

### 命令行安装
```bash
# 连接设备后
adb install vim-android-arm64.apk
```

## 🔧 编译

### 环境要求
- Android NDK r26d
- Gradle 7.5+
- Java JDK 17+
- Android SDK (API 34)

### 编译步骤
```bash
# 1. 安装依赖
apt install openjdk-17-jdk unzip curl git

# 2. 下载 Android NDK
cd /opt
curl -L -o android-ndk.zip "https://dl.google.com/android/repository/android-ndk-r26d-linux.zip"
unzip -q android-ndk.zip

# 3. 设置环境
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export ANDROID_HOME=/path/to/android-sdk
export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin

# 4. 编译项目
cd vim-android-app
./gradlew assembleDebug

# 5. APK 输出位置
# app/build/outputs/apk/debug/app-debug.apk
```

## 📁 项目结构

```
vim-android-app/
├── app/
│   ├── src/main/
│   │   ├── java/           # Android 应用代码
│   │   ├── assets/         # vim 二进制和运行时
│   │   │   ├── vim         # ARM64 vim 可执行文件
│   │   │   ├── libtermcap.so
│   │   │   └── runtime/    # vim 运行时文件
│   │   └── res/            # Android 资源
│   └── build.gradle
├── build.gradle
├── settings.gradle
└── gradle.properties
```

## 🔒 权限

- `INTERNET` - 网络访问
- `READ/WRITE_EXTERNAL_STORAGE` - 文件访问 (API < 29)

## 📝 许可证

Vim 遵循 [Vim License](https://github.com/vim/vim/blob/master/LICENSE)

Android 包装代码遵循 MIT License。

## 🙏 致谢

- [Vim 源码](https://github.com/vim/vim) - Bram Moolenaar 和所有贡献者
- [Android NDK](https://developer.android.com/ndk) - Google
