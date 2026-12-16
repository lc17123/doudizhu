# 单机斗地主（Android）

[![Android CI](https://github.com/lc17123/doudizhu/actions/workflows/android.yml/badge.svg)](https://github.com/lc17123/doudizhu/actions/workflows/android.yml)

纯本地单机斗地主，1 名玩家 + 2 名电脑。Kotlin + Jetpack Compose，无网络、无广告、无第三方 SDK。

## 界面

| 发牌 · 叫地主 | 抢地主 | 玩家出牌回合 |
| :---: | :---: | :---: |
| ![发牌](docs/screenshots/01-table.png) | ![抢地主](docs/screenshots/02-bidding.png) | ![我的回合](docs/screenshots/03-my-turn.png) |

| 出牌阶段 | 结算 |
| :---: | :---: |
| ![出牌](docs/screenshots/04-playing.png) | ![结算](docs/screenshots/05-result.png) |

截图来自工程内的离屏渲染测试（Robolectric + `@GraphicsMode(NATIVE)`），运行 `./gradlew testDebugUnitTest` 后会重新生成到 `app/build/screenshots/`，不需要真机或模拟器。

## 功能

- 横屏牌桌：左右各一名电脑，中间桌面，底部手牌，竖屏锁定关闭
- 54 张标准牌，三人各 17 张，3 张底牌
- 叫地主：发牌时随机指定一张明牌，持有者先叫；叫地主后其他人可依次抢地主，每叫 / 抢一次倍数翻倍（1 → 2 → 4 → 8 → 16 封顶），连续两家不抢即定地主；三家都不叫自动重新发牌
- 完整牌型判定：单张 / 对子 / 三张 / 三带一 / 三带二 / 顺子 / 连对 / 飞机（带单、带对）/ 四带二 / 四带两对 / 炸弹 / 王炸
- 出牌校验：必须同牌型同长度且点数更大，炸弹压任意非炸弹，王炸最大
- 电脑 AI：叫地主按牌力评分；出牌优先走小牌、能一手走完就走完、队友快出完时不压、对手只剩一张时用对子封锁
- 扑克牌面：白底圆角，左上角点数 + 花色，中间一个大花色（A~10），J/Q/K 中央大字母 + 花色，王炸竖排「大王/小王」；底牌在叫地主阶段以牌背示意，定地主后收起
- 界面风格：仿欢乐斗地主——深绿渐变桌布 + 金色内框、圆形卡通头像（金色圆环，右下角身份徽章：地主金冠 / 农民草帽，回合中绿色高亮）、红色菱形花纹牌背、金色渐变主按钮与深绿次按钮、倍数胶囊、状态与出手气泡
- 手牌排布：大牌在左、小牌在右，右手侧更容易点到小牌；操作按钮从右往左排列（最常用的在右侧）
- 出牌区按手牌张数自适应放大（≤6 张 62×88dp）
- 倍数：叫 / 抢地主每次翻倍（封顶 16 倍），牌局中每出一次炸弹或王炸再翻倍；分数按倍数结算
- 分数：地主 ±2×倍数，两个农民 ∓1×倍数；三方累计分用 SharedPreferences 持久化，结算弹窗可清零
- 结算：亮出所有未出完手牌（含电脑剩余牌）、本局倍数、分数变化与累计分；提供「再来一局 / 清零积分 / 保存并退出」
- 重新发牌、再来一局

## 工程结构

```
app/src/main/java/com/lc/doudizhu/
├── MainActivity.kt          # 入口，AI 行动驱动
├── GameController.kt        # UI 状态 + 玩家操作 + AI 调度
├── engine/
│   ├── Card.kt              # 牌与牌堆（rank 3..17）
│   ├── Rules.kt             # 牌型解析与大小比较（纯函数，可单测）
│   ├── GameEngine.kt        # 发牌 / 叫地主 / 出牌 / 轮转 / 胜负
│   └── AiPlayer.kt          # 叫地主评分、首出选择、跟牌枚举
└── ui/GameScreen.kt         # Compose 牌桌
```

引擎层不依赖 Android，可独立测试。

## 构建

**环境要求**

- JDK 17（`java -version` 需为 17；AGP 8.5 不支持更高版本的 JDK 编译 target）
- Android SDK：`platforms;android-34`、`build-tools;34.0.0`
- 告知 Gradle SDK 位置，二选一（后者优先）：
  - 环境变量 `ANDROID_HOME`
  - 工程根目录的 `local.properties` 写入 `sdk.dir=<你的 Android SDK 路径>`（该文件已在 `.gitignore` 中，不会提交）

**常用命令**

```bash
./gradlew assembleDebug        # 产物 app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # 29 个单元测试
./gradlew testDebugUnitTest --tests "com.lc.doudizhu.ScreenshotTest"   # 只重出界面截图
```

**首次构建说明**

- 首次执行 `./gradlew` 会按 `gradle/wrapper/gradle-wrapper.properties` 里的地址下载 Gradle 8.7（当前指向腾讯云镜像，境外网络可自行改为 `https://services.gradle.org/distributions/gradle-8.7-bin.zip`）
- 依赖仓库在 `settings.gradle.kts` 中配置为「阿里云镜像优先，`google()` / `mavenCentral()` 兜底」，国内、海外都能拉到
- Robolectric 首次跑测试会额外下载 `android-all` 运行时，属正常现象

## 测试

| 测试类 | 用例数 | 覆盖 |
| :--- | ---: | :--- |
| `engine.RulesTest` | 9 | 牌型识别、大小比较、炸弹与王炸优先级 |
| `engine.GameEngineTest` | 10 | 发牌、叫地主流程、出牌轮转、胜负判定 |
| `AppSmokeTest` | 2 | Activity 启动与首帧渲染 |
| `ScoreAndFlowTest` | 3 | 分数结算、累计积分持久化 |
| `ScreenshotTest` | 5 | 离屏渲染五个界面状态（产物即上面的截图） |

## 持续集成

`.github/workflows/android.yml`：推送到 `main` 或提交 PR 时自动执行

1. `gradle testDebugUnitTest` —— 29 个单元测试
2. `gradle assembleDebug` —— 构建 debug APK
3. 上传 `doudizhu-debug-apk` artifact（Actions 页面每次运行都可下载安装）

CI 中不依赖 wrapper 下载：用 `gradle/actions/setup-gradle` 直接安装 Gradle 8.7，避开国内镜像在境外 runner 上可能不可达的问题。

## 规则简化说明

- 叫地主为「抢/不抢」单轮制，不做多轮加倍
- 四带二不限制带牌是否成对（四带两单中两张可相同）
- 飞机主体要求恰好三张同点，四张同点不拆作飞机腿
