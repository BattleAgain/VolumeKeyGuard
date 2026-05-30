# 音量键守卫 / Volume Key Guard

面向实体音量键损坏、误触、连点、长按连发场景的 Android 小工具。

## 功能

- 禁用损坏的实体 `Volume Up` / `Volume Down` 按键。
- 系统设置、快捷面板和软件内音量仍可正常调节。
- 无障碍服务开启后自动接管实体音量键。
- 悬浮窗权限授权后自动开启悬浮窗保活。
- 实体音量键被拦截时，悬浮窗会轻微闪烁反馈。
- 针对坏键高频抖动做了节流和低耗动画优化。
- 目标兼容 Android 6-16；Android 6-11 属于特殊向下兼容构建，主线正常版仍面向 Android 12-16 / MagicOS。

## 下载

- Cloudflare 下载页：<https://volume.tmlgbd.cc.cd/>
- 主域备用下载页：<https://tmlgbd.cc.cd/volume>
- GitHub Release：见本仓库 Releases。
- 国内备用下载：<https://yh.cloudpix.cn/s/vegU0X>

当前 Android 6-16 兼容版 APK：`releases/VolumeKeyGuard_1.0.7_android-6-16.apk`

```text
versionName: 1.0.7
versionCode: 7
SHA256: cdc0104c61a13a19aad4bcf082b61273226926bb133abbc46f7742c3d5b0023b
```

主线 Android 12-16 正常版 APK：`releases/VolumeKeyGuard_1.0.7.apk`

```text
versionName: 1.0.7
versionCode: 7
SHA256: 7ce8e87a65cbad4e48e6d3f50347dd821eed0fa18a782e7d1f4e7d6072d6d4a7
```

## 使用说明

1. 安装 APK。
2. 打开 App。
3. 授予悬浮窗权限，App 会自动开启悬浮窗保活。
4. 开启“音量键守卫”无障碍服务，App 会自动接管实体音量键。
5. 如需更稳的后台存活，可点“请求忽略电池优化”，并在 MagicOS 多任务界面锁定应用。

## 技术实现

- `AccessibilityService` + `flagRequestFilterKeyEvents` 拦截硬件音量键。
- 前台服务 + `TYPE_APPLICATION_OVERLAY` 显示小型可拖动悬浮窗。
- 坏键高频场景下，按键反馈最多每 2 秒触发一次。
- 悬浮窗反馈使用硬件层纯 alpha 动画，避免高频 scale/GPU 负担。
- 不使用网络权限，不上传任何数据。

## 构建

需要 Android Gradle Plugin 和 Android SDK：

```sh
gradle assembleDebug
```

## 权限说明

- `BIND_ACCESSIBILITY_SERVICE`：用于拦截实体音量键，需要用户手动开启无障碍服务。
- `SYSTEM_ALERT_WINDOW`：用于显示可拖动悬浮窗。
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE`：用于悬浮窗保活。
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`：用于请求系统忽略电池优化。
- `POST_NOTIFICATIONS`：Android 13+ 前台服务通知。

## License

MIT
