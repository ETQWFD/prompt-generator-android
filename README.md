# 提示语生成器 · Prompt Generator for Android

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.22-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-2024.02-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

> 一款原生 Android 的 AI 提示语工作台：生成、优化、翻译、反推、正推、识图，一个应用全部完成。

「提示语生成器」使用 **Kotlin + Jetpack Compose + MVVM** 开发，接入豆包 / 火山方舟大模型。界面遵循 iOS 原生设计语言：圆角卡片、毛玻璃层次、SF Symbols 风格图标、分组列表、原生 Alert / ActionSheet / Toast / ProgressView 交互，同时完整适配 Android 深色模式与手机 / 平板尺寸。

## 下载

- **Release APK**：前往 [GitHub Releases](https://github.com/ETQWFD/prompt-generator-android/releases) 下载 `PromptGenerator-1.1.0-Android.apk`。
- 最低系统：Android 8.0（API 26）。
- 安装包已使用项目 release keystore 签名，可直接侧载安装。
- 首次使用请进入「我的 → 设置 → API Key」填写自己的火山方舟密钥。

> 应用不内置、不收集、不上传任何 API Key。密钥通过 Android Keystore AES-256-GCM 加密后仅保存在本机。

## 功能

### 1. AI 生成提示语
输入一句需求，选择文生图 / 图生图 / 视频 / 文案与风格，模型以 SSE 流式返回，逐字呈现。输出自动保存到历史记录，可一键复制或调用系统分享。

### 2. 提示语优化（重点）
在保留原意的前提下，从画质、细节、构图、光影、风格统一等方向增强提示语。应用会按画面类型自动补充负面提示词，降低畸形人物、肢体崩坏、画面扭曲的概率。优化页提供原文 / 优化文对比、负面词单独复制与完整组合复制。

### 3. 图片扫描识别
从相册选择或调用系统相机拍照，图片经压缩、EXIF 方向修正后以 Base64 发送给多模态模型，自动拆解为「画面描述 / 提示词 / 负面提示词」三段，并保存为可复用记录。

### 4. 中英互译
中文提示语译为英文、英文提示语译为中文，保留专业术语、权重符号、换行与结构化格式。支持流式输出与方向互换。

### 5. 反推理 / 正推理
- 反推理：描述你想要的画面或效果，反推出能生成该结果的提示语。
- 正推理：输入现有提示语，正向推导可能的画面结果，帮助预判效果。
- 两种模式均会自动提取负面提示词并保存历史。

### 6. 提示语百宝箱
内置 **23 个分类、123 条模板、24 条生图技巧**，覆盖 IT 编程、AI、写作辅助、报告、英语翻译、职场、金融、自媒体、摄影、插画、电商等场景。模板离线可用，点开即可复制或送入生成页。

### 7. 历史记录
所有生成、优化、翻译、推理、识图结果本地持久化，支持关键词搜索、仅看收藏、收藏切换、删除、清空、详情查看、复制与分享。最多保留 1200 条，收藏记录优先保留。

### 8. 外部生图 API（1.1.0）
不经过任何第三方中转，直接请求你填写的 HTTP 端点。支持四种协议：

| 协议 | 请求方式 | 适用服务 |
| --- | --- | --- |
| OpenAI 兼容 | `POST /images/generations` | OpenAI、Azure OpenAI、兼容网关 |
| Nightmare | 通用 JSON：prompt / negative_prompt / width / height / model | Nightmare 风格接口或自建服务 |
| SD WebUI | `POST /sdapi/v1/txt2img` | Stable Diffusion WebUI、本地生图服务 |
| 自定义 JSON | 请求体模板 + 响应字段路径 | 任意返回 URL / base64 的 JSON API |

- 接口地址、API Key、模型、尺寸均可在设置页填写，Key 同样使用 Keystore 加密。
- 自定义模板支持 `{{prompt}}`、`{{negative_prompt}}`、`{{width}}`、`{{height}}`、`{{model}}` 占位。
- 响应支持 `data.0.url`、`data.0.b64_json`、`images.0`、`output.0` 等路径，也兼容纯 base64 或 `data:image/...;base64,`。
- 生成结果支持复制链接、打开原图、分享提示词，并自动保存到历史记录。
- 为兼容本地 Nightmare / SD WebUI，应用允许 HTTP 明文端点；公网接口建议使用 HTTPS。

### 10. 图片调用软件与 Nightmare 连接（1.2.0）
我的 → **图片调用软件**：豆包 / 夸克两枚原生卡片，真实读取 `PackageManager` 判断是否安装；未安装跳应用商店，已安装直接拉起，确认后自动刷新额度面板。

- 今日额度展示剩余图片 / 视频，来源有两条：你自己搭建的 HTTP 额度接口（可配地址、密钥与字段路径，如 `data.remaining.images`），或手动记录（按自然日自动重置）。
- 豆包、夸克官方客户端不开放账号额度接口，Android 也无法跨应用读取数据，因此额度不会显示成官方数字，应用也不做任何伪造。

我的 → **Nightmare 连接**：包名可改、安装检测、直接打开、HTTP 端点测试，以及把当前提示语一键投递给 NERT（`ACTION_SEND` + `nightmare://prompt`，失败回退系统分享面板）。

### 12. 应用内登录取 Cookie 与 Nightmare 本地 API（1.3.0）
- **登录即取**：我的 → 图片调用软件 →「打开豆包 / 夸克登录页，自动获取」，WebView 里登录一次，点「已登录，导入 Cookie」即可，不需要抓包工具。
- **Nightmare**：默认 `http://127.0.0.1:8820`，包名 `com.abrah.nightmare`（Play 版 `.play`）。在 Nightmare 的 Settings → Advanced → API 打开监听，把 token 填进来，可测活、列模型、看进度、出图、取消。

### 11. 官方同源额度读取（1.2.1）
豆包 / 夸克客户端内部就是带登录 Cookie 请求自家 HTTP 接口。应用复刻同一套调用：

1. 浏览器登录 `www.doubao.com` 或 `ai.quark.cn`，开发者工具 Network 里复制任意请求的整段 `Cookie`。
2. 我的 → 图片调用软件 → 官方账号接口，粘贴 Cookie，点「用官方接口读取额度」。
3. 应用按顺序探测内置候选端点（可自行增删、可加额外请求头），日志逐条给出 HTTP 码。
4. 命中后记住端点与字段路径，之后「刷新额度」只发一条请求。

Cookie 走本机 Keystore 加密；端点随官方版本变化时，直接在页面上改地址即可，不必等新版。拿不到数据时显示 `--` 并给出原因，不伪造数字。

### 9. 设置与自动更新
- API Key 加密保存、连接测试、Base URL 与模型 / 接入点 ID 自定义。
- 深浅色模式、跟随系统外观。
- GitHub Releases 自动检查更新，启动后静默检查，也可手动触发；发现新版本弹出原生 Alert 并提供下载入口。
- 清空历史、清理缓存。

## 界面截图

> 以下为界面预览占位。真机截图会在完成设备验证后补充到 `docs/screenshots/`。

| 生成页 | 优化页 | 识图页 |
| --- | --- | --- |
| ![Generate](docs/screenshots/01-generate.png) | ![Optimize](docs/screenshots/02-optimize-compare.png) | ![Image](docs/screenshots/03-image.png) |

| 百宝箱（深色） | 历史（深色） | 我的 |
| --- | --- | --- |
| ![Templates](docs/screenshots/09-templates-dark.png) | ![History](docs/screenshots/08-history-dark.png) | ![Profile](docs/screenshots/05-profile.png) |

v1.2.0 新增页面：

| 图片调用软件 | 今日额度 | Nightmare 连接 |
| --- | --- | --- |
| ![Image App](docs/screenshots/v120-image-app.png) | ![Quota](docs/screenshots/v120-quota.png) | ![Nightmare](docs/screenshots/v120-nightmare.png) |

v1.2.1 官方同源额度接口：

| 官方接口 |
| --- |
| ![Official](docs/screenshots/v121-official.png) |

v1.3.0 登录取 Cookie 与 Nightmare：

| 应用内登录 | Nightmare 连接 |
| --- | --- |
| ![Login](docs/screenshots/v130-login.png) | ![Nightmare](docs/screenshots/v130-nightmare.png) |

外部生图与接口配置：

| 外部生图 | 接口配置 |
| --- | --- |
| ![External Image](docs/screenshots/10-external-image.png) | ![External Config](docs/screenshots/11-external-config.png) |

应用图标：

![App Icon](docs/icon.png)

## 火山方舟 API 配置

1. 登录 [火山方舟控制台](https://console.volcengine.com/ark)，开通模型服务。
2. 在「API Key 管理」创建密钥。
3. 在「在线推理 / 推理接入点」创建接入点，获得 `ep-xxxxxxxx` 形式的接入点 ID；部分新模型也支持直接使用模型 ID。
4. 打开应用「我的 → 设置」：
   - **API Key**：粘贴方舟 API Key。
   - **Base URL**：默认 `https://ark.cn-beijing.volces.com/api/v3`，一般无需修改。
   - **默认模型**：可选择内置文本 / 视觉模型，也可在「自定义模型 / 接入点 ID」中填写 `ep-...`。
   - 点击「测试连接」验证配置。
5. 返回首页即可生成。未配置 Key 时，生成与优化会使用离线模板兜底，识图 / 翻译 / 推理会提示先配置。

### 默认模型

| 用途 | 模型 ID |
| --- | --- |
| 通用生成 / 优化 | `doubao-seed-1-6-250615` |
| 识图 / 多模态 | `doubao-seed-1-6-flash-250615` |
| 翻译 / 推理（快速） | `doubao-1-5-pro-32k-250115` |

> 模型与接入点能力以火山方舟控制台为准。若接口返回模型不存在，请填写自己账号下已开通的接入点 ID。

## 外部生图接口配置

进入「工具 → 外部生图 API」或「我的 → 设置 → 外部生图 API」：

1. 选择协议类型：OpenAI 兼容 / Nightmare / SD WebUI / 自定义 JSON。
2. 填写完整端点地址，例如：
   - OpenAI：`https://api.openai.com/v1/images/generations`
   - SD WebUI：`http://127.0.0.1:7860/sdapi/v1/txt2img`
   - Nightmare：填写服务商提供的完整生成端点
3. 按需填写 API Key、模型名与尺寸。
4. 选择「自定义 JSON」时，填写请求体模板与图片字段路径。
5. 保存后回到外部生图页输入描述，点击「调用外部接口生成」。

> 外部接口的计费、内容审核与图片版权由对应服务商负责。应用只负责发送请求、解析结果与展示图片。

## 第三方中转与外部生图

- 设置页「接口线路」可一键切换 **火山方舟 / OpenAI / 中转**，也可手动填写任意 OpenAI 兼容地址。
- 地址支持三种写法：`https://host`、`https://host/v1`、`https://host/v1/chat/completions`，应用会自动规范化。
- 部分中转忽略 `stream=true` 返回整段 JSON，客户端会自动识别并一次性输出。
- 「工具 → 外部生图」支持 OpenAI Images、Nightmare 通用 JSON、SD WebUI、自定义请求模板四种协议。
- 「发送到 Nightmare」可把提示语与负面词直投 NERT/Nightmare 应用，未安装时回退系统分享面板。

## 构建

环境要求：
- JDK 17
- Android SDK Platform 35
- Build Tools 35.0.0
- Gradle 8.7（仓库自带 Wrapper）

```bash
git clone https://github.com/ETQWFD/prompt-generator-android.git
cd prompt-generator-android

# 写入 SDK 路径（不要提交此文件）
echo "sdk.dir=$ANDROID_HOME" > local.properties

./gradlew :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

正式 Release：

```bash
./gradlew :app:assembleRelease
# 使用自己的 keystore 签名 app-release-unsigned.apk
apksigner sign --ks your.jks --out PromptGenerator-release.apk \
  app/build/outputs/apk/release/app-release-unsigned.apk
```

## 项目结构

```text
PromptGeneratorAndroid/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── assets/templates.json          # 23 分类 / 123 模板 / 24 技巧
│       ├── java/com/etqwfd/promptgenerator/
│       │   ├── PromptApp.kt               # Application
│       │   ├── AppContainer.kt            # 依赖容器 + ViewModelFactory
│       │   ├── MainActivity.kt            # edge-to-edge、主题、根导航
│       │   ├── data/                      # 模型、设置、历史、模板、Keystore
│       │   ├── network/ArkClient.kt       # 火山方舟 SSE / 多模态 / 重试
│       │   ├── network/ExternalImageClient.kt # OpenAI / Nightmare / A1111 / 自定义生图
│       │   ├── core/PromptEngine.kt       # 系统提示词、离线兜底、结果解析
│       │   ├── core/UpdateChecker.kt      # GitHub Releases + SemVer
│       │   ├── util/                      # 图片处理、剪贴板、分享、日期
│       │   ├── ui/theme/                  # iOS 调色板与 Material 主题
│       │   ├── ui/components/             # 原生风格组件库（无第三方 UI）
│       │   ├── ui/screens/                # 生成 / 优化 / 识图 / 外部生图 / 工具 / 历史 / 设置
│       │   └── viewmodel/                 # 8 个 ViewModel
│       └── res/                           # 主题、FileProvider、启动图标
├── gradle/wrapper/
├── docs/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── CHANGELOG.md
├── CONTRIBUTING.md
└── LICENSE
```

## 架构说明

- **MVVM**：`Screen` 只消费 `UiState`，`ViewModel` 持有 `StateFlow` 并调用仓库 / 网络层，`AppContainer` 手动依赖注入。
- **流式请求**：OkHttp `Call` + 协程 `callbackFlow` 读取 SSE；页面离开或切换模式时取消 Job，并取消底层 Call，避免旧结果回写。
- **错误处理**：连接超时 20 秒、读取超时 90 秒；最多 3 次指数退避重试；HTTP 401 / 403 / 429 / 5xx 与网络异常均有中文提示。
- **本地存储**：历史记录写入 `filesDir/history.json`，临时文件 + 原子重命名，避免写坏；设置使用 SharedPreferences；API Key 使用 Android Keystore。
- **无第三方 UI 库**：仅 AndroidX / Compose 官方组件；所有 Alert、ActionSheet、Toast、加载、输入框、开关均为项目内原生风格实现。
- **切换性能**：底部标签不再使用 Crossfade 同时绘制新旧两页，改用 `SaveableStateHolder` 即时切换并保留滚动/输入状态；根导航转场缩短到 160–220ms，减少掉帧与延迟感。
- **自动更新**：请求 `https://api.github.com/repos/ETQWFD/prompt-generator-android/releases/latest`，解析 `tag_name` 并按 SemVer 比较；24 小时内不重复自动检查，手动检查不受限。

## 隐私与安全

- 不收集任何分析数据，不接入广告 SDK，不申请通讯录 / 位置 / 存储权限。
- 网络请求仅发往用户配置的火山方舟 Base URL 与 GitHub Releases API。
- API Key 通过 Android Keystore 生成的不可导出 AES-256-GCM 密钥加密，SharedPreferences 仅保存密文。
- 相册图片通过系统 Photo Picker / 相机 Intent 获取，应用仅处理用户主动选择的单张图片。
- 历史记录仅保存在应用私有目录，卸载即清除。

## 自动更新

启动 2.6 秒后静默请求 GitHub Releases；设置页「检查更新」可手动触发。新版本通过原生 Alert 展示版本号与更新说明，按钮跳转 Release 页面。版本比较严格遵循 SemVer，支持 `v` 前缀与预发布版本。

发布新版本时：
1. 修改 `app/build.gradle.kts` 中 `versionCode` 与 `versionName`。
2. 构建并签名 APK。
3. 在 GitHub 创建 `vX.Y.Z` Release，上传 APK。
4. 客户端即可检测到更新。

## 相关仓库

- iOS / macOS SwiftUI 版：[ETQWFD/prompt-generator](https://github.com/ETQWFD/prompt-generator)
- Android 版：[ETQWFD/prompt-generator-android](https://github.com/ETQWFD/prompt-generator-android)

## 许可证

[MIT License](LICENSE) © 2026 龙腾OS (ETQWFD)

---

# Prompt Generator for Android

A native Android AI prompt workbench built with **Kotlin, Jetpack Compose and MVVM**. It connects to Doubao / Volcengine Ark and covers prompt generation, optimization, Chinese-English translation, reverse/forward reasoning, and image-to-prompt.

The UI follows Apple's Human Interface Guidelines while remaining a fully native Android app: rounded cards, translucent surfaces, SF Symbols-style icons, segmented controls, native alerts, bottom sheets, toasts and progress indicators. Dark mode and phone/tablet layouts are supported.

## Highlights

- **Streaming generation** over SSE with typewriter output and cancellation-safe state.
- **Prompt optimizer** that preserves semantics, enriches detail/lighting/composition, and appends negative prompts to reduce distorted anatomy.
- **Vision**: gallery or camera image → compressed Base64 → multimodal model → description / prompt / negative prompt.
- **Bilingual translation** preserving technical terms and formatting.
- **Reverse & forward reasoning** for image prompts.
- **Template library**: 23 categories, 123 templates, 24 image-generation tips, available offline.
- **History** with search, favorites, deletion and sharing, persisted as atomic JSON.
- **Security**: API key encrypted with an Android Keystore AES-256-GCM key.
- **Auto update** via GitHub Releases API and SemVer comparison.

## API setup

1. Create a Volcengine Ark API key and an inference endpoint (`ep-...`) in the console.
2. Open **Profile → Settings**, paste the API key.
3. Keep the default Base URL `https://ark.cn-beijing.volces.com/api/v3`, or use your own gateway.
4. Select a built-in model or enter your endpoint ID under “Custom model / endpoint ID”.
5. Tap “Test connection”.

No API key is bundled. Without a key, generation/optimization fall back to offline templates; vision, translation and reasoning require an online model.

## Build

```bash
./gradlew :app:assembleDebug
```

Requires JDK 17, Android SDK 35 and Build Tools 35.0.0.

## License

MIT © 2026 龙腾OS (ETQWFD)
