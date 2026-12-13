# 贡献指南 · Contributing

感谢你愿意为「提示语生成器」贡献代码、文档或灵感。

## 开发环境
- JDK 17
- Android Studio Ladybug 或更新版本
- Android SDK Platform 35、Build Tools 35.0.0
- Gradle 8.7（仓库已包含 Wrapper，无需单独安装）

## 本地构建
```bash
git clone https://github.com/ETQWFD/prompt-generator-android.git
cd prompt-generator-android
./gradlew :app:assembleDebug
```
产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 提交规范
使用 Conventional Commits，例如：
- `feat: 增加提示语收藏分组`
- `fix: 修复流式输出中断后状态未复位`
- `docs: 补充火山方舟接入点配置说明`

## Pull Request
1. 从 `main` 创建功能分支：`git checkout -b feat/your-feature`。
2. 保持改动聚焦，避免混入格式化无关文件。
3. 确保 `./gradlew :app:assembleDebug` 通过。
4. 在 PR 描述中说明动机、实现方式、测试方式与截图（如涉及 UI）。
5. 不要提交 API Key、签名密钥、`local.properties` 或个人数据。

## 代码约定
- 使用 Kotlin 官方代码风格，4 空格缩进。
- 保持 MVVM 分层：`ui/screens` 只负责界面，`viewmodel` 负责状态，`data`/`network` 负责数据。
- 禁止引入第三方 UI 组件库；弹窗、Toast、加载必须保持原生或项目内 iOS 风格组件。
- 网络请求必须处理超时、取消与错误；禁止在主线程执行阻塞 IO。
- 避免 `!!` 强制解包；可空值使用安全调用或显式错误分支。
- 新增用户可见文案请写入 `strings.xml` 或与现有中文风格保持一致。

## 安全问题
发现密钥泄露、任意文件读写、明文存储等安全问题，请不要公开提交 Issue，直接通过 GitHub 私信或仓库 Security 页面报告。

## 许可证
提交贡献即表示同意以 MIT License 授权本项目使用你的贡献。
