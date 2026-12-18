# 间歇计时器 IntervalTimer

Android 端离线间歇训练计时器（HIIT / 分组训练），单 Activity、纯 Java、无第三方依赖，全部语音素材随包内置，**无需联网**即可跑步。

- 包名：`cn.lwf.interval`
- 当前版本：2.10（versionCode 13）
- 最低系统：Android 6.0（API 23），targetSdk 34

## 功能

- 计划化训练：阶段（Stage）由「准备 / 锻炼 / 休息 / 组间 / 组数 / 次数」等参数描述，按顺序自动推进
- 左右侧交替：每组独立从左侧开始，准备时显示完整左右阶段名，锻炼时切换到当前侧
- 语音播报：开始读计划名、准备读阶段名、交替时播报当前侧；倒计时用内置 WAV 数字音拼接（`count1..10.wav`、`duration1..60.wav`、`word0..25.wav`），中文离线合成使用 `mandarin.bin`
- 阶段试听：设置页可单独试听各阶段口令
- 震动提醒（`VIBRATE` 权限），无网络权限，不上报任何数据

## 安装

从 [Releases](https://github.com/liuthunder/interval-timer/releases) 下载 APK 直接安装，需允许「安装未知来源应用」。

## 构建

```bash
./gradlew assembleDebug
# 产物：build/outputs/apk/debug/IntervalTimer-debug.apk
```

- Gradle 8.7 + AGP 8.5.2
- 需要 JDK 17（AGP 8.5 不支持 JDK 22+，若用 Android Studio 2026.x，需把工程的 Gradle JDK 指定为 17）

## 目录结构

```
build.gradle                 单模块工程（root 即 app）
src/main/java/cn/lwf/interval
    MainActivity.java        界面与计时主循环
    Plan.java                训练计划
    Routine.java             阶段序列、时间轴与倒计时计算
src/main/res/raw/*.wav       离线语音素材（数字、时长、词条）
PlanTest.java                时间轴计算的命令行自测
```

## 时间轴模型

`Routine` 把阶段展开成「秒 → 事件」的序列，`total()` 给出总秒数，`at(t)` 返回该秒应执行的事件（阶段切换 / 倒数 / 次数），`countdown(ev, t, n)` 计算剩余倒数。`PlanTest.java` 覆盖了总时长、阶段切换点、组内计数等回归用例：

```bash
javac -d out src/main/java/cn/lwf/interval/*.java PlanTest.java && java -ea -cp out cn.lwf.interval.PlanTest
```

## 版本

| 版本 | 说明 |
| --- | --- |
| 2.11 | 内置默认配置：首次安装即为「平躺练腰」计划（抬右腿抬左腿 / 五点 / 抱腿，合计 31:26），无需先手工建计划 |
| 2.10 | 准备时显示完整左右阶段名，锻炼时切换到当前侧；每组独立从左侧开始交替 |
| 2.9 及更早 | 阶段名按模式显示一或两个输入框，新增中文离线合成与阶段试听 |
