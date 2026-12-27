# 选餐困难症

用 Kotlin 和 Jetpack Compose 开发的中文离线选餐转盘。支持 Android 8.0（API 26）及以上，自动适应系统深色模式。无需登录，无广告，无网络权限。

## 使用方法

- **转盘**　点击「筛选」按餐次、菜系、预算上限（取价格区间最高价）和可接受辣度筛选，可只转收藏或避开今天和前两天已确认的菜品。
- **抽选**　每轮从全部符合条件的菜品等概率随机取最多 8 道并随机选出一道，转盘减速到顶部指针。点击「再转一次」重新抽选，「换一个」会在当前转盘页面暂时排除本次结果，可点恢复按钮撤销。仅剩一道时无法再换。
- **菜单与收藏**　44 道内置菜品分为中餐、西餐、日韩、小吃、轻食和饮品甜点。价格和热量均为单人份估算。点击星标收藏，在菜单中可添加、编辑或删除自定义菜品。
- **每日推荐**　根据设备本地日期，从内置菜单独立选出一道菜，当天保持一致。
- **足迹**　点击「就它了」记录用餐时间和菜品快照，查看最常吃的菜和各类别占比。删除自定义菜品会保留过去的用餐记录。
- **本地数据**　使用 SharedPreferences 保存历史、收藏、自定义菜品和避重复开关。清除应用数据或卸载会删除这些记录。

## 本地构建

用 Android Studio Ladybug 或兼容版本打开项目根目录，配置 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0。首次同步需联网下载依赖。在 Android Studio 选择 app 运行，或在项目根目录执行：

```sh
./gradlew assembleDebug
```

Windows 使用 `gradlew.bat assembleDebug`。项目自带 Gradle 8.9 Wrapper，使用 AGP 8.7.3 和 Kotlin 2.0.21。生成的调试签名安装包位于 `app/build/outputs/apk/debug/app-debug.apk`。连接已启用 USB 调试的手机后可执行：

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## GitHub Actions

推送代码或在 Actions 中手动运行 Android Debug APK。构建成功后，从该次运行的 Artifacts 下载 meal-wheel-debug 并解压安装。不同环境的调试签名可能不同，覆盖安装需要相同签名。
