# 更新日志 · Changelog

本项目遵循 [语义化版本 SemVer](https://semver.org/lang/zh-CN/)。

## [1.1.0] - 2026-12-14

### 新增
- 外部生图 API：直连 OpenAI 兼容、Nightmare 通用 JSON、SD WebUI txt2img 与自定义 JSON 四种协议。
- 外部接口配置：端点、加密 API Key、模型、尺寸、自定义请求体与响应字段路径。
- 外部生图页面：生成、预览、复制链接、打开原图、分享提示词、自动保存历史。
- 允许 HTTP 明文端点，兼容本地 Nightmare / SD WebUI。

### 优化
- 修复底部标签切换卡顿：移除 Crossfade 双页同时绘制，改用 `SaveableStateHolder` 保留页面状态并即时切换。
- 根导航转场由 320ms 缩短到 160–220ms，降低转场延迟。
- 修复 API 地址输入框长 URL 被截断的问题。
- 外部生图尺寸按钮改为 2×2 布局，避免 `1024x1024` 文字被裁切。

## [1.1.1] - 2026-12-14

### 修复
- 第三方中转线路无法使用：现在支持只填域名、`/v1` 根路径或完整 `/chat/completions` 地址，自动规范化。
- 部分中转忽略 `stream=true` 直接返回整段 JSON，新增非流式兜底解析，不再空白失败。
- 设置页新增「接口线路」一键预设：火山方舟 / OpenAI / 中转，自动填入地址与模型。
- 底部标签切换卡顿：改用 Pager 预组合相邻页面，切换时复用已组合内容，去掉整页重建。

### 新增
- 外部生图接口支持 Nightmare 通用 JSON、OpenAI Images、SD WebUI、自定义请求模板。
- 「发送到 Nightmare」桥接：优先直投已安装的 Nightmare/NERT 应用，未安装时走系统分享面板，附带 `prompt` 与 `negative_prompt` 字段。

## [1.0.0] - 2026-12-14

### 新增
- 原生 Android 版本，Kotlin + Jetpack Compose + MVVM 架构。
- 豆包 / 火山方舟大模型接入，支持 SSE 流式打字机输出与超时自动重试。
- 提示语生成：文生图、图生图、视频、文案四种类型，七种风格。
- 提示语优化：画质、细节、构图、光影、风格统一等方向，自动补充 negative prompt。
- 图片识图：相册选图或系统相机拍照，多模态视觉模型反推画面与提示语。
- 中英互译、反推理、正推理三项工具。
- 提示语百宝箱：23 个分类、123 条模板、24 条生图技巧，内置离线可用。
- 历史记录：本地 JSON 持久化、搜索、收藏、删除、详情与分享。
- 设置：API Key 使用 Android Keystore AES-256-GCM 加密、模型与 Base URL 自定义、深浅色、缓存清理。
- GitHub Releases 自动更新检查，SemVer 版本比较，原生 Alert 提示。
- 自适应深色模式、iOS 风格圆角卡片 / 毛玻璃 / 分段控件 / Toast / ActionSheet。
- 适配 Android 8.0 及以上，手机与平板多尺寸布局。

### 已知说明
- 需用户自备火山方舟 API Key，应用不内置任何密钥。
- 未配置 API Key 时，生成与优化可使用离线增强模板；识图、翻译与推理需要在线模型。
