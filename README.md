# 一隅 Nook

Material Design 3 Expressive 风格 Android 小组件集合（7 个组件 + 应用内配置）。
设计依据见 [Design/DESIGN.md](Design/DESIGN.md)，视觉稿见 [Design/design.html](Design/design.html)。

## 构建

```powershell
.\build.ps1 :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

`build.ps1` 会自动指向本机已有的 JDK 17 与 Android SDK（`local.properties` 中的 `sdk.dir`）。

## 安装

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## 需要手动授权的系统能力

| 组件 | 权限 | 入口 |
| --- | --- | --- |
| 媒体 | 通知使用权 | 应用内「媒体」组件提示处，或 系统设置 → 通知使用权 |
| 日程 | 日历读取 | 应用内「日程」组件提示处 |
| 时钟 | 精确闹钟（分钟对齐刷新） | 系统设置 → 特殊应用权限 → 闹钟和提醒 |

## 结构

- `design/` — M3 色彩角色（壁纸动态取色 + 品牌回退）、15 级字阶、圆角与动效 token
- `data/` — DataStore 配置、Keystore 加密 Key、天气三源、RSS/Atom、日历、MediaSession、闹钟、电池
- `widget/` — 7 个 Glance 组件（`SizeMode.Exact` 响应式）、剪影与通用容器
- `config/` — 组件首次配置与长按二次修改
- `ui/` — 组件库 / 数据源 / 外观三个页面
- `refresh/` — 分钟对齐时钟广播、周期刷新 Worker、系统事件接收器
