# Shield 卡拉OK v1 构建报告

构建日期：2026-11-14（America/New_York）
规格来源：`~/workspace/goals/nvidia-shield-ok/GOAL.md`（用户逐条定版，含 22:16 追加的手机横屏试用要求）

## 产物

| 项 | 值 |
|---|---|
| APK（工程根目录副本） | `~/workspace/shield-karaoke/Shield-Karaoke-1.0.0.apk` |
| APK（Gradle 原始输出） | `app/build/outputs/apk/release/app-release.apk` |
| 大小 | 10,337,787 字节（约 9.9 MB） |
| SHA-256（前 32 位） | `1cc70aae017febbf3fc5af9d1740cc53` |
| 包名 | `com.dannycom888.shieldkaraoke` |
| 应用名 | Shield 卡拉OK |
| versionName / versionCode | 1.0.0 / 1 |
| minSdk / targetSdk / compileSdk | 26 / 36 / 36 |
| 签名 | 已用与 MyLRC Auto 同一把共享 keystore 签名（`keystore.properties` 指向的 aalyrics-release.keystore，别名 aalyrics-local）；`apksigner verify` 通过，证书 CN=AALyrics Local，SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc` |
| 权限清单 | INTERNET、ACCESS_NETWORK_STATE、ACCESS_WIFI_STATE（均只为局域网点歌服务：开 HTTP 服务 + 读本机局域网地址；App 不访问任何外网服务）、AndroidX 自动添加的 DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION |

## 单元测试

`:app:testDebugUnitTest` —— **30 个测试，0 失败，0 错误，0 跳过**。

| 测试类 | 数 | 覆盖 |
|---|---|---|
| LibraryScannerTest | 5 | MP3+同名 LRC 配对、分类由文件夹决定、只认文件名不认标签、无 LRC 也收录、重扫增删生效、四夹之外的文件忽略、组合放 girl 文件夹照文件夹归类 |
| CatalogTest | 5 | **凤凰传奇验收例子**（假数据复现：凤凰传奇在 girl 文件夹，选中文→歌手能找到，且英文不串味）、首页歌手全合并、男/女歌手子筛选、按歌手取歌、拼音首字母+文字搜索 |
| PinyinInitialsTest | 3 | 凤凰传奇→fhcq、周杰伦→zjl、最炫民族风→zxmzf、ASCII 透传、首字母子串匹配 |
| PlayQueueTest | 8 | 首点即当前、点歌绝不打断正在唱、下一首提示文案格式、空队列无提示、重复点提醒、前面还有 X 首计数、唱完/不唱了推进、共用队列谁都能删（当前歌曲不可删） |
| LrcParserPortTest | 5 | 移植版解析器行为与 MyLRC Auto 一致：普通 LRC、增强 LRC 逐字时间、WordSweep 扫色计数、非法秒数标签拒绝、当前行二分查找 |
| AudioMathTest | 4 | 半音系数（含钳位）、音量均衡增益（拉向 -16 dBFS、±钳位、无测量值时单位增益）、dB→线性 |

拼音首字母表由真实歌库 1,092 首文件名离线生成（pypinyin），覆盖歌库实际出现的 1,154 个汉字，见 `library/PinyinData.kt`。

## 手机兼容自查（22:16 追加规格）

- ✅ `android.software.leanback` 声明 `required="false"`，`android.hardware.touchscreen` 同样 `required="false"` —— 不是 leanback-only，普通手机可直接安装（aapt2 badging 显示 `uses-feature-not-required: android.software.leanback`）。
- ✅ 双入口：清单同一 Activity 同时带 `LAUNCHER` 与 `LEANBACK_LAUNCHER`（badging 同时列出 launchable-activity 与 leanback-launchable-activity）；Shield 上进 TV 桌面，手机上进普通桌面。
- ✅ 横屏：Activity `screenOrientation="landscape"`（二进制清单值 0 = landscape 已核）。
- ✅ 小高度适配：界面按 `maxHeight < 500dp` 切紧凑档（Note10+ 横屏约 388dp 高）：首页入口卡 54dp、歌词当前行 27sp、控制条小字号，全部在紧凑档下完整排布；浏览/播放均用可滚动列表，不溢出。
- ✅ 操作双支持：所有可点元素同时支持触摸点击与方向键焦点（focusable + 焦点描边），手机触摸、Shield 遥控器都能用。
- ⚠️ 以上为静态/清单层自查；真机（Note10+、Shield）安装运行的实测仍需用户完成，本次构建环境无真机。

## 功能对照规格（GOAL.md）

- ✅ 纯本地 KTV 播放器，不处理麦克风；Media3/ExoPlayer 播 MP3。
- ✅ 歌库在外接硬盘，经 SAF 选文件夹后自动扫描四分类文件夹（可在任意层级下找到四夹）；打开 App 自动扫、新歌自动入单、删掉的自动移除；首页有“重新扫描”。
- ✅ 歌词同名匹配、只认文件名；LrcParser + WordSweep 整文件移植自 MyLRC Auto（仅改包名）；增强 LRC 青色发光行 + 金黄 #FFD54F 逐字扫色，普通 LRC 整行高亮。
- ✅ 首页入口并列：按歌手 / 按歌名 / 中文 / 英文 / 收藏 / 最近唱过；筛选合并规则与凤凰传奇验收例子已单测。
- ✅ 组合不单分：照文件夹归类，无组合文件夹/筛选。
- ✅ 播放控制只归遥控器：暂停/继续、重唱、原唱/伴奏（声道抵消 AudioProcessor，可实时切换）、升降调（半音，±12 钳位，切歌复位原调）、音量自动均衡（MediaCodec 测 RMS → LoudnessEnhancer 拉齐，增益计算有单测，结果按歌缓存）、不唱了（二次确认弹窗）；按键显示控制条、4 秒自动隐藏；播放中可离开去点歌、音乐不停，首页有“正在唱”入口返回。
- ✅ 队列规矩：点歌只入队不打断；上方提示条格式“下一首：{点歌人}点的 {歌手} - {歌名}”；唱完先播鼓掌（约 3.2 秒）+ 5 秒换人倒计时再接下一首；不唱了无鼓掌；没人点歌唱完回首页；无插歌、无打分（代码里不存在这两种功能）。
- ✅ 手机扫码点歌：首页二维码 = `http://{Shield 局域网IP}:8931/`（ZXing 生成，IP 动态取本机局域网地址）；内置 HTTP 服务（ServerSocket 实现，无第三方服务器依赖）；手机同 WiFi 打开网页免装 App；进页必填名字（localStorage 记住本机），点的歌带点歌人；搜索（文字+拼音首字母）、已点顺序、删歌（共用队列）、收藏/最近唱过只在手机页；点歌成功提示“已加入，前面还有 X 首”，重复点有提醒；电视不显示搜索与完整队列，只有下一首提示。
- ✅ 软件说明带“本软件由 Muse 协助制作”（首页底部 + 代码注释）。

## 鼓掌音效来源

`app/src/main/assets/applause.wav`（141,164 字节，3.2 秒）为**程序自合成**：Python 脚本以带通噪声脉冲 + 衰减包络叠加多组拍手声生成，不含任何第三方录音素材，无版权问题。

## 我按 KTV 惯例/规格精神自定的小决定（未停下来等批，清单如下）

1. 电视端点歌的点歌人记为“电视”（下一首提示显示“电视点的 …”），因为电视端没有输名字环节。
2. 升降调切歌自动复位原调（0 半音），与 GOAL.md 里预记的默认一致。
3. 唱完换人间隙定为 5 秒倒计时，期间全屏显示下一首预告 + 鼓掌。
4. 没有同名 LRC 的 MP3 也收录进歌单（能唱、只是没歌词滚动），而不是丢弃——歌库现状是 1,092 对齐全，此条只影响以后新加的无词文件。
5. 文件名分隔符兼容 " - "、" – "、" — " 与无空格的 "歌手-歌名"；无分隔符时整名当歌名、歌手为空。
6. 音量均衡目标 -16 dBFS RMS，增益钳位 +10/-12 dB；响度只测每首前 45 秒并按歌缓存，测不到就单位增益。
7. 手机点歌服务端口 8931；二维码在每次进首页时按当前局域网 IP 重新生成（IP 变了扫码仍有效）。
8. 收藏/最近唱过在电视端为首页入口，在手机端为列表页签，两边共用同一份本地数据（SharedPreferences）。
9. 应用图标/横幅为程序生成的简单位图（深蓝底金色音符），正式美术可后续替换，不影响功能。
10. 歌库文件夹通过 SAF 选择（Shield/Android TV 访问外接硬盘的标准方式），选一次后持久化授权，后续打开自动扫描。

## 已知限制 / 待真机验证

- 人声抑制效果随歌曲混音而异（声道抵消的固有限制，立项时已向用户说明）。
- 升降调使用 ExoPlayer PlaybackParameters 的 Sonic 变调，实际音质需 Shield 真机试听。
- HTTP 服务为明文局域网（家庭内网场景）；手机需与 Shield 同一 WiFi（访客网络隔离时扫码打不开，属网络层限制）。
- 本次未做仪器测试（无真机/模拟器）；UI 行为以单测覆盖的纯逻辑 + 编译通过为准。

## v1.0.1 改名+图标（2026-11-14）

只改名与图标，功能代码零改动。

| 项 | 值 |
|---|---|
| APK | `~/workspace/shield-karaoke/MySing-1.0.1.apk` |
| 大小 | 10,432,843 字节 |
| SHA-256 | `f81466a88788366b44b4697db545e51e…`（前缀 f81466a88788366b） |
| 包名 | `com.dannycom888.shieldkaraoke`（不变） |
| 应用名 | **MySing**（原“Shield 卡拉OK”） |
| versionName / versionCode | 1.0.1 / 2 |
| 签名 | 同一把共享 keystore；`apksigner verify` 通过，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与 v1.0.0 完全一致 |
| 单元测试 | `:app:testDebugUnitTest` 30 个，0 失败、0 错误、0 跳过（与 v1.0.0 相同） |

改名覆盖位置：`strings.xml` 的 app_name、TV 主屏标题（MainActivity）、手机点歌网页 `<title>` 与 `<h1>`（PhonePage）、KaraokeApp 类注释；代码内已无“Shield 卡拉OK”字样（包名与主题名 Theme.ShieldKaraoke 为内部标识，未动）。

图标接入方式（定稿图 `icon/mysing-icon-1024.png`，重跑 draw_icon7.py 后 SHA-256 与定稿一致、未漂移）：
- 自适应图标：`mipmap-anydpi-v26/ic_launcher.xml` 与 `ic_launcher_round.xml`，背景纯色 `@color/ic_launcher_background` = #051E3C；前景为 draw_icon7.py 新增输出的透明底版本 `icon/mysing-foreground.png`（参数与定稿图完全一致：M 斜体 SCALE 2.6 / K=0.21、麦克风 h360 / ang −44 / center 570,540、同一套 glow；图案已在安全圆内，整图铺满前景画布、不再额外放大），缩放为 432×432 放 `drawable-xxxhdpi/ic_launcher_foreground.png`。
- 旧版 mipmap：用定稿图缩放生成 mdpi 48 / hdpi 72 / xhdpi 96 / xxhdpi 144 / xxxhdpi 192 的 `ic_launcher.png` 与 `ic_launcher_round.png`（圆版同图）。Manifest 改为 `android:icon="@mipmap/ic_launcher"` + `android:roundIcon="@mipmap/ic_launcher_round"`，旧的 `drawable/app_icon.png` 已删除。
- 电视横幅：`drawable/app_banner.png`（320×180）已重做——同款深蓝底 + 定稿图标 + 白色粗体“MySing”字样。
- APK 内校验：aapt badging 显示 label='MySing'、icon 指向自适应 XML、banner 为 320×180；各密度 mipmap 与 432×432 透明前景均在包内。

## v1.0.2 字内渐变扫色

- 产物：`MySing-1.0.2.apk`，10,432,842 字节，SHA-256 `8695e5f95ad23f77`（完整值 8695e5f95ad23f77b30e911327c388a28a6b0f338a708f55dc38a702cca5a08d）。
- 版本：aapt badging 实测 package `com.dannycom888.shieldkaraoke`、versionName 1.0.2 / versionCode 3、application-label 'MySing'。
- 签名：apksigner verify 通过，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与 v1.0.0/v1.0.1 逐字一致——同一把共享 keystore，可直接覆盖安装。
- 测试：单元测试 37 个（原 30 + 新增 SweepProgressTest 7），0 失败 / 0 错误 / 0 跳过。
- 渲染实现：当前行先整行以青色发光底绘制，再把同一行金色（#FFD54F）文本叠加绘制并用 Canvas clip 裁到扫色分界线 x——分界线 = 已唱完字符的整宽 + 正在唱的字符按其自身时间窗进度 p 的字内偏移（`SweepProgress.progress(nowMs, startMs, endMs)` 纯函数，p 夹 0..1；字的结束时间 = 下一个字的开始时间，沿用既有逐字时间轴推导，行尾最后一字由结束标记界定、无界定时按旧逻辑整字点亮）；播放位置轮询从 200ms 提速到 33ms（约 30fps），分界线肉眼连续右移，不再逐字整字跳变。普通 LRC（无逐字标签）行为完全不变：整行青色、无扫色。其余功能零改动。

## GitHub 发布 + AAB

2026-11-14 夜，用户明确授权后正式发布到 GitHub，并顺手备好 Google Play 用的 AAB。

- 仓库：https://github.com/dannycom888/MySing （public，分支 main，首个提交 `0ffdcf8`）。源码参照 MyLrcAuto 仓库的 .gitignore 与 README 结构：双语 README 顶部即安装说明（从 Releases 下载 APK 直接侧加载，**不需要 KingInstaller**），注明歌曲文件自备、本软件不提供任何歌曲，署名行“本软件由 Muse 协助制作”。
- 安全自查（提交前 `git ls-files` 全量核对）：跟踪文件 66 个，**无** `*.keystore`、`*.jks`、`keystore.properties`、`local.properties`、APK/AAB 被跟踪——签名文件由 .gitignore 拦下（`git check-ignore` 实测命中），keystore 本体在工程外（`~/workspace/aalyrics-local/keys/`，从未进工程目录）；APK 只走 Release 附件，不进源码仓。
- Release：https://github.com/dannycom888/MySing/releases/tag/v1.0.2 （tag v1.0.2，附件 `MySing-1.0.2.apk`，说明含 v1.0.2 字内渐变扫色、v1.0.1 定名+图标、v1.0.0 首版功能清单与安装提示）。
- API 回读校验：GitHub API 返回 asset size `10432842`、digest `sha256:8695e5f95ad23f77b30e911327c388a28a6b0f338a708f55dc38a702cca5a08d`，与本地 APK 的字节数与 SHA-256 **逐字一致**。
- AAB：`:app:bundleRelease` 构建成功（`signReleaseBundle` 已执行），产物存为 `~/workspace/shield-karaoke/MySing-1.0.2.aab`，9,967,363 字节，SHA-256 `2939b8bc4729b816`（完整值 2939b8bc4729b81645e1999ec00d6c4a7cf6b3983ef661a2195b30ad10d18302）。版本校验方法：bundletool 1.18.3（Gradle 缓存中的 jar，以 BundleToolMain 主类方式运行）`dump manifest` 实测 AAB 内 versionName `1.0.2` / versionCode `3`。签名校验：`keytool -printcert -jarfile` 显示证书 SHA-256 `13:36:EE:0A:…:2B:EF:CC`，即 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与 APK 同一把共享 keystore。

## v1.0.3 跳舞小人 + 播放故障自愈

构建日期：2026-11-15（America/New_York）。本版两大块：①播放页跳舞小人（六人，节拍驱动）；②针对用户真机截图（v1.0.2 点歌后能进播放页、歌词能读出，但按钮显示"▶ 继续"= 未播放、没声音，且控制条约 2–4 秒自动消失）的播放故障自愈 + 自诊断。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.3.apk` |
| 大小 | 11,169,655 字节 |
| SHA-256 | `747a5ac7c4b5aa995cd6130e6b06f7e96cb81a7ed8668a240ff59d253a0d4723`（前缀 `747a5ac7c4b5aa99`） |
| versionName / versionCode | 1.0.3 / 4（aapt badging 实测，label 'MySing'） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **57 个，0 失败**（原 37 + 新增 20：BeatDetectorTest 4、FallbackStateMachineTest 3、DanceMotionTest 8、BabyFallTest 5） |

### 播放故障修复（单列）

根因未定（自定义 AudioSink/人声处理器链、播放器错误被吞、增益异常都在嫌疑内），本版按"自愈 + 自诊断"处理：

- **错误自愈**：`PlayerController` 新增 `Player.Listener.onPlayerError`。出错时自动用**不带自定义 AudioSink 的默认渲染器**重建播放器并从出错位置重播当前歌，只重试 1 次（重试状态机抽为纯类 `FallbackStateMachine`：CUSTOM → PLAIN_RETRY → FAILED，每首新歌重置，并有单测）。重试后若用户切到伴奏， plain 链路没有人声处理器，不崩、诊断行显示"伴奏不可用（已降级普通播放）"。
- **诊断行常驻**：播放页歌词区下方一行小字，永远显示：播放器状态（IDLE/BUFFERING/READY/ENDED）、position/duration 秒、isPlaying、sink 路径（`sink=custom` / `plain-retry` / `plain-failed`）、当前 BPM、当前舞者及点歌人。若发生播放错误，错误信息（`PlaybackException.errorCodeName` + message 首行）以橙红色单独一行显示在诊断行上方，**不自动消失**，供用户截图定位。
- **控制条永不自动隐藏**：按用户拍板（唱一半常要变调/切原唱伴奏，控制条必须随时够得着），删除 `showControls` 的 4 秒自动隐藏逻辑与全部隐藏路径，控制条在播放页常驻。
- **音频焦点**：播放前按音乐流请求音频焦点（`AudioFocusRequest`，USAGE_MEDIA / CONTENT_TYPE_MUSIC），`release()` 时放弃。
- **人声处理器保险**：`VocalCancelAudioProcessor.queueInput` 的 DSP 全程 try/catch，异常时把原始数据原样透传，处理器永远搞不死播放。

### 跳舞小人

- **阵容六人**（左→右）：现代女（金色长发、白紧身短袖+白超短裙、黑高跟短靴）、古代女（粉色**薄纱**汉服，层叠半透明纱袖纱裙）、现代女孩（粉卫衣双马尾）、古代女童（黄汉服双丫髻）、小婴儿（只穿白色纸尿裤、站姿学步）、小机器人（银白圆身、发光蓝眼、天线，**成人身高**与两位成年女子齐平）。
- **抠图方式**：六人分别取自用户逐版定稿图（现代女/古代女/两小女孩基底 v3、古代女薄纱版 v9、婴儿站姿版 v8、机器人成人高版 v7）。rembg（u2net）出全图 alpha 后，用逐种子单独计算的测地线代价（geodesic Voronoi，代价 = 255 − alpha）按人物归属切分，再用腐蚀取芯 + 最近芯归属清除粘连残片；个别粘连（古代女袖片、女童发髻、婴儿身后的现代女孩）用定点切除区/颜色规则/解析轮廓（婴儿：头圆+躯干椭圆+腿矩形+手臂胶囊）收尾。古代女薄纱保留 rembg 的半透明 alpha（纱的部分半透、主体核心强制不透明），融进深色背景正好。全部素材保留完整 1280 画布高、统一缩放至高 600px 存 `app/src/main/res/drawable-nodpi/dancer_*.png`（单张 65–195 KB），因此六人相对身高与共同脚基线天然一致（机器人按成人档、婴儿最矮）。已知小瑕疵：婴儿头顶与机器人左胯各有极少量异色像素残留，动态播放时不可见。
- **摆放**：播放页最底层、歌词层之下，底部居中；alpha 0.95，不压暗。歌词渲染逻辑零改动。
- **伴舞归属（按点歌人）**：没有全局选择——手机点歌页新增"选伴舞"区（六个按钮、当前选中高亮，文案"你选的伴舞，只在你点的歌时出来"），点选经 `POST /api/dancer`（JSON `{name, who}`，另兼容 `POST /dancer?name=X&who=robot` 查询参数形式）按**点歌人名字**存入 prefs（同名以最新为准）。播放某首歌时，出来的舞者 = 这首歌的点歌人所选的那位；点歌人中途改主意，电视实时换人（服务端 setter 直接 bump 状态版本触发重组）。电视点的歌（点歌人="电视"）或查不到选择时默认现代女。手机页用 localStorage 记住自己的选择并回显，`/api/queue` 回带全量 `dancers` 映射供页面同步高亮。电视控制条只保留"💃 小人开/关"开关（默认开、持久化），不再有选人 chip。
- **单个伴舞放大**：播放中只出选中的一位，高度约屏幕高 50%（手机横屏 compact 约 44%）。
- **动画（节拍驱动，纯函数 + 单测）**：`DanceMotion.pose()` 是播放位置的纯函数（phase = positionMs / 每拍毫秒），暂停即冻住、seek 不错拍，帧刷新复用现有 33ms 位置轮询。动作 = 上下弹跳（|sin|）+ 左右摇摆（±3–5°）+ 落拍缩放脉冲，四人相位按索引错开 0/0.25/0.5/0.75 拍；现代系弹跳为主、古代系摇摆为主；慢歌（<80 BPM）弹跳幅度降一档。
- **婴儿加戏**：平时站不稳的晃（摇摆幅度比别人大、弹跳频率 ×1.5）；不时摔一跤——摔倒周期为纯函数 `BabyFall`（输入拍数/BPM → 姿态）：每 12–20 拍摔一次，间隔由周期序号哈希推导（伪随机、不整齐）；约 0.3 秒侧倒（旋转至 ~84° + 下沉）、躺平 1 拍、约 0.4 秒弹起站好（带过冲回摆 + 缩放回弹）。单测验：周期内必摔、倒下/躺平/起身三段时序合法、躺平姿态角 ≥70°、确定性。
- **机器人机械舞步**：相位量化为 1/4 拍阶梯（角度/弹跳/缩放查表跳变），无正弦平滑；鼓掌时同样用顿挫式。
- **唱完一起鼓掌**：一首歌完整唱完（"不唱了"退出不鼓掌，沿用旧规矩）后，六人**全体出场**排成一排做鼓掌动作（固定 300ms 鼓掌节拍、小幅快速弹跳 + 左右倾摆、六人整齐同步），与 3.2 秒掌声音效同时开始。有下一首：在 5 秒换歌间奏画面上鼓掌，掌声放完（~3.2s）即收；没下一首：先在播放页放完这段鼓掌再回主页，不被切屏吞掉。鼓掌环节与伴舞归属无关。
- **BPM 测速**：`BeatDetector`（纯函数）：对能量包络做 onset-flux 自相关，滞后范围对应 60–160 BPM，取峰值后用低份额阈值（≥0.4×峰值）防八度（160 不报 80）。单测以合成点击序列验 60/96/120/160 BPM，误差均 ≤3（160 测得钳制 160、96 测得 ~96.8）。`TempoAnalyzer` 仿 `LoudnessAnalyzer` 用 MediaCodec 解码（最长 60 秒、100 fps RMS 包络）实测，结果按歌缓存在 prefs（`bpm_<songId>`，与 loudness 并列）；在 startSong 时与响度测量并行、互不依赖地跑（响度已缓存也照样测速）。测不出/未测时默认 96 BPM。

### 边界

扫色、队列、点歌、伴奏 DSP（除 try/catch 保险）、升降调、掌声音效、下一首横幅逻辑均未改动。HOME/BROWSE 不显示小人；普通暂停时小人随位置冻结。

- GitHub 发布：提交 `572c7c9` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.3 （附件 `MySing-1.0.3.apk`）。API 回读校验：asset size `11169655`、digest `sha256:747a5ac7c4b5aa995cd6130e6b06f7e96cb81a7ed8668a240ff59d253a0d4723`，与本地逐字一致。`dancers/` 抠图工作夹未进仓；keystore/APK 仍由 .gitignore 拦截。

## v1.0.4 开局闪退紧急修复（2026-11-15）

构建日期：2026-11-15（America/New_York）。v1.0.3 真机一打开就闪退，本版只修这一个 bug，功能与 v1.0.3 完全一致，不加新东西、不改行为。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.4.apk` |
| 大小 | 11,169,663 字节 |
| SHA-256 | `ce5591f6d4737082be91394deec9f4101f45d177e78d60afb5d8b4b718901c04`（前缀 `ce5591f6`） |
| versionName / versionCode | 1.0.4 / 5（aapt badging 实测，label 'MySing'） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **57 个，0 失败**（与 v1.0.3 相同） |

### 根因（初始化顺序 NPE）

`audio/PlayerController.kt` 属性初始化顺序错误：

- 第 52 行 `var player: ExoPlayer = buildPlayer(customSink = true)` 在对象构造时就执行 `buildPlayer()`；
- `buildPlayer()` 里 `built.addListener(listener)` 用到的 `listener` 声明在第 86 行，位于 `player` **之后**——构造到 `player` 时 `listener` 字段尚为 null，`addListener(null)` 抛 NullPointerException；
- `PlayerController` 是在 `MainActivity.onCreate` 里构造的，于是 App 一打开、构造即崩，表现为闪退。v1.0.3 新增的播放自愈（`onPlayerError` 监听器）正是这次把 `listener` 引入初始化链的改动，单测不构造真 ExoPlayer 所以没测出来。

### 修法

- 把 `listener` 与 `fallback`（原第 55 行，同样声明在 `player` 之后）一并移到 `player` 属性**之前**声明，并在代码里留了注释说明顺序约束。`player` 初始化链现在只引用声明在前的 `vocalProcessor`、`listener`、`fallback`；其余声明在后的属性（`loudnessEnhancer`、`onEnded`、`currentUri`、`audioManager` 等）只在方法/回调运行时读取，不参与初始化。
- **全仓同类模式扫描**：逐一核对全部 Kotlin 文件的类级/对象级属性初始化器（重点 v1.0.3 新增/改动的 `audio`、`state`、`ui`、`server`）——其余初始化器均为字面量、`const val`、构造参数、无参构造（`Catalog(emptyList())`、`PlayQueue()` 等）或字面量默认值的 delegate，未发现第二处同类问题。
- GitHub 发布：提交 `2cb333a` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.4 （附件 `MySing-1.0.4.apk`）。API 回读校验：asset size `11169663`、digest `sha256:ce5591f6d4737082be91394deec9f4101f45d177e78d60afb5d8b4b718901c04`，与本地逐字一致。

## v1.0.5 姿势帧真跳舞 + 小人左移加大 + 歌库缓存（2026-11-15）

构建日期：2026-11-15（America/New_York）。三件事：①伴舞从"单张图整体晃动"升级为每人 10 种姿势帧真跳舞；②小人移到歌词左侧并加大；③选歌画面歌手/歌曲出现慢——加歌库缓存两段式加载。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.5.apk` |
| 大小 | 12,788,220 字节（目标 <16MB；60 张姿势帧 WebP 共约 1.8MB） |
| SHA-256 | `926f432c8c00576a06c66cea0c401888cda1685e939aa89111f8516e63f85a39`（前缀 `926f432c`） |
| versionName / versionCode | 1.0.5 / 6（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **70 个，0 失败**（57 旧 + PoseCycle 7 + LibraryCache 6） |

### 姿势帧（每人 10 种）

- 六个角色各 10 个不同舞蹈姿势（2 张生成表 × 5 姿势），逐张肉眼自检：形象与定版一致、姿势互不相同、无畸形。古代女 B 表首版第 5 个姿势生成成了小女孩（串角色），已重生成 B2 表（五人全为成年古代女），管线只用 B2。
- 抠图归一化：同角色 10 帧共用同一缩放（最高帧内容高映射到该角色 v1.0.3 的相对内容高）、同一 600px 画布、脚底同一基线，切换不跳位。资源为 WebP（q93）`dancer_<key>_01..10`，PNG 母版留在 `dancers/poses/frames_png/`。
- 抠图分离方法换代：旧法（列谷值切分定种子）在一张表上把切分线落进了第 4 人身体里。现改为**强 alpha 连通域定种子**：两人物粘连成一个连通域时，先按"两块面积相当"原则做渐进腐蚀分裂（防止在手腕处假分裂），仍分不开（薄纱大面积交叠）再按该连通域自身的质量谷值切分种子；测地线归属（alpha 加权代价）随后刻出真实边界。另加守卫：任一帧 alpha 质量低于同角色中位数的 35% 直接报错停产，不再静默出坏帧。
- **现代女 A 表一处外科修补**：第 4 人的上举前臂伸进第 3 人发梢，rembg 在两者间桥接出不透明 alpha，任何测地线变体都把前臂判给第 3 人（第 3 帧长出一条无主手臂、第 4 帧丢臂）。定版修法：在该表的副本上把这条前臂+手按背景藏青色涂除（多边形+指尖椭圆，坐标记在 `cutout_poses.py` 的 CHARS 注释里），第 4 人保留上臂——视觉上是手臂举到发后，成立；第 3 帧恢复干净。管线 CHARS 已指向修补版（`poses-modern-woman-apatched`）。
- 残余小瑕（接受）：婴儿第 3 帧左缘、机器人第 7 帧右下一块极淡的地板阴影残迹（低 alpha，舞台深色背景上不可见）。

### 帧切换规则（PoseCycle）

- 纯函数 `ui/PoseCycle.kt`：帧序号只由播放位置 + BPM 推导，**每半拍前进一帧**、顺序循环 1→10→1；与 DanceMotion 同一节拍相位（暂停冻结、seek 对齐）。机器人不做插值，帧格进本身即顿挫；婴儿摔跤逻辑不变（对当前帧做旋转倒地）。
- 整体弹跳/摇摆保留但幅度约减半（帧本身已在动）：真人弹跳 1.0/0.45→0.55/0.28、摇摆 3°/5°→2°/3.5°、缩放脉动 0.05/0.03→0.03/0.02；机器人弹跳表 (0,1,0.35,0)→(0,0.55,0.2,0)（旋转 ±5° 不变）；婴儿舞蹈弹跳 0.5→0.35、旋转 7/2.5→5/1.8。慢歌（<80 BPM）降幅规则沿用。
- 鼓掌环节不变：仍是六人一排用原单帧抠图 + 拍手动作，本次未做鼓掌姿势帧。

### 位置左移 + 加大

- 播放页舞台改为 Row：左侧区（屏宽 32%）放伴舞，锚定左区底部、控制条上方；歌词列占其余宽度。间奏/鼓掌排的覆盖方式不变。
- 伴舞高度：**屏高 70%（普通布局）/ 62%（紧凑布局，手机横屏）**——用户追加要求（原定 55%/46% 嫌小）；左区宽度经最宽帧（机器人 T 姿势画布宽高比约 0.70）核算，70% 高度下不侵入歌词列。

### 歌库缓存（选歌秒出）

- 新增 `library/LibraryCache.kt`：纯编解码 `LibraryCache`（首行 `MSING-CATALOG-CACHE \t 1 \t <转义后的 treeUri>`；每首一行制表符分隔：id/歌手/歌名/分类/音频引用/歌词引用；反斜杠转义；解码容错——版本/树 URI 不符或文件损坏一律视为无缓存，坏行跳过）+ `LibraryCacheStore`（filesDir `catalog_cache.txt`，临时文件+重命名原子写，任何失败都当无缓存）。
- 两段式加载：启动先读缓存立即填充歌曲列表（歌手/歌曲秒出），随后照常后台全量扫描，扫完整体替换并回写缓存（新增/删除仍在扫完后生效）；所选文件夹（treeUri）变了旧缓存自动作废。手动"重新扫描"行为不变；首次无缓存时沿用现有"正在扫描歌库…"提示。
- 编译期小修：`PoseCycle` 返回式多余括号、`MainActivity` 补 `fillMaxHeight` import 各一处。

### 发布

- GitHub 发布：提交 `e174a6f` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.5 （附件 `MySing-1.0.5.apk`）。API 回读校验：asset size `12788220`、digest `sha256:926f432c8c00576a06c66cea0c401888cda1685e939aa89111f8516e63f85a39`，与本地逐字一致。

## v1.0.6 二维码常驻 + 手机已点歌单 + 尾奏静止 + 帧速减半（2026-11-15）

构建日期：2026-11-15（America/New_York）。四件事：①二维码始终出现在电视屏幕上；②手机点歌页下拉看全部已点歌和自己的顺序；③歌词唱完后小人停跳（尾奏静止）；④小人换动作太快，姿势帧改为每拍一帧。其余功能一律未动。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.6.apk` |
| 大小 | 12,788,221 字节 |
| SHA-256 | `4abd814035eb055fd86e8e67578fad7b28b104a6252fd60555276387146a9813`（前缀 `4abd8140`） |
| versionName / versionCode | 1.0.6 / 7（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **83 个，0 失败**（70 旧 + DancerActivity 8 + PhonePage 5；PoseCycle 7 个改一拍口径、数量不变） |

### 二维码常驻（角落小码）

- 根布局（`MainActivity` 的 `BoxWithConstraints`）加覆盖层 `CornerQrCard`：首页、选歌页、播放页（含换歌间隙与鼓掌画面，都在播放页内）始终显示；内容仍是本次启动的局域网点歌地址，沿用 `Qr.encode` / `Qr.lanIpAddress()` 既有逻辑。
- **位置**：全局统一右下角——end 间距 24dp（紧凑 12dp）、bottom 偏移 **88dp（紧凑 70dp）**，正好让开播放页底部常驻的诊断行 + 控制条；选歌页同位置。
- **尺寸/形态**：二维码本体 **92dp 见方（紧凑/手机横屏 72dp）**，白色圆角卡（圆角 10dp、内边距 7/5dp）+ 1dp 半透明深色描边（黑 45%）+ 下方小字“扫码点歌”（11/9sp）；二维码本身黑白对比不动，保证扫得出。
- **不重复**：首页头部已有大二维码时不显示小码（`screen != HOME` 才挂小码）；无局域网地址时大小码都不显示。
- **不可聚焦**：卡片不带任何 clickable/focusable 修饰，D-pad 焦点不会落上去。
- 选歌页两个列表（歌手/歌曲）加底部 `contentPadding` **224dp（紧凑 186dp）**＝小码 bottom 偏移 + 卡高 + 余量，最后一行能完整滚出小码遮挡区，不挡点歌操作。

### 手机点歌页「已点歌单」下拉

- **服务端接口零改动**：现有 `GET /api/queue` 早已返回 `current{artist,title,by}` 与 `waiting[{artist,title,by}]`，点歌人、正在唱一应俱全，纯前端即可。
- 位置：点歌页顶部（标题正下方、搜索框上方）新增可展开/收起面板「📋 已点歌单（共 N 首）▾/▴」，点标题行切换；默认展开。原来页面底部那份「已点顺序」列表**并入此面板**（同一份数据、同一批删歌按钮，不再两处重复）。
- **位次口径**：展开列表按顺序＝正在唱一首（标“▶ 正在唱”，不占位次）＋待唱队列；每行：序号、歌手 - 歌名、点歌人。**“第 X 位”＝该歌在待唱队列中的序号（第 1 位即下一首唱），正在唱的不计入位次**；「共 N 首」＝正在唱（0 或 1 首）＋待唱数。
- **认出自己**：点歌人 == 本机 localStorage 里进门填的名字（`sk_name`）的行整行高亮（金色左边框＋深金底），并挂徽标「我点的 · 第 X 位」（正在唱的是我的则标「我点的」）；面板头部汇总三态：我有待唱 →「我点的下一首在第 X 位」；正在唱是我的且无待唱 →「正在唱的就是我点的 🎤」；都没有 →「我还没点歌」。
- **删歌不变**：每行删歌按钮照旧，谁都能删（与电视规则一致），走原有 `POST /api/remove`。
- **刷新不跳**：沿用现有 5 秒轮询 `loadQueue`；展开/收起状态存在页面变量里、轮询不重置；队列数据签名（current+waiting 的 JSON）未变时跳过列表 DOM 重建，滚动位置不跳。

### 尾奏静止（歌词唱完小人停跳）

- 新增纯函数 `ui/DancerActivity.kt`（+8 个单测）：`lastLyricEndMs(lines)` 取最后一行结束时间——增强 LRC 末行尾部的空片段就是该行的结束标记（end marker），其 `startMs` 即结束时间；末行无结束标记（普通行/无尾标记）时用**末行 startMs（`timeMs`）兜底**；结束标记早于行首的异常数据同样回落行首。`isDancing(positionMs, end)`：位置 ≤ 结束时间跳，超过就停。
- 播放页接线：静止时帧固定为该角色**第 1 帧**（中立站立帧）、Pose 归零（无弹跳/摇摆/下沉——婴儿不摔、机器人也停）；诊断行在尾段静止时追加「伴舞：尾奏静止」。
- 边界：**无同名 LRC 的歌没有“唱完”参照（end 为 null），整首照常跳，绝不误停**；前奏阶段照跳，只改尾段；鼓掌环节在歌曲 ENDED 之后，不受影响。

### 姿势帧减速

- `PoseCycle.FRAMES_PER_BEAT` 2 → **1**：姿势帧从每半拍进一帧改为**每 1 拍进一帧**（100–120 BPM 时约每秒 2 次，原约 4 次）。整体弹跳/摇摆的节拍相位（DanceMotion）不变，只改帧推进速率；`PoseCycleTest` 相应断言已改一拍口径（半拍不再进帧、相位偏移需满一拍才进一帧）。

### 发布

- GitHub 发布：提交 `76b3d1d` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.6 （附件 `MySing-1.0.6.apk`）。API 回读校验：asset size `12788221`、digest `sha256:4abd814035eb055fd86e8e67578fad7b28b104a6252fd60555276387146a9813`，与本地逐字一致。

## v1.0.7 姿势扩容 40 种 + 尾奏喘气 + 前奏邀请 + 手机选伴舞看图（2026-11-15）

构建日期：2026-11-15（America/New_York）。四件事：①伴舞姿势每人 10 → 40 种；②尾奏静止时加缓慢喘气；③前奏做邀请动作（用户追加："前奏也别跳，做邀请的动作"）；④手机点歌页选伴舞改图片卡（用户追加："手机上我好象没看到这几个小人"）。其余功能一律未动。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.7.apk` |
| 大小 | 17,733,098 字节（240 帧总量，未超 ~20MB 线，WebP 维持 q93 不降质） |
| SHA-256 | `3b20d14c3f68e85039fdf6c625eec3a6308ae451ac722cb9d945c30eda58e24f`（前缀 `3b20d14c`） |
| versionName / versionCode | 1.0.7 / 8（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **111 个，0 失败**（83 旧 + 呼吸 9 + PoseCycle 40 帧 1 + 三态/邀请 13 + DancerImages 4 + PhonePage 图片卡 1） |
| 资源校验 | aapt2 资源表实测舞者条目 **252** = 240 姿势帧 + 6 单帧 + 6 邀请帧 |

### 姿势扩容：每人 40 种

- 素材：`dancers/poses/extra40/` 36 张表（每人 6 张 × 5 姿势 = 180 个新姿势），沿用 v1.0.5 抠图管线（rembg + 测地线分离 + 坏帧守卫），编号 _11…_40，WebP q93。
- **同角色 40 帧共用同一缩放与脚底基线**：缩放不是重算的——先用已发货帧反推每人的像素级缩放（在已发货帧上回测，预测误差 ≤3px）：现代女 0.573404 / 古代女 0.539446 / 现代女孩 0.396226 / 古代女童 0.380299 / 婴儿 0.314702；机器人公式反推 0.58176 与实测共识 0.5800 有系统性偏差（天线细尖在不同运行里过阈值位置不同），取共识值 **0.5800**（8 张未受影响的已发货帧验证，预测误差 ≤3px）。画布高 600、底边距 12 全员一致；新姿势比旧画布宽的只加透明边（古代女新画布宽 417、机器人 438），显示按高度驱动，看不出差别。
- `PoseCycle` 循环长度即帧表长度（10 → 40 自动生效，`FRAMES_PER_BEAT=1` 不变）；鼓掌仍用原单帧。
- **抠图坏帧与处理**（全部逐帧目检过 6 张总览图）：
  - **现代女 30**（X4 第 5 姿）：rembg 对整个人给出均匀发虚的 alpha（p50 仅 0.22），常规 firming 后只剩暗鬼影。改走**轮廓重建 alpha**（归属掩膜 >0.10 → 填洞 → 最大连通域 → σ1.2 羽化）：成品明亮干净；代价是左臂在发丝后略有缺损（头旁可见手掌），属可接受。
  - **机器人整批被坏帧守卫拦下**：X3 第 25 帧（行走姿）的强 alpha 核心丢失、身体被邻居吞掉（第 23 帧涨到 2.5 倍量、第 25 帧仅剩 12k）；X5 第 33 帧（抱头姿）是 rembg alpha 整体发虚（p50 0.14）无核心。改用**列质量谷值切片播种核心**（每片取最大强斑、虚图退到最大淡斑）后两张表分离正常；终检 30 帧质量最小 140,377 / 中位 184,798，守卫通过。教训：先前一版曾对第 17/34 帧误用轮廓重建（实为切片分离后 alpha 已健康），填洞扫进了背景板——已撤销重跑，两帧回归标准 firming。
  - **单帧重抠三帧**（`recut_frames.py`，紧裁 + rembg + 最大连通域，同缩放/基线回填）：机器人 17（测地线票把跳跃机器人竖切成半个）、现代女 24（邻座的前臂与腿靴经中 alpha 板层融了进来；其 X3 表的谷值分裂本身失效——1735/1820 两谷挤在一人身上，改用实测切片 1300–1830）、古代女 14（邻座 raised 袖+手以游离碎片形式挂入）。
  - **碎片清理**（`clean_fragments.py`）：现代女 34、机器人 25 各去掉小块游离碎片。
  - 全量审计：240 帧不透明度审计无近空帧；现代女 14 / 古代女 37 肢体间有淡背景残留（≤0.5 alpha、轮廓内侧），与 v1.0.5 已发货帧同级，深色舞台上不可见，保留。

### 尾奏喘气

- `DancerActivity.breathPose(positionMs, profile)` 纯函数：静止（尾奏）态不再全冻——以**播放位置**为时钟（暂停冻结，与全局口径一致），周期 **2.0 秒**（用户追加调整：原定约 3.2 秒，"喘气快点"），scale 1.000↔1.018 + 竖直微升（bounceFraction 峰值 0.08 ≈ 身高 0.4%），仍停第 1 帧、不换帧、不跟节拍；机器人幅度减半。+9 个单测。

### 前奏邀请

- 素材：定版图 `dancers/media-generation-…-invite-sheet-….webp`——实际布局是**六人一排**（非 3×2 网格，第一版按网格抠全错位）；六人紧邻、alpha 相连，整图以六个躯干种子点测地线分离（淡 alpha 惩罚 ×12、无膨胀域），下半身再以实测列间隙覆盖分区（古代女↔现代女孩边界按袖口/手掌实测位置分段取 742/765；婴儿↔机器人取 1552——婴儿宽站位右脚达 x~1560，与机器人脚交错，测地线在上半身的表现可信、只覆盖 y≥780）。六人内容高统一对齐各自单帧站姿高（定版图与姿势表不是同一生成尺度，不能套用姿势缩放），画布高 600、基线一致。成品六人完整，接触点有少量边缘小碎片（前奏数秒、电视左侧小图，不可见级）。
- 三态纯函数：`DancerActivity.phase()` → INVITING / DANCING / STILL；前奏判定 = 位置 < 第一行歌词 startMs（`firstLyricStartMs`，无歌词歌无前奏态、整首照跳，与尾奏 null 口径对称）。前奏显示该角色 `dancer_<角色>_invite.webp`（`Dancer.inviteResId`），配 `invitePose()` 缓慢"请"律动：周期 2.0 秒，前倾峰值 2.4° + 微沉（sink 峰值 0.07），不换帧、不跟拍；机器人幅度减半。第一行歌词开始即切跳舞。诊断行加「伴舞：前奏邀请」。+13 个单测。

### 手机选伴舞看图

- 图片来源：六人现成的**单帧站姿图**（`dancer_<角色>.png`，即鼓掌环节用的那张）。
- 路由：`GET /dancer-img/<key>`（key 与 `data-who` 同口径：modern/ancient/girl/ancient_girl/baby/robot）；纯函数 `DancerImages.keyForPath` 校验（未知 key 404，不给错图）+4 个单测。字节由 App 侧 provider 提供：首次请求时把单帧解码、等比缩到高 300px、转 PNG 字节后**缓存**，之后请求直接发缓存（不逐请求解码）；二进制响应绕开原文本路由表，服务端其余路由零改动。
- 页面：选伴舞区由六个纯文字 chip 改为 **3×2 图片卡**（图高 96px + 图下名字），点选逻辑、`POST /api/dancer` 提交、localStorage 记忆、选中高亮（`.dcard.on` 金边）全部沿用原有脚本（仍走 `data-who`）。PhonePage +1 个单测守住图片卡与路由引用。

### 发布

- GitHub 发布：提交 `51c2a08` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.7 （附件 `MySing-1.0.7.apk`）。API 回读校验：asset size `17733098`、digest `sha256:3b20d14c3f68e85039fdf6c625eec3a6308ae451ac722cb9d945c30eda58e24f`，与本地逐字一致。

## v1.0.8 防呆修复：旧点歌页静默失败 + 服务启动健壮性 + 屏幕常亮（2026-11-15）

构建日期：2026-11-15（America/New_York）。本版专治一类已确诊的“静默失败”，功能行为不变。根因：用户手机上留着旧会话的点歌页，在电视（试唱手机）上点歌后电视无反应、手机也无任何提示；关掉旧页、重新扫码开新页立即恢复——断点在旧页面一侧，而旧版页面所有 fetch 都没有失败处理，请求发不出去就被静默吞掉，电视端自然“什么都没有，停在主页不动”。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.8.apk` |
| 大小 | 17,733,106 字节 |
| SHA-256 | `7866a776853ba382cf88d8fbaea1b222f3cc0faa7bc61141209e9982e102a996`（前缀 `7866a776`） |
| versionName / versionCode | 1.0.8 / 9（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **118 个，0 失败**（111 旧 + BootSession 5 + PhonePage 防呆 2；常亮一项无可测纯逻辑，未硬凑测试） |

### 会话标识防旧页（boot id）

- 新增纯函数 `server/BootSession.kt`（+5 个单测）：`newId(nowMs, randomBits)` 以启动毫秒 + 随机数生成 base36 短串（只含 `[0-9a-z-]`，可安全裸嵌进 JS 字符串/JSON/URL）；`isStale(pageBoot, currentBoot)` 判定旧页——页面 id 为空/未知时**不判旧**（太老的页面根本没有比对脚本，判旧也只会造成刷新循环）。
- `KaraokeHttpServer` 在构造时（即每次 App 启动）生成 `bootId`；点歌页 HTML 嵌入门时 id（`var bootId = '…'`）；`/api/queue` 响应带上当前 `boot`。
- 手机页沿用现有 5 秒 `loadQueue` 轮询：每次比对响应里的 boot 与页面内嵌 id，不一致（=电视 App 已重启/换版）先在 `#msg` 显示「电视已重启，正在刷新页面…」，800ms 后 `location.reload()` 自愈成新页面（带 `reloading` 一次性闩，不会循环刷新）。页面的 JS 比对与 `BootSession.isStale` 同口径。

### 发送失败要出字

- PhonePage 全部 6 处 fetch（歌曲加载、点歌 order、收藏 fav、删歌 remove、选伴舞 dancer、队列轮询 queue）统一补 `.catch(netErr)`：网络级失败时在页面 `#msg` 区显示「发送失败：连不上电视，请确认同一个 WiFi，或关掉页面重新扫码」。此前任何一处失败都是无声无息——这正是本次故障“什么都没有”的直接来源。HTTP 层面的业务错误（400/404）原本就有 `d.error` 文案，不受影响。

### HTML 禁缓存

- 最终采用**真实 HTTP 响应头**（未用 meta 兜底）：`handle()` 写 socket 时对 `GET /` 与 `/index.html` 的响应追加 `Cache-Control: no-store`。现有 Triple(status, contentType, body) 路由结构未动——响应头本来就写在 handle() 里，按路径判定即可，不需要为加一个头改结构。杜绝手机浏览器把旧版页面从 HTTP 缓存里端出来。

### 服务启动健壮性

- `KaraokeHttpServer.start()` 改为先建未绑定 `ServerSocket`、开 `reuseAddress` 再 `bind`；bind 失败隔 500ms 重试，最多 5 次（常量 `MAX_BIND_ATTEMPTS` / `BIND_RETRY_DELAY_MS`）。场景：App 重启/覆盖安装时旧进程刚死、端口短暂被占，旧版一次失败就整场无声死亡。
- 最终仍失败（或 accept 循环中途死亡）时，状态经 `@Volatile alive / lastError` + `statusListener` 暴露到 App 层：`KaraokeApp` 把它镜像为 Compose 状态 `serverAlive / serverError`，**显示位置：电视首页标题下方的状态区**——歌库状态行下面追加一行橙红字「⚠ 点歌服务未启动，手机暂时扫不了码（原因）」，服务恢复/绑定成功即自动消失。未新造 UI。

### 屏幕常亮（用户追加）

- 用户问电视（试唱手机）怎么保持常亮——此前 App 没有任何 KEEP_SCREEN_ON 处理，只能跟系统超时走。`MainActivity.onCreate` 加 `window.addFlags(FLAG_KEEP_SCREEN_ON)`：App 在前台期间屏幕常亮，退到后台/关 App 即恢复系统行为。**不加设置开关**（点歌机就该开着常亮，简单防呆），manifest 无需新权限（该 flag 不是权限）。

### 发布

- GitHub 发布：提交 `deba1e2` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.8 （附件 `MySing-1.0.8.apk`）。API 回读校验：asset size `17733106`、digest `sha256:7866a776853ba382cf88d8fbaea1b222f3cc0faa7bc61141209e9982e102a996`，与本地逐字一致。

## v1.0.9 紧急修复：手机点中文歌永远没反应——请求读取字节/字符混淆（2026-11-15）

### 现象与根因

- 用户实测（v1.0.7/v1.0.8）：手机点歌页一切正常（能开页、能选伴舞、能搜歌），点**中文歌**后手机无任何回音、电视队列不进歌、电视停在主页不动；点英文歌正常。重扫二维码开新页一度“恢复”，其实是误打误撞——与旧页无关。
- **根因（源码确诊）**：`server/KaraokeHttpServer.kt` 的 `handle()` 用 `BufferedReader(InputStreamReader(UTF_8))` 读请求，却按 HTTP 的 `Content-Length`（**字节数**）去读**字符数**：`CharArray(contentLength)` + `reader.read` 循环。POST /api/order 的 JSON 里带中文歌 id（如 `CHINESE_BOY|张信哲 - 爱如潮水`）与中文点歌人名时是多字节字符，字节数 > 字符数，字符循环永远读不满 → handler 线程无限阻塞、请求挂死，手机端 fetch 既收不到成功也收不到失败（连接一直挂着），队列自然不进歌。纯 ASCII 的英文歌 body 字节数 == 字符数，恰好能读满——这就是为什么 GET 全通、唯独点中文歌死。
- 这是覆盖洞：此前所有服务端测试都停在路由级（直接调 route()），从没用真 socket 发过带中文的 POST。

### 修法

- **请求读取改字节级**：整个 socket 输入只用一个 `BufferedInputStream`；请求行与头逐行按字节读到 `\n`（新 `readHeaderLine`，ISO-8859-1 字节无损解码后再做 URL 解码）；body 按 `Content-Length` **精确读满 N 个字节**后才 UTF-8 解码。字符流彻底退出请求读取路径。路由、boot 会话、Cache-Control: no-store、Connection: close、舞者图片二进制路由等现有行为全部保持。
- **socket 读超时**：accept 到的 socket 设 `soTimeout = 15_000`（常量 `SOCKET_TIMEOUT_MS`），畸形/半截/弃置的请求只会超时断开，绝不许把 handler 线程永久挂住。
- **测试基建补强**：`testImplementation("org.json:json:20240303")` —— 本地单测的 android.jar 里 org.json 是惰性桩（returnDefaultValues 也救不了），真 socket 测试要跑真 JSON 路由必须用真实现。

### 新增回归测试（真实 socket 级，4 个）

`server/KaraokeHttpServerSocketTest`：真服务器（临时端口）+ 含中英文歌的小目录，原始 socket 按字节发请求（沙箱拦截 Java IPv4 环回，客户端走 ::1）：

1. **中文点歌**：POST /api/order（点歌人名“小明”+ 中文歌 id）→ 200，且队列里真有这首、点歌人正确。
2. **分段发送**：头与 body 分两次 flush、间隔 250ms → 仍正确收单入队。
3. **英文点歌**：纯 ASCII 路径照常 200 入队。
4. **畸形请求不打死服务**：先发一行垃圾请求，再发中文点歌 → 仍 200。

### 交付

| 项 | 值 |
|---|---|
| APK | `MySing-1.0.9.apk`，**17,733,096 字节**，SHA-256 `d97a01a17378576b7a144bf851d7882ce67b991873784f9fec528e06604f28bd` |
| versionName / versionCode | 1.0.9 / 10（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **122 个，0 失败**（118 旧 + 新增 socket 级回归 4） |

### 发布

- GitHub 发布：提交 `0300bc5` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.9 （附件 `MySing-1.0.9.apk`）。API 回读校验：asset size `17733096`、digest `sha256:d97a01a17378576b7a144bf851d7882ce67b991873784f9fec528e06604f28bd`，与本地逐字一致。

## v1.0.10 舞蹈柔化：帧间交叉淡化（2026-11-15）

### 反馈与定性

- 用户反馈（2026-11-15 12:16）：跳舞动作太僵硬。
- 定性：每人 40 帧姿势、一拍换一帧（v1.0.6 用户定版，此前“动作变化太快”后定的，**本版不动**），帧与帧之间是瞬时硬切——幻灯片感正源于此。本版只治“硬切”：不动节拍数、不动姿势图、不动整体律动（DanceMotion 的弹跳/摇摆本来就是连续的，未改）。

### 改法

- **纯函数**：`PoseCycle` 新增 `FADE_FRACTION = 0.35` 与 `blend(positionMs, bpm, frameCount, phaseOffsetBeats)`，返回 `Blend(previousIndex, currentIndex, currentAlpha)`：由 position 在当前拍内的相位驱动——相位 0 → 全上一帧（alpha 0）；相位 ≥0.35 → 全当前帧（alpha 1）；中间线性。`currentIndex` 的步进公式与 `frameIndex()` 完全同源（单测有全程一致性断言）。纯函数的位置驱动意味着暂停时相位天然冻结，淡化不会在暂停时继续跑（单测 blendFreezesWithPosition + 既有纯函数性保证）。
- **绘制层**：`MainActivity.DancerImage` 新增可选 `blend` 参数。淡化进行中（alpha < 1）时在同一 Box 里叠画两帧——抽出 `DancerFrame` 承载原有的整图变换（弹跳/摇摆/下沉/缩放），上一帧与当前帧**同 rect、同变换，只差 alpha**（各乘原 0.95 基准：上一帧 0.95×(1−α)、当前帧 0.95×α）。不做预合成，两张图的绘制开销可接受。淡化结束即回到原来的单图绘制，INVITING/STILL/无 blend 时行为与旧版逐字一致。
- **机器人例外**：调用点只在 `dancerPhase == DANCING && profile != ROBOT` 时传 blend——机器人保持硬切（机械感是它的角色设定，用户定的）。鼓掌画面（庆祝行）不传 blend，全员同步鼓掌保持齐整。小婴儿照常淡化；BabyFall 摔倒那套是整体变换、叠在两帧之上同施，不受影响。

### 新增单测（8 个，PoseCycleTest）

1. **blendStartsFullyOnPreviousFrame**：拍边界相位 0 → 全上一帧；起点处上一帧回绕到末帧。
2. **blendIsLinearThroughTheFadeWindow**：相位 0.175（窗口正中）→ alpha 0.5。
3. **blendCompletesAtThirtyFivePercentAndStays**：相位 0.35 起 alpha 恒 1，直到下一拍。
4. **blendCurrentFrameAlwaysMatchesFrameIndex**：全程扫位断言 currentIndex 与 frameIndex 一致、双索引在界内、alpha ∈ [0,1]。
5. **blendPreviousIsOneStepBehindAcrossTheWrap**：跨周期回绕处上一帧为末帧而非负数。
6. **blendDegenerateFrameCountsAreSafe**：帧数 0/1/负 → Blend(0,0,1)。
7. **blendHonoursPhaseOffset**：整拍偏移整体平移淡化，与帧周期同口径。
8. **blendFreezesWithPosition**：同位置重复求值恒等——暂停冻结的纯函数性保证。

### 交付

| 项 | 值 |
|---|---|
| APK | `MySing-1.0.10.apk`，**17,733,103 字节**，SHA-256 `331ab0836ebeb89c58a476fc08f7b8a8e98a96d35274622605658123f8b92b5e` |
| versionName / versionCode | 1.0.10 / 11（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **130 个，0 失败**（122 旧 + 新增 blend 单测 8） |

### 发布

- GitHub 发布：提交 `ebc5307` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.10 （附件 `MySing-1.0.10.apk`）。API 回读校验：asset size `17733103`、digest `sha256:331ab0836ebeb89c58a476fc08f7b8a8e98a96d35274622605658123f8b92b5e`，与本地逐字一致。

待用户真机验：跳舞时帧与帧之间应是“化”过去而不是“跳”过去；机器人仍是干脆的机械步进；暂停时小人连同淡化一起定格。

## v1.0.11 选伴舞卡片动画化（2026-11-15）

### 反馈与定性

- 用户要求（2026-11-15 12:45）：手机点歌页上选伴舞的图片卡做成动画——选人时就能看到每个小人跳舞的样子。v1.0.7 的卡片是静态站立图，本版让卡片本身动起来；点选/高亮/localStorage/提交逻辑、卡片尺寸（图高 96px）全不动。

### 改法

- **构建期合成动画 WebP**：脚本 `dancers/make_anim.py`（留在工程里）用每位角色已有的 40 帧姿势图（`res/drawable-nodpi`，与电视播放页同一套）等距抽 10 帧（第 1/5/9/…/37 帧），PIL 合成无限循环的动画 WebP：每帧 280ms、高度 420px（保持宽高比与透明通道）、有损质量 80。各帧原始宽度不一，统一贴到最宽画布（水平居中、底边对齐，保持共享地板基线）再合成。产物放 `app/src/main/assets/dancer_anim/<key>.webp`，key 与 `DancerKeys` / `/dancer-img` 同口径。
- **六个动画文件大小**：modern 144,118 B、ancient 145,292 B、girl 82,480 B、ancient_girl 87,104 B、baby 56,950 B、robot 161,748 B，合计 677,692 B（单文件目标 <600KB、合计 <3MB，均大幅达标，未触发减帧/降尺寸）。
- **服务端**：新增 `DancerAnims`（照 `DancerImages` 模式：key 校验、未知 key 404）与路由 `GET /dancer-anim/<key>`，与静态图共用 handle() 的二进制绕行块，按路由回 `Content-Type: image/webp`。字节由 KaraokeApp 从 assets 读一次并缓存（`dancerAnimProvider`），不逐请求读盘。
- **点歌页**：六张卡的 `<img>` 改用 `/dancer-anim/<key>`，加 `onerror` 回落到 `/dancer-img/<key>` 静态图（动画加载失败不许开天窗），其余一字未动。

### 新增/更新单测（9 个）

1. **DancerAnimsTest（6 个，新增）**：六个 key 全部解析、pathFor 往返、未知/大写/带后缀 key 不解析、其他路径不解析、动画与静态图两条路由前缀互不相交、asset 路径与打包文件名口径一致。
2. **KaraokeHttpServerSocketTest（+3，真 socket）**：`GET /dancer-anim/modern` 返回 200 + `image/webp` + 假载荷字节逐字往返（含非 UTF-8 字节）；未知 key 404；合法 key 但服务端无此资源 404（页面据此回落静态图）。
3. **PhonePageTest（更新 1 个）**：选伴舞卡断言改为动画源 `/dancer-anim/<key>` + `onerror` 回落 `/dancer-img/<key>`，data-who 点选链与旧断言保持。

### 交付

| 项 | 值 |
|---|---|
| APK | `MySing-1.0.11.apk`，**18,428,561 字节**，SHA-256 `c6340ea150dc1b0072350aa032ca0fe81f40f17c985722dd80fd6b3becf88fcb` |
| APK 增量 | 较 v1.0.10（17,733,103 B）+695,458 B ≈ 六个动画 677,692 B + 路由/页面代码增量；aapt 实测六个 `assets/dancer_anim/*.webp` 均在包内、大小与源文件逐字一致 |
| versionName / versionCode | 1.0.11 / 12（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **139 个，0 失败**（130 旧 + 新增 9） |

### 发布

- GitHub 发布：提交 `ebfdb37` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.11 （附件 `MySing-1.0.11.apk`）。API 回读校验：asset size `18428561`、digest `sha256:c6340ea150dc1b0072350aa032ca0fe81f40f17c985722dd80fd6b3becf88fcb`，与本地逐字一致。

待用户真机验：手机重新扫码打开点歌页，选伴舞六张卡应都在循环跳舞；点谁选谁与电视出场规则不变。

## v1.0.12 相扑手换人 + 全员命名（2026-11-15）

构建日期：2026-11-15（America/New_York）。两件事：①现代女孩下场，日本相扑手顶替她的阵容位置（全套素材新生产）；②六位伴舞全部改用艺名。其余功能一律未动。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.12.apk` |
| 大小 | 18,831,550 字节（较 v1.0.11 的 18,428,561 增 402,989 B：相扑帧/单帧/动画体量大于小女孩所致） |
| SHA-256 | `f0e9e67cdb0552964b803d5254bd431b01af126091378ad909239b8df179ff2e`（前缀 `f0e9e67c`） |
| versionName / versionCode | 1.0.12 / 13（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **145 个，0 失败**（139 旧 + DancerKeys 阵容/命名 4 + DanceMotion 相扑律动 2；PhonePage 卡片断言同步更新） |
| 资源校验 | aapt2 资源表实测舞者条目 **252**（与 v1.0.11 持平）= 240 姿势帧 + 6 单帧 + 6 邀请帧；其中 sumo 42 条、modern_girl 0 条 |

### 相扑手全套生产（定版母版 v5：灰腰带 + 白前襟，用户 2026-11-15 12:57 定版）

- **站立单帧**：从定版母版 rembg 抠图，内容高 500px、画布 305×600，即鼓掌排与手机静态图用的 `dancer_sumo.png`；500px 同时是姿势帧的缩放锚点（与各角色"单帧站姿高 = 姿势 target_h"的既有口径一致）。
- **姿势表 8 张**（poses-sumo-a…h，每张 5 姿、横排、深藏青底，均以母版为参考图生成）：踏步/四股、沉晃、深蹲、拍手、推掌、转身、挥手、撒盐、拍肚皮、竖拇指、指天、V 字庆祝等，全是合大体型的沉稳动作，无腾空无劈叉。生成坏版修补：C 表初版第 3/4 姿重复、D 表初版第 5 姿只张一臂，各重生成 1 次后采用新版（旧版移入 `poses/rejected/`，不进管线）。
- **抠图**（新脚本 `poses/cutout_sumo.py`，复用 v1.0.5 的 `cutout_poses` 分离管线）：40 帧共用同一缩放（最高帧内容高 → 500px，scale 0.5562）、同一画布 468×600、脚底基线距底 12；质量守卫通过（alpha 质量最小 180,994 / 中位 231,264，无近空帧），逐帧总览目检无缺肢、无邻座碎片。**一处镜像修补**：A 表两个四股抬腿生成成了同侧腿，帧 _02 做水平翻转成左右一对（角色正面左右对称，翻转不可见）。WebP q93 进资源，PNG 母版留 `poses/frames_png/`。
- **邀请帧**：单人邀请图（一臂前伸掌心向上“请”+ 微鞠躬，灰带白襟与母版一致）rembg 抠图，内容高对齐 500、同画布。
- **律动**：`DanceMotion.Profile.SUMO` 新档——沉、稳：左右沉晃为主（半频摇摆 ±4.5°、一周期两拍）、弹跳低而钝（压平正弦、峰值 0.30）、每拍落点带 0.10 膝沉（sinkFraction）；无摔倒。帧间交叉淡化照常（非机器人，v1.0.10 的调用点按 `profile != ROBOT` 天然生效）；鼓掌/喘气/邀请走通用真人分支。
- **动画卡**：`dancers/make_anim.py` 生产范围 girl → sumo（参数不变：抽 10 帧、280ms、420px 高），产物 `assets/dancer_anim/sumo.webp` 120,432 B；其余五人重跑结果与 v1.0.11 逐字同大小（管线确定性）。

### 阵容与命名落地

- `DancerKeys` 新增 `SUMO="sumo"` 顶替 `GIRL`（`ALL` 顺序不变位：modern / ancient / **sumo** / ancient_girl / baby / robot）；现代女孩的 40 帧 + 单帧 + 邀请帧 + 动画资源全部移出 APK（工程 `dancers/` 源图保留）。服务端 `DancerImages`/`DancerAnims` 走 `DancerKeys.isValid` 校验，换人自动生效；鼓掌排由 `Dancers.ALL` 驱动，自动换成相扑站立帧。
- **旧 "girl" 选择回落**：TV 侧 Prefs 写入时就校验 key、读取后经 `Dancers.byKey` 兜底；手机 localStorage 里的旧值在新页面上不再对应任何卡片、提交会被服务端 400 拒掉——两条路都回落默认春丽，不崩（DancerKeysTest 守住此口径）。
- **全员艺名**（`Dancers.label` + `DancerKeys.LABELS` + 手机点歌页卡片文字三处同步）：现代女=**春丽**、古代女=**林语嫣**、相扑手=**姿三四郎**、古代女童=**小蛮**、小婴儿=**哪吒**、机器人=**瓦力**。key 不变，只换显示名。

### 发布

- GitHub 发布：代码提交与本报告提交已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.12 （附件 `MySing-1.0.12.apk`）。API 回读校验见发布后记录（asset size / digest 与本地逐字一致）。

待用户真机验：手机点歌页选伴舞第三张卡应是姿三四郎在跳（动画卡）；点他的歌上电视，伴舞是相扑手沉晃踏步；唱完鼓掌排里站的是相扑手；其余五人卡片名字应分别是春丽、林语嫣、小蛮、哪吒、瓦力。

## v1.0.13 中英双语切换（2026-11-15）

构建日期：2026-11-15（America/New_York）。动因：用户的儿子伟霖（William）看不懂中文。用户已确认范围（2026-11-15 13:01–13:02）：电视首页加中英切换、手机点歌页每台手机各自切换、服务端提示跟手机语言走。本版只做语言，不动任何功能行为。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.13.apk` |
| 大小 | 18,831,558 字节（较 v1.0.12 的 18,831,550 仅 +8 B：纯文案/逻辑增量，无新素材） |
| SHA-256 | `138f86d961451f7bc77f52b20f4819a73d20fcb2a2cfeccf8e3837a9be2f1ca0`（前缀 `138f86d9`） |
| versionName / versionCode | 1.0.13 / 14（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **160 个，0 失败**（145 旧 + 新增 15；PhonePage 旧断言 1 处随卡片结构同步更新） |

### 电视端

- **字符串表**：新建 `i18n` 包——`UiLang`（zh/en + parse，缺省/未知一律中文）、`TvStrings`（**49 个 key**，zh/en 两张表 key 对齐，缺 key 由测试守红）。MainActivity 全部用户文案改走 `s(TvKey.…)`：首页入口与状态行、选歌页 chips、播放页控制条/下一首横幅/正在唱行/换歌倒计时/播放错误行、不唱了确认框、鼓掌空档页、常驻二维码角标、页脚 credit。**诊断行按规格保留中文现状**（技术小字）。
- **切换开关**：首页标题行右侧（大二维码左侧）竖排两个 chip「中文 / EN」，各自用自己的语言标注、当前语言金色高亮，与既有状态区不冲突；选择写入 `Prefs.uiLangCode` 持久化，重启保持，切换即时全界面生效。
- **细节**：下一首横幅改由 `PlayQueue.nextUpText(lang)` 从字符串表生成（中文格式与旧版逐字一致，旧测试不改即过）；电视自点歌的点歌人显示名随语言（电视 / TV）；**歌名、歌手名是文件名数据，一律不翻译**，只经模板的 %s 槽位原样穿过。

### 手机点歌页

- 页面顶部（名字门与主区之外，两阶段都够得着）加「中文 / EN」小开关；选择存本机 `localStorage mysing_lang`，**每台手机独立**——伟霖的手机切英文，其他客人的手机仍是中文，互不影响，也不读电视的设置。
- 全页文案进 JS 内 `I18N` 字典（zh/en 各 **32 个文案键 + 6 个伴舞名**）：标题、名字门、已点歌单面板（含我的位次/徽章/删按钮/空状态）、搜索占位、筛选 chips、选伴舞区、点歌按钮、重复点歌提醒、发送失败提示、电视重启刷新提示，切换时静态文案（data-i / data-iph / data-dancer）与队列面板一并重渲染。
- 伴舞英文名与电视端共用同一套映射（权威在 `DancerKeys.LABELS_EN`，页面内联同名表、测试双边钉死）：Chun-Li / Lin Yuyan / Sanshiro / Xiaoman / Nezha / WALL-E。

### 服务端提示双语清单（`ServerStrings`，5 条）

点歌/删歌/选伴舞请求在 JSON 里带 `lang` 字段（删歌、收藏无回执文案，不带），服务端按语言回提示；没带 lang 的老页面照旧中文。

| 场景 | 中文 | English |
|---|---|---|
| 点歌成功（马上轮到） | 马上开唱！ | You're up — singing now! |
| 点歌成功（排队） | 已加入，前面还有 X 首 | Added — X song(s) ahead of you |
| 没填名字点歌 | 请先输入你的名字 | Please enter your name first |
| 歌不存在 | 找不到这首歌 | Song not found |
| 选伴舞参数不对 | 名字或伴舞选择不对 | Invalid name or dancer choice |

### 新增/更新单测（15 个）

1. **StringTablesTest（6 个，新增）**：TvStrings / ServerStrings 的 zh、en 两表 key 集合与枚举全集逐一相等（缺 key 即红）、双侧无空串、带参模板渲染抽查（歌库数/调值/倒计时/正在唱行含中文歌名原样穿过）、服务端 5 条提示中英逐条断言、UiLang.parse 缺省中文。
2. **KaraokeHttpServerSocketTest（+4，真 socket）**：不带 lang 点歌回中文「马上开唱！」；`lang=en` 回「You're up — singing now!」；排队计数中英各一条（「已加入，前面还有 1 首」/「Added — 2 song(s) ahead of you」）；404 错误文案跟语言走（找不到这首歌 / Song not found）。
3. **PhonePageTest（+3、更新 1）**：语言开关存在且在名字门之前、`mysing_lang` 读写、双语字典关键文案抽查（每区至少一条 × 两语）、英文伴舞名与 DancerKeys 口径一致、点歌/选伴舞请求体带 `lang:ui`；伴舞卡断言随 data-dancer 结构更新。
4. **DancerKeysTest（+1）**：LABELS_EN 六名齐全、未知 key 回落 Chun-Li。
5. **PlayQueueTest（+1）**：英文横幅 `Next up: … (ordered by …)`，中文歌名原样不译。

### 发布

- GitHub 发布：代码提交 `020c5d1`、报告提交 `e1d6bcc` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.13 （附件 `MySing-1.0.13.apk`）。API 回读校验：asset size `18831558`、digest `sha256:138f86d961451f7bc77f52b20f4819a73d20fcb2a2cfeccf8e3837a9be2f1ca0`，与本地逐字一致。

待用户真机验：电视首页点「EN」，全界面变英文、重开 App 仍是英文；伟霖的手机在点歌页点「EN」，页面变英文且点歌回提示是英文，其他手机不受影响；电视切回中文一切如旧。

## v1.0.14 掌声换血（2026-11-15）

构建日期：2026-11-15（America/New_York）。动因：用户原话（13:20）“掌声太难听了”。旧掌声自 v1.0.0 起就是程序合成的带通噪声爆发按节拍等间隔叠放（22.05 kHz、3.2 秒），规整得假、且高频刺耳。本版整体换掉声音本体，触发与画面逻辑不动。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.14.apk` |
| 大小 | 19,025,608 字节（较 v1.0.13 的 18,831,558 增 194,050 B，几乎全是新掌声 WAV 335,204 B 替换旧 141,164 B 的差额） |
| SHA-256 | `d1baade066244feff39dc95c833d2a5e1ed218bac778a199d66c9a8df3ad54a8`（前缀 `d1baade0`） |
| versionName / versionCode | 1.0.14 / 15（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **162 个，0 失败**（160 旧 + 新增 2） |

### 新掌声合成（`audio/make_applause.py`，Python + numpy/scipy，固定种子 20261115 可复现）

- **单次拍手模型**：白噪声过 3 阶 Butterworth 带通（每下随机抖动，主体 850–2700 Hz、少数“前排”拍手亮到 3300 Hz）；包络约 1 ms 快起音 + 指数衰减（tau 9–18 ms，实际可闻长度约 40–80 ms）；40% 的拍手带一个 8–20 ms 偏移、30–50% 音量的“双掌错位”轻击（flam）；12% 的事件是双连击（90–160 ms 后第二下，55–80% 音量）。
- **人群调度**：非齐次泊松过程（thinning），速率包络即人群密度：前 0.4 秒从峰值的 34% 涨满（约 175 下/秒，相当于四五十人热烈鼓掌）、中段饱满带 ±7% 自然起伏、2.7 秒后按时间常数 0.5 秒指数稀疏收尾。全程共 **574 个拍手事件**（含双连击）。
- **后处理**：6.8 kHz 二阶低通轻微柔化高频；tanh 软限幅加密度而不爆；整体 RMS 约 **-16.2 dBFS**（与归一化后的歌曲响度大致齐平）、峰值 **-1.0 dBFS**、零削波；末尾 120 ms 余弦渐弱到真零（实测最后 30 ms 已静音、3.6–3.8 秒段 RMS -61 dB），尾巴绝不被切。频谱实测 82.7% 能量落在 900–2500 Hz 拍手主带。
- **格式**：44.1 kHz / 16-bit / 单声道 WAV，恰好 **3.800 秒**，335,204 字节；写入 `app/src/main/assets/applause.wav`（同名替换），另在工程根留 `applause-v2.wav` 同一文件供试听。APK 内实测与源文件逐字一致。

### 时长对齐结论

鼓掌画面的时长**不由声音长度驱动**，而由 `MainActivity` 的常量 `APPLAUSE_MS` 驱动，本版随新声从 3200 改为 **3800**，三处使用全部自动对齐：

- **无下一首**：庆祝画面在播放页停留 `APPLAUSE_MS + 300` = 4.1 秒才回首页 > 声音 3.8 秒，稀疏尾巴完整播完；
- **小人鼓掌动画窗口**：`APPLAUSE_MS + 200` = 4.0 秒，覆盖整个声音；
- **有下一首**：换歌间隙是固定 5 秒倒计时，掌声在其中并发播放，3.8 秒 < 5 秒，尾音落完还留约 1.2 秒给下一位准备。

触发点不变：仍只有整首自然唱完才触发（`onSongEndedNaturally`），“不唱了”走 `quitCurrent`、没有掌声，本版未动任何触发逻辑。

### 旧合成清理

旧 `applause.wav`（141,164 B、22.05 kHz）已被新文件同名替换；App 内从来没有运行时合成代码——播放一直是 `MediaPlayer` 直读 asset（`playApplause()`），无其他残留可删。v1.0.0 当年的离线生成脚本未入库，无从删起。

### 新增单测（2 个，`audio/ApplauseAssetTest`）

1. **格式与时长**：从测试工作目录读真实 asset、手工解析 RIFF/fmt/data 块，断言 PCM / 单声道 / 44100 Hz / 16-bit、时长落在 3.5–4.0 秒。
2. **电平与收尾**：断言整体 RMS 落在 -24..-10 dBFS、峰值落在 0.5..1.0；尾部 0.8 秒 RMS 小于中段 70%（稀疏收尾）、最后 30 ms 最大幅度 < 0.02（落在静音、未被切断）。（初版断言曾用“尾部峰值 < 中段 RMS”，被真实感的稀疏尾巴里一记响亮的单下拍手证伪——那正是真房间的声音，已按此口径修正。）

### 发布

- GitHub 发布：代码提交 `f342456` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.14 （附件 `MySing-1.0.14.apk`）。API 回读校验：asset size `19025608`、digest `sha256:d1baade066244feff39dc95c833d2a5e1ed218bac778a199d66c9a8df3ad54a8`，与本地逐字一致。

待用户真机验：唱完一首完整的歌，掌声应是人群感的——开头哗地起来、中间饱满、最后稀稀拉拉几下落完，不刺耳；不唱了切歌时仍无掌声。

## v1.0.15 红字残留修复（2026-11-15）

构建日期：2026-11-15（America/New_York）。动因：用户 13:33 截图——5 Seconds of Summer《Youngblood》正在正常播放（playing=true、进度 5/203s 在走、歌词金扫正常），底部却整首挂着橙红字「播放错误：ERROR_CODE_FAILED_RUNTIME_CHECK: Unexpected runtime error」，诊断行 sink=plain-retry。即开播首试失败、自愈切备用通道后已播好，但 v1.0.3 定的"错误永不自动隐藏"让横幅成了误导性残留。本版只修显示判定，播放与自愈行为一律未动。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.15.apk` |
| 大小 | 19,025,594 字节（较 v1.0.14 的 19,025,608 仅 -14 B，纯逻辑小改） |
| SHA-256 | `66431371a3ac92faa8285c90722995d8d3cb830f109236b0ec36ad0e618902d4`（前缀 `66431371`） |
| versionName / versionCode | 1.0.15 / 16（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **170 个，0 失败**（162 旧 + 新增 8） |

### 修复：ErrorDisplayPolicy（新增纯类，`audio/ErrorDisplayPolicy.kt`）

判定输入：是否有错误记录、FallbackStateMachine 路径、以及一帧实时观测（READY / isPlaying / 播放位置）。规则：

- **无错误** → 不显示（并顺手清掉内部闩锁）；
- **FAILED 路径**（备用通道也挂）→ **永远显示**，那是真故障，必须留给用户看；
- **PLAIN_RETRY 路径** → 显示到"恢复被确认"为止：READY + isPlaying + 位置比上一帧观测前进，三者齐了即判恢复、横幅清除；清除后**闩锁**到本首结束——之后用户暂停或短暂卡顿都不会把红字招回来（小字诊断行仍保留 sink=plain-retry，降级事实有据可查）；
- CUSTOM 路径带错误 → 显示（该状态只在错误处理瞬间存在，保守处理）。

接线：`PlayerController` 新增 `visibleError()`（读实时播放器状态喂判定类，返回应显示的错误文本或 null）；`load()` 与 `handleError()` 都调 `errorDisplay.reset()`——新歌、新错误都重新武装横幅。`MainActivity` 播放页沿用现有 33ms 轮询回路顺带刷新 `errorBanner` 状态，诊断区改读它（不再直读 `lastError`）。

### 换歌重置核对（任务第 3 项）

现状本来就已重置、无需改动：`PlayerController.load()` 每首新歌都清 `lastError` 并 `fallback.onNewLoad()` 回到 CUSTOM。本版新增的 UI 侧 `errorBanner` 状态也在 `startSong()` 里同步清零，上一首的残留不会带进下一首。

### 新增单测（8 个，`audio/ErrorDisplayPolicyTest`）

1. **无错误永不显示**：三条路径 × hasError=false 全 false。
2. **未恢复继续显示**：备用通道还在 buffering / READY 但没播 / 在播但位置不动（卡死），红字都在。
3. **恢复推进即清除且闩锁**：位置在 READY+playing 下前进 → 清除；之后暂停、buffering 都不再复现。
4. **前进必须在 playing 时观测到**：暂停期间的位置跳变（seek）不算恢复；开始播且继续前进才清。
5. **FAILED 永远显示**：即使 READY+playing+位置在走（理论组合）也照显。
6. **CUSTOM 带错误显示**：保守口径钉死。
7. **reset 忘掉闩锁**：恢复后 reset，新一轮必须重新确认推进才再清。
8. **错误记录本身被清也复位**：hasError=false 一帧即清闩锁，下一条错误从未恢复状态开始。

### 发布

- GitHub 发布：代码提交 `cdfdd94`、报告提交 `a8ce540` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.15 （附件 `MySing-1.0.15.apk`）。API 回读校验：asset size `19025594`、digest `sha256:66431371a3ac92faa8285c90722995d8d3cb830f109236b0ec36ad0e618902d4`，与本地逐字一致。

待用户真机验：再遇开播首试失败、自愈切 plain-retry 播好的歌（如截图那首 Youngblood），红字应在开播确认推进后（约一两帧轮询内）自动消失，只剩诊断小字里的 sink=plain-retry；若某首歌备用通道也播不出来，红字应整首保留。

## v1.0.16 真掌声打包（2026-11-15）

构建日期：2026-11-15（America/New_York）。动因：用户 13:35 试听 v1.0.14 的合成掌声后只回了三个字——"掌声不象"。合成路线就此作废，改用真实录音：从 Wikimedia Commons 取两段公有领域真掌声，各剪成 3.8 秒试听（A 大场版、B 小场版），用户 13:36 亲自试听后选定 **A 大场版**。本版只换 asset 一个文件，播放路径与全部对齐常量一律未动。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.16.apk` |
| 大小 | 19,025,883 字节（较 v1.0.15 的 19,025,594 仅 +289 B，新 wav 大 288 B + 版本号） |
| SHA-256 | `6e61e0c827865aa46ce479b4f5821d58336e550472c0d18cf56198a3e02e02a2`（前缀 `6e61e0c8`） |
| versionName / versionCode | 1.0.16 / 17（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **170 个，0 失败**（个数不变，`ApplauseAssetTest` 按真录音口径更新，见下） |

### 掌声来源与加工

- **来源**：Wikimedia Commons 公有领域录音《Slow starting applause》（由 pdsounds.org 提供，Public domain；原始文件 `File:Slow starting applause.ogg`）。用户试听落选的 B 版出自同站《Applause i.ogg》（同为公有领域）。
- **加工**：截取原录音 12 秒处起 3.8 秒；淡入 0.3 秒、淡出自 2.3 秒起 1.5 秒；转 44.1 kHz / 单声道 / 16-bit WAV；整体响度对齐到 **RMS -16.2 dBFS、峰值 -1.0 dB**，与归一化后歌曲电平齐平。
- **成品**：工程根 `applause-final-a.wav`（335,492 B，SHA-256 `2076fcf2a872487e28644b395f8471f7557b3047a5d2ad5169dc3f2addc795f3`），已同名替换 `app/src/main/assets/applause.wav`；解包校验 APK 内文件与母带逐字一致。时长仍是 3.8 秒，`APPLAUSE_MS=3800` 等对齐常量未动，触发点不变（整首唱完才有，"不唱了"没有）。

### 测试更新（`audio/ApplauseAssetTest`，仍 2 个）

类注释与断言口径从"离线合成产物"换成真录音母带实测值：时长断言收紧到 3.7–3.9 秒（实测 3.803）；RMS 断言 -20..-13 dBFS（实测 -16.2）、峰值 0.75..0.98（实测 0.891）；收尾保留"尾 0.8 秒 RMS < 中段 70%"（实测比值 0.36），新增"末 100 ms RMS < -35 dBFS"（实测 -40.7），"末 30 ms 最大 < 0.02"照旧（实测 0.0061）。

### 发布

- GitHub 发布：代码提交 `eca9962` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.16 （附件 `MySing-1.0.16.apk`）。API 回读校验：asset size `19025883`、digest `sha256:6e61e0c827865aa46ce479b4f5821d58336e550472c0d18cf56198a3e02e02a2`，与本地逐字一致。

待用户真机验：唱完一首完整的歌，掌声应是真人群鼓掌——他已试听选定的就是这一段；响度应与歌声齐平，不再是合成味。

## v1.0.17 姿势重排（2026-11-15）

构建日期：2026-11-15（America/New_York）。动因：v1.0.10 的交叉淡化上线后，用户真机仍报"动作还是不连贯"，并于 13:42 在选项卡上点选确诊为**「姿势乱跳，前后接不上」**——40 帧是图集格子顺序、不是舞步顺序，淡化治不了顺序病。本版只重排帧序，帧图本身一张不换、不重绘，播放时序（每拍一帧、淡化比例、机器人步进例外、三段状态）一律不动。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.17.apk` |
| 大小 | 19,025,886 字节（较 v1.0.16 的 19,025,883 仅 +3 B——无素材变动，只有顺序表代码与版本号） |
| SHA-256 | `9cb5af095a7a35fe9cb654863831baf82e1a678ba2dbb44af337ce04ea486922`（前缀 `9cb5af09`） |
| versionName / versionCode | 1.0.17 / 18（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **179 个，0 失败**（170 旧 + 新增 `DancerPoseOrderTest` 9 个，见下） |

### 重排方法（离线工具 `dancers/resequence.py`，可复跑）

1. **距离**：每位舞者的 40 帧先按电视渲染的实际几何合成到统一画布（固定高度、底部居中），缩到 46×60 缩略图，帧间距离 = 预乘 RGBA（RGB 先乘 alpha，alpha 通道本身也计入）的逐像素 RMS 差——透明像素不贡献，轮廓移位/变形代价大、近似姿势代价小。
2. **求解**：在 40 帧上求闭环巡回使相邻总代价最小（回边 末帧→首帧同样计入）：多起点贪心最近邻（每个候选第二帧各跑一次 + 300 次随机重启）后 2-opt 改进到无可改进。**帧 0（中立站立帧）钉在巡回首位**——开唱时从站立姿势起舞，尾奏站立帧也正是它。
3. **产物**：`dancers/resequence_orders.json`（机器可读顺序 + 代价）与下方 Kotlin 字面量逐字核对一致。

### 六人重排前后平均相邻代价（闭环 40 条边的均值，工具实跑）

| 舞者 | 重排前 | 重排后 | 降幅 |
|---|---|---|---|
| 春丽（modern） | 0.2625 | 0.2116 | −19.4% |
| 林语嫣（ancient） | 0.2835 | 0.2276 | −19.7% |
| 姿三四郎（sumo） | 0.2359 | 0.1838 | −22.1% |
| 小蛮（ancient_girl） | 0.2051 | 0.1658 | −19.2% |
| 哪吒（baby） | 0.1879 | 0.1484 | −21.0% |
| 瓦力（robot） | 0.2976 | 0.2565 | −13.8% |

说明：降幅不是数量级的——图集里的姿势本身差异就大，最优闭环也只能把"最不像邻居的邻居"尽量配对；真正的观感要靠用户眼睛验（见验货件）。

### 代码落点

- 新增 `ui/DancerPoseOrder.kt`：六人顺序表（键为 `DancerKeys`）+ `orderFor(key)`，未知键回落恒等序。
- `ui/PoseCycle.kt`：新增吃 `order: List<Int>` 的 `frameIndex` / `blend` 重载——拍步计算与原函数完全一致，只把步号经顺序表映射（第 k 拍显示 `order[k mod 40]` 号帧，淡化的 previous 同样映射，跨环淡化从巡回末帧回到首帧）。原有恒等序函数一字未动，既有 16 个 PoseCycle 测试原样通过。
- `ui/MainActivity.kt`：播放页两处调用（frameIndex 与 blend）改传 `DancerPoseOrder.orderFor(dancer.key)`，其余不动。

### 帧号假设核查（任务要求先查再动）

- **BabyFall 与帧号无关**：它在 `DanceMotion.pose()` 里只吃绝对拍数，算的是整体姿态变换（倾倒/躺平/弹起的旋转与下沉），从不引用帧号；帧选择是 MainActivity 里与之正交的另一条线。重排不影响摔倒节奏，无需改动。
- **站立帧不经 PoseCycle**：`DancerActivity.STILL_FRAME = 0` 在 MainActivity 里直接取 `dancer.frames[0]`，重排只作用于 DANCING 阶段的 PoseCycle 映射，帧 0 本人仍是站立帧；且顺序表首位钉的正是帧 0，跳舞↔站立衔接不跳。
- **鼓掌帧序列不在范围**：鼓掌画面用的是每人的单张立绘 + `DanceMotion.clapPose` 整体变换，本来就没有帧序列，未动。手机选人动画卡（assets/dancer_anim）是构建期抽帧的静态素材，本版未重做，仍按旧序抽帧播放——它只是选人预览，不影响电视跳舞。

### 新增测试（`ui/DancerPoseOrderTest`，9 个）

六人顺序表均为 0..39 的真排列（无重复无缺失）；每人巡回首位为帧 0；未知/已退役键（"girl"）回落恒等序；`PoseCycle` 按序取帧逐拍等于顺序表且 40 拍绕回；按序结果恒等于"恒等步号经顺序表映射"；按序淡化的 current/previous 是舞步邻居、alpha 与恒等版逐点一致、跨环 previous 为巡回末帧；恒等序与旧行为逐点等价；空顺序表安全；按序取帧同样是位置的纯函数（暂停冻结）。

### 验货件

`pose-order-preview.webp`（工程根，559,816 B）：春丽 40 帧按**新顺序**拼成的循环动画（`dancers/make_pose_order_preview.py`，280 ms/帧、高 420 px，与 make_anim 同路子），供用户在装机前先肉眼验新序是否顺。

### 发布

- GitHub 发布：代码提交 `6c80d8c` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.17 （附件 `MySing-1.0.17.apk`）。API 回读校验：asset size `19025886`、digest `sha256:9cb5af095a7a35fe9cb654863831baf82e1a678ba2dbb44af337ce04ea486922`，与本地逐字一致。

待用户真机验：唱一首看小人 — 姿势应顺着一条舞步链走，不再前后乱跳；先看工程根的 pose-order-preview.webp（春丽新序循环）也能验个大概。若仍觉跳，说明图集姿势本身跨度太大、靠重排已到上限，下一步就得考虑补画中间姿势（另议）。

## v1.0.18 手机点歌页搜索联想（2026-11-15）

构建日期：2026-11-15（America/New_York）。动因：用户 14:00 提出的朋友聚会场景需求——按歌名搜索时，输入第一个字就要在下面列出歌名带这个字的歌，点一下就点上，不用输完全名。本版只做这一个功能，电视端不动。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.18.apk` |
| 大小 | 19,025,881 字节（较 v1.0.17 的 19,025,886 为 −5 B——只有页面脚本、一个 JSON 字段与版本号变动，无素材变动，包体差异来自打包时间戳/对齐） |
| SHA-256 | `fe8615044cd01ed94bc4fd0ad36784d02162808c43fa93a980df2016a068b565`（前缀 `fe861504`） |
| versionName / versionCode | 1.0.18 / 19（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **185 个，0 失败**（179 旧 + 新增 6 个，见下）；另有 Node 离线校验 15 项全过（见下） |

### 实现方式：纯前端过滤（全量歌单一次拉取，逐键本地联想）

先查的现状：点歌页原搜索是逐键请求服务端 `/api/songs?q=` 过滤（无防抖、旧响应可能盖新响应）；而 `/api/songs` 无参时本就能一次返回全量歌单（收藏/最近模式早已这么用），唯一缺口是拼音首字母键只在服务端。本版据此选纯前端：

- **服务端（唯一改动）**：`/api/songs` 每首歌的 JSON 补 `pin` 字段 = `PinyinInitials.initialsOf(artist + title)`。`initialsOf` 是逐字映射，拼接串的包含检查恰好覆盖服务端 `matches()` 的三项检查（歌手键/歌名键/拼接键），口径不退化。
- **页面**：进页（名字门禁通过）时 `loadCatalog()` 一次拉全量歌单缓存；搜索框每次 `input` 即时用纯函数 `suggestRank` 本地算联想——第 1 个字就出结果，无网络等待、无过期响应问题。匹配口径：歌名/歌手子串包含（任意位置）+ 拼音首字母（查询去空格后比 `pin`，`fh cq` 也能命中）；语言/性别筛选 chip 对联想同样生效，与主列表口径一致。排序三档：歌名以输入开头 → 歌名/歌手子串命中 → 拼音命中；上限 20 条，超出追加一行不可点提示（新 i18n key `sugMore`：还有更多结果，继续输入缩小范围 / More matches — keep typing to narrow it down）。
- **点中即点歌**：联想条目整条可点（17px 字、14px 上下内边距的大点击区），显示「歌名 — 歌手」；点击走既有 `order()` 通道（回执马上开唱！/已加入，前面还有 X 首、重复点歌提醒一律照旧），随后清空搜索框与联想列表并刷新主列表。
- **布局**：联想框 `#sug` 固定在搜索框正下方（筛选 chip 之前），`max-height:42vh` 内部滚动，出现/消失不顶动搜索区。
- **不退化核对**：按歌手/分类浏览、已点歌单面板、伴舞选择、中英切换、名字门禁的代码路径未动；切语言时联想按新语言重算（提示行随之换语言），点收藏/最近 tab 时联想收起。

### 测试与验证

- **Node 离线校验（`tools/check_suggest.js`，可复跑）**：从 PhonePage.kt 原文抽取 `SUGGEST-BEGIN/END` 标记间的出厂 `suggestRank` 函数本体（不是副本），用真实歌名 fixture（张信哲-爱如潮水、凤凰传奇-最炫民族风、周杰伦-青花瓷、王菲-致青春、Adele-Hello，`pin` 值与服务端真实字表对齐）跑 15 项断言全过：第一个字「爱」即命中、多字渐进缩小（爱→爱如→全名）、「青」时青花瓷（开头）排致青春（中间包含）之前、拼音 `zxz`/`fhcq`/`fh cq`（带空格）均命中、语言/性别筛选生效、空白查询不出列表、25 条命中截断 20 条且 more 标记正确。写作中还抓到一个 fixture 笔误（小情歌的「情」≠「青」），换成致青春后通过——函数本身无误。
- **服务端 socket 端到端（新增 2 个）**：`songsEndpointCarriesPinyinKeys` 真实 socket 拉 `/api/songs`，断言中文歌 `pin` 为真实字表算出的 `zxzarcs`、英文歌 `adelehello`；`suggestionPickFlowLandsInQueue` 按页面真实流程走完一遍——拉目录、取「爱」开头的歌、POST 下单（点歌人小明），断言回执「马上开唱！」且队列里确有此歌、点歌人无误。
- **页面结构（新增 4 个 PhonePageTest）**：联想框位于搜索框之下/筛选之前且内部滚动、条目「歌名 — 歌手」格式；全量目录只拉一次、纯函数标记与 20 条上限在位；点联想走 `order()` 且清空搜索框；溢出提示双语齐备。

### 发布

- GitHub 发布：代码提交 `9ce091c` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.18 （附件 `MySing-1.0.18.apk`）。API 回读校验：asset size `19025881`、digest `sha256:fe8615044cd01ed94bc4fd0ad36784d02162808c43fa93a980df2016a068b565`，与本地逐字一致。

待用户真机验：朋友手机扫码进点歌页，搜歌名打第一个字（如「爱」），下方应立刻列出带这个字的歌；点任意一条即点上、回执照旧、搜索框自动清空。拼音首字母（zxz、fh cq）和中英切换下的提示行也顺手验一下。

## v1.0.19 电视端版面与遥控队列管理（2026-11-15）

构建日期：2026-11-15（America/New_York）。动因：用户 2026-11-15 14:04–14:05 连发三条新规——“在电视右也列出已点的歌，拿遥控器的人可以删歌、切歌”“将二维码固定在右上面”，并在切歌口径选项里点选“两个都要”（跳过当前 + 队列置顶都要）。**两条旧规就此推翻作废**：① “队列只在手机、电视只显示下一首横幅”（v1 原案）→ 电视播放页右侧常驻已点歌单面板；② “不插歌”（2026-11-14 21:50 定）→ 电视遥控可把队列中的歌置顶为下一首。置顶是**电视遥控专属**：手机点歌页与服务端接口一律未加（服务端源码 grep `promote` 为 0 处，手机仍只能点歌与删歌）。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.19.apk` |
| 大小 | 19,042,264 字节 |
| SHA-256 | `35f4309b1b92b25cd6e990cee25e3faaff9486dd011206cfa75d3389627ecae5`（前缀 `35f4309b`） |
| versionName / versionCode | 1.0.19 / 20（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **195 个，0 失败**（185 旧 + 新增 10 个，见下） |

### 做了什么

- **二维码固定右上角**：根部角落码由右下角（BottomEnd，下方留 70/88dp）改为右上角（TopEnd，上/右留 12/24dp），尺寸仍 92dp / 紧凑 72dp、“扫码点歌”标签与双语口径不变，焦点永不落码的原则不变。**首页大二维码取消**：首页标题行末尾改放同一张角落卡（行内布局，不遮语言切换钮）；选歌页改为右侧预留卡宽（88/112dp）防筛选钮与列表行滑到码下（原底部 186/224dp 留白随之取消）；播放页顶部“下一首”横幅右端预留 90/114dp 避开码区。
- **右侧已点歌单面板（仅播放页）**：舞台 Row 右侧、二维码下方（顶部留 70/88dp 避码），宽屏宽 23%。行模型为纯逻辑 `QueuePanelModel`：正在唱的标 ▶、不占序号；后面按 1、2、3… 编号，每条「歌手 - 歌名」+ 点歌人小字。当前与队列皆空时面板不渲染（不留空框）；仅有当前歌时显示 ▶ 行 + “暂无排队”。队列变化走既有 `KaraokeState.version` 状态源实时刷新，无新线程；删除/置顶都经 `KaraokeState` 落到同一 `PlayQueue`，手机端已点面板同源同步可见（已核对：手机删歌走的正是同一 `removeWaitingAt`）。小人左侧 32% 屏宽区与歌词扫光未动，只是歌词列随舞台收窄。
- **遥控删歌 / 插歌置顶**：面板等待行可聚焦；OK 展开行内动作（「下一首唱」仅对第 2 位及以后出现——已是第一位的歌置顶无意义，实际口径：**动作不出现**；「删除」恒有），焦点自动移入第一个动作，**点中动作再按 OK 才执行**，返回键先收动作、再把焦点还给控制条。删后焦点落回同位置的行（删空则回控制条），置顶后焦点回到第 1 位行。动作执行走 `PlayQueue.promoteWaitingAt`（新增纯逻辑：移到队首、其余相对顺序不变、当前歌不动、越界返回 null）与既有 `removeWaitingAt`，均经 `KaraokeState` 同步 bump。触屏点行同样展开动作。
- **焦点进出路径**：控制条按**上键** → 面板第一首等待行（代码内显式处理，不靠空间猜测）；面板内上下键在行间移动、最下行再往下由框架空间搜索落回控制条；面板内**返回键** → 先收行内动作 / 再回控制条首颗钮（暂停/继续），不退出播放页；焦点落到任意控制条钮上即视为已离开面板。面板行/动作钮获得焦点时置位 `panelFocused`，是返回键分流的依据。
- **切歌（跳过当前）**：核对现状——控制条既有「不唱了」即此功能：二次确认弹窗 → 停当前、不鼓掌（鼓掌只在自然唱完路径）→ 接下一首或回首页，行为与“切歌”一致，**未新造按钮**，中文文案仍为「不唱了」。
- **双语**：新 key 4 个全进 TvStrings 双语表（QUEUE_PANEL_TITLE 已点歌单/Queue、QUEUE_PANEL_NEXT 下一首唱/Play next、QUEUE_PANEL_DELETE 删除/Delete、QUEUE_PANEL_NO_WAITING 暂无排队/Nothing queued），既有 key 对等测试自动覆盖，另补渲染抽查；歌名歌手名照旧不翻译。

### 测试与验证

- **新增 10 个**：PlayQueueTest +5（置顶保序、置顶已在首位无变化、越界/空队列安全、置顶后横幅与接歌口径、删后再置顶序号不错乱）；QueuePanelModelTest +5（▶ 行不编号、空队列无行且面板隐藏、只有当前歌也显示、未播时从 1 编号、置顶动作仅对 index>0 提供）。StringTablesTest 既有对等/非空测试自动覆盖新 key，另加新文案渲染断言。
- **未改动核对**：手机点歌页（PhonePage.kt）与服务端（KaraokeHttpServer.kt）本版零改动（git diff 不含两文件）；服务端无置顶接口，手机无法置顶。

### 发布

- GitHub 发布：代码提交 `5f40cc5` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.19 （附件 `MySing-1.0.19.apk`）。API 回读校验：asset size `19042264`、digest `sha256:35f4309b1b92b25cd6e990cee25e3faaff9486dd011206cfa75d3389627ecae5`，与本地逐字一致。

待用户真机验：① 首页/选歌/播放/换歌间隙四处二维码都在右上角、首页不再有大码；② 唱歌时右侧面板出队列（▶ + 编号 + 点歌人），手机新点一首面板即时多一行、手机删一首面板即时少一行；③ 遥控：控制条按上进面板、OK 展开动作、「下一首唱」后横幅与面板首位即变、删除后序号顺移、返回键两段回控制条；④ 已是下一首的那首展开时只有「删除」；⑤ 英文模式下面板标题/动作文案跟随切换。焦点在真机的细微手感（面板最下行按下是否稳落控制条、触屏点行是否同步聚焦）以真机为准。

## v1.0.20 空闲随机垫场（2026-11-15）

构建日期：2026-11-15（America/New_York）。动因：用户 2026-11-15 14:13 新规——“没人点歌时就放随意歌”。**旧规就此推翻作废**：“队列空回首页、不自动乱放别的”（v1 原案）→ 凡没有真人点歌在唱、等待队列为空，电视自动随机放歌垫场，电视不冷场。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.20.apk` |
| 大小 | 19,058,643 字节 |
| SHA-256 | `ceccca8f8e6ec52a5ae1ec4ce67e1a0358347b0502d0d8ebe4a844efa3d7eb31`（前缀 `ceccca8f`） |
| versionName / versionCode | 1.0.20 / 21（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **208 个，0 失败**（195 旧 + 新增 13 个，见下） |

### 做了什么

- **状态建模**：`QueueEntry` 新增类型化来源标记 `source: EntrySource { ORDERED, FILLER }`（默认 ORDERED，真人点歌的全部既有构造一字未改）。垫场歌是独立构造的 FILLER 条目，**从不进 PlayQueue**——只活在 `state.nowPlaying` 里。鼓掌判定、下一首横幅、面板标注、让路判定全部读这个标记，不靠点歌人名字符串猜。连带好处：手机端队列 JSON 只读 PlayQueue（已核对服务端源码），垫场歌天然不出现在手机已点歌单里；垫场歌也不进「最近唱过」。
- **触发**（纯逻辑 `FillerPolicy.shouldAutoStart` 把关：开关开 + 歌库就绪 + 真队列全空 + 无正在播放/庆祝中）：(a) App 启动后歌库就绪（缓存先行与正式扫描两处都挂）且无人点歌 → 开始随机，首页自动切到播放页；(b) 真人队列唱完变空 → 掌声（属于刚唱完的真人歌）播完后无缝接随机；(c) 随机歌自然放完 → 直接再随机一首（无掌声、无换歌倒计时）。随机歌在浏览页/首页上结束时只在后台续播，绝不把用户从当前页拽回播放页。
- **让路**：垫场期间真队列恒为空，任何真人点歌（手机或电视）到达即走既有 `order()` 的“空队列立即开唱”通道，`onShouldStart` 直接 `load()` 新歌——垫场歌当场切掉，不进任何历史。真人队列非空时垫场永不启动（`queueIdle` 门）。
- **随机挑选**（纯逻辑 `FillerPicker`）：随机源 = 全部曲库索引（只用扫描目录，不读标签）；最近 8 首不重复窗口（曲库小时窗口缩为曲库数−1，单曲库也能一直放），种子可注入、单测可复现。
- **垫场歌的待遇**：唱完不鼓掌（`onSongEndedNaturally` 按来源分流，连鼓掌场面都不出）；伴舞走点歌人为空的既有默认口径 = 默认春丽；右侧队列面板把垫场歌显示为 ▶ 当前行、副标「随机」（新 TvStrings key `QUEUE_PANEL_RANDOM`，ZH 随机 / EN Random，行模型 `Row.isFiller` 承载），等待行永远只有真人点歌；顶部下一首横幅只看等待队列，垫场时无真人排队就不显示、不预告随机；播放页标题行只显示歌名、不挂“某某点的”。
- **开关**：播放控制条在小人开关旁加「🎲 随机开/关」chip（新 key `FILLER_ON/FILLER_OFF`，ZH 随机开/随机关、EN Random on/off），`Prefs.randomFillerEnabled` 持久化、默认开。关掉时若正在放垫场歌 → 立即停掉回首页空闲态（旧行为）；关着时启动 App 不自动播；重新打开且舞台空闲则立即开始垫场。遥控「不唱了」切掉垫场歌 = 直接换下一首随机（与确认弹窗“接着唱下一首”文案一致）。
- **不许动核对**：真人点歌的回执、重复提醒、鼓掌、接歌、面板删歌/置顶、手机端行为全部未改（PlayQueue 的 add/advance/promote/remove 逻辑零改动，只有 QueueEntry 加了默认字段）；服务端与手机点歌页本版零改动。

### 测试与验证

- **新增 13 个**：`FillerPickerTest` 10 个（空曲库无歌、单曲库恒放、双曲库严格交替、20 首曲库 200 连抽窗口内零重复、5 首曲库窗口缩至 4 且无饿死、reset 清历史；策略门：四道门缺一不可、鼓掌只给 ORDERED、只有 FILLER 让路、QueueEntry 默认 ORDERED）；`KaraokeStateTest` 2 个（垫场在播时来单经 onShouldStart 立即开唱且队列无垫场残影；真人歌在唱时点歌只排队不重复开唱）；`QueuePanelModelTest` +1（垫场当前行 isFiller 标记与可见性）；`StringTablesTest` 既有对等测试自动覆盖新 key，另补新文案渲染断言。
- 待用户真机验：① 冷启动 App、歌库就绪后应自动开始随机放歌并切到播放页；② 垫场中手机点一首中文歌 → 垫场歌立刻被切、真人歌开唱，回执照旧；③ 垫场歌放完不鼓掌、直接接下一首随机，面板当前行标「随机」、手机已点歌单里始终看不到垫场歌；④ 真人歌唱完 → 鼓掌 → 队列空了接随机；⑤ 控制条关掉「随机」→ 垫场歌停、回首页，重开 App 不自动播；再打开开关 → 空闲时立即开始垫场；⑥ 连放十几首垫场，留意不应短期内重歌。

### 发布

- GitHub 发布：代码提交 `8521130` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.20 （附件 `MySing-1.0.20.apk`）。API 回读校验：asset size `19058643`、digest `sha256:ceccca8f8e6ec52a5ae1ec4ce67e1a0358347b0502d0d8ebe4a844efa3d7eb31`，与本地逐字一致。

## v1.0.21 — 电视后台改舞者名（2026-11-15）

用户需求（2026-11-15 14:14）：电视上做个后台，可以改小人的名字，朋友来了改成朋友的名字。

- 首页新增「后台」入口，设置页列出六位舞者与当前显示名；遥控选中按 OK 弹系统编辑框改名（去空白、空名不存、上限 10 字），存 Prefs；页底「恢复默认名」二次确认后一键清掉全部自定义名。
- 显示名收敛为单一解析口径：有自定义名时中英模式都原样用它（人名不翻译），没有才走默认双语名。电视端标注、手机点歌页选人卡片（服务端只读下发）全部跟随；按点歌人保存的选人记录存的是舞者 key，不受改名影响。
- 手机端无改名能力：服务端无 rename 路由（源码注释与 grep 双证），改名只在电视后台。
- 产物：MySing-1.0.21.apk，19,058,663 字节，SHA-256 f3e334f4a51e4956a7c56fe03bb0910cd556f684efa1251d59cec536bfa9c58f，versionName 1.0.21 / versionCode 22，共享 keystore 签名。单测 222 个 0 失败。代码提交 88fb649 已推送；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.21 ，API 回读 asset size 19058663、digest 与本地逐字一致。
- 待用户真机验：后台改一位舞者名 → 手机重扫点歌页，选人卡片应显示新名；恢复默认后卡片回默认名。

## v1.0.22 — 舞者加动作（60 姿势）+ 节拍重音 + 三条同日追加（2026-11-15）

构建日期：2026-11-15（America/New_York）。动因：用户 2026-11-15 14:47——“我非常喜欢小人跳舞，可以多加一些动作，跳舞跟着拍子”，及同日三条追加（邀请放慢 / 没前奏直接跳 / 尾奏三段收尾，见下各单列一行）。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.22.apk` |
| 大小 | 22,246,757 字节 |
| SHA-256 | `e99d63d204d6fd782c98ebcabf533e64bdc11f3ffb315876839daa24038e35af`（前缀 `e99d63d2`） |
| versionName / versionCode | 1.0.22 / 23（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **237 个，0 失败**（222 旧口径更新 + 新增/改写，见下） |
| 舞者资源 | aapt2 实测 372 条 dancer 资源（旧 252 + 新 120） |

### 每位舞者 +20 姿势（40 → 60）

- **实际入库帧数：六人全部 60/60，无一缩水。** modern_woman / ancient_woman / sumo / ancient_girl / baby / robot 各新画 4 张表 × 5 姿（`dancers/poses/extra60/`，驱动 `gen_sheets.py`），姿势与旧 40 个明显不同（转身、踢腿、招手、跳跃、摆臂、蹲伏等）。相扑严格沿 v5 定版母图（灰腰带 + 白色前襟 + 流苏，逐帧核对无漂移）；其余五人沿各自既有母图。
- **抠图同管线同标定**（`cutout_poses60.py`）：新 20 帧与旧 40 帧共用同一角色缩放与脚底基线——五位基础舞者的缩放按 cutout_poses40 同法从原始 A/B 表反推并与已发货帧 1..10 逐帧验高（diff ≤3 px，缩放值与 v1.0.7 记录逐字一致：modern 0.573404 / ancient 0.539446 / ancient_girl 0.380299 / baby 0.314702 / robot 0.5800 共识值）；相扑 scale = 500 / 旧表最大内容高，与 40 张已发货母图验高：中位 diff 2 px，唯一离群是母图 35 号（12 px，v1.0.12 手工调整过的帧，已在脚本里改成稳健判定并点名记录）。画布高 600、底边距 12、画布宽与已发货 _40 逐人一致。
- **坏帧处理（如实记录）**：① 机器人 Y3 表初版第 4、5 人物手臂伸展过宽、核心粘连（只分出 4 个核心），整表重画（收紧手臂幅度）后通过；② 相扑 Y1 两姿同侧四股——42 号帧按既定修法水平镜像，与 41 号成左右一对；43 号撒盐姿势手边盐粒保留（属动作本身）；③ 定量 QA（藏青残留像素 + 脱离分量扫描）后定点清理（`clean60.py`，逐分量可审计）：多帧去除被手臂/纱袖围住的整块藏青背景（ancient_woman_48 去 25,708 px、_53 去 20,464 px 等），modern_49 / ancient_woman_41 / ancient_girl_47 各去掉一块邻位人物的头发/手/袖碎片，baby_42 去掉 456 px 漂浮碎片；机器人 46 号帧（敬礼）生成时头部着色偏深灰，是生成色差、轮廓与五官完整，保留入库。
- **重新编排**：`dancers/resequence.py` 对 60 帧重跑闭环最优序（帧 0 站立仍钉首位），`DancerPoseOrder` 更新为 60 长排列（单测排列断言同步改 0..59）。平均相邻代价（与 v1.0.17 同口径：渲染画布几何上的预乘 RGBA 缩略图 RMS）：

  | 舞者 | 重排前 | 重排后 | 降幅 |
  |---|---|---|---|
  | modern 春丽 | 0.2618 | 0.2109 | −19.5% |
  | ancient 林语嫣 | 0.2789 | 0.2198 | −21.2% |
  | sumo 姿三四郎 | 0.2362 | 0.1805 | −23.6% |
  | ancient_girl 小蛮 | 0.1933 | 0.1549 | −19.9% |
  | baby 哪吒 | 0.1790 | 0.1385 | −22.6% |
  | robot 瓦力 | 0.2948 | 0.2489 | −15.6% |

- **手机选人动画卡**已用新 60 帧按新舞序重抽样（`make_anim.py`：舞序第 0/6/12/…/54 位共 10 帧，280 ms/帧、高 420 px），六张共 713,666 B。工程根 `pose-order-preview.webp`（851,410 B）同步重做：春丽 60 帧按新序循环，供装机前肉眼验舞步链。

### 节拍收紧：律动重音

- 现状核查（先说清）：姿势切换相位本就由播放位置 ÷ 每首歌实测 BPM 推导、落在拍点网格上，本版未动这条链；新增的是**律动重音**。
- **重音脉冲落点一句话**：脉冲加在 `DanceMotion` 的整体变换 `Pose.sinkFraction`（下沉量）上，由与换帧同一个 beats 相位纯函数 `beatAccent()` 指数衰减生成——拍点处峰值、拍间衰减，不另起时钟，暂停即冻结。
- 分角色幅度（沿各人既有律动口径）：现代组强 0.12、古代组柔 0.06、相扑半频 0.08（与既有 0.10 膝沉叠加，峰值 ≈0.18）、婴儿 0.05（仅 DANCING 段）、机器人保持硬步进——每拍第一 1/4 拍整段 0.10、其余为 0，无衰减曲线。慢歌（<80 BPM）全部按既有 0.7 系数自动减弱。

### 三条同日追加（各单列一行）

- **邀请动作放慢**：前奏邀请的前倾周期由 2.0 秒改为 **4.0 秒**（`DancerActivity.INVITE_PERIOD_MS` 2_000 → 4_000，整整慢一倍），倾角幅度不变、仍平滑正弦、暂停冻结。
- **没前奏直接跳**：第一行歌词 `startMs` 小于 **2.5 秒**（命名常量 `MIN_INTRO_MS = 2500`，纯函数 `hasIntro()` 判定）视为没前奏，从 0 秒起直接 DANCING、不做邀请；2.5 秒之后才进入 INVITING；无 LRC 的歌整首跳舞（既有口径不变）。
- **尾奏三段收尾**：最后一行歌词结束 → ① **定格**最后一个舞姿 **2.0 秒**（`OUTRO_HOLD` 新状态，`OUTRO_HOLD_MS = 2000`；帧定格、整体变换在这 2 秒内平滑回正）→ ② 约 **0.4 秒淡化**（`OUTRO_SETTLE_MS = 400`）换到既有站立帧 → ③ 按既有喘气口径站立呼吸到歌结束（周期 2.0 秒、机器人半幅不变）。定格期间 BabyFall 不触发（HOLD 与 STILL 同口径）；机器人定格与换帧保持硬步进、不淡化；尾奏短于 2 秒时歌自然结束、鼓掌流程照旧；无 LRC 不进这套。

### 不许动核对

三段状态判定（除新增 OUTRO_HOLD 与 INVITING 门槛外）、BabyFall 节奏（12–20 拍周期，HOLD/STILL/鼓掌不摔）、淡化比例（FADE_FRACTION 0.35、机器人例外）、每拍一帧、鼓掌画面与掌声（仍 v1.0.16 真实录音，未扩帧）全部未动。

### 测试与验证

- **237 个单测 0 失败**：新增/改写覆盖——邀请周期 4 秒断言；`hasIntro` 边界（2499 直跳 / 2500 邀请 / null 直跳）与 2.4 s 直跳、2.6 s 先邀请的相位测试；重音 6 测（拍点峰值且逐拍重复、衰减包络纯度、现代 > 古代、相扑半频叠加 0.18 vs 衰减拍 ≈0.107、机器人 120 BPM 硬步进、慢歌减弱）；尾奏 6 测（定格起止边界、回正中点值、0.4 秒淡化窗口、喘气相位接续、短尾奏带总时长、无 LRC 不定格）；`DancerPoseOrderTest` 全面改 60（排列 0..59、IDENTITY 60、绕环 60 拍）。其中机器人硬步进测试初版误用 60 BPM（慢歌区，0.7 系数使峰值为 0.07），已改 120 BPM 并注明原因——实现无误、错在测试口径。
- 待用户真机验：① 唱一首快歌：小人动作明显变多（60 个轮换）、每拍有一下沉重音、姿势链顺滑；② 前奏长的歌：邀请动作明显变慢（4 秒一周期）；③ 第一句歌词来得快的歌：小人从头直接跳；④ 尾奏长的歌：最后动作定格 2 秒缓缓回正 → 淡化站立 → 喘气；短尾奏歌鼓掌照旧；⑤ 机器人仍是硬步进顿挫感、无淡化。

### 发布

- GitHub 发布：代码提交 `fc87361` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.22 （附件 `MySing-1.0.22.apk`）。API 回读校验：asset size `22246757`、digest `sha256:e99d63d204d6fd782c98ebcabf533e64bdc11f3ffb315876839daa24038e35af`，与本地逐字一致。

## v1.0.23 — 换歌交接仪式（2026-11-15）

构建日期：2026-11-15（America/New_York）。动因：用户 2026-11-15 15:25–15:26 的想法并确认流程无误——“歌曲最后6人一起出来鼓掌，放大第二首点歌者歌手歌名，然后6人一起做个邀请动作，其余人退下，留一人”，并追加“留一人再邀请一次”。

| 项 | 值 |
|---|---|
| 产物 | `~/workspace/shield-karaoke/MySing-1.0.23.apk` |
| 大小 | 22,263,160 字节 |
| SHA-256 | `e66326df3f346f11b7f6a20b956d8d71075a06b65550b0bbba066715a03f4fb5`（前缀 `e66326df`） |
| versionName / versionCode | 1.0.23 / 24（aapt badging 实测） |
| 签名 | 同一把共享 keystore，证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`，与历版逐字一致，可覆盖安装 |
| 单元测试 | `:app:testDebugUnitTest` **250 个，0 失败**（237 旧 + 新增 `CeremonyTest` 13 个） |

### 仪式时间轴（纯状态机 `ui/Ceremony.kt`，常量全抽出）

只在「一首完整唱完、且有下一首真人点歌」时走仪式；无下一首（回首页/接随机垫场）维持原鼓掌收尾；“不唱了”照旧无鼓掌无仪式。总长 **8,400 ms ≈ 8.5 秒**（3.8 + 2 + 0.6 + 2），取代原固定 5 秒倒计时（`interludeSeconds` 不再在此路径使用）：

1. **鼓掌段 3.8 s**（`CLAP_MS`，与掌声同长）：六人排队鼓掌（既有 `clapPose` 与真实掌声原样），画面中央大字卡（卡片底、32sp 金字）显示锁定下一首的「下一首：某某点的 歌手 - 歌名」——文案直接用锁定条目走 `TvStrings` 的 `NEXT_UP` 双语口径，与顶部横幅同词；仪式期间顶部横幅让位（不重复同一句），大字卡下保留小号剩余秒数。
2. **六人同邀 2.0 s**（`GROUP_INVITE_MS`）：六人同时换邀请帧做一个完整邀请手势——`Ceremony.invitePose` 把 v1.0.22 的 4 秒鞠躬周期按双倍速压进 2 秒（形状、幅度、机器人半幅全保留），手势起止倾角为 0，段与段衔接无姿势跳变。
3. **五人退下 0.6 s**（`EXIT_MS`）：整排六人淡出（`leavingAlpha` 1→0），同时留守者在其常规伴舞位置（歌词左侧 32% 区、70%/62% 高）淡入（`keeperSoloAlpha` 0→1，与前者处处互补为 1）——是溶解交接、不是瞬移；留守者站位与正常播放渲染完全一致，下一首开播时无缝接管。
4. **一人独邀 2.0 s**（`SOLO_INVITE_MS`）：留守者单独再做一个完整邀请手势。
5. **开唱**：仪式结束即 `startSong(锁定条目)`；该舞者的 DancerActivity 判定照旧——有前奏续邀请态、没前奏直接跳舞；独邀手势结束时倾角归 0，与歌曲前奏邀请的起点平滑相接，无消失重入或闪烁。

**留守者解析**：仪式开始时按下一首点歌人走既有 `Prefs.dancerFor` → `Dancers.byKey` 锁定（电视点的默认春丽、旧“girl”记录回落默认，均沿既有口径）；`Ceremony.keeperIndex` 按 key 在 `DancerKeys.ALL` 中定位（与 v1.0.21 的自定义显示名无关，名字只影响称呼、不影响是谁）。

**中断口径（实际采用）**：仪式锁定开始时的下一首（该条目此时已是队列 `current`）。只动等待列表的操作（删等待歌、置顶、新点歌）不影响锁定、不打断仪式。驱动协程在**每个段落边界**复查锁定：若锁定条目已不是队列 `current`，仪式在该边界中止，按届时队列重新判定——有新 `current` 就立即开唱它（`START_CURRENT`），队列已空则走空闲路径（垫场/回首页，`END_TO_IDLE`）；判定为纯函数 `Ceremony.boundaryAction` 并有单测。遥控“不唱了”等走既有 token 机制使仪式驱动直接作废（歌已结束、控制无对象，未做特殊处理）。下一首的加载仍在仪式结束时由 `startSong` 完成（本地文件加载快，与原 5 秒间隙同口径，仪式不阻塞任何预热）。

### 测试与验证

- 新增 `CeremonyTest` 13 个：总时长=四段之和=8400；五段边界逐点（3799/3800、5799/5800、6399/6400、8399/8400）与负 elapsed；各段内进度；退下/留守两条 alpha 曲线（边界值 + 退出段内处处互补为 1）；仪式邀请手势（起止倾角 0、中点达满幅 `INVITE_LEAN_DEG`、机器人半幅）；留守者解析（六人全对位、null/旧 key/乱码回落 0）；中断判定三分支。既有 237 个全过，只增不减。
- 待用户真机验：① 连点两首，第二首有人点：第一首唱完 → 六人鼓掌 + 中央大字卡报第二首（谁点的、歌手、歌名）→ 六人同邀 → 五人淡去、下一首的舞者在左侧淡入 → 她独邀一次 → 第二首开唱，前奏/直跳衔接自然；② 队列只有一首：唱完仍是原鼓掌收尾（无仪式），随后回首页或接随机垫场；③ 唱一半“不唱了”：无鼓掌无仪式，直接下一首或回首页；④ 仪式进行中用手机删一首等待歌/置顶另一首：仪式不中断，仍按原定的下一首开唱。

### 发布

- GitHub 发布：代码提交 `ca0ac20` 已推送 main；Release https://github.com/dannycom888/MySing/releases/tag/v1.0.23 （附件 `MySing-1.0.23.apk`）。API 回读校验：asset size `22263160`、digest `sha256:e66326df3f346f11b7f6a20b956d8d71075a06b65550b0bbba066715a03f4fb5`，与本地逐字一致。

## v1.0.24 — 垫场没画面没歌词修复 + 播放页空间让位（2026-11-15）

用户真机报告（2026-11-15 16:09）：随机垫场（FILLER）在播时电视上没画面、没歌词；同日 16:48 追加：播放页尽量留空间给歌词和小人。

### 根因（查实，非猜测）

播放本身从未分叉：`startSong()` 对 FILLER 与 ORDERED 一视同仁地加载音频、LRC、舞者与标题——垫场歌的歌词一直在内存里装好，只是没人看得见。**分叉只在屏幕导航**：旧 `maybeStartFiller(moveToPlayer)` 只有冷启动那条默认路径（moveToPlayer=true 且当时恰好在 HOME）才把播放页带到前面；而 `startNextFillerOrHome()` 恒以 `moveToPlayer=false` 调用——也就是说“点播唱完、队列排空接垫场”和“垫场续播”这两条主路径**永远不切屏**。于是队列在主人逛 Browse/Admin 时排空、或主人垫场中途退回首页后垫场续播，都会变成声音在放、画面停在别的页面：没画面、没歌词。附带一个不一致漏口：旧版“不唱了”退出最后一首点播（advanceAfterQuit 返回 null）直接回首页、根本不试垫场，与自然唱完的排空路径口径不同。

### 修法

- 新增纯类 `FillerSession`（queue/FillerPicker.kt）建模“垫场会话”：会话的第一首垫场是**入场边沿**——从任何页面（Home/Browse/Admin）把播放页带到前面一次；会话内续播永不动屏幕（主人主动离开不硬拽回；他从首页“正在唱”卡进播放页时，因 startSong 早已按点播同路加载，歌词/舞者/标题完整在屏）。会话在点播开播、关掉随机开关、或垫场开播失败致舞台空闲时结束，下一次垫场重新成为边沿。
- `maybeStartFiller()` 去掉 moveToPlayer 参数，边沿判定收敛到会话模型；“不唱了”退出最后一首后同样先试垫场、开不了才回首页（补上漏口）。
- 新增 `FillerSessionTest` 7 个用例（首首是边沿、续播不是边沿、点播/停止结束会话、完整聚会弧线等）；全量 **257 个测试 0 失败**（250 旧 + 7 新）。

### 播放页空间让位（纯布局，逻辑零改动）

- **已点歌单面板**：由 Row 里占死整列改为舞台内**右上半透明浮层**——宽度 23% → **19%**，背景 alpha 0.55 → **0.65**（浮在歌词上仍可读）；舞台/歌词恢复全宽。遥控 ↑ 进面板、行内 OK 出「下一首唱/删除」、返回两段式的焦点路径与操作口径完全不变；面板为空仍不渲染。
- **伴舞长高**：高度 屏高 70% → **80%**（紧凑 62% → **72%**）；左侧区宽 32% → **36%**。
- **控制条**：仍常驻不隐藏；共享 Chip 纵向 padding 6dp → **4dp**（各页按钮同减 2dp 高，播放控制条直接受益），字号 13sp 不变、可读可聚焦。
- **歌词字号**：当前行 40 → **42sp**（紧凑 27 → 28sp），其余行 25 → **26sp**（紧凑 17 → 18sp）；行距结构与扫色实现未动。
- 下一首横幅维持 36/26dp 细条；右上角二维码位置尺寸未动；仪式大字卡未动。

### 产物与发布

- MySing-1.0.24.apk：22,263,154 字节，SHA-256 9d4e9b1a191081115fe266f1a7004661337d7d8c4d2308ddc711a64abb75f8d2，versionName 1.0.24 / versionCode 25，共享 keystore 签名（1336ee0a…befcc）。注：构建中断留下的同名旧文件（与 v1.0.23 同字节的不可信件）已删除，本包为源码干净重建。
- 待用户真机验：① 冷启动歌库就绪 → 垫场开播并切播放页，歌词/舞者/标题齐全；② 点播唱完队列空 → 接垫场、画面留播放页、歌词继续滚；③ 垫场中途回首页、再从“正在唱”卡进播放页 → 垫场歌词完整，续播不硬拽人；④ 面板变浮层后歌词变宽、舞者长高，遥控 ↑ 进面板删歌/置顶照旧。

## v1.0.25 — 播放页铺满修复 + 脚下聚光灯光圈 + 泡泡背景（2026-11-15）

用户真机截图（2026-11-15 17:31，Note10+ 横屏，v1.0.24）：垫场已正常上屏播放，但指认「下面空间太多」——控制条下方一大条空、舞台内容挤在上部、歌词只露两行；同日追加两条：17:36「小人脚下做个聚光灯形成的圆圈，向外发光」、17:39「整个背景做成泡泡在后面飘下」。

### 根因（像素级查实，非猜测）

先排除两个嫌疑：根布局不缺 fillMaxSize（setContent 根 Box、PlayerScreen 的 Box/Column 层层 fillMaxSize，实测应用藏青底色一直画到截图底边 y=719/720）；截图左黑边（≈57px ≈ 35dp）是 Note10+ 横屏时打孔摄像头的安全内缩，上黑边是状态栏、右浅条是导航栏——都是窗口级 insets，不是应用信箱化，也不是屏内空白的来源。

**真根因在控制条横向溢出**：紧凑横屏下 10 颗芯片（暂停/重唱/原唱/降调/调/升调/小人开/随机开/不唱了/去点歌）+ 8dp 间距的总宽超过了 Column 的可用宽度，Compose Row 把最后一颗「🎵 去点歌」挤进只剩约 30dp 的余量里——截图右下角裁图实证：它变成一条竖排长 pill（🎵 在顶、去/点/歌逐字竖排），从 y≈450 一直拉到 y≈705。这一颗把整个控制行从约 26dp **撑高到约 156dp**（占窗口高 38%）；其余九颗按 Row 默认顶部对齐贴在行顶（实测芯片带 y450–510），于是按钮下方那条「空白」其实是被撑爆的控制行内部，舞台（weight 1f）只分到残余高度——小人和歌词被压在上部、歌词只剩固定块的头两行。v1.0.24 把 Chip 纵向 padding 6→4dp 只省高度、没碰横向总宽，所以没治到根。

### 修法与前后数值

- **控制条装得下**：紧凑档 Chip 横向 padding 12 → **8dp**、字号 13 → **12sp**，控制行间距 8 → **6dp**（非紧凑档不变）；Chip 文字加 **maxLines = 1** 硬规则——今后任何窗口下标签只许裁切、永不许再逐字竖排撑爆行高。控制行恢复约 24dp 高，诊断行在上、控制条贴屏幕最底，下方空白条消失。
- **歌词吃满舞台**：新增纯函数 `LyricsWindow`——当前行中心落在舞台高 **40%** 处、上方固定 2 行已唱、下方待唱行数按剩余高度自适应填满（上限 24）。对比：旧版固定 6 行（-2..+3）顶对齐挂在列首；紧凑舞台（约 300dp）新版显示 **2+1+5 = 8 行**，全尺寸舞台（约 430dp）约 7–8 行。行距、字号、扫色实现未动。
- **小人贴舞台底**：伴舞区改 BoxWithConstraints 自测高度，身高 = **舞台高 × 80%（紧凑 72%）** 从底边起算（旧版是屏高 × 同比例、被压扁的舞台强行裁矮，本人还悬空感强）；脚底基线落在舞台底边。仪式留守者几何同步对齐播放页（区宽 0.32 → **0.36**、身高 屏高×0.62/0.70 → **舞台高×0.72/0.80**），交接不再有尺寸台阶。
- **聚光灯光圈**（单列参数）：`SpotlightGeom` + `spotlightPool` 绘制原语，画在舞者身后——椭圆光池横向半径 = **舞者宽 × 1.2**、纵向压扁比 **0.28**、暖白金 **#FFF6D8**（中心 alpha 0.50 → 0.55 处 0.21 → 边缘 0，与金色扫光同色系），椭圆径向渐变（画布纵向缩放实现真椭圆衰减），中心点落在脚底基线下约 0.35×纵半径处；**静态不闪烁**（稳为先，未做节拍呼吸）。适用：播放页独舞、鼓掌六人排每人一个、仪式六人排每人一个、留守者独邀段保留；光圈 alpha 随仪式行/留守者的淡入淡出同步（五人退下时光跟着人一起消失）。
- **泡泡背景**（单列参数）：根布局第一层、全 App 四页共用——数量 **20 个（紧凑 14）**、半径 **6–42dp**、透明度 **0.05–0.15**、穿屏周期 **7–14 秒**（慢端落在 8–14 秒带）、左右摇摆 **4–14dp / 周期 3–7 秒**；泡泡体为径向渐变（中部近透明、0.92 处边缘略亮成膜）+ 左上高光点；固定种子 `20261115` 确定性伪随机生成（`Bubbles` 纯模型可单测）；`withFrameMillis` 帧时钟驱动、状态节流到约 30fps，不新起计时器，App 退后台停帧即停绘；Canvas 不接焦点不拦点击，永远在所有内容之后。
- 纯布局/绘制改动：播放、队列、垫场、仪式的状态逻辑零改动。新增单测 16 个（LyricsWindowTest 6 + BubblesTest 7 + SpotlightGeomTest 3），全量 **273 个 0 失败**。

### 产物与发布

- MySing-1.0.25.apk：22,263,158 字节，SHA-256 4f475dd00cea7f48108a2816614aefbf657191902e31798fd3a3e77e3e96a740，versionName 1.0.25 / versionCode 26，共享 keystore 签名（1336ee0a…befcc）。
- 待用户真机验：① 播放页控制条贴底、「去点歌」横排正常、下方无空白条；② 歌词铺满舞台（当前行约 40% 高、下方多行待唱）；③ 小人脚踩舞台底、脚下暖金光圈，鼓掌/仪式时每人脚下都有、退下时光随人淡出；④ 首页/选歌页/后台页背景有泡泡缓缓飘落、不挡字；⑤ 泡泡在场时歌词扫色与小人动画流畅度无变化。

## v1.0.26 — 设置归置：选文件夹/改名/改颜色进后台、首页只留小齿轮 + 中英（2026-11-15）

用户三条定调（2026-11-15）：18:19「选文件夹，改名，改颜色进后台，改中英在前台就可改」；18:20「留个小齿轮在前台」；18:27「后台弄个版本号，我老忘记装到那个版本」。首页本身保留不动（删首页已叫停，启动落点未碰）。

### 歌库进后台

- 首页移除「📁 选择歌库文件夹」「🔄 重新扫描」两颗 EntryCard 及首页内的 SAF 选择器；后台页新增「歌库」区：当前歌库文件夹（DocumentFile 报告的文件夹名，无名时回落解码后的 tree 路径；未选过显示「尚未选择歌库文件夹」）、「选择歌库文件夹」「重新扫描」两颗卡、扫描状态与曲目数文案（SCANNING / PICK_FOLDER / LIBRARY_COUNT 与首页同一套键）、点歌服务失败的橙红警告（SERVER_DOWN + 错误详情）。
- 选择器处理抽成共用 `onLibraryFolderPicked()`：takePersistableUriPermission → 写 prefs.libraryTreeUri → loadLibrary，**与原首页逻辑逐字一致，一行未改**；重扫仍是 rescan(已存 tree)。
- 例外（指路，不是把选择器放回前台）：`libraryTreeUri == null`（从未选过文件夹）时，首页第二行留一颗指引卡「⚙ 请进后台选择歌库文件夹 / ⚙ Choose the library folder in Settings」，点击直达后台页；选过之后不再出现。
- 首页的状态行（扫描中/曲目数）与服务警告按「在后台同样可见」的口径处理：首页保留一眼可见，后台歌库区同步全套显示。首页其余元素（六入口、正在唱卡、右上二维码、语言键、credit 行）全未动。

### 首页小齿轮

- 原先占语言键列第三位的「⚙ 后台」文字大芯片换成 `GearButton`：圆形小按钮（紧凑 36dp / 全尺寸 46dp，cardBg 底），白色 ⚙ 字形（18/24sp），可聚焦可点、聚焦时金色描边（与全 App 焦点语言一致），位置仍在右上语言键列内（中文/EN 之下、二维码左侧区域）；腾出的位置不补任何新元素。
- 英文模式下同样是齿轮图标；字形本身无文字，故带双语无障碍描述 ADMIN_GEAR_DESC（zh「后台设置」/ en「Settings」）。后台页标题与既有内容不变。

### 扫光颜色（新功能，后台三选一）

- 新增纯逻辑枚举 `state/SweepColor`（含 ARGB 与存名解析，可单测）：**金色 #FFD54F（默认，即扫光自 v1.0.2 以来的原色，不选不改）/ 浅绿 #A9E5A1 / 浅粉 #FFB7C5**——后两色与 MyLRC v1.0.36 定版逐值一致；橙/红按用户既有否决不提供。
- 持久化：Prefs 新键 `sweep_color` 存枚举名；`SweepColor.fromStoredName()` 对 null/未知值回落 GOLD，坏值永远弄不坏扫光。
- 作用面：只换歌词逐字扫色的填充色（含普通 LRC 的整行高亮色），当前行的青色底光 GLOW_COLOR 不变；UI 其它金色（标题/芯片/横幅的 `gold`）不在作用面内。
- 生效时机：**即时**——选择存进 Activity 状态，播放页重组后下一帧即是新颜色，播放中途改色当场变，不用等下一首；重启后按 prefs 恢复。
- 后台页「扫光颜色」区三颗芯片（金色/浅绿/浅粉），选中态为既有 Chip 的金底黑字。

### 后台版本号

- 后台页底部小字常显一行：zh「版本 v1.0.26」/ en「Version 1.0.26」（TvKey.ADMIN_VERSION，zh 模板自带 v 前缀、en 不带）。
- 取值来自 `installedVersionName()` = PackageManager.getPackageInfo(本包).versionName——**已装包的真实版本号，代码里没有任何写死的版本字符串**，以后每版自动跟着变，零维护。

### 附带

- 后台页内容变长（歌库 + 扫光 + 改名三区），整页改可纵向滚动（verticalScroll），免得紧凑横屏下底部行被裁。
- 改名（v1.0.21）与首页中英切换均未动。
- 新增单测 6 个：SweepColorTest 5（三色齐全且无橙/红、ARGB 逐值、默认金、存名往返、坏值回落）+ StringTablesTest.adminSettingsStringsRender 1（新 10 键双语渲染抽查；双语 parity 由既有测试自动覆盖新键）。全量 **279 个 0 失败**（v1.0.25 为 273）。

### 产物与发布

- MySing-1.0.26.apk：22,279,535 字节，SHA-256 0957f9e3a7e78466f41379f2334af6b26d4a8c37c88d6681be2412a64442bbc3，versionName 1.0.26 / versionCode 27，共享 keystore 签名（1336ee0a…befcc）。
- 待用户真机验：① 首页右上是小齿轮（语言键下方），点/OK 进后台，首页不再有选文件夹/重扫两颗大卡；② 后台歌库区显示当前文件夹，选文件夹与重扫可用（流程与旧首页一致），服务异常时后台同样有橙红警告；③ 全新安装（未选过文件夹）时首页有指引卡直达后台；④ 后台「扫光颜色」切浅绿/浅粉后回播放页，正在唱的歌词扫色立即变色、重启不丢；⑤ 后台底部有小字「版本 v1.0.26」（英文模式为 Version 1.0.26）。

## v1.0.27 — 遥控「现在唱」随意切歌（2026-11-15）

用户定调（2026-11-15）：18:29「前台左边做个已点歌排队，遥控可以随意切歌」，18:30 更正「右边，我说错了」——队列面板位置不变（播放页右侧浮层，v1.0.24 的形态原样未动），本版只加遥控特权：在面板里对任意一首等待歌曲可以立即切过去唱。

### 新动作「现在唱」

- 右侧队列面板里，等待歌曲展开的动作行由两样（「下一首唱」置顶、「删除」）变三样，新「现在唱」排第一（TvKey.QUEUE_PANEL_PLAY_NOW，zh「现在唱」/ en「Play now」，双语 parity 由既有测试自动覆盖）。对队列第一首同样可用——等于跳过当前歌的剩余部分直接唱它（QueuePanelModel.canPlayNow 对所有等待行恒真，与 canPromote 的 index>0 口径刻意不同）。
- 两段式口径不变：OK 展开动作行 → 焦点移入 → 再 OK 才执行；返回两段收起/回控制条。焦点路径补齐第三个动作：新增 PanelFocusTarget.PlayNowAction + playNowRequester，展开行时焦点落在打头的「现在唱」上，D-pad 右行依次是「下一首唱」「删除」。执行后动作行收起，焦点回控制条（如同删空列表后的落点）。

### 切歌语义

- 纯逻辑：PlayQueue.jumpWaitingAt(index) 与 promote/remove 并列——摘出目标条目成为新 current 并返回它，其余等待顺序原样保留，被替换的旧 current 直接丢弃（切掉的歌不走 finish 语义）；索引越界返回 null 且什么都不改。KaraokeState.jumpWaitingAt(index) 同构暴露给 TV UI（bump + onQueueChanged，返回待开唱条目），且刻意不触发 onShouldStart——开唱由 Activity 驱动。
- MainActivity.jumpToWaiting：先做状态摘歌，摘不到（那一行已被手机删掉）就直接返回、当前歌照唱不动；摘到才停播——被切的当前歌与「不唱了」完全同待遇：quitting 守卫下 controller.stop()、无鼓掌、清仪式（celebrationToken++ + clearCeremony）、interlude 清零，随后走普通 startSong 开唱选中歌，其伴舞按它点歌人的既有选择解析。
- 当前是垫场歌时同样立即让位：垫场条目本就不在队列里，无物可清；startSong 的既有逻辑会结束垫场会话（onOrderedStarted），垫场不进队列、不进最近唱过的口径与既有一致。
- 面板只出现在播放页，理论上不存在「无歌在唱」的时刻；万一发生，队列摘歌本身即完成兜底（目标成为 current 并被开唱）。

### 手机零特权（硬核查）

- 服务端与手机点歌页未加任何「现在唱」接口或按钮。对 server 源码整目录 grep `jump|playNow|play_now|PLAY_NOW`（含注释）：**0 命中**。KaraokeState 的接缝注释按既有 promote 的写法注明「TV UI only — the phone server never calls this」，该方法只被 MainActivity 调用。

### 测试

- 新增单测 8 个：PlayQueueTest 6（摘任意位成 current 且余序不变、摘第一首、摘最后一首、越界不变含空队列、摘后 advance 自新 current 继续、被摘条目保留点歌人且横幅指向新的下一首）+ QueuePanelModelTest 1（canPlayNow 每个等待行都给、当前行不给）+ KaraokeStateTest 1（接缝返回条目并成 current、不触发 onShouldStart、过期索引 no-op）。全量 **287 个 0 失败**（v1.0.26 为 279）。

### 产物与发布

- MySing-1.0.27.apk：22,279,543 字节，SHA-256 bbcb23e4ddc93cf53fc255cb9e503f18e4a0fa60c95b14ad59963e0aa5852627，versionName 1.0.27 / versionCode 28，共享 keystore 签名（1336ee0a…befcc）。
- 待用户真机验：① 唱着歌时遥控上键进右侧面板，OK 展开任意一首等待歌曲，动作行是「现在唱 / 下一首唱 / 删除」三颗（第一首只有「现在唱 / 删除」），焦点落在「现在唱」；② 对第二、三首执行「现在唱」——当前歌立刻停（无鼓掌无仪式），选中歌开唱，其余排队顺序不变；③ 对第一首执行「现在唱」等于直接跳过当前歌；④ 垫场在唱、队列里有歌时执行「现在唱」，垫场立即让位；⑤ 手机点歌页无任何「现在唱」入口（预期如此）。

## v1.0.28 — 歌词固定安全带：面板与二维码再也压不到歌词（2026-11-15）

用户定调（2026-11-15 19:06）：「歌词再向左移，不要让歌词被任何遮挡」。实证是他 17:31 的截图——右侧队列面板是浮层，长歌词的行尾滑到面板下面被压住。本版把播放页舞台改成三段恒定分区，歌词只住中间那条带。

### 安全带几何（新增纯函数 ui/LyricsBand.kt，全仓唯一出处）

舞台横向恒为三段：[小人区][间隙 12dp][歌词带][保留带]。保留带 = 队列面板宽 + 12dp 边距，**恒定保留**——面板显示或隐藏、小人在场或隐藏，歌词带的左右缘都不变、不跳动；小人区改为恒定保留（小人隐藏时留空盒），同理。面板与二维码都只住在保留带内，物理上够不到歌词。

| 口径 | 改前（v1.0.27） | 改后（v1.0.28） |
|---|---|---|
| TV（屏宽 960dp、舞台 912dp）歌词列/带 | 小人区 345.6 后吃满剩余，列宽 566.4，右缘贴舞台右缘；面板浮层 182.4 压住列右侧 182.4 | 带左缘 357.6（小人区 345.6 + 间隙 12）、带宽 360.0、带右缘 717.6；保留带 194.4（面板 182.4 + 边距 12），面板左缘 729.6 恰在带右缘 +12 处 |
| 紧凑（屏宽 800dp、舞台 776dp） | 列宽 488，面板压 152 | 带左缘 300（288 + 12）、带宽 312、带右缘 612；保留带 164（面板 152 + 12） |

歌词在带内仍居中——带从右侧收掉保留带后，居中文本整体左移，即用户要的「再向左移」。「正在唱」标题行随歌词列一起进带。面板的焦点进出、三动作（现在唱/下一首唱/删除）行为与 v1.0.27 逐字一致，未动。

### 长行策略：带内整行缩放适配（新增纯函数 LyricFit）

- 改前：maxLines=1 硬裁切——超宽行在列内居中裁掉两端，行尾可藏到面板下。
- 改后：每行先用 TextMeasurer 按基字号实测自然宽（当前行按粗体、侧行按常规分别测），超带宽则按比例缩字号整行适配（LyricFit.scaleFor）；缩放下限 0.6 倍基字号（当前行 42→25.2sp、紧凑 28→16.8sp；侧行 26→15.6sp、紧凑 18→10.8sp）——再小电视上不可读，触底后仍超宽的行宁可由带内裁切兜底。歌词 Text 布局被约束在带内，任何情况下出不了带、进不了保留带。扫光行两层（青底/扫色）共用同一缩放后字号，扫光边界仍由实际布局推导，精度不变。

### 纵向复核（逐项核对，无重叠）

- 顶部横幅：在舞台上方的 Column 行内，右端为二维码预留 90/114dp；歌词窗在舞台内、位于横幅之下，不重叠。
- 二维码：根浮层右上，卡宽约 84dp（紧凑）/108dp，横向落在保留带（164/194.4dp）之内，纵向只压横幅行；队列面板 topPad 70/88dp 既有口径已让面板避开它。歌词带右缘比保留带还左一间隙，二维码够不到歌词。
- 诊断行 / 错误横幅 / 控制条：都在舞台下方的 Column 内顺序排布，与歌词窗不重叠。
- 仪式大字卡：只在不唱歌词的换歌间隙居中出现（既有口径，按任务定义不算遮挡，未动）。庆祝六人行是唱完后的舞台底部浮层（既有行为，未动）。

### 测试

- 新增单测 10 个：LyricsBandTest 6（TV/紧凑两档几何手算值、面板显隐两态带缘恒等、面板左缘恰在带右缘 +GAP、三段一隙铺满舞台、带恒正且不出舞台、退化宽度夹零）+ LyricFitTest 4（合身不缩、适中按比例缩、超长触底 0.6、退化输入不缩）。全量 **297 个 0 失败**（v1.0.27 为 287）。

### 产物与发布

- MySing-1.0.28.apk：22,279,557 字节，SHA-256 c274c96ed4eb975957469c71b50f464fb14405e1075e17a8db3da2527c4a6c9b，versionName 1.0.28 / versionCode 29，共享 keystore 签名（1336ee0a…befcc）。
- 待用户真机验：① 点几首长歌名的歌，队列面板在场时歌词行尾完整可见、不再被压；② 面板里删光队列（面板消失）时歌词位置纹丝不动；③ 关掉小人开关，歌词位置同样不动；④ 长歌词行整体略小一号但整行读得全；⑤ 二维码、横幅、控制条与歌词互不重叠（同前）。

## v1.0.29 — 播放页补小齿轮：唱歌页上也能进后台（2026-11-15）

### 起因

v1.0.26 把进后台的小齿轮只放在首页。用户真机反馈（19:06「我没看到小齿轮」，19:20 附播放页截图）：他日常停在唱歌页——垫场常开、几乎不回首页——唱歌页上没有齿轮，对他等于没有。截图同时证实播放页横幅行左端空着、齿轮有地方放。

### 改法（纯 UI 入口新增，播放/队列/歌词逻辑一行未动）

- **播放页横幅行左端加同款齿轮**：复用首页那颗 `GearButton` 组件本体（同一组件、同一尺寸 36dp 紧凑 / 46dp、白色 ⚙、聚焦金描边、双语无障碍名「后台设置 / Settings」），不存在两颗齿轮漂移的可能。位置：播放页顶部横幅行最左端。横幅行因此由纯文字高 26/36dp 改为恰好齿轮高 36/46dp（+10dp，舞台相应少 10dp 高）——齿轮不压舞台、不压歌词带；「下一首」文字改从齿轮右侧起、行内垂直居中，右端二维码预留（90/114dp）与既有让位口径逐字未动；舞台内居中呈现的「正在唱」标题在歌词带内（v1.0.28），完全不受影响，无微偏。
- **返回落点按门记账**：新增 `adminReturnTo`（默认 HOME）。首页齿轮与未选文件夹时的指引卡进后台记 HOME，播放页齿轮记 PLAYER；后台页的返回键（BackHandler）与页内「返回」卡都改回 `adminReturnTo`——从唱歌页进后台改完设置，返回直接回唱歌页，不再被扔回首页。
- **进出后台的播放口径（核对结论：既有行为本就不停播，无需改齐）**：播放由 Activity 级 PlayerController 驱动，与 PlayerScreen 是否在组合中无关——切到后台页只是换屏，正在唱的歌（含垫场）照常唱、FillerSession 不受触碰；后台期间歌自然唱完的鼓掌/仪式/垫场衔接也都在 Activity 层照常推进（与从首页进后台时逐字一致）。返回播放页后轮询协程重启、位置/歌词/小人按控制器实时位置重组，无缝续上。一个既有口径如实记录：若在后台期间「最后一首点播唱完 + 掌声结束 + 垫场关闭」三者同时成立，既有收尾会把屏幕切回首页（从首页进后台时同样如此）——本版按任务口径沿用未改，它只换屏、不停播。
- **焦点**：齿轮照旧 `.focusable()` 空间导航——不加任何 requestFocus，不抢播放页默认焦点（控制条首钮的既有口径未动）；从控制条方向键向上/向左可达齿轮，齿轮向下可回舞台/控制条，无死角；面板展开与仪式进行时齿轮一直在横幅行内、行为与横幅文字等固定元素一致。首页齿轮保留不动。

### 测试

- 全量单测 **297 个 0 失败**（与 v1.0.28 持平：本版是纯入口与导航落点改动，无新纯逻辑可测，未删任何测试）。

### 产物与发布

- MySing-1.0.29.apk：22,279,539 字节，SHA-256 fe831af9b079c911ff0ac7d3d3bef622de1b73aa9135b4319996bfea03c365d9，versionName 1.0.29 / versionCode 30，共享 keystore 签名（1336ee0a…befcc）。
- 待用户真机验：① 唱歌页横幅行左端有小齿轮，点/OK 进后台，歌继续唱不中断；② 后台按返回直接回唱歌页（不是首页）；③ 垫场唱着时进后台改个颜色再返回，垫场没断、画面跟得上；④ 遥控从控制条能把焦点移到齿轮、再移回来；⑤ 首页齿轮照旧、返回落点仍是首页。

---

## v1.0.30 — 机器人静态图重做 + 六人图方块残留清除 + 开头邀请根因修复（2026-11-15）

### 起因：三条同晚真机反馈

1. 19:44「出来鼓掌的机器人没左脚」。
2. 19:46「一起出来的6人方块背景不协调，拿掉吧」（脚下聚光圈是用户点名要的，不在此列）。
3. 19:48「开头单人邀请动作没出现」。

### 一、机器人静态图：源文件本身残缺，取完好姿势帧重做

- 坐实：`dancer_robot.png` 本身生成坏了——画面左侧腿在髋部断裂、带金色火花状残片、整条小腿残缺无脚；另一腿完好。该图用于鼓掌排队行与尾奏站立（Dancers.kt 注释 "still used for the applause celebration row"），所以缺脚只在这两个场景露出来；跳舞 60 帧完好，用户跳舞时看不出。
- 修法：取跳舞姿势帧 `dancer_robot_01.webp`（正立、双臂举拳、与旧静态图同一姿势气质、双脚齐全、抠图干净）重做静态图，同文件名同引用，零代码改动。
- **关键规格（新旧对比）**：旧图画布 241×600，人物 bbox (0,54)–(241,581)，人物高 527、脚底基线 y=581；新图画布 243×600（人物略宽 2px，UI 按高度缩放无感），人物 bbox (0,54)–(243,581)——**人物顶 54、人物高 527、脚底基线 581 与旧图逐像素一致**，鼓掌排队六人对齐、尾奏站立衔接不跳位。附带好处：尾奏站立本就用姿势帧 01（STILL_FRAME=0），新静态图与它同一形象，两处衔接完全一致。

### 二、方块背景：来源是生成图自带的原稿残留，不是代码

- **代码侧先查清、无罪**：鼓掌行（`showCelebration`）与仪式六人排（`CeremonyStage`）的 Composable 都没有给舞者垫任何背景 Box/卡片，`DancerImage`/`DancerFrame` 是裸 Image；舞台上唯一画在小人身后的东西是脚下聚光圈（用户点名保留）。方块全部烘焙在图片文件里——六人同框时每人带着原姿势原稿的残留碎片/暗角，与舞台不协调；独舞/独邀场景未动（用户没意见，口径不扩散）。
- **逐张目检口径**：12 张图（6 静态 + 6 邀请）逐张在洋红与舞台藏青两种底色上合成目检 + alpha 连通域与「远离不透明核心的暗色半透明像素」普查交叉验证。
- **查出并已修**：
  - `dancer_baby.png`（静态）：混入邻座人物碎片——头后粉色蝴蝶结、左臂后紫红块、右侧白衣角、左脚后邻座白鞋。整图替换为姿势帧 `dancer_baby_01.webp`（双臂上举站立、与旧图同姿势、零残留）：画布 157×600 → 178×600，人物顶 328 / 高 264 / 脚底基线 592 与旧图逐像素一致。
  - `dancer_modern_woman.png`（静态）：右侧有深蓝色直边条带 + 粉色楔形碎片（邻座袖口残片）。外科擦除三轮（色规 + 连通域），本人腿脚毫发无损，普查残留由 12 → 7（边缘像素级）。
  - `dancer_modern_woman_invite.webp`：手下方一条断开的灰色碎片（196px）+ 3px 斑点 + 一团半透明暗钩（约 1,237px）——全部擦除，手与发梢完好。
  - `dancer_ancient_woman_invite.webp`：左边缘 69px 斑点 + 21px 斑点 + 半透明晕（边缘 24px 带整段清掉）。注：她右侧「飘着的手」是她本人手臂经薄纱袖相连、右腰侧黑影是她本人发尾——均属本体，未动。
  - `dancer_baby_invite.webp`：右下角混入机器人鞋尖（银色，x≥126, y≥530 整块擦除）+ 右缘一条细线（x 134–139, y 385–485 擦除）。他双眼正常（洋红合成图上曾显紫色是合成伪影，3 倍放大证伪，未「修」眼睛）。
  - 机器人新静态图天然干净（普查仅剩天线尖 176px，是本体）。
- **查完完好、未动**：`dancer_ancient_girl.png`、`dancer_sumo.png`（静态，两脚两臂齐全、与批准的相扑 v5 定版一致）、`dancer_ancient_woman.png`（静态：普查的 1,352px 经逐点取色证实全是她本人的耳坠红穗、发花、裙褶暗影与薄纱袖）、`dancer_robot_invite.webp`（双腿双脚齐全、普查仅 4px）、`dancer_ancient_girl_invite.webp`、`dancer_sumo_invite.webp`。手机选人动画卡（assets/dancer_anim/）是姿势帧抽样、与静态图无关，未动；跳舞 60 帧未动。

### 三、开头邀请没出现：根因是片头字幕行毒化了首行判定

- **根因（真实歌库数据坐实）**：本歌库的增强 LRC 每首开头都有一段带时间戳的片头块——标题行（多在 0 秒，如「曲婉婷 - 我的歌声里」）+ 词：/曲：等署名行（0–10 秒），真正的第一句 sung 歌词常在 10–30 秒。`DancerActivity.firstLyricStartMs` 原先取的是解析后的**第一行**（含片头行），于是 `hasIntro`（首行 ≥ MIN_INTRO_MS=2500 才算有前奏）把几乎所有歌判成「没前奏」，小人从 0 秒就跳舞、邀请永不出现。全库 1,092 首实测：首行 <2.5s 的有 1,071 首；其中**首句真词 ≥2.5s 却被片头堵死的 924 首**；今天能正常邀请的只有 12 首。真文件例：Beyond《不再犹豫》标题 0.00 / 词 1.60 / 曲 2.60 / 首句 31.02s；《海阔天空》标题 0.72 / 词 7.87 / 曲 8.87 / 首句 18.35s；曲婉婷《我的歌声里》标题 0 / 词 4.82 / 曲 9.64 / 首句 14.47s。
- **修法**：`DancerActivity` 新增 `isCreditLine`（署名标签模式：作词|作曲|编曲|词曲|词|曲|制作人… 后跟全/半角冒号，含英文 "Lyrics by…" 形；必须带冒号——「词不达意」「曲终人散」这类以同字开头的真歌词不误杀）与 `isTitleLine`（文本恰为本歌「歌手 - 歌名」或「歌名 - 歌手」整对才算标题行，别的歌的标题行、只含 " - " 的普通歌词都不跳过）；`firstLyricStartMs` 改名 `firstSungStartMs(lines, artist, title)`，返回第一行非片头行的起点。播放页与诊断行两个调用点同步换口径（都从当前条目的 Song 取歌手/歌名）。
- **次查结论（口径未变、无需改）**：垫场歌与点播歌共用 PlayerScreen 同一条小人渲染路径（全工程只有一处 phase 计算，垫场条目同样携带 Song），不存在垫场独缺邀请的第二条路；换歌仪式独邀结束后开唱走的也是同一 phase 纯函数（无闩锁），修复后有前奏的歌在仪式后会继续邀请到首句真词为止。
- **显示口径未动**：片头行仍照旧显示/扫光（用户截图里一直如此），只有小人的前奏边界换了口径。
- **回归测试（真实文件原文夹具）**：新增 6 个——《海阔天空》真实开头（标题 0.72s、首句 18.35s → 0–18.35s 全程 INVITING、到点转 DANCING）、任务口径夹具（署名行在 0.5s 内、首句 18s）、《大地》式署名行打头（作词 0s、首句 26s）、Youngblood 真实开头（标题 0.58s、首句 0.75s → 仍判无前奏、从 0 跳舞，用户自定规则）、署名标签识别（含「作曲 : mc六道」的冒号前空格形与误杀护栏）、标题行整对匹配护栏。

### 测试

- 全量单测 **303 个 0 失败**（297 基线 + 6 新增，只增不减）。舞者资源条目仍 372（APK 资源表核对）。

### 产物与发布

- MySing-1.0.30.apk：22,409,755 字节，SHA-256 82e9d2b0116dd73fccdd7f13be079c4b988082913ef3ba1a4ee9fc8140fae2ca，versionName 1.0.30 / versionCode 31，共享 keystore 签名（1336ee0a…befcc）。GitHub Release v1.0.30 已发布，API 回读附件 size/digest 与本地一致。
- 待用户真机验：① 鼓掌排队里机器人双脚齐全、六人脚下只有光圈、再无方块；② 尾奏站立的机器人双脚齐全；③ 随便点一首前奏长的中文歌（如《海阔天空》），开头小人先做邀请动作、到第一句歌词才开始跳；④ 前奏短的歌（如 Youngblood）照旧一上来就跳。

---

## v1.0.31 — 首页退役 + 改称伴舞 + 二维码卡缩小 + 随机开关去掉 + 左上品牌标题（2026-11-15）

### 起因：用户 19:54–20:04 连下五令

19:54 附首页截图「这页不要了」；同条「将小人改成伴舞，别叫小人」「2维码外的白底小些」；19:57「随机开按扭去掉，没人点歌自动就开」；20:03「左上方做两个吧，中文页面用 一起唱卡拉OK，英文界面用 MySing」；20:04 对品牌字色补一句「金色的挺漂亮」——沿用首页大标题的金色。

### 一、首页退役：舞台即主页

- `Screen.HOME` 与 `HomeScreen` 整体删除，`Screen` 只剩 PLAYER / BROWSE / ADMIN。开 App 直达唱歌舞台；**首次启动未选过歌库文件夹 → 直达后台页**（onCreate 读 prefs 后落点，`adminReturnTo` 默认 PLAYER，返回落到待机舞台）。
- **六个选歌入口并入浏览页顶部**：与旧首页同款 `EntryCard` + 同六个 TvKey（按歌手/按歌名/中文/英文/收藏/最近唱过），动作仍走 `openBrowse(...)` 写浏览页自己的 `listType/filterLang/filterGender/special` 状态——与下方既有筛选芯片是**同一套状态**（点「中文」入口，下方「中文」芯片随之点亮），不是两套入口。
- **歌库状态行随迁浏览页顶部小字**：扫描中/歌库共 N 首/先选歌库文件夹三态文案与旧首页逐字一致，其下服务器未启动的橙红警告同迁；状态行右侧放浏览页自己的齿轮门（进后台记 BROWSE，返回回浏览页）。
- **「正在唱」卡取消**：舞台即主页，浏览页返回键直接回舞台，没有第二落点。原首页底部的署名行「本软件由 Muse 协助制作」移到**后台页底部、版本号下方**（同色同字号口径）。
- **旧「回首页」路径全清**：队列唱空+鼓掌收尾（自然结束无下一首、仪式 END_TO_IDLE、「不唱了」切掉最后一首、垫场续不上）四处原先的 `screen = HOME` 全部改为停在舞台待机——垫场无条件开启（见第四件），这些路径上 `maybeStartFiller()` 照常接上随机歌，舞台不会静默。浏览页 BackHandler 改回 PLAYER；播放页原 BackHandler 删除（舞台按返回 = 系统默认退出 App；队列面板的两段式 Back 不受影响，它有自己的 enabled 条件）。
- **焦点**：播放页进入时新增一次性 `LaunchedEffect` 把焦点明确落在控制条首钮（暂停钮）——舞台成启动屏后不让横幅行的齿轮/语言芯片在树序上抢默认焦点；从浏览/后台返回舞台同理落控制条。

### 二、改称伴舞

- 全量 grep 用户可见文案，「小人」共四处，全部改「伴舞」：控制条开关 `💃 小人开/关` → `💃 伴舞开/关`（TvKey.DANCERS_ON/OFF 中文值）、后台提示 `选一位小人…` → `选一位伴舞…`、恢复默认确认文案 `六位小人的名字…` → `六位伴舞的名字…`。英文侧本来就是 Dancers，未动；诊断行本来就是「舞者/伴舞」，未动；服务端手机页无「小人」字样（选人区本就叫伴舞）。代码标识符、Prefs key（`dancers_enabled`）一律未动，不丢任何既有设置。源码里仅剩两处 KDoc 注释引用用户当年的原话（DancerImages/DancerAnims 的历史出处说明），非可见文案，保留。
- 新增回归断言：遍历全部 TvKey 中文值，断言不再含「小人」二字（`StringTablesTest.v1031Wording`）。

### 三、二维码白卡缩小

- 同一组件 `CornerQrCard` 一处改、全页生效：QR 边长 92→76dp（紧凑 72→60dp），卡内边距 7→4dp（紧凑 5→3dp），「扫码点歌」小字 11→10sp（紧凑 9→8sp），卡片整体明显小一圈。**扫码可靠性口径**：缩的只是卡片自己的白边——`Qr.encode` 的位图内含 ZXing 默认的 4 模块静区，本版逐像素未动，静区规范不受影响；二维码本体仍是纯黑白。

### 四、随机开关去掉：没人点歌自动就开

- 控制条 🎲 芯片删除（控制条剩九颗）；`toggleFiller()`、`fillerOn` 状态、Prefs 的 `randomFillerEnabled` 读写一并删除（旧安装里留下的 `random_filler_enabled` 键从此无人读，无害）。
- `FillerPolicy.shouldAutoStart` 去掉 `enabled` 门，签名改为三门：歌库就绪 + 真队列全空 + 无在播。触发点不变（歌库就绪、队列排空、唱完/切歌收尾）；真点歌切入垫场、垫场唱完不鼓掌、「不唱了」对垫场 = 换下一首随机，口径逐字未动。`startNextFillerOrHome` 随首页退役改名 `startNextFillerOrIdle`（续不上就停在舞台待机，不再有「回首页」）。
- 字符串表 `FILLER_ON/FILLER_OFF` 两键双语同删（双语对等测试守恒）。

### 五、左上品牌标题：金色，中文「一起唱卡拉OK」/ 英文「MySing」

- 位置：播放页横幅行左端、小齿轮右侧（中英芯片紧随其右，同排——中英切换仍在前台可改，是从退役首页搬来的原班芯片，持久化口径不变）。
- 新增 TvKey.BRAND_TITLE：中文「一起唱卡拉OK」、英文「MySing」，双语对等测试覆盖。字色 **金色 #FFD54F**——即代码里既有的 `gold` 常量（0xFFFFD54F），正是删除前首页「MySing」大标题用的同一色值，删首页前取定沿用；字号 24sp（紧凑 17sp）加粗，与旧首页标题同档。标题纯展示、不可聚焦，不抢控制条焦点；横幅行高维持齿轮高 36/46dp 未动，行中央的「下一首」文字与歌词带内的「正在唱」标题均不受影响，舞台不压。

### 顺手清理的死键

- 随本版变更成孤儿的 TvKey 一并删除（双语表同步）：`NOW_SINGING_CARD`（正在唱卡）、`PICK_FOLDER_GUIDE`（首页未选文件夹指引卡）、`FILLER_ON/FILLER_OFF`（随机开关）。

### 测试改动逐项说明

- 基线 303 → **304 个 0 失败**（只增不减）。
- 改写 2 处（行为变更所致，覆盖不减反增）：
  1. `FillerPickerTest.「auto start needs every gate open」`：删去「switch off」一条断言（开关门本身已不存在），其余三门逐门 veto 断言保留，签名改三参。
  2. `StringTablesTest`：删 `FILLER_ON/OFF` 四条断言与 `PICK_FOLDER_GUIDE` 两条断言（键已随功能删除）；`adminSettingsStringsRender` 的导语注释同步（原提及首页指引卡）。
- 新增 1 个：`StringTablesTest.v1031Wording`——品牌标题双语定值、伴舞开/关定值、后台两处伴舞文案定值、全表中文值「小人」清零断言。

### 产物与发布

- MySing-1.0.31.apk：22,409,760 字节，SHA-256 245c1062d50434b7bc14f702f810f3078fbcf1c31de4281a82bf385d68baf724，versionName 1.0.31 / versionCode 32，共享 keystore 签名（1336ee0a…befcc）。GitHub Release v1.0.31 已发布，API 回读附件 size/digest 与本地一致。代码提交 64613f9。
- 导航图一句话：启动 → 唱歌舞台（从未选过歌库 → 后台页选文件夹，返回落舞台）；舞台上返回键退出 App（队列面板展开/聚焦时先收面板、回控制条）；「🎵去点歌」进浏览页，返回键回舞台；舞台与浏览页各有一颗齿轮进后台，后台返回键从哪扇门进回哪扇门。
- 待用户真机验：① 开 App 直接是唱歌舞台、左上有金色「一起唱卡拉OK」+ 中文/EN 芯片，切 EN 后标题变 MySing；② 控制条是「💃 伴舞开」、没有 🎲 芯片，没人点歌照样自动随机开唱；③ 右上角二维码卡小了一圈、手机仍能扫；④ 去点歌页顶部有状态行小字 + 六个大入口 + 齿轮，返回回舞台；⑤ 后台页最底部版本号下面有署名行；⑥ 遥控开机焦点在控制条上。

---

## v1.0.32 — 邀请时向前一大步（2026-11-15）

### 起因：用户 20:16 一句话

「邀请的时候伴舞向前一大步，变大。跳舞时再退后」——前奏邀请段她迎向观众走近、站得更大，第一句开唱就退回原位原大小继续跳。

### 实现

- **包络函数**：新增纯函数 `DancerActivity.stepProgress(positionMs, firstSungStartMs, profile)`——前奏开头 700ms 内以 smoothstep 从 0 涨到 1（迈出）、整个邀请段保持 1、第一句开唱后再用 700ms 滑回 0（退后）；全程只由播放位置与第一句真歌词的开始时间决定，暂停即定格在迈步半途；无前奏的歌（MIN_INTRO_MS 规则下本无 INVITING）、无 LRC 的歌恒为 0，尾奏三段（OUTRO_HOLD/STILL）远在退后窗口之外同样恒 0；斜坡窗口另有 min(700ms, 前奏长/2) 的防溢出钳制，两条斜坡永不重叠。
- **两档尺寸**：进度驱动的是她的**布局高度**——跳舞高为舞台高 80%（紧凑 72%），迈满时涨到 95%（紧凑 88%）；走布局而非图层缩放，是为了让她 wrapper 里的脚下聚光圈按她自己的包围盒一起变大，且舞台区 BottomCenter 底锚不变、脚始终踩在舞台底边、向上长高即“走近”感；缩放叠加在既有 DanceMotion 姿态变换之上，邀请的前倾律动与节拍重音分毫未动。
- **机器人量化档数**：瓦力的包络量化为 **4 档硬切**（0 / ⅓ / ⅔ / 1，round 取整）——迈出与退后都是一格一格顿着变，与他既有的步进帧切、¼ 拍姿态表同一口径；其余五人平滑过渡。
- **包围盒与歌词带**：LyricsBand 几何一字未动——她变大只长高与长宽，宽度按帧宽高比（468/600）随高同涨；若长大后的宽度会越过伴舞区右缘（歌词带就起于其外一间隙处），她按恰好溢出的居中量左移，右缘钉死在区界上，生长只向左压在气泡背景上，绝不压歌词带（16:9 屏幕上大档宽度约占区宽 94%，通常并不触发左移）。
- **不套用的排面**：鼓掌六人排与换歌仪式六人排/独邀段的 DancerImage 调用一律未动；仪式独邀结束后若下一首自有前奏，其歌曲自身的 INVITING 迈步会自然接管。

### 测试

- 基线 304 → **315 个 0 失败**（只增不减，零改写）。新增 11 个全在 `DancerActivityTest` 的 v1.0.32 段：斜坡常量 700ms、无词/短前奏恒 0、起点为 0、涨坡中点恰 0.5 且单调、邀请段全程 1、开唱后退坡中点 0.5 并归零、全程扫查不越 [0,1]、机器人量化档位集合与中点 ⅔、机器人同样涨满与退尽、包络与 INVITING 相位对齐且不漏进尾奏。

### 产物与发布

- MySing-1.0.32.apk：22,409,756 字节，SHA-256 2834bf16a9f7c4a4dd4fc440284ee7914cb45cd007bba2774534908eced61e99，versionName 1.0.32 / versionCode 33，共享 keystore 签名（1336ee0a…befcc）。GitHub Release v1.0.32 已发布，API 回读附件 size/digest 与本地逐字一致。代码提交 e594e82。
- （过程注记：首轮 assembleRelease 的 Gradle 进程在运行环境重启后成僵尸并占住缓存锁，一度令后续构建假成功/锁超时；已全数杀掉并以 `:app:clean :app:assembleRelease` 干净重建，产物经 badging + 签名指纹 + DEX 内 stepProgress 符号三重核对后才拷贝发布。）
- 待用户真机验：① 点一首前奏长的歌（如《海阔天空》），邀请时她应向前迈一大步变大、第一句开唱平滑退回原位；② 瓦力伴舞时迈步应一格一格顿着变；③ 前奏短的歌（如 Youngblood）照旧直接跳、不迈步；④ 她变大时歌词不被压、聚光圈跟着变大。

## v1.0.33 — 补中间帧（2026-11-15）

### 起因：用户 20:20–21:10 两句话

「总感觉伴舞太机械，能再顺滑些吗」——重排（v1.0.17/v1.0.22）与 35% 淡化都已用满，姿势之间的跨度本身太大。用户点选「补中间帧，治本」，并定下总纲：「我非常喜欢那些舞者，尽量做得完美，让他和市面上的卡拉ok软件分别开来，做到遥遥领先」——补帧覆盖面随之扩围：全环间隙中高于该舞者中位距离者全补，最狠的 5 处一处补两张（1/3、2/3）。资产阶段已先行完成（提交 340d4f0，`dancers/inbetween/MANIFEST.md` 有逐间隙清单：五人各 30 处间隙、40 张，合计 200 张，放弃 0）；本版做集成。

### 集成

- **资源入库**：200 张沿用既有帧的命名续号——每位舞者的补帧接在原 60 帧之后编号 `_61`…`_100`（如 `dancer_modern_woman_61.webp`），进 `drawable-nodpi`，与原帧同一资源口径（600 高画布、底边基线、人物居中——集成前逐项量过：补帧人物 bbox 横向中心 0.500、基线 587，与原帧 0.499–0.501 / 587–588 一致，渲染是高度驱动+居中，接入不会跳位或忽大忽小）。舞者资源条目总数 **372 → 572**（aapt2 dump resources 实数）。`Dancers.frames` 五人各扩为 100 个引用，瓦力保持 60。
- **顺序表扩展**：新帧索引 60..99 按间隙升序分配、双补间隙内按播放顺序 t1 → 中点 → t2；`DancerPoseOrder` 五人的舞步链由 60 步扩为 **100 步**——原 60 帧的相对顺序一字未动，补帧按 MANIFEST 精确插在所桥接的那一步之后（含环尾第 59 步之后、绕回帧 0 之前）。瓦力 60 步原样。帧 0 仍是站立帧，`STILL_FRAME` 语义不变；邀请帧、静态图（鼓掌排）、仪式排面引用的都是 resId/inviteResId 与帧 0，逐一核对不受影响。生成脚本 `dancers/inbetween/integrate_v1033.py` 在落盘前把磁盘文件间隙集与 MANIFEST 表格逐项交叉核对（间隙集、双补集全等才继续），产物记录在 `dancers/inbetween/inbetween_orders.json`。
- **步进与淡化不变**：`PoseCycle` 仍一拍一步走扩展后的环（其 ordered overload 本就按 order.size 取模，零改动），交叉淡化 35% 口径不变——相邻帧更近之后，同一淡化自然更像运动；节拍重音相位不变。**BabyFall 核实**：它只吃绝对拍数（`stateAt(beats, bpm)`，12–20 拍的伪随机周期全在拍域里算），不引用任何帧号/步数，步数 60→100 对它零影响。
- **手机动画卡重采样**：`dancers/make_anim.py` 已更新——五人按新 100 步顺序在位置 0,10,…,90 采样（补帧自然入卡），瓦力仍按 60 步顺序 0,6,…,54 采样且成品与旧卡**字节一致**（md5 未变）。五人新卡合计与旧版同量级（732,506 字节总量含瓦力）。

### 每人步数变化

| 舞者 | 步数 | 补帧 | 桥接间隙 |
|---|---|---|---|
| 春丽 modern | 60 → 100 | 40（单补 25 处 + 双补 5 处×3） | 30 |
| 林语嫣 ancient | 60 → 100 | 40 | 30 |
| 姿三四郎 sumo | 60 → 100 | 40 | 30 |
| 小蛮 ancient_girl | 60 → 100 | 40 | 30 |
| 哪吒 baby | 60 → 100 | 40 | 30 |
| 瓦力 robot | 60（不变） | 0 | — |

### 测试改动逐项

- 新增 `DancerInbetweenOrderTest`（6 个）：五人 100 步/瓦力 60 步与全排列、原 60 帧相对顺序与 v1.0.32 逐字一致、瓦力整表未动、按 MANIFEST 记录重建期望序列与现表逐项全等、每人恰 30 间隙（25 单 + 5 双）且 60..99 各用一次、100 步环一拍一步含绕回。
- 改写 `DancerPoseOrderTest` 4 处：全排列测试拆为瓦力 60/五人 100 两条；一拍一步的环绕验证改用瓦力表（60 步口径不变，100 步口径由新测试覆盖）；blend 环绕断言改按 order.size/last 通用化；BABY 帧号范围 0..59 → 0..99。
- 总数 **315 → 322，全过、0 失败**。

### 产物与发布

- MySing-1.0.33.apk：28,721,104 字节（较 v1.0.32 +6,311,348，约 +6.0 MB，即 200 张补帧与重采样动画卡），SHA-256 5e6ddd5c9284087474c1415272b7650c958099d5e58b047bfeed01c1ab3a5d8f，versionName 1.0.33 / versionCode 34，共享 keystore 签名（1336ee0a…befcc）。GitHub Release v1.0.33 已发布，API 回读附件 size/digest 与本地逐字一致。
- 待用户真机验：五位真人伴舞跳起来应明显连贯（尤其原来跨度最大的动作衔接）；瓦力照旧一格一格；鼓掌排、邀请、尾奏站立与 v1.0.32 一致无变化。

## v1.0.34 — 默认名更换：林语嫣 → 陈秀颖、小蛮 → 汉娜（2026-11-15）

用户令：「将林语嫣名换成陈秀颖，小蛮换成汉娜」。改的是**出厂默认名**，不是改名功能本身。

### 改动

- 默认名全量替换（app/src 内旧名残留为 0）：`state/DancerKeys.kt` 的 LABELS（ancient 陈秀颖、ancient_girl 汉娜）与 LABELS_EN（Chen Xiuying / Hannah）、`ui/Dancers.kt` 两处标签、`server/PhonePage.kt` 写死的卡片 alt/span 与中英两份 JS dancers 字典。
- 英文名：陈秀颖 → **Chen Xiuying**；汉娜 → **Hannah**（通行译名）。
- **自定义名口径不动**：后台改过名的舞者，Prefs 自定义名仍优先于新默认名（恢复默认/未改过才显新名）——`DancerNamesTest` 新增一条把这条口径连同新默认名一起钉死。
- 历史不改：BUILD_REPORT 旧章节与 `dancers/inbetween/` 的 v1.0.33 素材生产记录（MANIFEST、集成脚本）里出现的旧名是当时史实，原样保留。

### 测试

- 定值/对等测试按新名更新：`DancerKeysTest`、`PhonePageTest`（中英两份字典与卡片）。
- 新增 `DancerNamesTest.v1034RenamedDefaultsAndCustomStillWins`：新默认名双语定值 + 这两位舞者的自定义名仍压过新默认名。
- 总数 **322 → 323，全过、0 失败**。

### 产物与发布

- MySing-1.0.34.apk：28,721,108 字节，SHA-256 2143a382980962e3760e2798b76e4643d5d369ae0440d83360889e86f39d5b43，versionName 1.0.34 / versionCode 35，共享 keystore 签名（1336ee0a…befcc）。GitHub Release v1.0.34 已发布，API 回读附件 size/digest 与本地逐字一致。
- 待用户真机验：电视端与手机点歌页上，古代女显示「陈秀颖」、古代女童显示「汉娜」（若此前在后台给这两位改过名，仍显示改过的名字，属预期）。

## v1.0.35 — 诊断行搬家 + 春丽邀请图补擦（2026-11-15）

### 起因

用户 23:01 发播放页截图问：控制条上方那排淡蓝小字是什么——是 v1.0.3 起常驻舞台的诊断行（状态/进度/playing/sink/bpm/伴舞），试机排障用的仪表盘。用户点选：「挪到后台页，舞台上不显示」。同版并入用户 23:06 报告的春丽邀请图残留缺陷（见下）。

### 诊断行搬家

- **舞台移除**：播放页删掉诊断行 Text（紧凑布局同样无）。舞台 Box 本就是 weight(1f)，腾出的高度自动归还舞台——歌词窗口按舞台实高自适应、控制条照旧贴底，不留空带。
- **错误横幅不动**：`PLAY_ERROR` 橙红横幅（ErrorDisplayPolicy）是故障信号、不是诊断行，留在舞台原处，口径未动。
- **后台页新增「诊断」区**：位置在后台页底部、版本号上方、署名附近；标题走新键 `TvKey.ADMIN_DIAG_TITLE`（诊断 / Diagnostics，对等测试守恒）。内容就是原来那份 `diagnosticsText`——拼装函数一字未改，字段与顺序全同（状态 · 位置/时长 · playing · sink · bpm · 舞者（含点歌人）· 伴舞阶段 · 伴奏降级提示）。
- **数值保活**：舞台的 33ms 轮询在 PlayerScreen 组合内，离开舞台即停；后台页自带 250ms 轻量 ticker 写同一份 `positionMs`/`durationMs` 状态，诊断区读 `diagTick` 订阅刷新——暂停/结束时静止的数值也会跟着状态翻。进后台不影响播放（Activity 级控制器，本就不停）。诊断数据的生产端无其他消费者因搬家断掉；`errorBanner` 仍由舞台 ticker 维护，返回舞台即恢复刷新。TvStrings 与 PlayerController 里指称诊断行位置的注释同步对齐新位置。

### 春丽邀请图补擦（用户 23:06 报告，打包前并入）

- 缺陷：`dancer_modern_woman_invite.webp` 她左侧腰边（画面右方、腰高处）悬空一只多余的手，手下方挂一小块灰色碎片——v1.0.30 清过这张图的其他碎片，这只手藏在她前臂下端、alpha 连通域与本体相连，漏网。
- 修法：外科式擦除，分三刀（多余手主体+灰片、手腕灰点、肘下两根手指尖+拇指尖残点），擦除范围全在缺陷包围盒内；盒外可见像素与原图逐像素一致（仅 24 个 alpha=0 像素的不可见 RGB 被编码器归一化）。画布 256×600、人物 bbox、基线（586）一律未动；无损 WebP 回存（87,588 → 83,734 字节）。擦后在海军蓝与洋红两种底上以全图+交界放大双重复核：无手、无灰片、无残痕，她本人两手（右臂伸出邀请、左手抚胸）完好。打包后又从 APK 内抽出该资源复验：缺陷区 alpha 全零。

### 二维码：本版不动

23:03 曾追加「二维码卡再收一版（字样上移、白底再减）」，用户 23:05 撤回（「先别做，我再想想」，且方向改为字样靠近底部，未拍板）。开发中短暂动过的 `CornerQrCard` 已逐字还原并与 v1.0.34 的 HEAD 版本比对一致——本版二维码卡与 v1.0.34 完全相同。

### 测试

- 新增 `StringTablesTest.v1035DiagSectionTitle`：钉死 ADMIN_DIAG_TITLE 双语定值（对等/非空由既有全表测试覆盖）。
- 总数 **323 → 324，全过、0 失败**。

### 产物与发布

- MySing-1.0.35.apk：28,717,243 字节，SHA-256 c282bcb7b0d708ee38890530b96a8cfa4ef9ce7fbd53d1bb09de65a2fa3a25c6，versionName 1.0.35 / versionCode 36，共享 keystore 签名（1336ee0a…befcc）。GitHub Release v1.0.35 已发布，API 回读附件 size/digest 与本地逐字一致。
- 待用户真机验：① 唱歌页控制条上方再无淡蓝小字、舞台更高；② 后台页底部「诊断」区数值是活的（进度在走、暂停会停）；③ 春丽做邀请动作时腰边干净、无多余的手；④ 二维码卡与上一版一模一样。

## v1.0.36 — 治抖（速度折减）+ 春丽 100 帧体检 + 雨一直下邀请修复 + 改名 Amy/秀颖 + 双语 logo + 二维码定版（2026-11-15）

APK：`MySing-1.0.36.apk`，29,005,620 字节，SHA-256 `a3a828334aecf35fcd5b5183c8079c9d9a93360365f9b445e80e607a90accd4c`，versionCode 37，共享 keystore 证书 SHA-256 `1336ee0a…`（apksigner 验过）。单元测试 **333 个，0 失败**（v1.0.35 的 324 + 新增 9：速度曲线/回归钉点 7 + 标题行空格 2）。舞步链长不变（100 步，无删帧）。

### 一、治抖：动作幅度随速度收（用户 23:08「跳舞时，人抖动得很厉害」，23:12 方案确认）

主线已量测排除帧对齐（相邻帧脚底基线平均差 <1px）；病因在 DanceMotion 的幅度叠乘：弹跳+摇摆 ±4.5°+重拍脉冲（现代 accent 0.12）只有 <80 BPM 有 0.7 折减，快歌满格泵动。

- 新增纯函数 `DanceMotion.tempoFactor(bpm)`：≤110 BPM = 1.0；110→140 平滑降到 0.40；140→160 缓降到 0.35 封顶（160 以上恒 0.35）。与慢歌 0.7 折减叠乘（区间不重叠，不双重打折）。
- 作用面：五位真人的 accent/bounce/sway（humanPose、sumoPose 全量幅度项）；哪吒仅常规 DANCING 的 wobble/bounce/accent 受折减，**摔跤状态机（FALLING/DOWN/RISING）豁免**——那是定时落点笑点、不是逐拍幅度（取舍在此注明）；**瓦力全豁免**——步进机械感是本色（离散档位含 1.04 缩放一字未动，clap 亦然）。
- `PoseCycle.fadeFraction(bpm)`：常速 0.35 不变，120→150 渐增到 0.50（快歌切换化开）；blend 按淡化比例归一；瓦力硬切例外不变。
- 回归钉点：96 BPM 下 MODERN/ANCIENT/SUMO/哪吒采样值与改前逐值一致（hand-computed pins）；原 120 BPM 的 accent 精确值测试移到 96 BPM（120 已入折减区，钉点须落在 1.0 区，原断言数值不变）。

### 二、春丽 100 帧全分辨率体检（用户 23:13「春丽中间有断手断脚」）

方法：10 张品红拼图逐张看 + 全部可疑帧全分辨率双底（海军蓝/棋盘）复核 + alpha 连通域/低 alpha 残云/画布边缘三项程序普查。基线全系 582–587，无对齐问题。处置汇总：**通过 83 / 擦除 9 / 重生成 8 / 删帧 0**。

**擦除（外科擦除，人物/画布/基线不动）**
- _03：靴侧 171px 悬空深色碎片 + 残云。
- _34：画面左侧悬空断手（与主体仅以低 alpha 细线桥接，通用规则删不掉——区域外科擦除：x[90,235]×y[270,470] 内非本体像素全删，本体以 alpha>110 核心膨胀 3px 保护）+ 细线圈 + 身后黑色模糊团（邻格虚化残留，按亮度<85+连通再擦）+ 6.7k 残云。
- _39：腿周 16,330px 烤入式投影云（全系最重）整体清除（实删 20,279px 含边缘晕）。
- _50：左侧 x≈120–145 竖排虚线残条 + **第三只手**（右臂末端两只手：腰前握着的是本尊，其下张开的手掌为多余手——按行段切除 + 指条切除 + 晕边清理，共删约 750px）。
- _27/_28/_29/_54/_86：200–500px 级淡残云轻擦。

**重生成替换（同姿势意图，设计零漂移：金色长发/白短上衣+白短裙/黑短靴；rembg u2net 抠图→主连通域→alpha 紧实→按原帧高/邻帧均高合成 455×600、基线 586、中心对齐原帧；全部一次过 QA，与舞步邻帧并排复核）**
- _13：短发变体+黑方块残影 → 双手贴脸颊、交叉步（原高 491）。
- _14：短发变体+黑方块 → 宽站位、右臂指左上/左臂指右下（482）。
- _23：抬腿至膝盖截断+左臂被画布切断+背后黑块 → 双腿双臂完整、臂侧展（邻帧均高 481）。
- _30：发际线撕裂+右手熔团+比例拉长 → 脸完整、左臂高举、右手贴耳（邻帧均高 497）。
- _44：爆炸 puff 发型 → 星跳、发丝分缕飞扬（461）。
- _49：右侧漂浮碎片+后靴熔化 → 手抚头顶、后踢腿靴形完整（574）。
- _53：大摆裙串模 → 贴身短裙、三分侧身、双拳胸前（494）。
- _60：举手被画布顶边切掉 30px → 手臂微弯、手完整入画、仰脸（575）。

**通过（83 帧，含主线拼图疑点复核不成立的）**：_19（全分辨率下为长发同款，拼图误判）、_46（指尖擦顶边 6px、手完整）、_11/_37（品红透过半透明发缘的伪影）、_20（脸侧黑影为拼图伪影）均无问题；其余 78 帧拼图+普查双清。手机动画卡已按现行采样重采样（采样位 tour[30] 正是被替换的 _30；六卡全部重出，modern 139,912 字节）。

### 三、《雨一直下》没邀请修复（用户 23:31 报告）

根因（主线查实）：该歌前奏 40 秒（首唱 00:40.44），但其 LRC 标题行是「张宇 -雨一直下」——横杠前有空格、后无空格；`isTitleLine` 用 `split(" - ")`（两侧都要空格）切不开 → 标题行被当成 0.60 秒的第一句歌词 → 判无前奏。

- 修法：不再切分。横杠两侧空格归一化（`\s*-\s*` → `-`）后**整行**与本歌歌手-歌名对（两种顺序）比对——严格性不变（必须整行恰好相等，真歌词不可能误中），且不误伤名字自带横杠者（Toy-Box、《Candy-》尾横杠歌名——切分法会把它们切成三段误杀，整行比对不会）。
- 回归夹具：该歌真实开头四行（标题 0.60「张宇 -雨一直下」/ 词：十一郎 1.60 / 曲：张宇 2.60 / 首唱 40.44），全程 INVITING 至 40.44；另加空格变体与 Toy-Box/Candy- 钉点。
- 全库离线扫描（复刻 LrcParser+splitArtistTitle+isCreditLine+firstSungStartMs+hasIntro，对 karaoke-convert/output 的 1,092 个增强 LRC 各跑旧/新逻辑）：**旧逻辑判有前奏 961 首 → 新逻辑 966 首（+5、−0）**。新增 5 首：周杰伦- 夜曲、小虎队- 红蜻蜓、高凌风- 牽不到你的手、李玟- Di Da Di、Sober-P!nk（均为「歌手- 歌名/歌手 -歌名」式间距）。注：《雨一直下》在 output 语料里的标题行拼接为「张宇 - 雨一直下」（两侧空格，旧逻辑已认），用户硬盘上那份是「张宇 -雨一直下」——新逻辑两种都认，夹具按硬盘形状钉死。

### 四、改名（用户 23:36）

照 v1.0.34 口径：现代女默认名 春丽 → **Amy**（中英同字，EN 原 Chun-Li 亦改 Amy）；古代女默认名 陈秀颖 → **秀颖**（EN: Chen Xiuying → Xiuying）。DancerKeys LABELS/LABELS_EN、ui/Dancers.kt displayName、PhonePage 卡片与中英 JS 字典、DancerNamesTest/DancerKeysTest/PhonePageTest/StringTablesTest 钉点全量同步；app/src 内旧名零残留；用户自定义名优先口径不变；历史注释与旧章节不改。

### 五、双语 logo 替换横幅文字标题（用户 23:47）

- 素材：`brand/logo-zh-source.jpg`（一起来唱卡拉OK 彩字标）、`brand/logo-en-source.jpg`（MySing / Your Personal Karaoke），均 1408×768 JPG、棋盘格是烤进像素的假透明底。
- 抠图：rembg（u2net，逐张单进程——批量跑会被 1GB 级模型下载+推理挤爆内存 OOM，逐张无事）。中文标一次干净（单连通域、海军蓝合成目检无残格无白边）。英文标副标题带被 rembg 啃伤（Y 缺角+整块棋盘格被当阴影保留）：定向修复——y≥458 起渐入区内，alpha = max(饱和度字母遮罩（金字 sat 高、棋盘格≈0），高斯模糊后的 rembg 阴影×0.55)，且非字母像素 RGB 同步换模糊版（纹理在 RGB 里、只糊 alpha 不够）——副标题完整可读、格纹全消、阴影成柔边。
- 成品：裁到内容包围盒+6px 发光余量 → `brand_logo_zh.webp`（859×449）/ `brand_logo_en.webp`（740×400），drawable-nodpi，q95。
- 代码：唱歌页横幅行齿轮后原 BRAND_TITLE 文字 Text 换成 Image——中文界面中文标、英文界面英文标（随 uiLang），高 = 横幅行 36/46dp，宽按图比例（aspectRatio 取 painter 固有尺寸），chips 与布局次序不动。
- 死键清理：`TvKey.BRAND_TITLE` 已无引用，自枚举与中英双表删除，StringTablesTest 中两条钉点断言随之移除（理由注在原测试处）；对等测试照常守恒（键的集合两边同步删）。

### 六、二维码卡定版（用户 23:51 拍板，取代此前一切二维码讨论）

`CornerQrCard`（全页共用同一组件）：只收白边——内边距 4/3dp → **2dp**，QR 76/60dp → **56/44dp**，整卡明显变小；「扫码点歌」保持在码**下方**、贴卡底（2dp 底边距）。码本身逐像素不动：`Qr.encode` 位图与 4 模块静区一字未改、不嵌任何图，扫码可靠性不变。横幅让位 padding（90/114）与队列面板 topPad（70/88）对新卡尺寸仍有富余，未动（收紧纯属 cosmetic 且有重叠风险）。

### 交付

GitHub Release v1.0.36（API 回读校验大小与 digest）；GOAL.md 进度同步。设备侧待用户验：快歌抖动是否消、春丽新帧顺滑、《雨一直下》邀请、Amy/秀颖 新名、双语 logo 显示、二维码新卡扫码。

## v1.0.37 — 其余五位伴舞全帧体检（2026-11-16）

APK：`MySing-1.0.37.apk`，28,940,709 字节，SHA-256 `5464ca4d9597d37cdfe68769bb8141295c2a7add03acaf608a5c2e4cb6cdada2`，versionCode 38，共享 keystore 证书 SHA-256 `1336ee0a…`（apksigner 验过）。单元测试 **333 个，0 失败**（本版零代码改动、仅版本号与帧资源；链长断言无调整——零删帧）。GitHub Release v1.0.37 已发布并 API 回读校验（大小与 digest 与本地一致）。

口径与 v1.0.36 Amy 体检完全一致：程序普查（alpha 连通域/低 alpha 云/画布边缘/基线/身高/中心）+ 品红联系表全看 + 可疑帧全分辨率双底（海军蓝舞台底/白底）复核。修复阶梯：外科擦除 → 同姿势重生成（逐张单进程 rembg、合成量测对齐才入库） → 删帧（本版未用）。基线普查结论：五人基线 585–587，无对齐问题，病灶全在帧内容。

### 汇总计数（通过 = 未列入问题清单的帧）

| 伴舞 | 帧数 | 擦除修复 | 重生成 | 删帧 |
|---|---|---|---|---|
| 秀颖 ancient_woman | 100 | _06/_21/_88 圆盘、_25 团块、_52 前片 + 全组碎片/云雾普擦 | 8 | 0 |
| 姿三四郎 sumo | 100 | _32 多余手、_56 断臂残桩、_04/_22 碎片、_43 盐雾云 | 3 | 0 |
| 汉娜 ancient_girl | 100 | _27/_28 云、_23/_47/_100 等碎片（仅擦除） | 0 | 0 |
| 哪吒 baby | 100 | _03/_04 暗块、_36 团块、_28/_08 云、_33 微点 | 29 | 0 |
| 瓦力 robot | 60 | 全组云雾普擦、_16 邻人切片+蓝团、_22 地面反光 | 7 | 0 |

另：六人静态图/邀请图 10 张快速复核，9 张通过；baby_invite 右下角有一小块机器人鞋尖残留（253 px）已擦除。

### 秀颖（ancient_woman）

- 擦除：_06/_21/_88 头侧海军蓝圆盘（纱带环内烤死盘）、_25 裙左团块、_52 身前竖片——navy 定向擦除后双底干净、纱带恢复半透明。全组另过一遍通用碎片/云雾擦除。
- 重生成 8 帧：_04 袖片脱离悬空、_07 袖片碎块——重生成后袖子成整片；_37 额前白斑+身后黑片与人物熔合不可擦，整帧重生成（发髻额发完整、黑片消失）；_01/_48/_80/_86/_87 弧带环内中性黑烟核——两轮擦除后仍留"光晕盘"，升级重生成。
- 弧带四帧（48/80/86/87）救援记：子代理三轮重生成全败——u2net 会把任何被带环围住的环内填成海军蓝盘、合成的最大连通域规则又会删掉不沾身的飘带。主线改用**背景色清除**救回：取生成图角落底色（6,16,43 一带），抠图内蓝调主导（B−R>10）且色距 <34 的像素即盘体，擦除；发丝暖色与纱上粉调不受影响。48 一次成功；86 用子代理第 2 次生成（近完美、仅肩后一团灰雾——海军蓝底上呈软阴影级，另擦掉步摇旁 1,010 px 脱落碎片）入库；87 双灰点定点擦除后入库；80 的生成图盘体是海军蓝+灰烟渐变、颜色清除不净，改用同批无环构图生成图（双臂舒展、飘带横流），按高度合成、带尖两侧各自然出画 10 px（与原图集袖带出画帧同例），双底干净。_48 合成后发髻内有几粒海军蓝小点（发内、舞台不可见），记录在案不处理。

### 姿三四郎（sumo，严守定版：灰腰带+白色前襟流苏）

- 擦除：_32 右肩后多一只无主手——五轮量测盒切除（最后一刀 x68–84/y300–316），背缘留亚像素台阶、显示尺寸不可见；_56 举臂后多一段平切断臂残桩，两轮盒切除干净；_04/_22 通用碎片、_43 撒盐盐雾云修剪。_03 的 sagari 流苏尖发暗蓝是原定版组内方差，不动。
- 重生成 3 帧：_49 双臂手部残缺锯齿、_50 右手被画布切、_57 双臂只剩肩桩——均按原姿势意图重生成，手脚完整、腰带定版一致。_49 子代理说明与参考图冲突（说明写双足下蹲、参考是抬腿），以参考图为准和解（抬腿+双臂完整）；_50 同理以参考图（双臂平展）为准，说明版（撒盐）生成图留档未用。

### 汉娜（ancient_girl）

- 仅擦除，无重生成：_27 云 3,729 px、_28 云 2,539 px、_23 碎片 118、_47 碎片 117+云 222、_100 碎片 71，及一批小碎片/云。_21/_36 的"紫眼"是品红联系表合成伪影、原图正常，通过。_47 左髻旁留一小缕灰丝（两轮门控擦除均 0 命中，舞台不可见），通过附注。

### 哪吒（baby）

- 擦除：_03 臂后海军蓝矩形块 6,787 px、_04 暗条 4,593 px、_36 举手后团块 377+11 px（指尖残留深色为手部自身烤入阴影，通过）、_28 云 1,729、_08 云 580、_33 微点。
- 重生成 29 帧（本版最大项）：_41–62、_68、_69、_70、_72、_77、_80、_81 原是**粉蝴蝶结女孩版**——与哪吒男孩定版（白尿布、无头饰）串模，系 v1.0.33 补间帧生成时漂移。整批按同姿势逐帧重生成为男孩版，合成几何逐帧核对（高=原高、基线相等、中心 ±2），双底 QA 全过；主线再逐帧独立复验（29/29 男孩、无蝴蝶结、姿势与原图 1:1）。

### 瓦力（robot）

- 擦除：全组云雾普擦（最大 _18 22,608、_23 6,194）。_16 右侧混入邻座机器人切片+49,742 px 海军蓝团：通用+navy（头部椭圆保护）→ 逐行间隙切 14,321 → 孤岛盒 → x≥352 扫尾，最终残留 2 px、脸屏完好。_22 脚下地面反光三轮清除（基线 586→529 是反光垫高消除、机器人本体未动）。事故记录：navy 规则**不可重入**——对 _16 二次运行啃掉脸屏玻璃（屏色同为蓝黑），已恢复并以头部保护单次重做；连通域规则对机器人危险（头颈连接细，扩展规则曾把 _47/_38 整个头当碎片），已回滚、只用一档规则。_38 通过附注（白底脸屏有轻微洗色、海军蓝底干净）；_47/_38/_16/_18 普查里的"远碎片"经定位都是自身头/手被半透明关节隔开的标记伪影，通过。
- 重生成 7 帧：_11 右腿原已是半透明幽灵腿（实心 2,643+半透明 ~5,500 px）、_13 雾头（头半透明、LED 眼糊）、_19 浓雾熔合+手臂靠雾桥悬空、_24 前臂脱离+木桩腿+鞋只剩影、_25 双腿下段褪成黑透、_46 缺手+悬空手+幽灵头——均按原姿势重生成，头实心、LED 脸清、天线在位、腿脚实心。_24 入库版为镜像姿势（举臂侧与参考相反、正向重生成被工具拒绝），舞步内读感自然，接受并注记；_13/_46 天线为定版小尖（非发光球），与设计图一致。
- _32 收尾新发现（终普查）：站立腿膝下整段泡在海军蓝块里——采样证实该区无任何亮像素、鞋从未可见，属断腿帧而非残影；先误用 navy 擦除（啃掉阴影里的鞋面）后改判重生成：按原姿势生成、站立腿实心到鞋完整，再定点擦除两腿间 2,814 px 蓝污；合成锚回 git 原始几何（高 450、基线 559——原图本就因蓝团垫高浮起，新帧与原行为一致）。

### 手机动画卡与交付

- `dancers/make_anim.py` 重采样：ancient/sumo/ancient_girl/baby/robot 五卡更新（采样位含被换帧），modern（Amy）未动不变。
- 终普查：460 帧基线无异常（robot _22 529、_32 559 为上述已裁定项），无 >400 px 真远碎片残留。
- 设备侧待用户验：五人新帧实机顺滑度（尤其哪吒 29 帧男孩版衔接、秀颖弧带四帧、瓦力 _32）。

## v1.0.38 — 伴奏接通 + 扫光单 layout + 绿色加深 + sumo_32 残点（2026-11-16）

APK：`MySing-1.0.38.apk`，29,008,000 字节，SHA-256 `0585fff85d8c100751769222125997eba0b85583155c5c300df140cb413fb1ba`，versionCode 39，共享 keystore 证书 SHA-256 `1336ee0a…`（apksigner 验过）。单元测试 **343 个，0 失败**（333 基线 +10：处理器格式/算法 7 + 双通道挂载结构钉点 2 + SweepLine 单 layout 结构钉点 1；SweepColorTest 色值断言按新绿更新）。GitHub Release v1.0.38 已发布并 API 回读校验。

### 一、伴奏接通（用户 2026-11-16 00:23「原唱和伴奏没什么区别」）

主线已实测算法本身够强（对歌库原文件跑 (L−R)/2，残余能量仅 18–37%），病在处理器没接通，本版查实是**三层**：

1. **格式门**：`VocalCancelAudioProcessor.onConfigure` 只认 PCM_16BIT + 恰双声道，其余一律 NOT_SET 被 sink 旁路。改：接受 PCM_16BIT 与 PCM_FLOAT、声道 ≥2（前两声道消音、其余声道原样直通），内部按格式分发 16 位/浮点两条消音路径，输出格式与输入一致；单声道与非 PCM 编码仍 NOT_SET。原 try/catch 全直通保命逻辑保留，(L−R)/2 算法本体不动。
2. **备用通道没挂**：plain-retry 播放器用裸 `ExoPlayer.Builder(context)` 构建，根本没有处理器，走备用的歌切伴奏等于没切。改：全工程只剩一个构建点，首发与重试都经 `KaraokeRenderersFactory` 挂**同一个** vocalProcessor 实例（结构钉点测试守：Builder 调用点恰 1 处、无裸构建）。`FallbackStateMachine` 的路径自此只表示第几次尝试，不再是两条不同的音频链，类注释已对齐。
3. **空包缺陷（本版新查实）**：旧消音路径用绝对寻址 putShort 写出缓冲，从不推进 position，`flip()` 后发布的是**空缓冲**——自定义通道上开伴奏等于没声音数据（新测试先以此形态失败、修复后转绿，为证）。改：写完显式 `output.position(size)` 再 flip。

**降级口径改实**：`accompanimentUnavailable` 不再是按路径写的存储字段，改为实时计算 `wantAccompaniment && vocalProcessor.configured && !vocalProcessor.isActive()`——只有处理器被 sink 配置过、且确实拒绝了本歌格式（单声道/非 PCM）才算降级；未配置（未知）不报、路径不再背锅。诊断行文案同步改实：「伴奏不可用（已降级普通播放）」→「伴奏不可用（此歌格式不支持消音）」。`setAccompaniment` 不再按路径分叉，两条路径都直接置 `vocalProcessor.enabled`。

### 二、扫光双层错位（用户 2026-11-16 00:29 截图：长英文行金/青横向错位约半字）

`SweepLine` 由「两个独立 Text 叠画」改为**单 Text 单 layout**：底层 Text 的 `onTextLayout` 捕获其自身 `TextLayoutResult`，扫光层在同一 draw 作用域内 `drawContent()` 画完青底后，save + clipRect 到原有 boundary（SweepProgress charWindows + getHorizontalPosition 口径不变），再以 `result.multiParagraph.paint(canvas, color = sweepColor)` 用**同一份 layout** 重绘——两层字形坐标由构造保证逐像素一致。注：本工程 Compose 1.10 的工件里没有 `DrawScope.drawText` 扩展（编译实证），故用 MultiParagraph.paint 的颜色覆盖重载，等价且同源。普通 LRC（无逐字标签）路径未动。结构钉点测试守：SweepLine 内恰一个 Text、含 onTextLayout 与 multiParagraph.paint 与 clipRect。

### 三、扫光绿色加深（用户 2026-11-16 00:33 看色卡亲选）

`SweepColor.LIGHT_GREEN`：#A9E5A1 → **#34C759**。金 #FFD54F、浅粉 #FFB7C5 不动；只改 MySing，MyLRC 未动。枚举名与后台 chip 文案（浅绿/Light green）沿用旧称，未在本版任务范围内。

### 四、姿三四郎 _32 左缘残点

主线复核 v1.0.37 成品时发现 `dancer_sumo_32.webp` 左缘中部残点：连通域普查共 3 个组件，本体之外为 67 px 碎片（x84–101/y308–316，原 _32 多余手五轮盒切后的边角）+ 3 px 微点（x124–125/y266–267）。仅对这两处独立组件清零 alpha（共 70 px），lossless + exact 保存——与原图逐像素比对：改动恰 70 px、人物本体 0 像素变化、画布 468×600 与基线不动；APK 内抽出该资源复验与源文件逐像素一致。

- 设备侧待用户验：随便点一首走过的歌切原唱/伴奏应立竿见影（消音后残余约两三成）；长英文行扫光不再双行；绿色深度是否合眼（后台扫光颜色选绿）。

## v1.0.39 — sumo_32 肩后指尖残桩外科擦除（2026-11-16）

APK：`MySing-1.0.39.apk`，29,007,390 字节，SHA-256 `85eb284d999bd2c64f0572fab10ee832d2e2c443a1f4ca3a2970fa3f6fb64c69`，versionCode 40，共享 keystore 证书 SHA-256 `1336ee0a…`（apksigner 验过）。单元测试 **343 个，0 失败**（零代码改动，与 v1.0.38 基线一致）。GitHub Release v1.0.39 已发布并 API 回读校验。

主线全分辨率复查发现 `dancer_sumo_32.webp` 姿三四郎右肩后方（画面左侧、肩线外）仍有两截指尖状残桩——正是 v1.0.37 报告的那只「肩后多余手」的指尖部分。它与人物本体 alpha 相连（不是独立组件），所以 v1.0.37 的盒切与 v1.0.38 的独立连通域清零都漏了它。查实：指尖带指甲（y≈297、x≈113–117 有深褐色指甲带），在轮廓上形成两级台阶（y288–291 凸出至 x=124、y292–307 凸出至 x=110–112）。

修法：以平滑肩背弧线为准绳切除——弧线锚点取自轮廓干净段（上方 y≤287 的 x=133、下方 y≥308 的手臂轮廓），PCHIP 单调插值穿过污染带，1px AA 斜坡收边；指根处的暗影/海军蓝缘饰仅在 y300–307 按色规则清除。母版 PNG 与出货 WebP 同步修（母版还顺带补清 v1.0.38 只清了 WebP 的 67 px 碎片与微点——母版此前仍带着）。

**轮廓外 alpha 普查**（手术带 y288–312，以上述弧线为轮廓、留 1px AA 余量）：修复前 **120 px**（严格口径 142）→ 修复后 **0**（严格口径亦 0）。全图 alpha 连通域 = 1（仅人物本体）；画布 468×600 与 alpha 包围盒（x 84–388、y 141–586）不变；轮廓变动仅限 y288–307，y308 以下与原图逐行一致。修复后海军蓝/洋红双底全图 + 肩部放大目检：肩线平滑、无指尖、无指甲、无台阶。APK 内抽出该资源（res/dd.webp）复验，与源文件逐像素一致。

- 设备侧待用户验：姿三四郎跳到 _32 帧时右肩后方干净（暂停在该帧最易看）。

## v1.0.40 — 紧急修复：恢复真裸重试 + 处理器输出恒 16-bit + 诊断行补错误码（2026-11-16）

APK：`MySing-1.0.40.apk`，29,007,383 字节，SHA-256 `a5811a7f0fce49ba7095107fe907858cacc70ec77daa64c8ad2afc706120ed39`，versionCode 41，共享 keystore 证书 SHA-256 `1336ee0a…`（apksigner 验过）。单元测试 **345 个，0 失败**（343 基线 +2 新增 float 转换测试；结构钉点 2 个与处理器 2 个为口径改写、计数不变，逐条注明于各测试类注释）。

### 回归归因（用户真机全灭）

用户装 v1.0.39 后报告「伴舞不动了，也不播放歌，泡泡会动」，按要求拍回后台诊断行，主线亲读坐实：**状态 IDLE · 0/276s · playing=false · sink=plain-failed**——两次构建尝试全失败、FallbackStateMachine 落 FAILED。证据链：v1.0.36 及以前一直能播，但用户历次截图（Youngblood、《心太软》等）sink 都是 **plain-retry**——即自定义 sink 构建（KaraokeRenderersFactory + DefaultAudioSink.Builder + 处理器链）在他设备上长期首试失败、一直靠真正裸构建的 plain-retry 兜底；v1.0.38 为让伴奏在备用通道也生效，把重试改成同一工厂构建（「全工程只剩一个构建点」），救生艇被拆、两试同死。这是 .38 的回归，与 .39 的素材改动无关（.39 零代码）。

### 修法一：恢复真裸重试（双路语义回到 v1.0.37 及以前的形态）

`PlayerController.buildPlayer(customSink: Boolean)` 恢复分发：尝试 1 = `KaraokeRenderersFactory` 带处理器工厂构建；尝试 2 = stock `DefaultRenderersFactory` 裸构建（无自定义 sink、无处理器）。`load()` 新歌回尝试 1、`handleError()` 首错重建为裸构建重试；`FallbackStateMachine` 类注释与 sinkLabel 口径随之恢复（custom / plain-retry / plain-failed，状态机逻辑本身未变）。`accompanimentUnavailable` 改为并集判定：`wantAccompaniment && (当前路径 != CUSTOM || (processor.configured && !processor.isActive()))`——裸通道上伴奏不可用重新算真降级，与处理器格式拒绝的实测口径并列；诊断行文案按原因分实话：custom 路径显示「此歌格式不支持消音」、其余路径显示「当前通道无消音」。`setAccompaniment` 在裸通道上不再置处理器 enabled（链里根本没有它），`isAccompaniment` 恢复「CUSTOM 路径且处理器开」的口径。结构钉点测试改写：钉死「尝试 1 工厂带处理器 + 尝试 2 裸构建」两条各自的形态、Builder 调用点恰 2 处、.38 的单构建措辞不得回潮。

### 修法二：处理器输出恒定 16-bit

`VocalCancelAudioProcessor.onConfigure` 声明的输出格式恒为 PCM_16BIT（采样率/声道随输入）；float 输入在 `queueInput` 内先逐样本转 16-bit（×32767 四舍五入、钳位），再走与原生 16-bit 完全相同的短域 (L−R)/2（多声道仍只消前两声道、其余转换直通）；disabled 时 float 也只转换不消音——本链永远不给 sink 喂 float（.38 前 float 是 NOT_SET 旁路、由 sink 自家链转格式，那条路是通的；.38 让 float 穿过本链是新增变量，.40 把它从链里彻底拿掉）。16-bit 路径逐字未动；保命 try/catch 保留（float 路径异常时发同格式静音，不发错格式字节）。处理器测试改写/新增：float configure 声明 16-bit 输出、disabled float 逐样本转换定值、enabled float 转换后消音定值（与 16-bit 路径同值）、float 多声道额外声道只转换不消音。

### 修法三：诊断行补错误码

`diagnosticsText` 在 `controller.lastError` 非空时把其全文附在行尾（「 · 错误 ERROR_CODE_…: …」，该字段本身以错误码名打头）——下次任何播放故障，一张后台截图就能定性，不必再靠 sink 标签推断。

- 设备侧待用户验：装上随便点歌应立即能播（大概率仍走 plain-retry 兜底，与 .36 时代一致）；若某首歌能走通 custom，伴奏对 float 歌同样生效；万一再遇不播，后台诊断行尾部的错误码就是定性依据，拍回来即可。

## v1.0.41 — 伴舞「左右闪」修复：帧骨盆锚点对齐 + 运行时减摇（2026-11-16）

APK：`MySing-1.0.41.apk`，30,336,531 字节，SHA-256 `62df376be7ff56a8d1dc01046ee93e9e89398657a47cbd3aeaf96bca167525fc`，versionCode 42，共享 keystore 证书 SHA-256 `1336ee0a…`（apksigner 验过）。单元测试 **345 个，0 失败**（与 v1.0.40 基线同数：本版无新增测试，DanceMotion 钉值 2 处按新摇摆幅度改写、逐条注明）。体积比 .40 涨 1.3 MB：524 张重编码帧按 q95 保存（原帧压缩更狠），换帧面干净。APK 内抽 `dancer_modern_woman_65` 复验，与对齐后源文件逐字节一致；aapt2 资源表伴舞条目 572 不变。

### 一、诊断：包围盒很稳，身体质量每步在跳

用户报告：「伴舞一直在左右闪，不是动作连贯问题，看得眼睛痛」（.40 播放已恢复，本版只治此视觉问题）。离线沿 `DancerPoseOrder` 真实舞步链复测（`dancers/measure_centroid.py`，与主线同口径：alpha 包围盒、躯干带 = bbox 纵向 25–60%、骨盆带 = 55–75%，质心以画布宽 % 计，相邻步 Δ）——主线数字复现无误：图的包围盒中心相邻 Δ 均值仅 0.11–0.80%（瓦力 1.98%），但躯干带质心 Δ 均值 modern **4.94%**（99 步中 68 步 >2%，最大 19.3%）、ancient 3.09%、sumo 2.44%、ancient_girl 2.16%、baby 1.94%、robot 3.12%。一拍一帧地播，眼睛看到的不是姿势在变，而是整个人每拍横向瞬移；运行时 DanceMotion 又在每帧之上叠整身摇摆旋转，雪上加霜。两手都治：帧锚点对齐（治瞬移）+ 运行时减摇（治叠加摇摆）。

### 二、锚点定义：骨盆带质心相对画布中心的偏移

舞台的渲染几何决定锚点必须相对画布中心量：播放页把每帧按固定布局高度绘制（宽度随帧自身宽高比），置于 `BottomCenter` 对齐的伴舞区内（MainActivity 舞台区代码）；全部画布同高 600 px、缩放一致，故源图点 x 的屏幕横坐标 = 区中心 + (x − W/2) × 同一缩放。画布现状：原始 60 帧每人共用一张画布（modern 455 / sumo 468 / ancient_girl 300 / baby 225；ancient 与 robot 各有两张：307+417、421+438），而 v1.0.33 的 40 张补间帧各自保留了生成时的独立画布宽——只有相对中心的锚点对混宽帧集是诚实的（同宽帧上它与绝对坐标对齐等价）。锚点取骨盆带（bbox 纵向 55–75%）alpha 质心——身体的真枢轴。

### 三、帧对齐执行（`dancers/align_frames_v1041.py`）

每帧横向平移 `shift = round((全链锚点中位数 − 本帧锚点) × 0.65)`：只补 65% 偏差，留 35% 天然 lateral 律动，不把舞跳成站桩。平移被本帧透明边距钳制——不裁身体、不改画布；被钳帧逐帧记录在 `dancers/alignment_v1041_log.json`：modern 25 / ancient 19 / sumo 16 / ancient_girl 5 / baby 3 / robot 0（多为补间帧：生成时人物贴边、边距仅 12 px，想要的位移最大 +88 px 只能落 +12 px，这部分残余偏差是边距物理上限，不硬来）。实际平移帧 524/560，其余 36 帧位移为 0、文件逐字节不动；重编码 WebP q95/method4。哪吒先查实：跌倒是运行时变换（`DanceMotion.BabyFall` 旋转 84°+下沉，全在运行时），他的 100 帧全是直立姿势（包围盒无一宽扁），照常对齐、无豁免；瓦力只对齐位置，步进硬切本色不动。静止图/邀请图是单张无步进，不动。同一整数位移同步镜像进源文件：`dancers/poses/frames_png` 母版 333 张 + `dancers/inbetween/` 补间源 191 张（映射按 integrate_v1033.py 的分配逻辑重建并与 inbetween_orders.json 交叉校验），画布不符者跳过并记录——本轮 0 跳过，未来重整合不会把闪烁带回来。

### 四、复测（双口径，如实并列）

口径一（主线原法，质心以各帧自身画布宽 % 计，相邻步 Δ 均值）：

| 舞者 | 躯干带 before → after | 骨盆带 before → after |
|---|---|---|
| modern (Amy) | 4.94% → 3.87% | 6.41% → 3.81% |
| ancient （秀颖） | 3.09% → 3.40% | 4.25% → 2.20% |
| sumo （姿三四郎） | 2.44% → 2.04% | 3.13% → 2.03% |
| ancient_girl （汉娜） | 2.16% → 2.27% | 3.30% → 1.33% |
| baby （哪吒） | 1.94% → 1.86% | 2.93% → 1.18% |
| robot （瓦力） | 3.12% → 3.16% | 3.89% → 1.36% |

口径二（屏幕真值：质心相对画布中心偏移，源图 px，相邻步 Δ 均值；`dancers/measure_anchor.py`）：骨盆锚点 modern 21.36 → 12.23 px（−43%）、ancient 15.29 → 7.72（−50%）、sumo 11.02 → 6.70（−39%）、ancient_girl 8.12 → 3.20（−61%）、baby 6.16 → 2.41（−61%）、robot 16.92 → 5.92（−65%——零钳制时恰好等于 0.65 补偿的理论残余 0.35 倍，反证管线无误）；modern 骨盆最大单步 101.9 → 69.9 px（残余主要来自被边距钳住的补间帧）。躯干锚点 Δ 降幅小（modern 17.93 → 15.13 px，ancient/ancient_girl/robot 近平）：躯干带相对骨盆的再分布是姿势本身（抬臂、侧倾的质量转移），骨盆钉住后它读作绕定点的舞动而非整人瞬移——「闪」的成分是整体平移，已由骨盆/包围盒锚点口径的大幅下降坐实消除；口径一的 % 数对窄画布补间帧有归一化放大，仅作对照存档，不作结论依据。

### 五、运行时减摇（DanceMotion，人类摇摆 ×≈0.45）

整身摇摆旋转幅度统一下调，与 v1.0.36 tempoFactor 的叠乘关系不变：modern 2.0° → **0.9°**、ancient 3.5° → **1.6°**、sumo 摇摆（原 ±4.5°，全场最大）4.5° → **2.0°**、哪吒跳舞相位 wobble 5.0/1.8 → 2.25/0.8。弹跳与节拍重音不是摇摆，不动。豁免口径不变：哪吒跌倒三相位（定时笑点）、瓦力步进 ±5°（本色）。钉值测试随改：96 BPM 定点旋转钉 modern −1.175571 → −0.529007、ancient −2.057248 → −0.940456、sumo −4.279793 → −1.902113（弹跳/缩放/下沉钉值不变，继续守 taper 平坦区）；sumo 范围测试上限 4.51 → 2.01、双向越界阈值 ±3 → ±1.5。

### 六、手机选人动画卡片

六张卡全部按对齐后的帧重采样（`dancers/make_anim.py` 原口径：100 步链取 0/10/…/90、瓦力 60 步链取 0/6/…/54，280 ms/帧、高 420、q80）：modern 138,976 / ancient 152,406 / sumo 120,568 / ancient_girl 86,466 / baby 57,030 / robot 168,034 B，合计 723,480 B。

### 七、过程注记

首轮对齐脚本的文件枚举用了字典序排序（_100 排到 _10 与 _11 之间），帧号标注与源文件镜像全盘错位——是源画布交叉校验的大面积不符（60+ 处 skip）当场暴露了它；出货帧本身因「每帧按自身骨盆计算位移」未受影响，但仍按纪律全量 git 还原后，以数字序 + 中心相对锚点重跑（顺带修正了绝对坐标锚点对混宽画布不诚实的问题），本章数字全部出自重跑结果。主线目检：modern 舞步链连续 10 步按渲染口径（等高、居中、底对齐）拼条对比——对齐后躯干在格内横向位置明显收稳，帧面无裁切、无残损。

- 设备侧待用户验：随便放一首舞曲看 Amy 跳舞——整个人应不再每拍左右瞬移，剩下的应只是姿势本身的舞动；快歌（~140 BPM）再看一眼减摇+taper 叠加后的观感；哪吒跌倒、瓦力步进应与以前一样。

## v1.0.42 — 肢体完整性专项全检（第二轮）+ 渲染层左右闪真因 + 二维码自愈（2026-11-16）

本版三件事：① 用户在 .38–.40 上又看到断手断脚残留（未指名），对六位伴舞做第二轮肢体专项复查；② 用户装 .41 后回报左右闪仍在（「不是自然律动，是整个身体左右闪」），主线定位到渲染层真因；③ .41 截图右上角二维码消失，查清是 IP 取值时机问题，一并修掉。

### 一、渲染层左右闪真因（与 .41 图内对齐互补，本条是「整个身体闪」的主因）

.41 的骨盆锚点对齐治的是**图内**锚点漂移；本条在**渲染层**：`DancerFrame` 的 Image 只设 `.height(heightDp)`，宽度随每帧自身宽高比（实测 0.195–0.78，差 4 倍）；`DancerImage` 内层 Box 未设 contentAlignment（默认 TopStart）、尺寸随最大子项。交叉淡化期间（每拍 35–50%）前后两帧左对齐叠放，窄帧相对其单独显示位置横移 (宽帧−窄帧)/2，淡化结束又弹回正中——整人每拍横跳+回弹，与图内容无关，图内对齐治不到。修法：内层 Box 改**固定宽** = heightDp × `SpotlightGeom.FRAME_ASPECT`（468/600，舞台几何其余部分早已假设的名义宽），contentAlignment = BottomCenter，两层 DancerFrame 在同一固定矩形内居中（最宽帧宽高比恰 = 0.78，不溢出）。连带：光池尺寸从此恒定；v1.0.32 的 stepOverflow 守卫名实相符；掌声排/仪式排的 Row 不再因帧宽变化互相推挤。结构测试 `DancerImageStructureTest`（2 例）钉死固定宽来源 + BottomCenter + 两层同矩形。

### 二、二维码消失修复（轮询自愈 + 占位卡）

病灶：`CornerQrCard` 的显示条件是 `remember(app.state.version) { Qr.lanIpAddress() }` 非 null——IP 只在队列 version 变化时重取，纯随机播放期长时间不刷新；开 App 时 WiFi 未连上、或中途断过再连上，二维码就一直缺席（IP 变更还会打出过期地址）。修法：根布局改用 `rememberLanIpAddress()`——首值同步取，其后 LaunchedEffect 每 5 秒慢轮询（`LanIpPoll.INTERVAL_MS`），纯状态机 `LanIpTracker` 只在值变化时发布新状态、位图只在 (ip, port) 变化时重组（`Qr.lanIpAddress()` 本身不动，不新开线程）。无地址时在原角位显示同几何的弱化占位卡 `CornerQrPlaceholderCard`（文案 TvKey.CORNER_QR_WAITING：ZH「等待网络…」/ EN "Waiting for network…"，下方保留扫码说明；无点击/无焦点）；三处二维码预留边距（Admin/Browse/Player）改无条件恒定，地址恢复时不发生布局跳动。测试 `LanIpTrackerTest` 8 例钉死占位↔二维码切换/同值不报变化/换址替换/掉线回占位/5 秒节拍。

### 三、肢体完整性专项全检（第二轮）

范围：六位伴舞全部舞步帧（人类各 100、瓦力 60，含补间帧与历次重画帧）+ 各自静止图与邀请图，共 **572 张**。方法：逐张全分辨率目检 + 肢体末端放大复核（程序只作辅助——相扑 _32 教训：残桩贴轮廓生长，连通域/alpha 普查抓不到）；六名检查员的 FLAG 全部由主线逐张亲验裁决，修复后自验板再逐张终验。处理口径：异物残留能擦则擦；真断肢一律**回源图重抠**（零漂移，本轮重画 0 帧）；重抠帧全部套 v1.0.41 骨盆锚点口径定标对齐（逐帧记录在 `dancers/audit142/`）。结论汇总（查出 = 处理完毕，踢出舞步链 **0**、重画 **0**）：

| 伴舞 | 查出 | 重抠 | 擦除/局部修复 | 说明 |
|---|---|---|---|---|
| Amy (modern_woman) | 12 | 5（04/24/33/41/invite） | 7（42/39 擦除；27/31/50/still 源图贴回；37 alpha 恢复） | 04 根因：补丁版发表把前臂涂掉，未打补丁的原版 A 表里手完整 |
| 秀颖 (ancient_woman) | 16 | 8（05/13/47/52/61/invite + 查源后 51/53） | 8（44/46/56/29/36/74/03/still） | 61 第三只手为隔纱透出的邻座手，手术剔除+纱纹理补回；其头后黑块经二次返修（双底验净，共删 1168px）才清净；90 销账（纱褶阴影） |
| 姿三四郎 (sumo) | 11 | 7（31/41/42/48/54/58/59） | 4（27/50/53/56） | 58/59 的「断手」查源坐实为**邻人之手**，单人重抠即排除；58 斜方肌补形经二次返修做谐波融合、53 右腿轮廓经二次返修按源图重建（逐行跳变 21px→1px）；30 销账 |
| 汉娜 (ancient_girl) | 3 | 2（46/invite） | 1（51 白裤透明裂缝以源图真色恢复） | 46 举手原被管线测地线划给邻座，双种子切回 |
| 哪吒 (baby) | 2 | 0 | 2（28 悬空粉指尖残片+暗渍擦除；invite 左脚灰三角擦除） | — |
| 瓦力 (robot) | 21 | 16（08/17/18/21/22/31/32/34/35/37/38/39/44/47/49/invite） | 5（07/23/33/45 残块擦除；23 上臂半透明段 alpha 剪影重建） | **38 整头缺失、47 整头+一臂缺失、39 面甲缺失**——git 考古证明 38 自 v1.0.37 起即无头（历轮全检漏网）；32 查源裁定源图有手指（出货「光滑圆顶」是抠图丢失），已恢复；06/10/12/14 天线变体销账 |

合计处理 **65 项**（重抠 38 / 擦除·局部 27 / 重画 0 / 踢帧 0）。口径偏离两处，均已论证并记录：秀颖 05 补回左手后原画布 307 装不下，按其既有标准宽画布扩至 417（渲染按高定尺寸，上屏大小不变）；sumo 重抠帧未用一刀切中位数高，改用原流水线尺度导出的逐帧自然高（与原出货高 ≤1px 吻合，姿势自然高本就在 373–510 间浮动）。另发现补间源映射一处对不上：出货 61 的真源是 `inbetween/ancient/after_0.webp`（非对齐脚本重建映射所指的 after_1）、74 源为 after_36——修复已镜像到真源文件，日后从补间源重整合时须先修映射表。

收尾全量普查（`dancers/audit142/qa_census.py`，572 资产连通域+触边）：真缺陷 1 处——瓦力 18 重抠后左上空域残留幽灵碎屑 2749px（海军蓝上不可见），已清除（出货+母版），复跑单连通域；其余标记逐个看图销账（瓦力 16 面甲分离、秀颖步摇流苏、轻纱在握点 alpha 谷分段、发丝尖、裙侧飘带尖、73 处构图触边——逐帧目检已覆盖「边缘切肢」项，无一被切）。

手机选人动画卡片：`make_anim.py` 整跑重采样；按采样口径核对——命中变更帧的只有秀颖卡（采样到 13/29/53/74）与瓦力卡（采样到 23），故仅此两张字节变化，其余四张采样帧未涉及、本就无需变。

### 四、测试与包

- 单测 **355**（345 基线 + DancerImageStructureTest 2 + LanIpTrackerTest 8），0 失败；舞步链未动，DancerPoseOrder/DancerInbetweenOrder 钉值不变。
- APK：`MySing-1.0.42.apk`，30,438,422 B，SHA-256 `313f66537965ec2663b1afd1d4fc6ca9d613ba3ada3f3f55707e9d727c438b31`，versionCode 43，签名证书 SHA-256 `1336ee0a…`（共享 keystore）。

- 设备侧待用户验：① 随便放一首舞曲看伴舞——整个身体不应再每拍左右横跳（渲染层主因已除，与 .41 的图内对齐叠加生效）；② 断开/重连 WiFi 或关着 WiFi 开 App 再开 WiFi——右上角应先显示「等待网络…」占位卡、联网后数秒内自动变回二维码；③ 伴舞抽查：瓦力第 38 步有头了、秀颖纱弧无第三只手、相扑抬腿帧脚完整。

## v1.0.43 — 伴舞大小归一（2026-11-16）

用户验收 .42 后：「就是有时会变大变小，但可以接受」——主线说明成因（渲染按画布高定尺寸，各帧人物占画布高度的比例不一，是生成尺度方差）后用户说「那就做吧」。本版只归一帧内容尺度；节拍重音的 scale 脉冲与前奏向前一步的变大是设计，未动。工具：`dancers/measure_size_v1043.py`（测量）+ `dancers/normalize_size_v1043.py`（归一），逐帧记录在 `dancers/normalize_v1043_log.json`。

### 方法

- **量**：身高比例 = alpha bbox 高 / 画布高（alpha≥8，与 .41 同阈值；画布高恒 600）。沿 DancerPoseOrder 全链出每位的中位数 / IQR / 相邻步 |Δ| 均值与最大（含环绕边）。
- **归一（带护栏）**：只处理比例落在中位数 ±25% 带内的帧——带外是真姿势高度（深蹲、鞠躬等），一律不动。带内帧按 `s = (中位数/比例)^0.65` 缩放内容（与 .41 同哲学：对数空间补 65%、不拉满），缩放锚点 =（该帧 .41 对齐后的骨盆锚点 x、脚底基线 y = bbox 底边），预乘 alpha 的 LANCZOS 缩放；放大被画布透明边距钳制（bbox 外扩 1px 算抗锯齿 fringe），画布尺寸不变，被钳帧逐帧入日志。缩放后 bbox 高不变（<0.5px）的帧留字节不动（noop）。
- **静止图/邀请图**同口径归一到舞链中位数（它们原本比中位数高 4–14%，是邀请→起舞切换处尺寸跳变的来源），12 张全部缩放、差距收窄约 65%。
- **镜像源母版**（防日后重整合把抖动带回）：PNG 母版（1–60 帧 + 邀请母版）直改；补间源不用 .41 脚本的重建映射（.42 已证其对 ancient 61/74 是错的），改按预乘缩略图 RMS **内容匹配**（接受的配对距离 ≤0.0076，近乎像素级一致），含糊的跳过并记录。共镜像 501 个源文件、0 跳过；匹配被拒 13 帧（秀颖 80/86/87/88、哪吒 61/62/68/69/70/72/77/80/81——多为缩略图近乎相同导致无法唯一判定，其出货帧本身已归一，只是源镜像保守跳过）。

### 结果（before → after，同口径复测）

| 伴舞 | 中位数 | IQR | 相邻Δ 均值 | 相邻Δ 最大 | 比例范围 | 静止 / 邀请 |
|---|---|---|---|---|---|---|
| Amy | 0.806 → 0.806 | 0.084 → **0.031** | 0.024 → 0.019 | 0.163 → 0.150 | [0.55,0.98] → [0.55,0.86] | 0.898→0.838 / 0.902→0.840 |
| 秀颖 | 0.765 → 0.765 | 0.088 → **0.037** | 0.022 → 0.015 | 0.092 → 0.107 | [0.60,0.88] → [0.60,0.81] | 0.843→0.790 / 0.850→0.792 |
| 姿三四郎 | 0.731 → 0.730 | 0.055 → **0.022** | 0.021 → 0.010 | 0.092 → 0.035 | [0.63,0.85] → [0.67,0.77] | 0.833→0.765 / 0.833→0.765 |
| 汉娜 | 0.490 → 0.490 | 0.048 → **0.017** | 0.012 → 0.006 | 0.067 → 0.057 | [0.40,0.57] → [0.41,0.52] | 0.508→0.498 / 0.515→0.498 |
| 哪吒 | 0.408 → 0.408 | 0.030 → **0.010** | 0.008 → 0.004 | 0.040 → 0.017 | [0.32,0.45] → [0.38,0.42] | 0.437→0.420 / 0.437→0.418 |
| 瓦力 | 0.815 → 0.815 | 0.070 → **0.025** | 0.046 → 0.021 | 0.212 → 0.212 | [0.60,0.96] → [0.60,0.86] | 0.877→0.835 / 0.877→0.837 |

处理计数：出货舞步帧缩放 **508**、noop 48、带外不动 4（Amy 9/20/77 = 0.547/0.592/0.597，瓦力 9 = 0.603，均为带外真姿势）、放大被边距钳制 35（Amy 16 / 秀颖 8 / 相扑 5 / 汉娜 3 / 哪吒 3 / 瓦力 0，逐帧在日志）。

如实说明三处未尽：① Amy 相邻Δ均值只降 21%——她的钳制帧最多（16）且最大步差与带外真姿势帧相邻，按护栏不硬拉；② 秀颖相邻Δ最大单步 0.092→0.107 微升——某步两侧一帧被钳、一帧足额，差动钳制所致（均值仍降 32%）；③ 瓦力最大单步 0.212 不变——该步紧邻带外不动的 9 号深蹲帧且另一侧恰为中位数附近的 noop 帧，属护栏预期。三者都是「真姿势不拉平」口径的直接后果，不是归一失效：六人 IQR 一致收窄约六成，与 0.65 补偿的理论残余（35%）吻合。

.41 对齐完好性复核：与 git HEAD 逐帧比骨盆锚点（相对画布中心），漂移 mean ≤0.31px、max ≤1.96px（缩放绕骨盆锚点构造性保持，残余来自缩放后骨盆带行重定义）。拼条目检：每位舞者取归一前步差最烈的连续 10 步窗口、按渲染口径（同高、居中、底对齐、海军蓝底）拼图，主线逐张亲看——无拉伸变形、无裁切、肢体完整、人物大小肉眼一致。

手机选人动画卡片：`make_anim.py` 六张全跑重采样，合计 720,298 B。

### 测试与包

- 单测 **355**（与 .42 基线同数：本版无代码改动，纯资产管线），0 失败；舞步链未动。
- APK：`MySing-1.0.43.apk`，31,152,751 B，SHA-256 `afa9e01d5992d121caf3c7358aed1c2f52b62859973617f98ef5931e8a3f6150`，versionCode 44，签名证书 SHA-256 `1336ee0a…`（共享 keystore）；包内伴舞资源条目 572 不变。

- 设备侧待用户验：放舞曲看 Amy / 瓦力连跳——人物大小应明显稳住，不再忽大忽小；深蹲、鞠躬等姿势仍保持其真实高度（护栏内不动）；邀请→起舞切换处不应再有尺寸跳变。

## v1.0.44 — 去人声 B 方案（分频消音）+ 点唱默认伴奏 + logo 白色光晕（2026-11-16）

用户拍板：去人声先用 B 方案（改进实时算法），A 方案（AI 分轨预制伴奏）延后不取消。另两条同日新规一并入版：点唱默认开伴奏、两个品牌 logo 向外发白光。

### 一、分频消音（B 方案本體）

旧实现的开启路径是全频带 (L−R)/2：居中人声压下去的同时，同样居中的低频（贝斯、底鼓）陪葬，伴奏发空发薄——这是「效果不明显」的一大半原因（另一半是 .40 已修的通道接线）。

新法（`VocalCancelAudioProcessor.cancelPair`，只动 enabled 的消音路径）：每声道一阶低通（分频点 180 Hz，系数 α = 1 − exp(−2π·180/采样率)，onConfigure 时按采样率算）拆低/高频段：

- 输出 = 低频段 (LP(L)+LP(R))/2 单声道和（双声道同送，低频完整保留）+ 高频段 (H(L)−H(R))/2（H = x − LP(x)，(L−R)/2 本体原样）。
- LP + H = x 逐声道恒等，所以全声像内容（单侧声道）输出仍恰为经典 x/2，逐样本成立（钉值 ±1 LSB）。
- 低通状态逐声道跨 buffer 保持，onConfigure / onFlush / onReset 清零（seek 不拖尾）。
- 不动的口径：输出恒 PCM_16BIT、mono/非 PCM 返回 NOT_SET、float 先转 16-bit 再处理、多声道只处理前两声道、disabled 逐字直通、保命 try/catch、双路构建形态（裸重试无处理器 + 如实降级）。

单测钉值（与算法同构的离散仿真值，Kotlin 实测同值域通过）：居中 60 Hz 正弦开启消音——旧算法输出能量 = 0，新算法保留 **90.0%**；带 2% 声道不平衡时新/旧保留能量比 ≈ **8,800×**（钉 ≥1,000×）；居中 1 kHz 正弦残余：旧 0、新 **3.14%**（≈ −15 dB，钉为「旧值 + 5% 输入能量」的绝对容差内——一阶裙边的价码，明写不藏）；跨 buffer 接缝逐样本全等（状态连续性钉死）；flush/reset 后输出与全新处理器逐样本全等。旧逐样本钉值测试 3 个因分频口径改写（单帧值由低通瞬态决定，如 (1000,200) 首帧 400→405；DC 恒定输入按设计归入低频保留），逐条理由写在测试类头注。

离线自测（《心太软》60–120 s 一段，ffmpeg 解码 + 同口径数值实现，附带参考、耳朵为准）：

| 指标 | 旧（全频带） | 新（分频） |
|---|---|---|
| 低频段（<180 Hz）能量保留 | **2.8%** | **81.8%** |
| 人声段（中置 300–3000 Hz）能量残余 | 8.9% | 17.0% |

低频救回来了：保留率约 29 倍，伴奏不再发空。人声残余如实记：由 8.9% 升至 17.0%——仍压掉约 5/6，但比旧法多漏约 8 个百分点，漏的是 180 Hz 一阶低通裙边在人声基频段（200–500 Hz）的穿透；这是规格（一阶、180 Hz）落地的固有代价，换的是低频的完整回归。若用户听感上觉得人声漏多了，后手是 A 方案（预制分轨），不在本版加码。

### 二、点唱默认伴奏（新规，单列）

规则（用户定）：**随机放的歌保持原唱，点唱的歌默认去人声**。落法：新歌开始（`startSong` → `PlayerController.load`）时按条目来源设默认——`EntrySource.ORDERED`（手机点歌、电视点歌、「现在唱」跳转、仪式锁定的下一首，全是 ORDERED）→ `wantAccompaniment=true`，经 `setAccompaniment` 同步处理器 enabled 与控制条「原唱/伴奏」芯片显示（芯片读的 Activity 状态在 startSong 里同源赋值）；`EntrySource.FILLER` → false。与变调同口径按歌重置；手动切换仍即时生效、只管本首。裸重试通道上的点唱歌：默认照设（wantAccompaniment=true），处理器不在链，`accompanimentUnavailable` 如实提示的口径不变。纯策略 `AccompanimentPolicy.defaultOnStart`（queue 包，与 FillerPolicy 同门），测试钉死 ORDERED→true / FILLER→false / null→false。

### 三、品牌 logo 白色光晕（新规，单列）

横幅左上角两个 logo（中文「一起来唱卡拉OK」图 / 英文 MySing 图）都要在深蓝底上带一圈向外扩散的白光，须贴图形轮廓、不要矩形背光板。落法（新 composable `BrandLogo`，全仓 logo 只有播放页横幅这一处绘制点——浏览页横幅无 logo 图，此一处即全覆盖）：同图以 `ColorFilter.tint(White)` 取白色剪影（alpha 即字形轮廓），垫底画 12 方向小偏移环（半径 3.0dp / 紧凑 2.2dp，每份 alpha 0.16）+ 一份居中放大 1.07× 的剪影（alpha 0.35）作光晕芯，叠印累积成向外 bloom；原图最后全 alpha 盖回，字形不糊。偏移与缩放全在绘制层（offset / graphicsLayer），盒子测量与旧版逐字相同（高 36/46dp、宽按图宽高比），光晕溢出不挤语言芯片。未用 `Modifier.blur`：API 31 以下静默失效，而 Shield 是 API 30——偏移叠印在所有版本上都真发光。

### 测试与包

- 单测 **361**（355 基线 + 处理器净增 5 + 策略 1），0 失败。处理器测试 9 → 14：原位改写 3（多声道、float 等价、float 多声道）、移除 1（旧逐样本钉值，由稳态钉值取代，理由见测试头注）、新增 6（低频保留、低频比值、1 kHz 残余、声像恒等、接缝连续、flush/reset 状态清零），净增 5。
- APK：`MySing-1.0.44.apk`，31,169,141 B，SHA-256 `41fd53eb6d2d567a658c7da77114d83bc68b79a9a07312d1d6d2d23a2df7e882`，versionCode 45，签名证书 SHA-256 `1336ee0a…`（共享 keystore）。

- 设备侧待用户验：① 点一首歌（走主通道的）听伴奏——低频应明显回来、不再发空，人声压制与旧法同级；随机歌应保持原唱、点唱歌应一上来就是伴奏（芯片显示「伴奏」），手动切回原唱只管本首；② 两个 logo 在深蓝底上应有贴轮廓的白光晕，旁边的中文/EN 芯片位置不动；③ 走裸重试的歌点唱时仍会如实提示伴奏不可用（默认状态照设、通道没处理器）。

## v1.0.45 — 仪式画面：下一首卡片上移 + 六人放大并站拢（2026-11-16）

用户原话两条，配套入版：「唱完6人出来邀请时，将歌曲文件名提高，6人再放大」；随后补一条：「六人可以靠近一些，现在分得太开」。纯布局改动：仪式时序（Ceremony.kt 的 8.4s 五段）、锁定/中断规则、keeper 独邀的常规尺寸与位置、光池逻辑，一律不动。

### 一、下一首卡片上移

`CeremonyStage` 的大卡片（32sp 金字，内容、字号、倒计时不变）从舞台正中（Alignment.Center）改到上方居中：`Alignment.TopCenter` + 顶边距 = 屏高 × 12%（舞台盒自身起于顶部横幅行之下，故卡片在屏幕上落在横幅之下的上方带）。仪式全程（鼓掌 / 齐邀 / 退出 / 独邀各段）同一个位置，不跳位。动机是配套：六人放大后，原在正中的卡片会被人群挤到，先让上去。

### 二、六人放大：高度公式（SpotlightGeom.sixRowHeightDp）

身高 = min（屏高 × 0.46， 屏宽 × 0.98 / 整排跨度系数）。旧口径 0.32（紧凑 0.36）废止。两种宽高比下实际生效（dp 口径，公式钉值测试覆盖）：

| 屏幕 | 生效身高 | 说明 |
|---|---|---|
| 16:9 电视 1920×1080 | **0.46 × 屏高**（496.8dp） | 收紧 pitch 后宽度上限不再卡住，目标值直接生效；整排跨度 ≈1878dp ≈ 屏宽 97.8% |
| 16:9 960×540 | **0.46 × 屏高**（248.4dp） | 同上，跨度 ≈ 屏宽 97.8% |
| 用户手机宽屏 ≈869×411 | **0.46 × 屏高**（189.1dp） | 目标值生效，跨度 ≈715dp ≈ 屏宽 82% |
| 4:3 1024×768（宽度卡住的例子） | 0.346 × 屏高（265.5dp） | 宽度上限生效：0.98 × 1024 / 3.78 |

队列为空时的独立掌声排（PlayerScreen 的 showCelebration）与仪式排共用同一公式、同一 SixInRow——用户眼里同一个「六人出来」的场面，一个尺寸、一套站位。

### 三、六人站拢：框体重叠（pitch 0.60）

成因：每人的画框宽 = 身高 × 0.78（FRAME_ASPECT），但人物本体在框内居中、两侧是透明边距；旧排法框挨框（spacedBy 6dp），中心距 = 0.78×身高 + 6dp，视觉上人站得很开。

改法：新增共享组合 `SixInRow`（仪式排与掌声排两处同口径）——固定跨度的盒内以显式 offset 定位，相邻中心距（pitch）= **0.60 × 身高**：透明边距互相叠、人物本体靠近，合影式站位；手臂张开的姿势允许轻微交叠（按用户口径，是预期效果）。整排跨度 = （0.78 + 5 × 0.60）× 身高 = **3.78 × 身高**，放大公式已按此重算（见上）。光池挂在每人自己的框上、随人放大，逻辑未动；重叠后相邻光池交融成一片舞台光，属预期。

### 四、交付与待验

- 单测 **366**（361 基线 + 5：pitch/跨度钉值、16:9 与宽屏手机的目标值生效、4:3 宽度上限、不超预算不变量），0 失败。
- APK：`MySing-1.0.45.apk`，31,169,135 B，SHA-256 `ce4e854f507c0253e0ff2e3d0e9fe3f22374065f31c817ddf5ea9ffb42b27e64`，versionCode 46，签名证书 SHA-256 `1336ee0a…`（共享 keystore）。
- 设备侧待用户验：唱完一首看仪式——卡片应在上方不再被人群挤、六人明显变大且站得拢；无下一首时的掌声排同尺寸同站位；keeper 独邀的位置与大小应与从前一致（交接无跳）。

## v1.0.46 — 电视端语音搜索（2026-11-16）

用户原话：「电视点歌里面可不可以加个语音搜索」→ 确认「好，加语音搜索」。范围只做这一件：浏览页搜索 + 语音输入；播放舞台、歌词安全带、仪式、队列规则一律不动。

### 一、先说清的事实：浏览页原本没有文本搜索框

电视浏览页此前只有筛选芯片（歌曲/歌手、语言、性别、歌手），文本+拼音搜索只存在于手机点歌页（`Catalog.search` / `PinyinInitials.matches`）。语音结果要有地方落、还要能改错字，所以本版先在浏览页补上搜索框本体，再把语音接到它上面——不是另起一套搜索：过滤走的仍是既有 `PinyinInitials.matches`（歌曲）与新增同规则的 `matchesText`（歌手名，子串/拼音首字母两条规则与歌曲侧逐字一致）。

### 二、搜索行（浏览页内，chips 行之下）

- 搜索框（占行内弹性宽）：显示当前查询词，空时显示提示「🔍 搜索歌名或歌手」；点/OK 打开原生 EditText 对话框编辑（与改名编辑器同款，Shield 出 Leanback 键盘），预填当前词、全选，存空即清空。行尾查询非空时多一颗「✕ 清除」芯片。
- 查询作用于当前列表之上：歌曲列表在 special（收藏/最近/全部+语言/性别/歌手芯片）的结果上再过一遍匹配；歌手列表按 `matchesText` 过名。
- 语音结果（或对话框保存）生效时：切到歌曲列表、清掉收藏/最近 special（语言/性别/歌手芯片保留），焦点自动落到结果第一行，遥控器直接接手选歌。

### 三、语音输入（系统 SpeechRecognizer）

- 入口：搜索框旁 🎤 语音按钮，遥控器可聚焦、OK 启动；紧凑布局同尺寸口径（12sp/小内距），行在浏览页既有的右侧二维码预留区之内，不挤既有元素。
- 识别：`SpeechRecognizer` + `ACTION_RECOGNIZE_SPEECH`（FREE_FORM），语言跟随 App 当前 UI 语言（中文→zh-CN，英文→en-US，纯函数 `VoiceSearch.languageTag` 钉值）；取第一候选填入搜索框状态（`VoiceSearch.firstCandidate` / `queryAfterResult`），走既有过滤；识别文字保持可编辑。
- 监听浮层：双语「正在听…说出歌名或歌手」对话框，Back 即取消（dismiss = cancel 识别）；出错/没听清给一句双语短提示，焦点还给 🎤 按钮。
- 权限：`RECORD_AUDIO` 运行时权限，首次点按钮先弹双语说明（只听搜索、不录唱歌），点「继续」才走系统申请；被拒后按钮只显示「没有麦克风权限，用打字搜索吧」，不再反复弹系统框。Manifest 本版只新增 `RECORD_AUDIO` 一个权限，外加 Android 11+ 包可见性 `<queries>`（RecognitionService，否则 `isRecognitionAvailable` 在有服务的设备上也会误报 false）。
- 可用性守卫：`isRecognitionAvailable` 为 false 时按钮置灰，行下常驻双语「本设备没有语音服务」，点击再提示一次，绝不崩溃（启动路径内重复检查一次）。判定逻辑在纯对象 `VoiceSearch`（buttonState/buttonEnabled），与 Android API 分离。
- 口径不变：本 App 的麦克风与唱歌话筒系统完全无关——话筒走独立功放，App 从不处理唱歌音频、不打分；此麦克风只听搜索命令。识别走设备自带语音服务，需要 WiFi 在线。

### 四、权限核对（如实记录）

本版 merged manifest 权限：INTERNET、ACCESS_NETWORK_STATE、ACCESS_WIFI_STATE、RECORD_AUDIO（+ androidx 自动生成的 DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION）。其中 **RECORD_AUDIO 是本版唯一新增**；INTERNET 是自 v1.0.0 起就有的存量权限——手机点歌的局域网 HTTP 服务靠它监听端口，没有它手机扫码点歌就断了，本版未动它。语音识别本身不经 App 的网络：走系统识别服务，App 侧没有为语音加任何网络权限。

### 五、交付与待验

- 单测 **372**（366 基线 + 6：VoiceSearch 5 个——语言映射、第一候选取舍、结果填入语义、可用性状态；PinyinInitials.matchesText 1 个），0 失败。SpeechRecognizer 本体是设备侧能力，未伪造测试。
- APK：`MySing-1.0.46.apk`，31,169,229 B，SHA-256 `ea24bf792d3b8186ec7c8b056ada126891ce7a28bdeb9178656e9dc279831249`，versionCode 47，签名证书 SHA-256 `1336ee0a…`（共享 keystore）。
- 设备侧待用户验：① 浏览页点 🎤，首次允许麦克风权限，说「刘德华 忘情水」类歌名/歌手——识别词应落进搜索框、列表立刻过滤、焦点在第一行；认错字时点搜索框改字应能改；② 英文界面下说英文歌名走 en-US；③ 拒绝权限后按钮只给提示不再弹框；④ 无语音服务的设备上按钮置灰有提示（他的 Note10+ 有三星语音服务，预计走可用路径）。

## v1.0.47 — 自动辨认伴奏文件并配对（2026-11-16）

用户原话：「下一版做自动辩认有伴奏文件的歌曲」。背景：独立的分轨 App 在原歌同文件夹生成「原名（伴奏）.mp3」（全角括号、时长与原歌严格一致、人声已分离干净）。本版让 MySing 自动认这份文件。仪式时序、伴舞、队列规则、语音搜索、Plan B 处理器本身一律不动。

### 一、扫描配对（library/AccompanimentPairing + LibraryScanner）

- 规则纯逻辑拆在 `AccompanimentPairing`：stem 以「（伴奏）」或半角「(伴奏)」结尾才算伴奏文件，只剥一层后缀；裸后缀（无原名）不算；标题只是以「伴奏」二字结尾、没有括号的，是普通歌曲，永不误判。
- 扫描时伴奏文件不进歌曲列表，而是按（分类文件夹， 原名 stem）配给同文件夹的原歌 → `Song.accompanimentRef` / `hasAccompanimentFile`。分类文件夹不同不配对；找不到原歌的孤儿伴奏静默忽略（不进任何列表、不报错）；伴奏自带的 .lrc 既不建歌也不抢原歌的歌词配对。
- 同名冲突（全角、半角各一份都在）：按文件名 plain 顺序取第一份（半角名排在全角前），每次重扫结果一致，与文件列举顺序无关。
- 扫描是整库重建：往硬盘里新增伴奏文件后，后台对账/手动重新扫描即自动配上，不需要重选文件夹。歌库缓存升到 v2 格式（每行第七字段存伴奏引用），v1 缓存按既有规矩整体作废、由紧随其后的全量扫描重建——冷启动先出缓存目录（带标记），扫描落地后配对补齐。

### 二、列表呈现

- 电视浏览列表：有伴奏文件的歌曲名后带小标记「 · 伴奏」（英文界面 "Acc."，新 TvKey.ACCOMP_BADGE，走既有双语表）。
- 手机点歌页：/api/songs 每首多带 `acc` 布尔，页面在歌名旁渲染既有 .badge 样式的小标记（中文「伴奏」/ 英文 "Acc."，页面字典新键 accBadge）。
- 伴奏文件本身永不出现在任何列表（按歌名/歌手/中文/英文/收藏/最近），永不被随机填充选中（填充只从扫描目录里挑，而它根本不是目录条目）；最近唱过记的仍是原歌。

### 三、播放切换（audio/PlaybackSourcePolicy + PlayerController）

- 选择策略拆成纯函数 `PlaybackSourcePolicy.choose(hasFile, accompanimentOn)`：关 → 原文件；开 + 有文件 → 伴奏文件（已去人声，绝不再过消音处理器）；开 + 无文件 → 原文件 + 实时分频消音（Plan B，现状）。
- v1.0.44 的默认规则顺延：点唱默认伴奏开 → 有文件就直接以伴奏文件起播；随机填充仍放原唱（原文件，哪怕伴奏文件就在旁边）；手动切换只对当前歌生效不变。
- 切换实现：`PlayerController.load` 多收一个 accompanimentUri；`setAccompaniment` 在文件/原唱之间切换时按当前进度换播媒体源（同一 LRC、同一进度、同一变调；位置在新文件时长已知时钳制在其内；暂停状态保持）。**源选择与处理器通道完全解耦**：文件伴奏不依赖 VocalCancelAudioProcessor，所以走 plain-retry 裸通道的歌也能用文件伴奏；连报错重试也保留当前文件（伴奏文件在裸通道上照常播）。`accompanimentUnavailable` 相应修正：正在播伴奏文件的歌永不报「不可用」；无文件时的如实提示逻辑不变。
- 诊断行（后台页）对有伴奏文件的当前歌追加「· 有伴奏文件」，正在播文件时再加「（正在播）」，方便设备侧核对配对是否被认出。

### 四、测试（399 = 372 基线 + 27，0 失败）

- `AccompanimentPairingTest` 7 个：全角/半角剥离、无括号不误判、裸后缀、只剥一层、后缀必须在末尾。
- `LibraryScannerTest` +9（共 14）：全部用真实中文文件名走真实扫描路径——全角配对且不建歌、半角配对、孤儿丢弃、无伴奏为 null、跨文件夹不配对、同名冲突与列举顺序无关、伴奏侧 lrc 不干扰、裸词标题是普通歌、重扫捡起后加的伴奏。
- `PlaybackSourcePolicyTest` 6 个：hasFile × 开/关 × 点唱/填充全矩阵（含「填充有文件也放原唱」「手动开优先文件不过处理器」）。
- `LibraryCacheTest` +2（共 8）：配对往返保真、v1 缓存整体作废。
- `KaraokeHttpServerSocketTest` +1（共 16）：真实 socket 上 /api/songs 带 acc 标志（中文歌 true / 英文歌 false），且列表仍只有两首原歌。
- `PhonePageTest` +1（共 19）：页面双语 accBadge 与按 s.acc 渲染的钉值。
- `FillerPickerTest` +1（共 12）：扫描后的目录喂填充选择器，永远只挑到原歌。
- 非 ASCII 口径：配对/扫描/缓存用真实中文文件名与引用；acc 标志经真实 socket 传输验证；设备侧（Shield/Note10+ 上 SAF 真实目录的配对与换播听感）仍待用户验。

### 五、交付与待验

- APK：`MySing-1.0.47.apk`，31,185,612 B，SHA-256 `91b1c043f04ad2cead6a398df09f0aaef6a3d13d7edacdd9e04266cf1d73c702`，versionCode 48，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：① 往一首歌旁边放「歌名（伴奏）.mp3」，重扫后电视列表和手机页该歌应带「伴奏」标记、歌单总数不变；② 点唱该歌应直接以伴奏起唱，切回原唱进度不跳；③ 随机填充唱到该歌时仍是原唱；④ 没有伴奏文件的歌行为与从前一致（实时消音）。

## v1.0.48 — 六人排大收紧 + 面板避让 + 卡片再上移（2026-11-16）

起因是用户在 v1.0.47 上拍的实况截图（手机横屏、仪式邀请段）：① 瓦力被右侧「已点歌单」队列面板盖住一半——六人排横跨到了面板预留带下面；② 用户原话「完全可以再靠近很多」——每人的实际身形远窄于 0.78 画框，0.60 的 pitch 仍然太宽。随后追定两条：③ 下一首卡片再上移；④ 六人再放大。本版五件事：收紧 pitch、整排避让面板、卡片上移、身高目标提高、瓦力个人小偏移收尾。

### 一、实测数据（六人排实际用的帧，alpha > 8 包围盒）

六人排鼓掌段画的是每人的站立原图（resId），邀请段画 invite 图；全部画布高 600 px，身形宽度以画布高为单位：

| 伴舞 | 站立图画布 | 站立 bbox x | 身形宽（站立/邀请） |
|---|---|---|---|
| Amy | 199×600 | [7, 192] | 0.308 / 0.362 |
| 秀颖 | 380×600 | [9, 366] | 0.595 / 0.317 |
| 姿三四郎 | 305×600 | [16, 288] | 0.453 / 0.485 |
| 汉娜 | 190×600 | [5, 185] | 0.300 / 0.245 |
| 哪吒 | 178×600 | [4, 174] | 0.283 / 0.202 |
| 瓦力 | 243×600 | [7, 237] | 0.383 / 0.355 |

六人的人物在各自画布内都基本居中（中心偏差 ≤ 0.01 身高；Amy 左右透明 7px/7px、瓦力 7px/6px）。相邻两人「身形边缘刚接触」所需的中心距（两帧取大）：Amy–秀颖 0.452、秀颖–相扑 0.524、相扑–汉娜 0.377、汉娜–哪吒 0.292、哪吒–瓦力 0.333。绑定对是秀颖的站立图——汉服大袖张开，包围盒宽 0.595。

### 二、整排收紧：pitch 0.60 → 0.48，跨度 3.78 → 3.18

统一 pitch 定为 **0.48 × 身高**（`SIX_ROW_PITCH_FRACTION`，跨度公式随之为 0.78 + 5×0.48 = 3.18）。此时五对相邻身形的边缘间隙：+0.028 / **−0.044** / +0.103 / +0.188 / +0.147——只有最宽的一对（秀颖袖口对相扑侧身）包围盒交叠 0.044，属用户已认可的「手臂张开姿势轻微交叠」；其余都留正缝。仪式排与独立掌声排共用 `SixInRow`，同口径生效。

### 三、面板避让：整排只许待在预留带左界以左

- 预留带宽沿用 LyricsBand 的既有口径并抽成单一出处 `LyricsBand.reserveWidthDp(屏宽)` = 0.19 × 屏宽 + 12dp（面板宽 + 一条缝），恒定预留、与面板是否显示无关。
- 高度公式（`SpotlightGeom.sixRowHeightDp(屏宽, 屏高, 预留带宽)`）= min（0.58 × 屏高， （屏宽 − 预留带宽） / 3.18）。
- 位置公式（新增 `sixRowLeftDp`）：整排在「屏宽 − 预留带宽」的可用宽度内居中。于是宽度封顶时右界恰好落在预留带左界上、永不越界——「整排右界 ≤ 预留带左界」由构造保证，不靠收紧碰巧，单测以不变量形式钉住（8 种屏幕尺寸全验）。仪式排、独立掌声排两处同改。

### 四、卡片再上移 + 身高目标 0.58

- 仪式下一首大卡片顶边距：屏高 × 12% → **× 5%**（贴近横幅行下方），五段同一位置不跳位，内容/字号/倒计时不变。
- 身高目标 0.46 → **0.58**，实际生效取「目标 / 收紧跨度 / 面板避让」三者最小：
  - **16:9 电视（1920×1080）**：485.3 dp ≈ **屏高 0.449**——面板避让封顶（可用宽 1543.2 / 3.18）。比 v1.0.45 的 0.46 略低 0.011，但六人站得近得多（pitch −20%）且整排完整避开面板，无人再被盖。
  - **用户手机宽屏（≈869×411 dp）**：217.6 dp ≈ **屏高 0.529**——同样宽度封顶，较 0.46 明显放大。
  - 0.58 目标本身只在超宽屏（如 2560×1080）生效。

### 五、瓦力边距对称验收：三种手段都用了

收紧 + 避让居中之后复核两端视觉边距（自可用区边缘起算）：Amy 视觉左边距 0.2358 × 身高、瓦力视觉右边距 0.1975 × 身高——**仍差 0.038**。原因：两端槽位的视觉边距只取决于各自画布宽高比在 0.78 固定槽位里的居中深度（Amy 图窄 0.332、沉得深；瓦力图宽 0.405、沉得浅），与 pitch 无关；居中又把两边等量抬升，所以收紧和避让都消不掉这个差。故按原验收标准保留瓦力个人小偏移：`SixInRow` 内仅瓦力的槽位左移 0.038 × 身高（`SIX_ROW_ROBOT_LEFT_SHIFT_FRACTION` / `sixRowRobotShiftDp`，阈值 8–128 下实测差 0.035–0.038，稳健），移后其视觉右边距 0.2355 ≈ Amy 的 0.2358，对称达成。他的光池在同一槽位内、随他一起移；其他五人位置、他的独舞/邀请位置均未动。哪吒–瓦力间隙移后仍有 +0.109，不挤。

### 六、测试（403 = 399 基线 + 4，0 失败）

- `SpotlightGeomTest` 六人排一节重写：pitch/跨度钉值（0.48 / 3.18）；缝隙依据钉值（五对半宽和，只有一对交叠且 ≤ 0.05、其余 ≥ +0.02）；电视/手机/4:3 三个场景的生效身高钉值（485.3 / 217.6 / 257.1）；超宽屏目标生效时左界居中钉值（34.8）；「永不伸到面板下」不变量（8 种尺寸：身高 ≤ 0.58、跨度 ≤ 可用宽、右界 ≤ 预留带左界）。
- 瓦力偏移 2 个：偏移量 = 实测边距差（0.1975 + 0.038 ≈ 0.2358）、随身高线性缩放且远小于 pitch。
- LyricsBand 的 reserveWidthDp 抽取为纯重构，compute 行为不变，既有 LyricsBandTest 不动即过。

### 七、交付与待验

- APK：`MySing-1.0.48.apk`，31,185,618 B，SHA-256 `109e7d102ea538f9ea1bcbdb0b68a7d71780d6506085b6ae419bf0936c416f4a`，versionCode 49，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：① 仪式和唱完掌声时六人明显更近、更大，瓦力完整露出、不再被点歌面板盖住；② 下一首卡片贴近横幅下方；③ 秀颖与相扑之间袖口轻微交叠观感可否接受。

## v1.0.50 — 邀请动画（含弯腰）+ 五人排（Amy 抱汉娜）+ 鼓掌动画（2026-11-16）

> 说明：v1.0.49 按用户指令中途停掉、**从未发布**（无 tag、无 Release、商店与 GitHub 上都不存在这个版本）；其已完成的半成品（InviteCycle 骨架、Dancers 的 RowFigure/HOLD_COMBO、Spotlight 的五人几何、已转好的 57 张 webp）经逐项审查后直接折叠进本版，与弯腰帧一并交付。本版 versionCode 50（已发布的 v1.0.48 为 49，顺延一位）。

用户三句话定的三件事：「汉娜能不能让 Amy 抱着」（现实中汉娜是 Amy 的女儿）、「邀请可不可以做成动画」、「邀请时他们能弯腰吗」；外加「鼓掌也做成动画，一人两帧就可以了」。全部素材先画图、逐帧全分辨率 QA、经用户看图批准后才集成（站立/邀请 6 帧/鼓掌 2 帧/弯腰 2 帧，组合另有一套）。

### 一、邀请动画：手势 + 弯腰的完整帧链（新 InviteCycle）

- 每位伴舞一条 8 帧链：邀请手势 6 帧 → 半弯 bow_0 → 弯到位 bow_1。播放序为链式往返 `0,1,2,3,4,5,6,7,7,6,5,4,3,2,1`（CHAIN 把弯到位帧重复一次，往返后它连占 3 步 = 到位多停一拍），全周期 16 步 × 250ms = 4.0s，与被它取代的旧整身鞠躬周期（INVITE_PERIOD_MS）相同。
- 帧选择是调用方时钟的纯函数（暂停冻结）：solo 前奏邀请走播放位置、仪式群邀与 keeper 独邀走段内时钟。仪式两个邀请段都是 2000ms，250ms/步恰好 8 步——手势正好走到弯腰顶点结束，不会半路断在抬手处。
- 人类帧间沿用 PoseCycle 的 crossfade 口径（步内前 35% 淡入）；**瓦力全程硬切**（blendFor 返回 null，与跳舞/尾奏的豁免一致）。帧本身承载手势与弯腰，整身姿态改走中性 NEUTRAL_POSE——旧的单帧 + 倾斜鞠躬（DancerActivity.invitePose / Ceremony.invitePose）退出舞台（函数保留、仍有单测钉住，不再被舞台调用）。邀请时向前变大的布局放大（v1.0.32）不变；无前奏直接跳舞等既有规则不变。
- 三处邀请全覆盖：歌曲前奏 solo、仪式第②段群邀（排内每位各播自己的链，组合播 hold 链）、仪式第④段 keeper 独邀（EXITING 段 keeper 以链的静止帧淡入，SOLO_INVITE 段播完整链）。仪式 EXITING 段排内定格在手势完成帧（链的第 5 帧）随淡出化去，与旧版「定格邀请帧」等价。

### 二、五人排：Amy 抱着汉娜（SixInRow → CelebrationRow）

- 排的构成改为五位：[Amy 抱汉娜组合][秀颖][相扑][哪吒][瓦力]（Dancers.ROW_FIGURES；组合不是可选伴舞、没有自己的 Dancer 记录，只存在于排内呈现；点歌页选伴舞仍是六位，汉娜 solo 跳舞/邀请一切照旧）。
- 几何按五位重新推导（SpotlightGeom.ROW_*）：pitch 按实测身形宽定 **0.52 × 身高**，跨度 = 0.78 + 4×0.52 = **2.86**。实测口径同 v1.0.48（alpha>8 包围盒、按同时态取最坏值），本版把弯腰帧也纳入同时态复测——四对相邻的「刚接触」中心距：组合→秀颖 0.553（邀请第 3 帧绑定）/ 秀颖→相扑 0.521（站立帧）/ 相扑→哪吒 0.382 / 哪吒→瓦力 0.333；弯腰各态均不绑定任何一对。pitch 0.52 下边缘间隙 −0.033 / −0.001 / +0.138 / +0.187：只有最宽一对包围盒轻微交叠 0.033（秀颖袖尖搭组合边缘，用户已认可的轻微交叠），第二对恰好相切。
- 面板避让与居中公式不变（高度 = min(0.58×屏高, (屏宽−预留带)/2.86)，整排在可用宽内居中，右界 ≤ 预留带左界由构造保证）。实际生效：**16:9 电视 1920×1080 → 539.6 dp ≈ 屏高 0.500**（宽度封顶；比六人排的 0.449 明显放大——少一个身位买回了尺寸）；**用户手机宽屏 ≈869×411 dp → 238.4 dp = 0.58 目标本身**（宽度上限 241.9 不再绑定，六人排时为 0.529）；4:3 1024×768 → 285.8 ≈ 0.372（宽度封顶）。
- 瓦力个人偏移**退役归零**：新首位是组合的整幅 468 画布，实测两端视觉边距——组合左边距 0.2000 × 身高、瓦力右边距 0.1975 × 身高——只差 0.0025（约 1dp），构图自身对称；偏移机制保留在原处（ROW_ROBOT_LEFT_SHIFT_FRACTION = 0），日后美术再失衡可复用。

### 三、鼓掌动画：两帧真拍手（新 ClapCycle）

- 每位两帧（张开 _clap_0 / 拍合 _clap_1；组合为汉娜在怀里张开 ↔ 拍合），375ms/帧交替（用户定的 350–400ms 区间中值，全周期 750ms、约每分钟 80 下）。仪式鼓掌段与独立掌声排（无下一首的送别）同口径。
- 身体走中性姿态、只有手在动（图就是这样画的）；旧的静帧 + 弹跳姿态（DanceMotion.clapPose，300ms 周期）退出舞台——其周期会与帧交替互相漂移（函数保留、单测不动）。

### 四、素材入包

- 新增 71 张 webp（六位单人各 10 张：邀请 6 + 弯腰 2 + 鼓掌 2 = 60；组合 11 张：站立 1 + 邀请 6 + 弯腰 2 + 鼓掌 2；与 APK 内 webp 条目增量 +71 恰好对上）：.49 已转好的 57 张逐张与源 PNG 比对核验后复用（序号映射 invite_01=第 0 帧起、clap_open=张开帧，均实测对位；有损 quality≈90 级），弯腰 14 张本版按同口径补转（PIL quality=92）。原始 PNG 只留在 dancers/ 目录，不进 APK（aapt 资源表核对：amy_hannah 11 项、bow 14 项、invite 42 项、clap 14 项齐全）。
- APK：33,309,460 B（v1.0.48 为 31,185,618 B，+2,123,842 B ≈ +2.0MB，全是新动画帧）。

### 五、测试（409 = 403 基线 − 9 + 8 + 7，0 失败）

- 新增 InviteCycleTest（7 个）：链形状钉值（CHAIN=[0..7,7]、250ms、全周期 = INVITE_PERIOD_MS）；帧序全程（出手势→半弯→弯到位连占 3 步→往返回收→4s 回到静止）；仪式 2s 段恰好到达弯腰顶点；blend 在链邻居间淡化、弯腰顶点 previous==current 无幻影淡化；瓦力 blendFor 恒 null、人类恒非 null；ClapCycle 375ms 交替钉值；素材完整性（六位伴舞各 6+2 帧链、五人排构成与顺序、组合无 Dancer 记录、点歌名单仍是六位）。
- SpotlightGeomTest 排一节重写（8 个）：五人 pitch/跨度钉值（0.52 / 2.86）；四对间隙依据钉值（只许最宽一对交叠 ≤0.04、第二对相切 ±0.005、其余 ≥+0.10）；电视/手机/4:3/超宽四场景生效身高钉值（539.6≈0.500 / 238.4=0.580 / 285.8≈0.372 / 目标生效时 left≈135.1）；「永不伸到面板下」不变量（8 种尺寸）；两端边距对称钉值（0.2000 vs 0.1975、差 ≤0.003、偏移恒 0）。
- DancerImageStructureTest（v1.0.42 的固定矩形钉值）原样通过：DancerImage 仍是一个固定宽 Box、三处 DancerFrame 调用，新增的 framesOverride/labelOverride 只是换了帧表与标签来源，矩形与双层淡化结构未动。

### 六、交付与待验

- APK：`MySing-1.0.50.apk`，33,309,460 B，SHA-256 `c4d7828ff83adcc1fff0eb687ff51e378e987f67920c41ed21bcb1068b0489cf`，versionCode 50，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：① 前奏邀请是完整动画——伸手做「请」再弯腰致意，瓦力是一段段的机械感；② 仪式群邀/keeper 独邀同样弯腰，2 秒段恰好弯到位；③ 六人排变五人排，Amy 抱着汉娜站第一位，鼓掌是真拍手（手张开/拍合交替）；④ 电视上五人约屏高一半、手机上到 0.58，瓦力不被面板挡、两边留白对称；⑤ 汉娜被点中 solo 时仍是她自己跳、自己邀请。

## v1.0.51 — 已点歌单面板瘦身 + 后奏鼓掌 + 电视点歌选伴舞（2026-11-16）

用户一句话定的三件事：「正在唱和下一首别出现在已点歌单里，唱完3秒，如果后奏没结束，就让全部人出来鼓掌，电视点歌也可以选伴舞」。三项都是存量机制上的改法，无新素材、无新权限。

### 一、电视「已点歌单」面板只列下一首之后的歌（QueuePanelModel 重写）

- 面板行模型改为只吃等待列表：正在唱的那首（原 ▶ 行）和队列第一首（下一首）都不再出现——正在唱有歌词上方的「正在唱」行、下一首有横幅/仪式大卡片在报，面板只管还排在下一首后面的歌。行序号在面板内从 1 重新编，但每行携带的 waitingIndex 仍是队列真索引，遥控三动作（现在唱/下一首唱/删除）逻辑与落点不变。
- 可见性改为「等待列表 ≥2 首才出现」：只剩下一首或一首不剩时面板整体不显示，不留只剩标题的空壳（旧的「暂无排队」页脚随之退役，字符串保留在表中未删）。面板消失时一并清掉它的焦点簿记（panelFocused/actionIndex），免得残留标志吞掉舞台的 Back。
- 焦点落点随之修正：控制条方向上进入面板第一行（取行模型的首行 waitingIndex，不再写死 0）；「下一首唱」执行后被提的那首成为下一首、自动离开面板，焦点落到面板新的第一行（无行则回控制条）；删除后剩余不足 2 首时焦点回控制条，否则落在滑入原位的行。
- **手机点歌页完全不动**：它的队列来自 PlayQueue 本身（不经 QueuePanelModel），仍显示完整队列、仍能看到自己排第几并删除；点歌回执「前面还有 X 首」的计数口径也不动。

### 二、唱完 3 秒、后奏未结束：全员出来鼓掌（新 OutroClap）

- 触发判定拆成纯函数（ui/OutroClap.kt）：点唱的歌（ORDERED，填充不适用）、有 LRC、最后一句唱词结束时刻（沿用 DancerActivity.lastLyricEndMs 的现行口径：增强 LRC 的行尾结束标记，没有时用最后一句开始时刻）+3000ms 仍**严格早于**歌曲总时长 → 在该时刻舞台换成五人排全员鼓掌，陪后奏播完。恰好 3 秒后奏（+3s 与结束时刻重合）不触发；无 LRC、无时长、后奏更短都不触发；「不唱了」的歌走退出流程、条目被替换，天然到不了这一段。
- 计时只认**播放位置**不用墙钟：暂停时 positionMs 冻住，这 3 秒和鼓掌帧（帧时钟同样走 positionMs − 触发点）一起冻住，恢复播放才继续。
- 画面与歌结束后的流程共用同一个 CelebrationRow、同一几何（SpotlightGeom 的行高/左界/面板避让）：歌曲真正结束时，有下一首走仪式（第①段鼓掌即此排的延续）、无下一首走掌声送别，两种接管都不闪烁、不跳位、不重进场；区别只是鼓掌时钟从位置切回掌声墙钟，帧相位可能翻一帧（张开/拍合交替本身即如此）。原 solo 伴舞在全员出来时退场（条件与掌声送别同口径），排里有他本人，不出现两次。
- 此阶段**只有画面没有掌声录音**：掌声录音仍归歌曲结束后的仪式/送别，不和后奏音乐打架（playApplause 只在 onSongEndedNaturally 里调用，本段不碰）。

### 三、电视点歌也能选伴舞（新 TvDancerPickerDialog）

- 浏览页点中一首歌不再直接下单：先弹一步到位的伴舞选择（六位站立帧小图 + 名字卡片横排），焦点默认落在「电视」这个点歌人上次用的伴舞上（名字金色标出），OK 选定即点歌，Back/点外取消、不点歌；只是路过浏览不弹。选完的歌按现有规则出所选伴舞（舞台按点歌人查 Prefs 的既有路径）。
- 存储与手机页共用同一份 Prefs.dancerFor/setDancer（键 = 点歌人名）：电视写的是自己点歌人名（当前 UI 语言下的 电视/TV，与订单署名同名同源）那一条，手机上每个人的选择互不覆盖；手机页的选人逻辑与界面一行未动。
- 名字走既有 dancerDisplayName 解析：房主在后台改过的名、当前 UI 语言都即时生效；新增字符串仅两条（DANCER_PICK_TITLE / DANCER_PICK_HINT），中英双表齐全（StringTablesTest parity 钉住）。

### 四、测试（416 = 409 基线 − 7 + 6 + 8，0 失败）

- QueuePanelModelTest 按新契约重写（6 个）：下一首无行、其余从 1 重编且 waitingIndex 保持真索引；只有一首等待时无行且面板隐藏；空等待隐藏；恰好两首等待是面板出现的下限；canPromote/canPlayNow 规则原样钉住（旧契约的 7 个测试——▶ 行、填充行标记、只有正在唱也显示等——随行为退役删除）。
- 新增 OutroClapTest（8 个）：长后奏触发点 = 末句结束 +3000ms；恰好 3 秒不触发、3 秒多一毫秒触发；短后奏/歌词越界不触发；无 LRC、无时长（0/−1）不触发；活动窗 [触发点, 总时长) 两端边界；同一位置重复求值结果恒定（暂停不走字的构造性钉值）；DELAY_MS = 3000 钉值。
- 改动 3 无新增纯逻辑可测（预选即 Dancers.byKey 的既有回退，已有覆盖）；双语 parity 由 StringTablesTest 自动覆盖新键。

### 五、交付与待验

- APK：`MySing-1.0.51.apk`，33,309,456 B（与 v1.0.50 的 33,309,460 B 仅差 4 B——纯代码改动、无新素材），SHA-256 `276bf8b242141c318d62a6410576b9afe32b15308193e6d1c1f0f9a3758a0460`，versionCode 51，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：① 点两首以上的歌，看电视面板只剩下一首之后的歌、序号从 1 编，手机页队列照旧完整；② 唱一首后奏长的歌：最后唱词完 3 秒后五人出来鼓掌（无掌声声）、歌一结束仪式/送别无缝接上，暂停时鼓掌和倒计时一起冻住；③ 在电视浏览页点歌：先弹伴舞选择、上次选的人已被预选（金名+焦点），OK 点歌、Back 不点歌，唱起来出的是刚选的伴舞。

## v1.0.52 — 伴舞跟歌绑定：点歌那一刻定格，之后改选只对下一首生效（2026-11-16）

用户原话：「选好一首歌和舞伴后，这首歌的舞伴就不要再改变，然后再选下一首歌和舞伴，那么这个舞伴就配这首歌就能再变了」。一条规则变更：伴舞的绑定对象从「点歌人」改成「这首歌」。无新素材、无新权限。

### 一、旧机制（退役）

伴舞按点歌人名字存在 Prefs（dancerFor/setDancer），舞台、仪式 keeper、诊断行都在播放时按 `entry.orderedBy` 实时回查这份存储。后果正是用户这次否掉的两点：点歌人中途改选，正在唱的歌台上伴舞跟着换（KaraokeApp 的 dancerSetter 还专门 bump 一次状态去触发这次实时换人）；同一人早先点的歌轮到唱时，出的也是他最新选的那位，而不是点那首歌时选的那位。

### 二、新机制：QueueEntry.dancerKey 快照

- `QueueEntry` 新增 `dancerKey: String?`（不可变 val），`PlayQueue.add` / `KaraokeState.order` 新增同名可选参数：点歌那一刻把当时选中的伴舞冻进条目，条目一生（排队、正在唱、仪式 keeper）只读自己的快照。没带选择的条目（随机填充、无线索的点歌）快照为 null，读取时按既有 `Dancers.byKey` 回退默认 Amy——填充行为与 v1.0.51 完全一致。
- 三处读取全部改读快照：舞台 solo 伴舞、仪式 keeper（`Dancers.byKey(next.dancerKey)`）、播放器诊断行的舞者名。`MainActivity` 里不再有按点歌人查伴舞的播放路径。
- 中途换人随之取消：`KaraokeApp` 的 dancerSetter 去掉 `state.bump()`（那次 bump 的唯一目的就是触发台上实时换人），改选只写存储。两套语义不并存——旧回查代码与注释一并改写，没有留下任何按人解析的后门。

### 三、快照从哪来：点歌通道三处

- **手机页**：点歌请求体带上页面当时正选中的伴舞（`who:myDancer`）。服务端 `/api/order` 定格顺序：请求带了合法 `who` → 用它，并顺手刷新该名字的「上次选择」存储；没带或不合法（旧版页面）→ 回退到存储里该名字的上次选择；再没有就是 null（默认 Amy）。
- **电视点歌**：v1.0.51 的一步选择器选定后，`orderFromTv(song, dancer.key)` 把所选直接传进订单快照；`setDancer(电视, …)` 仍照写，但只作下次打开选择器时的预选记忆。
- **存储的定位变更**：Prefs 的按人存储从「绑定来源」降为「上次用的那位」预选记忆——手机页卡片的初始选中、电视选择器的焦点预选、手机间经 `/api/queue` 的 `dancers` 字段同步，都仍走它；播放侧再无一处读它。手机页与电视的选择 UI 形态一概未动。

### 四、文案

- 手机页伴舞提示（静态 HTML 与中英词典同步改）：旧文案承诺中途可换（「唱到你的歌时想换人，点一下电视上立刻换」/ "Tap anytime during your song to switch — the TV updates right away"）已删除；新文案中文「点歌时选的伴舞就配这首歌，定了就不变；想换一位，下一首歌再选。」英文 "The dancer you pick is locked to the song when you order it — it won't change afterwards. Pick a different one for your next song."
- 英文标题 "Pick your dancer" 改中性的 "Pick a dancer"（中文标题「选伴舞」本就中性，不动）。电视选择器的标题/提示（「选择伴舞」/「选好按 OK 就点这首歌」）本来就是跟歌措辞，不动。中英 parity 由既有测试覆盖。

### 五、测试（421 = 416 基线 + 5 新增，0 失败；无删除，2 个既有测试就地更新）

- 新增 PlayQueueTest（2 个）：快照冻入条目——先以相扑点 A、改选机器人再点 B，A 当前条目是相扑、B 是机器人，A 唱完 B 上台仍是机器人；无选择点歌的条目快照为 null。
- 新增 KaraokeStateTest（1 个）：状态层同场景钉值——两次点歌各带当时的选择，第二条不回写第一条，推进后上台条目仍带自己的快照。
- 新增 KaraokeHttpServerSocketTest（1 个）：真 socket + 真（内存）存储的全链路——先 /api/dancer 选相扑、无 `who` 点歌快照到相扑；中途改选机器人，已排条目纹丝不动；下一首点歌快照到机器人；另一人带 `who=baby` 点歌，快照为 baby 且其「上次选择」被刷新；`who` 不合法时回退存储选择。全程中文点歌人名，走真实 UTF-8 请求体。
- 新增 PhonePageTest（1 个）：新提示文案双语在页、旧「立刻换 / updates right away」措辞已绝迹。就地更新 2 个：`requestsCarryThePageLanguage` 的点歌请求体钉值加上 `who:myDancer`；`pageCarriesBothLanguagesOfText` 的英文标题钉值改 "Pick a dancer"。
- 旧语义没有专门的单测可删：中途换人当年活在 Activity/App 的组合代码里（按人回查 + bump），不在纯逻辑层；本次以新快照测试替代其契约，并在本节明示替换关系。

### 六、交付与待验

- APK：`MySing-1.0.52.apk`，33,309,458 B（与 v1.0.51 的 33,309,456 B 仅差 2 B——纯代码改动、无新素材），SHA-256 `45cf839ab701358f20223bd0f1b81996f75726f1b8675f3fdd81cdbd4d24763d`，versionCode 52，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：① 手机先选甲点一首 A，再改选乙点 B：A 唱起来出甲、B 出乙；② A 唱到一半在手机上改选丙，台上仍是甲（不再实时换人）；③ 电视点歌选一位，唱起来就是那位；下一首电视点歌时选择器仍预选上次那位；④ 没人点歌时的随机填充仍是 Amy。

## v1.0.53 — 哪吒起身加过渡；尾奏三段时序对齐：定格 2 秒 + 喘气 3 秒，全员 +5 秒出来（2026-11-16）

两项动作细节修正，都是用户在真机上看出来的：哪吒摔倒后一下弹回直立太突兀；后奏的节奏要分清「先定格、再喘气、然后全员才出来」。

### 一、哪吒起身：单段弹起 → 三段过渡（DanceMotion.BabyFall）

- **被取代的旧口径**：起身是单独一段 0.4 秒——二次曲线回正 + 反向过冲摆动（荡到 −14°）+ 放大弹跳（scale 到 1.09），读起来就是「啪一下弹回来」。
- **新口径**：起身拆成三段顺序衔接，总时长 0.90 秒（`RISE_TOTAL_SECONDS`），仍是纯变换纯函数（播放位置驱动、暂停冻结）：
  1. **撑起（PUSH，0.25 秒）**：像用手撑地爬起，倾角从躺平的 84° 平滑（smoothstep）收到半起的 37.5°（用户给的 35–40° 区间取中点，`RISE_HALF_DEG`）；
  2. **站直（STAND，0.35 秒）**：从 37.5° 平滑收到 0°，无过冲；
  3. **站稳回摆（SETTLE，0.30 秒）**：直立后一个 ±2° 量级的小回摆（`SETTLE_SWAY_DEG`，带 1−0.5v 衰减：一摆出去、荡回来时已更小），一下即止，结束恰好回正，然后接回跳舞。
- 细节：两段运动都以 smoothstep 缓动，段与段交界处速度为零，不顿挫；scale 全程 1.0（旧弹跳取消）；下沉量（sink）随倾角成比例回收（躺平 0.38 → 直立 0），起身过程连续离地。新增纯函数面：`RiseStage` 枚举 + `riseStage(progress)` / `riseStageAt(beats, bpm)`，供测试钉段界。
- **不变**：倒下 0.3 秒、躺 1 拍、每 12–20 拍伪随机的触发节奏、不出现的场合（鼓掌/静止/邀请/OUTRO_HOLD 期间从不开始摔倒）。

### 二、尾奏三段时序：定格保留，喘气定为 3 秒，全员触发点 +3s → +5s（OutroClap）

- 用户原话：「歌唱完3秒喘气，全部人才出来」。本版把尾奏明确成三段顺序衔接（点唱的歌）：
  1. 最后一句唱词结束 → **定格最后一个舞姿 2 秒**——v1.0.22 的 OUTRO_HOLD **原样保留**（本版一度拟取消定格，用户改口后作罢；`DancerActivity` 的相位机、`outroHoldPose`、0.4 秒融回站立帧及其全部测试口径一概未动）；
  2. 然后转站立 **喘气 3 秒**（STILL + 呼吸，新增常量 `OutroClap.BREATH_MS = 3000`）——用户说的「3 秒」就是这一段喘气；
  3. 喘气满 3 秒、即最后一句结束 **+5 秒** 时，若后奏还没结束 → 五人排出来鼓掌陪后奏。
- 因此 `OutroClap.DELAY_MS` 由 v1.0.51 的 3,000 改为 `DancerActivity.OUTRO_HOLD_MS + BREATH_MS` = 5,000：.51 的 +3s 是从唱词结束直接起算（那时喘气段还没有自己的定时），本版把定格与喘气分开计数，触发点对齐到 +5s。
- **其余口径全不变**：触发仍须严格早于歌曲总时长（后奏恰好 5 秒不触发）；计时只走播放位置、暂停冻结；3–5 秒的短后奏由结束流程（仪式/送别）接管，不重复进场；随机填充仍无全员鼓掌；后奏鼓掌段仍只有画面、没有掌声录音。MainActivity 侧仅注释口径同步（3+ s → 定格+喘气共 5s），渲染与接管逻辑未动。

### 三、测试（428 = 421 基线 + 净增 7，0 失败）

- BabyFallTest：删除旧测试 `risingOvershootsAndDancingResumes`（其断言的过冲正是被取代的行为），新增 6 个钉新口径——三段时长相加 = 总时长 0.90 秒且周期长度按新起身时长核算（120 BPM 下起身 = 1.8 拍）；段界进度点（0.25/0.90、0.60/0.90 两侧）分属 PUSH/STAND/SETTLE；三段按序出现且之后恢复跳舞；撑起/站直交界处倾角 = 37.5°（±1°）且 sink 按比例约半；全程无过冲（倾角 ≥ −2.01°）、scale 恒 1.0、无 bounce；回摆一峰一谷都在 ±2° 内、谷比峰浅（衰减）、段末回正（< 0.1°）。
- OutroClapTest：既有触发类测试全部按 +5s 改写（长后奏触发点 185,000；恰好 5 秒不触发；5 秒多一线触发；活动窗改到 185,000 起），并新增 2 个——旧 +3s 触发点不再触发（3–5 秒后奏不触发、+3s 时刻 isActive 为假）；`delay is the hold plus the breathing` 钉住 DELAY = OUTRO_HOLD_MS + BREATH_MS = 5,000；`the three tail stages run hold, breathing, then the row` 把三段与 `DancerActivity.phase` 对钉：+0–2s 是 OUTRO_HOLD（定格舞姿）、+2–5s 是 STILL（站立呼吸）、+5s 起 OutroClap 才 active。
- DancerActivityTest 未动——定格口径保留的直接证据。

### 四、交付与待验

- APK：`MySing-1.0.53.apk`，33,309,481 B（与 v1.0.52 的 33,309,458 B 仅差 23 B——纯代码改动、无新素材），SHA-256 `28812e14b07cc452131b313599415d5b32525691594a839a35bbd1f9fbc00158`，versionCode 53，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：① 盯哪吒跳舞：摔倒后先撑起到半起、再站直、最后小晃一下站稳，不再一下弹回；② 唱一首后奏长的点唱歌：唱完先定格最后一个舞姿 2 秒 → 站着喘气 3 秒 → 五个人才出来鼓掌陪后奏播完；③ 后奏短于 5 秒的歌：全员不出来，结束流程照常；④ 随机填充的歌唱完仍是 solo 定格+喘气，没有全员鼓掌。

## v1.0.54 — 哪吒起身加「蹲下」一段：半撑 → 蹲下 → 起身 → 站稳（2026-11-16）

只改哪吒起身动作的中间一段。用户看过 v1.0.53 的三段起身后说：「哪吒半撑，蹲下，再起身比较自然」——半撑之后直接站直还是不自然，中间要先蹲下再起身。

### 一、起身三段 → 四段（DanceMotion.BabyFall）

- **相对 .53 的变化**：本版在 .53 三段（撑起 → 站直 → 站稳回摆）的基础上，于半撑与站直之间插入一段「蹲下」；起身总时长由 0.90 秒变 1.20 秒（`RISE_TOTAL_SECONDS`），四段顺序衔接：
  1. **半撑（PUSH，0.25 秒，沿用 .53）**：手撑地半起，倾角 84° → 37.5°（`RISE_HALF_DEG`），smoothstep 缓动；
  2. **蹲下（CROUCH，0.30 秒，新增）**：倾角 37.5° → 0°（身子回正）的同时身体下蹲压缩——`Pose` 新增 Y 向挤压字段 `scaleY`（默认 1.0，仅本段使用），绕底部中心锚点（渲染层 transformOrigin 0.5/0.95）压到 `CROUCH_SCALE_Y = 0.84`，脚不离地；下沉量（sink）保持半撑末端的值（按 37.5° 比例的约 0.17）不回收——视觉上是「收腿蹲住」，不是站直；
  3. **起身（STAND，0.35 秒）**：从蹲姿伸直——scaleY 0.84 → 1.0、沉降随之回 0，倾角保持 0°；
  4. **站稳回摆（SETTLE，0.30 秒，沿用 .53）**：±2° 衰减一摆、段末回正。
- 细节：各段衔接全走 smoothstep（段界速度为零、不顿挫）；全程统一 scale（scaleX）不变、无过冲倾角（≥ −2.01° 的红线继续成立，回摆段口径同 .53）；仍是播放位置驱动的纯函数、暂停冻结。`RiseStage` 枚举新增 `CROUCH`，`riseStage(progress)` / `riseStageAt(beats, bpm)` 段界随之更新。
- 消费侧接线：渲染层 `DancerFrame` 的 `scaleY = pose.scale * pose.scaleY`（其余伴舞 scaleY 恒 1.0，画面零变化）；`DancerActivity.outroHoldPose` 的融回补上 scaleY 一项（万一哪吒在起身途中被最后一句结束「冻住」，解压与其它分量同口径融回，不会跳）。
- **不变**：倒下 0.3 秒、躺 1 拍、每 12–20 拍伪随机触发节奏、不摔场合（鼓掌/静止/邀请/OUTRO_HOLD）；尾奏三段时序（定格 2 秒 + 喘气 3 秒 + 全员 +5 秒）及其它全部功能未动。

### 二、测试（429 = 428 基线 + 净增 1，0 失败）

- BabyFallTest 就地更新 4 个：四段时长相加 = 总时长 1.20 秒且周期长度按新起身时长核算（120 BPM 下起身 = 2.4 拍）；段界进度点两侧分属 PUSH/CROUCH/STAND/SETTLE；四段按序出现且之后恢复跳舞；回摆测试的段起点按 push+crouch+stand = 0.90 秒（1.8 拍）重算。原「撑起/站直交界」测试更名为「撑起/蹲下交界」，断言不变（交界两侧仍是 37.5° 半撑、sink 约半）。
- 新增 1 个 `crouchBottomsOutFoldedAndTheStandRestoresFullHeight`：蹲下/起身交界两侧倾角 ≈ 0°、scaleY ≈ 0.84（全起身过程的最深挤压，扫描全程取最小值钉住）、sink 仍保持半撑值（是蹲住、不是站直）；起身段末 scaleY 回 1.0、sink 回 0；全程 scaleY 不超过 1.0（不拉伸过头）。

### 三、交付与待验

- APK：`MySing-1.0.54.apk`，33,309,472 B（与 v1.0.53 的 33,309,481 B 仅差 −9 B——纯代码改动、无新素材），SHA-256 `7e831a15548de3ab4fadd141d180de43d9056abf8bc23d4b1ca4502bebfc58c5`，versionCode 54，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：盯哪吒跳舞等他摔倒——半撑起来后先蹲下（个子明显矮一截、脚不离地），再伸直站起，最后小晃站稳；整段比 .53 多 0.3 秒，看是否如他所说更自然。

## v1.0.55 — 哪吒摔倒→起身改完整帧序小动画：11 帧全绘制、变换退役（2026-11-16）

用户看 v1.0.54 后先指出压扁蹲「还是没有半蹲这个动作」，随后把整段定性为「动作不补全、一闪一闪不自然」——几张关键帧 + 变换硬换读作闪图。本版按他的最终口径重做：整条链是一支**完整帧序列小动画**，11 帧全由绘制帧承载，每帧一步 0.13 秒、帧间只留步长前 30%（约 39 毫秒）的短 crossfade；摔倒的旋转变换、起身的 PUSH/STAND 变换段、scaleY 压扁蹲全部退役，位姿全程中性（唯一保留的变换是落稳时站立帧上的 ±2° 衰减回摆——点缀，不是姿势承载）。素材经历三轮追加才定稿：先有半撑/蹲两张真帧，再补真躺帧（用户：「倒地图不像」），再补翻身帧 + 倾倒帧，最后在撑起前插入备选帧补上全链最大的一跳；发布一直等到 11 帧全部到位才收尾。

### 一、11 帧链与时序（DanceMotion.BabyFall 帧序播放器）

- **最终链**（链槽位 0–10）：站立（摔倒开始瞬间冻住的那张舞姿帧）→ 倾倒 `nezha_lean` → 翻过来 `nezha_flip` → 躺 `nezha_lying`（停 1 拍）→ 翻身撑起前 `nezha_prepush` → 备撑 `nezha_prepush_alt`（俯卧双肘撑起，补「侧躺翘腿 → 正面蹲」这一跳）→ 半撑 `nezha_crouch_ground` → 撑起中 `nezha_pushmid` → 蹲 `nezha_crouch_knees` → 起身中 `nezha_risemid` → 站立 + 站稳回摆。
- **每帧时长与总时长**：每步 `STEP_SECONDS = 0.13` 秒（用户定的 110–150 毫秒量级正中），每步的入场淡化占步长前 `STEP_FADE_FRACTION = 0.30`（约 39 毫秒，沿用 PoseCycle.Blend 的形状——帧够密时读作动画而不是闪图）；摔倒 3 步 = **0.39 秒**；躺 = **1 拍**（随歌速，躺帧的入场淡化同样按 39 毫秒以秒计时，挂在 DOWN 相位开头）；起身 6 步 = 0.78 秒 + 站立步（回摆窗）0.30 秒 = **1.08 秒**。整支小动画（不含躺的 1 拍）共 1.47 秒。
- **播放器实现**：纯函数 `stepBlend(frames, beforeFirst, elapsed, span)` 按已播放秒数选步并给出 Blend 对（上一步帧 → 本步帧 + 淡化进度），`fallChainBlend` / `riseChainBlend` / `chainBlend`（DOWN 分支）三处共用同一口径；仍是播放位置驱动、暂停冻结，与 PoseCycle/InviteCycle 同一模式。`chainBlend` 签名加 `bpm`（只为 DOWN 的秒计时淡化）。链槽位常量 CHAIN_FROM/LEAN/FLIP/LYING/PREPUSH/PREPUSH_ALT/HALF_PUSH/PUSHMID/CROUCH/RISEMID/STAND 共 11 个，`Dancer.fallChainFrames` 挂 9 张绘制帧（槽位 1–9）。
- **退役清单**：`Pose.scaleY` 字段及渲染层、尾奏定格融回里的全部 scaleY 逻辑；起身变换段 `RiseStage`/`riseStage`/`riseStageAt` 与 RISE_PUSH/CROUCH/STAND/SETTLE 时长常量（由 STEP 口径取代，SETTLE 只剩回摆窗 SETTLE_SECONDS）；摔倒旋转（FALLING 位姿改中性）及其 sink 曲线、DOWN 的旋转躺姿；本版草稿期一度试过的「倾倒旋转 + 形态渐变 + 脚底锚点 0.98」方案随帧序定稿一并撤销——渲染锚点回到 0.95 的全场口径，脚着地由倾倒帧的画本身保证（画里脚钉地）。
- **尾奏定格防护（等价处理）**：融回不再需要融 scaleY，改为融**帧**——若最后一句结束正好冻住起身/摔倒途中，定格显示冻住那一刻的链帧（在同一 fallStart 下求值），STILL 喘气窗内再把这张冻链帧融回站立帧（链内的 CHAIN_STAND 槽位），与 .54 融 scaleY 同思路，不跳帧。
- **不变**：触发节奏（每 12–20 拍伪随机）、不摔场合（鼓掌/静止/邀请/OUTRO_HOLD）、只有哪吒摔、其他伴舞零影响；尾奏三段时序、伴舞跟歌绑定、队列面板、仪式、伴奏配对、语音搜索、五人排与邀请帧链全部未动。

### 二、素材实测（9 张绘制帧，全 468×600 RGBA，转 webp q92 进包、alpha 包围盒逐帧保真）

| 帧 | 图形范围（列×行 px） | 像高 | 备注 |
|---|---|---|---|
| lean 倾倒 | 208×228（行 362–590） | — | 脚钉地在画里 |
| flip 翻 | 243×184（行 407–591） | — | 蜷身侧翻中间态 |
| lying 躺 | 256×144（行 446–590） | — | 身体下缘贴基线，DOWN 位姿可完全中性 |
| prepush 撑前 | 230×162（行 428–590） | — | 侧躺翘腿 |
| prepush_alt 备撑 | 230×162（行 428–590） | — | 与撑前同几何，俯卧双肘撑起 |
| crouch_ground 半撑 | 125×190（行 399–589） | 站立 0.74 | 手撑地、臀沉低 |
| pushmid 撑中 | 126×210（行 380–590） | — | 半撑与蹲之间 |
| crouch_knees 蹲 | 93×192（行 397–589） | 站立 0.75 | 手按膝深蹲 |
| risemid 起中 | 101×224（行 366–590） | — | 蹲与站立之间 |

- 9 帧 alpha 下缘落在 589–591 行，与既有舞姿帧的基线带（584–590）一致，无需任何位移补偿。APK 内 webp 总数 645（.54）→ 654，正好 +9；PNG 数 34 不变——原始 PNG 一张未进包。

### 三、测试（430 = 429 基线 + 净增 1，0 失败）

- 删除 5 个钉已退役变换的旧测试：`riseStagesAddUpToTheTotalRise`、`riseStageBoundariesFollowTheStageDurations`、`riseStagesRunInOrderAndDancingResumes`、撑/蹲交界倾角测试、`crouchBottomsOutFoldedAndTheStandRestoresFullHeight`（scaleY 断言随字段退役）；`downPoseIsFlatOnTheFloor` 更名改写为 `downPoseIsNeutralForTheDrawnLyingFrame`（DOWN 位姿全中性）。
- 新增 6 个帧序测试：`sequenceTimingAddsUp`（步长在 110–150 毫秒带内；摔 0.39 秒、起身 1.08 秒、周期长度按新时长核算）；`fallSequenceStepsThroughLeanAndFlip`（主导帧顺序 站立→倾倒→翻 + 两处半淡化点位）；`lyingFrameFadesInOverTheFlipThenLiesAlone`（DOWN 开头 39 毫秒内躺帧淡入、拍中段独立成帧、DANCING 无链）；`riseSequenceStepsThroughAllSixFramesInOrder`（躺→撑前→备撑→半撑→撑中→蹲→起中→站立全序扫描）；`sequencePosesAreNeutralExceptTheSettleSway`（摔/躺/起身六步全程位姿严格中性）；`chainBlendAtWalksTheWholeSequenceByPosition`（位置域全程走查：390 毫秒摔、500 毫秒躺、1080 毫秒起身的关键淡化点与链起点锚定、结束后回跳舞）。
- 就地更新：`settleSwayIsOneSmallDampedSwing`（回摆起点按六步 0.78 秒 = 1.56 拍重算）、`riseHasNoSnapAndNoScalePop`（旋转红线收紧为 ±回摆角——起身不再有任何大倾角）、`babyFallPhasesAreExemptFromTheTempoTaper`（150 BPM 下摔/起身仍按 0.39/1.08 秒折算拍数，豁免口径由「峰值倾角」改为「秒计时长」）。

### 四、交付与待验

- APK：`MySing-1.0.55.apk`，33,440,424 B（比 v1.0.54 的 33,309,472 B 大 130,952 B——9 张新绘制帧 webp），SHA-256 `97dea7054ec9f9e2d01b956032e84cb795e75f20122dc969dc6c061ee55447b6`，versionCode 55，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：盯哪吒跳舞等他摔一次——整段应是一支连贯小动画：站着→倾倒（脚不离地）→翻身→躺平停一拍→侧身撑前→俯卧肘撑→手撑地半撑→撑起中→蹲→起身中→站直小晃站稳；不再有旋转硬倒、不再有压扁蹲、不再一闪一闪跳帧；暂停时动画应冻在当前帧。

## v1.0.56 — 手机上排队中的歌开唱前可换伴舞 + 删除升降调（2026-11-16）

两件都是用户当晚的指令。其一：v1.0.52「伴舞跟歌绑定」放宽——点自己排队中的歌可以弹出选伴舞、开唱之前都可以换，队列里每首歌后面标「（伴舞：××）」。其二：升/降调他实测「似乎没用」，明确说删，整条功能连根删除。

### 一、排队中改伴舞（开唱前可换，开唱即冻结）

- **模型**：`QueueEntry.dancerKey` 由 val 改 var，唯一写路径是 `PlayQueue.changeWaitingDancer`——只搜等待列表。条目一旦成为 current（开唱，或被 `advance()` 推进 current 的仪式锁定瞬间——仪式锁定的下一首在队列里已经是 current、不在等待列表），就不可能被改到；请求若正中 current 本人，回报 `LOCKED`。结果四态：`CHANGED` / `NOT_YOURS`（歌在队列里、不是你的名）/ `LOCKED` / `NOT_FOUND`。
- **寻址与竞态**：身份是（songId，点歌人）二元组；手机传来的 index 只是同一人重复点同一首歌时的消歧提示，不是身份——队列在打开弹窗期间被删歌/切歌移位，仍按身份找到条目（有单测钉住移位场景）；被删、被「现在唱」切走等一律以服务端校验结果为准。
- **服务端**：新接口 `POST /api/queue-dancer` {name,index,id,who,lang}：成功 200 +「伴舞换好了」；别人的歌 403「只能换自己点的歌的伴舞」；已开唱/仪式锁定 409「已经开唱，不能换了」；已不在队列 404「这首歌已经不在队列里了」；名字空/伴舞键非法 400（沿用 DANCER_INVALID）。新文案 4 条进 ServerStrings 双语表（parity 测试钉住）。`/api/queue` 的 current 与 waiting 条目都带 `dancer`（null 快照按舞台同口径解析为默认 Amy），waiting 另带 `id` 供寻址。
- **手机页**：队列每行（含正在唱行）歌名后追加「（伴舞：××）」/「(Dancer: ××)」，名字走 CUSTOM_DANCER_NAMES 优先、页面语言字典兜底，与选伴舞卡片同名源。我点的等待行可点（光标提示），弹出换伴舞弹窗：六张卡（`data-pick`，与点歌选择器的 `data-who` 分开，互不触发）、预选该条目当前伴舞、取消键；选定即 POST，服务端回执（成功或拒绝原因）短暂显示在消息行并刷新队列。别人的行不弹窗。删歌按钮补了 stopPropagation，不再误触行点击。选伴舞区提示文案双语同步改版：「点歌时选的伴舞就配这首歌；开唱之前，点你排队里的歌可以换一位。」旧「定了就不变」措辞退役。
- **读取点天然跟随**：仪式 keeper 在仪式开始时读 `entry.dancerKey`、诊断行同理——等待期改完的值就是开唱时的值，无额外接线。电视点歌的选伴舞（点歌时一步）不变；电视面板不加改伴舞。
- **状态层**：`KaraokeState.changeWaitingDancer` 转发队列校验，仅 CHANGED 时 bump 版本 + 回调，TV 侧随之重读。

### 二、删除升降调（按用户指令删除的功能）

- 删除清单：控制条三键「降调 −」「调 %d」「升调 ＋」（MainActivity，连 `semitoneLabel` 状态与 startSong 里的每歌复位）；`PlayerController.shiftPitch` 与 `semitones` 状态，及全部 PlaybackParameters 应用点（load 的复位、错误重试的重新应用、换源时的重新应用——变调没了之后播放参数恒为默认，新建播放器天然默认，换源/重试不再触碰）；`AudioMath.semitoneFactor`；`TvStrings` 的 PITCH_DOWN/PITCH_LABEL/PITCH_UP 三键（中英两表同删，parity 测试证明）；FillerPicker 注释里对 pitch 的引用。控制条其余按钮顺序不变、三键位置不留空位，焦点链随之收拢。
- 测试删改：AudioMathTest 的 `semitone factors` 删除；StringTablesTest 里 PITCH_LABEL 的双语 spot check 删除（两处都在文件里留了一行退役注记）。

### 三、测试（438 = 430 基线 + 净增 8，0 失败）

- PlayQueueTest +6：等待中改成功且推进到 current 后读到新值；开唱后（advance 后）改被拒 LOCKED 且值不变；改别人的歌 NOT_YOURS；歌已删 NOT_FOUND；队列移位后按身份仍改中；同歌同人重复点时按 index 消歧只改被点中的那条。
- KaraokeStateTest +1：状态层改成功 + 版本 bump，advance 后同请求变 LOCKED、开唱值保持改后的值。
- KaraokeHttpServerSocketTest +1：真 socket + 真中文名全链路——点歌带 who 快照 → /api/queue 带 dancer/id → 本人改成功（回执「伴舞换好了」）→ 换名字改被拒 403（英文原因按请求语言）→ 非法 who 400 → advance 后改被拒 409「已经开唱，不能换了」→ 不存在的歌 404。
- PhonePageTest +1 新增、1 改写：队列行伴舞标记/弹窗/data-pick/接口接线与删歌 stopPropagation 钉住；提示文案测试改名改断言为新版措辞（旧「定了就不变」必须绝迹）。

### 四、交付与待验

- APK：`MySing-1.0.56.apk`，33,456,793 B（比 v1.0.55 的 33,440,424 B 大 16,369 B——纯代码与页面改动、无新素材），SHA-256 `ca3a8227bbcd27e69d12d790c5ab9ef3f8668274c0fc08a7131fb25e2806a944`，versionCode 56，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：手机连点两首 → 点自己排队中的那首 → 弹窗换一位伴舞 → 行尾「（伴舞：××）」随之变、开唱时出的就是新伴舞；歌开唱后再点改 → 提示「已经开唱，不能换了」；点别人的歌不弹窗；电视控制条上降调/调/升调三键已消失、其余按钮照常。

## v1.0.57 — 舞台装扮：光束 + 地板反光 + 星光（2026-11-16）

用户看效果图（`stage-mock/stage_mock_v1.png`）批准的全套：顶部光束、地板与倒影、星光，星光按他随后补的一句「慢慢地闪亮」定调。纯舞台外观，不动任何播放/队列/仪式逻辑。

### 一、顶部光束（播放舞台最底层）

- 根层新增 `StageBeamBackdrop`，仅 `Screen.PLAYER` 时在泡泡层之下合成——字面意义的舞台最底层，泡泡/歌词/伴舞/面板全在它之上。静态 Canvas，无状态无时钟。
- 几何在纯模型 `StageBeams`（按效果图量出）：左右两角各一道，顶部窄口（0.07–0.19 宽）向下扇开（0.21–0.44 宽）落到 0.86 高；右束是左束的镜像。画法：多边形横向渐变（边缘透空、芯部暖白峰值 alpha 仅 0.16）+ 同路径裁剪的背景色纵向熔接（到底部熔掉 55%）——四边皆软，不用模糊（Shield API 30 无 RenderEffect，与品牌 logo 光晕同理）。

### 二、地板与倒影（每位伴舞脚下）

- **地板带**：舞台底部一条横带（深蓝提亮一档 + 顶部 2dp 高光线），深度 = 当前站在台上者的倒影深度。独唱时用独唱地板、五人排出场（庆祝/后奏鼓掌/整个仪式）用排地板——仪式全程一层地板，keeper 的倒影按排深度裁切，交接中途不换地板。带子是舞台第一个子节点，聚光池/倒影/人物都画在它之上；歌词带、面板、控制条一律未动。
- **倒影本体**：`DancerImage` 的图层栈只定义一次、画两次——本体照旧（v1.0.42 定宽画框原样保留，聚光池仍骑在画框上），第二画是同一栈在脚下节点的翻转：`StageFloor.reflectionScaleY/OriginFraction` 钉死的变换（脚精确落在基线、头沉到深度处，纵向压到 35%），再罩一层离屏 DstIn 渐隐（基线处 alpha 0.55 向下化为 0）。同一 painter 同一 pose 同一 blend——跳舞/邀请/鼓掌/哪吒帧序的当前帧天然被镜像，不新增任何解码；瓦力同样有倒影；仪式淡出时倒影随本体 alpha 一起淡。
- **尺寸代价（明示）**：倒影需要竖向空间，独唱的设计比例（0.80/0.72，邀请步进 0.95/0.88）从此量「地板之上的空间」——`StageFloor.restingHeightDp` 解 h = f×(H − 0.35h)：静止高度由舞台的 0.80 变 0.625（步进 0.742），但步进的增长比例（×1.1875）与所有相对关系不变，地板深度按静止高度定死、步进时只向上长、地板线不动。仪式 keeper 同公式，与独唱交接仍是同一人同一线。五人排几何（pitch 0.52 / span 2.86 / 高度公式）一字未动，只是容器向下长出一条地板深度、整排抬高到地板线上。

### 三、星光（与泡泡同层，全屏共用）

- 新 `Stars` 纯模型 + `StarBackground`，根层紧贴泡泡层之后合成，四屏共用同一片天。64 颗（紧凑 44），暖白小点（半径 0.7–1.7dp，带一圈淡晕）。
- 慢闪是钉死的契约：每颗独立相位、周期 3.5–9 秒的正弦明暗，`MIN_PERIOD_SEC = 3.5` 是防频闪下限（测试钉住常量本身 ≥ 3 秒、光滑度 100ms 内亮度变化 ≤ 峰值 10%、最暗仍留 30% 峰值不全灭）。与泡泡同一面墙钟驱动——暂停不冻天（泡泡的既有行为），不进播放状态机。

### 四、测试（459 = 438 基线 + 净增 21，0 失败）

- StageDressingTest +12：倒影 35% 与渐隐止点；静止高度恒等式（h = f×(H−depth)，400 区实测 250+87.5）与紧凑档同律；地板线在步进全程不动（heightAtFraction 与 resting 自洽）；步进后人物+地板仍装得下且增长比例不变；翻转变换的端点映射（脚→基线、头→深度，数值验算）；光束扇形/镜像/触顶达地与峰值亮度上限（≤0.20，保歌词可读）；层级顺序源钉（根层光束<泡泡<星光且光束仅 PLAYER、地板带在仪式分支之前、仪式/庆祝用排地板、独唱与 keeper 的倒影深度覆盖接线、五人排容器长出地板）。
- StarsTest +8：确定性与数量克制；全字段范围；周期下限硬钉（≥3s）；永不全灭、永不超过峰值；100ms 光滑度（防闪）；整周期呼吸幅度；全场散布与相位独立。
- DancerImageStructureTest 改写 1、新增 1（净 +1）：v1.0.42 的「一个定宽画框、双层同框」不变量保留，旧「恰一个 Box」钉随新形状退役——新钉：图层栈只定义一次（3 处 DancerFrame）、恰画两次（本体+倒影）、三盒（外壳/画框/倒影节点）、翻转与渐隐的接线与绘制顺序。

### 五、交付与待验

- APK：`MySing-1.0.57.apk`，33,456,780 B（比 v1.0.56 的 33,456,793 B 小 13 B——纯代码改动、无新素材），SHA-256 `9b34c6bfb07a52cbc5f77d06999135eb2cecd5437b73a6022a9984b204cfb6d0`，versionCode 57，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：舞台顶部两道光束是否够柔和、歌词是否照样清楚；独唱伴舞脚下倒影是否跟得上跳舞/邀请/哪吒倒地帧序、深浅是否合眼；五人排每人脚下都有倒影且整排站在地板线上；仪式 keeper 独邀时地板不跳；星光闪得够不够慢；独唱伴舞比以前小一号（0.80→0.625 的舞台占比，为倒影让出的空间）是否可接受——若嫌小，杠杆是减小倒影深度比例或整体比例再议。

## v1.0.58 — 平板播放器加固：降级粘住 + 第三档 BARE + 诊断保留 cause（2026-11-16）

病因来自平板 v1.0.55 的诊断行：custom 档起歌抛 `ERROR_CODE_FAILED_RUNTIME_CHECK` 后自愈到 plain-retry，但 `load()` 每首新歌都先回 custom 试错——这类设备上每首歌开头必先错一次。嫌疑排序（诊断已定）：①custom 的 AudioSink float 输出/AudioTrack 层；②两档共用的会话级 LoudnessEnhancer；③处理器本体（大体已自赦）。且 handleError 只存错误码名+消息首行，cause 链被丢弃——顶层消息只有一句没内容的 "Unexpected runtime error"，真正的根因无从看起。本版按诊断施工，不动 Plan B 处理器逻辑、不动 UI 读取方式、不动 .57 舞台装扮。

### 一、降级粘住（本次运行内）

- `FallbackStateMachine` 新增会话级 `startPath`（粘性地板）：`onError()` 每向下走一档，地板同步下移；`onNewLoad()` 改为回到地板而不是回 CUSTOM，并返回本首的起步档。健康设备整场留在 custom；平板第一首在 custom 错一次降到 plain 后，后续每首直接从 plain 起步，开头不再先错一次。
- FAILED 不是一种构建：BARE 也错后地板仍停在 BARE，下一首从最后一个真实构建起步，不再爬回已证明不行的两档重错一遍。
- `PlayerController` 记住活实例的构建档（`builtPath`），`load()` 只在起步档与活构建不同才重建；诊断行照旧读 `sinkLabel`，现在能看出当前档位（custom / plain-retry / bare / bare-failed）。

### 二、第三档「真全裸 BARE」

- 梯子变为 CUSTOM → PLAIN → BARE → FAILED。PLAIN 的构成一字未动（仍是 v1.0.40 的 stock `DefaultRenderersFactory` 裸构建——多样性教训钉在结构测试里）。
- BARE 的构成（结构测试钉死）：`BareRenderersFactory`——stock 渲染器工厂，唯一偏离是 sink 的 float 输出强制关（`.setEnableFloatOutput(false)`），不挂任何音频处理器；`applyGain` 在 BARE 档整体跳过 LoudnessEnhancer（load、错误重试、异步补测三个挂载点都过这一个函数，一处检查全档生效），增益只用 `player.volume` 做衰减半边（音量推子推不出增益，BARE 上增益段直接不施加）。
- PLAIN 再错时按第一错同样的姿势处理：重建为 BARE、seek 回出错位置续播；只有 BARE 也错才进 FAILED、错误留在屏上。`ErrorDisplayPolicy` 同步扩展：BARE 与 PLAIN 同为恢复档，确认在播且位置前进后横幅自动收起并锁定。

### 三、诊断保留 cause 链

- 新增纯工具 `PlaybackErrorText`：错误码名 + 顶层消息首行 + 逐级 cause（类名 + 消息首行，以 ` <- caused by ` 拼接），总长硬上限 480 字符（超出截断加省略号），cause 深度上限 8 且防自引用环。`handleError` 改走它——下次平板再出错，诊断行和错误横幅里能直接读到根因，不再只有一句 "Unexpected runtime error"。

### 四、测试（473 = 459 基线 + 净增 14，0 失败）

- FallbackStateMachineTest 改写并扩到 6：三段迁移全程（CUSTOM→PLAIN→BARE→FAILED 与各档 sink 标签含 bare / bare-failed）；降级粘住（错一次后 onNewLoad 停在 plain、再错停在 bare）；FAILED 后下一首从 BARE 起步且再错即 FAILED；健康运行永不离开 custom。
- PlaybackErrorTextTest +6：无 cause 时与旧格式逐字一致；多级 cause 顺序拼接；每条消息只取首行；消息缺失时退化为类名；总长硬上限；cause 成环不死循环。
- PlayerControllerStructureTest 改写并扩到 6：三档构成各就各位（custom 带处理器工厂 / plain 逐字保持 v1.0.40 裸构建 / bare 走 BareRenderersFactory）且恰三个 `ExoPlayer.Builder(` 调用点；BARE 工厂段内钉死 float 关、无 `setAudioProcessors`、不见 vocalProcessor；applyGain 的 BARE 分支排在任何 enhancer 构造之前；粘性接线（load 读 onNewLoad 返回值、按 builtPath 决定重建、错误处理 rebuildPlayer(fallback.path)、旧的 customSink 回爬字符串绝迹）；handleError 必须经 PlaybackErrorText 渲染。
- ErrorDisplayPolicyTest +1：BARE 恢复与 plain 同律（缓冲时显示、在播未推进仍显示、推进后收起并锁定、暂停不复活）。

### 五、交付与待验

- APK：`MySing-1.0.58.apk`，33,456,795 B（比 v1.0.57 的 33,456,780 B 大 15 B——纯代码改动、无新素材），SHA-256 `6adfca229439d6bd0800116f6965dd6ef04dd8970b007f4f58f6505abb9edf7f`，versionCode 58，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验（平板）：连点几首歌——第一首若在 custom 出错降级，此后每首开头不再先错一次（后台诊断行 sink 档位稳定停在 plain-retry 或 bare、不再每首跳回 custom）；歌能完整唱完；若再出错，诊断行错误文本带 cause 链，拍下来即知根因。MediaPlayer 第四档按计划留作后手（BARE 也死时再议），本版未实现。

## v1.0.59 — 舞台回位：地板去掉、独唱放大、五人排回底边、星光加大加多+随拍呼吸+左多右少；手机点歌页改版（2026-11-17）

用户在 v1.0.57 装扮上逐条点名回位（23:55–00:00）：地板那条白线不要、淡带也不要；独唱伴舞向上移放大；一齐鼓掌/一齐邀请的五人排再向下移、和以前一样；星光再大些、多些。随后追加两条（呼吸、分布）。手机点歌页按 23:37–23:38 亲口规格（已复述确认）改版。未动：.58 播放器三档梯子与诊断 cause 链、改伴舞规则与接口、伴奏配对、语音搜索、仪式/后奏时序、哪吒帧序、邀请帧链、光束层。

### 一、地板整块去掉

- `StageFloorBand` 组合函数及其常量（高光线色、淡带上下色）整体删除，MainActivity 舞台层不再画任何地板形状；倒影保留，仍以各人物脚底基线为锚、向下渐隐（DancerImage 内的镜像栈不变）。

### 二、独唱伴舞上移放大

- 高度律回到 .57 之前：`StageFloor.figureHeightDp(zone, fraction) = fraction × zone`——静止 0.80（紧凑 0.72）、邀请步进 0.95（紧凑 0.88）量的都是整个舞台区（.57 的「解税」公式 restingHeightDp/heightAtFractionDp 退役）。步进增长比 0.95/0.80、0.88/0.72 原样，由 figureHeightDp 直接钉死。
- 倒影让位：新纯函数 `soloReflectionDepthDp(zone, figure) = min(0.35 × figure, zone − figure)`，随人物当前高度走——静止时整个人 + 被压浅的倒影恰好填满舞台区；步进长高时倒影平滑压浅，人物一分不压；退化情形（人物 ≥ 区高）倒影为 0、永不为负。仪式 keeper 用同一对公式（同高、同倒影深），交接不跳。

### 三、五人排下移回原位

- CelebrationRow 恢复 .57 之前的单层 Box：容器高 = 人物高，人物 BottomStart 贴舞台底边，光池照旧溢出下沿；.57 为地板带长的那一段深度删除。三处共用点（庆祝/后奏行、仪式三段行分支）给 DancerImage 传新参数 `reflectionOverflow = true`：包装层只量人物高，倒影节点画出下沿之外、不裁剪（与光池同机制）——排回到底边，倒影跟着排走。

### 四、星光：加大加多 + 随拍呼吸 + 左多右少

- 数量 64→108（紧凑 44→72），半径 0.7–1.7dp → 0.9–2.6dp。逐颗慢闪一字未动：周期 3.5–9s、`MIN_PERIOD_SEC = 3.5` 钉子不松、最暗 30% 底光、正弦律动。
- 随拍呼吸（追加条 a）：新纯函数 `Stars.breathMultiplier(positionMs, bpm)` = 1 + 0.18 × (raised-cosine)²，相位 0 恰在拍点（峰值）、半拍回到 1，逐拍重复、跨拍连续。StarBackground 把每颗星的 halo 与星点 alpha 同乘这个系数——全场统一一层起伏，不是逐颗闪。接线在根层：仅当播放屏且有在播歌曲时把 positionMs + currentBpm 递入，其余屏/空闲为 null → 系数恒 1。呼吸跟播放时钟走：暂停时 positionMs 冻结、呼吸随之冻结，逐颗慢闪（墙钟）照旧。
- 分布左多右少（追加条 b）：`generate()` 按三区发牌——左区 [0, 0.36) 占 55%、歌词区 [0.36, 0.80) 占 15%、右区 [0.80, 1) 占 30%；左界即 `LyricsBand.DANCER_FRACTION`（同一套歌词带几何）。按单位宽度算，歌词区密度不足左区的四分之一。

### 五、手机点歌页改版

- 版面顺序：已点歌单 → 选伴舞 → 搜索栏 → 筛选按钮 → 歌曲列表（选伴舞块整块上移，内容与文案不变）。
- 组合筛选即出歌：页面只取一次全量歌单（loadCatalog），列表改由本地纯谓词 `filterSongs`（FILTER-BEGIN/END 标记段）渲染——语言 × 性别 × 模式（全部/收藏/最近）× 搜索词同时生效，点亮组合（如中文+男歌手）下方直接列出全部符合歌曲；旧的每次点按回服务端取数与 300 首上限（`slice(0,300)`）删除（中文男一类就有约 380 首，旧上限会截断）。收藏 = 与当前语言/性别求交；最近唱过保持唱过的顺序再求交。
- 高亮说真话：新增 `paintChips()` 按当前 lang/gender/mode 统一重绘全部按钮（含收藏/最近）；收藏/最近改为开关（再点一次回全部）；在搜索框打字不再偷偷把 mode 重置为 all。
- 搜索联想保持不变：SUGGEST 段与 suggestFor 一字未动，tools/check_suggest.js 仍全过；新增 tools/check_filter.js 把 FILTER 段从出厂源码逐字抽出，用真实中文夹具（张信哲/周杰伦/凤凰传奇/王菲/Adele + 400 首中文男无截断）跑通 13 项。

### 六、测试（480 = 473 基线 + 净增 7，0 失败）

- StageDressingTest（11）：退役 .57 的解税/地板带三钉；新钉 figureHeightDp 全量程（0.80×400=320）、倒影让位三点（静止压浅恰填满/紧凑全额/步进只剩 20）+ 全包络 figure+倒影 ≤ 区高、步进增长比、地板带绝迹（源码级）、solo 与 keeper 共用让位公式恰两处调用、行四处 reflectionOverflow、行容器回到纯人物高。
- StarsTest（10）：数量/半径新下限；分布钉（左 ≥ 半数、歌词区 ≤ 五分之一、密度比、zoneCounts 精确发牌 55/15/30、左界 = DANCER_FRACTION）；呼吸三钉（幅度上限 0.18 且全 BPM/全程不越界、峰值恰在拍点且半拍回落 + 跨拍连续、纯函数暂停冻结 + 无歌恒 1）。MIN_PERIOD_SEC 钉保留。
- PhonePageTest（20）：新钉版面顺序（歌单 < 伴舞 < 搜索 < 筛选 < 列表）、FILTER 标记与谓词签名 + 本地渲染 + 无 300 上限 + 无旧取数 URL、高亮真话（paintChips / 收藏最近开关 / 打字不重置 mode）。双语文案 parity 钉（StringTablesTest 与既有 parity 测试）全过，文案零改动。

### 七、交付与待验

- APK：`MySing-1.0.59.apk`，33,456,792 B（比 v1.0.58 的 33,456,795 B 小 3 B——纯代码改动、无新素材），SHA-256 `724c52c0e175c17924f665bea37e12fe5a2eaa60b576b054bc6258a1ec8414fc`，versionCode 59，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：①舞台底部无白线无淡带、倒影还在；②独唱伴舞明显变大、上移，邀请步进长高时无跳变；③鼓掌/邀请五人排贴回舞台底边、倒影跟着；④星星更大更多、左侧密歌词后稀，唱歌时全场星光随拍轻轻一亮一落、暂停时呼吸停住；⑤手机页新顺序，点中文+男歌手直接出全部中文男歌曲，收藏/最近与语言性别组合生效，输首字联想照旧。

## v1.0.60 — 独唱下移 5%、星星收进上方三分之一、光束改追光汇聚独唱光圈（2026-11-17）

用户在 v1.0.59 后逐条点名（05:20–05:28）：伴舞下移一些；星星只出现在上方三分一（经选项确认是「只在上方三分之一那片」，不是避开上方）；倒影获赞「非常漂亮」（原样保留）；随后追加光束改造——两道光束改为聚光灯式打向独唱伴舞脚下的聚光池、颜色跟光圈统一。未动：.58 播放器三档梯子与诊断 cause 链、.59 点歌页版面与组合筛选、改伴舞规则与接口、伴奏配对、语音搜索、仪式/后奏时序、哪吒帧序、邀请帧链、聚光池本体画法、五人排位置。

### 一、独唱伴舞下移一些

- 新常量/纯函数（StageFloor）：`SOLO_DROP_FRACTION = 0.05`（舞台区高的 5%）、`soloDropDp(zone) = zone × 0.05`。独唱 DancerImage 的 modifier 在原步进左移 guard 之外恒加 y 向下偏移 `soloDropDp(zoneHeight)`——人物、聚光池、倒影作为一个整体平移：人物大小（静止 0.80/紧凑 0.72、步进 0.95/0.88）、步进增长比、倒影深度律（soloReflectionDepthDp 随当前高度让位）一字未动；倒影的渐隐尾巴因此探出区底边 5% 区高，不裁剪（与 .59 五人排倒影溢出同机制）。
- 仪式 keeper 是同一独唱落位：其 DancerImage 加同样的偏移（keeper 区与独唱区同高、同底边），交接不跳。五人排位置未动（.59 刚按用户要求回原位）。

### 二、星星只出现在上方三分之一

- 新常量 `Stars.TOP_BAND_FRACTION = 1/3`；`generate()` 里 `yFrac = nextFloat() × TOP_BAND_FRACTION`——同一颗随机数只做缩放，同种子下横向分布与 .59 逐颗一致（x、半径、峰值 alpha、周期、相位全不变），纵向整体压进上方 1/3 带，带外零颗；带变窄、密度自然变高，星数（108/紧凑 72）与半径（0.9–2.6dp）不减。
- 横向三区发牌（左 55% / 歌词区 15% / 右 30%）不变、在带内继续成立；逐颗慢闪（MIN_PERIOD_SEC = 3.5 钉保留）、随拍呼吸 breathMultiplier、暂停冻结（呼吸跟播放时钟）全部保留。

### 三、光束改追光：两束汇聚独唱光圈

- 落点单一事实源：`SpotlightGeom.poolCentreInFigureBoxDp(figureH)` 把 spotlightPool 实际绘制的池心提为纯函数（cx = 图宽/2；cy = 图高 × FEET_BASELINE_FRACTION + ry × CENTRE_DROP_PER_RY，其中 0.98 的字面量提为常量 FEET_BASELINE_FRACTION、绘制处改引同一常量）；`StageFloor.poolCentreInZoneDp(zoneW, zoneH, figureH, depth, drop, overflow)` 再按落位律算区内池心——包装层底锚于区底、按下移量平移、减倒影深、步进 guard 左移多少池心跟多少。
- 两处写入、状态不清空：独唱布局与仪式 keeper 布局各以 onGloballyPositioned 取本区在根坐标的原点，用 SideEffect 把 `PoolTarget`（池心 px + 池半径 px）写进 Activity 状态 `soloPoolTarget`；独唱写当前帧实数（步进长高时池心、半径随动），keeper 写静止落位数。五人排/仪式群相时独唱不在台，光束继续打向上次独唱落位的光圈（keeper 在台时与之同位、天然吻合），不为排另设落点；仅在 App 冷启动、首个独唱落位布局完成前无目标、光束不画。
- 几何退役扇形：StageBeams 的 polygon 与 TOP_*/BOTTOM_*/MELT_AT_BOTTOM 常量、背景色熔接层整体删除。新 `cone(stageW, targetCentre, targetHalfWidth, right, widthRatio)`：灯口中心在顶部 SOURCE_CENTRE_FRAC = 0.10（右灯 0.90）、灯口半宽 0.028 × 屏宽；落点段以池心为中心、半宽 = 池半径 × TARGET_RADIUS_RATIO（0.85，落在光池沿口之内）；两束喂同一个点，落点段逐点重合——对齐是构造性的。
- 画法：沿锥轴线性渐变，灯端 SOURCE_ALPHA = 0.05 → 落点端 PEAK_ALPHA = 0.16（峰值上限未动，歌词可读性钉保留）；每束画两遍——外层宽锥 alpha × 0.45 + 内芯锥（CORE_WIDTH_RATIO = 0.55）全 alpha——无 blur 软边（API 30 旧办法）。汇聚处略亮来自两锥在池处重叠加光池本体，不靠调高单束 alpha。
- 同色一盏灯：`SpotlightGeom.POOL_COLOR_ARGB = 0xFFFFF6D8` 提为唯一色号常量，光池的 POOL_CENTRE / POOL_MID / POOL_EDGE 与 StageBeams.COLOR_ARGB 都引它；光束旧色 0xFFFFF3D0 退役。

### 四、测试（485 = 480 基线 + 净增 5，0 失败）

- StageDressingTest（15 = 11 + 净增 4）：新钉——下移量 0.05（且在 0.04–0.06 内）与 soloDropDp 恰 4 处调用（独唱/keeper 两落位 × 视觉偏移 + 瞄准计算）；池心函数对手算值（图内 figure 200 → (78, 214.3456)；区内静止落位 → (180, 362.953)）及 guard 左移、去 drop 时池心的跟随；两锥落点段与目标池心逐点重合、灯口分居顶部两侧、锥体自灯口向落点张开、芯锥同心更窄；同色钉（POOL_COLOR_ARGB = 0xFFFFF6D8 且光束色 === 它）；静音钉改版（峰值 ≤ 0.20、灯端 alpha < 落点端、落点盘在池沿内）。退役三钉：扇形展开、右束镜像（落点偏左后两锥不再镜像——是两盏灯打同一个点）、背景熔接。既有钉计数更新：soloReflectionDepthDp 调用点 2 → 3（keeper 的瞄准发布器读同一静止深度）。
- StarsTest（11 = 10 + 1）：新钉 fieldLivesOnlyInTheTopThird（TOP_BAND_FRACTION = 1/3、全场星 y < 1/3、带被用满 max y > 0.30、横向发牌 55/15/30 不变）；everyStarStaysInSpecRanges 的 y 上限收紧到带界；fieldIsSpreadAcrossTheSky 的纵向跨度改按带口径（> 0.25）。

### 五、交付与待验

- APK：`MySing-1.0.60.apk`，33,456,789 B（比 v1.0.59 的 33,456,792 B 小 3 B——纯代码改动、无新素材），SHA-256 `6c2f86ca0d2ecfa0645717d54253c7ff637ebe921f3df6787374e3a6a16c04c5`，versionCode 60，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：①独唱伴舞比 .59 低约舞台高 5%，邀请步进、仪式交接无跳变；②星星只在上方三分之一出现，左侧仍密、歌词后面仍稀，唱歌时随拍呼吸照旧、暂停停住；③两道光束自顶部两盏灯交叉打在独唱脚下光圈上、与光圈同色，汇聚处略亮、灯端淡，不压歌词；一齐鼓掌/邀请与仪式群相时光束仍打原独唱光圈位置；④冷启动第一首歌落位前光束暂不出现（落位一成即亮）。

## v1.0.61 — 修「伴舞像在半空跳舞」：光束落池收住、交集压淡、倒影贴脚、脚下接触影（2026-11-17）

用户真机截图（Note10+，v1.0.60，Amy 跳舞中）定位：两道光束汇聚后没有收住，继续铺成一大片亮梯形直到舞台底边，像一块斜放的亮板；伴舞的脚在这块亮板的上半部，倒影被亮板冲淡、只在亮板下缘之外才看得见——脚与倒影之间视觉上隔着一截，人就像悬在亮板上方跳；脚下也全是最亮的光，没有任何把脚「压」在地面的接触影。随后追加一条：聚光灯交集处再淡一些——两束光交叠落点（光圈中心一带）是最亮的一块白斑，要求整体压淡。本版只动独唱舞台的光/影层，keeper 同落位跟随，五人排不动。未动：独唱下移 5%、人物大小、星星（上方三分之一/慢闪/呼吸）、点歌页、播放器三档梯子、仪式/后奏时序、哪吒帧序、改伴舞规则、伴奏配对、语音搜索。

**改前层序（.60，独唱画框内由下而上）**：根层光束（锥体止于池心、落点边即峰值 0.16，无落点后渐隐）→ 泡泡/星光 → 聚光池（drawBehind，池心 alpha 0.50，独唱与五人排同值）→ 人物 → 倒影节点（共享顶 alpha 0.55）。问题全在这叠光里：锥体底边 + 两锥重叠 + 池心 0.50 在落点一带叠成全场最亮的一块，倒影顶段（0.55）压不过它，脚下又没有任何暗部。

**改后层序（.61）**：根层光束（峰值降至 0.10，落点后带渐隐尾巴归零）→ 泡泡/星光 → 聚光池（独唱/keeper 经 SOLO_POOL_ALPHA_SCALE 压到等效池心 0.42；五人排仍 0.50）→ **接触影（新，暗色压地）** → 人物 → 倒影节点（独唱/keeper 顶 alpha 0.75；五人排仍 0.55）。

### 一、光束落到光圈就收住

- StageBeams 新增纯几何：`FADE_PER_RADIUS = 0.6`、`fadeLengthPx(radius) = radius × 0.6`（钉死 ≤ 1 个池半径）、`axisDirection`（灯→池心单位向量）、`fadeEnd`（池心沿锥轴再推一个渐隐长度，即渐变终点）、`peakStop`（峰值停点在灯→渐隐终点轴上的比例，峰值仍恰在池心）、`coneWithFade`（在原 cone 四点之外把落点段沿轴平移出尾巴，共六点——落点段本身逐点不动，对齐仍是构造性的）。
- StageBeamBackdrop 改用 coneWithFade + 三段渐变：灯端 SOURCE_ALPHA = 0.05 → peakStop 处 PEAK（见第二节的新值）→ 终点 alpha 0。舞台上只剩「两道光柱 + 一个光圈」：池心下方一个池半径之内光已归零，不再有亮楔形铺向舞台底边。峰值位置与落点对齐不变（锥体落点段 = .60 的落点段）。

### 二、交集压淡（追加条）

- 光束峰值 `StageBeams.PEAK_ALPHA` 0.16 → **0.10**（−37.5%）：两锥在落点的重叠亮度随之从「全场最白」降到只比光束本身略亮、柔和过渡；StageDressingTest 的静音钉上限同步从 0.20 收紧到 0.12 并钉死 0.10 本值（覆盖 .60 报告「峰值上限未动」的说法——那是 .60 的口径，本版按用户追加指令更新）。
- 独唱池心同步压淡，但不动共享常量：`SpotlightGeom.CENTRE_ALPHA` 保持 0.50（五人排的池原样），新增 `SOLO_POOL_ALPHA_SCALE = 0.84`，独唱与 keeper 的 DancerImage 经新参数 `spotlightAlphaScale` 把池心做到等效 **0.42**。
- 接触影（第三节）是独立的暗层、不随这次调淡缩放，压地效果不被抵消：光越淡，脚下那团暗反而越站得住。

### 三、倒影贴脚且看得见

- 层序核查结论：倒影节点本就在光池与光束之上（根层光束在最底、池是画框内 drawBehind、倒影节点是画框之后的兄弟节点），断层不在层序而在强度——共享顶 alpha 0.55 压不过落点一带的叠光。
- 新增 `StageFloor.SOLO_REFLECTION_TOP_ALPHA = 0.75`（钉下限 0.7）：DancerImage 新增参数 `reflectionTopAlpha`（默认共享值 0.55），DstIn 渐变首段改读该参数；独唱与 keeper 两处调用传 0.75。渐隐律不变（同一直线熔断、同 fadeStop 归零）、35% 深度让位律不变、倒影仍从脚底基线零距离开始（翻转几何一字未动）——只是它在光圈亮度之上重新读得出来，脚和倒影连成一体。五人排的倒影顶 alpha 保持 0.55。

### 四、脚下接触影

- SpotlightGeom 新增纯常量/函数：`CONTACT_SHADOW_WIDTH_PER_FIGURE_WIDTH = 0.9`（宽 = 人物宽 × 0.9）、`CONTACT_SHADOW_FLATTEN = 0.30`、`CONTACT_SHADOW_ALPHA = 0.26`（在 0.22–0.28 克制带内）、`CONTACT_SHADOW_COLOR_ARGB = 0xFF000000`、`CONTACT_SHADOW_CENTRE_DROP_PER_RY = 0.40`；`contactShadowRadiusXDp / RadiusYDp / CentreInFigureBoxDp` 与池心函数同风格（中心在人物中柱、骑在共享脚底基线之下、四个极值点经池椭圆方程验算全在池内——暗坐在光里，不溢出池沿）。
- 新 modifier `Modifier.contactShadow(alphaScale)`（Spotlight.kt，与 spotlightPool 同款的扁椭圆径向渐变画法：中心 0.26 → 0.6 处 ×0.55 → 边沿归零，全柔边）。DancerImage 新增开关参数 `contactShadow: Boolean = false`，在画框 modifier 链里排在 spotlightPool **之后**（链序即画序：池 → 影 → 人物，结构钉已锁）；影随人物 alpha 一起淡（仪式熔接不露馅），但不随跳跃位移——它钉在基线上，脚起跳时影留在地上，正是压地的画法。
- 只有独唱与 keeper 两处调用传 `contactShadow = true`；五人排四处与仪式排三处不传，排无接触影（按令不动）。

### 五、测试（490 = 485 基线 + 净增 5，0 失败）

- StageDressingTest（19 = 16 + 3）：静音钉改版（PEAK 钉死 0.10、上限 0.12）；新钉 beamLightDiesWithinOnePoolRadiusPastThePool（FADE_PER_RADIUS = 0.6、fadeLength ≤ 半径、coneWithFade 六点且前四点与 cone 逐点一致、尾巴中点 == fadeEnd 且距池心恰一个渐隐长度、peakStop 把峰值留在池心、Backdrop 源码恰一处零 alpha 终点）；新钉 soloPoolsAreDimmedAtTheIntersectionOnly（共享池心 0.50 不动、系数 0.84、等效 0.42，且独唱/keeper 恰两处同时取压淡系数 + 接触影 + 强倒影顶，排不取）；新钉 soloReflectionStartsStrongerOverThePool（0.75 本值、≥ 0.7 下限、> 共享 0.55、参数默认仍共享值）。
- SpotlightGeomTest（12 = 11 + 1）：新钉 contactShadowGeometryIsPinned（0.9 宽比、0.30 扁率、0.26 alpha 在克制带内、figure 200 时 rx 70.2 / ry 21.06 / 中心 (78, 204.424)、在基线之下、整团在池椭圆内、随人物缩放）。
- DancerImageStructureTest（4 = 3 + 1）：新钉 contactShadowPaintsOverThePoolAndUnderTheFigure（参数默认关；源码序 Modifier.spotlightPool < Modifier.contactShadow < 人物层调用）。既有三钉（画框定宽、双层同框、倒影同栈翻转）全过——接触影是 modifier 不是第四个节点，三节点钉不破。

### 六、交付与待验

- APK：`MySing-1.0.61.apk`，33,473,174 B（比 v1.0.60 的 33,456,789 B 大 16,385 B——纯代码改动：ZIP 文件清单与 .60 逐项一致、无新素材，增量全在 DEX，与 v1.0.56 的同类增量 +16,369 B 同量级），SHA-256 `79081042aaf969bcd9a5b27bb02f9dc6ab832652a836fe5509e0c20ec6d4ffa4`，versionCode 61，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 设备侧待用户验：①唱歌时两道光柱落在光圈上、光圈下方不再有亮板铺到舞台底边；②交集处不再是刺眼白斑，只比光束略亮；③脚下有一团柔和的暗影，人像踩在光里、不再悬空；④倒影从脚底直接连出、在光圈上也看得清；⑤仪式 keeper 交接时影子、倒影、池光不跳；⑥一齐鼓掌/邀请的五人排与 .60 一模一样（池 0.50、倒影顶 0.55、无接触影）。

## v1.0.62 — 伴舞「忽大忽小」素材级修复（尺寸审计第二阶段）

（2026-11-17。施工图 = `dancers/size-audit/` 审计：v1.0.43 用 alpha-bbox 高度归一化，bbox 偏差与头/身真实尺度的相关只有 −0.09…+0.30，稳住了轮廓却没稳住头——四位伴舞的头尺度对数标准差反而略升，且把一批本来合格的帧推坏。本版停用 bbox 目标，全部改按头部尺度在素材层重做；App 无归一化代码，本版除素材与版本号外零代码改动。注记：`AUDIT.md` 磁盘文件只有 6,255 B、止于第二节中段，受害名单系从同目录 `stats.json` / `tour_simulation.csv` / `frames_current.csv` 重建，与审计口径逐项核对一致（代理1 点名 31 帧、代理2 点名 42 帧、并集 67 帧）。施工脚本 `dancers/fix_size_v1062.py`，全程日志 `dancers/fix_v1062_log.json`。）

### 一、施工

- **先回滚再重算**：双代理受害名单并集 **67 帧**（秀颖 14、汉娜 18、哪吒 8、Amy 11、瓦力 5、相扑 11）先从 git `5137910`（v1.0.43 归一化之前的父提交）逐帧还原（含 masters），再纳入新目标重缩放，不许在现状上叠改。定版案例：秀颖文件 39，脸原本 88px（+2.3%）被 v1.0.43 ×1.173 拉成 103px（+20%）——本版已还原重算。
- **新目标 = 头部尺度**：参考值取基线状态下可靠帧的中位数（Amy 头高 169.0、秀颖脸高 86.0、相扑头高 107.0、汉娜头高 87.0、哪吒头高 81.5、瓦力头高 98.0）。秀颖只用脸高（袖子与发髻污染轮廓法）；其余用双代理（头高 + √头带面积）：两代理 ln 差 ≤ 0.18 取几何平均；**分歧时取保守者**（|ln s| 小的那个——逐例看图验证过，分歧时夸张的那个代理总是测坏的：如 Amy 87 面积想 +78% 而头是好的、瓦力 18/34 头滑档而面积正常）。
- **变换律**：锚点 = 脚基线 + pelvis x，缩放封顶 **±12%**，|ln s| < 0.008 不动；premultiplied-alpha LANCZOS 高质量重采样；每帧保持自己的画布尺寸与脚底 y≈587 不变；想放大却被画布边距顶成 ≈1.0 的帧不重编码、直接进人工清单。
- **结果**：共 **410 帧**重缩放（Amy 71、秀颖 74、相扑 54、汉娜 84、哪吒 84、瓦力 43；其中 81 帧顶格 ±12%），masters 同步镜像（frames_png 277 + in-between 125），手机点歌页的伴舞动画卡（`dancer_anim/*.webp`）已用修后帧重生成。磁盘净变化 409 帧——汉娜 80 的缩放产物与 v1.0.43 字节相同（两代顶格缩放 ×≈1.05 恰好一致、同锚点同编码，非漏写，已逐哈希核对）。
- **不动**：邀请/鞠躬/鼓掌链、哪吒倒下 11 帧链、Amy 抱汉娜组合图——git 变更清单核对零改动（全仓修改 818 文件 = 409 shipped 帧 + 402 masters + 6 动画卡 + 版本号一处）。

### 二、验收（审计同一测法复测，可靠帧、主代理；修前 = 审计 stats.json 现状口径）

| 伴舞 | 头尺度对数标准差 | IQR/中位数 | 相邻步幅平均 | 相邻步幅最大 | 代理2 对数标准差 |
|---|---|---|---|---|---|
| Amy | 14.49 → **12.43** | 20.36 → **15.57** | 11.62 → **9.66** | 40.16 → **30.67** | 15.14 → **13.15** |
| 秀颖 | 11.07 → **8.53** | 14.45 → **2.35** | 9.02 → **6.78** | 44.16 → **38.30** | 12.60 → **10.77** |
| 姿三四郎 | 14.08 → **9.10** | 19.81 → **11.32** | 11.57 → **6.94** | 47.62 → 54.65（见注） | 11.78 → **8.83** |
| 汉娜 | 12.69 → **9.80** | 16.67 → **10.34** | 10.19 → **8.24** | 46.43 → **42.38** | 9.55 → **6.23** |
| 哪吒 | 11.53 → **7.50** | 12.35 → **7.32** | 10.16 → **6.25** | 43.75 → **38.82** | 6.66 → **4.52** |
| 瓦力 | 17.51 → **13.21** | 23.08 → **8.25** | 20.07 → **13.06** | 89.87 → **50.83** | 14.53 → **10.46** |

注（相扑步幅最大）：最差一步是相扑 50→79。直接同法实测这一步修前 64.6% → 修后 54.7%，是改善不是恶化——审计汇总的修前 47.62 与其自家帧表（frames_current.csv 里这对帧为 147 vs 77）对不上，口径存疑，如实并列。成因：50 想要 −27% 被 ±12% 封顶只修到 −10.7%（残余仍大）；79 是双代理分歧帧（头高想 +39%、面积说 ≈不变），按保守规则归面积、不动。两帧都列入人工关注。
- **视觉验收**：修前/修后对比图亲自全分辨率看过 9 帧——秀颖 39（修前明显偏大、修后回正）、秀颖 35、Amy 40、相扑 59、相扑 50（顶格缩小后比例仍自然）、相扑 79（未动、与修前一致）、汉娜 3、哪吒 47、瓦力 42：全部肢体完整、比例自然、无拉伸变形、脚底落位不变。

### 三、与审计清单的证据性偏差（逐帧看图后决定，不按假数字缩放）

- **Amy 文件 9、20 不缩放**：审计称整幅缩小（bbox 328/355 vs 全团中位 483），但两帧是深蹲段（tour 38–40 位、邻帧 bbox 355–459 全是蹲姿）的成员，拿全团中位数比深蹲段是错尺子；其脸宽测得 221/278（邻帧 144–233）并不小，所谓头高 107/110 是审计自家标为不可靠的滑档读数（检出的「头」其实是整团头发）。按审计数字 ×1.36–1.47 放大会造出全团最假的大帧。已看段落条图（tour 36–42 位）确认。
- **瓦力文件 9 不缩放**：深蹲姿，头检测直接失败（37px）；看图圆顶与蜷曲的身体比例正常，不是整幅缩小（任务书的看图门：是才处理——不是）。
- **秀颖文件 23 进人工清单**：脸被画大 +28% 而身体正常——比例错误，等比缩放无解。
- **瓦力文件 34 未按其头数缩放**：头高 153 是颈部滑档假数，面积代理 103.7（中位 98.6）正常；按分歧保守规则由面积裁定，看图头与 17/25 帧同大。

### 四、人工清单（102 帧，本版未动，留待用户 Photoshop 校对）

- **Amy（现代女）（21 帧）**：7（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；9（审计称整幅缩小，但证据是滑档的头测；实为深蹲段、脸尺寸正常（已看图），缩放会造出全团最假的大帧）；12（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；20（审计称整幅缩小，但证据是滑档的头测；实为深蹲段、脸尺寸正常（已看图），缩放会造出全团最假的大帧）；56（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；64（画布已满：想放大 ×1.120，被画布边距顶成不动（放大需扩画布或重构图））；65（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；66（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；67（画布已满：想放大 ×1.021，被画布边距顶成不动（放大需扩画布或重构图））；70（画布已满：想放大 ×1.052，被画布边距顶成不动（放大需扩画布或重构图））；74（画布已满：想放大 ×1.120，被画布边距顶成不动（放大需扩画布或重构图））；75（画布已满：想放大 ×1.027，被画布边距顶成不动（放大需扩画布或重构图））；77（画布已满：想放大 ×1.120，被画布边距顶成不动（放大需扩画布或重构图））；78（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；80（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；82（画布已满：想放大 ×1.120，被画布边距顶成不动（放大需扩画布或重构图））；83（画布已满：想放大 ×1.120，被画布边距顶成不动（放大需扩画布或重构图））；85（画布已满：想放大 ×1.089，被画布边距顶成不动（放大需扩画布或重构图））；86（画布已满：想放大 ×1.102，被画布边距顶成不动（放大需扩画布或重构图））；96（画布已满：想放大 ×1.048，被画布边距顶成不动（放大需扩画布或重构图））；100（画布已满：想放大 ×1.057，被画布边距顶成不动（放大需扩画布或重构图））。
- **秀颖（古代女）（17 帧）**：18（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；23（脸画得比身体大 +28%——比例错误，等比缩放救不了，需重绘/局部修）；28（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；36（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；44（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；49（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；53（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；54（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；63（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；64（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；65（画布已满：想放大 ×1.120，被画布边距顶成不动（放大需扩画布或重构图））；68（画布已满：想放大 ×1.120，被画布边距顶成不动（放大需扩画布或重构图））；79（画布已满：想放大 ×1.120，被画布边距顶成不动（放大需扩画布或重构图））；84（脸测不出（遮挡/角度），无诚实目标可拉）；85（脸测不出（遮挡/角度），无诚实目标可拉）；86（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；97（画布已满：想放大 ×1.012，被画布边距顶成不动（放大需扩画布或重构图））。
- **姿三四郎（相扑）（41 帧）**：9（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；11（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；12（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；13（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；15（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；16（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；20（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；28（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；29（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；30（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；31（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；34（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；35（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；37（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；40（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；41（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；42（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；43（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；47（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；51（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；55（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；56（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；61（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；62（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；67（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；68（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；69（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；70（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；71（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；72（画布已满：想放大 ×1.099，被画布边距顶成不动（放大需扩画布或重构图））；73（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；74（画布已满：想放大 ×1.012，被画布边距顶成不动（放大需扩画布或重构图））；76（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；78（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；80（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；82（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；85（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；86（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；87（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；95（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；99（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））。
- **汉娜（古代女童）（5 帧）**：21（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；79（画布已满：想放大 ×1.073，被画布边距顶成不动（放大需扩画布或重构图））；83（画布已满：想放大 ×1.098，被画布边距顶成不动（放大需扩画布或重构图））；88（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；91（画布已满：想放大 ×1.044，被画布边距顶成不动（放大需扩画布或重构图））。
- **哪吒（婴儿）（6 帧）**：19（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；59（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；62（画布已满：想放大 ×1.013，被画布边距顶成不动（放大需扩画布或重构图））；67（画布已满：想放大 ×1.023，被画布边距顶成不动（放大需扩画布或重构图））；68（画布已满：想放大 ×1.062，被画布边距顶成不动（放大需扩画布或重构图））；80（画布已满：想放大 ×1.060，被画布边距顶成不动（放大需扩画布或重构图））。
- **瓦力（机器人）（12 帧）**：3（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；4（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；6（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；7（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；9（深蹲姿，头测失败；圆顶与身体比例看图正常，不是整幅缩小）；21（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；22（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；36（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；44（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；49（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；58（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））；59（检测不可靠（头/脸测不出诚实值——袖遮脸、头躯融合或举臂遮挡））。
- 另注：相扑 50 已顶格 −10.7%（想要 −27%），残余偏差仍大，建议人工一并复核（不算未动帧，列此备忘）。

### 五、已知缺口

- 7 个 in-between master（秀颖 80、88，哪吒 61、69、72、77、81）是变宽裁切条（宽 152–319px），与 shipped 全画布的合成方式不同、内容匹配不上，本版未同步——**以 shipped 帧为准**；日后若从 master 重新生成这 7 帧，需人工复核（其余 403 个缩放帧的 master 均已镜像）。
- 残余波动的主体已不是缩放能解的部分：源图本身的头尺度离散（可靠帧 IQR/中位 10–16%）+ 102 帧人工清单 + 顶格帧的残余，都要靠重绘/Photoshop，本版不假装解决。

### 六、交付与待验

- APK：`MySing-1.0.62.apk`，33,554,210 B（比 v1.0.61 大 81,036 B——410 帧重编码的体积差，代码仅版本号），SHA-256 `28dd72b64760c8b84f61ba8fb45de03c667921faeb77c1a1999d082c45fc06ed`，versionCode 62，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 单元测试 **490 个，0 失败**（与 v1.0.61 基线持平；cleanTest 后强制实跑，非 UP-TO-DATE 缓存；无钉素材尺寸/哈希的测试需要更新）。
- 设备侧待用户验：①跳舞全程伴舞大小是否稳（重点 Amy、相扑、瓦力三位修前波动最大者）；②410 帧里有没有被缩放拉变形/切边的个案；③人工清单 102 帧按原约定坎昆回来后在电脑上 Photoshop 校对（届时按帧号打包发图）。

## v1.0.63 — 聚光光束止于光圈（尾巴退役，渐变收尾）

（2026-11-17。用户原话：「灯光照到光圈范围就淡化，不照下去了，地上就一光圈」。v1.0.61 的光束在池心之后还拖一段 0.6 个池半径的渐隐尾巴，用户真机看下来光仍照过了光圈、往下漏——光圈下方/之外的地面上还有光束的亮。本版把「光束止于光圈」做成可钉死的几何保证：**光束在光圈椭圆边界之外、光圈下方的地面上，alpha 恒为零**。只动 `ui/StageDressing.kt` 一个舞台灯光文件及其测试。）

### 一、为什么尾巴必须退役（不是缩短）

先量再改：把 .61 的尾巴几何建模实测——尾巴是落点段沿锥轴平推出的平行四边形，轴线斜向时它的**远侧角**会甩到光圈之外。以轴向 (0.6, 0.8)、池半径为 1 的算例：尾巴内一点偏移 (−0.296, +0.272)，椭圆归一距离² = 1.031（在椭圆**外**）、且在中心线**之下**（地面），但它的轴向投影只超过池心 0.04——线性渐变按投影取色，这一点拿到的是近峰值亮度。结论：漏光是平行四边形 + 轴向渐变的结构性产物，**任何尾巴长度都堵不住**（缩短到椭圆出口距离也一样，远侧角先出界）。所以本版不是把尾巴改短，是退役尾巴、换收尾机制。

### 二、新旧口径对照

| 项 | v1.0.61（旧） | v1.0.63（新） |
|---|---|---|
| 光束路径 | cone + 尾巴（六点，尾巴 = 落点段沿轴平推 0.6·半径） | plain cone（四点），最低点就是落点段，落在池心、整段在椭圆之内 |
| 渐变范围 | 灯 → 池心之后 0.6·半径处（fadeEnd) | 灯 → **池心**（end = centre) |
| 渐变三段 | 0 → 0.05；peakStop → 0.10（峰值在池心）；1 → 0（池心后 0.6·半径） | 0 → 0.05；peakStop → 0.10（峰值在**轴线进入光圈处**）；1 → 0（**池心处归零**） |
| 峰值位置 | 池心 | 轴线与光圈椭圆的入界点 = 池心沿轴回退 `poolBoundaryDistancePx` |
| 池心处光束 alpha | 0.10（峰值） | **0**（渐变终点） |
| 光圈下方地面 | 尾巴亮区可达池底边之下约 0.29·半径（渐弱中） | 光束 alpha **恒为零**（路径不达、渐变亦止） |

新纯函数（`StageBeams`)：`poolBoundaryDistancePx(axisDir, radiusPx)` = radiusPx / √(dx² + (dy/FLATTEN)²)——池心沿给定方向到椭圆边界的距离，恒在 [radiusPx·FLATTEN, radiusPx] 之间；`peakStop` 改义为 (axis − 该距离)/axis。退役：`FADE_PER_RADIUS`、`fadeLengthPx`、`fadeEnd`、`coneWithFade`（源码缺席钉，见下）。

### 三、「池外零光束」的钉法

- **采样证明**（新测试 `noBeamLightOnTheGroundOutsideThePool`)：把 backdrop 的实际画法建成纯模型——plain cone 多边形包含判定 + 沿轴线性渐变（peakStop 峰值）+ 双灯 × 双 pass(wash/core）按 Canvas 的 source-over 口径合成——在 6 组舞台几何（TV 1600/1920 宽、池左偏/居中、手机 869 宽；半径 40/110/137.5/200/260/300）下以半径/25 的网格密采样：**椭圆外且 y ≥ 池心线（地面）的每一点，合成 alpha 恰为 0**；池底边之下的每一点同为 0。保证的机制是构造性的：路径最低点（落点段，半宽 0.85·半径 < 半径）在池心线上且全段在椭圆内，路径之外 alpha 定义为零，渐变在池心归零。
- **入界点钉**（新测试 `beamLightFadesAcrossThePoolAndIsGoneAtItsCentre`)：任意方向上 `poolBoundaryDistancePx` 给出的边界点椭圆归一距离 = 1（容差 0.002）；每灯每几何 peakStop×axis == axis − 边界距离（容差 0.05px）；模型 alpha 在入界点 = PEAK 0.10(core pass，容差 0.001)、在池心 = 0；中途（轴线 50%）alpha 在 0.05 与 0.10 之间（光柱仍是追光的样子）。
- **退役缺席钉**：`FADE_PER_RADIUS` / `coneWithFade` / `fadeEnd` / `fadeLengthPx` 四个名字不得出现在 StageDressing.kt 源码（含注释）；backdrop 对 plain cone 与 peakStop 各恰一次调用、渐变零 alpha 字面量恰一处。
- **未动口径复核**：交集峰值 `PEAK_ALPHA` 仍 0.10（钉值与 0.12 上限钉原样）；灯端 0.05、TARGET_RADIUS_RATIO 0.85、光圈本身（形状/颜色/独唱等效中心 0.42、五人排 0.50)、倒影、接触影、伴舞下移 5%、星光、.62 素材修复成果、手机点歌页、播放器分档、仪式/尾奏时序——git diff 仅 StageDressing.kt、StageDressingTest.kt、版本号、BUILD_REPORT 四处，可核。

### 四、交付与待验

- APK：`MySing-1.0.63.apk`,33,554,217 B（比 v1.0.62 大 7 B——纯灯光代码改动、无素材变化），SHA-256 `ce3a88950d1c6ff15cfde61ad8dc65bd06bfef001e4af5f0043f6af0ef7a599f`,versionCode 63，签名证书 SHA-256 `1336ee0a…`（共享 keystore,apksigner 实测）。
- 单元测试 **491 个，0 失败**（基线 490 不回退、净增 1:.61 的尾巴测试 1 条由本版 2 条新测试替代；删 test-results 后强制实跑，非缓存）。
- 设备侧待用户验：①唱歌时两道光柱落到光圈边缘就淡、穿过光圈到池心归零，光圈下方地面全黑、地上只剩光圈本身；②仪式 keeper 交接时光柱落点与淡化一致、不跳；③五人排画面与 .62 一模一样（排位池光与光束瞄准点未动）。

## v1.0.64 — 聚光柔和化（光束止于光圈边缘）+ 控制排按钮外发光

（2026-11-17。用户在真电视（Shield）上验收 .63 后三条意见：①「聚光灯不够柔和」；②「将下方菜单的横条背景去掉」；③追加「聚光到光圈边缘就消失」与「按钮做成外发光」。歌词逐句变色一条用户已自认是硬盘没放增强歌词文件，与 App 无关，本版歌词/扫光代码零改动。）

### 一、光束：归零点从池心提前到光圈边缘（覆盖 .63 口径）

.63 的渐变是「入界处峰值 0.10 → 池心归零」，光束仍横穿光圈上半。本版按用户新口径改死：**光束沿轴亮度在到达光圈椭圆边界时恰好归零，光圈内部光束 alpha 恒为零**——地上发光的只有光圈自己的径向渐变。三件机制：

| 项 | v1.0.63（旧） | v1.0.64（新） |
|---|---|---|
| 轴向渐变 | 灯 0.05 → 入界点峰值 0.10 → 池心 0 | 灯 0.05 →（raised-cosine 上升）→ 峰值 0.10 在入界段的 **70%** 处（`PEAK_ENTRY_FRACTION`）→（同曲线滚降）→ **入界点恰好 0**，其后恒 0 |
| 侧边 | wash（0.45 份额）+ core（0.55 宽）两遍，两道台阶边 | **16 层嵌套壳横向羽化**（`FEATHER_SHELLS`/`lateralShells`）：同一锥体从内到外 16 份宽度逐层递减份额，份额为横向 raised-cosine 剖面的分带差、望远镜式求和为 1；合成剖面最大单步 < 0.01 alpha，无可见硬边 |
| 光圈内零光束 | 靠渐变（池心才归零，圈内上半仍有光） | 轴向滚降 + **光圈边缘掩模**双保险：双光束合成后以池椭圆空间（FLATTEN 压扁变换，与光圈本体同一变换）的径向渐变作 DstIn 掩模（`POOL_EDGE_FADE_BAND = 0.35` 半径：圈内恒 0、圈外 0.35 半径内平滑开满），Offscreen 层限定（与倒影 DstIn 同一先例画法）。掩模是必需的：纯轴向渐变堵不住椭圆侧点（宽扁椭圆的侧点在轴投影上比入界点更靠灯，投影口径下圈内会漏进约 0.004 alpha） |
| 光圈本体 | 径向三段线（0→全，0.55→0.42，1→0） | 改 raised-cosine 采样表 `POOL_GRADIENT_STOPS`（0/0.2/0.35/0.5/0.65/0.8/0.9/1 → 1/0.9045/0.727/0.5/0.273/0.0955/0.0245/0）：衰减拉满整个半径、边缘切线平、末段 20% 半径只剩 <10% 中心亮度。**中心口径不变**（首档份额恰为 1：共享 CENTRE_ALPHA 0.50、独唱等效 0.42、五人排 0.50） |

峰值仍 0.10（`PEAK_ALPHA` 与 0.12 上限钉不动）；羽化壳 source-over 叠加在轴线上约有 5% 折让（实测峰点灯光 0.09–0.10，钉的口径即此区间）。退役名：`WASH_ALPHA_RATIO`、`CORE_WIDTH_RATIO`、.63 的入界峰值停点函数名（改义为 `entryStop`）——源码缺席钉。

### 二、采样钉（StageDressingTest，模型与画法同源）

- **圈内零 + 圈外地面零**（`noBeamLightInsideThePoolOrOnTheGroundOutsideIt`，.63 证明扩围）：6 组几何、半径/25 网格密采样，椭圆内（ρ ≤ 0.998）每一点合成 alpha 恰为 0；椭圆外且 y ≥ 池心线、及池底边之下，仍恰为 0。
- **边缘连续**（`beamLightRollsOffToZeroAtThePoolBoundary` + `beamMeetsThePoolWithoutAStepAtAnyAngle`）：入界点在椭圆上（归一距离 = 1）、`entryStop × 轴长 == 轴长 − 边界距离`；峰点剖面值恰 0.10、滚降段单调；沿轴以 48→0px 收缩步距逼近入界点，单灯光（经掩模）单调消亡、合成光在入界前 3px ≤ 0.02、1px ≤ 0.01、入界点 = 0；18 个角度穿 rim 采样：ρ=0.99 恰 0、ρ=1.01 ≤ 0.01、ρ=1.05 ≤ 0.02——衔接无台阶。
- **横向剖面**（`beamSidesFeatherToZeroWithoutSteps`）：理想剖面单调、缘残留 ≤ 0.01；两深度 × 两侧 × 三几何的垂线剖面采样（步距加密到隔离单层壳边界）：单调不增、相邻跳变 ≤ 0.012（单层边界跳变上限 = 轴向 α × 最大份额 ≈ 0.0098）、出锥恒 0。
- **掩模钉**（`poolEdgeMaskIsShutInsideAndOpensSmoothly`）：ρ ≤ 1 恒 0、ρ = 1+0.35 恒 1、带内单调、停点表与理想曲线在采样点一致。
- **光圈渐变钉**（SpotlightGeomTest）：首档 (0, 1)、末档 (1, 0)、份额严格递减且单步降幅 ≤ 0.25（无折点）、0.8 半径处份额 ≤ 0.10。

### 三、横条背景：核查结论——无此组件，钉死不变量

逐行核查 .63 源码：播放页（`PlayerScreen` 全函数）**没有任何 background 绘制**——控制排后不存在独立横条组件，按钮本就直接浮在舞台背景（根底色 + 光束 + 泡泡）之上；用户照片逐行亮度扫描亦无横向台阶边。无可删之物，本版以单测钉死这一不变量（`ControlGlowTest.playerScreenDrawsNoBackgroundStrip`：PlayerScreen 切片内不得出现 `.background(`），保证日后不会长出横条。浏览页等其他页面不共用该控制排（筛选 chips 是另一排、同样无横条），无连带改动。

### 四、按钮外发光（新文件 `ui/ControlGlow.kt`）

- **画法（不用 blur）**：Shield 是 API 30，`Modifier.blur` 在本项目有静默失效前科（v1.0.44 品牌 logo），故外发光用**多层放大轮廓**：按钮自身圆角矩形轮廓在其后逐层放大重绘——`LAYERS`（外扩 dp → alpha）：3→0.20、6→0.13、10→0.08、14→0.045（外扩递增、alpha 递减、最外层 ≤ 0.05 无可见rim），颜色取按钮自身底色（选中金钮暖黄晕、未选深蓝钮蓝晕，与 `.background` 同一表达式取值，源码钉）。代码注释已写明禁用 blur 的原因。
- **焦点增强**：焦点钮每层 alpha × `FOCUS_ALPHA_BOOST = 2.0`、封顶 `MAX_ALPHA = 0.45`——横条既无（且钉死不长），焦点指示 = 原白色焦点框 + 增强光晕。钉：boost ∈ [1.6, 2.4]、聚焦后每层严格变亮且不超封顶。
- **范围**：仅播放页底部控制排六钮（暂停/重唱/伴奏/伴舞/不唱了/去点歌）传 `glow = true`——计数钉恰 6 处且全在控制排标记之后；顶部中英 chips、齿轮、浏览/后台 chips 一律不动（`Chip` 的 `glow` 默认 false，接线点唯一）。

### 五、未动口径复核

歌词与扫光（用户已自认歌词文件问题，零改动）、播放器分档、.62 伴舞素材、手机点歌页、仪式/尾奏时序、倒影、接触影、星光、伴舞下移 5%、光圈中心口径（0.42/0.50）、交集峰值 0.10 与 0.12 上限钉——全部原样。git diff 仅 StageDressing.kt、Spotlight.kt、ControlGlow.kt（新）、MainActivity.kt（仅 Chip 发光接线 + 六处 `glow = true`)、三个测试文件、版本号、BUILD_REPORT，可核。

### 六、交付与待验

- APK：`MySing-1.0.64.apk`，33,554,213 B（比 v1.0.63 小 4 B——纯代码改动、无素材变化；ZIP 清单同为 804 文件），SHA-256 `d0259cc224b7032a61913ef5dc62bfc5caed47b8494498922d09d50de7d2a55c`，versionCode 64，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 单元测试 **500 个，0 失败**（基线 491 不回退、净增 9：StageDressingTest 光束测试 2 旧 → 5 新（净 +3)、SpotlightGeomTest +1、ControlGlowTest +5；删 test-results 后强制实跑，非缓存）。
- 设备侧待用户验：①唱歌时光柱柔和无硬边、落到光圈边缘即消失、光圈内只有光圈自己的光、地上无其他光；②光圈边缘柔和无硬圈；③底部六钮各自带晕（金钮黄晕、蓝钮蓝晕）、遥控焦点落到哪颗哪颗晕变强、白框仍在；④五人排与仪式画面光感与 .63 一致（池光口径未动）。

## v1.0.65 — 遥控全程可控修复 + 手机点歌页三改 + 按钮发光改口径 + 二维码适度放大

（2026-11-17 深夜～11-18。用户在真 Shield + 原装遥控上报「遥控控制不了任何按钮」，随后连续追加：手机点歌页搜索框显眼化、手机点歌改电视同款弹窗流程、按钮发光改口径、二维码适度放大——五件并入本版一同发布。设备侧均待真机验收，本章不声称已验。）

### 一、遥控全程可控修复（主件）

**逐面审计结论（以代码为准）**：十个手写控件（Chip、GearButton、EntryCard、ListRow、SearchField、VoiceButton、PanelActionChip、QueuePanelRowItem、TvDancerPickCard、AdminDancerRow）个个都有 `.focusable()` 与可见焦点态；播放页有初始焦点（暂停钮）与整套队列面板焦点机器；选舞弹窗有初始焦点；Material3 弹窗（不唱了确认、恢复默认名、语音授权/聆听）与原生改名/搜索框、系统文件夹选择器均为系统级焦点管理；仪式期间控制排存活、不唱了可打断；气泡/星光/光束等氛围层是纯 Canvas、零 focusable（已钉）。**真正的缺陷是焦点会「丢」**：

| # | 缺陷 | 修复 |
|---|---|---|
| 1 | 浏览页无初始焦点：从播放页切入，旧焦点随播放页销毁而死，遥控无处落点 | 进页请求锚点 = 第一个入口卡（按歌手），EntryCard 为此加可选 modifier 参数 |
| 2 | 后台页无初始焦点（同上） | 进页请求锚点 = 选文件夹卡 |
| 3 | 点歌手行后该行被切列表销毁，焦点不转移 | 点击时 bump 既有 focusFirstResultTick，焦点交到歌曲列表第一行 |
| 4 | 电视选伴舞弹窗关闭后焦点去向未定义 | 弹窗两个出口（选定/取消）都记录来源歌曲行，关闭后焦点回到那一行（每行新增按 song id 的锚点） |
| 5 | 任何焦点丢失（竞态/切换/恢复失败）都没有兜底——正是「控制不了任何按钮」的状态 | **根层焦点救援网**（新文件 `ui/FocusRescue.kt`）：根 BoxWithConstraints 以 `onFocusEvent` 追踪全局 hasFocus；方向/OK 键到达而全场无焦点时，该键不被丢弃，而是把焦点送到当前页锚点（播放=暂停钮、浏览=按歌手、后台=选文件夹）并消费。三页锚点提为 Activity 字段，救援网与各页进页请求共用同一目标。返回键与媒体键不归救援网管（钉） |

**「界面 × 控件」焦点走通表**（进入路径；OK=确定键）：

| 界面 | 控件 | 进入路径 |
|---|---|---|
| 播放页 | 暂停（初始焦点） | 冷启动/返回播放页自动落此；焦点丢失后任意方向/OK 键经救援网落此 |
| 播放页 | 重唱/伴奏/伴舞/不唱了/去点歌 | 暂停 ←/→ 横移 |
| 播放页 | 顶部中文/EN chips、齿轮 | 控制排 ↑（无队列面板时自然搜索到横幅行）→ ←/→；齿轮 OK 进后台 |
| 播放页 | 队列面板行 | 控制排任一钮 ↑（面板可见时） |
| 播放页 | 行内 现在唱/下一首唱/删除 | 面板行 OK 展开（焦点自动落「现在唱」）→ ←/→ → OK 执行 |
| 播放页 | 面板返回 | Back 两段：先收行内动作回行，再回控制排 |
| 播放页 | 不唱了二次确认弹窗 | 不唱了 OK → 弹窗内移动/确认（Material3 焦点管理）；关闭回不唱了钮 |
| 播放页 | 换歌仪式期间 | 控制排焦点全程存活，不唱了 OK 可打断（经确认弹窗） |
| 浏览页 | 按歌手（初始焦点） | 进页自动落此；救援网同 |
| 浏览页 | 六入口 | ←/→ 横移（LazyRow 随焦滚动） |
| 浏览页 | 齿轮→后台 | 入口行 ↑ 到页首行 → → 齿轮 OK |
| 浏览页 | 筛选 chips（歌曲/歌手、全部/中文/英文、男女不限/男/女、歌手名 chip） | 入口行 ↓ 一行 |
| 浏览页 | 搜索框 | 筛选行 ↓ → OK 弹原生输入框（遥控可打字）；保存后焦点落第一首结果 |
| 浏览页 | 语音钮 | 搜索框 →；OK 起聆听弹窗；有结果→第一首结果，无结果/出错→回语音钮（既有机制） |
| 浏览页 | 歌手列表行 | 列表 ↓ 逐行（随焦滚动）→ OK → 切歌曲列表且焦点落第一首 |
| 浏览页 | 歌曲列表行 | ↓ 逐行 → OK → 电视选伴舞弹窗 |
| 浏览页 | 选伴舞弹窗卡片 | 开在上次所选伴舞（自动获焦）→ ←/→ → OK 点歌；Back 取消；关闭后焦点回原歌曲行 |
| 后台页 | 选文件夹（初始焦点） | 进页自动落此 → OK 开系统文件夹选择器（系统界面、遥控原生可用）→ 选定返回 |
| 后台页 | 重新扫描 | 选文件夹 → |
| 后台页 | 扫光颜色三 chip | ↓ 到颜色行 ←/→ OK 切换 |
| 后台页 | 六个伴舞改名行 | ↓ 逐行 → OK 弹原生改名框（输入+保存） |
| 后台页 | 恢复默认名 / 返回 | ↓ 到底行；恢复 → 确认弹窗；返回或 Back 回来路（播放页/浏览页） |
| 全局 | 焦点救援网 | 任何界面焦点丢失后，第一个方向/OK 键即把焦点送回当前页锚点——不存在「焦点不知在哪」超过一次按键的状态 |

**请用户真机逐面验的路径清单**：冷启动后不摸任何东西直接按方向键（焦点应出现在暂停钮、白框+粉红放大光晕）；控制排六钮横移与 OK；↑ 进队列面板、展开行、三动作、Back 两段回控制排；↑ 到齿轮进后台、选文件夹进出系统选择器、改名框输入保存、颜色切换、返回；去点歌进浏览页（焦点应在「按歌手」）、六入口、筛选、搜索框打字、语音钮、歌手→歌曲、点歌弹窗选伴舞、弹窗取消后焦点回原行；不唱了确认弹窗；仪式中途不唱了打断。**以上均未经 Shield 实机验证**——本侧无 Shield，代码审计 + 结构钉是本版能给的全部保证。

### 二、手机点歌页：搜索框显眼化

用户原话：好几个朋友找不到歌手/歌名输入框。改动（只动手机页）：①搜索栏移到**已点歌单正下方**（与伴舞区拉开，页面顺序见第四节）；②搜索框套 `#searchWrap` 发光框：金色 2px 边 + **呼吸光晕**（`@keyframes searchGlow`，2.4s ease-in-out 无限循环，box-shadow 在 0 0 5px 1px rgba(255,213,79,.30) 与 0 0 18px 7px rgba(255,213,79,.70) 之间平滑起伏，0.42Hz 远低于频闪区间）；系统开了「减少动态」时动画关、留静态柔光；③输入框加大：字号 19px、上下内距 13px（整框高约 50px），左侧 🔍 图标；④占位字改直白双语：中文「输入歌手或歌名（或拼音首字母）」、EN「Enter singer or song title (or pinyin initials)」，随页面语言切换（data-iph 既有机制）。首字联想（SUGGEST 段）、组合筛选（FILTER 段）一字未动。

### 三、手机点歌页：点歌改电视同款弹窗（常驻选伴舞区保留）

用户原话：「选完歌曲之后，马上弹出方框选伴舞，像电视上一样」；并纠正：常驻选伴舞区**别撤掉**（「方便改主意更改」）。最终形态：

- **新点歌流程**：点歌曲行的「点歌」钮或点联想结果 → 立刻弹出选伴舞方框 `#opick`（与既有换伴舞弹窗 `#dpick` 同款遮罩/卡片样式，六位伴舞动图卡）→ 点某位伴舞 = 选定并入队，一步完成；「取消」关闭弹窗、不入队。
- **单一状态、双入口**：每位点歌人只有一个「我当前的伴舞」状态 `myDancer`（既有 per-orderer 记忆：本机 localStorage + 服务器 /api/dancer 记录，队列轮询对账）。常驻区选的是谁，弹窗就默认高亮谁；弹窗里改选，常驻区立即同步重绘为新选择（弹窗 handler 写状态后调 paintDancers），并照旧回写 /api/dancer 作为下次默认。入队快照来源 = 弹窗点选的那一位（/api/order 的 who 参数与服务端冻结逻辑不变，无新端点）。
- **常驻区保留**，页面顺序回到：**已点歌单 → 搜索栏 → 选伴舞 → 筛选 → 歌曲列表**。
- 队列行「点自己的歌换伴舞」（v1.0.56，#dpick）流程与（伴舞：××）显示不动；电视端零改动。

### 四、按钮发光改口径（覆盖 .64 的随底色口径）

用户改定原话：「电视上按钮向外发白光，点中就放大发粉红光」。本版落定（`ui/ControlGlow.kt` + Chip 接线）：

- **常态**：控制排六钮统一发**白光**（`NORMAL_COLOR = Color.White`），不再随按钮底色；光晕层表不变（3/6/10/14dp → 0.20/0.13/0.08/0.045）。
- **高亮态**（遥控焦点落点，或手指按下——Chip 新增 InteractionSource 采集按下态）：按钮**放大一档**（`FOCUS_SCALE = 1.10`，graphicsLayer）+ 光晕转**粉红**（`FOCUS_COLOR = #FF6FA5`）且每层 alpha ×2.0（封顶 0.45）。第一节的焦点指示即此：白框保留，放大+粉红是远距离主指示。
- 画法仍为多层放大轮廓、**不用 blur**（API 30 静默失效前科，钉在）。品牌 logo 的白光晕是另一套实现，未动。
- 说明：已发布的 .64 仍是旧口径（随底色发光）；装上本版即被新口径取代，不另重发 .64。

### 五、二维码适度放大

用户原话：沙发上（约 3–4 米）能扫即可，「不必 2 倍，太大画面就不好看了」。码面 **56dp → 82dp（约 1.46 倍）**，compact **44dp → 60dp**；说明字「扫码点歌」仍在码下方；等待网络占位卡同尺寸（两卡共用同一 qrDp 值，钉：源码中恰两处且一致）；编码位图 220→330px 保清晰。几何复核（新卡宽 88/66dp、高约 101/77dp）：

| 避让对象 | 现行预留 | 新卡占用 | 结论 |
|---|---|---|---|
| 歌词安全带（面板保留带 0.19W+12） | TV ≈194dp / compact ≈164dp | 卡宽 88/66dp | 在带内，不压歌词 |
| 横幅「下一首」文字右端预留 | 114dp / 90dp（+列边距） | 卡左缘距屏右 112/78dp | 文字终点更靠左，清 |
| 浏览/后台内容右预留 qrEndReserve | 112dp / 88dp（+列边距） | 同上 | 清 |
| 队列面板 topPad | 88dp / 70dp（舞台坐标） | 卡底舞台坐标 ≈55/41dp | 清（余量 ≈33/29dp） |

四处均无需改动——本节只有码面尺寸与位图分辨率两行变化。仍钉右上角（根 overlay 的 TopEnd + 24/12dp 边距不变）。

### 六、未动与交付

未动：歌词与扫光、播放器分档、伴舞素材与舞台（含 .64 的光束/光圈/倒影/接触影/星光）、仪式时序、服务端除点歌页外的全部端点与口径、手机页的联想与组合筛选逻辑。

- APK：`MySing-1.0.65.apk`，33,554,229 B，SHA-256 `c951cea8b8f69583fd81e268283a714c5213006f9e20fcec582d6b7bdbc6dac8`，versionCode 65，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测），ZIP 清单 804 文件。
- 单元测试 **517 个，0 失败**（.64 基线 500 之上净增 17：FocusNavigationTest +13（救援逻辑 + 焦点接线钉）、ControlGlowTest +1（白/粉/放大钉）、LanIpTrackerTest +1（二维码尺寸钉）、PhonePageTest 净 +2（搜索发光钉、点歌弹窗钉；顺序钉按最终口径改写、联想点歌钉按新流程改写）；删 test-results 后强制实跑，非缓存）。
- 设备侧待验（除第一节清单外）：手机页——搜索框发光呼吸是否显眼柔和、新顺序、点歌弹窗默认高亮与常驻区同步、取消不入队；电视——按钮常态白光/焦点粉红放大、二维码沙发距离可扫、卡片与横幅/面板无遮挡。

## v1.0.66 — 真电视验收四条（按钮变小拉开/顶部补发光/正在唱发光行/上沿放宽）+ 后台与点歌全流程焦点复查

（2026-11-18。用户装 .65 上真电视后连提四条：「这版好太多了，下方的按钮再小些，间隔再多些」「上方的设置，中英按钮没变色」「正在唱的歌手-歌名字体再大些，做成向外发粉红光，和按钮光一样，前面加上正在唱」「上方间隔也大些」；并问「后台的遥控也可以吗」「点歌的后台也可以遥控吗，因为遥控没点进去，我都没试」——第五件即对后台与电视点歌全流程的逐项复查。设备侧均待真机验收，本章不声称已验。）

### 一、底部按钮更小、间隔更大

Chip 新增 `inControlBar` 尺寸档（仅控制排六钮传入）：字号 13→12sp（compact 12→11sp），横向内边距 12→10dp（compact 8→7dp），纵向 4→3dp——整体小一档，电视距离仍读得清（字号只降 1sp）。控制排 `spacedBy` 8→16dp（compact 6→12dp），恰好两倍。焦点放大 ×1.10 的碰撞账：焦点钮每侧长大 ≈ 钮宽 5%（约 3–4dp），新间隔 16/12dp 的一半是 8/6dp——长大落在间隔内，钮身不碰邻钮；光晕 REACH 14dp 本就画在钮身之后、与邻钮光晕交叠只是两层柔光相加，与 .65 口径一致。紧凑横屏宽度复核：六钮（新内边距）+ 5×12dp 间隔 ≈ 450dp，远小于紧凑内容宽。

### 二、顶部齿轮 + 中英按钮补焦点变色

此前 .64/.65 只有控制排六钮接了发光，横幅行的中英 chips 与齿轮不在内——用户在真电视上看到的正是这个不一致。本版补齐，三者与六钮同口径（`ControlGlow`：常态白光晕，焦点/按下 = 放大 ×1.10 + 粉红光 #FF6FA5、alpha ×2 封顶 0.45、多层轮廓不用 blur）：

- **中英 chips**：Chip 调用加 `glow = true`。当前语言的「选中」信号与焦点信号分工不变且可区分——选中是**金色填充 + 黑字**（Chip 的 selected 背景，halo 代码一字未动），焦点是**放大 + 粉红外晕 + 白框**；一个说「现在是这个语言」，一个说「遥控在这儿」，同钮同时成立也不打架。
- **齿轮 GearButton**：自接同款——新增 InteractionSource 采集按下态，highlighted = 焦点 || 按下；graphicsLayer 按 FOCUS_SCALE 缩放；controlGlow 以圆角半径 = 钮径一半（18/23dp）画圆形轮廓光晕，白→粉同表。齿轮原有的金色焦点圈保留（那是全电视页行/卡片的焦点语言），变的颜色由光晕承担。

### 三、「正在唱」一行加大 + 粉红发光

新组件 `NowSingingLine`（替换原 15sp `soft` 色纯文本）：

- **字号**：15→20sp（compact 12→15sp），字色改白（原 soft 蓝灰配粉红晕会发 mud，白字是按钮「钮面不变、光向外发」的文字对应）。
- **粉红外发光**：新纯数据 `TextGlow`（ControlGlow.kt）——文字自身的分层轮廓：内圈 8 向 @1.2dp、alpha 0.30，外圈 4 向 @2.4dp、alpha 0.13，颜色 = 按钮焦点粉 #FF6FA5；组件把同一行字按表偏移重绘 12 遍垫在正字之下。与按钮同法：分层轮廓、零 blur（API 30 规则）。偏移成镜像对、alpha 分层递减、REACH 2.4dp 均有单测钉。
- **「正在唱」前缀**：点唱歌本就有（NOW_SINGING_LINE 双语模板）；缺的是随机填充歌——旧代码只显示歌名。本版新增双语键 `NOW_SINGING_FILLER`（「正在唱：%1$s」/「Now singing: %1$s」），填充歌也带前缀，行首永远是「正在唱」。
- **长题缩字**：按歌词带自己的拟合律 `LyricFit.scaleFor`（与歌词行同一把尺：TextMeasurer 量自然宽、带宽 = band.widthDp、下限 0.6 倍）缩到带宽内，maxLines = 1——不溢出二维码/面板保留带方向，也不换行挤压歌词；缩到下限仍超长则单行裁切。

### 四、顶部区域间隔加大

- **上沿留白**：播放页根 Column 顶 padding 24→34dp（compact 12→18dp），其余三边不变。整列（横幅行、舞台、控制排）同 Δ 一起下移——所有列内关系（换歌卡距横幅行的位置、面板 topPad 距舞台顶、根层二维码避让）偏移量一字不变；代价只是舞台的弹性高度少 10dp（compact 6dp），人物高度是舞台高分数，肉眼无感。**这是与「换歌卡 5% 位置」钉的取舍说明**：卡的 `screenH * 0.05f` 表达式与其距舞台顶的偏移未动，它距屏幕上沿随横幅行同移 Δ——卡与横幅的相对位置（钉的本意）保持。
- **横幅行 ↔ 正在唱行**：歌词列内、行首上方加 Spacer 8dp（compact 4dp）。
- **正在唱行 ↔ 歌词区**：两者之间加 Spacer 10dp（compact 6dp）。两处 Spacer 都在歌词列内部，舞台盒本身不动——换歌卡、面板 topPad、伴舞几何零影响；LyricsView 是 weight(1f)，只是少这十几 dp 高，窗口行数由其自身布局吸收。

### 五、焦点复查（第二轮）：后台 + 电视点歌全流程逐项

方法同 .65：逐项读代码确认「可聚焦 + 焦点进出路径 + 销毁/关闭后的落点」，结论分三类——**成立**（代码路径完整）、**成立·靠兜底**（路径靠 .65 救援网收尾）、**缺口已修**。本轮新找到并修掉两个缺口，都是 .65 那类「控件点完自己消失」的同族：

**缺口 1 — 浏览页「清除」chip 自我销毁**：该 chip 只在有查询时存在；点它清查询的同一次点击就把自己移出界面树，焦点随之死亡（.65 前的病、本轮才走到这条路径）。修：搜索框新增自己的锚点 `searchFieldRequester`，清除的点击里调 `refocusSearchField()` 把焦点交到左邻的搜索框（点击瞬间它仍在树上，落点即时生效）。

**缺口 2 — 「歌手：X ✕」chip 自我销毁**：清歌手筛选时同理。修：其点击 bump `focusFirstResultTick`，与「输入新查询」共用同一落点——焦点交到歌曲列表第一行（列表刚解除筛选，正是用户要继续看的）；若当时停在歌手列表（无歌曲行可落），落空由救援网收尾（见表内注）。

**后台逐项结论表**：

| # | 路径 | 结论 | 代码依据 |
|---|---|---|---|
| 1 | 齿轮进入后台 | 成立 | GearButton 可聚焦（播放/浏览两页同组件）；AdminScreen 进页 LaunchedEffect 请求锚点（.65 已钉，本轮复核在位） |
| 2 | 选歌库文件夹（系统选择器进出） | 成立 | EntryCard（带 adminInitialRequester）launch OpenDocumentTree；系统活动覆盖期间 AdminScreen 不销毁，返回后焦点主人（该卡）仍在树上；loadLibrary 的重组不换节点。极端情况下窗口焦点往返清掉主人，救援网下一键收尾 |
| 3 | 重新扫描 | 成立 | EntryCard 可聚焦，点击只触发 rescan，焦点不动 |
| 4 | 改伴舞名（输入/保存/取消） | 成立 | AdminDancerRow 可聚焦 → 原生 AlertDialog，show() 后 edit.requestFocus()（Leanback 键盘随之）；保存/取消关闭后窗口焦点回主活动，行主人未销毁、原样恢复；救援网兜底（已钉 requestFocus 与正负按钮接线） |
| 5 | 扫光颜色切换 | 成立 | 三 Chip 可聚焦，selected 金填充与焦点白框/（本版起浏览/播放同款逻辑）分工清楚，点击后焦点留在钮上 |
| 6 | 恢复默认名 | 成立 | EntryCard → Material3 AlertDialog（按钮按构造可聚焦，.65 口径）；确认/取消两出口都只置 confirmRestoreNames=false，卡主人仍在树上，焦点回卡 |
| 7 | 后台返回播放/浏览页 | 成立 | 返回卡与 BackHandler 都走 adminReturnTo；落点由目标页进页锚点接管（播放=暂停钮、浏览=第一入口卡，.65 已钉） |

**电视点歌全流程逐项结论表**：

| # | 路径 | 结论 | 代码依据 |
|---|---|---|---|
| 1 | 「去点歌」进入浏览页 | 成立 | 控制排 GO_ORDER chip 可聚焦；BrowseScreen 进页请求第一入口卡锚点（.65 已钉） |
| 2 | 六个入口卡 | 成立 | EntryCard 可聚焦，LazyRow 内方向键横移随焦滚动 |
| 3 | 语言/筛选子项（全部/中文/英文、男女不限/男/女、歌曲/歌手 tab） | 成立 | 全是共享 Chip，可聚焦、有焦点白框与 selected 金填充 |
| 4 | 搜索框（调键盘输入与确认） | 成立 | SearchField 可聚焦 → 原生 EditText 框（show() 后 requestFocus，遥控打字）；保存走 applyBrowseQuery → focusFirstResultTick → 第一首结果行（本版已钉）；取消关框，焦点回仍在树的 SearchField |
| 5 | 语音搜索钮 | 成立 | VoiceButton 任何状态可聚焦（自带锚点）；拒权/出错/没听清三路都显式 refocusVoiceButton；有结果走 applyBrowseQuery 落第一首。授权说明弹窗（Material3）取消后焦点回钮（钮主人未销毁），救援网兜底 |
| 6 | 歌手列表 → 歌曲列表交接 | 成立 | 点歌手行 bump focusFirstResultTick，重组后焦点落歌曲第一行（.65 已钉）。边界：该歌手在当前查询下零首歌时第一行不存在，落空→救援网回第一入口卡（成立·靠兜底） |
| 7 | 伴舞弹窗（卡片选择与取消的进出） | 成立 | Dialog 开在已存选择（LaunchedEffect 请求其卡焦点）；六卡可聚焦；选定/取消两出口都写 browseRowFocusSongId 并 bump tick，关后焦点回原歌曲行（.65 已钉，本轮复核在位）；原行被筛掉时落空→救援网收尾（成立·靠兜底） |
| 8 | 点完歌的落点 | 成立 | orderFromTv：台上有歌在唱 → 切 PLAYER；台上空 → state 的 onShouldStart 起歌并切 PLAYER。两路都由 PlayerScreen 进页锚点（暂停钮）接管（本版已钉切屏行） |
| 9 | 回到播放页（Back） | 成立 | BrowseScreen BackHandler → PLAYER → 暂停钮锚点 |
| 10 | 队列面板行内三动作 | 成立 | 控制排 ↑ 进第一列行（focusTarget 机器）；OK 展开自动落「现在唱」；→ 横移下一首唱/删除；每动作执行后 focusTarget 落到活行或回控制排；面板中途消失有 LaunchedEffect 清 panelFocused 账；Back 两段（收动作→回行、回行→回控制排）（本版已钉关键接线） |
| 11 | 清除 chip / 歌手 ✕ chip | **缺口已修** | 见上缺口 1、2；接线已钉（FocusNavigationTest.orderingFlowHandoffsAreWired） |

### 六、未动与交付

未动：舞台灯光（.64 光束/光圈/倒影/接触影/星光）、伴舞素材与尺寸、歌词与扫光本体、播放器分档、仪式时序、手机点歌页、服务端全部端点、二维码尺寸与四处避让、队列面板与选舞弹窗的焦点机器本体（只复查未改）。

- APK：`MySing-1.0.66.apk`，33,554,219 B，SHA-256 `dcba5529b94604d313253da8ac1956772e69eea7643dfd63d29c06a741b49596`，versionCode 66，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测），ZIP 清单 804 文件。
- 单元测试 **521 个，0 失败**（.65 基线 517 之上净增 4：ControlGlowTest 改写 1（发光接线钉按 .66 口径：8 chip + 齿轮）+ 新增 1（TextGlow 分层钉）、FocusNavigationTest +2（后台路径钉、点歌交接钉）、StringTablesTest +1（随机歌前缀钉）；删 test-results 后强制实跑，非缓存）。
- 设备侧待验（**未验**）：底部六钮大小与间隔的观感、焦点放大与邻钮光晕在新间隔下是否更清爽；齿轮/中英 chips 的白→粉变色与当前语言金填充是否可区分；「正在唱」行字号与粉红晕的远距离可读性、长歌名缩字；上沿留白与两处新间隔；后台与点歌全流程请按 .65 清单再走一遍，重点补走本轮两条新修路径——浏览页输入查询后点「清除」（焦点应落在搜索框）、点歌手后点「歌手：X ✕」（焦点应落在第一首歌）。

## v1.0.67 — 按钮再小、间隔再大 + 中英合一胶囊（一半一半发光）

（2026-11-18。用户装 .66 上真电视过了一夜，评「几乎完美了」，再提三条：「按钮间距还是太紧」「将按钮再做小一些，太大」「上方中英按钮做成一个形状」，并细化「中英按钮指一半一半发光」。本版只做这三条，其余一概未动；设备侧待真机验收，本章不声称已验。）

### 一、底部按钮再小一档、间隔再大

- **尺寸档二度收紧**：Chip 的 `inControlBar` 档再降一格——字号 12→11sp（compact 11→10sp，跟 .66 的「compact 低一格」惯例），横向内边距 10→8dp（compact 7→6dp），纵向 3→2dp。仅控制排六钮这一档动；普通档（13sp/12dp/4dp）与 compact 档（12sp/8dp/4dp）一字未改，其他页面按钮不受影响。
- **间隔再放**：控制排 `spacedBy` 16→24dp（compact 12→18dp）。焦点放大碰撞账：焦点钮 ×1.10 每侧长大 ≈3dp，新间隔的半宽是 12dp（compact 9dp）——比 .66 的 8/6dp 更宽，钮身不可能碰邻钮，光晕交叠仍只是两层柔光相加。
- **紧凑横屏宽度复核**：六钮按新档估算（最长标签约 4–5 字 × 10sp + 横边距 12dp）单钮约 55–60dp，六钮 + 5×18dp 间隔 ≈ 450dp，与 .66 的估算同量级（钮身省下的约等于间隔多花的），远小于紧凑内容宽，一行放得下。

### 二、中英合一胶囊（一半一半发光）

新组件 `LangPill`（+ 共用半身 `LangHalf`），横幅行原两枚语言 Chip（`Chip("中文", glow=true)` / `Chip("EN", glow=true)`）替换为一次 `LangPill(compact)` 调用。替换点核查：全 App 只有播放页横幅有 UI 语言开关——浏览页的「中文/英文」是歌库筛选 chip（另一个概念）、后台无此开关——故只有这一处；手机点歌页自己的语言切换是另一表面，未动。

- **一个形状**：外层一个胶囊——2dp 描边（soft 45%）+ cardBg 填充 + 2dp 内衬；左右两半（左「中文」、右「EN」）各占一半，中间一条 2dp 同色分隔线。半身外侧圆角 14dp（= 胶囊 16 − 内衬 2）、内侧方角，两半拼成一条连续的胶囊轮廓。
- **一半一半发光**：每半独立可聚焦（遥控左右在两半间移动、进出胶囊的路径与原两 chips 完全同构，焦点锚点与救援网不涉及此处、原样成立）。聚焦/按下的那半走 ControlGlow 同口径——常态白晕、焦点粉红 #FF6FA5 + 放大 ×1.10 + 白框——但光晕贴合**半身自己的形状**：ControlGlow 新增逐角重载 `controlGlow(color, highlighted, topStartDp, topEndDp, bottomEndDp, bottomStartDp)`，每角半径独立、随图层 outset 同步长大（方角的偏移轮廓是 outset 自身的弧，几何如此），Path + 逐角 RoundRect 绘制，图层表与 alpha 律与单角版共用，仍旧零 blur（API 30 规则）。
- **选中与焦点四种组合可区分**（与 .66 分工不变，逐半成立）：当前语言半 = 金填充 + 黑字（selected）；聚焦半 = 粉红晕 + 白框 + 放大（focus）；同半同现 = 金填充 + 粉红晕；皆无 = cardBg 平半。语言状态、持久化、`switchUiLang` 语义一字未动。

### 三、未动与交付

未动：齿轮（.66 自接发光原样）、二维码及其四处避让、正在唱行、上沿留白与两处 Spacer、队列面板与选舞弹窗的焦点机器、浏览/后台全部控件、手机点歌页、播放器分档、伴舞素材与几何、舞台灯光、歌词与扫光、服务端全部端点。

- APK：`MySing-1.0.67.apk`，33,554,225 B，SHA-256 `3bca4d1c2d63efda8b48eeebb1674ac6e912ab1fc2b4f72236a8cbcfa6d1e7db`，versionCode 67，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测），ZIP 清单 804 文件。
- 单元测试 **523 个，0 失败**（.66 基线 521 之上净增 2：ControlGlowTest 新增 `controlBarTierAndSpacingTookTheSecondNotch`（inControlBar 档位 + 排距钉）与 `languagePillIsOneCapsuleWhoseHalvesGlowSeparately`（胶囊单容器/两半接线/逐半发光/金粉分工/逐角重载存在钉）；`glowCoversControlBarBannerChipsAndGear` 改写为 `glowCoversControlBarAndGear`——`glow = true` 仅剩控制排 6 枚、`controlGlow(` 接线点 3 处（Chip/齿轮/胶囊半）；删 test-results 后强制实跑，非缓存）。
- 设备侧待验（**未验**）：沙发距离 + 只用遥控走一遍——底部六钮的大小与 24dp 间隔观感、紧凑横屏一行是否仍从容；胶囊左右移动时两半是否逐半发光（未聚焦半无光）、当前语言的金填充与聚焦的粉红晕在四种组合下是否都分得清；齿轮 ↔ 胶囊 ↔ 舞台之间的焦点进出是否顺。

## v1.0.68 — 按钮形状再缩一档，字号不动

（2026-11-18。用户装 .67 后反馈：「胶囊形状的按钮太大了，其他的按钮的形状也太大了」——播放页所有按钮的**形状**再缩一档。期间用户先说「字体大小变」，随即纠正「字体大小不变，我说错了」——故本版**所有字号一字不动**，只缩形状：内边距、圆角、分隔线、齿轮直径。本章不声称已验，设备侧待真机验收。）

### 一、语言胶囊缩一档

- 胶囊半径 16→13dp；两半外侧圆角 14→11dp（仍是半径 − 2dp 内衬的等式，接缝方角不变）；逐角光晕半径同步 14f→11f。
- 分隔线高 18→14dp（compact 14→10dp）。
- 半身内边距：横向 12→10dp（compact 8→6dp）、纵向 4→3dp。
- **字号不动**：半身字保持 .67 的 13sp（compact 12sp）。行为全不变：两半独立聚焦、选中金填充、焦点粉红 #FF6FA5 晕 + ×1.10 + 白框、常态白晕，四种组合可区分如前。

### 二、底部控制排六钮缩一档（仅形状）

- `inControlBar` 档：横向内边距 8→6dp（compact 6→5dp）、纵向 2→1dp。
- **字号不动**：保持 .67 的 11sp（compact 10sp）。排距**不动**：24dp（compact 18dp）——钮身省下的全变成间隔，焦点 ×1.10 每侧长大 ≈3dp 仍远在 12/9dp 半间隔内。

### 三、齿轮缩一圈

- 圆直径 46→39dp（compact 36→31dp，约 −15%）；**字形不动**：⚙ 保持 24sp（compact 18sp），在 39dp 圆内每侧仍有约 7dp 余量。发光/金环/焦点行为不变。齿轮是共用组件，播放页与浏览页（及后台若有）同尺寸。

### 四、字号不动与贴合复核

字号不变、内边距变小，逐处核过贴合：Compose 的盒按内容定尺寸，内边距不会裁字；标签都是 2–5 字短词且 `maxLines = 1` 硬规则在，控制排钮高约 21dp（11sp 字 + 纵向 2×1dp + 描边）紧凑但不裁；胶囊半身 13sp 字 + 横向 10dp/纵向 3dp 从容；齿轮字形见上。没有任何一档需要为此回退内边距。

### 五、未动与交付

未动：二维码及其四处避让、正在唱行、上沿留白、队列面板与选舞弹窗、浏览/后台其余控件、手机点歌页、播放器分档、伴舞素材与几何、舞台灯光、歌词与扫光、服务端全部端点，以及**全部字号**。

- APK：`MySing-1.0.68.apk`，33,554,229 B，SHA-256 `1e5d0cca6a479417418963948835e5db6f6ed924332f678b8db3cc0da4db00bb`，versionCode 68，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测），ZIP 清单 804 文件。
- 单元测试 **523 个，0 失败**（总数与 .67 持平：ControlGlowTest 的 `controlBarTierAndSpacingTookTheSecondNotch` 改写为 `controlBarTierTookTheThirdNotchAndSpacingHeld`——字号钉改为「保持 .67 值」、内边距/排距钉取新值，并新增齿轮直径钉与字形保持钉；`languagePillIsOneCapsuleWhoseHalvesGlowSeparately` 的半径钉 16→13/14→11，并新增分隔线高、半身内边距钉与字号保持钉；删 test-results 后强制实跑，非缓存）。
- 设备侧待验（**未验**）：沙发距离 + 只用遥控走一遍——缩了一档的胶囊与齿轮在横幅行里是否顺眼、两半发光是否仍逐半分明；底部六钮在字号不变、钮身更小的情况下是否仍好瞄好按、24dp 间隔观感；紧凑横屏一行是否仍从容。

## v1.0.69 — 胶囊拆回两个按钮：圆形、同大

（2026-11-18。用户装 .67/.68 后反馈：「中英文的胶囊形状太怪异了，还是把它分开嘛。中文那边只写中」——胶囊拆回两个独立按钮；随即追加定调：「形状做成一样的圆形」——两钮做成同样大小的圆形。本章不声称已验，设备侧待真机验收。）

### 一、胶囊拆除，两钮独立

- 删除 `LangPill`/`LangHalf`：胶囊容器、分隔线、两半的逐角光晕接线一并退役。横幅行原位改回两个独立 `Chip`（.66 的形态），中间 8dp 间隔；位置与焦点顺序不变（齿轮 → 中 → EN → 横幅余下部分）。
- 中文钮标签只写「中」（用户明示）；英文钮保持「EN」。
- 行为全不变：各自独立聚焦；选中金填充 + 黑字；焦点/按下粉红 #FF6FA5 晕 + ×1.10 + 白框；常态白晕。`switchUiLang` 与持久化不动，手机点歌页自己的语言开关不碰。

### 二、圆形、同大（Chip 新增 circle 档）

- Chip 新增 `circle` 开关：固定直径 32dp（compact 28dp）——胶囊的高度档，不放大；字号不动（标准档 13sp，compact 12sp），「EN」在 32dp 圆内左右各余约 8dp，居中从容。
- 两钮共用同一直径定义（`circleDiameter` 一处），大小由构造相同，不随标签宽窄变；边框与填充同用 `CircleShape`，标签居中；circle 档不吃档位内边距（固定尺寸说了算）。
- 光晕轮廓跟随：`controlGlow` 的 corner 取直径之半，晕影同为正圆。.67 为胶囊两半加的逐角 `controlGlow` 重载随胶囊退役删除（`ControlGlow.kt`，全仓再无调用方）。

### 三、未动与交付

未动：底部控制排六钮及其档位/排距、齿轮、二维码及其四处避让、正在唱行、上沿留白、队列面板与选舞弹窗、浏览/后台其余控件、手机点歌页、播放器分档、伴舞素材与几何、舞台灯光、歌词与扫光、服务端全部端点，以及**全部字号**。

- APK：`MySing-1.0.69.apk`，33,554,220 B，SHA-256 `b477777d7d7627a757a5e148c7c82f8a1b298e7089fd8dee969a111843bd54cc`，versionCode 69，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测），ZIP 清单 804 文件。
- 单元测试 **523 个，0 失败**（删 test-results 后强制实跑，非缓存；总数与 .68 持平：一增一改名净零）。ControlGlowTest：`languagePillIsOneCapsuleWhoseHalvesGlowSeparately` 改写为 `languageButtonsAreTwoSeparateEqualCircles`（胶囊已删、两钮各自独立成 Chip、标签「中」/「EN」、8dp 间隔、共用直径 + CircleShape + 居中 + 晕角半直径诸钉、逐角重载退役钉）；`glowCoversControlBarAndGear` 改名 `glowCoversControlBarBannerAndGear`（`glow = true` 计数 6→8：横幅两钮回归，6 在控制排、2 在横幅；`controlGlow(` 接线点 3→2：Chip 与齿轮）。另注：Chip 的 circle 文档注释两度压缩——FocusNavigationTest 以 4500 字窗口扫 Chip 的 `.focusable()`，注释膨胀会把它顶出窗口（实测偏移 5011→4346），功能零影响，完整设计说明在本章与横幅调用点。
- 设备侧待验（**未验**）：沙发距离 + 只用遥控走一遍——两个圆形语言钮是否顺眼、是否同大如愿、逐个聚焦时粉红发光是否分明、金/粉分工是否仍一眼可辨；紧凑横屏下 28dp 圆在 36dp 横幅行里是否从容；两圆间隔 8dp、焦点 ×1.10 后是否相碰（计算每侧长大 ≈1.6dp，不碰）。

## v1.0.70 — Amy 视频试点：绿幕视频进舞台（切片对拍）

（2026-11-19。用户定调：Amy 的 24 条打包片（同日打包完成，55MB）先进软件做试点，今晚在 Fire HD 10 和 Shield 上实测三件事——弱硬件上硬件解码 + GPU 抠像跑不跑得流畅、抠像在真舞台上干不干净、切片对拍的重音落不落在拍上。本章不声称已验，设备侧待真机验收。）

### 一、打包资产进 App

- `dancers/amy-wide/pack/` 的 24 条 MP4（H.264 704×1104、BT.709/tv、绿幕）+ 24 份重音 JSON + manifest 原样进 `app/src/main/assets/amy_video/`（49 个文件、55MB）。APK 因此从 33.5MB 涨到 90.3MB——Amy 是内置伴舞（其余五位走可安装插件包，既定架构），试点接受这个体积。
- 片子无音轨（ffprobe 实测只有一路视频流）；视频播放器另设一台、音量恒 0，不碰音乐播放器与其音频分档。

### 二、视频层（仅 Amy）

- 新包 `video/`：`AmyVideoFigure`——一台专用 ExoPlayer 硬解 → SurfaceTexture → GLSurfaceView 的色度抠像 shader（按色度距离抠 #0af20a、与亮度无关，带去溢色与软边 smoothstep 0.20–0.34）；表面以 `setZOrderMediaOverlay` + 半透明格式浮在窗口表面之上，抠掉的像素透出底下 Compose 画的舞台。
- 几何与帧系统同位：同一个 figure 框（宽 = 高 × FRAME_ASPECT、BottomCenter）、同一条脚底基线、同一 soloDrop、同一左侧守卫、邀请步进的布局长高照旧；光池与接触阴影是舞台自己的 `spotlightPool` / `contactShadow` 修饰符原样画在表面之下（同一顺序：先光、再脚下暗、再人）；**倒影在同一个 GL pass 里用同一张纹理翻转采样画出**——基线处 alpha = SOLO_REFLECTION_TOP_ALPHA（0.75）、向下线性融化到 0，即 StageFloor 的倒影律在 shader 里的实现；没有第二台播放器、没有第二份解码。
- 闸门 `amyVideoLiveFor`：舞者是 Amy（key = modern）+ 包目录已加载 + 本 session 未回退，三者齐备才走视频。其余五位伴舞、庆祝排、仪式群舞排全部帧路径，行为逐字不变。填充歌的伴舞是默认 Amy，同样走视频。

### 三、切片对拍（BeatSliceScheduler，纯逻辑 + 单测钉死）

- 计划：以片子的重音为界切段，第一重音前留 1 拍 lead-in；每段映射到整数拍（≥1、取最近），段速 = 自然时长 ÷（拍数 × 歌曲拍长），靠增减拍数钳在 [0.7, 1.6]；短于 0.7 拍的段先与邻段粘合（该重音被吸收——半拍不到的手势撑不起一拍）。整趟时长恰为总拍数 × 拍长，每个重音恰落在整拍上；每趟在趟首按歌曲拍格（自位置 0 起的整数倍拍长，与 PoseCycle 同一格）重新对齐，漂移不跨趟累积。
- 播放：单台播放器连续播整片，一个 50ms 同步环按歌曲位置查计划——跨段界只改播放速度，视频位置漂移超 180ms 才 seek 回计划点。暂停即冻结视频（与音乐同冻）；OUTRO_HOLD 段视频定格在当前帧（playing=false），与帧系统的定格律一致；STILL 段换 idle 片。
- 选片：歌曲 BPM ≥100 进快池、其余进慢池，池内按 implied BPM 距离排序；`startSong` 里每首歌轮换一格、永不与上一首同片。拍长随后被实测 BPM 修正时计划自动重算（段速由构造保证仍在钳内）。
- 单测锚点：fast-01 在 127 BPM 下 17 段、18 拍、段速全在钳内、第一重音恰落第 1 拍、locate 在每段起点精确返回该段 clip 起点；20 条舞片 × 50–200 BPM（步进 10）全扫，段速无一出钳、趟长恒为整拍。
- **试点范围外**：半快半慢歌曲的逐段换池（设计已定，排后续版本）；本版一首歌只用一池一片。

### 四、特殊片的落位

- INVITING（前奏邀请）→ invite 片循环；STILL（唱完站立呼吸）→ idle 片循环；仪式 keeper（下一首伴舞是 Amy 时）→ EXITING 用 idle（帧路径的站立 rest 帧对应物）、SOLO_INVITE 用 invite，位置、倒影、0.95 × keeperSoloAlpha 淡入与帧 keeper 完全一致；无人点歌的空舞台 → idle 片站在 solo 位，并按 keeper 的方式发布光池目标给两束追光。
- **鼓掌片（clap）试点不上台**：本舞台的全部鼓掌场面（结尾送行、后奏鼓掌、仪式 CLAPPING）都是五人排的场面，而 Amy 本人就在排首（抱汉娜组合）——solo 位再放一支 Amy 鼓掌视频等于她同台出现两次；帧系统当年正因此让 solo 位在鼓掌时退场，本版不推翻它。clap 的模式与目录接线已在驱动层实现并有单测钉住，上台落位等试点之后再议。五人排保持帧图（试点口径），combo 片同样不上台。

### 五、安全回退与诊断

- 任一视频失败 → `amyVideoFallback` 置位，本 session 余下时间 Amy 全部回帧动画（与音频分档同哲学：降一次、稳住、不反复横跳）：播放器错误（onPlayerError）、首帧 8 秒看门狗未过、跳舞中视频位置冻住而歌曲已推进 ≥1.5 秒（解码卡死判定），三路都汇到这一个开关。包目录加载失败则视频根本不开。
- 诊断行新增 `video=` 字段：`on:<模式>:<片名> x<当前段速>` / `fallback` / `off`，管理页一屏可见——今晚实测时先看这一行就知道视频层活没活、跳的是哪条片。
- 无新权限。StageDressingTest 四个计数钉随新落位修订并逐处附 v1.0.70 附注：soloDropDp 4→8、poolCentreInZoneDp 2→3、SOLO_POOL_ALPHA_SCALE 2→5、SOLO_REFLECTION_TOP_ALPHA 2→5、soloReflectionDepthDp 3→5——每个新落位（播放位/keeper 的视频figure、空舞台）取的都是同一套 solo 几何律，钉住的「同位」不变、只是落位变多。

### 六、未动

其余五位伴舞的帧路径与全部素材、庆祝/后奏五人排、仪式状态机与全部时序、歌词与扫光、队列与点歌排序、手机点歌页、音频分档与增益、控制排与横幅、全部字号与按钮几何、服务端全部端点——逐字未动。

- APK：`MySing-1.0.70.apk`，90,318,841 B，SHA-256 `f09a744d27c3e93b3e44ea2652b3a815d6cb7a964159ece65d96fbe39b64527b`，versionCode 70，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测），ZIP 清单 853 文件（其中 amy_video 资产 49 个、MP4 24 条；DEX 实测含 media3 AssetDataSource 与 video 包，`asset:///` 播放路径齐备）。
- 单元测试 **542 个，0 失败**（523 旧 + 新增 19：BeatSliceSchedulerTest 8、AmyVideoPackTest 5、AmyVideoWiringTest 6；另 StageDressingTest 四钉按上文修订计数，断言总数不变）。测试数据直读 shipped 资产——重打包若丢片/坏片，先在这里红。
- 设备侧待验（**未验**，今晚实测清单）：Fire HD 10 上跳舞全程是否流畅不掉帧（MediaTek 硬解 704×1104 + GL 抠像 + 邀请步进时表面尺寸变化）；Shield 上同样一遍；抠像边缘是否干净（绿边/溢色/头发丝边缘）、深色衣服与裙摆会不会被误抠；倒影是否与帧系统观感一致（强度 0.75 起、融化形状）；切片对拍的主观拍感（快歌慢歌各一首，重音是否踩在拍上、跨段变速是否察觉得到）；暂停/恢复时视频是否同冻同走；沙发距离 + 只用遥控完整走一遍（点歌 → 邀请 → 跳舞 → 唱完 → 仪式 → 下一首，含空舞台 idle）；队列面板/横幅与视频表面重叠处有无穿帮（SurfaceView 浮层与窗口内容的合成边界）；若视频层出问题，诊断行应显示 video=fallback 且 Amy 自动回帧——可观察是否属实。

## v1.0.71 — 试点四修：黑框、接龙、尺寸、卡顿

用户在 Note10+ 上实测 v1.0.70 试点后报了四件事，本版逐件修。**先说清：四件都还没有设备复验，今晚装机看结果。**

### 一、黑框（本版主修）：抠像区是整块黑矩形

- **用户证据**：截图里 Amy 在跳、脚下倒影也在，但她整个身位框是一块实心黑色矩形，舞台、光池、接触阴影全被盖住；画面里没有任何绿色。
- **根因（代码实查，非猜测）**：透明链条其余环节本来就对——RGBA8888 EGL 配置、`PixelFormat.TRANSLUCENT`、清屏 (0,0,0,0)、shader 逐像素写真实 alpha（绿像素 alpha=0，无绿可见说明抠像确实跑了）。坏在唯一一环：`AmyGlView` 用了 `setZOrderMediaOverlay(true)`。该调用把表面放进合成器的 media-overlay 层——在这台 Note10+ 上那一层是硬件 overlay 平面，**合成时不做逐像素 alpha 混合**，于是每个抠掉的像素都按原始 RGB 显示出来，也就是清屏的黑色 → 整块黑矩形。人形与倒影都在表面内部画，所以照常可见，与截图严丝合缝。
- **修复**：改 `setZOrderOnTop(true)`——表面回到普通混合层栈，合成器逐像素按 alpha 与底下的窗口内容（舞台、光池、阴影都是 Compose 画在窗口表面上）混合，这正是本设计需要的层级。（默认 z-order 也不行：表面会落到窗口之后被打洞，洞里的光池/阴影会被洞擦掉。）抠像 shader 的颜色数学、几何、节拍、回退、诊断一律未动。
- **防回归钉**：`AmyVideoWiringTest` 新增透明链整链钉（配置/格式/z-order/清屏/shader alpha 输出逐项在位，并断言 `setZOrderMediaOverlay` 不得再出现在该文件）。

### 二、片段接龙：一首歌不再循环同一支舞

- 试点版一首歌只跳开场选中的一支片，整首循环。改为既定设计：**每趟（pass）结束时换同速度组里的下一支**——`AmyVideoPack.chainNext` 按池顺序轮转、绕回、永不连重；`startSong` 把整池存下（`amyDancePool`）交给 solo 位；换片后新片第一趟照旧在歌曲拍格上起步重同步，段速仍钳 [0.7, 1.6]。3–5 分钟的歌会把整组 10 支轮着跳。邀请/idle/keeper 等特殊片不接龙。

### 三、尺寸：与图片 Amy 的站立高度对齐

- 实测两个数：图片 Amy 站立帧的人物占框高 502/600 = **0.837**；视频里她的站立身高（idle 片，即打包统一的基线身高）占画面高 ≈**0.879**——宽景别片子头顶留白多，所以同框高下视频里的人反而更矮一截。定版系数 `VIDEO_FIGURE_SCALE = 0.837 / 0.879 ≈ 0.952`（常量在 `video/AmyVideoStage.kt`，推导写在注释里，今晚看完可调）。脚底基线锚定不变（按高度差 offset），倒影同单位缩放，光池/接触阴影不缩放（它们按区走）。先前一版拍脑袋的 0.88 已废——那是过缩。
- 附带纠正：试点版把 704×1104 的画面拉进 FRAME_ASPECT（0.78）的框，横向拉伸约 22%；本版框宽改按片子自身宽高比（与图片系统的 Fit 不变形一致）。

### 四、卡顿：重灾区在同步环的 seek

- **设备事实**：卡顿发生在当显示屏的 Note10+（Exynos 9825，性能并不弱），不是只有 Fire 平板。强机也卡，矛头就不在解码算力，而在驱动行为。
- **首要嫌疑（代码实证）**：试点同步环每 50ms 检查一次，视频位置与计划漂移超 180ms 就 `seekTo`。弱/忙解码器上 `currentPosition` 上报粗糙，漂移判定会反复触发——而每次 seek 都是一次解码器 flush + 关键帧搜寻，肉眼就是一顿。**修复：中途 seek 全删**（全文件只剩趟首一处 seek，钉子断言计数=1）；漂移改用**速度微调**收回：出 100ms 死区后段速 ±8% 弯折（约每秒收 80ms，无感），段速写入仍是「变了才写」一处。段界变速照旧只在段界。
- **次要（保留）**：运行时片子从 704×1104 降到 **512×800**（舞台实际显示约 500×800）：解码与纹理上传像素量降到约 47%。资产 24 支共 56.7MB → 26.5MB；`dancers/amy-wide/pack/` 的母版一字未动；重音 JSON 与清单未动（时间与分辨率无关）。编码 H.264 / yuv420p / BT.709 / tv / 24fps 与母版一致。**没有**改走预抠透明视频：VP9-alpha 在 Fire HD 10 上无硬解、CPU 软解只会更卡，shader 实时抠像保留。
- **渲染环顺手清掉的实证浪费**：onDrawFrame 每帧新分配 FloatArray（改为预分配复用）、每帧重查 7 个 shader location（改为建程序时查一次缓存）。
- **未能证实的嫌疑（标注存疑）**：z-on-top 表面在 HWC 里的提升开销；24fps 到屏幕刷新率的 judder；位置轮询带来的 Compose 重组负载（与图片系统共用，非视频独有）。三者都要靠设备侧剖析才能定性，本版不动。
- **今晚待验（重点）**：Note10+ 上跳舞全程是否顺滑——这是本节修改要挣的结论，未验之前不算修好；Fire 与 Shield 各顺带一遍。

### 五、未动

其余五位伴舞帧路径、仪式与时序、歌词扫光、队列/点歌、手机页、音频分档、控制排与横幅、服务端端点——逐字未动。鼓掌片仍不上台（理由同 v1.0.70）。

- APK：`MySing-1.0.71.apk`，60,090,164 B，SHA-256 `d5b69c78ffe7da49977b23b7f4ca581aeff25fa2bd748fecee9d405da5a60cd6`，versionCode 71，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）。
- 单元测试 **546 个，0 失败**（542 + 新增 4：chainNext 轮转 1、透明链钉 1、尺寸钉改写 1、接龙+seek 纪律钉 1；另 steering 钉随 activeClip 改名修订针脚）。
- 设备侧待验（**全部未验**，今晚清单）：① 抠像区透明——舞台、光池、接触阴影应从抠掉处透出，人与倒影照常；② 一首快歌全程跳完，舞蹈应换着跳（诊断行 video= 的片名应随趟变化）；③ 视频 Amy 与图片 Amy 站立高度观感一致、不横向发胖；④ Note10+ 流畅度（主验）、Fire HD 10 与 Shield 各一遍；⑤ 暂停同冻、切歌、仪式、空舞台 idle、沙发距离遥控全程。

## v1.0.72 — 试点三验：先量后修（抠像绿值实测、发布门、片段间尺寸归一）

用户实测 v1.0.71 后报：绿幕整片不透明（诊断行 `video=on:invite`，驱动在跑、无视频错误、无回退），且接龙后尺寸仍忽大忽小。本版纪律：**先逐项实测，再按数字修**，并给抠像加一道发布门，杜绝「像素与抠像数学漂移开却无人知道」。

### 一、实测：出货资产的背景绿到底是什么值

方法：对 24 支资产（512×800）与 pack 母版（704×1104）逐支解帧，取四角+顶部中央块的背景像素中位数，跑 shader 的原版抠像数学（色度距离，键色 #0af20a=(0.039,0.949,0.039)，smoothstep 0.20–0.34）；原生 YUV 三元组另测。

**结论先行：出货前的主假设（.71 降分辨率重编码把绿压偏了）被实测推翻。** 资产与母版的背景 RGB 逐支相差 ≤2 个计数、原生 YUV 三元组逐支相同——降分辨率是纯 YUV→YUV 缩放，绿一格没动。真正的病在生成批次：**这批片子的绿幕根本不是同一种绿**（各批次生成时幕布与编码路径不同），键色距离 d 从 0.009 到 0.289 不等，而 ramp 只兜得住 d≤0.20：

| 片 | 背景 RGB（资产） | d | 中位 alpha | 判定 |
|---|---|---|---|---|
| invite | (16,243,13) | 0.009 | 0.000 | 完美 |
| fast-10 / slow-10 / fast-05 / slow-01 / fast-02 / fast-06 / clap / idle | ≈(0,204,5) | 0.060–0.073 | 0.000 | 好 |
| fast-09 / fast-04 / slow-03 / slow-09 / slow-04 | (0,135–178,1–8) | 0.115–0.172 | 0.000 | 好（余量薄） |
| combo / fast-08 / slow-05 | (24,160,2) / (56,199,51) / (2,141,0) | 0.184 / 0.182 / 0.193 | 0.000 | 临界（slow-05 有 35% 背景像素漏出） |
| fast-03 / slow-07 | (42,182,52) / (0,135,1) | 0.203 / 0.204 | 0.001 / 0.003 | 漏（slow-07 约 4% 像素漏出） |
| slow-06 | (20,141,0) | 0.216 | 0.036 | 漏 |
| slow-02 | (85,194,13) | 0.226 | 0.089 | 漏 |
| fast-07 | (82,189,0) | 0.231 | 0.128 | 漏 |
| slow-08 | (26,149,37) | 0.240 | 0.195 | 漏 |
| **fast-01** | **(120,197,68)** | **0.289** | **0.696** | **整片绿纱** |

人物侧对照：24 支片子的人物像素色度距离 p0.1 全部 ≥0.42、p1 ≥0.44，d<0.34 的人物像素占比 0.0000——**人物与 ramp 之间有 ≥0.08 的安全带，所以修数据、不动 shader**（扩 ramp 到 0.30–0.40 会把安全带吃到 0.04 并让发际边缘发实，得不偿失）。

一句必须写清的边界：用户诊断截图里的 invite 片，实测 d=0.009——在 BT.709 与 BT.601 两种解码假设下 alpha 都是 0.000，**单凭像素值解释不了它在设备上整片绿**。本版能证明的是：出货文件里的每一个背景像素，在 shader 数学下现在都抠得掉（见下修复与发布门），且有 8 支片子此前确实抠不掉、已修。若 .72 装机仍见整片绿，剩余嫌疑只在设备侧表面/纹理通路，不在像素与键值——届时按设备证据另查，本版不预先甩锅也不预先认账。

### 二、修复：把漏的背景在 YUV 原生空间刷成标准绿

工具 `tools/repaint_clip_backgrounds.py`（入库）：对漏的 8 支（fast-01、fast-07、fast-08、slow-02、slow-05、slow-06、slow-07、slow-08），逐帧在原生 yuv420p 上以该片自测背景三元组为心做 (U,V) 距离软掩膜（16 计数内全刷、40 外不碰，smoothstep 羽化），三通道向标准三元组 **(140,64,40)**（= pack 的众数绿，解码 (0,204,5)，d≈0.065）混合，重编码（crf 18、BT.709/tv 标签、faststart）。人物色度距任何幕布 ≥50 计数，掩膜够不着人物。

- 途中实测抓到一个真坑：裸 rawvideo 管道喂编码器时，ffmpeg 的自动缩放器把无元数据的帧当 BT.601 **转换**（实测纯色 (140,64,40) 进、(164,52,33) 出、标签还掉成 unknown）——先前若有类似的哑转换，正是绿值漂移的一类来源。加 `setparams` 声明帧已是 BT.709 后样本级精确（合成纯色片验证：进 (140,64,40) 出 (140,64,40)，三标签齐全）。脚本里已固化并注释。
- 修复后复测：8 支背景全部 RGB (0,203,8)、中位 alpha 0.0000、背景像素 alpha≤0.02 占比 1.0000；帧数与时长逐支不变（230–240 帧原样）；人物完好——人物区 RGB 均值与 git 原件差 ≤1 计数（纯量化噪声），人物高度中位数不变（slow-06 差 0.0012，一帧的框高）。
- pack 母版一字未动；shader 一字未动（键色常量改由 ChromaKeyMath 单一出处供给，值不变，见下）。

### 三、发布门：AmyVideoKeyGateTest（新）

- `video/ChromaKeyMath.kt`：shader 数学的 1:1 JVM 移植（色度公式、0.20–0.34 ramp、键色常量），渲染器原有的 KEY_* 常量改指向它；`AmyVideoWiringTest` 新增钉，断言 GLSL 里的 `smoothstep(0.20, 0.34, d)` 与移植常量同值——门跑的数学与设备跑的数学从此锁死一致。
- 夹具 `app/src/test/resources/amy_key_samples.json` 由 `tools/sample_key_pixels.py` 从**出货资产本身**采样生成：每支片的 SHA-256+大小、64 个背景像素、96 个人物像素（去边掩膜内，确定性采样，可复现）。
- 门的断言（逐支）：① 夹具哈希与出货文件一致——**任何重编码都会先在这里红**，逼着重新采样并面对新数字，不许静默过关；② 背景样本中位 alpha ≤0.02 且 ≥98% 样本 alpha ≤0.02（实测：24 支中位全部 0.0000；slow-07 有 1/64 个样本微漏，0.984，是已知最弱点）；③ 人物样本中位 alpha ≥0.99 且 ≥99% 样本 ≥0.98（实测全部 1.000）。旧 fast-01（中位 alpha 0.70）在此门下必红——这正是它要拦的那类漂移。

### 四、尺寸：片段间归一（逐支实测 → 逐支系数）

实测（打包同款方法：人物掩膜框高、~4 秒中值滤波趋势、趋势中位数，量的是最终资产）：20 支舞片的人物高度从 **0.7025（slow-08）到 0.8812（slow-06），跨度 25.4%**——打包的去趋势只压平了各片**内部**的漂移（绕各自中位数），从未统一**片间**绝对高度；.71 接龙一开，这个跨度就成了换片时的忽大忽小。

修法：每支片的 accents JSON 新增两个字段（`tools/measure_figure_scales.py` 量并写入）：`figure_height`（实测趋势中位数）与 `figure_scale`（= 锚 / figure_height）。锚取 **idle 的 0.8725**——.71 的 VIDEO_FIGURE_SCALE 正是对着 idle 调的，idle 系数因此恰为 1.000、舞台锚点不动。舞片系数：fast-04 1.183、fast-07 1.202、slow-08 1.242 为最大，fast-10 与 slow-06 为 0.991，其余在 1.02–1.16 之间；特殊片同样带系数（invite 1.017、clap 1.064、combo 1.267）。播放侧：`AmyVideoFigure` 的尺寸改 `heightDp × VIDEO_FIGURE_SCALE × activeClip.figureScale`（倒影同单位），换片即换系数。归一后每支的隐含上台高度（height×scale）与锚的偏差 ≤**0.05%**（钉子断言 ≤1%）。片内趋势保持打包原样，未动。

### 五、未动

接龙、seek 纪律、z-order 修复、几何律（基线/光池/阴影/倒影律）、回退与诊断、其余五位伴舞、仪式、歌词、队列、手机页——逐字未动。shader 的 GLSL 文本未动（仅键色常量的出处改为 ChromaKeyMath，数值不变）。

### 六、产物与待验

- APK：`MySing-1.0.72.apk`，58,271,257 B，SHA-256 `fca6b88e5000cb1c6eb30f862e4b594b307e9bb3384ec110c4e11e53cf6433ba`，versionCode 72，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）；APK 内 24 支资产与门夹具哈希逐支一致（解包复核 0 不符）。
- 单元测试 **552 个，0 失败**（546 + 新增 6：发布门 3、片段系数锚定 1、门移植一致钉 1、逐片系数钉 1）。
- 设备侧待验（今晚）：① 透明——尤其请盯此前诊断里的 invite 场景与一支慢歌全程：背景应全透、舞台与光池透出；若仍整片绿，按本章第一节的边界说明，那是设备表面通路问题，把诊断行与场景截图发回另查；② 一首快歌+一首慢歌各唱完：接龙换片时 Amy 身高应无跳变（slow-08/fast-07 是变化最大的两支，重点看）；③ 暂停同冻、切歌、仪式、沙发距离遥控全程照旧一遍。

## v1.0.73 — 换片三件事：figure_scale 审计、乒乓双播放器 + 交叉淡化、轮转穷尽、脚底锚定

用户实测 v1.0.72：绿幕已消失、曲中舞蹈正常——剩下的毛病全在**换片瞬间**：① 换片时闪一下；② 换片时人变大或变小。另有两条追加：③ 接龙开了仍觉重复动作（用户裁定：10 支够一首歌，要的是组内 10 支先轮完一遍再许重复，不扩组、不做段级混剪）；④ 人与倒影在脚下不接（脚下有缝、像浮空）。本版只修换片与脚底，其余试点行为一律不动。

### 一、审计先行：v1.0.72 的 figure_scale 到底有没有到达渲染尺寸

沿数据流逐环查（数据 → 解析 → 驱动/状态 → 可组合尺寸 → GL）：

- **数据与解析**：24 支 accents JSON 全部带 figure_height + figure_scale（舞片系数 0.991–1.242）；parseAccentsJson 两字段都读。✔
- **调用点**：全仓只有一个 DANCE 尺寸调用点（MainActivity solo 处，~2437 行）——keeper（~3621）与 idle 舞台（~2754）只走特殊片、不经舞池；该点把 activeClip.figureScale（与 chainNext 推进的是同一批目录对象）乘进盒子高、宽与倒影深度。✔
- **结论**：系数**没有丢、没有双算**——归一后每支片的隐含上台高度与锚（idle 0.8725）的偏差 ≤0.05%。所以症状②不是系数没生效。
- **但审计挖出真正的结构弱点**：系数是乘在 **Compose 盒子**上的（heightDp × 0.952 × figureScale，随片在 **0.944–1.182 × heightDp** 之间摆动，约 25% 的盒尺寸摆幅）——每次换片，AndroidView 被重新布局、它的 Surface 跟着重建，恰好在观众盯着看的那一瞬；再叠上单播放器的换片加载空档与硬切，尺寸跳变感就是这么来的。
- **修法**：尺寸计算抽成生产代码 `video/AmyVideoSizing.kt`（slotScale / onStageFigureHeight），测试直接跑生产计算而非只钉 JSON：20 支舞片经生产计算的上台高度全部落在锚的 1% 内（新增 AmyVideoSizingTest）。渲染侧改为：Compose 盒子全程**固定**为 scale-1 画布（不再随片改尺寸），系数改在 **GL 绘制内部**按纹理槽施加（见第二节）。画布纵横比由 0.64 放宽到 **0.72**——实测最宽的一支 fast-01：人物横向跨度 0.922 × 系数 1.163 = 1.072，固定画布需留 1.072 以上的横向余量，0.72/0.64 = 1.125 恰好兜住；画布宽 0.952 × 0.72 ≈ 0.685，仍在伴舞区 0.78 的限内。

### 二、换片：乒乓双播放器 + 150ms 交叉淡化（症状①②）

舞曲模式改为两个 ExoPlayer / 两张 SurfaceTexture 乒乓：

- 当前片在前台槽跳它的切片趟时，**下一支**（轮转的 peek）已在后台槽 load、seek 到它那趟的起始段、pause 待命——seek 只发生在看不见的槽上。
- 到趟界（歌曲位置越过趟尾，**或**前台片先到 STATE_ENDED）：若后台已 READY，启动后台片、GL 内以 **150ms 交叉淡化**（CROSSFADE_MS）切过去，前台片 pause；换完 **250ms** 后（淡化已结束、旧纹理不可见）才把旧播放器重载为再下一支。可见播放器在曲中**永不换片**：没有加载空档、没有清屏帧、没有硬切。
- 后台若没就绪（或池里不足 2 支）：前台按试点老行为自循环这一趟——歌不等人。
- 安全网不变：任一播放器出错仍整场回退帧动画；后台有自己的 8 秒 READY 看门狗（超时回退，不许换到黑纹理）；卡帧检查只盯前台，不误伤预加载。特殊片（invite / idle / keeper）保持单播放器老路（槽 0）。

### 三、审计二：重复动作——池没缩，是走法断了（症状③）

- **池资格实测**（把 BeatSliceScheduler.plan 用出货 JSON 复刻跑一遍，并有 JVM 审计测试钉住）：慢池在 BPM 80 / 96、快池在 120 / 140，**可用片数全部 10/10**；各片段速度落在 0.72–1.50，从未顶到 [0.7, 1.6] 钳位。原因：调度器**根本没有资格过滤**——亚 0.7 拍的段先与邻段粘合、再靠整拍数调整吸收速度差。池不缩 → 按用户裁定**不扩组、不加段级混剪**，只修走法。
- **走法完整性追踪，查出两个真缺陷**：(a) **ENDED 竞态**——换片判断挂在同步循环的歌曲位置检查上，但播放器 STATE_ENDED 分支抢先把**同一支片**重 seek 回趟首、从不问 chainNext；视频以最高 1.6× 的段速跑、漂移只靠 ±8% 微调（100ms 死区外），经常先于歌曲位置到达片尾——ENDED 赢下竞态后，同一支片可以一趟接一趟地转。(b) **走法状态住在 figure 内部**（remember(clip.name)）——figure 一旦被重组/重建，整条走法从本歌的首选片重开。
- **修法**：新增 `DanceRotation`（洗牌穷尽轮转：首选先放，其余洗牌；一轮内绝不重复；下一轮提前洗好使 peekNext 恒有定义；轮次接缝处把与刚放完相同的片转开，接缝不重复；池 <2 时 advance 为 no-op）。轮转状态改住 MainActivity 的歌曲状态（amyDanceRotation，startSong 时与池一同建立），figure 从 rotation.current() 初始化——重建的 figure 从轮转中段续走，不再重开。乒乓的换片与预载都问轮转要下一支；ENDED 提前到达时改为换到已预载的下一支（趟界锚点取 max(网格， 当前位置)），不再重 seek 同片。chainNext 保留为无状态兜底。

### 四、脚底锚定：脚与倒影在基线相接（症状④）

- **机制确认**：宽景片的靴子下方留有绿边——脚不在纹理底边上。GL 旧画法把整张纹理铺到人物盒、倒影从盒底（纹理底行）镜像，于是脚悬在基线上方 feetV、倒影里的脚又出现在基线下方 feetV，中间隔着两倍绿边的空当；Compose 的接触阴影画在区基线上，也不在她脚下。
- **实测**（打包同款人物掩膜，逐支取包围盒底行分数的 p95；工具 `tools/measure_feet.py` 入库并写入每支 JSON 的 feet_v）：**0.035（fast-03）到 0.120（slow-08），中位约 0.06**——逐支差 3.4 倍，所以逐支锚定、不取全局值。特殊片同样测了（idle 0.055、invite 0.046）。
- **修法（最小改动）**：GL 采样窗整体上移 feet_v——人物采样 v ∈ [feet_v, feet_v+1]（超出 1 的部分钳到顶行绿幕、抠掉即隐形），脚行恰好落在区基线；倒影从同一脚行镜像（v ∈ [feet_v, feet_v + depth/scale]），脚与倒影在基线相接。采样窗跨度不变 → 人物上台尺寸一分不动，她只是落下来 feet_v × scale 的距离。接触阴影本就在区基线上，锚定后与脚、倒影共线。每槽的 feet 与 scale 成对在四个装载点设置（舞曲入口前/后台、换片后重载、特殊片），接线钉与尺寸测试钉住。

### 五、未动

切片对拍数学、键色与发布门、z-order、盒外几何律（ solo 落位、光池、光束）、回退与诊断格式、其余五位伴舞、仪式、歌词、队列、手机页——未动。诊断行 video= 格式不变。

### 六、产物与待验

- APK：`MySing-1.0.73.apk`，58,271,441 B，SHA-256 `75bf5b17ff6c28a04583bb30fad2497036dc82fa701f8ab4a07f021dc6ee8b78`，versionCode 73，签名证书 SHA-256 `1336ee0a…`（共享 keystore，apksigner 实测）；解包复核：APK 内 24 支 accents JSON 全部带 feet_v（slow-08：figure_scale 1.242、feet_v 0.120，与源数据一致）。
- 单元测试 **557 个，0 失败**（552 + 净增 5：轮转穷尽 2、生产尺寸计算 1、池资格审计 1、脚底数据 1；另接线钉改写/扩充多处：乒乓双播放器、槽内缩放、脚底锚定四装载点）。
- 设备侧待验（今晚）：① 一首歌连换数支片：换片瞬间应无闪、无清屏帧；② 换片时身高应无跳变（slow-08 / fast-07 是系数最大的两支，重点看）；③ 一首长歌跳完：同组 10 支应先轮一遍再重复（诊断行 video= 的片名可对照）；④ 脚与倒影应在脚下相接、不再浮空（慢歌站立段最明显）；⑤ Note10+ 流畅度为主验，暂停同冻、切歌、仪式、沙发距离遥控全程照旧一遍。

## v1.0.74 — 三修：红字不再闪、破折号无空格也认、词曲署名不上台

用户 2026-11-19 晚实测 v1.0.73 后报三件事：①「软件一打开，红字一闪而过的毛病还在」；②「歌词的作曲者、作词者还在」；③ 歌手与歌名之间的破折号「不管有没有空格，都辨认为是歌名」分隔——无空格的文件标题行认不出来，伴舞在前奏就开始跳舞而不是邀请。本版只修这三件，其余一律不动。

### 一、红字横幅：被回退自愈的错误永不显示

- **机制**：CUSTOM 档开机失败 → 错误被记下、档位切到 plain-retry；旧政策是「错误先显示、重试确认在播后才清」——横幅（MainActivity `errorBanner` ← `PlayerController.visibleError`）先亮、几百毫秒后又灭，这一显一清就是用户看到的红字一闪。用户的 Note10+ 上 CUSTOM 档每首必先失败，所以每次开机必闪。
- **新政策**（`ErrorDisplayPolicy` 重写，纯政策、无状态机外改动）：轮询时按当前档位现算——
  - 处于重试档（PLAIN_RETRY / BARE）且播放器已 READY、在播、**位置连续两轮真前进** ⇒ 判定已自愈 ⇒ 错误**永不显示**（不是先显示再撤，是从头不显示）；
  - 处于重试档但迟迟未确认在播：给它把机会用完——累计 **90 轮轮询（≈3 秒）** 仍未定 ⇒ 显示，让真卡住的错误露面；
  - FAILED 终局（回退走完仍失败）⇒ 立即显示且粘性，同旧；CUSTOM 档自身报错（尚无重试可等）⇒ 立即显示，同旧。
- **连带**：`PlayerController` 里描述旧「先显示后清」行为的注释同步改写——那正是被投诉的行为，文档不能再管它叫设计。回退逻辑本身（档位阶梯、粘性降档、诊断）一字未动，只改「错误何时露面」。
- **测试重写**（`ErrorDisplayPolicyTest`）：自愈场景**逐轮**断言从未可见（开机 plain-retry 自愈、BARE 自愈、迟愈卡在第 90 轮前一刻）；READY 但位置不动**不算**愈；满 90 轮未定 ⇒ 可见；FAILED 立即可见且粘性；CUSTOM 立即可见；reset 清空状态。

### 二、破折号解析：第一个连字符、两侧空格可有可无

- **根因**：`LibraryScanner.splitArtistTitle` 的旧回退要求破折号前**无空格**才认裸破折号——「周杰伦- 夜曲」这类单侧空格文件名整串被当歌名、歌手为空；LRC 的标题行于是对不上 `isTitleLine`，`firstSungStartMs` 把标题行当成第一句唱词，前奏邀请被跳过、伴舞直接开跳。
- **改法**：在**第一个** `-` 处切分、两侧 trim；旧回退删除。全仓只有这一处切分文件名（grep 核过：扫描器之外无第二处 `indexOf('-')` 切分）。
- **连带**：`LibraryCache` VERSION `"2"` → `"3"`——缓存里存的是切好的歌手/歌名，旧 v2 缓存若继续命中，冷启动会直接端出旧错切分、根本不重扫；作废 v2 的测试钉住。
- **测试**（`LibraryScannerTest` +5）：用户点名的五个偏差文件名逐一断言——`张宇 -雨一直下`、`罗志祥 -爱疯头`、`周杰伦- 夜曲`、`小虎队- 红蜻蜓`、`王杰 王韵婵- 祈祷`；加正常空格形；歌名内含后续破折号须原样保留（`陈奕迅 - 富士山下 - Live` → 标题 `富士山下 - Live`）；无破折号整串作歌名；扫描层再钉一遍单侧空格文件端到端切分正确。

### 三、词曲署名不上台

- **背景**：1,092 个歌词文件里 744 个还带 词：/曲：/作词：/作曲： 行（文件本身另有清理在修，不是本版的事）；本版在 App 侧兜住：这类行不进舞台歌词列表，电视上就看不到。
- **改法**：`DancerActivity` 新增 `displayLines()`——行文去掉逐字标签后命中 `^(词|曲|作词|作曲|作词人|作曲人)\s*[:：]` 的行整行剔除；`isCreditLine` 的前缀集合同步扩入 作词人/作曲人（署名行本来就不算唱行）。接线点只有一个：MainActivity 全仓唯一的 LRC 装载处 `lyrics = DancerActivity.displayLines(parsed)`——舞台列表、首唱行判定、手机镜像副标题吃到的都是同一份过滤后列表。标题行保留不动，歌词正文一字不改。
- **测试**（`DancerActivityTest` +2）：带 词：/曲：/作词人：/作曲人： 四种署名行的夹具 LRC，过滤后署名行全消失、标题行与正文行保留、首唱行时刻与过滤前一致；五个单侧空格文件名的标题行在过滤后仍被认作标题行、首唱行从第一句正文起算（与第二件联动验证）。

### 四、未动

歌词文件本身、扫光与歌词渲染、播放器档位阶梯与回退行为、视频伴舞全线、仪式、队列面板、手机点歌页——未动。

### 五、产物与待验

- APK：`MySing-1.0.74.apk`，58,271,438 B，SHA-256 `d4e57cfb6108b00ac89ea7c0ace4f2d484a0d158cf848c4510763b67d0fbac40`，versionCode 74 / versionName 1.0.74（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **566 个，0 失败**（557 + 净增 9：ErrorDisplayPolicyTest 重写净 +1、LibraryScannerTest +5、LibraryCacheTest +1、DancerActivityTest +2）。
- 设备侧待验（今晚）：① 开机应无红字闪过（CUSTOM 照常自愈、但不再露面）；若某首真失败，红字应在约 3 秒后出现并粘住不灭；② 放「周杰伦- 夜曲」等单侧空格文件：前奏伴舞应做邀请动作、第一句唱词才开跳；③ 放带词曲署名的歌：台上歌词不再出现 词：/曲： 行，标题行照常显示。

## v1.0.75 — 邀请片换新：闭嘴微笑版（样片过关后装机）

用户 2026-11-19 晚实测报：邀请阶段伴舞的嘴一张一合、却没有声音出来，「感觉很诡异」。旧 invite 片逐帧复核属实：站立段嘴型在做说话口型（约 7.6s 一帧张口见口腔），邀请段本就没有人声，对不上就是诡异。新片（全程闭嘴微笑 → 招手 → 闭眼颔首 → 鞠躬 → 站立微笑）按「样片先行」的规矩先出抠像预览，用户看过点头（「就这条，装进软件」「好看」）后本版才装机。本版只换 invite 一支资产，App 行为一字未动。

### 一、打包（与另外 23 支同一条流水线）

- **源**：`invite-fix/` 的候选 2 拷入 `raw/` 新名 `media-generation-amy-wide-invite-closedmouth-0-12a3aec8-….mp4`；旧 raw invite 原样保留作历史；`pack_pipeline.py` 的 invite 源 glob 改指新文件，manifest 的 `source_file` 如实记新源。
- **流水线结果**：漂移 3.3%（低于 6% 修正门槛，直通不校正）、全速率边缘触碰四边皆 0、240 帧 / 10.0s、重音 7 个（旧片 9 个）；pack 母版 704×1104、BT.709 / tv，1,875,525 B。
- **键色核查（不需要重绘）**：母版背景中位数 RGB (0,204,7)、资产 (0,204,8)——正是 pack 的标准绿；shader 原版抠像数学下背景 alpha 中位数 0.0000、样本全数 ≤0.02。候选片标称的 (0,242,12) 是未标定原片的解码表象，过流水线的 BT.709 标定后落回标准绿——**.72 的 YUV 重绘处理这次没用上**。
- **运行时资产**：704×1104 → 512×800（与 .71 同规格：H.264 / yuv420p / BT.709 / tv / 24fps / crf 18），1,166,227 B（旧 818,351 B）。

### 二、尺寸与脚底（全包同一套量法，量在最终资产上）

- `figure_height` 趋势中位数 **0.9016**（旧 invite 0.8575——新片人物在画幅里站得更高），`figure_scale` **0.968**（锚 = idle 的 0.8725；idle 本次复测仍精确 0.8725、系数 1.000；新 invite 隐含上台高度偏锚 0.03%）。
- `feet_v` **0.037**（旧 0.046）。
- 两个测量工具（`measure_figure_scales.py` / `measure_feet.py`）复跑全包：其余 23 支的 figure_height / figure_scale / feet_v 与已发货值逐字节复现，只有 invite 变——git diff 实证（assets 下只有 invite.mp4 与 invite.accents.json 被改）。

### 三、门禁夹具的一处采样修正（阈值一字未动）

- **现象**：新 invite 人物更高，发顶在 0.75s 与 9.75s 两处擦进采样器的「顶部中央」背景块——重生成的夹具里 64 个背景样本混进 2 个头发像素（alpha 0.075 的发缘抗锯齿混合色、alpha 1.0 的发梢色），背景门槛 62/64 差一票。证据帧亲眼核过：顶部中央块的底行正是她的发顶，背景本身满绿（中位数 alpha 0.0000）。
- **修法**：`tools/sample_key_pixels.py` 的背景池按打包同款 figure mask 剔除人物像素——背景样本按构造只取真背景；头发像素不是背景样本，门禁判的是背景。`AmyVideoKeyGateTest` 的阈值（背景中位数 ≤0.02、≥98% 样本 ≤0.02、人物中位数 ≥0.99、≥99% 样本 ≥0.98）**一字未动**，不是放水。
- **重生成结果**：夹具中只有 invite 的哈希变（新文件本应变）；fast-10、slow-07 的样本列表因池中剔除人物像素而位移（其文件哈希未变、数值仍全过）。全 24 支按门禁数学复算全过：invite 背景中位数 0.0000、63/64 ≤0.02（余下 1 个是 mask 本身判作背景的发缘抗锯齿像素，与 slow-07 的一票先例同格），人物样本 96/96 ≥0.98。

### 四、未动

App 全部行为（播放器、视频乒乓、轮转、抠像 shader、仪式、队列、手机页）、其余 23 支片子及其 JSON、旧 invite 的 raw 源片——未动。pack 旧 invite 母版被新母版替换（该目录本就不进版本库；旧片仍可从 v1.0.74 的 APK 与 raw 源重制）。

### 五、产物与待验

- APK：`MySing-1.0.75.apk`，58,619,292 B，SHA-256 `1eb03ac95b64d8092be442c10ecfe8a6a017e505be093986bddec1644943fdf9`，versionCode 75 / versionName 1.0.75（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。解包复核：APK 内 invite.mp4 与新资产逐字节一致，invite JSON 带 figure_height 0.9016 / figure_scale 0.968 / feet_v 0.037、重音 7 个；视频资产仍 24 支。
- 单元测试 **566 个，0 失败**（与 v1.0.74 同数——本版无新增测试，门禁测试在新 invite 上通过即是本版的验证点）。
- 设备侧待验：放一首前奏较长的歌看邀请段——她应全程闭嘴微笑、招手、鞠躬，不再有说话口型；顺带看邀请段人物大小与跳舞段是否衔接（新系数 0.968）、脚是否贴地（feet_v 0.037）。

## v1.0.76 — 快歌配慢舞修复：测速落地换池 + 检测上限 200 + BPM 缓存版本号

用户实测连报三首：《惊雷》快歌配慢舞、节拍完全不对；Twins《森巴》同样快歌慢舞、「似乎没有快舞动作」；《最炫民族风》在软件里也是慢舞（而离线切片演示曾以 127 BPM 跑快舞片）。离线调查（以他的 MP3 为准、复刻软件估算器 + 独立真值量测，六首抽样）定案两个独立缺陷，本版逐个修：

### 一、主犯：选池时机——首播必慢舞

- **机制**：`startSong` 用开唱瞬间已知的 BPM 选池；未缓存的歌用 `DEFAULT_BPM = 96`，低于快池门槛 `FAST_POOL_MIN_BPM = 100`，**慢池被写死**。后台测速几秒后落地，旧代码只更新 `currentBpm`（节拍网格），全仓只有一个选池赋值点，池子永不重建。他每首只试唱一遍——于是每首首播都是慢舞（抽样实证：《森巴》154、《最炫民族风》127、《小苹果》125 首播全慢、暖缓存重播才进快池）。
- **修法**：测速回调在更新 `currentBpm` 的同一处补上换池：`AmyVideoPack.poolNeedsRebuild`（纯函数，按片名比较「测速隐含的池」与「在用池」，破损包的加宽回退池与自身恒等、永不误触发）为真时重建 `amyDancePool` + `DanceRotation`。新轮转**锚定在旧轮转的 `peekNext()`**——即已为下一接龙边界预载好的那支片：它在边界照常上场（可见播放器从不在一遍中间换片），其后每一支都来自新池。门槛 100 本身位置正确，未动。
- **边界**（如实）：旧池只剩 1 支片的破损包情形没有预载可锚，换池对该首歌不生效（下一首照常正确）；完整包（快慢各 10 支）不受此限。

### 二、次犯：《惊雷》真值 ≈170 被锁成一半

- **机制**：`BeatDetector` 搜索范围 60–160 BPM；170 拍的节拍周期 35.3 帧低于最小滞后 37 帧，真节拍根本不在搜索范围内，只能锁双倍周期 → 85.7，且被缓存永久毒化。离线复刻实证：真值相关性其实是半速的 1.34 倍，上限提到 200 后同规则读出 171.4，普通歌不受影响。
- **修法**：`MAX_BPM 160 → 200`（结尾 `coerceIn` 随常量走，全仓无其他钳制点）；反八度 0.4 门槛一字未动。

### 三、缓存版本号：旧错值自愈

- **机制**：旧缓存是裸数字字符串，无版本标记；85.7 这种错值一旦写入，命中缓存永不复测。
- **修法**：新纯对象 `BpmCacheFormat`，存储形如 `"<estimatorVersion>:<bpm>"`，当前版本 2；`decode` 对裸数字（v1 旧值）、异版本、坏格式一律返回 null = 未缓存 → 重新测速。`Prefs.bpm/setBpm` 改走该格式，其余调用点不变。装上本版后，设备里缓存着 85.7 的《惊雷》第一次播放即作废重测。

### 四、未动

门槛 `FAST_POOL_MIN_BPM = 100`、反八度规则、切片调度、乒乓切换与轮转本体（仅新增锚定用法的文档注记）、抠像、播放器档位、歌词、仪式、手机页——未动。

### 五、产物与待验

- APK：`MySing-1.0.76.apk`，58,619,296 B，SHA-256 `5bb3e22b719e618440e31e07c6e32705d3d48d0bb9b1c069348b224c10af3e63`，versionCode 76 / versionName 1.0.76（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **575 个，0 失败**（566 + 净增 9：BeatDetectorTest +2[170/185 可测出、85/100 不被翻倍]、BpmCacheFormatTest +4[新版往返、裸数字/异版本/坏格式皆读作未缓存]、AmyVideoPackTest +2[换池决策含门槛边界、破损包不误触发]、AmyVideoWiringTest +1[回调换池接线与赋值点计数]）。
- 设备侧待验：① 第一次放《惊雷》——测速落地后（约数秒）应在接龙边界换上快舞，且 BPM 不再是 85.7；② 《森巴》《最炫民族风》首播同理换快池；③ 慢歌（《月亮之上》≈96）首播保持慢舞、不被误换；④ 遥控全程走一遍照旧。

## v1.0.77 — 视频伴舞基础版：全套舞蹈接上定版书挡（canon5 构造落到现有 pack）

**定位（用户定）**：这是**基础版**，不是精修版——在 .76 的 App 上，把 Amy 的视频舞蹈按 2026-11-20 定版的衔接标准接通整条流程（点歌 → 视频伴舞 → 结尾仪式 → 歌曲完整播完）。全套精修重录（REPRO_LOG.md 排队中）、其他伴舞、插件、Fire HD 10 过夜实测**全部不在本版**，见文末清单。

### 一、资产工作：pack-base（新目录 `dancers/amy-wide/pack-base/`，旧 `pack/` 一字未动）

- **书挡拼接**（管线 `dancers/amy-wide/pack_base_pipeline.py`，构造照 REPRO_LOG 的 pack2 设计与 canon5 接头）：定版书挡 = canon5 的 vid2（`hub-sample2/gen/…-a8d8d47e-….mp4`，发量比 0.294），取其第 80–91 帧的已校色缓存（`hub-sample2/work/canon5-cache-vid2/C.npy`）；落选的 vid1 未用。每条舞蹈（快 10 + 慢 10）打包为：[书挡 86、87 纯帧] + [书挡 88–91 × 本体头 4 帧溶接] + 本体（第 4 帧至倒数第 5 帧，原样）+ [本体尾 4 帧 × 书挡 80–83 溶接] + [书挡 84、85 纯帧]。任意两条相接时书挡正好连续播 80→91、播放器切点落在纯书挡段内、纯站姿停留 4 帧（0.167s）、整个慢区 12 帧（0.5s）——与用户验过的 canon5 样片同一接头，只是把接头拆到各条首尾。溶接均为带动势的 4 帧交叉淡化（权重 1/4 步进）。
- **几何对齐**：书挡逐条变换进各条自身站姿几何（量测各条首尾各 12 帧的站姿高/脚底/中心 x；书挡按 stand_h 0.5399 / feet 0.8469 / cx 385.1 以脚底为锚缩放平移，缩放系数 1.32–1.63），其背景用软色度掩膜重刷成该条自身的背景色——拼接帧与本体同色抠像。逐条拼接记录在 `pack-base/splice_log.json`；抽查 fast-01→fast-02 的接头帧条亲眼核对：站姿同大同位、脚踩同一线、溶接影为已知的淡影级。
- **重音**：本体帧 k 落到成品帧 k+2（纯书挡头占 2 帧，溶接不占时），全部重音统一 +2 帧（+0.083s）。逐条核尾：19 条的末重音都在尾溶接之前（余量 1–136 帧）；**fast-07 的末重音（9.875s）落在尾溶接区内 1 帧**——该帧为 50% 溶接帧，重音时刻本身无误、节拍量化不受影响，如实记账不改数据。抽查重验（`pack_pipeline.accent_map` 对成品母带重测）：fast-01 检出 17 个重音与出厂表逐个对上（容差 0.13s 内 0 漏检）；slow-01 出厂 13 个全对上，检出多出的 2 个（0.208s / 10.042s）正落在头/尾溶接区——是溶接动势而非本体，不入表是对的。
- **时长**：每条 +4 帧（+0.167s），240 帧条变 244 帧 / 10.167s；`figure_height / figure_scale / feet_v` 用项目自有工具（`tools/measure_figure_scales.py`、`tools/measure_feet.py`）在最终 512×800 资产上重测写入（待机锚 0.8725 不变，各条 implied 与锚差 ≤0.05%）；feet_v 分布 0.035–0.121 与旧版同族。特殊动作（invite 闭嘴版 / idle / combo / clap）**原样保留**，clap 仍走帧图五人排（不整合 solo 鼓掌，用户试点期定版决定）。
- **母带色彩标签**：拼接母带首编后 primaries/transfer 又被编码器写成 unknown——照 canon 样片的老办法用 h264_metadata 无损补写，复探针 20 条全为 BT.709 三标签 + tv range；运行时资产（512×800，crf 18，与 .71 同规格）一次编对，无需补写。

### 二、抠像门禁：一度红了，修的是数据不是门槛

- 首轮全量测试 575 个挂 4 个，其中门禁（AmyVideoKeyGateTest）报 slow-02 背景不抠（中位 alpha 0.044）。离线用 ChromaKeyMath 的 1:1 数学把 24 条全查了一遍：**漏绿的正是 v1.0.72 的老名单**——fast-01（0.695，与 .72 实测 0.70 吻合）、slow-08（0.222）、fast-07（0.152）、slow-06（0.039）、slow-02（0.044）、slow-05（中位 0 但仅 42/64 采样达标）、slow-07（60/64 压线）。原因查明：.72 的重刷只落在当年的**出厂资产**上，`pack/` 母带从未重刷；本版从母带重拼，等于把未重刷的底子带了回来。
- 修法照 .72 定版路线：`tools/repaint_clip_backgrounds.py` 对上述 7 条**出厂资产**重刷到众数绿（YUV 原生掩膜，帧数/时长不变），再重跑量测与采样。复查：24 条门禁数学全过（背景中位 alpha 0.0000 级、图样全不透明），**门槛一字未动**，夹具由 `tools/sample_key_pixels.py` 如实再生。
- 另外 3 个挂掉的测试都是把旧资产数据钉死的断言，逐个按新数据的实测改钉并注明缘由：AmyVideoPackTest 的时长上限 10.1→10.2（书挡 +4 帧后 240 帧条为 10.167s）；AmyVideoSizingTest 钉 slow-08 的 feetV 0.120→0.121（重编码后 p95 移了一行）；BeatSliceSchedulerTest 中 fast-01 在 127 BPM 的总拍数 18→19（尾巴 0.208s→0.292s，末段由 1.125s 变 1.208s、由 2 拍变 3 拍——切片器逻辑未动，段数仍 17、速度仍在钳内）。

### 三、App 本体

除版本号 76→77 外**零代码改动**：调度器读 accents JSON 的时长/重音/figure 字段，新数据即新行为；选池换池（.76）、乒乓双播放器、仪式流程全部照旧。

### 四、产物与待验

- APK：`MySing-1.0.77.apk`，65,301,338 B，SHA-256 `66737c917f18224b9bd4697a25332cace7603aee93681ddb6aeb3a9c68d11678`，versionCode 77 / versionName 1.0.77（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **575 个，0 失败**（与 .76 同数；本版无新增测试，4 个数据钉按实测更新、门禁夹具再生）。
- 资产体积如实记账：运行时视频资产 25.0MB → 31.7MB（+6.7MB，APK 同步变大）。增量来自新编码的可压缩性（crf 17 母带中转保住了背景颗粒，512×800 crf 18 编码比特花在噪点上；逐条 +5%–80% 不等，fast-08 最大）。功能无影响，若在意体积可后续以打包参数另议——本版不为省体积动质量。
- 设备侧待验（本版的核心验收）：① 点一首歌从头唱完——视频伴舞全程、换片接头是书挡穿过（不停顿、不闪、头/身不跳）、结尾仪式（鼓掌五人排 + 下一首邀请）照常；② 连点多首排队，切歌接头同样是书挡；③ 长前奏歌的邀请仍是闭嘴版；④ Fire HD 10 流畅度（试点遗留项）与遥控全程走一遍照旧。
- **延后清单（不在本版）**：全套精修重录（REPRO_LOG 队列：slow-07 整条重录为第 1 优先——注意本版 slow-07 仍是旧条，合十+鞠躬违规**原样带入基础版**，精修阶段必换）、其余五位伴舞的视频集与插件包、半快半慢歌曲的分段换池、Fire HD 10 过夜实测、旧帧图素材的去留（平板实测通过后再议）。

## v1.0.78 — 开机/开唱黑框修复：首帧门禁（逐槽、逐次加载）

用户实测（Note10+，v1.0.77）：冷开软件时 Amy 的视频区先是一块不透明黑框、约 2 秒后抠像才正常；且不止冷开——**每次点歌开唱也有约 1 秒黑框**。诊断行 `video=on:invite:invite x1.00 · playing=true · sink=plain-retry`（音频错误是已知自愈的那条，无关）。稳态抠像本身没坏：着色器源码、键色常数（ChromaKeyMath #0af20a）、EGL 配置（8,8,8,8）、TRANSLUCENT holder、setZOrderOnTop 与 v1.0.72 逐字一致（.72 已在同一台手机实证抠像干净），抠像门禁对出厂 24 条资产全过。本版不动着色器、不动键色、不动表面配置、不动资产。

### 一、根因（代码实证，非猜测）

- GL 绘制循环对每个启用且槽 alpha > 0 的槽直接 `drawSlot`，`drawSlot` 对该槽的 SurfaceTexture 调 `updateTexImage()` 并采样。播放器冷启动约需 2 秒、每次换曲加载约 1 秒，这段时间纹理里还没有**当前曲目**的帧，采样读到黑 (0,0,0)。
- 黑的色度距键绿约 0.49，远超着色器 0.20–0.34 的斜坡 → alpha 被算成 1 → 整块四边形以不透明黑绘出。第一帧真帧一到，同一套数学立刻把背景抠掉——黑框因此"自己好了"，与设备证据的时长（冷开 ~2s、开唱 ~1s）正好对上播放器的启动/加载耗时。
- 关键细微处（用户点名）：同一 SurfaceTexture 换曲后仍留着上一首的最后一帧，"纹理里有过帧"不等于"新曲的帧已到"——门禁必须**按每次加载重置、只认新曲的首帧**，不能做成"纹理终身闩锁"。

### 二、修法：首帧门禁 SlotFrameGate

- **纯决策**（新文件 `video/SlotFrameGate.kt`）：`alphaFactor(firstFrameUptimeMs, nowMs)`——首帧前恒 0；首帧后 250ms（`APPEAR_FADE_MS`）线性淡入至 1。绘制循环把因子乘进槽 alpha（即喂给着色器 `uGlobalAlpha` 的既有通路），因子为 0 的槽直接不画——黑框窗口里视频层就是不可见的（舞台的池光/接触阴影照常），首帧到达后淡入。
- **关门点 = 全部 4 个加载点**（接线测试按计数钉死 `glView.resetSlotFrameGate(` ×4）：特殊动作单播放器路径（槽 0）、跳舞入场前台（槽 0）、跳舞入场预载（槽 1）、接龙后换预载重载（槽 1−frontSlot）。冷开、每次开唱、模式切换进特殊动作、预载换片，四种情形同规。
- **开门信号 = 双路闩锁**（`compareAndSet`，只认关门后的第一个信号；seek 后回调重发也不会在曲中重启淡入）：① 播放器 `Player.Listener.onRenderedFirstFrame`——播放器与槽固定对应（playerA→槽 0、playerB→槽 1，与 front/preload 角色无关，表面接线本就按播放器固定）；② 纹理的 `setOnFrameAvailableListener`（带纹理身份校验，防 GL 上下文重建时旧纹理已排队的回调误开新纹理的门）。`onSurfaceCreated` 新建纹理时两槽一律从关门开始——上下文重建路径同样覆盖。
- **接龙预载核对**：预载在暂停态 seek 到遍首、其 seek 帧渲染即开门，而边界切换只对 `STATE_READY` 的预载发生——换上台时门早已开，乒乓切换与 150ms 交叉淡化不受影响。帧动画回退行为未动。

### 三、产物与待验

- APK：`MySing-1.0.78.apk`，65,301,343 B，SHA-256 `34599b270cdedca5150be1c9d5ff68d6a5ebdbe7219ab0bf2d0b32a853103e39`，versionCode 78 / versionName 1.0.78（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **580 个，0 失败**（575 + 净增 5：SlotFrameGateTest +4[无帧恒 0、首帧时刻为 0（含时钟回拨）、线性淡入并完成、淡入时长钉 250ms]、AmyVideoWiringTest +1[4 个加载点逐个关门 + onRenderedFirstFrame 接线 + 绘制乘门因子 + 帧可用回调在位]）。
- 设备侧待验（本版的核心验收）：① 冷开软件——Amy 区不再出现黑框，她在首帧到达后 250ms 内淡入；② 连续点几首歌——每次开唱同样无黑框、也不闪上一首的残帧；③ 邀请/待机等特殊动作切换同理；④ 跳舞接龙换片处照旧顺滑（预载门提前已开），遥控全程走一遍照旧。

## v1.0.79 — 首播三缺陷修复：测速翻倍、入场锚点、选池换代（比例资格）+ 拳击舞剔除

用户实测三点（Note10+，v1.0.78）：① 《爱情错觉》首播，46/270s 诊断行 `video=on:dance:slow-07 x1.08 · bpm=200`——屏幕已显示 200，跳的还是慢舞；② 《惊雷》首播同样慢舞；③ 《惊雷》第二遍（测速已缓存 171）从头快舞、完全正常。**缓存路径被设备自己证明是好的，洞只在首播路径。** 本版三处缺陷逐个以代码+实测钉死后才动手，另加用户本日两项裁定（比例选池、拳击舞剔除）。

### 一、缺陷一：测速翻倍——.76 扩围把反八度扫描放进了峰的半程滞后（实测复现）

- 离线独立量测（谱通量自相关，全曲+分窗）：《爱情错觉》**真值 50 BPM**——周期 1.20s 在每个窗口都是最强自相关峰；歌词首唱句 21.79s、每行约 2.36s ≈ 2 拍。《惊雷》真值 ≈171、《月亮之上》≈96、《最炫民族风》≈127、Twins《森巴》≈154。
- 用出厂估计器逐行复刻（TempoAnalyzer 的 RMS 包络 + BeatDetector 原样）：《爱情错觉》复现出 **200.0**（与设备显示逐位一致）——原始峰落在滞后 60（100 BPM，是真周期 120 的一半，而 120 在 60–200 搜索域外），反八度扫描在滞后 30 停下（份额 **0.52** ≥ 0.4 门槛）；《月亮之上》同理读 **193.5**（峰滞后 63、半程滞后 31 份额 **0.44**）。《惊雷》171.4 正确、其余抽查曲目正确。
- 归因：.76 把上限 160→200（最小滞后 37→30）后，扫描范围**新纳入了峰自身的半程滞后**（30–31）；.76 之前的估计器对同两首歌读 100 / 96.8（正确）。即 .76 的扩围在治好《惊雷》半速的同时，给普通慢歌开了一个翻倍口子，池子忠实地服从了错数字——这不是池子的错，是数字的错。
- 修法（两段式扫描，`BeatDetector`）：先在旧范围（滞后 ≥37，即 ≤160 BPM）以旧门槛 0.4 扫描——旧规则救过的歌（交替偏移型，真滞后份额仅 0.46–0.49）全部在这一段落听；旧范围无候选时才看扩围段（滞后 30–36），且门槛抬到 **0.6**：实测两首受害歌的半程份额只有 0.44/0.52，进不来；真 185 BPM 合成列车的真滞后份额 0.63，过得去。复刻全量验证：爱情错觉 200→**100**（真值 50 在估计器 60 下限之外，100 是域内诚实读数）、月亮之上 193.5→**96.8**、惊雷 171.4、民族风 127.7、森巴 153.8、纯列车 60–200 全对、交替偏移 160 仍救回。
- 配套：缓存格式版本 2→**3**（`BpmCacheFormat.ESTIMATOR_VERSION`）——v2 缓存里存着 200/193.5 这类毒值，不升版设备会永远服从旧毒值、新估计器形同虚设。**诚实后果：每首歌在 .79 上都要重测一次**，所以任何一首歌的 .79 首播仍是"默认池起步、测速落地后换池"，第二遍才是干净状态——验收请按《惊雷》在 .78 上的二播方式看二播。

### 二、缺陷二：首播接管——锚点在舞蹈还没入场时让旧池片段领舞（代码实证）

- 诊断行 `bpm=` 读的是 `currentBpm`，它只在两处赋值：开歌（缓存/默认）与测速回调（且紧挨换池块之前、同一守卫内）。《爱情错觉》46s 显示 200 ⇒ 回调**已经跑完且换池已经触发**（缓存 200 可排除：那样开歌就是快池）。所以"换池没触发"是假象，真问题在接管方式。
- 接管时序：测速落地前跳的是默认池；在播的那一遍会在新拍格上重启（`passStartMs` 按拍周期记忆键重算，slow-07 在 0.3s 拍格下一遍 31 拍 ≈ 9.3s），随后是预载的那一遍——即落地后还要约两遍旧池片段才轮到新池。由 46s 仍在 slow-07 反推，本机这次量测落地时刻 ≳27s（**推导界、非直测**：TempoAnalyzer 逐帧解码 60 秒音频，设备耗时未直测，本版未为此加诊断字段）。
- **锚点缺陷（构造实证）**：.76 的换池把旧池的下一条（peek）钉为新轮转的第一条（`DanceRotation(newPool, anchor)` 的 `current()`）。测速通常在前奏期（几秒到几十秒）就落地，此时舞蹈**尚未入场**、peek 根本没被预载——锚定的唯一理由（已加载、边界必播）不成立，结果是新轮转的第一支舞**保证**是旧池片段。修法（`AmyVideoPack.rebuildFirstClip` + 回调接线）：回调按舞台自己的相位算法（同一 positionMs + 歌词输入）判是否还在前奏（INVITING）——前奏期改从新池**新鲜选片**（pickNext）领舞，并同步记账（videoLastClipName/rotation 与开歌选片同规）；舞蹈已入场则保留锚点（预载片段边界必播，按设计不动）。未加载完歌词时相位读作 DANCING，与舞台自身的回退一致。

### 三、选池换代：比例资格取代 100 分界（用户裁定）

- 旧规：`FAST_POOL_MIN_BPM = 100` 硬分快慢两池。新规（`AmyVideoPack.tempoEligible`）：片段能否服务一首歌，只看它在该歌速度下要跳的倍速——歌速 ÷ 片段自身 implied 速度——是否落在切片调度器自己的护栏 **[0.7, 1.6]** 内（与 pickNext 一贯的过滤同一数学）。`dancePool` 改为两组全体过这一条筛；无一合格时才放宽到全部（非剔除）舞蹈片段，破损包照样跳舞。组别标签从此不参与选池。
- 对现包的实测后果（如实记账）：《惊雷》171.4 排除 8 条慢舞（slow-07 倍速 3.5、slow-06 3.2 等）；**slow-05、slow-09 被纳入**——它们的重音实测步伐是 143.9 / 131.0，倍速 1.19 / 1.31 在护栏内，新规按实测步伐判、不按标签判；反过来 fast-04（implied 96）需要 1.79 倍被排除。120 BPM 的歌可从两组共 16 条里轮转；默认 96 的起步集是 12 条中速混合集，不再是"慢池"。《爱情错觉》修正读数恰为 100 的旧顾虑随之消解：100 分界已不存在，它在新规下拿到的是围绕 100 的合格集（慢舞占多数）。

### 四、拳击舞剔除（用户裁定）

- 全套 20 条审计（`dancers/amy-wide/punch-audit/`）结论：fast-07 全程以交替出拳为主、fast-03 后半（≈5.0–9.5s）反复出拳；fast-10 是紧凑小泵、属普通舞蹈，保留。`AmyVideoPack.EXCLUDED_FROM_ROTATION = {"fast-03", "fast-07"}`，在 `dancePool` 唯一计算点统一剔除（合格集与放宽回退都不含），片段本体留在包里、只是永不被选中。可轮转集 20 → **18** 条。

### 五、产物与待验

- APK：`MySing-1.0.79.apk`，65,301,339 B，SHA-256 `923714db9bb00d673c33703b549d2799cd75f78f47661c97e7431d186b6cea71`，versionCode 79 / versionName 1.0.79（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **586 个，0 失败**（580 + 净增 6：BeatDetectorTest +2[细分音符 96 不翻倍、交替偏移 160 救回]、AmyVideoPackTest +4[新规测试 5 个替换旧池测试 3 个：比例合格集与护栏边界、171 排除出界慢舞、拳击剔除全温域、换池决策、放宽不误触发；另 rebuildFirstClip +2：前奏新鲜选片、舞中保留锚点]；BeatSliceSchedulerTest 审计按新规改钉[合格集逐条切片全在护栏内]；BpmCacheFormatTest 与 AmyVideoWiringTest 按新语义改钉[版本 3 往返、v2 毒值读作未缓存；换池接线改钉 rebuildFirstClip 与 dancePool 赋值点计数]；轮转穷尽测试的起始片段 fast-03→fast-02[fast-03 已被剔除]）。
- 设备侧待验（核心是**二播验收法**：缓存升版后每首歌首播都要重测，二播才干净）：① 《惊雷》二播应从头快舞、诊断 bpm≈171；首播则观察测速落地后换池（前奏期落地 → 第一支舞就应是新池片段，不再先跳一支默认池的）；② 《爱情错觉》二播 bpm 应读 ≈100、慢舞为主，不再出现 200；③ 《月亮之上》二播 bpm≈97；④ 任何歌都不应再出现 fast-03 / fast-07；⑤ 120 上下的歌（如《最炫民族风》127）应能看到快慢两组片段混跳；⑥ 遥控全程走一遍照旧。
- 备案未改：测速在设备上的实际耗时未直测（46s 反推 ≳27s 只是下界推导）；舞中换池的锚点与"在播一遍按新拍格重启"按设计保留；slow-05 / slow-09 的 implied 步伐与其慢组标签不符是包数据事实，本版按用户新规的实测口径处理，若要按标签再剔除请用户另行裁定。

## v1.0.80 — 统一 pack2 集成：全套短发世代（canon6）舞者视频入包 + Macarena 节拍网格 2× 修复

- 资产替换：`app/src/main/assets/amy_video/` 整套换成 `dancers/amy-wide/pack2/` 的定版产物——24 条 MP4 + 24 份 accents JSON + manifest.json，共 49 个文件、14,326,582 B（旧包约 31.7 MB，APK 因此明显变小）。构成按用户 2026-11-21 定版：快舞 15（fast-01…15）+ 慢舞 5（slow-01/02/03/04/07）+ 特殊条 4（idle/invite/clap/combo）；旧包的 slow-05/06/08/09/10 退出，快舞 11–15 新增。每条均为 canon6 短发世代：canon6-short 书挡溶接（首帧=末帧=C86）、统一合成几何（脚基线 0.95H、feet_v 全员 0.05）、figure_height × figure_scale 乘积全员精确等于冻结舞台锚 0.6338（快舞宽幅合成 0.56 × 1.1318，慢舞/特殊条 ≈0.635 × ≈0.998）。逐文件 SHA-256 与 pack2 源逐一比对，49/49 一致（pack2 manifest 本身不带逐文件哈希字段，完整性以源/目标直比为准）。出货文件本身复验背景绿：重跑 `tools/sample_key_pixels.py` 后 24 条 bg 中位 RGB 全在模态绿家族 (0, 201–205, 2–24)——.72/.77 的「重涂只落出货文件、母带未改」教训这次反过来核：母带即出货源，同一批字节两头都绿。
- 键控门 fixture 按新资产重新生成（`amy_key_samples.json`，逐条 SHA-256 + 背景/人物采样，门槛未动：bg 中位 alpha ≤0.02 且 ≥98% 采样 ≤0.02、人物中位 ≥0.99 且 ≥99% ≥0.98），门测试通过。
- **Macarena（fast-15）资格修复（实测）**：新条的原始检测只抓到强帧差峰——8 个重音、中位间隔 0.958s、implied 62.6 BPM。按 .79 的比例资格（歌曲 BPM ÷ 条 implied ∈ [0.7, 1.6]）实测：它只对 ≤100 BPM 的歌有资格（60–180 区间内仅 60–100），在它天然的 ~125 BPM 家里（旧条读数 130.9）反而被剔除——120/140 的池里都没有它。细扫（3 帧平滑、0.18×p99）在强峰之间证实有真实的 ~0.5s 动作峰。修法（数据修复、非改门槛）：重音网格 2× 稠密化——每对相邻强峰插入中点，15 个重音、中位间隔 0.479s、implied 重算为 **125.3 BPM**（公式与管线同一 median-interval 口径；pack2 的 accents JSON 与 manifest 同步更新，method 字段如实记录）。修复后实测：资格窗口 88–180 BPM（理论 87.7–200.4）；120 池 16→17 条（fast-15 入池）、171.4 池 11→12 条、80 池 10→9 条（不再靠误读去陪慢歌）；调度器全包扫描（20 条舞者 × 50–200 BPM）修复前后均无一速出界。
- 数据钉子按新包实测更新（理由均写在测试原地，门槛与规则逻辑未动）：AmyVideoPackTest——组构成 10快/10慢 → 15快/5慢；锚定义由「idle 本人（scale 恰 1.0）」改为冻结常数 0.6338（pack2 wave-52 口径，idle 自带 0.9981）；120 池 16 → 17 条且 slow-07（新读 131.0）改为在池、slow-03（72.0）出池；171.4 钉子重写（出池 slow-01/03/04，在池 slow-02 160.0、slow-07 131.0、fast-04 120.0、fast-15 125.3）；时长下限改含等号（clap 尾切后恰 9.0s/216f）。AmyVideoSizingTest——idle slotScale 钉子 1.0 → 0.9981；极值记录对 slow-08/slow-06 → fast-01（1.1318×）/slow-01（0.9962×）；feetV 钉子由旧包离散值（0.121/0.035）改为全员 0.05 均一。BeatSliceSchedulerTest——fast-01@127 由 17 段/19 拍 → 18 段/20 拍（18 重音、2.0s 前 0.25s 段前向粘合、两段各 2 拍）；fast-01@50 粘合段数钉为实测 9。主源码仅改 AmyVideoPack 类头注释的包构成描述（fast ×15 / slow ×5），无行为改动；UI、帧动画回退、播放器三级阶梯、仪式流程一律未动。
- 如实备案（未在本版处理）：.79 的 EXCLUDED_FROM_ROTATION = {fast-03, fast-07} 是按旧条「打拳」内容的用户裁定，代码未动——pack2 的 fast-03（耸肩律动）/fast-07（踩步律动）已是无拳重拍版，但仍被该名单挡在轮换之外（在包、永不被选）。是否解除对新条的剔除，待用户裁定，本版不擅自更改。
- APK：`MySing-1.0.80.apk`，47,877,662 B，SHA-256 `1caee2ddfd812fc257512960211a0247b85981082aa9b15b3e9c2b90bb787edf`，versionCode 80 / versionName 1.0.80（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（与共享 keystore 一致）。
- 单元测试 **586 个，0 失败**（与 .79 同数：本版无新增测试，数据钉子原地更新）。
- 设备侧待验：① 全程唱一遍——20 条新舞轮换走全、衔接处书挡穿过不停留、发型在衔接处不闪变（短发书挡对短发本体）；② Macarena 在 ~125 BPM 的歌里应能被选上（如《最炫民族风》127）；③ 《惊雷》二播快舞、选池比例行为沿 .79 清单复核；④ 邀请（新闭嘴短发版）闭唇全程、idle 站立无嘟嘴；⑤ 沙发距离遥控全程；⑥ Fire HD 10 流畅度（整晚测试仍欠）。

## v1.0.81 — 解除 fast-03 / fast-07 轮换剔除（用户裁定 2026-11-24）

- 唯一改动：`AmyVideoPack.EXCLUDED_FROM_ROTATION` 由 `{"fast-03", "fast-07"}` 改为空集（机制保留，常量注释改记裁定来历）。.79 的剔除是针对旧条的打拳内容；pack2 重拍版（fast-03 耸肩律动、fast-07 踩步律动）已无拳、随 v1.0.80 入包，用户 2026-11-24 裁定「解除剔除，两条新舞进轮换」。可轮转集 18 → **20** 条。UI、资产、播放器、仪式一律未动。
- 测试改钉（理由写在测试原地）：旧「打拳条全温域永不入池」测试替换为「重拍条回归轮换」测试（名单为空、131 BPM 池含 fast-03 与 fast-07、仅两条组成的包也有池）；120 BPM 池 17 → **19** 条（fast-03 implied 131.0、fast-07 implied 130.7，倍速 0.916/0.918 均在护栏内；仍只有 slow-03 72.0 出池）；放宽池 18 → **20** 条。
- 池扫描复核（按出货 accents 数据复算 `tempoEligible` + `dancePool`）：96 BPM 池 18 条、120 池 19 条、131 池 19 条、171.4 池 14 条——fast-03、fast-07 在各池均在；300 BPM 放宽池为全 20 条。
- APK：`MySing-1.0.81.apk`，47,877,665 B，SHA-256 `c0cac257e7ff0248c2f5ceddb93dbb22d0eab91d413825240fcb1999056ddabc`，versionCode 81 / versionName 1.0.81（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **586 个，0 失败**（与 .80 同数：测试原地改钉，无净增减）。
- 设备侧待验：唱几首 120–131 BPM 上下的歌，应能看到 fast-03（耸肩律动）与 fast-07（踩步律动）进入轮换；其余沿 .80 清单（全程唱一遍、Macarena 在 ~125 BPM 被选上、遥控全程、Fire HD 10 整晚流畅度仍欠）。

## v1.0.82 — 全套舞蹈条硬接重拼（用户裁定 2026-11-26，REPRO_LOG WAVE 54）

- 唯一改动：20 条舞蹈条（fast-01…15、slow-01/02/03/04/07）的书挡拼接由溶接构造改为**硬接构造**——[C86 C87 纯][正文全幅][C85 C86 纯]，全程无溶接帧。起因：用户 2026-11-26 指出衔接处卡顿/闪，抽帧亲验旧尾溶接有腿部重影；A/B 对照后用户裁定「B 版可以，全套按硬接重拼」。特殊条（idle/invite/clap/combo）无书挡拼接，**字节未动**（md5 逐一复核）；UI、播放器（含其 150ms 交叉淡化）、仪式一律未动。
- 帧数逐条不变（244f；slow-02 220f）；首=末同一性 20/20 复验通过（max 31–38、mean 0.296–0.363，对照真邻帧 max 114–153，编码噪声量级）。衔接实测（新成品 fast-01→02→03 链）：每衔接静区 3–4 帧 ≈125–167ms（旧构造 12f ≈500ms），溶接重影为零，窗口内最大亮度步进 ≤0.89 灰阶（无闪光尖峰）；正文入口一帧姿态步进 6.10/6.47，与用户已批准的 B 样同量级。
- 重音：帧索引证明正文在新旧构造中同索引（溶接 4 帧与正文首尾 4 帧同槽），**零位移、无需平移**；管线在成品上重测，峰位正文区逐毫秒一致，差异仅落在原溶接区（被压低的真峰登记、溶接伪峰消失），个别条计数 ±1–2、BPM 小幅随之（最大 fast-03 131.0→143.9、slow-07 131.0→120.0；测试温域内池成员不变，无测试改钉）。fast-15 例外：新文件重测原始 8 峰与旧文件逐值全等，v1.0.80 的 2× 稠密网格（15 峰 @125.3）原样结转，method 已注明。slow-01 站姿测高微移（0.6362→0.6375、scale 0.9962→0.9942、乘积仍 0.6338），测试注释同步订正（仅注释）。
- 资产：pack2 24 条 13,923,320 B（.80 为 14,264,292）；key 控门夹具已按新出货资产重采样（阈值未动）。
- APK：`MySing-1.0.82.apk`，47,539,210 B，SHA-256 `12ed23646462f5c5d90b3c05f64723c8e109c4f42d2e3ab8050678e37d36161b`，versionCode 82 / versionName 1.0.82（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **586 个，0 失败**（与 .81 同数；无数据改钉，仅 slow-01 注释订正）。
- 设备侧待验：连唱多首、舞蹈条衔接处应只剩约 0.15 秒的站姿停顿、无重影无闪；其余沿 .81 清单（.79 二播选池亲验、Fire HD 10 整晚流畅度仍欠）。

## v1.0.83 — 书挡换头 + 本体静态修剪（用户处方 2026-11-27，REPRO_LOG WAVE 55）

- 两处改动，都只动 20 条舞蹈条资产（特殊条 idle/invite/clap/combo 字节未动、md5 与 .82 逐一相同；UI、播放器、仪式未动）：
  1. **头部移植**（用户逐帧看 fast-01 帧图后定位「头3帧头发被抠空、一开始头部就会闪一下」，处方「将后面正常的头部移到前3帧，身体别动」）：量测机理——书挡 canon6 是贴顺簇头发（亲验 ROI 发量约 6,940 px），各条本体开场站姿头是蓬开簇（约 8,100 px），衔接第 1→2 帧发量一帧跳 +13~+21%（fast-14 反向 −17%）。修法：把每条**第一个正文帧的头**以羽化遮罩（融合边界在颈/领口线、按列延伸至两头发梢较低者）合成到该条 4 张书挡帧（0、1、N-2、N-1）上；第 0 与第 N-1 帧共用同一 alpha 保首=末同一性。成品实测：开头步进 **−1.6~+2.0%（20/20 ≤3%）**；遮罩以下像素编码前逐位零差 20/20；首=末 max 34–48 / mean 0.32–0.41（编码噪声量级）。
  2. **静态修剪**（用户追加 07:45「连接处太长，感觉每做完一个动作，都会停下来一下」）：逐条以人物区帧差标定（"静" = 低于该条本体中位帧差 25%），头部导入剪至运动 onset 前留 1 张站姿帧、尾部沉降剪至运动结束后留 2 张，运动帧不剪。实测尾部沉降长达 17~39 帧（约 0.7~1.6s 低速归位）为感知主体。帧数 244 → **205~244**（slow-02 220→217；fast-04 首尾均在动、0 修剪）；重音按头剪量平移、**丢弃 20/20 为零**，管线重测验证对齐（fast-15 为 v1.0.80 稠密网格结转的已知例外）。链式衔接静区关（fast-01→02→03 抠像合成舞台底、同定义）：每衔接感知静区 **4 帧（.82）→ 2 帧（.83）**，关口 ≤8。
- 如实记：尾巴步进（本体末帧→尾书挡）在最终口径下 17 条 >10%（最大 fast-08 +40.3%）——开头步进被消除后，步进集中到各条收尾（本体收尾发量小于开场是生成通性；换头保首=末同一性必然如此）。逐条记录在 pack2 manifest 的 head_transplant 字段；是否再处理尾巴待用户裁定。
- 测试改钉（均为修剪的直接后果、理由已就地注释）：AmyVideoPackTest 时长下限 9.0→8.5s（最短 slow-07 205f = 8.542s）；BeatSliceSchedulerTest fast-01@127：总拍数 20→19（尾剪使收尾段由 2 拍变 1 拍）、lead-in 起点断言改为钳制值 0.0（首重音移至 0.458s、不足一个 127 BPM 拍，plan() 文档化钳制；首重音仍精确落在第 1 拍）。key 控门夹具已按新出货资产重采样（阈值未动）。
- 资产：pack2 24 条 12,680,562 B（.82 为 13,923,320）。
- APK：`MySing-1.0.83.apk`，46,297,824 B，SHA-256 `eb1372842595005e26ddf91a6a788c2504327a10bdf87fcbe9782c5173142ffa`，versionCode 83 / versionName 1.0.83（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **586 个，0 失败**。
- 设备侧待验：连唱多首——每条开头头部不应再闪（发量步进已量至 ≤2%）；衔接停顿应明显变短（静区 2 帧 + 体内沉降已剪）；尾巴处若仍觉发量跳（17 条尾步进 >10%），是已记录的已知项、等用户裁定。其余沿 .82 清单（二播选池亲验、Fire HD 10 整晚流畅度仍欠）。

## v1.0.84 — 尾部移植 + 全套边缘去绿修复 + 书挡首尾复原（用户逐轮看样裁定 2026-11-27，REPRO_LOG WAVES 56–64）

- 改动分三层，全部只动视频资产（特殊条在边缘修复层一并处理，见下；代码与 .84 暂缓版同为 commit `60d1570` 的尾部移植基线，无新增代码改动）：
  1. **尾部移植（WAVE 56）**：.83 头部移植把发量步进搬到尾巴（本体末帧→尾书挡 +10.4~+40.3%、17/20 条 >10%），用户裁定「也修复下」。同一源头（每条第 2 帧）、同一切行、同一遮罩，合成到本体保留的尾部站姿帧（每条 1~2 张）；运动帧不碰、书挡不改。实测：尾巴步进 20/20 由 +2.1~+40.3% 降至 **−0.8~+0.9%**；开头步进不变（−1.6~+2.0%）；遮罩以下逐位零差 20/20。残余发量差落在归位帧对（最后运动帧→第一张站姿帧），藏在普通舞蹈量级的整姿态转换里（全图帧差为本体中位的 0.61~1.77 倍）。
  2. **边缘去绿修复（WAVES 57–63，用户逐轮看样、五轮样片收敛）**：用户在 .83 真机上定位抠像缺陷——「头发被抠掉后，背景黑色透了出来，你从来没改过」。亲验坐实：原片头发完整，但发缘像素被绿幕污染、落进着色器色度斜坡（距离 0.20–0.34）被部分抠除，黑舞台透出成缺口＋一圈绿边；既有 key 控门只抽检内部像素，从未审过边缘。修复构造（fast-01 样片五轮、用户逐轮裁定后全套 24 条统一施工）：一代 = `edge_decontam_r2`（边缘带对键绿真反混合，深咬口 donor 填补）→ `hair_fringe_solidify`（发缘实心化）→ `interior_decontam_r3`（头发内部透绿去污染、保自身亮度）→ `hair_tint_repaint_r4`（残余淡绿按用户裁定「将淡绿改成头发一样的颜色」——取局部干净发色度、保自身亮度）；二代 = `outline_speck_repair_r5`（轮廓绿点：主轮廓 donor 填补、孤立发梢推纯键绿），二代编码 **crf 14**（用户已接受约 2× 体积）。WAVE 63 追加槽带修复（仅 6 条命名缺陷条：fast-01 末帧两耳旁天生浅色发段在合成域读作绿——raw 域全干净、合成域暖度 q 判读；combo 长发右缘、fast-03 手臂线、slow-03/fast-14/slow-02 腿缝簇，同波处理）。
  3. **书挡首尾复原（WAVE 64，用户裁定「把首帧盖回尾帧，修好再发」）**：边缘修复的两代编码把首尾书挡（同为 C86）的轮廓像素掷出不同结果，first=last 像素同一性破（max 212–245、超真邻帧对照）——样片阶段未量此指标，stage 1 如实上报后用户裁定修复。每条末帧像素 := 第 0 帧（编码前）、crf 14 重编码。实测 20/20：first=last **max 29–52 / mean 0.26–0.39**，逐条低于自家 f0–f1 对照（155–204），回到编码噪声量级；开头/尾巴步进移动 ≤0.4pp；帧数、重音未动（accents md5 前后一致 20/20）。
- 全套审计终态（24 条，抽帧口径与样片一致）：被抠像素（每 8 帧合计）逐条由 6,204~14,847 降至 **116~302**（fast-01 8,109→138，与样片分毫不差——全套构造即样片构造）；绿边量逐条由 +6.6~+11.8 转至 **−10.1~−13.6**（低于舞台底色本身）；皮肤处理像素全套为 0。帧数、重音（md5）逐条未动；512×800、BT.709/tv 24/24。
- 如实记残余：① 轮廓 ≥3px 绿簇计数未达字面零——二代编码的色度块下限（零处理重编码对照实验自证：什么都不改、原样重压一遍也会在新生位置冒出同量级残余），命名缺陷簇（用户逐轮指认的每一处）已全灭；② WAVE 63 关口未达项沿其日志：fast-01 f224 区终态余 18px（480→18、位于发/幕边界编码噪声层、4× 特写带已不可见）、combo 发缘余小簇 2–5 个/帧（长发梢 4:2:0 渗色下限、两代重涂实测不收敛）；③ 倒数第二帧对（C87 对 C85，本为两个不同源帧）max 208–242，不在首=末同一性范围。
- 资产：pack2 24 条 **28,875,465 B**（.83 为 12,680,562；增量 = crf 14 二代编码，用户批准样片时已接受）；key 控门夹具已按新出货资产重采样（阈值未动，24 条 bg 中位仍在模态绿家族）。**无测试改钉**（时长、重音、选池数据全部未动，夹具重采样为既定机制）。
- APK：`MySing-1.0.84.apk`，62,505,903 B，SHA-256 `3838d94d745eed84305823131f32d0983312641ea9ba14664aadc43cea7ad8ff`，versionCode 84 / versionName 1.0.84（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **586 个，0 失败**。
- 设备侧待验：连唱多首——开头/收尾头发不闪不跳、衔接停顿短（沿 .83）；**本版重点亲验头发边缘**：黑舞台上发缘应无缺口、无绿边、头发内部无透绿（用户逐轮指认的四类缺陷均已按其看样标准修复，最终以真机眼睛为准）；其余沿 .83 清单（二播选池亲验、Fire HD 10 整晚流畅度仍欠）。

## v1.0.85 — invite/idle 开头耳侧黑槽修复（整头移植，用户逐轮看样裁定 2026-11-27，REPRO_LOG WAVES 65–68）

- 纯资产版（代码零改动）：仅 invite、idle 两条特殊条换新，其余 22 条与 .84 出货文件逐一相同。起因：.84 装机后用户指出 invite 第一帧头发两侧发绿、整个头变大（「第一幅就是」「你从来没改过」）——specials 不拼书挡，开头几帧是生成片自己的站姿：发量偏大、耳侧有一条透绿的缝，抠像后在黑舞台上读作黑槽。
- **idle（WAVE 67）**：耳侧通道几何定位坐实——缝在 f0–f36 整段短发开头（左右 x188–195 / x304–311、y314–345），f37 起换成长发落定发形后缝自灭。以 idle **自己的 f40**（首个干净落定正脸帧）整头移植（wave-55 构造）覆盖 **f0–f39**，落点恰在源帧：边界 head_diff f39→f40 由 10.72 降至 **0.29**；耳侧通道 f0–f39 全 **0**。代价如实：开头段的脸是 f40 的脸（微张笑，原为闭嘴笑），整头移植的构造性结果，用户看样已接受。
- **invite（WAVE 68）**：用户以截图指定目标发形、继而点名移植源——「不用找，就是你发我的第3帧」：三联图第 3 格 = **invite 自己的 f8**。基底回到 pre-67 原片（wave-65/66 修剪不带入），整头移植 f8 覆盖 **f0–f7**（开头向 f8 单调收敛的落定全段），落点即源帧本人：边界 f7→f8 发量步进 **+1.25%**、head_diff 10.65→**0.42**，无涨出；耳侧通道 f0–f7 全 **0**；发宽全程 128。代价如实：f0–f7 的脸是 f8 的脸（用户点名的正是这一整帧）。
- **如实记两课**：① WAVE 65/66 的度量错位——前两轮按用户处方修 invite f0–f5（后及 idle 开头），计数指标（头发区绿簇数）确有下降（20→4），但用户截图坐实黑槽纹丝未动（「你别这样，根本没修」）：那条缝是 raw 域的幕布绿（抠像后读作黑、绿溢出量低），且落在旧几何口径判为发廓之外的区域——计数器改善的是另一批像素。教训入档：缺陷判定必须落在合成域、按用户指认的几何位置量，计数下降不等于缺陷消除。② WAVE 67 的 invite 只换发版失败（同波 idle 整头版通过）：移植掩膜减去每帧自身脸部后，发区被掩膜边缘吃掉两侧 → 用户指认「两边发型缺了一块」；且边界落在 f7（自身发形仍异于源）→ 原发弹回 = 「头发涨了出来」。整头移植 + 落点落在源帧本人才是正解，wave 68 已按此重做并通过看样。
- 资产：pack2 24 条 **28,202,157 B**；idle/invite 与 App 内资产 md5 逐一相同（idle `ac4e3ae7cfde3f8cd0549f78a88a93d2`、invite `56e0d2046e2cbae259aa117a2a01f65d`，并已从 APK 内解包复验一致）；帧数（240/条）、重音（accents 未动）不变；key 控门夹具按新出货资产重采样（阈值未动，24 条 bg 中位仍在模态绿家族）。**无测试改钉**。
- APK：`MySing-1.0.85.apk`，61,832,582 B，SHA-256 `1b09384b520f430abc616236b303dd54fbb42e2f8f7ffc02c906d53a0c1d2fb3`，versionCode 85 / versionName 1.0.85（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **586 个，0 失败**。
- 设备侧待验：唱歌时 invite 开头（每首歌前奏）与 idle 待机——耳侧无黑槽、开头不闪不涨；其余沿 .84 清单。

## v1.0.86 — 8 条舞曲开头/结尾耳槽 + 发量交接修复（新标准头 + 运动跟踪 + 统一收发，用户逐轮看样裁定 2026-11-27，REPRO_LOG WAVES 69–73）

- 纯资产版（代码零改动，仅版本号）：8 条舞曲换新——slow-01/02/03/04/07（开头 + 尾部）、fast-11（开头）、fast-03/fast-15（尾部）；其余 16 条（11 条健康快舞 + clap/combo + .85 的 invite/idle）与 .85 出货文件逐一相同。起因：.85 装机后用户指出「好多动作前几幅头发都是黑槽涨开」——舞曲书挡/开头站姿段的耳侧透绿通道（抠像后读作黑槽）+ 书挡发量小于正片造成的一帧涨开。
- **WAVE 69 量测先行（未动工）**：现成无槽头（invite f8 / idle f40）经逐条模拟移植验证——耳槽可清，但两颗头都是偏 sleek 的那一批，发量比舞曲正片小一号，硬换涨开只能由 +16% 缩到 +4~10%、关不掉；且 11 条快舞的书挡本就无槽、步进 ≤1.7%，动了反而坏事。真病灶 = 慢舞 5 条（双耳大槽，且正片开头站姿帧自身带槽）+ fast-11 开头小槽 + fast-03/15 尾书挡小槽。用户裁定：「按正路修：新做蓬松无槽头，只修有病的」。
- **WAVE 70**：新头第一次生成被生成器拒（无理由，按既定规矩停波、不换词重试）；同波把 8 条病条的受治帧段以严口径耳槽定义量到帧（施工图存档），并纠正一处误判——slow-01 f20–f40 的大间隙是抬臂间隙、非耳槽。
- **WAVE 71 新标准头**：第二波生成——gen1 发量达标（@std 10,846–11,112）但落定段自带同签名双耳通道，毙；gen2 在既定公式上加一句「头发在脸颊两侧厚厚地垂下，完整遮住耳朵两侧，头发与脸之间没有缝隙」后 **f18 过关**：@std 变体发量 10,942、通道 0；@wide 变体 8,155、通道 0；同一张标准 Amy 脸、全程闭唇微笑。整头移植（wave-55 构造）严格按 wave-70 施工图覆盖 8 条的受治帧段 + 书挡复原：耳槽（严口径）**8/8 = 0**，书挡 f1→f2 步进 8/8 在 ±3% 内。
- **WAVE 72 运动跟踪**：用户看样发现「头没跟上身体动作」——慢舞开头身体微晃，冻贴的头钉住不动（量测坐实：原片 slow-03 眼线角摆幅 +3.41°→−2.36°、纵移 ~18px，wave-71 同段恒定）。改逐帧眼线锚定相似变换：外观 = 新头、运动 = 原头逐帧姿态（眼中点/眼线角/间距为锚），受治帧 100% 眼线锚定；跟踪残差均值 0.16–0.29 px（wave-71 为 4.61–5.95 px 的平线）。
- **WAVE 73 统一收发**：用户再发现「蓬松的头发一下子收了进去」——移植的蓬松头交回正片自然头时发廓一帧塌入（量测最差 slow-03 开口末 −23.99%）。原简报的落点帧 + 发区渐变方案**在执行前被用户裁定取代**：「那开头就做收进去那种头发，别渐变」。最终构造：不做渐变——warp 后的源头先过一道发区径向收束（脸部面盘内逐像素不动、盘外头发整片向脸收束，映射同胚、耳侧不可能被拉出缝），**每条一个统一系数、在交接帧本身标定**到相邻自然帧发量（误差 ≤0.13%），全受治范围同量。结果：开口/出口交接步进 8/8 由 −7.27…−23.99% 压到 **−0.44…+1.38%**；耳槽仍 8/8 = 0（收发后头发仍整片盖住耳侧）；运动跟踪残差同 wave-72 级；首尾同帧 8/8 低于各自 f0–f1 对照。
- **如实记残留**：① 尾部入治涨幅仍在（+6.07…+22.67%）——身体自低头过渡帧升回站姿时头发「长回来」，原片同位本就涨 +8.3…+37.3，本波除 fast-03 因出口标定高原片 2.9pp 外均 ≤ 原片；方向是长回、非塌入，与用户投诉点不同族，统一发量构造消不掉（压尾帧必破首尾同帧与 fast 出口交接）。② slow-03 受治段内 f15→f16 −7.62%：头部急甩帧扫过固定量测窗的量尺伪影（原片 −3.54、wave-72 −9.01，已改善未消除）。③ slow-03 f11–f14 下颌/颈侧小楔形背景（收发后发在颌线行收窄的几何结果，位于耳带之下、耳带本身无槽；消除它只能保留原宽发梢，与收发裁定相悖）。
- 资产：pack2 24 条 **25,322,390 B**；8 条新资产与 App 内资产、APK 内解包三方逐一 cmp 一致（md5：slow-01 `7255f20052f784095a9576081c0a8162`、slow-02 `64a1a42790accf6a7ea5290aeba3ef97`、slow-03 `53b4c9db3d37fde77509f059b59e8dad`、slow-04 `ed717d373a45a6b4773fba135b56f062`、slow-07 `8e32de0698c3d3369de5c9edee50a0af`、fast-03 `42f926dac1f56a9ae8b8f932c7093f09`、fast-11 `d733c9196cea64811ab4a12c619fa945`、fast-15 `a61f3c23cf927fbf7f35f7d32afaaec8`）；帧数（242/217/239/233/205/208/212/220）、重音（accents 未动）不变；key 控门夹具按新出货资产重采样（阈值未动，24 条 bg 中位仍在模态绿家族）。**无测试改钉**。
- APK：`MySing-1.0.86.apk`，58,952,816 B，SHA-256 `76096a38d74ab50d24b03e24950bc42ba707501af22a7bbcf44d4e847d45f366`，versionCode 86 / versionName 1.0.86（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **586 个，0 失败**。
- 设备侧待验：慢舞 5 条开头——耳侧无黑槽、头随身体同轨迹、交接发廓不塌不涨；fast-11 开头与 fast-03/15 结尾同验；其余沿 .85 清单。

## v1.0.87 — 全套统一发型（一个发型全套换过，用户裁定 2026-11-27/28，REPRO_LOG WAVES 74–75）

- 纯资产版（代码零改动，仅版本号）：**24 条全换**——全套的书挡 + 开口/收尾正面站姿段统一为同一个发型；accents 与 manifest 与 .86 逐一相同。起因：.86 装机后用户判「发型太多不一致，时大时小，时长时短，还有中间是绿的」——历波补丁（canon6 书挡头 / wave-55 本体头 / wave-71 蓬松新头 + wave-73 逐条收发系数 / 特殊条各自世代）把全套头发拼成了四代混编。用户裁定链：22:47「你做一个统一发型，全部换过，别再浪费时间」→ 22:48「不要蓬松了，要干净利索的长发」→ 看样后 00:37「可以，打包发 v1.0.87」。
- **统一定源 = 用户 19:17 亲选的 invite f8 头**：干净利索的长直发、两侧完整垂落过肩、耳侧无槽、标准 Amy 脸。wave-71 的蓬松 gen2 头**按裁定退役**，不再作任何移植源。变体只有整类两只（同一颗头）：@std 发量 10,202 / length_r 3.351；@wide 因 invite 头身比小于舞条世代做了一次整类标定 ×1.0383（发量 7,798 / length_r 3.378），全 15 条快舞共用——**无逐条系数**（wave-73 的逐条标定正是被否的补丁做法）。
- **WAVE 74 量测转施工输入**：全套开口发量组内散布 +22–24%、发内绿簇分布全量扫——枢纽后量测不再单独成轮，直接作 wave-75 施工图。
- **WAVE 75 施工**：23 条受治（combo 除外，见残留）——书挡 + 开口/收尾正面站姿段逐帧运动跟踪移植（wave-72 眼线锚定法，跟踪残差 20 条均值 ≤0.37px），舞条同次编码并书挡复原；范围按条（如 slow-01 开口 0–14 + 收尾 194–241、idle 0–47 + 236–239、fast-14 开口 0–29 最长），全表在 `repair75.json`。**发内绿同波次三轮全套清**（wave-63 合成域 r6，终轮 crf-14 编码——crf-18 在未治帧上再生的绿多于修掉的量）：≥25px 簇 **133 → 0**；≥15px 244 → 4；最坏簇 66px → 22px；≥6px 簇 2,453 → 704（残量全是 6–14px 发梢簇，每代编码重掷的底噪，wave-61 无操作对照已坐实，不追代数）。
- **审计（终成品重解码，`audit75.json`）**：发长 length_r 开口 std 组 3.306–3.377（散布 ±1%）、wide 组多在 3.22–3.29——**长度全套一廓**；发量落点 std 9,271–9,889（散布 ±3%）、wide 7,109–7,719 共 13 条（±4%）；耳槽（耳带 y<400，受治帧）**23/23 = 0**；书挡步进 f1→f2 20 条舞条全在 ±1.2% 内；首尾同帧 max 29–49 / mean 0.26–0.40，编码噪声级；帧数 24/24 不变；BT.709 三标签 + tv 24/24 在。亲眼核查：after 对照图 24 格逐格验——23 条受治开口同一发型（长直、等量、等长、无耳槽）。
- **如实记残留**：① **combo 未移植**：双人帧头姿合并、眼锚不可用，跟踪移植不可及——只做了发内绿三轮（旗 2 帧 → 0），其 Amy 发型仍是原世代，全套唯一未统一条。② 颌颈带（y400–430）发梢分缝：受治帧 60 帧次、90–490px——f8 源头自带的长发垂胸几何（源头同位 ~200px），在移植切线之下，下延移植会把源头胸口发画到目标颈肩上，本构造不可及；耳带本身全清。③ 发量对变体帧目标的字面 ±4% 多条不达：简报目标取自变体独立帧，合成落点系统性低 3–6%（盒缘截断 + 防护回退 + 眼距比）——落点彼此的散布（用户投诉的「时大时小」本体）std ±3% / wide ±4%。④ fast-09（6,792）/ fast-14（6,651）发量低：原片脸本身小一号（眼距类内最小），其**发长在组内正中**（3.242 / 3.221），廓形同一，未用逐条系数凑数。⑤ 中段动作头（转身/侧脸/舞动）不碰；受治段内表情统一为源头标准脸（历波同性）。
- 资产：pack2 24 条 mp4 **25,729,222 B**；24 条新资产 pack2 ↔ App 内资产 ↔ APK 内解包三方逐一一致（md5 例：slow-01 `c0b0e942ab060913597c91ae9bad4dd0`、fast-01 `094dba96af8c5154865e1b5728abe688`、invite `8c6059e84749916180e66089abae9abd`、idle `98a4fdccaeaa30fc8deb258a76c10ea0`、combo `37e1198e359a68986a730faaaeb20f23`）；accents + manifest 未动；key 控门夹具按新出货资产重采样（阈值未动，24 条 bg 中位仍在模态绿家族）。**无测试改钉**。
- APK：`MySing-1.0.87.apk`，59,359,632 B，SHA-256 `75c44df7f7d6d17fdd687d06c5bd2a0052eada5dfd2e694385533ed8beac898e`，versionCode 87 / versionName 1.0.87（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **586 个，0 失败**。
- 设备侧待验：全套唱一轮——各条开头同一发型（干净长直发）、发量长短不再忽大忽小忽长忽短；慢舞/快舞衔接处耳侧无槽、头随身体动；头发中间无绿簇；combo 出场时其发型与全套不同为已知划界（双人帧不可移植）。

## v1.0.88 — 6 处边际段修复 + 复查门全过 + 跳舞动作放大 20%（用户裁定 2026-11-28，REPRO_LOG WAVE 77）

- 资产 + 代码版：7 条资产换新（invite = wave-76 尾段大头修复；slow-02 / idle / fast-07 / fast-13 / slow-07 / fast-03 = 本波 6 处边际段修复），其余 17 条与 .87 逐字节相同，accents 与 manifest 未动；代码改动仅跳舞放大（见下）。起因链：.87 装机用户报 invite 一帧头变大（wave-76 坐实为尾段 f224–239 眼锚误读 1.2×、已修）；用户随即立规「别再出错」——发布前全套头尺寸交叉核对门（严格眼检口径三）拦下 .88：除 invite 外另有 6 段在 ±3% 线外（3.2–4.3% 边际带）；用户 05:32 裁定「把这 6 处修掉，复查过了再发」，并于 01:32 裁定跳舞动作放大 +20% 并入本版。
- **6 处修复（wave-77）**：各段自 pre-75 基底按 wave-75 统一构造（同一颗 invite f8 统一头、同类变体、repair75 合成）重建，移植尺度以 wave-76 修正锚法标定（目标眼距 = 源眼距 × 目标 head_w / 源 head_w，锚点/倾角仍取各帧自身）。一轮后 slow-02/fast-07/fast-13 三条过冲（头宽隐含修正对「廓宽与眼距不共变」的条不成立）→ 二轮以严格眼检实测偏差比逐段微调（×0.9387–×1.0467），三条落点 −0.32…−0.55%。fast-13 开口段在绿修多代编码后被检测器质心漂移带出 +4.82%（内容与出货 .87 态逐像素均差 0.62 灰阶、实为量尺伪影），最终以 wave-75 原法（其眼锚从未误读、wave-75 新落地即 +0.12）第一代重建 f0–3，落点 +0.53%。重建段的发内绿按 wave-75 终态构造补足多轮 r6（单轮不够）：六段终态 ≥15px 簇全 0、≥6px 簇 ≤ wave-75 同段终态。
- **复查门（终成品全套重跑，口径三不变）**：**PASS**——全部受治段回 ±3% 内。6 处修前 → 修后：slow-02 开口 −3.37% → **−0.53%**、收尾 −3.50% → **−1.00%**；idle 开口 −4.01% → **+2.25%**（该条对照噪声 +4.01 同族）；fast-07 收尾 +3.74% → **−0.33%**；fast-13 收尾 +3.94% → **−0.56%**；slow-07 收尾 −4.30% → **+1.76%**；fast-03 收尾 +3.16% → **+1.69%**。无数据段同前（fast-04 两段侧转、fast-08 开口、invite 收尾由 wave-76 head_w 审计单独坐实、combo 无移植 N/A）。
- **跳舞放大 +20%（用户 01:32 在三联对比图上选定）**：仅跳舞路径——`AmyVideoSizing.DANCE_FIGURE_ENLARGEMENT = 1.2`，乘进既有 GL 槽位缩放（`danceSlotScale`，三个跳舞装载点调用；绕脚基线缩放，脚/倒影/光池基线不动，光池与接触影按既有规则仍以舞区几何为准）。包不变量 figureHeight × figureScale 由锚 0.6338 → **0.7606**（渲染高再乘 0.952 盒系数：0.6034 → 0.7240 × 调用方高度）。特殊条（invite 邀请步、idle 待机、clap、combo）与图片版伴舞尺寸一律未动。**几何核查**：全套最宽舞条 fast-03（figureScale × 发廓宽 0.7604，包装 figure mask 口径）在 +20% 下绘宽 0.556 × dancerH——16:9 台面在邀请步峰值高度时距歌词带左缘仍有 ≈127dp 余量；即使用 v1.0.73 注释的松口径 0.922 宽界，余量 ≈20dp，不越界；GL 画布内图形像素保留 19% 横向余量（透明边距四边对称，画布宽未动）。
- **测试改钉（如实列）**：AmyVideoWiringTest 三处装载点字符串钉随改名更新为 danceSlotScale（特殊条 slotScale(clip) 钉未动）；AmyVideoSizingTest 新增一例——20 条舞条放大后同锚（不变量 0.76056 ±1%）且特殊条仍走未放大尺度；key 控门夹具按新出货资产重采样（阈值未动）。单元测试 **587 个，0 失败**（586 基线 + 新增 1）。
- 资产：pack2 24 条 mp4 **25,941,228 B**；7 条新资产 pack2 ↔ App 内资产 ↔ APK 内解包三方逐一一致（md5：invite `0f5c7752fc58f93267465cda49090686`、slow-02 `4119e2421f917a2fd1e585f76995d9c4`、idle `d59788329fc82a676b671271593d2fdb`、fast-07 `f1ca3511d0c986e717f65fb5a7528960`、fast-13 `e61a7c0a93daced515123d5c4262b5a0`、slow-07 `ba5bec73dfc40eded2ec5a38a5450155`、fast-03 `399677544505ee1c952f61478a9b98d3`）。
- APK：`MySing-1.0.88.apk`，59,571,633 B，SHA-256 `4364e8345ddc99e7d08ad21f343a523660296216a03427d724f1d7afab631813`，versionCode 88 / versionName 1.0.88（aapt 对成品 APK 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 设备侧待验：invite 全程头尺寸连续（尾段不再变大）；慢舞/快舞各条开头收尾头与身体比例一致；跳舞时人形明显变大（+20%）且脚仍落在光池上、宽动作不压歌词；其余沿 .87 清单。

## v1.0.89 — variant B 规则全套落地 + 双门全过（用户裁定 2026-11-28，REPRO_LOG WAVES 79–80）

- 纯资产版（无代码改动）：11 条资产换新（invite = wave-79 variant B 尾段；fast-02 / fast-03 / fast-04 / fast-05 / fast-07 / fast-09 / fast-13 / slow-01 / slow-07 / idle = wave-80 按段处理），其余 13 条与 .88 逐字节相同，accents 与 manifest 未动。起因链：.88 装机用户报 invite 邀请动作「头和身体没对正」——wave-78 量测坐实：脸锚没错（眼绝对位移 ≤1px），病在贴头头廓落点（尾段整头低 ~12px、领口被埋），且原片尾段是鞠躬回正的前倾定格，正面贴头转移不了三维头姿。wave-78 等幅对齐修复样片被用户判「还是歪的，根本没修」；wave-79 改走 variant B（尾段整帧保留原片头、只清发内绿）样片过关，用户 09:30 裁定「同法处理其余段，打包发 v1.0.89」。
- **处理规则（wave-80，逐段按原片姿势判定）**：原片为非正面姿势（歪头/鞠躬回正/侧转）、贴头与姿势相 fight 的段 → **variant B**（整段恢复 pre-75 原片帧，仅 r6 发内绿清理，不移植不缩放）；原片为正面站姿、偏移属贴头纵向拉伸伪影的段 → **等幅对齐修复**（wave-78 构造：sx = wave-76 头宽修正尺度，sy = sx × 原帧眼→领口跨度比，统一头保留，尺度以严格眼检逐段微调迭代落地）。
- **逐段处理**：variant B — invite f224–239（wave-79 已入 pack2）；fast-03 f208–209（鞠躬回正）；fast-04 f0–3 + f241–243（侧转）；fast-05 f0–7（等幅版质心通道卡在 3.06 的发型质量分布差、非落座误差，改判 B 求确定性归零）；fast-07 f208–219（等幅版质心 +4.24 同族分布差，改判 B）；fast-13 f0–3（wave-77 特殊重建段被编码代漂移带出质心 3.10，改判 B）；idle f236–239（质心 dx 偏移属发量分布、等幅 warp 无从下手）。等幅对齐 — fast-02 f0–8（收尾修后未治开口被编码漂移带出旗标、补入）+ f209–216（微调 0.9415 / 0.9568）；fast-03 f0–9 + f210–211（微调 0.9536 / 0.9413，f0 落点同时决定书挡帧 f211 的双段读数）；fast-07 f0–5（微调 1.1036——该条原片廓窄眼距不变、头宽隐含尺度反向低估）；fast-09 f0–4 + f205–212（收尾未治段被整片重编码带出尺度 +3.46、补入；微调 0.8953）；fast-13 f206–209（微调 0.9381）；slow-01 f0–14（一次落地 +2.72）；slow-07 f0–12 + f201–204（收尾未治段同被带出 +5.17、补入；微调 0.9582 / 0.9888）。**不动** — fast-11 收尾、fast-05 收尾两处检测保留读数：亲眼逐帧核查 CUR 与原片脸部落座一致、质心通道干净（1.26–2.10），眼通道读数系严格眼检在眯眼/低头帧上的配对差，按简报明示「对齐则不动」。
- **双门（终成品全套重跑，立规后第二次完整执行）**：① 尺度门（口径三严格眼检）**PASS**——全部受治段 ±3% 内（wave-80 段：fast-02 −0.91/+0.45、fast-03 −1.97/+2.33/extra +0.26、fast-05 0.00、fast-07 −0.45/+0.07、fast-09 −0.37/+0.71、fast-13 +0.21/+0.24、slow-01 +2.76、slow-07 +0.10/+0.32、idle 收尾 −0.19；恢复段 invite 收尾 NO-DATA = 参考本身；fast-04 开口 NO-DATA 侧转、fast-08 开口、combo 同前）。② 位置门（三通道全套重测，`wave80/align-table80.json`）：全部 wave-80 受治段归带，invite 尾段三通道 0.11/−0.27/0.26（variant B 构造归零、实测坐实）；variant B 各段抽测（wave-79 法：头框差 ≤2px、发质心差 ≤0.80px、整帧 mean|diff| ≤0.85；fast-07 收尾最大值出在书挡帧 f219 = 修复后 f0 的构造性拷贝）。**如实记四处检测伪影旗标（非落位缺陷，证据在 REPRO_LOG WAVE 80）**：fast-03 f208–209 领口 −3.51（恢复帧与原片眼中点差 0.00、cut 行检测在编码缘翻行）；slow-07 f201–204 领口 −3.04（眼 dy −0.04、cut 行恒 386 vs 原 382–384 = 统一长发发梢几何）；fast-05 收尾 / fast-11 收尾眼通道（保留区、质心干净、目视对齐、未动）。
- **其他如实项**：slow-07 f204 一处 15px 发梢绿簇（r6 多轮后编码再生、在 wave-75 出货包最坏 22px 的地板包络内）；fast-13 收尾段 ≥6px 绿簇密度略高（17 簇 / 最坏 13px、≥15px 为 0）；variant B 各段发型回到原世代（与统一长直发不一致）——系用户裁定的明示取舍（神态/落位正确 > 该段发型统一），涉及 invite 尾段、fast-03 尾 2 帧、fast-04 双段、fast-05 开口、fast-07 收尾、fast-13 开口、idle 收尾共 8 条片段。
- **测试**：单元测试 **587 个，0 失败**（与 .88 同基线；本版无代码改动、无测试改钉；key 控门夹具按新出货资产重采样，阈值未动）。构建事故一记：首轮 gradle 被一闲置 80 分钟的旧 daemon 锁住 journal 缓存而失败，核实其 CPU 冻结后单独终止该 daemon 重跑成功，工程文件无损。
- 资产：pack2 24 条 mp4 **26,296,507 B**；11 条新资产 pack2 ↔ App 内资产 ↔ APK 内解包三方逐一 md5 一致，其余 13 条与 .88 相同。
- APK：`MySing-1.0.89.apk`，59,926,919 B，SHA-256 `62651267d35a18c2ce6a89f96026dfde2c815a80085c96dbbf2f929c0a9538e5`，versionCode 89 / versionName 1.0.89（aapt 对成品 APK 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 设备侧待验：invite 尾段头身一体（歪头定格回到原片）；各受治段开头/收尾头不再显低、不再埋领口；variant B 各段发型与全套不一致的程度是否可接受；其余沿 .88 清单（+20% 放大后脚落光池、慢舞 slow-02 开收尾等）。

## v1.0.90 — 重拍收官入包：5 条重拍 + idle 宽版 + 2 条位移修（用户裁定 2026-11-28，REPRO_LOG WAVES 82–89）

- 资产版（代码零改动，仅版本号 + 测试改钉）：**8 条资产换新**，其余 16 条与 .89 逐字节相同。起因链：.89 装机用户判「动作中发型一直在变化，头和身体有时会移位」——wave-81 全量量测坐实中段发型分两族（长发族 length_r ≈4.83 vs 主流 ≈3.2）、落位头跳最坏 fast-03↔fast-04 40.1px。用户裁定链：12:24「只重拍最差的几条 + 修位移」→ waves 82–86 逐波看样过关（fast-03 / fast-12 / fast-01 / slow-07 / fast-13）→ 19:39 用户亲眼抓到重打包书挡短发→长发断层（wave-87 修复）→ 20:21「收官：过关的入包发版，idle 用宽版，fast-07 保留现版」→ wave-88 入包后门 A / 门 C 拦停 → 20:52「先修 4 条的尾巴再发」→ wave-89 修成 2 条、2 条方法上限停单 → 21:20「豁免这两条尾巴，照发」→ 测试 5 处数据钉经 21:36 裁定同意改钉后发版。
- **入包清单（8 条）**：重拍 5 条——fast-03（wave-82 新抽，md5 `ffd6d19c…`）、fast-12（wave-83，尾修后 `ac9175c8…`）、fast-01（wave-83，`351b4cfb…`）、fast-13（wave-86，尾修后 `5e191216…`）、slow-07（wave-84，`3f81fd8c…`），均经 wave-87 书挡修复（见下）；idle = **wave-84 宽版**（发量打包口径 +35.8%，用户明示接受，`0387a68a…`）；位移修 2 条——slow-02 = wave-82 平移版（accents 未动，`3e725de2…`）、fast-04 = **wave-88 全链重做**（自 .89 包文件 translate −17 tex px → r2→solidify→r3→r4→crf18→r5→crf14→r6 一轮：内里绿 ≥15px 簇 **0 / 最坏 12px**，优于 wave-82 轻链候选的 4 簇 / 28px；落位 head_x −1.8（原 +29.6），头几何 y0/cut 与 .89 一致仅 x 移 −17/−18，accents 未动，`85e39394…`）。6 条 accents 随新抽更新（fast-01/03/12/13、slow-07、idle），manifest 未动。
- **wave-87 书挡修复（入包 5 条重拍全数）**：waves 82–86 的打包把原始 canon 书挡（旧代短卷发）拼到新抽长发正片上，头 2 帧短发→第 3 帧长发的断层由用户亲眼抓到（量测门此前只量正片站姿/代表帧，从未比 f0–f1 与 f2）。修复 = 书挡帧 {0, 1, n−2} 按 wave-75 统一头构造换头（尾帧 n−1 := f0 复原），f1→f2 发量步由 −13.30…+4.06% 收到 **−2.04…+1.21% 全过 ±3%**；并立新规：今后任何打包成品先验头尾帧发型衔接、不过不示人。
- **落位表（终包重测，wave-88/89）**：**PASS**——成对舞条头跳最坏 **12.2px**（wave-81 基线 40.1、wave-82 修后 13.9），脚散布 **3.4px** 不变，全员 head_x 偏差在中位 ±7 内（fast-04 −2.4、slow-02 −0.8、fast-03 +2.9、fast-12 +2.8、fast-01/fast-13 +4.6、slow-07 +0.7）。
- **门 A 改口径（如实记档，非 PASS）**：strict-eye ±3% 门（vs pre-75 参考）本为抓「同片移植尺度错」而设；wave-88 实测未动 16 条逐项复现 .89 门值、slow-02（+0.25/−0.13）与 fast-04（收尾 +1.87、开口 NO-DATA 侧转同 .89）与 fast-01（−1.06/+1.27）过，但整条重拍的新抽眼距系统性小于旧代：**fast-03 开口 −8.93 / 收尾 −9.42 / extra −7.63；fast-12 开口 −9.83（收尾 −2.56 过）；slow-07 −5.76 / −5.11；idle 开口 −4.58（收尾 −1.13 过）；fast-13 收尾 −3.08（开口 −0.98 过）**。经用户发版裁定：整条重拍改以其生产证据判（落位表 + 书挡门 + AUDIT A + 全帧目检），门 A 对重拍**豁免记档**，数字在此存档不藏。门 B（位置）：未动条复现 .89 表 80（含 invite 尾 0.11/−0.27/0.26 与 fast-05/fast-11 预留对旗标）；slow-02 的 FLAG 即位移本身（领口通道 ≈0 证落座未变）；fast-04 的 eye-dy 大读数为转头姿势重绘后配对不稳（像素级证 y0/cut 未动）；重拍/idle 的 FLAG 为跨代姿态差，非落座误差。
- **门 C 尾步：wave-89 修 2 条 + 用户豁免 2 条**：修复法 = wave-73 统一发量径向塑形（不用渐变）只动正片侧收尾站姿段、书挡帧不碰，一条一因子在边界帧标定。**fast-13 −20.64% → −1.95%**（s=0.5751，受治 f200–233）；**fast-12 −17.23% → +0.45%**（s=0.7026，受治 f170–224）；两条头步、首尾同帧、未治帧逐像素证明（最坏 mean abs diff 0.44–0.46）齐备。**豁免（用户 21:20 裁定照发）**：fast-01 尾步 **−12.06%**——方法上限：边界帧眼距读数宽（42.5px）使不动脸盘盖住 91.7% 的计发量，s 全程扫描响应饱和、最好仅 −7.40%，±3% 本方法内不可达；slow-07 尾步 **+13.98%**——收尾为闭眼长发垂胸姿态，增长向 s=1.40 仅 +4.18% 已饱和，s≥1.50 头盒检测翻转、量测失效且发团视觉膨起，落点不可验证。两条量级均小于已出货的 fast-14 尾步 +22.64%（自 .83 在包、未动）；终局门 C：入包 8 条中 6 条双端全过（fast-03 −1.26/+0.99、fast-04 −2.85/+1.36、fast-12 −1.53/+0.45、fast-13 −1.23/−1.95、slow-02 −1.17/−0.34、idle −0.34/−0.18），仅两豁免条尾步在外；未动条维持已记录状态（fast-07 头步 −3.28——用户裁定保留现版；fast-09 −3.74、fast-14 +22.64）。
- **行为变化（如实记）**：新 fast-01 的节拍图隐含 **179.6 BPM**，按 [0.7, 1.6] 比例规矩只服务 **≳126 BPM** 的快歌（120 BPM 池 19 → 18 条）；重拍 slow-07 是真慢舞 **75.8 BPM**（旧包条实为误标的 131 拍），服务约 **54–121 BPM** 的慢歌，在 171.4 的快歌池正确出局。
- **测试改钉（如实列，5 处，用户 21:36 裁定；仅测试代码/注释，无 App 代码、无资产改动）**：① AmyVideoSizingTest idle slotScale 钉 0.9981 → **0.9942**（wave-84 idle 的 figure_scale，× 0.6375 = 0.6338 锚乘积精确）；② AmyVideoPackTest 120 BPM 池计数 19 → **18**（新 fast-01 比例 0.668 出局，与 slow-03 并列，断言补 fast-01 不在池）；③ AmyVideoPackTest 171 BPM 测试 slow-07 断言翻转（服务 → 出局，75.8 拍、比例 2.26；slow-02 仍服务）；④ BeatSliceSchedulerTest fast-01@127 段数 18 → **16**、totalBeats 19 → **17**（自新 22-accent 图实测：23 原始段、7 个 accent 被粘合吸收、仅 6.75–7.708 段占 2 拍）；同测试 beat-1 落点断言随图更新——首 accent 0.208 被粘合吸收，beat 1 落在首个存活边界 accent（第二个，0.5 s，实测；属同一改钉点的连带数据钉，特此注明）；⑤ BeatSliceSchedulerTest 慢歌粘合计数 9 → **8**（同一 fast-01 新图）。key 控门夹具按新出货资产重采样（阈值未动，门本身在新资产上 PASS）。
- 资产：pack2 24 条 mp4 **27,395,686 B**；8 条新资产 pack2 ↔ App 内资产 ↔ APK 内解包三方逐一 md5 一致（全 24 条 mp4 + accents 均验），其余 16 条与 .89 相同。
- APK：`MySing-1.0.90.apk`，61,025,709 B，SHA-256 `ec59e24b0d32bdd39e7c0981d84363f1c132f8fa270985f5605d307ea396ef51`，versionCode 90 / versionName 1.0.90（aapt 对成品 APK 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。
- 单元测试 **587 个，0 失败**。
- 设备侧待验：重拍 5 条全程——中段发型与全套同族（长直、等量）、开头不再短发跳长发、结尾衔接（fast-12/13 已修、fast-01/slow-07 豁免量级是否入眼）；idle 宽版待机发型宽度可否接受；换片头跳是否已不可感（最坏 12.2px）；fast-01 只在快歌出场、slow-07 只在慢歌出场是否符合观感；其余沿 .89 清单。

## v1.1.0 — Amy 单人视频包：redo-v2 全套入包 + 集体视频登场、帧动画舞者退役（用户裁定 2026-12-09 晚）

- **资产换代（全量）**：旧 `assets/amy_video`（49 文件、用户否决的旧代视频）整包删除；`assets/dancer_anim`（帧动画资产）已于当晚按用户令先行删除。新包 `assets/dancer_video/`（27 条 mp4、21 MB）由 `tools/pack_dancer_video.py` 从 redo-v2 定版母带打包：Amy 舞曲 22 条（a01、m1、u1–u8、u10–u20、u22、u17）+ invite（amy_invite2_warp）+ celebrate（amy_celebrate_warp）+ idle（invite 首帧 4 秒静帧环）+ 集体两条（group5_invite、group5_cheer_clap，1216×640 原生）。**不含** Amy 抱汉娜鼓掌（汉娜专属结尾、留待汉娜入包时）、不含其他舞者单人条、不含哪吒任何素材。打包口径：704×1232 母带高拟合转码 512×800（两侧以母带自身绿补边）、底色在原生 YUV 里重涂为标准绿（逐条验证：背景 alpha 中位 0.0000、≥99% 像素 ≤0.02、帧数/时长不变）——redo 绿与着色器色键 #0af20a 的色度距离 0.268 落在键控斜坡 [0.20, 0.34] 内，不重涂会漏约 47% 底色，此步为必需。集体两条只重涂不缩放、无 accents JSON（非目录条目、按资产路径直引）。
- **量测口径修正（figure_height）**：由中位改 **p75**——dance-u17 半程深蹲把中位拖到 0.44（站姿实为 0.543），按中位打包会放大 1.44× 且站姿段溢出画布；改 p75 后全套 figure 0.535–0.5475（scale 1.158–1.185），specials 0.635–0.6375（idle 的 scale 恰为 0.9942、与 .90 同值）。feet_v 全套 0.09–0.1025（母带同一落位线）。杂散连通域审计：全套最坏 0.14%（压缩边缘噪声，不处理）。
- **出场法（按定版规格实现）**：① 点播开唱、前奏 ≥2500ms：先 INVITE 大站位（0.95 / 紧凑 0.88），首句开唱切跳舞站位（0.80 / 0.72）开跳；无前奏（首句 <2500ms）直接跳。② 跳舞：22 条随机轮换、**最近 3 条不重**（DanceRotation 跨周期接缝三重防护：新周期首条避旧尾 3、二条避旧尾 2+新首、三条避旧尾 1；新增接缝单测以真随机跑 3 个周期断言窗口规则），换条交叉淡化 150ms → **300ms**（规格 ~0.3s，BACK_LOAD_DELAY_TICKS 5→8 保淡化不被预载抢跑）。③ 唱完：末帧冻结 2.0s → 站立呼吸 3.0s → 有真点播下一首：仪式 = applause.wav + **集体邀请视频**整条 10s（Ceremony 重写为单段：GROUP_INVITE 10_000ms，旧帧时代的拍手行/退场溶解/keeper 独舞段全部退役；驱动循环除段界外加 ~1s 心跳复查锁定，防中途删歌）；无下一首但尾奏未完：**集体鼓掌视频**随乐播放（无掌声）；送行（无下一首）仍是掌声 + 集体鼓掌。④ 垫歌：Amy 独舞，无邀请、无掌声、无集体场面。⑤ 不唱了：无掌声无集体（不变）。⑥ 集体场面落位：底线抬高舞台高 **15%**（GroupStage.FLOOR_RAISE_FRACTION = 0.15，样图口径 +100px/640 ≈ 15.6% 的实现值），脚明确避开底部控制条。
- **集体视频舞台（新文件 `video/GroupVideoStage.kt`）**：单 ExoPlayer 循环 + 同一套 ChromaKeyMath 着色器全帧四边形（无倒影、无缩放、无切拍），RGBA8888 + TRANSLUCENT + setZOrderOnTop（.71 黑框教训同规）；出错即隐藏场面（卡片/音乐照常），无帧回退可降。
- **舞者名单与占位**：注册表只剩 Amy——`DancerKeys.ALL = [modern]`、`Dancers.ALL` 只 Amy 一条；其余五人 + 抱娃组合的帧图（540 个 drawable）删除，Amy 的 112 个保留（点舞卡与手机头像仍用）。电视点舞框与手机页三套选舞卡：Amy 之后各跟**一个**占位格——背影剪影 + 发光「?」（电视端 Compose 绘制、手机端 CSS 绘制，均不可选、无 data 属性），结构上后加舞者一律排 Amy 之后、占位永远缀末。
- **名字/选择拆分（行为保持）**：`DancerKeys.isValid`（可选集，仅 Amy）与新 `isKnown`（名册六人）分家——改名/存量名字显示（DancerNames.display、Prefs 改名存取）走 isKnown，旧点单与旧改名仍显示本人名字；选择存储与点单端点仍走 isValid（旧舞者键在 /api/dancer、/api/queue-dancer 返回 400，点单带旧键回退存量选择 = Amy）。
- **帧舞台退役**：MainActivity 删除 DancerImage / DancerFrame / CelebrationRow / babyChainFrames 与全部帧回退分支——视频不 live 时舞台无舞者（包缺失/会话回退），不再有帧路径可坠。Dancers 的 RowFigure / HOLD_COMBO / ROW_FIGURES 一并删除。PLAIN 档构成与粘性降级阶梯未动。
- **测试改钉（如实列）**：CeremonyTest 重写为单段 10s 时间线（13→8 测）；DancerKeysTest 改钉 Amy-only 名册 + 新增 isKnown 测；DancerNamesTest 不动而过（靠 isKnown 修复）；PhonePageTest 选舞卡改钉（仅 Amy 卡 + 3 处占位）；KaraokeHttpServerSocketTest 两测改以 modern 走通绑定/换舞全流程、旧键转入「不可用 pick」断言；AmyVideoPackTest 按新包实测改钉（25 条 = 20 快 + 2 慢 + 3 special；120 池 22 全员；171.4 池 19、慢组全员出局；加接缝 last-3 新测）；AmyVideoSizingTest（idle 钉 0.9942 不动、舞条 22、feet_v 均匀钉改簇钉 0.08–0.11）；BeatSliceSchedulerTest 换 dance-u3 实测改钉（@127：16 段 / 21 拍；@50：9 段；beat-1 落首 accent）；AmyVideoWiringTest（AmyVideoFigure 调用点 3→2、CROSSFADE 150→300、SOLO_INVITE 钉翻转为集体资产钉）；StageDressingTest 三处计数改钉（poolCentre 3→2、光包 taker 5→2、contactShadow 参数 2→0）；InviteCycleTest 两测改写（仪式段钉改手势周期钉、行图钉改 Amy 全链钉）；DancerImageStructureTest 退役、由 VideoOnlyStageStructureTest 接替（钉帧系统已删 + 视频落点 + 占位卡）；key 控门夹具按新包 27 条重采样（阈值未动，门在新资产上 PASS，背景中位 RGB [0, 203, 8] = 标准绿）。
- 资产：dancer_video 27 条 mp4 共 21 MB（打包源为 redo-v2 定版母带，未动母带一字节）。
- APK：`MySing-v1.1.0.apk`，36,815,938 B，SHA-256 `3babd237d5959088492c1081b25256eb001664522aae74e9e4b1d692926b7ac1`，versionCode 91 / versionName 1.1.0（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。APK 内验：dancer_video 52 项齐全、amy_video / dancer_anim 零项、其他舞者 drawable 零项。**未发布 GitHub、未打 tag**——按本轮指令只本地分支 `v1.1.0-amy` 提交。
- 单元测试 **585 个，0 失败**（.90 为 587：仪式/结构测合并净 −2，新增接缝与 isKnown 测抵入）。
- 设备侧待验：邀请→跳舞切换点与首句对齐、22 条轮换观感与 300ms 淡化、集体两场抬高 15% 后脚与控制条的实际间距、仪式 10s 与下一首开唱衔接、手机页占位格显示。

## v1.1.1 — 舞曲连接处停太久修复：动作窗口拼接（用户真机反馈 2026-12-10）

- **缺陷（用户真机口径）**：v1.1.0 装机后，Amy 舞曲条与条的连接处动作停太久、不连贯。根因：redo-v2 每条舞曲首尾都是站立站姿、尾部带约 2s 缓收定格，v1.1.0 按整条规划一遍（pass），接缝处「尾部定格 + 下一条头部站姿」叠加成可见停顿。
- **修法（用户先前批准的离线拼接规矩落到运行时）**：新文件 `video/DanceClipWindow.kt`——纯函数窗口数学：`windowFor(durationMs)` 返回 (startOffsetMs, switchAtMs)，常量 **START_SKIP_MS = 250**（起播跳过头部站姿）、**END_TRIM_MS = 1650**（在片长 −1650ms 处触发换条，约 2s 缓收只保留前 ~0.35s）、**MIN_WINDOW_MS = 3000**（短条时裁剪让位：先保头部跳过、再缩尾部裁剪，窗口恰落 3000ms；≤3000ms 的条整条播）。10s 条窗口 = [250, 8350]、长 8100ms。
- **接入点**：`AmyVideoStage` 全部 4 处 DANCE 规划（frontPlan / backPlan / 入场预载 / 换条后预载）由 `BeatSliceScheduler.plan` 改走 `DanceClipWindow.plan`——窗口内 accents 重基到窗口坐标规划、段再平移回真实片坐标，舞台的位置映射/漂移检查/定位 seek 仍说片时间、只改覆盖范围。300ms 交叉淡化、最近 3 条不重轮换与接缝防护、BACK_LOAD_DELAY_TICKS = 8 预载时序全未动（预载 seek 目标即窗口首段起点，与更早的切换点同源）；唱完冻结仍是前台播放器的实际当前帧，不受窗口影响。invite / celebrate / idle 与集体两条不走窗口、仍整条播（集体舞台本就不切拍）。
- **测试**：新增 `DanceClipWindowTest` 8 测（常量口径、10s 全裁、4s/3.5s/3.1s 短条钳制、≤下限整条播、全程不负不越界扫描、合成片窗口覆盖断言、出货 dance-u3 窗口末端 = switch 点且拍数 < 整条 21 拍、退化输入空规划）；`AmyVideoWiringTest` 规划调用钉随改名更新为 `DanceClipWindow.plan(...)`。单元测试 **593 个，0 失败**（585 + 8）。
- APK：`MySing-v1.1.1.apk`，36,815,924 B，SHA-256 `d1b9e6e6a36231e00315e1346279be4dbb27d1b787d8ba0ff24d68109361fee0`，versionCode 92 / versionName 1.1.1（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交。
- 构建事故一记：首轮 assembleRelease 进程被运行环境 SIGTERM 杀掉（约 9 分钟时），产物目录只剩 v1.1.0 旧 APK；核实无残留 Gradle 进程后干净重跑成功，上列产物为重跑件（badging + 证书 + 哈希三重核对）。
- 设备侧待验：接缝连贯度（本版目的）、窗口起播后首个动作与节拍对齐、短歌/快歌下换条节奏。

## v1.1.2 — 四项真机修复：单人鼓掌入仪式 / 邀请大站位 / 邀请退回 / 集体落位（用户真机反馈 2026-12-10 + 四次澄清定版）

- **缺陷与定版口径（用户口径为据）**：① 单人 celebrate 条已打包却从未被排期（"单独鼓掌的视频哪去了"）；② 单人邀请与跳舞一样大（"单独邀请的视频太小，好像和跳舞的一样大"）；③ 邀请→跳舞是闪回（"是闪回，而不是过去那样退回"）；④ 集体场面抬得太高（"移得太高，我要他们脚刚好在按扭上一点"）。四次澄清定版：唱完仪式对**每一首唱完的歌无条件全套**（点播、垫歌同等待遇——"没人点歌就随便选歌，动作也在"；仅"不唱了"无仪式）；顺序 = 定格 2.0s → 站立呼吸 3.0s → **Amy 单人 celebrate（跳舞原地、跳舞档位、掌声）** → **集体鼓掌（开头再起掌声）** → **集体邀请** → 有下一首才开唱（无下一首同样有邀请——"没有下一首，还是有邀请动作"）。垫歌仍不进队列/手机队列 JSON/最近唱过、无点歌人横幅。
- **修复 1（仪式重写）**：`Ceremony` 改三段式时间线（SOLO_CELEBRATE / GROUP_CLAP / GROUP_INVITE 各 10s、TOTAL 30s）；旧 v1.0.23 锁定/边界中止规则退役（仪式属于刚唱完的歌，队列中途编辑不再中止它，结束时跟当时队列头走）。`onSongEndedNaturally` 改单一 token 驱动循环跑完整条时间线：t=0 与进入集体鼓掌段各播一次 applause.wav；垫歌的"唱完直接换下一首垫歌"早退删除，垫歌唱完同样走仪式、结束后再抽下一首垫歌。第一段 celebrate 在普通独唱舞台渲染（新 `AmyVideoMode.CELEBRATE`，强制 playing，盒高即跳舞档 0.80/0.72、slot scale 走跳舞律 `danceSlotScale`——celebrate 母带 64% 图形经打包归一化锚 0.6338 与舞条同锚，台上图形与跳舞时等大、原地不跳）。`CeremonyStage` 改可空 next（无下一首/垫歌时无卡片、两段集体场面照播），集体鼓掌与集体邀请各一个显式调用点。旧"送行短窗集体鼓掌"覆盖块与尾奏门槛式 `OutroClap`（含测试）整套退役——集体鼓掌在仪式里已有固定席位。APPLAUSE_MS 常量随之删除。
- **修复 2（邀请大站位）**：病因实测坐实——打包归一化使每条 figureHeight × figureScale = 同一锚 0.6338，邀请台上图形 = 0.952 × 0.6338 × 0.95 ≈ 0.573（台高比），跳舞 = 同式 × 跳舞放大 1.2 × 0.80 ≈ 0.579，几乎相等：邀请 step 的 0.95/0.80 增长恰被跳舞的 ×1.2 抵消。修法：`AmyVideoSizing.INVITE_FIGURE_ENLARGEMENT = 1.2` + `inviteSlotScale()`，邀请 slot 改走此律——图形/跳舞图形之比恢复为步进比 0.95/0.80 = 1.1875。数值与跳舞放大相同是刻意的：两态同一 GL 缩放律正是修复 3 无跳变的条件。
- **修复 3（退回而非闪回）**：切换瞬间三因齐发——(a) GL slot scale 跳变（修复 2 已消除：两态同律）；(b) 跳舞入口 `resetSlotFrameGate(0)` 把 slot 0 抽空至跳舞首帧渲染（黑/底色闪）；(c) 盒高 step 本身是平滑动画。修法：跳舞入口若上一模式是 slot 0 上的 special（邀请/待机/celebrate）则**跳过该次 gate reset**——邀请末帧留在纹理上、随盒高收缩途中被跳舞首帧替换（gate 自身状态保证 special 从未渲染时仍是关闭的，跳过安全）；`DancerActivity` 拆分 ramp：上行仍 STEP_RAMP_MS = 700，新增 **STEP_DOWN_MS = 500** 专管回退。无前奏（<2500ms）直跳规则未动。
- **修复 4（集体落位）**：实测几何——出货集体两条抽帧量得图形最低行在帧高 99.2–99.8%（脚基本贴帧底边、内部下边距 ≈ 0）；播放布局是 Column，舞台 Box 底边即控制条顶边，脚离按钮的距离恰等于 raise 本身，旧 0.15 系样图口径（样图里控制条是画在全屏图上的、shift 必须越过它，在 App 里等于把控制条高重复计算）。**出货值 FLOOR_RAISE_FRACTION = 0.015**（全屏高 1.5% ≈ 舞台高 2.1–2.3%；Note10+ 横屏 ≈6dp、1080p 电视 ≈8dp）——比任务预期 0.10–0.11 小一个量级，理由如上：0.10 仍会让脚飘在按钮上方约 40dp。两个调用点（CeremonyStage 内集体鼓掌/集体邀请）与 `floorRaiseDp(全屏高)` 签名不变。
- **测试改钉（如实列）**：CeremonyTest 重写为三段时间线（9→6 测：段长/边界/进度/keeper）；OutroClapTest 随对象退役删除（10 测）；DancerActivityTest 新增 STEP_DOWN_MS = 500 钉、回退窗测试改走新常量（+1）；AmyVideoSizingTest 新增 2 测（邀请/跳舞图形比 = 步进比 1.1875 ±2%、且未放大律下比值 ≈1 复现用户所见；celebrate 在跳舞律下与舞条同锚 0.72405）；新增 GroupStageTest 2 测（CLIP_ASPECT 与 FLOOR_RAISE_FRACTION = 0.015 钉）；AmyVideoWiringTest / VideoOnlyStageStructureTest / StageDressingTest 仅注释更新（计数钉 2/2/2 全数保持：GroupVideoFigure、floorRaiseDp、resetSlotFrameGate 4 处等）。单元测试 **585 个，0 失败**（593 基线：−3 仪式重写 −10 OutroClap 退役 +1 +2 +2 = 585）。
- APK：`MySing-v1.1.2.apk`，36,815,920 B，SHA-256 `0d2e7061c609a38a9c5a65c165e9a48aaac37123922ba3f573b9e0737ca9cc6e`，versionCode 93 / versionName 1.1.2（aapt 对成品 APK 实测），签名证书 SHA-256 与共享 keystore 一致（apksigner 实测核对通过）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，样版待用户真机验。
- 设备侧待验：每首唱完（含垫歌）仪式全套顺序与时长（单人原地鼓掌 → 集体鼓掌 → 集体邀请）；邀请图形明显大于跳舞（步进比）；邀请→跳舞为平滑退回、无闪；集体两场脚刚好在控制条上一点；无下一首时邀请照播、其后垫歌衔接。

## v1.1.3 — 全体两场换 Amy 抱汉娜版：鼓掌无缝循环 + 邀请抱娃（用户定版 2026-12-10）

- **口径（用户定版）**：唱完仪式的两场集体场面换源——全体鼓掌时 Amy 全程抱着汉娜只摇摆（汉娜在怀里自己拍手）、其他人跳起欢呼再鼓掌，且**可以一直循环**；全体邀请也抱着汉娜（鞠躬→张臂→舒展迎宾，与 v4 邀请同构）。汉娜以后做单独包的计划不变，本版不入册。其余一切与 v1.1.2 相同：仪式三段各 10s、集体落位 FLOOR_RAISE_FRACTION = 0.015、时间线与舞台代码零行为改动（仅 Ceremony 两段注释更新 + 版本号 93→94 / 1.1.2→1.1.3）。
- **循环实现（打包侧预循环，播放器零改动）**：鼓掌定版源是用户回传认可的抱汉娜 r1 里截出的一个完整周期（3.0s / 72 帧无缝循环）。打包前先预循环 3 个周期成 ~9s 母带 `group5h_cheer_clap_loop3x.mp4`（216 帧，redo-v2/actions），再走既有集体打包路径（原生 1216×640 拷贝 + YUV 重涂标准绿）；集体舞台本就是 REPEAT_MODE_ONE 播放器，10s 段内呈现连续循环——两个周期接头是文件内的普通帧序列（无播放器重启），9s 处的播放器 wrap 与周期接头同为同一无缝过渡。半分辨率（608×320）逐帧实测：母带内部帧步均值 3.88、周期接头 2.92、wrap 2.95；**打包后资产**内部帧步均值 3.86 / 最大 5.02、周期接头 2.17、**wrap（末帧→首帧）2.28，低于内部均值**——循环过打包后仍无缝。
- **打包范围**：`tools/pack_dancer_video.py` 的 GROUPS 换两源（group-clap ← loop3x 母带；group-invite ← 抱汉娜邀请 r1，240 帧整条），用管线自身的 copy+repaint 只重打两条集体资产；其余 25 条资产打包前后 md5 逐一核对**一字节未动**。两条 repaint 自检门通过（bg alpha_med = 0.0000、frac≤0.02 = 1.0000）。
- **测试**：首轮构建 AmyVideoKeyGateTest 夹具哈希 1 失败——资产换版必然触发的发布门（夹具钉哈希，防键控漂移静默入包）；按门规重跑 `tools/sample_key_pixels.py` 重采样并**核新数**：两条新集体 bg_median 均为标准绿 [0, 203, 8]（与全包一致）、夹具仅 group-clap / group-invite 两条目变化。重跑全套：**585 个单元测试，0 失败**（与 v1.1.2 同数，无测试改钉——GROUP_CLAP_MS 等常量未动）。
- APK：`MySing-v1.1.3.apk`，36,178,239 B（比 v1.1.2 小 637,681 B，恰为两条集体资产的体积差），SHA-256 `ed95af1e191d0730279e4648f61129bdf35f77419bcf6a86457242a40d0e10f4`，versionCode 94 / versionName 1.1.3（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。APK 内验：dancer_video 52 项齐全、两条集体资产为新打包件。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，样版待用户真机验。
- 设备侧待验：全体鼓掌在 10s 段内循环连续、无断裂感；抱汉娜邀请整套动作；两场脚位与 v1.1.2 一致（刚好在控制条上一点）；仪式其余环节（单人 celebrate、掌声、衔接）无回归。

## v1.1.4 — 结尾两幕制：慢回站位 + 鼓掌循环 + 全体提前入场；集体脚位改布局推导（用户真机反馈 2026-12-10 13:53 / 13:58 + 短后奏规则 14:34）

- **缺陷（用户 v1.1.3 真机口径）**：① 唱完定格 2s 后从定格姿势**闪回**到站立、长后奏时她只是干站着不动（「以后不要定格，慢慢回到站立状态，然后跳起来欢呼鼓掌；后奏长的话只鼓掌不要再跳」）；② 13:58 追加「后奏非常长时，可以在结束之前让全体出来欢呼鼓掌」；③ 集体场面脚又压住按钮，且用户怒指同类错误每版重复出现（「每改一版，这些错误就会重复循环出现」）；④ 14:34 追加短后奏规则（见下）。
- **FIX 1 — 结尾改两幕制（`ui/Ceremony.kt` 全重写）**。触发信号 = **最后一句歌词的结束时刻**（`DancerActivity.lastLyricEndMs(lyrics)`，与舞者相位同一边界）对播放器总时长：后奏长 = duration − lastLyricEnd（无 LRC / 时长未知 / 末句结束≥曲终 → 后奏不可测，记 0）。**第一幕（后奏秀，走播放位置钟）**：RETURN 2.0s（慢回站位）→ CELEBRATE 10s（Amy 单人跳跃鼓掌，整条播一次）→ 鼓掌阶段至曲终。**第二幕（曲终后墙钟）**：全体邀请 10s 单段收尾；无可测后奏的歌走 celebrate 10s + 邀请 10s 的保底送行。旧三段式（定格 2.0s → 站立呼吸 3.0s → 台后 celebrate/集体鼓掌/邀请 30s）整套退役。不唱了仍全跳过；垫歌与点播同等待遇（v1.1.2 规则不变）。掌声声：第一幕在 celebrate 入口与全体鼓掌入口各响一次，第二幕仅无后奏路径在 celebrate 入口响一次。
- **慢回站位实现（闪回的病根与修法）**：病根在舞台层——旧 specials 走 slot 0 单播放器，每次切换 `resetSlotFrameGate(0)` 先把纹理抽空、等新片首帧才重开，是硬切而非淡化（定格帧消失、站立帧弹入，即用户所见闪回）。修法：**specials 改双播放器乒乓**（与跳舞同一套路）：新片在另一 slot 加载、旧播放器冻结在末帧，待新片首帧渲染后由渲染器按调用方时长交叉淡化——慢回用 **RETURN_FADE_MS = 1800**（`Ceremony` 常量，经 `AmyVideoFigure.specialFadeMs` 传入），其余 special 切换用 500ms。跳舞入口原有的「邀请末帧保持退回」逻辑随之简化（首个 special 仍落 slot 0 不淡入，退回路径不变）。
- **短后奏规则（用户 2026-12-10 14:34 追加，并入本版）**：以 celebrate 播完、进入持续鼓掌阶段时距曲终的**剩余时间**为界——剩余 ≤ **GROUP_EARLY_ENTER_REMAINING_MS = 12_000** 时：celebrate **只播一次**，其后只反复鼓掌（clap 循环、不再跳）直到曲终，全体不提前进场；后奏更短（celebrate 没播完曲已终）则只是把这一次播放截断——**任何后奏长度下 celebrate 绝不整条循环重播**（一循环她就会反复跳起来，正是用户不要的）。双保险：相位机上 celebrate 是单一连续窗口，播放器层再把 celebrate 的 repeatMode 设为 OFF（相位若溢出片长，画面落定在片尾站姿帧而非绕回重跳）；持续鼓掌由 clap 循环承担（repeat ONE 不变）。
- **长后奏全体提前进场（13:58 规则）**：同一界线另一面——进入鼓掌阶段时剩余 > 12_000ms → 全体提前出场、播 v1.1.3 的集体鼓掌循环至曲终（无下一首卡片，歌还没唱完）。实现取等价 latch 式（对后奏长的纯函数，永不中途翻转）：全体鼓掌当且仅当 **后奏长 > RETURN 2000 + CELEBRATE 10000 + 12000 = 24_000ms**。
- **clap 循环新资产（目录第 26 条 special `clap`）**：自 celebrate 母带 `amy_celebrate_warp.mp4`（704×1232 / 240 帧）切取——欢呼跳跃段在 0–4.5s、125–130 帧有一真实小跳（脚离地达半幅 55px，须避开），131 帧起为落地连续鼓掌；选窗 **frames 142–167（26 帧，1.083s）**：母带尺度 wrap 步 **2.87**（内部帧步均值 0.82 / 最大 2.34，胸宽摆幅 20 = 真鼓掌非静帧）；plain-cut + `setpts=N/(24*TB)` 重置时间戳（**start_time = 0** 实测）；打包件（512×800）wrap **2.19** vs 内部均值 **0.56** / 最大 1.87（256×400 尺度）；打包 50,617 B，accents：figure 0.6275 / scale 1.01 / feet_v 0.103（与 celebrate 0.6375 / 0.9942 / 0.1025 同族）；重涂门通过、key 门夹具重采样后 clap 背景中位 = 标准绿 [0, 203, 8]、其余 27 条哈希未动。源切件存 `dancers/redo-v2/actions/amy_clap_loop.mp4`，pack 工具 SPECIALS 已登记。
- **FIX 2 — 集体脚位改布局推导（不再凭样图估）**：布局链（MainActivity 播放器 Column）：根 BoxWithConstraints → Column（上下 padding）→ 横幅行 → **舞台 Box（weight 1f）** → 错误横幅（零高）→ 控制条行——即**舞台底边恰是控制条顶边**，无中间物。按钮光晕 `ControlGlow.LAYERS` 最外层 outset **14dp**（`ControlGlow.REACH_DP`，drawBehind 不裁剪、向上溢入舞台 14dp；聚焦 ×1.10 放大仅再加约 1dp、被间隙吸收）。集体两条脚行实测在帧高 **99.1–99.4%**（取最低 0.994）。新律（`video/GroupVideoStage.kt` 的 `GroupStage`，推导全文写在常量注释里）：**floorRaiseDp(组宽 w) = max(0, 14 + 6 − (1 − 0.994) × (w / 1.9))**——光晕 14 + 可见间隙 6 − 脚在盒内的自有下边距；Note10+ 横屏（组宽 728dp）≈ **17.7dp**、1080p 电视（组宽 1523dp）≈ **15.2dp**。旧律 0.015 × 屏高 ≈ 6.2dp < 光晕 14dp——**脚一直站在光晕里**，这就是每版复发的根；新律下脚线恒在光晕顶之上 6dp。两个集体场面（后奏全体鼓掌 / 台后全体邀请）统一走单一 `GroupScene` 调用点（宽度 = 屏宽 − 队列保留带，失败自隐）。独唱落位未动。
- **FIX 3 — 回归测试**：CeremonyTest 全重写（后奏长计算与不可测情形；第一幕顺序 RETURN→CELEBRATE→鼓掌且相位集钉死「无定格、无站立呼吸」；短后奏压缩不跳 RETURN；12s 界 latch 边界 24_000 / 24_001 双向与相位走查一致；**新增短后奏序列走查：18s 后奏全程 100ms 步进——celebrate 恰出现一次（单一连续段）、其后只有 solo clap、无第二次 celebrate、无全体鼓掌**；第二幕两条时间线与进度；keeper 两测原样保留）。GroupStageTest 全重写（CLIP_ASPECT；BUTTON_GLOW_REACH_DP 与 ControlGlow.REACH_DP **同源钉**——光晕改版此测必红、必须重推导；FEET_LOWEST_FRACTION = 0.994；两真实宽度算术 17.7 / 15.2；「raise + 脚下边距 = 光晕 + 6dp 间隙」恒等式多宽度扫描；非负下限）。计数改钉：AmyVideoPackTest 目录 25→**26**（specials 3→4、clap 由「退役断言」翻转为在册断言、时长断言为 clap 加 1.083s 例外支）；AmyVideoSizingTest 25→26；AmyVideoKeyGateTest 夹具 27→**28**；VideoOnlyStageStructureTest / StageDressingTest 集体调用点计数 2→**1**（GroupScene 提取所致，注释已更新）。AmyVideoWiringTest 全钉未动而过（resetSlotFrameGate 仍 4 处、beginCrossfade 子串、seek 计数等）。
- APK：`MySing-v1.1.4.apk`，36,246,020 B，SHA-256 `97795c26169a6c4af7c9e44026b356062761635f4fe89d101752290b086e635b`，versionCode 95 / versionName 1.1.4（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。APK 内验：dancer_video 54 项（28 mp4 + 26 accents.json）齐全、clap.mp4 在包。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，样版待用户真机验。
- 单元测试 **598 个，0 失败**（585 基线：CeremonyTest 重写净增、GroupStageTest +4、短后奏走查 +1 等，全量实测 598）。
- 设备侧待验：唱完不再定格/闪回——末舞姿势慢融回站位（约 1.8s）；celebrate 只跳一轮；中长后奏其后只鼓掌不跳（短后奏规则）；长后奏（>24s）全体在曲终前出场鼓掌；曲终全体邀请照旧；集体两场脚线在按钮光晕之上留约 6dp 间隙、不再压按钮；不唱了仍无任何结尾场面。

## v1.1.5 — 两项真机缺陷修复：开唱舞者缺席 / 全体抢在单人鼓掌前入场（用户真机反馈 2026-12-10 22:39–22:40）

- **缺陷 1（开唱后舞者好几秒后才出现）**：用户截图（16:50，Beyond《大地》唱到 33.46s 一句、伴舞开）舞台上**没有任何舞者**。根因（代码级、确定性）：独唱图每个歌都以 DANCE 模式合成（LRC 异步加载中、无前奏边界 → 相位 = DANCING），舞曲入场先在 slot 0 开跳；LRC 到达后模式翻 INVITE——这是一次 dance→special 切换，邀请落在 **slot 1**，specials 入场的停放步把退出中的 **slot 0 禁用**（`setSlotEnabled(0, false)`）；第一句开唱（26.78s）时跳舞入场执行 `showSingleSlot(0)` 却**从不重新启用 slot 0**（只启用了预载 slot 1）。渲染器绘制循环跳过禁用 slot → 开唱后约一个 pass（~8s）内舞台全空，截图 33.5s 恰在窗内；若预载永不 READY，前台 pass 会在禁用的 slot 0 上无限循环、整首无舞者。
- **修复 1**：① 渲染器的 slot 可见性簿记（启用标志 / front / 交叉淡化解析）抽成纯 JVM 类 **`video/SlotVisibility.kt`**，立一条不变式：**被告知要显示的 slot（单独显示或作为淡化目标）由该调用本身启用**——"显示即启用"，整类缺陷从构造上消除；渲染器改为委托它（绘制顺序、alpha 数学、fade 完成语义逐字保持）。② 跳舞入场显式再启用两个 slot，并新增 **slot 1 保持路径**：入场时若渲染器正显示 slot 1 上的 special（开场邀请正是此形），不再硬切 `showSingleSlot(0)`，而是武装一条到 slot 0 的交叉淡化（跳舞首帧渲染时触发，300ms），邀请末帧保持到跳舞融出——与既有 slot 0 保持退回同一待遇；此路径下预载改走转向循环的延迟重载路径（`ENTRY_PRELOAD_DELAY_TICKS = 24` = 1.2s），避免把可见的邀请纹理中途换掉。front 为 0 时入场路径与 v1.1.4 逐字相同。③ 回归测试 **`SlotVisibilityTest` 5 测**：按缺陷原序回放（跳舞显示 slot 0 → 邀请切换至 slot 1 → 停放禁用 slot 0 → `showSingleSlot(0)` 后 slot 0 必须可绘制且 alpha = 1）、淡化目标被停放禁用时由淡化调用复活、淡化到 front / 重复淡化为 no-op、单独显示取消进行中的淡化、初始状态。
- **缺陷 2（Amy 跳完还没开始鼓掌，全体就出来了）**：《大地》后奏 ≈48.5s（末句结束 212.54s / 全长 261.0s，早入场 latch 已武装）。根因（结构性）：`Ceremony.outroPhaseAt` 是**纯播放位置钟函数**——CELEBRATE = 后奏 elapsed ∈ [2s, 12s)，到点无条件切 GROUP_CLAP；而 celebrate 片本体要在其入场加载后才开播（RETURN 慢融的机器 + celebrate 自身在刚停放的另一播放器上的 prepare / 首帧 / gate / 淡化），这段延迟全数从固定窗口**前端**被吃掉，相位机与舞台**没有任何一处**核对 celebrate 是否播完（乃至是否开播）。设备上延迟吃掉窗口前段，12s 边界一到全体替换舞台时 celebrate 还没走到鼓掌段（片内：起跳 ≈2.5s、鼓掌 ≈4.5–7.0s，v1.1.4 的 clap 循环即切自母带 142–167 帧）。
- **修复 2（celebrate 相位改为片感知）**：① `Ceremony.outroPhaseAt(elapsed, length, celebrateClipDone)`——新增**必填**参数（无默认值，编译器逼每个调用方表态）；窗口过后相位**保持 CELEBRATE 直到片播完**，并设上限 **`CELEBRATE_OVERRUN_MS = 6_000`**（elapsed ≥ RETURN + CELEBRATE + 6s 后无条件放行——片永不播（如视频故障走会话回退）不得绑架后奏）。`groupClapPlanned` 与 **12 秒剩余时间口径（GROUP_EARLY_ENTER_REMAINING_MS = 12_000）未动**。② 舞台报告完成：`AmyVideoFigure` 新增 `onCelebrateClipEnded` 回调——CELEBRATE 入场在停放步后轮询其播放器 `playbackState`，到 STATE_ENDED 触发（celebrate 的 repeat 本就是 OFF，ENDED 可达；入场协程随模式切换取消即停表；暂停时片与相位钟同停、信号只是迟到，一致）。③ MainActivity：新增 Activity 级 `celebrateClipDone` 状态——`clearCeremony()`（含 startSong 路径）复位、后奏秀每次自 NONE 进入 RETURN/CELEBRATE 时再复位（防上一首/上一次播放的完成残留缩短本次 celebrate），传入唯一的生产调用点，并把回调接到歌曲舞台的 figure（待机 figure 保持 no-op 默认）。
- **测试**：CeremonyTest 全部 `outroPhaseAt` 调用点改传显式完成标志（顺序类断言建模"片按时播完"，原语义保持）；**新增 48.5s 后奏走查**（即《大地》实测后奏长 + 1.5s 加载延迟模型：完成时刻 = RETURN + 1.5s + CELEBRATE = 13.5s——断言相位序仍恰为 RETURN → CELEBRATE → GROUP_CLAP、celebrate 连续段 ≥ CELEBRATE_MS（跳与鼓掌都必须被看见）、旧固定边界点（12s）在片未完时仍是 CELEBRATE、完成瞬间即 GROUP_CLAP、完成前任何采样点无 GROUP_CLAP）；**新增 overrun 上限测**（48.5s → GROUP_CLAP、20s → SOLO_CLAP 均在上限点放行，上限前一毫秒仍 CELEBRATE）。结构钉全数未动而过（AmyVideoWiringTest 的 `resetSlotFrameGate` 4 处、seek 计数、VideoOnlyStageStructureTest 的 figure / floorRaiseDp 计数）。单元测试 **605 个，0 失败**（598 基线 + SlotVisibilityTest 5 + CeremonyTest 2）。
- **构建事故一记**：首轮编译失败——`java.util.concurrent.atomic.AtomicBooleanArray` 不在本项目 compileSdk 的 Android API 面内；SlotVisibility 的启用标志改用同族 `AtomicIntegerArray`（0/1，与渲染器首帧 gate 的 AtomicLongArray 同路），语义不变。
- APK：`MySing-v1.1.5.apk`，36,246,023 B，SHA-256 `6d375a2574de3f259dcfc8a8a97ca1705096c460420c4ef512d5289e7e1f5940`，versionCode 96 / versionName 1.1.5（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。其余一切与 v1.1.4 相同（资产零改动：打包目录未动，APK 仅比 v1.1.4 大 3 B 的代码差）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，样版待用户真机验。
- 设备侧待验：开唱瞬间舞者就在台上（邀请从开歌起可见、第一句开唱平滑退回跳舞、无数秒空台）；长后奏（如《大地》48.5s）Amy 的 celebrate 整条播完（跳 + 鼓掌都看到）后全体才提前入场；v1.1.4 的集体脚位（光晕上 6dp）仍待一并确认；12 秒口径问题（剩余时间口径 vs 后奏总长口径）仍悬置——本版按用户 14:00 批准的剩余时间口径未动。

## v1.1.6 — 结尾尺寸连续性修复：慢回站位忽然变小、鼓掌又变大（用户真机反馈 2026-12-10 23:54）

- **缺陷（用户 v1.1.5 真机口径）**：「舞者在每首歌跳舞完成后忽然变成小的站立形状，然后又变大，跳跃鼓掌」——每首歌跳舞一结束，舞者突然变成一个**小的**站立形状（慢回 RETURN 的 2 秒），随后又**变大**、开始跳跃鼓掌（CELEBRATE）。
- **实测（先量后修）**：① 资产层无错、无需重打包——出货包每条 figureHeight × figureScale 都是同一锚 0.6338：dance-a01 0.54 × 1.1737、idle 0.6375 × 0.9942、celebrate 0.6375 × 0.9942、clap 0.6275 × 1.01、invite 0.635 × 0.9981（accents.json 实测）；idle 本人就是锚的来源，分数从没错过。② 盒层无错：后奏链全程同一落位（`heightDp = dancerH` 跳舞落位，MainActivity 注释钉死「the placement below is already the dancing placement」），盒从不变。③ **病根在模式→slot scale 分发**：舞台 specials 入场的 per-mode 分发（`AmyVideoStage`）只给了 INVITE / CELEBRATE / CLAP 跳舞放大律（×1.2），**IDLE 落在 plain `slotScale` 分支（×1.0）**。RETURN 恰是经 IDLE 模式播 idle 片（MainActivity：`OutroPhase.RETURN -> AmyVideoMode.IDLE`），于是站立图形台上高 = 锚 0.6338，而它前后两腿——跳舞与 celebrate——都是 0.6338 × 1.2 = 0.7606：**慢回的 2 秒里她缩到 5/6（−16.7%），celebrate 入场又 ×1.2 弹回**，正是用户所见的「变小 → 变大 → 跳跃鼓掌」。v1.1.4 之前 IDLE 只出现在 STILL 相位与待机画面，从未夹在两个 ×1.2 段之间，这个分支差异一直不可见；两幕制把 RETURN 放进链条正中才暴露。
- **修复**：模式→缩放律的分发从舞台调用点抽进 **`AmyVideoSizing.slotScaleForMode(mode, clip)`**（与 v1.1.5 的 SlotVisibility 同一路数：律法只在一处、且是测试能直接调用的纯函数）——INVITE 走 `inviteSlotScale`（自有同值系数，其台上额外大小来自落位步进 0.95/0.80，非 slot scale），**其余四模式（DANCE / IDLE / CELEBRATE / CLAP）一律走 `danceSlotScale`**。舞台 specials 入场改调此分发（一行），跳舞三处入场原本就走 danceSlotScale 未动。效果：后奏链 跳舞 → 慢回站立 → celebrate → clap 的有效图形尺寸恒为 0.7606（× 盒律 0.952 = 台高 0.72405），任何切换点无尺寸台阶；连带 STILL 相位与待机静止图形也统一为跳舞尺寸（同一人、同一落位、同一盒——站立本就该是这个大小），邀请的大站位步进不受影响。资产零改动、零重打包。
- **回归测试**：`AmyVideoSizingTest` 新增 1 测——在出货包上钉 `slotScaleForMode` 的**有效图形尺寸**（figureHeight × 模式 slot scale）：IDLE(idle) / CELEBRATE(celebrate) / CLAP(clap) / 22 条 DANCE / INVITE(invite) 全部 = 0.6338 × 1.2（±1%），并钉旧律对照（plain slotScale × idle = 0.6338，恰为链尺寸的 1/1.2，复现缺陷）；今后任一模式的缩放律单独漂移此测必红。`AmyVideoWiringTest` 的 specials 钉随分发搬家改钉 `AmyVideoSizing.slotScaleForMode(mode, clip)`（注释同步），其余结构钉未动而过。单元测试 **606 个，0 失败**（605 基线 + 1）。
- APK：`MySing-v1.1.6.apk`，36,246,022 B，SHA-256 `e3852e04b4a239b0938dbedffd5a2c903d473715a44ee0c97f9dad5f81f7756b`，versionCode 97 / versionName 1.1.6（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。其余一切与 v1.1.5 相同（资产零改动，APK 与 v1.1.5 仅差 1 B 的代码差）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，样版待用户真机验。
- 设备侧待验：唱完后慢回站立全程与跳舞同尺寸（不变小）、celebrate 接上时不回弹变大；后奏链其余环节（celebrate 只跳一轮、长后奏全体提前入场、集体脚位）无回归；待机/静止画面她也成跳舞尺寸（同一落位的一致化，留意是否合意）。

## v1.1.7 — 伴舞插件包机制落地：秀颖、汉娜独立安装包（用户 2026-12-11 批准拼接后下令）

- **机制（此前只有意向、本版从零设计实现）**：伴舞包 = 独立签名的纯资产 APK（无代码加载）。契约在 `video/DancerPackContract.kt`：包名 `com.dannycom888.shieldkaraoke.pack.<名>`；包内一个 exported 标记 Activity 挂 intent action `com.dannycom888.shieldkaraoke.action.DANCER_PACK`（主 App manifest 以 `<queries>` 声明该 intent 保证 Android 11+ 可见性）；application meta-data `com.dannycom888.shieldkaraoke.pack.DANCER_KEY` = 注册表 key。资产布局与内置包完全同构：`assets/dancer_video/*.mp4 + *.accents.json`（invite/celebrate/clap/idle 四个 special 同名）+ `assets/picker.png`（选人卡头像，透明抠图）。
- **发现与信任（`video/DancerPackDiscovery.kt`，KaraokeApp.onCreate 跑一次）**：按 action 查包 → 读 meta-data key（必须是注册表已知 key 且非 modern）→ **签名校验**：包的签名证书 SHA-256 必须与主 App 自身证书一致（API 28+ GET_SIGNING_CERTIFICATES，低版本 GET_SIGNATURES；纯函数 `sameSigner` 比对）→ `createPackageContext` 取包 Context，目录经 `AmyVideoPack.loadCatalogue(assets)` 从包的 AssetManager 解析（原 `loadAmyCatalogue` 改为委托此泛化版）。任一步失败整包跳过、绝不崩。播放：`AmyVideoFigure` 新增 `assetContext` 参数，两个 ExoPlayer 以包 Context 构建，`asset:///` 遂解析进包内资产；Amy 路径 assetContext = null，行为逐字不变。
- **注册表运行时扩展**：`DancerKeys.installedPackKeys`（@Volatile，发现时写入），`ALL` 改为计算值 = [modern] + 已装包 key（按 LABELS 舞台序过滤/去重）；`isValid` 语义不变，服务端点歌/改伴舞校验、Ceremony.keeperIndex、手机页选人卡全部自动跟随。`Dancers.packDancers` 同理追加 TV 选人卡记录（resId = 0，卡面与后台改名行改渲染包内 picker.png 的 Bitmap；手机页三处卡片块改为按 `dancerKeysProvider` 动态生成，问号占位卡恒为每块最后一张）。选人顺序恒为 Amy → 秀颖 → 汉娜 →「?」。
- **拼接律按舞者分开（`DanceJoinLaw`）**：Amy 原律逐字不动（窗口 [250ms, 片长−1650ms]、淡化 300ms，既有无参 `windowFor/plan` 委托 AMY 律，DanceClipWindowTest 未改而过）；**包舞者 V1 律**（秀颖、汉娜同，用户 2026-12-11 先后批准「有点闪」修正版与汉娜样片「这种的接很漂亮」）：窗口 **[250ms, 9000ms]、淡化 150ms**。`forDancer`：ANCIENT / ANCIENT_GIRL → V1，其余 → AMY。图内四处 plan 调用与转向循环的 pass 边界淡化改走当前舞者的律；入场/special 淡化保持原默认。
- **结尾仪式**：完全泛化，无任何舞者特判——当前舞者的 celebrate/clap/idle 都从她自己的目录解析，v1.1.4 两幕制、v1.1.5 celebrate 播完门、v1.1.6 尺寸律对包舞者同等生效。**汉娜结尾规则（用户 2026-12-11 改版）**：汉娜的歌由**她自己** celebrate + 自己的 clap 循环收尾；`amy_hannah_clap_warp.mp4` 不进任何包、不被任何代码引用（全仓 grep 为零）；Amy 抱汉娜只保留在共享的集体鼓掌循环 / 集体邀请里，未动。待机画面仍只有 Amy（打包口径不变）。
- **秀颖包**（`pack-xiuying`，applicationId `com.dannycom888.shieldkaraoke.pack.xiuying`，DANCER_KEY=ancient）：20 条舞曲 dance-x1、x2–x6、x8–x15、x17、x18、x20–x23（x1/x23 为自然版母带，其余 warp；**x7/x16/x19 用户已删、未入包**）+ invite + celebrate + clap + idle，经 `tools/pack_xiuying_pack.py`（复用 pack_dancer_video 管线：重涂标准绿、512×800、锚 0.6338 归一）打包。**clap 循环**自 celebrate 母带切取：欢呼跳跃段在 0–~143 帧（脚离地），144 帧起脚不离地纯鼓掌；选窗 **frames 144–159（16 帧，0.667s）**，wrap 步 62.02 vs 内部均值 22.84 / 最大 26.82（双尺度同选；如实记：本片任何 ≥16 帧窗口的 wrap 都在 ~61–62 饱和——她的摇摆+发饰纹理运动使远帧无近同帧，准则实际选中的是最有活力的鼓掌窗，前 4 帧含她自鞠躬收势抬头、其后 12 帧直立连拍，无跳跃）；plain-cut + setpts 重置，**start_time = 0** 实测；源件 `dancers/redo-v2/actions/xiuying_clap_loop.mp4`（176,599 B）。picker.png 自 `xiuying-baseline-704x1232.png` 经管线同款重涂+应用内 ChromaKeyMath 抠图（α>0.5 包围盒 270×675，图形高 54.8% 与基准一致，无绿边）。APK：`MySing-Xiuying-Pack.apk`，26,360,200 B，SHA-256 `e9a918a3cf0ba014780cd1ffcce164585ec2dcecedd06b3f3dcbef45cc318a4c`，versionCode 1 / 1.0，签名证书同主 App（apksigner 实测）。包内资产 49 项（24 mp4 + 24 accents.json + picker.png）逐项核对。
- **汉娜包**（`pack-hannah`，applicationId `com.dannycom888.shieldkaraoke.pack.hannah`，DANCER_KEY=ancient_girl）：20 条舞曲 dance-h3–h8、h10–h23（**h1/h2/h9 用户已删、未入包**；h21 无 warp 版，源为生成原名 `media-generation-hannah-h21-fast-snaps-0-faee319f-….mp4`，经同名 json 元数据、提示词文件 h21 fast-snaps、审计图 h21_sheet.png、704×1232/240 帧四重核对确认）+ invite + celebrate + clap + idle，`tools/pack_hannah_pack.py` 同管线打包。**clap 循环**：celebrate 12–107 帧为欢呼跳跃段（避开），108–179 帧纯鼓掌；选窗 **frames 122–161（40 帧，1.667s，恰两个鼓掌周期）**，wrap 步 **17.32 vs 内部均值 17.37 / 最大 30.93**（几乎无缝）；start_time = 0 实测；源件 `dancers/redo-v2/actions/hannah_clap_loop.mp4`（352,309 B）。picker.png 自 `hannah-baseline-704x1232.png` 同法抠图（包围盒 311×674，54.7%）。APK：`MySing-Hannah-Pack.apk`，29,895,071 B，SHA-256 `a707a663492164e2f82187c9c811d4e4a6ec897d04d7dcc036f589530d591c8c`，versionCode 1 / 1.0，签名同主 App。包内资产 49 项逐项核对。注：dance-h23 仅测出 4 个 accent（该条前扑动作长段低运动），打包与重涂均正常，非故障。
- **主 App 改动清单**：新增 `video/DancerPackContract.kt`、`video/DancerPackDiscovery.kt`；改 `state/DancerKeys.kt`（运行时注册表）、`video/DanceClipWindow.kt`（DanceJoinLaw）、`video/AmyVideoPack.kt`（loadCatalogue 泛化）、`video/AmyVideoStage.kt`（assetContext + joinLaw）、`ui/Dancers.kt`（packDancers）、`ui/MainActivity.kt`（videoCatalogueFor / videoLiveFor 改名泛化、startSong 与 BPM 重建走当前舞者目录、舞台传包 Context 与拼接律、包头像卡面）、`KaraokeApp.kt`（发现接线、包头像 provider）、`server/KaraokeHttpServer.kt` + `server/PhonePage.kt`（动态选人卡）、主 manifest（`<queries>`）、`settings.gradle.kts`（include 两包模块）、`app/build.gradle.kts`（98 / 1.1.7）。包模块各含一个 PackMarkerActivity（onCreate 即 finish，仅作发现标记）。一处被迫偏差：包模块只用 `com.android.application` 插件——AGP 9.4 已拒绝 `org.jetbrains.kotlin.android`（"no longer required since AGP 9.0"），内置 Kotlin 足以编译标记 Activity，构建实测通过。
- **测试**：**624 个，0 失败**（606 基线 + 18 新：DancerKeysRegistryTest 4、DanceJoinLawTest 7（含秀颖/汉娜 10000ms → [250, 9000] 与 150ms 淡化双钉）、DancerPackContractTest 4、PhonePagePackCardsTest 3）。改钉仅 AmyVideoWiringTest（门函数改名、目录解析行、playerContext、plan 传律、边界淡化传律——均为重构后形状，计数钉 2/2/4 等未变）；DancerKeysTest / DanceClipWindowTest / PhonePageTest 未改而过（Amy 口径逐字保持的证据）。
- APK：`MySing-v1.1.7.apk`，36,246,061 B，SHA-256 `512d5aee1addc73b924964619236cc6e3de77ff7836c14fb1945ddbb22dd1617`，versionCode 98 / versionName 1.1.7（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，三包同证，apksigner 逐一实测）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，待用户真机验。
- **安装顺序**：先装主 App v1.1.7，再装秀颖包、汉娜包（两包顺序不限；包可独立卸载，卸载后该舞者自动从选人列表消失、已排队条目回落默认）。设备侧待验：装包后 TV/手机选人列表出现秀颖、汉娜（顺序 Amy→秀颖→汉娜→?）；点她们的歌：邀请→开唱退回跳舞、拼接无闪（V1 律）、结尾慢回→本人 celebrate 一次→本人 clap（长后奏全体提前入场仍为共享集体版）；v1.1.6 的尺寸连续性在她们身上同样成立；卸载包后列表回落干净。

## v1.1.8 — 当前行末字缺失修复 + 集体脚位抬升改 GL 内交付 + 歌词窗下方只留三行（用户真机反馈 2026-12-11 07:44–07:47）

- **缺陷 1（正在唱的行高亮处缺一两个字）**：用户截图 A/B（《流星雨》）：当前行「你有了我 再也不会迷路方[向]」末字**向**、「牵你手 跟着我走风再大又怎[样]」末字**样**完全不渲染——底色（青）与扫光（金）两层都缺（单 Text 单布局双层绘制，缺的是布局本身的字）。
- **先量后修（数据层清白）**：真源文件 `karaoke-convert/output/music chinese boy/F4 - 流星雨.lrc` 两行逐字核对——末字都在文本里且都有正常演唱窗口：样 窗口 [58.49s, 58.94s]、向 窗口 [66.05s, 66.65s]，均由行尾的空结束标记片段界定；LrcParser 解析后 text 完整、charWindows 每字一窗、末窗恰为上述区间（`LastCharSweepTest` 以文件原文两行钉死）。**病根在当前行的 fit 测量**：① 测量用裸 TextStyle（只有字号+粗细），实际渲染的 Text 却合并了环境样式——App 是裸 `MaterialTheme{}`，其 LocalTextStyle = 默认 Typography.bodyLarge，带 **letterSpacing 0.5sp**，一行 14 字 ≈ 多出 7dp 真实宽度，测量全然不知；② fit 假设字距随字号线性缩放，平台在小字号下逐字 advance 取整使实际布局再宽出一两个百分点。两者合计令真实布局比测量宽约 3%，而 fit 恰把行宽压到带宽的 ~96.7%——超出部分被单行布局（maxLines=1、softWrap）把末字折到永不绘制的第二行。侧行幸免：它们以 scale=1 渲染、留有 ~7% 余量，从不贴边。
- **修复 1**：① CurrentLine 与 SideLine 的测宽一律改为 `LocalTextStyle.current.merge(...)`——与 Text 实际渲染同一有效样式（`LyricsFitStructureTest` 源码钉：两处 measure 都必须合并环境样式）；② 当前行改走新纯函数 **`LyricFit.fittedFontSize`**：在 `scaleFor` 的收缩上再乘 **`CURRENT_LINE_FIT_SAFETY = 0.97`** 安全边距（仅当 fit 真的在缩行时；不缩行时原尺寸不动；极端长行安全边距骑在 MIN_SCALE 之上——保全字优先于最后 3% 字号）。事故几何回归（Note10+ 密度 1.5、带宽 544px、合并样式后实测自然宽 ≈577.5px）：旧公式给 26sp（渲染占带宽 ~98.5%，折字区），新公式给 **25sp**（渲染 ≤ 97% 带宽）。歌词的颜色、布局、缩放律其余一律未动。
- **缺陷 2（全体出来脚遮按钮，v1.1.4 抬升律未生效）**：截图 C（集体鼓掌循环）逐像素实测（1520×720 图，App 密度 1.5）：三人脚底行 **Amy 靴 644 / 秀颖鞋 644 / 瓦力脚 645 px**；金色按钮（伴奏中）顶行 **648 px** = 按钮布局顶边 = 舞台底边；光晕可见顶边 ≈ **630 px**（按钮上方亮度自 630 行起跳升）——**脚比光晕可见顶还低约 14px，脚正站在光晕亮环上**。出货素材本身无错：group-invite / group-clap 以 App 自家抠像公式（chroma 距离 smoothstep 0.20–0.34）逐帧实测，脚底行 = 帧高 **0.9922 / 0.9953**，与常量 0.994 一致。由脚底行 + 0.995 反推渲染盒底边 ≈ **647 px ≈ 舞台底边 648**——即 v1.1.4 推导的 ≈17.7dp 抬升在真机上**约等于 0**：抬升当年是以 Compose 的 placement offset 交付的，而 z-order-on-top 的 GL Surface 不跟随该偏移（独唱台从无此病：它的几何全在渲染器内部算）。布局链其余环节逐一核对无误（舞台 Box 确在 weight 1f、GroupScene 确挂在舞台内、盒宽被 Column 横向 padding 钳制只影响宽度不影响底边）。
- **修复 2（抬升改在渲染器内交付，推导律一字不变）**：`GroupScene` 去掉 `.offset(...)`，改为把图盒**加高一个 raise**（高 = boxHeightDp + raiseDp），并把 raisePx（同一 `GroupStage.floorRaiseDp(groupW)` 调用，结构钉计数仍为 1）传给 `GroupVideoFigure` → 渲染器；`GroupChromaRenderer` 每帧按新纯函数 **`GroupStage.viewport(表面宽, 表面高, raisePx)`** 设置 glViewport：内容保持 1216/640 精确宽高比、底边抬到表面底边之上 raisePx 处（表面太矮时等比缩小居中 letterbox），抬升带内保持透明清除。交付后脚线 = 舞台底边之上 raise + 脚自有下边距 = 光晕顶之上恰 FEET_GAP_DP 6dp（推导恒等式由 GroupStageTest 原样钉住，新增 viewport 三测：Note10+ 几何 1092×601/raise 27px → viewport (0, 27, 1092×574)、脚线 ≥ (14+6)dp×1.5−1px；矮表面 letterbox (1000×400/20) → (139, 20, 722×380)；退化表面空 viewport）。附带收益：渲染宽高比从此由 viewport 锁死，设备上曾有的约 5% 横向拉伸一并消失。
- **追加（用户同轮口径：下方只留三行）**：`LyricsWindow.BELOW_MAX` 24 → **3**——当前行下方最多三行，第四行起不再显示；当前行 40% 锚点与上方两行不动，多出的空间留在底部为空（LyricsWindow.compute 的 spacer/above 算法未动，窗口用高自然变小、余下即空）。LyricsWindowTest 相应改钉（紧凑舞台 2 上 + 3 下、任意高度 below ≤ 3、高舞台用高 < 台高即「空着」断言；退化回退窗 below=3 与新上限自洽）。
- **测试**：**636 个，0 失败**（624 基线 + 12：LyricsWindowTest +1 净增、LyricFitTest +3、LastCharSweepTest 3、LyricsFitStructureTest 2、GroupStageTest +3；结果 XML 逐项核对）。注：首轮全量曾报 637 中 1 失败，恰逢出口 CA 证书轮换把 truststore 写坏一半（121 张证书只导入 17 张）的时间窗，强制重建 truststore 后全量重跑全绿、失败未复现。
- APK：`MySing-v1.1.8.apk`，36,246,051 B，SHA-256 `0bc7a58f555a631ad018fddad4d95196cd18232fd83a2f9cbbf6d0cc47eabfc2`，versionCode 99 / versionName 1.1.8（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。秀颖/汉娜两个包未动、无需重打。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，样版待用户真机验。
- 设备侧待验：唱《流星雨》当前行末字（样/向）完整显示、金扫光能扫到末字；集体两场（后奏全体鼓掌、曲终全体邀请）脚线在按钮光晕之上留约 6dp 间隙、人物比例不再横向拉伸；歌词窗当前行下方只有三行、底部留空、当前行位置不跳。

## v1.1.9 — 选人头像统一改大头徽章（圆底 + 大光晕）：主 App + 秀颖/汉娜包重打（用户 2026-12-11 定版）

- **缘起与定版过程**：用户：「秀颖的图标就是她的大头像，以后全部人物都一样」→ 样图 v1（满幅头肩）被否：「把他的头像再缩小，不然的装上去又被裁边了」→ v2（头像占幅 ~78%、四周留边）→ 用户加规格：「头像下边做成圆形，向外大量发光」→ v3（圆底 + 暖光晕）→「光晕再大」→ **v4 定版**（用户回「好」）。本版把 v4 规格 rollout 到全部三位现役舞者；「?」占位与一切行为未动。
- **图标规格（定版，即日起全员统一）**：640×640 RGBA。抠好的头肩像缩放 560×560 置于 (40, 6)；圆形遮罩 ellipse [85, 85, 555, 555]（1.2px 软边）乘入 alpha（圆外不留像，下边呈圆弧收尾）；光晕在像之后：填充 ellipse [70, 70, 570, 570] 暖色 (255, 236, 190)，64px 模糊层叠两遍 + 30px 模糊层一遍，向外大量发光。配方固化为 **`tools/make_head_icon.py`**（measure / key / icon / preview 四个子命令）——以秀颖定版文件双向验证：`icon` 子命令对她的抠图重跑与 `xiuying_head_icon_v4.png` **逐像素一致（max diff 0）**；`key` 子命令对其原图同裁切重跑与既有抠图 `xiuying_head_icon.png` 亦逐像素一致。未来姿三四郎/瓦力包一律走此脚本同规格。
- **抠图（key）方法**：最高清绿幕站姿原图裁正方形头肩区 → 归一 640×640 → 绿优势抠像（d = G − max(R,B)；alpha = clip((70−d)/55)；溢色抑制 spill = clip((d−15)/55)，G 向 max(R,B) 拉回 90%）。裁切口径：边长 ≈ 0.380 × 人物高、上沿 = 头顶 − 0.027 × 人物高、水平以头部区中心对齐（即秀颖定版裁切 (337,110)-(977,750) 的同比例推广）。三人的最终图标与抠图并置于 **`dancers/redo-v2/icons/`**（`<名>_head_icon.png` + `<名>_keyed.png`）。
- **秀颖**：定版文件 `xiuying_head_icon_v4.png` 原样用作图标（源：`media-generation-xiuying-stance-solo-…webp` 1296×1952，裁 (337,110)-(977,750)）。包内 `assets/picker.png` 替换（APK 内抽出与定版文件 md5 一致），包 versionCode 1 → **2** / versionName 1.0 → **1.1**（包名、meta-data、签名不变，覆盖安装即更新）。APK：`MySing-Xiuying-Pack.apk`，26,560,844 B，SHA-256 `aec9e0bf0e5dcb92dccf402aa0e135f1f76fd1c2c7ce4cb67754804d50a6a815`。
- **汉娜**：源 `media-generation-hannah-stance-solo-0-32689c1c-….webp`（1296×1952；人物框 x 288..1005、y 221..1774）。她的双环髻比圆盘宽：标准口径裁切 (353,179)-(943,769) 出的图标里发髻与粉花被圆切掉、且两髻间背景残留会在亮光晕上显青灰污点——目检不过，遂按脚本文档的两项舞者级调整：① 扩裁至 **(248,6)-(1048,806)**（k = 0.80，髻顶距圆心 246 < 有效半径 260，整髻 + 双粉花入圆）；② key 加 **`--clean-bg`**（对绿优势区连通域标记，凡触裁切边界者即背景、alpha 强制 0；髻环孔等封闭背景与人物边缘仍走原斜坡）——绿青残留像素 4618 → 471（余为髻环内沿类封闭区）。目检通过：双髻双花完整入圆、脸大而正、无绿边、髻间为干净奶油光晕。包 picker.png 替换（APK 内 md5 一致），包版本同升 2 / 1.1。APK：`MySing-Hannah-Pack.apk`，30,007,310 B，SHA-256 `e81033cbb4e18c51363a52df7908c3d315f1796af0cbee41742ce48b1cff41b0`。
- **Amy（主 App v1.1.9）**：无 redo-v2 站姿 solo 生成图，源用用户原图 `~/workspace/user/files/1796708191066_11_y5wp.png`（784×1360，绿幕；人物框 x 27..756、y 198..1231），裁 **(197,170)-(590,563)** 同口径抠像 + 同配方。目检通过：脸大而正、金耳环在圆内、切出干净（数值核：不透明区包围盒 103..537 × 86..554，与秀颖定版 105..535 × 86..554 同律）。落位：替换 `app/src/main/res/drawable-nodpi/dancer_modern_woman.png`（原 199×600 全身抠图 → 640×640 徽章；该 drawable 按 Dancers.kt 口径仅供选人卡与手机页头像，APK 内对应资源抽出与新图标**逐像素一致**，aapt 仅重压缩字节）。主 App 除此资产外零改动，versionCode 99 → **100** / versionName 1.1.8 → **1.1.9**。
- **测试**：**636 个，0 失败**（与 v1.1.8 同数——无任何测试钉住 picker 资产内容，AmyVideoKeyGateTest 钉的是 dancer_video 视频资产、未受影响，故无改钉）。
- APK：`MySing-v1.1.9.apk`，36,528,893 B，SHA-256 `982946bca84d12191997d8c7265ede66f2f0696a15a112445ec65b26fcae09c5`，versionCode 100 / versionName 1.1.9（aapt 实测）；三包签名证书 SHA-256 均为 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 逐一实测）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，待用户真机验。
- **安装说明**：顺序不限、互相独立——主 App v1.1.9 与两个包（均 1.1）各自覆盖安装即可（包的发现/契约未动，新主程序认旧包、新包在旧主程序上亦只是头像不同；三者都装齐才是全员新头像）。设备侧待验：TV 与手机选人列表三人均为大头徽章、圆底光晕不被卡片裁边；其余播放/结尾行为与 v1.1.8 一致。

## v1.1.10 — 图标与选人像分槽：选人恢复全身、徽章改任包图标 + 改名行冗余「默认：」注修复（用户真机纠正 2026-12-11 09:57）

- **缘起**：v1.1.9 把大头徽章放进了「选人像」槽位（包内 `assets/picker.png` 与主 App 的 Amy 选人 drawable），用户在后台改名页截图指出：汉娜行变成徽章、与 Amy/秀颖的全身像不一致，并定性：「汉娜在选择里应该是全身，我改的是图标」。本版确立分槽口径，此后全员统一：**选择 = 全身**（一切选人面：TV 选人卡、手机页选人卡、后台改名行）；**图标 = 大头徽章**（包在应用列表/设置里的 app 图标）。主 App 自己的启动图标不属于此口径，未动（仍 `@mipmap/ic_launcher`）。
- **使用面 → 资产映射（before → after）**：TV 选人卡 `TvDancerPickCard` 与后台改名行 `AdminDancerRow`——内置舞者走 `Dancer.resId`（Amy = `drawable/dancer_modern_woman.png`），包舞者走 `KaraokeApp.packPortrait(key)` = 包内 `assets/picker.png` 经发现时读入的字节（`DancerPackDiscovery` 只把它当头像字节读，不作他用，契约未动）；手机页选人卡走 `KaraokeApp.dancerImage(key)`（同一两路来源，缩放至高 300px 后经 `/dancer-img/` 服务）。三面共用同一来源，故恢复来源即三面齐正。包 app 图标：两包 manifest 此前**根本没设** `android:icon`（系统默认图标）→ 本版 application 与标记 Activity 同设 `@drawable/pack_icon`。
- **恢复全身（逐字节还原 v1.1.7 定版）**：两包 `assets/picker.png` 与 Amy drawable 均自 git 641cf62（= 690e51c 同 blob，v1.1.9 未动前的全身版）原样恢复——秀颖 picker 704×1232（管线自基准图重涂+抠图，图形高 54.8%）、汉娜 picker 704×1232（54.7%）、Amy drawable 199×600 全身抠图。成品核验：两包内 picker.png 抽出 md5 与恢复源**逐字节一致**；主 APK 内 Amy drawable（res/qk.png）与恢复源**逐像素一致**（aapt 仅重压缩）。
- **徽章转任包图标**：`dancers/redo-v2/icons/{xiuying,hannah}_head_icon.png`（v1.1.9 定版文件）复制为两包各自的 `src/main/res/drawable-nodpi/pack_icon.png`，manifest 的 application + 标记 Activity 双设 `android:icon="@drawable/pack_icon"`。核验：aapt badging 两包 application icon 均指向该 PNG 资源；二进制 manifest 里 application 与 activity 的 icon 均为同一资源 id；APK 内图标资源与定版徽章**逐像素一致**（max diff 0）。Amy 无独立 App，徽章不落位（其 `amy_head_icon.png` 仍存档于 icons/ 备用）；`tools/make_head_icon.py` 规格不变。
- **缺陷（改名行冗余注）**：行逻辑原为 `customDancerNames.containsKey(key)` 即显示「默认：X」——只看**有没有存档条目**、不看条目值。改名对话框预填当前名且保存即原样落盘（`Prefs.setCustomDancerName` 对任何清洗后非空名都存，包括与默认一字不差的名），用户机上秀颖恰存有一条值 = 默认名「秀颖」的条目，于是她的行在显示名之外又挂一条「默认：秀颖」——纯重复；Amy、汉娜无条目故无注，三行遂不一致。**修复**：`DancerNames` 新增纯函数 **`defaultNameNote(key, lang, customNames): String?`**——当前显示名与默认名（同语言下）**实际不同**才返回默认名供注、否则 null；`AdminDancerRow` 改走此函数。注的本意（改过名时还能看到出厂名）保留：如改成「阿姐」仍显示「默认：秀颖 / Default: Xiuying」；存档条目为空白（display 本就回落默认）同样不注。Prefs 存储格式未动，用户机上那条等值条目从此不再显注（行间恢复一致，无需清数据）。
- **版本**：主 App versionCode 100 → **101** / versionName **1.1.10**；两包 versionCode 2 → **3** / versionName 1.1 → **1.2**（包名、meta-data key、签名不变，覆盖安装即更新）。
- **测试**：**640 个，0 失败**（636 基线 + 4 新：DancerNamesTest 的 defaultNameNote 四测——无条目不注、等值条目不注（事故原案）、真改名才注且双语正确、空白条目不注）。无改钉。
- APK：`MySing-v1.1.10.apk`，36,246,062 B，SHA-256 `2910452476c7b0ae80530968149079cdc2afdd0e1fc5d9df7372170f3cdbadd7`，versionCode 101 / 1.1.10；`MySing-Xiuying-Pack.apk`，26,779,980 B，SHA-256 `e6db19429fe5096ae5210823b8e3ea924d8b21263c012dff04fb04a1bf66e131`，versionCode 3 / 1.2；`MySing-Hannah-Pack.apk`，30,284,416 B，SHA-256 `8a26c9580ab5bbe9fe5d65846a124d07168e78375ea257cd92a52d04522c4c79`，versionCode 3 / 1.2。三者签名证书 SHA-256 均为 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 逐一实测；aapt badging 逐一实测）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，待用户真机验。
- **安装说明**：顺序不限、互相独立，三个文件各自覆盖安装（主 App 1.1.10 + 两包 1.2）。设备侧待验：TV/手机选人卡与后台改名行三人均为全身像；改名行不再出现冗余「默认：秀颖」（若把谁改成别的名字，该行仍应显示「默认：原名」）；两包在应用列表/设置里显示各自的大头徽章图标；播放/结尾行为与 v1.1.9 一致。

## 包 1.3 — 选人像紧裁：全身像改按人物包围盒裁切、人物占幅 55% → 96%（用户真机截图 2026-12-11 11:35，仅两包、主 App 不动）

- **缺陷**：TV 选人框截图里秀颖的全身像明显比 Amy 矮一截。实测证实：Amy 的选人 drawable 是紧贴人物的抠图（199×600，人物基本满幅），而两包 v1.1.10 恢复的 `assets/picker.png` 是 704×1232 的基准图整幅画布——人物只占画布高 **54.8%（秀颖）/ 54.7%（汉娜）**，其余是抠成透明的绿幕边距；同一个卡片盒里按整幅缩放，人物自然只剩一半高。汉娜包同病。
- **修复**：两包 picker.png 按 alpha 包围盒紧裁 + 四边 ~2% 留白（alpha 为二值、阈值 0/5/10 包围盒一致，无杂点）：秀颖 alpha 框 x 217..486、y 430..1104（270×675），裁 (212,416)-(492,1119) → **280×703**，人物占幅 0.548 → **0.960**；汉娜 alpha 框 x 196..506、y 430..1103（311×674），裁 (190,417)-(513,1117) → **323×700**，占幅 0.547 → **0.963**。裁后目检全身完整：秀颖金簪尖、粉花簇与垂珠流苏、裙摆、双鞋俱在框内；汉娜双环髻与粉花、衣摆裤脚、双鞋俱全。透明底与人物本身一像素未改，只去掉四周透明边距——与 Amy 紧裁抠图同一行为，主 App 无需改动（选人卡读到的就是新 picker.png 字节，契约未动）。
- **版本**：两包 versionCode 3 → **4** / versionName 1.2 → **1.3**（包名、meta-data key、图标、签名不变，覆盖安装即更新）。主 App 保持 101 / 1.1.10 不动。
- APK：`MySing-Xiuying-Pack-1.3.apk`，26,764,064 B，SHA-256 `0fb89620ff4c50630d012d0e93a3e95043dd2250f55446576e5e535a3d304601`；`MySing-Hannah-Pack-1.3.apk`，30,270,667 B，SHA-256 `a5b316cf7fb8e4e7dc856f87a47fe0da3e983ebdf40de0184d0cada5ff4e8eed`。aapt badging 实测两包均为 versionCode 4 / 1.3、包名不变；apksigner 实测签名证书 SHA-256 均为 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore）；APK 内 `assets/picker.png` 抽出实测尺寸/占幅与源文件一致（280×703 / 0.960、323×700 / 0.963）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，待用户真机验。
- **安装说明**：只装两个 1.3 包即可（文件名带版本号，与旧包文件不混淆），主 App 不用重装。设备侧待验：TV/手机选人卡里秀颖、汉娜全身像与 Amy 等高（同一卡片盒内人物满幅），后台改名行三人像高一致。

## v1.1.11 — 选人像人物归一化：三人重排到同一画布、人物等高同底线（用户真机截图 2026-12-11 11:58，仅主 App、两包不动）

- **缺陷**：装完 1.3 包后 TV 选人框截图：Amy 高、秀颖/汉娜全身但明显矮一截、底线对齐。实测（用户截图 1520×720，梯度法量人物轮廓）：Amy 人物高 **152px**、秀颖 **123px**、汉娜 **123px**，三人底边同在 ~485（比值 0.81）。素材本身没错：1.3 picker.png 人物占幅已量实 0.960/0.963，Amy drawable（199×600）人物占幅 0.837——若同一盒内按图高 Fit，三者人物高应为 Amy 152、秀颖/汉娜各 ~175，实测却反低至 123。即：三种来源（drawable-nodpi 的 painter 路径 vs 包 PNG 的 decodeByteArray 位图路径、各自的宽高比与人物占幅）漏进了卡片绘制，同一 `height(104.dp).aspectRatio(0.78)` + `ContentScale.Fit` 盒子并没把三人落到同一人物高。（注：后台改名行的定宽高盒里包像不缩——问题出在选人卡这条绘制路径与来源形状的相互作用上；本版不纠缠具体机制，改从结构上消除全部自由度。）
- **修复（结构性）**：新增纯函数 **`ui/FigureNorm.kt`**——共享画布 **336×720**，人物框固定为 y [14, 705)（高 **691**，占幅 0.96，与 1.3 紧裁同律）、底边对齐、水平居中；`figureBox()` 求 ARGB alpha 包围盒（阈值 10，右/底 exclusive），`placement()` 给出等比缩放 + 平移（人物绝不拉伸）。`KaraokeApp.pickerPortrait(dancer)` 把每位舞者的源像（Amy 走 decodeResource、包走 packPortrait 原始解码）按此重排到共享画布、并统一盖上本机 densityDpi 密度戳，结果按 key 缓存——归一化后三张图在尺寸、宽高比、人物占幅、密度上**全无差别**，卡片绘制再没有任何可依赖的来源差异，人物等高由构造保证。TV 选人卡 `TvDancerPickCard` 与后台改名行 `AdminDancerRow` 合并为单一分支：只画 `pickerPortrait` 位图（原 Amy 的 painterResource 分支与包的 packPortrait 分支俱废）；手机页 `dancerImage()` 同步改走归一化图，三面一致。占位「?」卡未动（其剪影本就按同一 figureH 盒绘制）。
- **归一化实测（真实素材离线同律重排）**：Amy 源框 (7,83)-(192,585)、缩放 1.3765；秀颖 (5,14)-(275,689)、1.0237；汉娜 (6,13)-(317,687)、1.0252——三人归一化后 alpha 包围盒 y 均为 14..705（高 691–692，±1 为重采样取整），水平跨度俱在画布内、无一裁切。
- **离线渲染预览（交付前自检）**：以真实素材 + 同一 FigureNorm 数学 + 代码的 dp 几何（密度 1.75、对话框 0.82 宽、卡片图盒 104dp × FRAME_ASPECT 0.78、名字/提示行同规格）在用户屏幕尺寸 **1528×736** 复刻选人框，存 **`picker_preview_v1111.png`**。梯度法实测三人人物高：**Amy 172px、秀颖 175px、汉娜 174px**（顶边齐 297–298、底边齐 468–471；理论值同为 691/720 × 182 = 174.7px，±3px 为重采样软边上的梯度阈值噪声）——等高成立，不再重演 152 vs 123。
- **版本**：主 App versionCode 101 → **102** / versionName **1.1.11**；两包保持 1.3 不动、不重打。
- **测试**：**647 个，0 失败**（640 基线 + 7 新：FigureNormTest——包围盒 exclusive 边界、阈值 alpha 不计、全透明 null、三位舞者真实源几何的落位（高 = FIGURE_H、底 = FIGURE_BOTTOM、居中、整源不裁）、三人同高同底线断言）。无改钉（无测试钉住旧卡片双分支结构）。
- APK：`MySing-v1.1.11.apk`，36,246,054 B，SHA-256 `591c8abbb69c85c35a0d23f03d1da0dfee0b8c52689610f848e11b3dc7a2c7f4`，versionCode 102 / versionName 1.1.11（aapt 实测）；签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，待用户真机验。
- **安装说明**：只装主 App v1.1.11 一个文件，两包（1.3）不用重装。设备侧待验：TV 选人框三人全身等高、底线齐；后台改名行与手机页选人卡三人像高一致；播放/结尾行为与 v1.1.10 一致。

## v1.1.12 + 包 1.4 — 选汉娜闪退修复（包舞者播放路径）+ 选人像换动作姿势、汉娜选人像 ×0.88（用户真机报告 2026-12-11 12:48）

- **事故**：用户装 v1.1.11 + 两包 1.3 后报：「现在更糟，一选择汉娜整个程序闪退」。选人框本身渲染正常（此前截图为证），崩溃发生在点选确认之后。同一时刻的后台诊断截图（12:48）显示的是重开后 Amy 填充曲的音频层错误（`ERROR_CODE_FAILED_RUNTIME_CHECK` / `IllegalArgumentException`，sink=plain-retry 已自愈、READY 播放中）——那是自 2026-11-15 起反复出现的老问题（自定义音频构建首试失败、粘性降级），与本次闪退无关，不在本版处理范围。
- **排查（已证实部分）**：点选→绑定→包目录加载→播放器/舞者装配全链逐行审计：`DancerPackDiscovery` / `DancerPackContract` / `KaraokeApp`（packPortrait/pickerPortrait/normalizePortrait）/ 选人对话框 / `orderFromTv` → `startSong` / `AmyVideoFigure` 全部效果 / `ChromaKeyRenderer` / 调度与拼接数学——所有查表均有空值防护，全链唯一的 `!!`（发现逻辑的 `key!!`）由 isPackKey 守卫，**不存在汉娜专属的抛异常点**。数据面全清：两包各恰 20 支舞曲 + invite/celebrate/clap/idle，目录字段全在界内（汉娜 h23 仅 4 个重音、feet_v 0.08，属温和离群、在界内）；两包 manifest 的 meta-data DANCER_KEY 正确（`ancient` / `ancient_girl`）；已发 1.3 APK 内每个资产与包源**逐字节一致**；三家目录全部 MP4 探测：全为 H.264 High 512×800 yuv420p 24fps 单流无音轨（Amy 两支集体片 1216×640 除外）。新增 JVM 复现测试 `PackPlaybackPathReproTest` 以**三位舞者的真实已发数据**驱动同一套纯逻辑（目录解析、specials、dancePool/pickNext/DanceRotation 在 45–180 BPM 共 12 档全程走完、各自拼接律下的 DanceClipWindow 计划、尺寸、真实 picker.png 像素的 figureBox/placement）——**全部通过**。结论：缺陷不在包数据、目录解析、选曲/轮换、拼接律数学、尺寸与选人像归一化里。且记录在案：**包舞者播放自 v1.1.7 起从未在真机验过**（v1.1.7 条目即写明设备侧待验，v1.1.8–v1.1.11 只验了选人/后台画面）——12:48 这次点选是记录上第一次真机尝试用包舞者唱歌。
- **首要嫌疑（无法离线证实，如实标注）**：全链中唯一「包专属、从未真机验证」的运行时相互作用——`AmyVideoFigure` 此前用**包的外来包上下文**（`createPackageContext`）构建两台 ExoPlayer（渲染器、编解码适配、轨道选择全套都建在外来上下文上）。Amy 的 assetContext 恒为 null（本机上下文，一路真机验证至今），故免疫；**秀颖走的是完全同一条路径——同一缺陷类别对她同样成立**，无任何秀颖专属的数据缺陷；本次只是汉娜先被点到。本版按此嫌疑修复，并叠加纵深防御：即便真因在别处，包舞者失败今后只降级、不再带走整个程序。
- **修复（主 App）**：① **播放器构建回归本机上下文**（`video/AmyVideoStage.kt`）：两台播放器恒用本地 context 构建（与 Amy 久经真机验证的构造逐字相同）；包上下文只经 `DefaultMediaSourceFactory(DataSource.Factory { AssetDataSource(assetContext) })` 作为**资产数据源**进入——AssetDataSource 只取其 AssetManager（即发现逻辑启动时已成功读取的同一资产），`asset:///` 仍解析进包内。media3 1.8.1 字节码核过：AssetDataSource 只有 Context 构造、内部只存 `context.getAssets()`。② **驱动效果全线设防**：新增 `runDriverGuarded`，specials 进入、dance 进入、播放/暂停、steering 循环四个 LaunchedEffect 的主体全部经它执行——异常（CancellationException 原样重抛，效果销毁语义不变）一律改走 onVideoError 报告，不再有异常逃出协程杀死进程。③ **失败降级到 Amy（会话粘性，同音频阶梯哲学）**（`ui/MainActivity.kt`）：新增 `packVideoFailedKeys` + `effectiveVideoKey()`——目录、存活判定、台上人像的 assetContext 与拼接律**全部经有效 key 解析**，降级后整首歌在每一处都是 Amy，不会出现拿一家目录读另一家资产的半吊子状态；歌曲人像的 onVideoError 改走 `onSoloVideoError(dancer.key)`：包舞者首次失败 → 记入失败集，且若台上正是她的歌，立即按 startSong 同法从 Amy 目录重选舞步（池/轮换/rotation 一并重建），人像重组后即有与新资产匹配的片段；已降级者的再次失败（即 Amy 本人失败）才落 `amyVideoFallback` 的会话兜底。空闲人像的 onVideoError 保持原样直落兜底。
- **同批已批的选人工作**：④ **汉娜选人像 ×0.88**（`ui/FigureNorm.kt`）：新增 `HANNAH_HEIGHT_SCALE = 0.88f` 与 `heightScaleFor(key)`（仅 ANCIENT_GIRL，其余 1f），`placement(box, heightScale)` 高度按系数缩放、**底边仍落 FIGURE_BOTTOM**；`KaraokeApp.normalizePortrait` 按舞者 key 传入。⑤ **画布加宽 336 → 600**：1.4 的动作姿势选人像很宽——秀颖定版姿势 546×656，等高放置需 575px 宽，旧 336 画布会把她伸开的手绘出界裁掉；汉娜 404×678 在 0.88 下需 362px。加宽后人物框（高、底线）分毫未动，卡片 Fit 只是把更宽的位图等比装入，三人人物高与 v1.1.11 定版完全一致（复现测试新增断言：整源左右不裁切）。
- **包 1.4**：两包 `assets/picker.png` 换为用户已批准的动作姿势定版（秀颖 ← `pickcand_X3_3.2.png`、汉娜 ← `pickcand_H5_5.0.png`，紧裁透明底原样）；APK 内抽出与定版文件 **SHA-256 逐一一致**。两包 versionCode 4 → **5** / versionName 1.3 → **1.4**（包名、meta-data、图标、签名不变）。
- **改钉（如实登记）**：`AmyVideoWiringTest` 三处——门控/目录两针改钉有效 key 针（`effectiveVideoKey(dancerKey) == …`）；`ExoPlayer.Builder(playerContext)` 与 `val playerContext = …` 两针反转为不存在断言 + 新增 `AssetDataSource(assetContext)` 针；`ExoPlayer.Builder` 计数 2 → **1**（两台播放器共用 `buildFigurePlayer()` 一处构建表达式）；`AmyVideoPack.dancePool(` 与 `amyDanceRotation = DanceRotation(` 计数 2 → **3**（第三处即 onSoloVideoError 的降级重选，与 startSong 出生点、测速重建点并列，属刻意新增）。`FigureNormTest` 更新两包 1.4 几何针（秀颖 546×656 全幅框、汉娜 404×678 全幅框按 0.88 落位）、新增 heightScaleLaw 与三人同底线/汉娜较矮断言。
- **版本**：主 App versionCode 102 → **103** / versionName **1.1.12**。
- **测试**：**650 个，0 失败**（647 基线 + PackPlaybackPathReproTest 2 + FigureNormTest 的 heightScaleLaw 1）。
- **离线渲染预览（交付前自检）**：以新素材 + FigureNorm 同律（600×720 画布、汉娜 0.88）在本地重排三人选人像，存 **`picker_preview_v1112.png`** 并亲眼核过：三人均为动作姿势、秀颖双手完整不裁、脚底同线；数值实测人物高 Amy **691** / 秀颖 **691** / 汉娜 **608**（= 691 × 0.88），底边同为 705。
- APK：`MySing-v1.1.12.apk`，36,262,445 B，SHA-256 `4a33b699b549b5ab996723f31c2ab83519abc0cf7bdb8509c55c3b7877f063b7`，versionCode 103 / 1.1.12；`MySing-Xiuying-Pack-1.4.apk`，26,800,062 B，SHA-256 `458fca95210e3ea9a80bf64af4d7369cede5ee1001fe723a97814b225f7fe558`，versionCode 5 / 1.4；`MySing-Hannah-Pack-1.4.apk`，30,208,994 B，SHA-256 `05a56c0c35a1264c82ff440f377a40c638b1f8440d9f18b9eadc82d956e37bf9`，versionCode 5 / 1.4。三者 aapt badging 逐一实测；签名证书 SHA-256 均为 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 逐一实测）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交。
- **安装说明**：三个文件各自覆盖安装（主 App v1.1.12 + 两包 1.4）。设备侧待验（本版的核心验收）：选人框点**汉娜**点唱一首——应正常开唱、汉娜跳舞、不闪退；**秀颖**同样点唱一首验一遍；选人框里秀颖/汉娜是新动作姿势、汉娜比另两人略矮一点、脚底同线。万一某位包舞者的视频在真机上仍有问题，本版的行为应是她的歌自动改由 Amy 跳（程序不死），请把当时的后台诊断截图发回。

## 包 1.5 — 秀颖包加第 21 支舞：太空步 dance-moonwalk（用户点选批准 2026-12-11 17:56–17:58，仅秀颖包、主 App 不动）

- **缘起**：用户在瓦力太空步词三连拒后改命秀颖试跳——探针（浮空版）动作不对被否；MJ 力学版动作对了但中段脸漂向 MJ 本人被否；去名重试版（只写后滑力学、不点名 MJ + 明文保脸条款）脸检五帧对照全过、动作读对，用户 17:56 亲口「好加进去吧」。本版把该定版（`xiuying_moonwalk2_natural.mp4`）打进秀颖包作第 21 支舞。另记：本项第一次执行在一次例行资产哈希快照时被系统安全检查拦停（未做任何改动），向用户说明后用户 17:58 亲点「继续打包，出 1.5 包」批准继续，方才完成。
- **打包**：走既有管线（`tools/pack_xiuying_pack.py` 的源图映射新增 `dance-moonwalk: xiuying_moonwalk2_natural.mp4`，计数断言 20 → 21；`pack_dancer_video.pack_clip()` 同律：704×1232 → 512×800、背景原生 YUV 重涂标准绿、帧差能量测重音、人物高 p75、anchor 0.6338）。**只打了新片一条**，既有 20 支舞与 invite/celebrate/clap/idle 一字节未动；源片自带的 AAC 音轨按管线 `-an` 丢弃（与全包无音轨口径一致）。实测新条目：240 帧 / 10.0s，重音 8 个 [1.542, 2.208, 3.667, 4.958, 5.5, 6.042, 8.417, 8.875]，中位间隔 0.667s，implied_bpm **90.0** → group **slow**；figure_height **0.545**、figure_scale **1.163**、feet_v **0.098**。
- **版本**：秀颖包 versionCode 5 → **6** / versionName 1.4 → **1.5**（包名、meta-data key、图标、签名不变，覆盖安装即更新）。主 App 保持 103 / 1.1.12 不动——目录是数据驱动的（`loadCatalogue()` 读全部 `*.accents.json`），新片只需一对 mp4 + accents.json，主程序零改动。
- **资产核验**：APK 内 `assets/dancer_video/` 共 21 支 dance-*.mp4 + 21 份 dance accents（全目录 25 份 accents.json，含 4 个 special）；APK 内 dance-moonwalk.mp4 抽出探测 = H.264 512×800 yuv420p 24fps 10.0s 单流无音轨；`assets/picker.png` 与源**逐字节一致**（md5 f2f759866f8a0eac47b92753312d4c56）；`pack_icon.png`（APK 内 res/1u.png）与源**逐像素一致**（640×640，aapt 仅重编码字节）。
- **测试**：`:app:testDebugUnitTest` 共 **651 个，1 失败**——失败与本包无关，如实登记：`AmyVideoSizingTest` 的 v1.1.13 汉娜舞台系数用例（onStageDanceFigureHeight ×0.80 与 keyed 版断言 delta 1e-9，实差 8.6e-9 的浮点尾差）。该用例属工作区里**未提交的 v1.1.13 在途改动**（app/ 下 AmyVideoSizing 等文件的既存修改，非本项所作），且它只读主 App 内置资产（`app/src/main/assets/dancer_video`），与秀颖包资产无任何关系；本项未碰主 App 任何文件，该失败留待 v1.1.13 本线处理。包相关 `PackPlaybackPathReproTest` 2 个全过（以新 21 支目录泛型走完目录解析/选曲/轮换）。
- APK：`MySing-Xiuying-Pack-1.5.apk`，27,843,820 B，SHA-256 `63682ac970f2bc3bbfc3ecca629113911e10a0433b38fd43ee30edd179ea0e55`，versionCode 6 / versionName 1.5（aapt 实测）；签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交。
- **安装说明**：只装秀颖包 1.5 一个文件（覆盖），主 App 与汉娜包不用动。设备侧待验：点秀颖唱快慢各一首，太空步应能被轮换选到（slow 池），横滑最左端左距 14px（源片实测）不出框；脸保持秀颖本人。

## v1.1.13 — 汉娜舞台个头 ×0.80：全 solo 模式统一缩小（用户定版 2026-12-11 18:00，仅主 App、两包不动）

- **缘起**：用户报「汉娜跳舞时的身体比amy还高大，不合理，改小一些」——舞台对所有舞者用同一套尺寸律，孩子汉娜因此与 Amy 等高。用户看过渲染对比（88% / 80% 两档）后定版 **80%**。
- **改法（唯一改动）**：`video/AmyVideoSizing.kt` 新增纯函数 `stageHeightScaleFor(dancerKey)`（汉娜 `ANCIENT_GIRL` → `HANNAH_STAGE_HEIGHT_SCALE = 0.80f`，其余 key 与 null 一律 1f，仿 `DanceJoinLaw.forDancer` 的形态），并把 key 穿进尺寸律本身：`danceSlotScale(clip, key)` / `inviteSlotScale(clip, key)` / `slotScaleForMode(mode, clip, key)` 三处统一乘该系数（参数默认 null = 1.0，无 key 的旧调用数值逐位不变）。系数乘在 slot scale 上——渲染器绕脚底基线缩放，她向自己的基线收缩，脚不离基线、不浮不沉。`AmyVideoStage` 新增 `dancerKey` 参数（默认 null），四个 setSlotScale 站点（specials 入口 + 跳舞入口 front/preload + 转向重载）全部传 key；`MainActivity` 的 solo 图形以与 joinLaw/assetContext 相同的**有效 key**（`effectiveVideoKey(dancer.key)`）传入——降级到 Amy 的歌在此项上同样是 Amy 的 1.0。她的 INVITE / DANCE / IDLE（回站）/ CELEBRATE / CLAP 五个 solo 模式同乘 0.80，v1.1.6 的「全程一个尺寸」不变量在她自己的尺寸上继续成立。**集体场景是预渲染视频资产，不受影响、未动**；选人像的 FigureNorm 0.88 是另一面，未动。
- **测试**：`:app:testDebugUnitTest` 共 **651 个，0 失败**（650 基线 + 新增 1）。新增 `AmyVideoSizingTest` 用例钉住：系数表（汉娜 0.80 / Amy、秀颖、其余已知 key、未知 key、null 全 1.0）、三位舞者各自全链（五模式 × 已发包全部片）有效尺寸恒定且汉娜链恰为标准链 ×0.80、keyed 与 unkeyed slot scale 的精确倍数关系、on-stage 舞蹈/邀请高度同乘系数。`AmyVideoWiringTest` 四个针按新调用形更新（四站点均带 `, dancerKey`），理由同 v1.1.12 的针更新先例。用例初版曾把 on-stage 高度的断言 delta 钉在 1e-9，因乘法结合顺序不同产生 8.6e-9 浮点尾差而红（秀颖包 1.5 的测试跑中先行暴露、已在其条目如实登记）；放宽到 1e-6 后全绿——量级仍远紧于尺寸律本身的 1% 带。
- **预览（交付前自检）**：`stage_preview_v1113.png`（1528×736）以真实尺寸数学渲染——舞台高 736 → dancerH = 0.80 × 736 = 588.8，Amy 跳舞人物高 = 0.72405 × 588.8 ≈ **426px**，汉娜 = ×0.80 ≈ **341px**（实测 426 / 341，比值 0.8000），两人脚底同线。素材为真实舞者图（Amy 内置像 + 汉娜包 1.4 选人像，按各自 alpha 包围盒量人物高）。
- APK：`MySing-v1.1.13.apk`，36,262,447 B，SHA-256 `91e9490c3ae7a1133047ee6434135303e066dedb3278409c5157948802b99040`，versionCode 104 / versionName 1.1.13（aapt 实测）；签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交。
- **安装说明**：只装主 App v1.1.13 一个文件，两包（秀颖 1.5 / 汉娜 1.4）不用重装。设备侧待验：点汉娜唱一首——邀请、跳舞、结尾回站与她自己的鼓掌全程应比 Amy 明显小一号（80%）、脚底不离地；Amy 与秀颖大小与 v1.1.12 完全一致。

## v1.1.14 — 开唱前舞台空无一人修复：邀请的武装淡入不再只等播放器回调（用户真机报告 2026-12-11 20:56，仅主 App、两包不动）

- **事故**：用户装 v1.1.13 后报：「汉娜和 amy 一样，一开始舞台没人，十几秒后才出现」——每首歌开场舞台全空，舞者要到开唱后才出现；汉娜、Amy 同病（与包无关）。其 58/273s 诊断截图状态健康（playing=true、sink=plain-retry、video=on:dance:dance-h20、舞者：汉娜（电视选的）），空窗只在开头约 10–15 秒。
- **排查（已证实部分，逐行追链）**：相位逻辑无罪——`DancerActivity.phase` 在 LRC 到达后对整个前奏返回 INVITING、短前奏（首行 <2500ms）自 0 即 DANCING；`startSong` 因 LRC 异步加载，每首歌先以 DANCE 开场，邀请随后以 dance→special 切换进到 **slot 1**。该切换只**武装**一个淡入（旧 `PendingSpecialFade`），全程序唯一能触发它的地方是 slot 1 播放器的 `onRenderedFirstFrame` 回调；淡入未启动前 slot 1 的 alpha 恒为 0，而入口的停放步在邀请 READY 后 ~0.8 秒即把 slot 0 禁用——**回调一旦不来，整个前奏没有任何 slot 可画**，唯一恢复点是首句歌词处的跳舞重入（slot 0 单显）。与报告逐项吻合：空窗长度 = 前奏长度（典型 10–15 秒即「十几秒」）、两人同病（路径与舞者无关）、唱段中段诊断健康（段界淡入走转向环直调 beginCrossfade、不经武装链）。v1.1.5 的 SlotVisibility 修复堵的是跳舞重入那一侧的同形洞，所以本版残存的空窗恰好只剩前奏段。结尾秀的切换从未犯病：其入场播放器来自长播条目，回调在真机上会来。
- **首要嫌疑（如实标注，离线无法证实）**：Media3 1.8.1 的 `onRenderedFirstFrame` 对「同一播放器本会话已渲染过首帧后被替换的新条目」不再重复触发——slot 1 的播放器在邀请到达前几百毫秒刚为跳舞入口的**预载条目**渲染过首帧，邀请正是全程序唯一「入场播放器刚替别的条目渲染过」的切换。本机无 media3 依赖缓存可核字节码，此环无法离线坐实；本版修复不依赖坐实它——保证环走的是另一条独立信号。
- **修复**：① 新增纯类 **`video/FadeArbiter.kt`** 取代 `PendingSpecialFade`：武装/一次性消费（`arm` / `consumeFor` 恰一次、错 slot 不动、disarm、重武装覆盖），触发决定由先到者作出。② 播放器回调保留为**快路径**，改走 `consumeFor`。③ 两入口各加**保证环** `fireArmedFadeWhenFramed(slot)`：在既有 READY 看门狗之后、停放步之前（specials 入口）/ 入口末尾（dance 入口的 slot-1 保持支），以 50ms 间隔轮询入场 slot 的**首帧门**状态（该状态有独立的第二信号——SurfaceTexture 帧到达回调同样开门），门开且武装未被消费即由驱动侧消费并启动淡入；回调先到则保证环即刻返回、永不双触发；门在 8 秒界内不开则保留武装、行为不差于 v1.1.13。渲染器新增只读查询 `slotFrameRendered(slot)`（原子读，不走 GL 队列）。dance 入口的保持支同样受益：其门按既有例外保持开启，保证环在 front READY 后即触发，回退淡入不再单吊回调。④ 无关部分零改动：v1.1.4 两幕结尾、v1.1.5 片段完成门、v1.1.6 尺寸律、v1.1.12 降级 Amy、v1.1.13 汉娜 0.80、相位/模式推导与 PlayerController 均未动；无改钉（AmyVideoWiringTest 既有针——`onRenderedFirstFrame`、`markSlotFrameRendered`、`resetSlotFrameGate` 计数 4、`beginCrossfade(1 - frontSlot, …)`、`CROSSFADE_MS`——全部原样通过）。
- **版本**：主 App versionCode 104 → **105** / versionName **1.1.14**；两包保持秀颖 1.5 / 汉娜 1.4 不动、不重打。
- **测试**：**661 个，0 失败**（651 基线 + 10 新：`FadeArbiterTest` 6——未武装不消费、先到者恰一次触发（回调先行/保证先行两序）、错 slot 消费不动武装、重武装覆盖、disarm；`SongStartTimelineTest` 4——无前奏门 2499/2500 边界、长前奏（首行 12s）全程回放：回调**永不触发**时邀请仍在前奏内上台且全程无空窗、首句处跳舞回退同路由保证环触发；同脚本去掉保证环的对照回放复现 v1.1.13 缺陷态（停放后整段前奏舞台全空、武装悬置）钉死回归；短前奏（1.5s）自 0 即 DANCING、首帧即在台上）。
- APK：`MySing-v1.1.14.apk`，36,262,438 B，SHA-256 `065334534d18e59be9a1297cc5b61ef8f5b74298f27106518c576a1810a318ab`，versionCode 105 / versionName 1.1.14（aapt 实测）；签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，待用户真机验。
- **安装说明**：只装主 App v1.1.14 一个文件，两包（秀颖 1.5 / 汉娜 1.4）不用重装。设备侧待验：点一首前奏长的歌（十几秒以上）——开唱前邀请就应在台上（大图欢迎），不再空台十几秒；点一首前奏短的歌——舞者一开场就在台上跳舞；结尾秀（回站→庆祝→鼓掌→全体邀请）与 v1.1.13 一致。

## 调查（无版本）— 包舞者结尾全体从不提前出场：代码层证伪，未改程序（用户真机报告 2026-12-11 22:03，针对 v1.1.14）

- **报告**：用户报「汉娜和秀颖在唱完后，全体从来不会一起出来鼓掌，无论换哪首歌都一样」——长后奏的全体提前出场（v1.1.4 定版：回站 → 庆祝一次 → 若进鼓掌段时剩余 >12 秒，全体提前出来跳跃鼓掌到曲终）在两位包舞者身上从未出现；对照假设为 Amy 正常。本项任务：沿包舞者与 Amy 的仪式路径追分歧、在真实出货数据上用 JVM 测试复现、只修已证实之因。
- **追链（逐行，全路径）**：① 相位机 `Ceremony.outroPhaseAt` / `groupClapPlanned` 是 (后奏已过、后奏总长、庆祝完成报告） 的纯函数，无任何舞者 key：后奏 >24s 时，即使庆祝完成报告**永不到达**，v1.1.5 的 6 秒过冲兜底也会在已过 18s（2+10+6）处放行到 GROUP_CLAP——门卡死在数学上造不成「从不」。② MainActivity 的喂数全走共享路径：`outroLength`/`outroElapsed` 由 LRC 末行结束与音频时长/位置算出，与舞者无关；`outroGroupOnStage` 直接合成 `GroupScene(AmyVideoPack.GROUP_CLAP_ASSET, screenW)`——主 App 资产、分支排在 solo 图形之前、只受相位门控。③ `GroupVideoFigure` 用本地 context 自建播放器播主 App 资产，与舞者零关系，其失败隐藏路径对 Amy 同样适用；`ceremonyRunning` 只在自然曲终置位（行为二），后奏期间不可能抢占分支。④ 庆祝完成门（v1.1.5）长在 specials 入口的 `STATE_ENDED` 轮询上，按**模式**挂载而非按舞者；包舞者的播放器与 Amy 仅差 v1.1.12 的 MediaSourceFactory（AssetDataSource 读包资产），且该门即便全失灵也被 ② 的兜底封顶。⑤ 数据与媒体实测：三份目录 specials 结构全同（celebrate/clap/idle/invite 俱在、group=special），三支 celebrate.mp4 均为 H.264 512×800 24fps **恰 10.0s**（ffprobe 实测），group-clap.mp4 在主 App 资产内（1216×640 / 9.0s）。全路径唯一按舞者分岔的输入只有 solo 图形的片目解析，而相位与集体场景都不读它。
- **复现测试（新 `PackCeremonyReproTest`，3 个）**：以 MainActivity 的原样喂法（`outroLengthMs` 算后奏长、位置钟走已过、完成门按**每位舞者自己目录里 celebrate 的真实时长**建模）跑三份真实目录：《大地》实测数（261.0s、末行止 ≈212.5s、后奏 48.5s）下三人相位序列同为 RETURN → CELEBRATE → GROUP_CLAP，集体在她庆祝播完即入场、且门永不到达时兜底亦放行至 GROUP_CLAP；18s 短后奏下三人同为 RETURN → CELEBRATE → SOLO_CLAP、GROUP_CLAP 从不出现；另钉三人 celebrate special 俱在且时长同为 10.0s、group-clap 资产在主 App 内。**664 个测试，0 失败**（661 基线 + 3 新）。
- **结论**：**出货代码对包舞者与 Amy 在仪式路径上完全同律——「Amy 行、包舞者不行」的代码分歧不存在**，按任务约定不猜修、不出版本。剩余解释只在真机层：(a) 他试唱的包舞者歌曲后奏实际 ≤24s（集体提前出场的门槛是「进鼓掌段时剩余 >12 秒」即后奏总长 >24 秒；他口述的规则「后奏还有就出来」比定版门槛宽）——此项无法离线证伪；(b) 真机运行时层行为（VM 无从证实/证伪）。
- **定案信号（下次真机一验便知）**：点汉娜或秀颖唱 Beyond《大地》（后奏 ≈48.5s，远超门槛）：按代码，后奏开始约 13.5–18 秒处全体必须提前出场。若仍不出场，请截当时后台诊断行：其 `位置/总秒` 可直接算出该歌后奏长与已过时长，`video=on:<模式>:<片名>` 是 solo 图形发布的模式——若位置已过末行 +18s 而模式仍停在 celebrate/clap 且台上只有单人，则分歧被锁定在真机合成/播放层（相位已算出 GROUP_CLAP 而场景未现），下一版按此修；若该歌后奏实测 ≤24s，则规则本就如此、无故障。另可顺带看曲终后的全体邀请（同一 GroupScene/GroupVideoFigure）是否正常出现——出现即证明集体播放器与资产在真机健康。

## 姿三四郎包 1.0 — 第三个舞者包上线（主 App 不动，包机制自动发现；2026-12-12）

- **机制复用**：新模块 `pack-sanshiro/`，完全照秀颖/汉娜包的形态：`applicationId com.dannycom888.shieldkaraoke.pack.sanshiro`，application meta-data `DANCER_KEY = sumo`（注册表 `DancerKeys.SUMO`，v1.1.7 起已注册，本版主 App 零改动——`settings.gradle.kts` 仅新增 `include(":pack-sanshiro")`）；exported 标记 Activity 挂 `DANCER_PACK` action；签名读同一 `keystore.properties`。versionCode 1 / versionName 1.0（aapt 实测，label「MySing 姿三四郎伴舞包」；APK 内二进制 manifest 实测 meta-data `DANCER_KEY="sumo"`、action 俱在）。
- **资产**（`tools/pack_sanshiro_pack.py`，复用 `pack_dancer_video.pack_clip()` 同管线：512×800、重涂标准绿、锚 0.6338、p75 量人物高）：**21 支舞曲** dance-s1–s15、s17–s19、s22（自制线 warp/natural 定稿）+ dance-s21（用户可灵生成、相位裁切救援版 7.667s）+ dance-s23（用户可灵生成）；**S16/S20 历轮均因双手扫到画框边未过审、不入包**。specials：invite = `sanshiro_invite_bow.mp4`（鞠躬版）、celebrate = `sanshiro_celebrate_warp.mp4`、idle = 邀请首帧定格 4s（同他包合成法）。人物高实测：舞曲 0.523–0.611、invite 0.635 / celebrate 0.627 / idle 0.637，feet_v 0.09–0.12，全在界内。
- **clap 循环**自 celebrate 母带切取：母带结构 0–14 帧站立、15–110 欢呼跳跃（脚离地、bbox 底上移至 242）、111 起落地；纯鼓掌段约 117–190。选窗 **frames 133–156（24 帧，1.0s）**，母带四分之一尺度（176×308）wrap 步 **4.07 vs 内部均值 5.97 / 最大 9.35**——wrap 低于内部均值，是该段最接近无缝的窗口（优于汉娜的 17.32/17.37 同级表现）；选窗帧目检为胸前连拍、双脚落地、闭口满足笑。plain-cut + setpts 重置，**start_time = 0** 实测；源件 `dancers/redo-v2/actions/sanshiro_clap_loop.mp4`。
- **picker.png**（选择像 = 全身动作帧）：自 S1 母带（`sanshiro_s1_warp.mp4`）第 130 帧（~5.42s，抬腿踏步动态姿势）以绿优势抠图 + 去溢色提取，再以最大连通域清理脚下地板带残点（清掉 132px 散点），按 alpha 包围盒 (54,424)-(594,1104) 紧裁 + 1.3 同款留边 → **552×706**；目检全身完整：发髻金簪、双拳、回し流苏、抬起的脚俱在框内，无绿边。（S23 的举臂帧因可灵原片地板带横贯全宽、抠图后包围盒失真，未采用。）
- **包图标**（图标 = 大头徽章）：用定版 `sanshiro_head_icon_color.png`——圆盘内色实测恰 **(190,227,190) 淡绿**（用户 2026-12-11 亲定姿三四郎 = 淡绿），暖光晕 + 本人抠像、发髻金簪完整入圆；APK 内 `res/1u.png` 与源**逐像素一致**（aapt 仅重编码）。同文件已归档 `dancers/redo-v2/icons/sanshiro_head_icon.png`。
- **目录核验**：暂存区与 APK 内各一份全量解析——25 支 mp4 与 25 份 accents.json 一一对应（21 dance + invite/celebrate/clap/idle），每份 JSON 的 `clip` 名与文件名相符；APK 内 `assets/picker.png` 与源 md5 逐字节一致。
- **测试**：`:app:testDebugUnitTest` **664 个，0 失败**（与基线同数——主 App 未动，Gradle 判 UP-TO-DATE 沿用上一轮全量结果；目录/复现测试不依赖本包数据，包由主 App 运行时按契约发现）。
- **离线渲染预览（交付前自检）**：`picker_preview_sanshiro.png`——四人选人像以真实素材 + FigureNorm 同律（600×720 共享画布、人物框高 691、汉娜 0.88、姿三四郎 1.0）在本地重排：实测人物高 Amy **691** / 秀颖 **691** / 汉娜 **608** / 姿三四郎 **691**，四人底边同落 704；目检姿三四郎动作像完整、与三人等高同线。
- APK：`MySing-Sanshiro-Pack-1.0.apk`，21,994,237 B，SHA-256 `d37cd1c07d51f390b93d6b270bbf9dce790afeaa438a148b99a22ebfe9c539fa`，versionCode 1 / versionName 1.0（aapt 实测）；签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（共享 keystore，apksigner 实测）。**未发布 GitHub、未打 tag**——本地分支 `v1.1.0-amy` 提交，待用户真机验。
- **安装说明**：只装姿三四郎包 1.0 一个文件，主 App（v1.1.14）与秀颖 1.5 / 汉娜 1.4 两包不用动；装后选人框应出现 Amy → 秀颖 → 汉娜 → 姿三四郎 →「?」 五张卡。设备侧待验：点姿三四郎唱一首慢歌与一首快歌（慢池 6 支 / 快池 15 支）、前奏邀请（鞠躬大图）、长后奏结尾（回站 → 独自跳跃鼓掌一次 → 全体提前出场，全体片与舞者无关、v1.1.14 已验）。

## 伟霖包 1.0.1 — accents 误判澄清 + 版本号重打（2026-12-13）

- **背景**：用户装伟霖包 1.0 后报「伟霖装好没出现」。排查中一度误判包内 accents.json 缺 group/implied_bpm（将使 dancePool 全判 special、舞池为空）。复核证伪：误判源于排查脚本打印 `sorted(d.keys())[:8]`——只截了字母序前 8 个键，frames/group/implied_bpm/median_interval_s/method 恰在截断线之后，被误读为缺失。**出货包的 accents 从未缺字段。**
- **复核（实测）**：① MySing-William-Pack-1.0.apk 内 23 份 accents.json 全部含完整 13 字段；19 支舞曲 group=fast、implied_bpm 110.8–180.0（管线规则 bpm≥100→fast，slow 组为 0；慢歌由 dancePool 的 tempoEligible 守卫带 + 空池回退全池兜底，与 1.0 出货记录一致）；invite/celebrate/clap/idle group=special。② 以管线函数（pack_dancer_video 的 measure_accents/measure_figure/probe）对包内 23 支 mp4 逐支重算：accents 列表、median_interval_s、implied_bpm、group、figure_height（锚 0.6338 的 figure_scale）、feet_v、frames、duration_s 与出货 JSON **23/23 逐项全等**——accents 本就是 pack_clip() 的产物，管线真值，无需改数。③ APK 二进制 manifest 实测：meta-data DANCER_KEY="william"、PackMarkerActivity exported=true、intent-filter action DANCER_PACK + category DEFAULT 俱在；签名证书 SHA-256 1336ee0a… 与 MySing-v1.1.15.apk 一致（apksigner 实测）。包侧无故障；「没出现」的剩余解释在真机侧：包发现只在 KaraokeApp.onCreate 跑一次，装包后未冷启动即扫不到。
- **处置**：pack-william/build.gradle.kts versionCode 1→2 / versionName 1.0→1.0.1，`gradle_build :pack-william:assembleRelease` 重打（BUILD SUCCESSFUL，45 tasks）。资产零改动：1.0 与 1.0.1 的 assets/dancer_video 逐字节一致（diff -rq 实测），主 App 与他包不动。此重打的价值是给用户一条版本号递增的干净更新路径（覆盖安装 + 冷启动后发现即生效），不是修 accents——accents 无可修。
- APK：`MySing-William-Pack-1.0.1.apk`，17,007,429 B，SHA-256 `703f54e7847547444d56ddf98a6baf53f7e43e0a07d4624e3f63feb7d9038d25`，versionCode 2 / versionName 1.0.1（aapt 实测）；23 支 mp4 + 23 份 accents.json（每份含 group+implied_bpm+median_interval_s+frames+method，逐份断言通过）；签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`。**未发布 GitHub、未打 tag**，待用户真机验。
- **安装说明**：覆盖装伟霖包 1.0.1（或不装、只重启亦可——1.0 本身无故障），装后把 MySing 从最近任务划掉/强制停止再重开；选人框末位应出现伟霖（Amy → 秀颖 → 汉娜 → 姿三四郎 → 瓦力 → 伟霖）。设备侧待验：点伟霖唱一首快歌（19 支 fast 池）与一首慢歌（回退全池、速度守卫带内）、前奏肩上熊猫邀请、长后奏六人组结尾。

## Xiuying pack 1.6 (2026-12-13)
- Six fast dances added (X24–X29) after the user reported Xiuying cycling 3 dances at varying speeds on fast songs (fast pool was 3 vs 18 slow; root cause of the earlier "重复两三个动作" complaint — pool depth, not rotation logic).
- X24 bounce side-steps warp 137.1 BPM; X25 spins warp 110.8; X26 toe-heel natural 120.0; X27 hopping twists natural 169.4; X28 arm circles warp 102.9; X29 knee lifts warp 120.0 (take 1 measured 67.0 slow, regenerated).
- Pack: 27 dances + invite/celebrate/clap/idle; fast pool 3 → 9 (102.9–169.4). Eligible clips at song BPM 120/140/160: 8/5/3 → 14/11/9.
- MySing-Xiuying-Pack-1.6.apk, vc7, 35,671,077 B, SHA-256 7f719c577c8438fc86419d60d3f89e8aa17c25ab0082194dbf630fcced081243; cert matches main app (1336ee0a…).

## 调查（无版本）— Shield 电视四症：卡顿 / 伴舞消失 / 歌库根丢失 / 遥控失灵（用户真机报告 2026-12-19，针对 v1.1.15）

- **报告**：用户报「在电视上放，非常的卡，泡泡飘下来一顿一顿的」+「还有遥控器跟过去一样，不能控制」，附 12 月 15–16 日三张照片：① 孙露《曾经爱过谁》唱段中（歌词在走、伴舞开 chip 为开）舞台上**完全没有舞者、也没有舞台光晕椭圆**；② 叶丽仪《上海滩》Amy 站在台上，但顶部有播放错误横幅：`ERROR_CODE_IO_UNSPECIFIED: Source error <- UnexpectedLoaderException: Failed to determine if 1220FE7720FE60E1:Music/music chinese girl/叶丽仪 - 上海滩.mp3 is child of 1220FE7720FE60E1:Music: FileNotFoundException: No root for 1220FE7720FE60E1`。本项任务：只读代码诊断 A（存储根丢失）/ B（卡顿）/ C（伴舞消失）/ D（遥控焦点）四项，给出带 file:line 证据的排序病因与具体修复计划，**不出版本**，待用户批准计划后再建修复版。

### A. 存储根丢失（照片②）— 已证实链

- **打开方式**：歌曲经 SAF 目录树打开。选文件夹时 `MainActivity.onLibraryFolderPicked`（MainActivity.kt:551）取 `takePersistableUriPermission` 持久授权，树 URI 字符串存 Prefs `library_tree_uri`（Prefs.kt:12-14）；扫描走 `SafLibrarySource` 的 `DocumentFile.fromTreeUri` 遍历，每首歌的 `audioRef`/`lyricsRef`/`accompanimentRef` 是逐文件 DocumentFile URI，内嵌卷 ID（`1220FE7720FE60E1:Music/...`）。
- **「No root for <卷ID>」的含义**：ExternalStorageProvider 当下没有挂载该卷（硬盘被拔、USB 休眠未重枚举、Shield 重启后未挂上）。卷不在，所有逐文件 URI 同时失效——这不是单首歌损坏，是整棵树失联。
- **目录被抹除的缺陷（代码证实）**：`loadLibrary` 先用缓存填充，随后 `rescan()` **无条件**执行并以扫描结果整体替换目录（`setCatalog(Catalog(songs))`），哪怕扫描返回空（卷不在 → `fromTreeUri` 为 null / `listFiles` 抛错 → 空）。更糟的是它随后把**空扫描结果写回缓存**（`LibraryCacheStore.save`），一次瞬时失联同时毁掉目录与缓存。缓存头以树 URI 字符串为键（`LibraryCache.decode` 不匹配即拒绝）：卷 ID 变了之后重选同一文件夹会得到不同树 URI → 旧缓存作废；逐文件 URI 也随之全变，无论如何都要全量重扫。
- **错误处理缺陷（代码证实）**：`PlayerController.handleError` 把**所有**错误都当 sink 构建失败处理，沿 CUSTOM→PLAIN→BARE 阶梯用**同一 URI** 重试。源错误在每一级都同样失败 → BARE 也错 → `fallback.onError()` 返回 false → 播放器死在该曲、横幅常驻（ErrorDisplayPolicy FAILED 路径恒显示）；`STATE_ENDED` 永不触发 → **队列永不前进**，直到人工干预。粘性降级还使本会话永久失去 CUSTOM 音频档（伴奏处理），哪怕硬盘随后恢复。`load()` 在 prepare 前从不检查 URI 可读性。照片②正是此态：Amy 停在邀请站姿（位置从未前进）+ 错误横幅。
- **重选恢复语义**：同一块盘、同一卷 UUID 下重选同一文件夹，SAF 文档 ID 是确定性的 → 树 URI 与逐文件 URI 全部相同 → 缓存有效、直接恢复。选了不同文件夹 → 树 URI 不同 → 缓存头不匹配作废 → 全量重扫重建 URI，一样能恢复，只是首次加载慢。所以「重新选文件夹」是安全恢复手段，缺的是 App 主动检测与提示，而不是甩一条 ExoPlayer 原始错误。
- **修复计划**：① 错误分类：`ERROR_CODE_IO_*` 类源错误与 sink 错误分开处理，源错误**不烧阶梯级数**。② 源错误处置：横幅改说人话（「歌库硬盘未连接」），约 3 秒后**自动跳到队列下一首**，该曲本会话标记不可达（避免循环撞同一死链）；队列为空则停在舞台并提示重选。③ 失联检测：启动与重扫时若树根不可达（`fromTreeUri` 为 null / `exists()` 为 false / `listFiles` 抛错）且缓存非空 → **保留缓存目录**，在管理页与舞台横幅提示「硬盘未找到，请重新选择歌库文件夹」，**永不把空扫描写回非空缓存**。④ `load()` 前做一次 URI 可读性快检（IO 线程），不可读直接走源错误路径，不进阶梯。**测试**：错误分类与跳歌策略抽纯函数单测（IO 错误不降级、连续不可达不死循环）；缓存保护单测（空扫描覆盖非空缓存被拒）；真机演练：唱到一半拔盘 → 应自动跳歌/提示，插回后重选文件夹 → 歌单恢复。

### B. 卡顿（「泡泡一顿一顿」）— 排序病因

- **背景层栈（4K 填充率）**：Shield 输出 4K 时，舞台下叠着多层全屏半透明绘制：`StageBeamBackdrop`（StageDressing.kt:661-704，两条 linearGradient 光束路径 + 一圈 radialGradient 光池，目标不动时静态）、`Bubbles`（Bubbles.kt:119 `withFrameMillis` 约 30fps 节流，20 个泡泡 × 2 层 radialGradient 圆——**每泡泡每帧新建 Brush，约 40 个渐变对象/帧**，GC 抖动）、`Stars`（Stars.kt:229，108 颗星 × 2 圆 = 216 次绘制/帧）、`spotlightPool`/`contactShadow`（Spotlight.kt:332-389，drawBehind 内 radialGradient）。Tegra X1 的 GPU 在 4K 下逐层合成这些半透明层，填充率是第一嫌疑；泡泡是最慢的可见层，掉帧时它最先显出「一顿一顿」。
- **GL 连续渲染**：`AmyGlView`（AmyVideoStage.kt:1198）与 `GroupGlView`（GroupVideoStage.kt:327）均为 `RENDERMODE_CONTINUOUSLY`——以显示刷新率（60Hz）永远重绘，暂停/空闲也不停。抠像片元着色器本身便宜（一次 OES 采样 + 色距 smoothstep + 去溢），成本在填充率 × 60fps，外加倒影第二次绘制、交叉淡入时双槽同绘。解码量小（512×800，硬件解码），不是瓶颈；但 GL 表面与 Compose 渲染争 GPU 与内存带宽。
- **33ms 轮询的宽重组**：播放屏 `LaunchedEffect(entry?.song?.id)` 循环（MainActivity.kt:2196-2208）每 33ms 写 `positionMs`/`durationMs`/`songPlaying`/`errorBanner`/`tickMs`。`positionMs` 被 PlayerScreen 多处读取（dancerPhase、outroElapsed、stepP、LyricsView 参数、StarBackground 的 beatPositionMs），于是**整个 PlayerScreen 以 30fps 重组**；`LyricsView.SweepLine`（LyricsView.kt:300-325）每帧两次文本绘制（底色 + clip 后的扫色重绘）。在 X1 的 A57 核上，30fps 宽重组 + 上述绘制层 + 双视频解码器（前台播放 + 后台预载各持一个解码器）+ 音频解码，帧预算很容易被打穿。
- **已排除**：开歌路径的 I/O 都不在主线程——BPM 测量在 `Dispatchers.IO`（startSong，MainActivity.kt:705 起）、歌词加载在 IO（MainActivity.kt:838-855）、响度测量在 IO（MainActivity.kt:858-867）。音频档在 Shield 上走 CUSTOM 失败→PLAIN 粘性降级的既有路径，不是卡顿源。
- **修复计划**：① GL 改 `RENDERMODE_WHEN_DIRTY`，由 SurfaceTexture 帧到达回调 `requestRender()`（上限即视频帧率 24fps，交叉淡入期间同理），暂停/空闲零重绘。② 泡泡预渲染精灵图：每泡泡的渐变圆只画一次成位图，逐帧只做 drawImage 平移/缩放，消掉 40 个 Brush/帧的分配。③ 星星更新降到 15fps（闪烁周期 3.5–9 秒，15fps 足够），或电视形态下减量。④ 收窄重组面：`positionMs` 改以 State 形式下传、只在叶子 composable（扫色行、相位派生）读取，PlayerScreen 本体不再因每 tick 重组；相位边界用 derivedStateOf。⑤ 可选：电视形态下环境层减量开关（泡泡/星星数量按形态分档）。**测试**：真机 gfxinfo/perfetto 对比修复前后帧时间（目标：播放中 95 分位帧时 < 16ms）；纯逻辑单测不受影响需全绿；目检泡泡漂移平滑、舞者抠像与淡入无回归。

### C. 唱段中伴舞消失（照片①）— 主因已证实

- **合成门**：舞者图形仅当 `soloVideoMode != null && soloVideoClip != null` 时才合成（MainActivity.kt:~2780）；光池与接触影长在 AmyVideoFigure 内部——**图形不合成 = 无舞者且无光晕椭圆**，与照片①逐项吻合（歌词在走、伴舞开、无人无光）。
- **会话闩锁（主因，代码证实）**：`amyVideoFallback`（MainActivity.kt:283）在两处被置 true——`onSoloVideoError`（MainActivity.kt:685，MODERN 或已降级包舞者的视频错误）与空闲图形的 `onVideoError`（MainActivity.kt:2943）——且**全进程从不复位**。一旦置位，`videoLiveFor` 对每个 MODERN 有效 key 恒为 false → 此后每首歌都没有舞者图形，直到进程重启。诊断行显示 `video=fallback`（MainActivity.kt:3193）。
- **闩锁触发器**（任一即可）：视频播放器错误；首帧看门狗 8 秒（前台/特殊片未 READY）；后台预载看门狗 8 秒；**卡滞检查**（前台视频位置冻结 ≤20ms 而歌曲前进 ≥1.5s、播放器 READY+playing，AmyVideoStage 转向环）；驱动异常（runDriverGuarded）。在 B 项的 Shield 卡顿下解码卡滞完全可能——**B 与 C 是同一条链**：卡顿 → 卡滞检查误判/真卡 → 闩锁 → 整晚无舞者。空闲图形的错误路径（:2943）能让一个非歌曲图形闩死整个会话，尤其脆弱。
- **已排除/次要**：包舞者降级到 Amy 的路径本身是健全的（包错误 → 标记 key → 以 Amy 目录重组，播放器经 `remember(assetContext)` 重建）——降级到的是 Amy，不是空气。「图形已合成但画不出」的次要路径（GL 上下文重建后双槽被门控且播放器暂停）是瞬态的；`soloVideoClip == null` 只在特殊片缺失或舞池为空时发生，照片①是唱段中段 DANCE，不在此列。照片①的判定：闩锁在 12 月 15 日那场会话更早时已触发（具体哪个触发器离线不可知，卡顿下的卡滞检查最可疑）；照片②（12 月 16 日）Amy 在台 → App 已重启、闩锁已清。
- **修复计划**：① 闩锁可恢复：每首歌开始时允许视频重试，带重试预算（连续 2 首失败才闩死本会话）；或冷却后自动重试。② 空闲图形的错误**不得闩死会话**，只隐藏空闲图形本身。③ 闩锁触发原因写入诊断行（如 `video=fallback:stall`），下次真机一截便知。④ 处于 fallback 时舞台给一个不打扰的小提示（让用户能报得出状态）。**测试**：闩锁策略抽纯状态机单测（重试预算、空闲错误隔离、原因记录）；真机：人为制造一次视频错误 → 下一首舞者应回来。

### D. 遥控失灵（「跟过去一样，不能控制」）— 双嫌疑，v1.0.65 从未真机验过

- **现有防线**：v1.0.65 的 FocusRescue 网（根 `onFocusEvent` 维护 `hasAnyFocus`；无焦点时按导航键 → `rescueFocus()` 跳到各屏锚点：播放屏暂停 chip MainActivity.kt:3131、浏览屏首卡 :1952/1846-1855、管理页选文件夹卡 :1419/1349）。播放屏入场请求暂停 chip 焦点（LaunchedEffect(Unit):2241）；chip 为 `.focusable()` + `.clickable{}`，白边 + 粉光指示（Chip:3737）。选人对话框经 `Dancers.byKey` 预选（回落 ALL[0]，Dancers.kt:146），初始焦点洞已堵。改名/搜索是原生 AlertDialog+EditText 并 `edit.requestFocus()`（:1594/:1620）。EntryCard（:3712）与 TvDancerPickCard 均为 focusable+clickable，形态正确。
- **嫌疑一（GL 互操作焦点陷阱，v1.1.0 后的回归向量）**：`AmyGlView` 与 `GroupGlView` **从未退出焦点**（video/ 下 grep `Focusable`/`focusProperties` 零命中）。作为可聚焦的 AndroidView 它们加入 Compose 空间焦点搜索；舞者区 GL 矩形正压在控制条上方，从左侧 chip 按上键焦点可落到它身上。互操作焦点向根网报告 `hasFocus=true` → `shouldRescue` 为 false → 网不出手；CENTER 在 GL 视图上无动作；它不画焦点指示 → 用户看不到任何高亮按钮，观感即「遥控没反应」。v1.0.65 早于视频舞台（当时帧舞者是非聚焦的 Compose 图片），此陷阱是 v1.1.0 引入视频后才有的。
- **嫌疑二（救援网的按键路径在 Shield 上从未被证明）**：v1.0.65 的提交信息自述「device verification OWED（no Shield on this side）」。网靠根 `onKeyEvent` 收键；当**全无焦点持有者**时，按键是否能进入 Compose 的 modifier 链取决于 ComposeView 是否持有 View 焦点——冷启动时播放屏的初始 `requestFocus()` 若在节点未就绪时抛错（被 catch 后指望「救援网兜底」），而网又收不到键，则遥控从第一屏就死。「跟过去一样」与两种嫌疑都相容：要么 GL 陷阱，要么网在 Shield 上从未真正救过场。
- **其他洞**：队列面板消失时（MainActivity.kt:2260-2261）只清标志、不把焦点移回控制条——焦点若在队列行上，节点销毁后焦点死亡，全靠网在下一次按键时救。仪式舞台无可聚焦元素（控制条保持合成，焦点不丢，此项无罪）。
- **修复计划**：① 两 GL 视图显式 `isFocusable=false` + `isFocusableInTouchMode=false`，AndroidView 再加 `focusProperties { canFocus=false }`，双保险去掉平台默认的不确定性。② 救援网按键监听移到 `Activity.dispatchKeyEvent`（不依赖焦点状态必能收到键）：导航键到达且 Compose 无焦点持有者 → 请求当前屏锚点。③ 初始焦点请求改为重试式（`withFrameNanos` 有界重试直到附着成功），不再一次抛错就放弃。④ 队列面板消失时显式把焦点请求回控制条。⑤ 诊断行加当前焦点持有者读数，真机可一截定位。⑥ 验收走查清单（「客厅距离 + 只用遥控」）：冷启动→暂停/继续→去点歌→选歌→选人对话框→管理页→各路返回→对话框关闭→仪式段→队列操作，全程只用遥控完成。**测试**：FocusRescue 纯策略单测扩展（无焦点按键→锚点、面板消失→控制条）；真机按清单逐项走查并记录。

### 立即可用的缓解（不出版本也能做）

- **A**：硬盘保持插着；再现错误横幅时去管理页「重新选择歌库文件夹」选回同一文件夹（同卷同文件夹 URI 不变，歌单直接恢复；选不同文件夹会全量重扫，也能恢复）。
- **C**：舞者消失时把 MySing 强制停止再重开，闩锁即清；下次消失时先截管理页诊断行看是否 `video=fallback`，把截图发回即可坐实触发器。
- **D**：遥控像死了一样时试按**下键**朝控制条方向（可逃出嫌疑一的 GL 焦点陷阱），并留意是否有 chip 变粉高亮；把「在哪个屏、按了什么键、有无高亮」报回，能区分两种嫌疑。

### 拟建修复版范围（待用户批准）

单版打包 A+B+C+D 四项修复（沿「攒齐一版、不为单个小毛病单开版」的既定节奏）：A 错误分类 + 自动跳歌 + 缓存保护 + 重选提示；B GL 按需渲染 + 泡泡精灵化 + 重组收窄；C 闩锁可恢复 + 空闲错误隔离 + 触发原因入诊断；D GL 退出焦点 + 救援网移至 dispatchKeyEvent + 初始焦点重试 + 面板消失回焦 + 焦点诊断读数。验收：四项各自的单测全绿 + 真机「客厅距离 + 只用遥控」全程走查 + 长前奏邀请 + 《大地》结尾仪式 + 拔盘演练。

### 追加要求（2026-12-19 22:44 用户）

修复版的性能目标不止 Shield：用户要求装在其他便宜机顶盒上也不卡顿。修复计划据此升级：结构性修复（GL 按需绘制、泡泡预渲染、星星降频、收窄重组）之外，加自适应质量分档——按实测帧时间自动降档（全效 / 精简 / 极简：泡泡数量、星星密度、光束层、GL 舞台渲染分辨率逐档下调），管理页可手动锁定档位；验收标准以低端盒子帧时间 95 分位 <16ms 为准（无低端真机时以 Shield 限帧模拟 + 帧时间遥测为准，如实标注）。

### 便宜机顶盒方案细化（2026-12-19 夜备料，未建版本，待批准）

完整方案：`~/workspace/proactivity/mysing-cheap-box-plan-2026-12-19.md`。要点：

- **兼容性已实查（v1.1.15）**：minSdk 26（Android 8+）；APK 含 armeabi-v7a（32 位盒子可装）；leanback/touchscreen 均 required=false + 普通 LAUNCHER（非 TV 安卓盒子可装）。便宜盒子装得上，问题只是流畅度。
- **差距排序**：CPU 比 GPU 更关键——Shield A57 约 38,240 DMIPS vs S905X4 A55 约 21,200（55%）vs S905W 类 A53 约 11,040（29%）；33ms 宽重组在便宜盒子放大 2–3.5 倍，收窄重组面是第一杠杆。GPU 侧多数 Android TV ≤11 把 App 表面封在 1080p 再放大 4K，填充成本先天四分之一；TV 12+/手机安卓盒子可能给 4K 表面，运行时须实测窗口像素并封顶 GL 分辨率。Mali 盒子持续负载降频，分档须降快升慢。
- **分档规格**：帧时间 p95（滚动约 120 帧、每 2 秒评估）；p95>20ms 连续两次降档，p95<11ms 持续 30 秒升一档（30 秒最多升一次）。起始档按内存/GPU/SoC 分级（≥3GB 全效 / 2GB 或 G31 精简 / <2GB 或 A53 极简）。三档只减装饰：全效=结构修复后现状（GL 按需绘制、泡泡 20 精灵、星星 108@15fps、光束开）；精简=泡泡 10、星星 54@10fps、光束预渲染静态图、GL 0.75× 分辨率；极简=泡泡/星星 0、光束关、GL 0.5×、倒影关。歌词扫色、舞者、音频、仪式任何档不动。管理页可手动锁档；诊断行加档位/p95/窗口像素/GPU 名。
- **验收**：极简档在 A53 级盒子 p95<16ms；无低端真机时 Shield 强制锁档验降级体面 + 遥测，模拟与真机如实区分。定案需用户便宜盒子的型号（SoC 对号入座起始档，装一版截诊断行定案）。

### 追加要求 2（2026-12-20 01:09 用户，附管理页截图）

修复版再加一项管理页改动：新增「关于」区块；去掉「本软件由 Muse 协助制作」一行；关于里加微信信息（微信号 danny441882 + 二维码，点按复制，与我的水印照/ My Notepad 同款）。用户截图的诊断行：video=on:invite（手机上此刻舞者闩锁未触发）、sink=plain-retry + ERROR_CODE_FAILED_RUNTIME_CHECK 为已知自愈型首建失败，非新症。

### 追加要求 3（2026-12-20 01:14 用户）

手机选歌页（LAN 点歌页）布局改动：分类项（按歌手、中文、英文等）移到搜索输入框上方；输入框现在有两个黄色选框叠在一起，只保留一个（用户 01:15 纠正：不是全去掉）。按既定视觉流程先出本地预览图给他确认，再并入修复版。

### 追加要求 3（2026-12-20 01:14 用户）：手机选歌页布局（分类上移 + 输入框只留一个黄色框）

用户原话：「手机选歌将按歌手，中文，英文等放在输入框上方，输入框不要再叠加上黄色选框」，01:15 澄清：「不是，输入框现在有两个黄色选框，只要一个」——即分类筛选移到输入框上方；输入框现有的两个叠加黄色框只保留一个（不是全去掉）。

**现状（PhonePage.kt，v1.1.15）**：主块顺序为 已点歌单面板（L129–133）→ 搜索框 #searchWrap（L134）→ 建议 #sug（L135）→ 选伴舞（L136–141）→ 分类 chips（L142–151：全部/中文/英文/男女不限/男歌手/女歌手/❤收藏/🕘最近唱过）→ #msg → 歌单。两个黄色框的来源：① #searchWrap 的实心金边 `border:2px solid #FFD54F`（L114）；② `searchGlow` 呼吸光晕——`animation:searchGlow 2.4s ease-in-out infinite`（L114）+ `@keyframes searchGlow` 的金色 box-shadow（L117）+ reduced-motion 下的静态金色阴影（L118）。两者同为 #FFD54F 黄且常显，叠读成两个框。保留 ①（实心框），去掉 ②（叠加的光晕）。

**改动（仅 PhonePage.kt，CSS+DOM 顺序，零 JS 改动）**：
- (a) 分类上移：将 chips 块 `<div style="margin:8px 0">…</div>`（L142–151）整体移到 #qpanel 闭合（L133）与 #searchWrap（L134）之间。#sug 保持紧跟 #searchWrap，建议仍渲染在输入框正下方。新顺序：歌单面板 → 分类 chips → 搜索框 → 建议 → 选伴舞 → 歌单。
- (b) 只留一个黄框：L114 的 #searchWrap 删除 `;animation:searchGlow 2.4s ease-in-out infinite`（保留 `border:2px solid #FFD54F`）；删除 L117 `@keyframes searchGlow` 与 L118 reduced-motion 的 #searchWrap 规则；新增 `#q:focus{outline:none}`，防止浏览器聚焦环在聚焦时成为第二个框。
- (c) 同步更新 L37–59 的 v1.0.65 KDoc 段落：记录新顺序与「单黄框」决定（v1.0.65 加光晕是为让客人找得到搜索框；保留的实心金边+放大镜+19px 输入仍是全页唯一的金框元素，提示作用不丢）。

**行为不变确认**：chips 全部按属性/id 选择器接线（`querySelectorAll('[data-lang]')` L528、`[data-g]` L530、`#favTab`/`#recentTab` L563–564，paintChips L520–527），与 DOM 位置无关；#q 的 input 监听（L515）、updateSuggest/loadSongs/filterSongs/suggestRank、点歌与队列流程均不触碰。CSS 改动仅去阴影动画，纯绘制层。

**预览**：`phone_page_layout_preview.png`（390 CSS px @2x；本环境沙箱 Chrome 无法写出截图，改用 PIL 按页面确切色值/尺寸绘制 + 真实伴舞 picker 图合成；文件在项目根目录）。预览显示：分类 chips 在输入框上方两行、输入框仅一圈实心金边无光晕，其余（歌单面板、选伴舞、歌单行）与现页一致。

## v1.1.16 — Shield 四症修复版 + 便宜盒子分档 + 关于页 + 手机页布局（用户批准 2026-12-20「开始吧」）

- **A 硬盘失联自救**：`SourceErrorPolicy` 把 `ERROR_CODE_IO_*` 源错误与 sink 失败分开——源错误不再烧播放阶梯（旧版用同一死 URI 重试三遍后死在该曲、队列永不前进）；横幅说人话「歌库硬盘未连接，这首歌放不了，已跳到下一首」，约 3 秒自动跳下一首、该曲本会话标记不可达（垫歌不再抽它）；`startSong` 加载前 IO 快检 URI 可读性（`SafLibrarySource.uriReadable`）；重扫先查树根可达（`rootReachable`）+ `CacheProtection`：根不可达或空扫覆盖非空目录时保留目录与缓存、只亮重选提示（管理页橙字「歌单已保留」），永不空扫毁缓存。
- **B 卡顿结构修复**：两 GL 视图改 `RENDERMODE_WHEN_DIRTY`（帧到达/状态变化/淡化进行中才请求绘制）；泡泡预渲染精灵图（256px 一张，逐帧只 drawImage，不再每帧建 ~40 个 Brush）；星星 15fps（66ms）；position/tick 改 State 下传——星星在绘制期读、歌词与舞者图在叶子读、阶段推导走 derivedStateOf，33ms 轮询不再宽重组舞台作用域。
- **便宜盒子分档**（按 `~/workspace/proactivity/mysing-cheap-box-plan-2026-12-19.md`，起始档按任务口径改为纯实测自校准、无机型表）：FrameMetrics 实测帧时长，滚动 p95 每 2 秒评估——p95>20ms 连续两次降档，p95<11ms 持续 30 秒且距上次升档 ≥30 秒升档；三档只减装饰（全效：泡泡 20/星 108@15fps/光束开/GL 1.0/倒影开；精简：10/54@10fps/光束开/0.75/倒影开；极简：0/0/光束关/0.5/倒影关），歌词/舞者/控制条永不降级；GL 表面以 holder 固定尺寸按档缩放（带同尺寸防重入守卫）；管理页「画面档位：自动/全效/精简/极简」可锁定并持久化；诊断行新增 tier/p95/win/focus（+drive=lost）。光束层在精简档保持开启（其 Canvas 仅在目标变化时重绘，非逐帧成本，与计划「预渲染静态」的省法等效口径已如实记录）。
- **C 伴舞闩锁可恢复**：`VideoLatch` 取代永不复位的 `amyVideoFallback`——失败带原因（stall/watchdog/error/driver）计数，单次失败只丢该曲舞者、下一首重试，连续 2 次才闩死会话；一首无失败跑完清零计数；空闲图错误只隐空闲图（`idleVideoFailed`），永不闩会话；诊断行 `video=fallback:<reason>` / `on:…:retry:<reason>`。
- **D 遥控焦点**：两 GL 视图 `isFocusable=false` + Compose `focusProperties{canFocus=false}` 双保险（堵上键进舞者区的焦点陷阱）；救援网按键路径移到 `Activity.dispatchKeyEvent`（Compose 焦点真空时也先于焦点系统出手）；三屏初始焦点改有界重试（12 次×120ms）；队列面板消失时显式回焦控制条；诊断行加 focus 持有者（控制条六键 + 管理微信行已打标，真空读 none）。
- **关于页**：管理页新增「关于」区块（应用说明 + 微信 danny441882 点按复制 + 二维码 `wechat_qr.png`，与我的水印照同文件 md5 一致，APK 资源实测在包）；去掉「本软件由 Muse 协助制作」（TvKey.CREDIT 退役，中英双语新键）。
- **手机页**：分类 chips（全部/中文/英文/男女不限/男歌手/女歌手/收藏/最近）移到搜索输入框上方；双黄框定因 = `#searchWrap` 的 2px 黄边框 + `searchGlow` 脉冲阴影——去掉阴影动画只留边框，并给 `#q` 加 `outline:none` 防浏览器焦点框成第二框；搜索/筛选/点歌逻辑未动。
- **测试**：**696 个，0 失败**（基线 665 + 新增 31：SourceErrorPolicy 4 / CacheProtection 5 / VideoLatch 7 / QualityTier 15；PhonePage/FocusNavigation/AmyVideoWiring 结构钉按新行为更新）。release 编译 + lintVital 通过。
- **APK**：`MySing-v1.1.16.apk`，36,737,677 B，SHA-256 `42c957a0cbfb91b3d9049d9ed2bcb37536c2f33bb15ebacbdbc78c8a02469801`，versionCode 107 / versionName 1.1.16（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（apksigner 实测）。
- **遥控走查（代码层逐路核对）**：冷启动→播放屏有界重试落暂停键；上键去横幅齿轮/语言键（GL 不再吃焦点）；齿轮→管理页落选夹卡、Back 回原屏且播放屏重新落焦；去点歌→浏览页落首卡、选歌弹选人框预选落焦、取消回行（browseRowFocusTick）；队列面板行/动作焦点走 focusTarget 效应、面板消失回焦控制条、两段 Back 不变；结尾仪式期控制条仍可聚焦（仪式层无焦点件）；不唱了确认框为 Material 对话框（焦点入框、关闭后若真空由 dispatch 救援兜底）；改名框为系统对话框（EditText requestFocus）。**代码层无法证明的部分**：Shield 真机上 dispatchKeyEvent 救援与 GL 焦点陷阱的实际手感、FrameMetrics 在该机型的数值、WHEN_DIRTY 下淡化步进观感——均待真机验收。
- **帧时间口径（如实）**：分档目标 p95<16ms 由 TierController 阈值（降档 >20ms、升档 <11ms）驱动；本机无 Shield/便宜盒子真机，无帧时间实测数据——流畅结论待真机诊断行（tier/p95）定案，不声称已验。
- **真机验收清单**：①只用遥控全程走查（冷启动→播放→点歌→选人→管理→各路返回→结尾→队列）；②拔盘演练（拔硬盘→横幅人话+自动跳歌→插回重选文件夹恢复、歌单不丢）；③《大地》长后奏结尾；④长前奏邀请；⑤手机页看分类位置与单黄框；⑥管理页关于/微信复制/档位锁定；⑦诊断行截一张看 tier/p95/focus。

## 调查（无版本）— v1.1.16 真机三症：遥控完全无效 / 伴舞闩锁不回 / 泡泡一帧帧（用户真机报告 2026-12-26，Shield）

- **证据**：管理页照片诊断行 `video=fallback:error · tier=full p95=12.2ms · win=1920x1080 · focus=none · 舞者：Amy（随机选的）`，版本 v1.1.16，用户用鼠标进的管理页。用户补充：遥控是 Shield 自带蓝牙遥控、主界面能用、只有 MySing 无反应；伴舞下一首没回来；泡泡「不是原来飘下来，而且一帧帧的」（v1.1.15 是一顿一顿的飘，v1.1.16 退化为离散帧步进）。用户已批准修三项（「好，修吧」），本条为根因 + v1.1.17 修复计划，**未建版本**。

### 症一 遥控完全无效 — 双 focusable 链（系统性，11 处）

- **结构（代码证实）**：全 App 每个可点控件都是同一条修饰链 `.focusable().onFocusChanged{ focused = it.isFocused }.clickable{}`——Chip（MainActivity.kt:4184-4186）、EntryCard（:4086-4088）、GearButton（:4058-4060），另 8 处同构（:1437/:1776/:1837/:3788/:3842/:4251/:4285/:4314）。`clickable` 自带一个 focusable 节点（foundation 语义），显式 `focusable()` 是第二个。按 Compose 焦点语义：`focusRequester` 绑定其下第一个 focusable（显式那个，记 A），`onFocusChanged` 绑定其后第一个 focusable（clickable 内部的，记 B）；规范顺序是 onFocusChanged 在 focusable 之前，本链恰好反了。
- **后果链**：初始焦点重试（:489-499）与 dispatch 救援（:465-483→:2022-2033）的 requestFocus 落在 A 上且返回成功；观察者盯的是 B，`isFocused` 恒 false → 无粉光/无金边/焦点标签永不更新（标签只由控制条 chip 与微信行的 onFocused 写，:3473-3500/:1779，真空时被根 onFocusEvent 写回 "none" :554——**focus=none 不证明真空，管理页锚点卡根本没打标**）；CENTER 键派发给持有焦点的 A，clickable 的按键处理在子节点 B 上、键不向下派发 → OK 键死；方向键在各控件的 A 节点间不可见地移动；根 `hasAnyFocus` 为 true → dispatch 救援被门控永不触发（:466）。鼠标点击走指针路径不受影响——与「鼠标能进管理页、遥控完全无效、跟过去一样」（此链早于 v1.1.16）逐项吻合。语义环节（requester/observer 绑定规则、clickable 内置 focusable）为 Compose 文档语义，未在本机以 ui-test 实证（项目无 compose ui-test 依赖，只有源码钉测试 FocusNavigationTest）；修复版须以 Robolectric/ui-test 证明落焦可见 + CENTER 可点 + 方向可移，或真机走查定案。
- **次要洞**：救援单发且吞异常、不查返回值（:2022-2033），键被消费（:479 return true）后失败无痕；初始重试 `ok || hasAnyFocus` 早退（:496）会被「焦点在错误节点」骗过；救援门控只认 hasAnyFocus，焦点被不可见节点持有时救援永不触发。
- **修复**：① 11 处去掉显式 `focusable()`（clickable 提供唯一焦点节点），`onFocusChanged` 移到 clickable 之前；无 clickable 的纯 focusable 控件（如有）同样把观察者前置。② 每个锚点/控件打焦点标签，诊断 focus 读数可信；另加 `hasFocus` 布尔与标签分开显示。③ 救援改有界重试 + 结果入诊断（lastRescue=ok/fail+时间）；初始重试只认「锚点标签已落」不认 hasAnyFocus。④ 诊断加 `lastKey=<keycode>@<age>`（证明按键到达）与 inputMode。⑤ 防弹选项（若 ui-test 证明不了 Compose 路径）：dispatchKeyEvent 层应用级虚拟焦点（控制条/锚点索引状态 + CENTER 直达动作 + 高亮由索引驱动），不依赖 Compose 落焦——代价是每屏一份导航逻辑，仅作后备。

### 症二 video=fallback:error 且下一首不回 — 闩锁按次计数、一首歌内可闩死

- **error 的来源（代码证实）**：`onPlayerError`（AmyVideoStage.kt:392-394）任一槽位播放器报错即 invoke("error")，PlaybackException 对象被丢弃——错误码/信息/槽位/片段名全无记录，诊断行只有 reason 词。stall/watchdog/driver 为另三路（:965/:587/:754/:851/:280）。
- **计数缺陷（代码证实，主因）**：`onSoloVideoError`（MainActivity.kt:884-893）每次调用都 `videoLatch.onFailure(reason)`，**无按歌去重**；`videoFailedThisSong` 只门控清零（:915）不门控计数。双槽播放器同因报错（共享 GL 表面/解码器池）= 一首歌内计数 2 = 直接闩死，下一首根本没有重试机会；单槽报错后看门狗 8 秒再 invoke("watchdog")（:584-590/:751-757）同理（但 lastReason 会变成 watchdog，与证据 error 不符——故本案更像双槽同报 error、闩死后图形退出组合、看门狗协程被取消，lastReason 停在 error；或两首歌各报一次 error）。闩死后 `videoLiveFor` 恒 false（:865-867）、图形不再组合、无从自愈，`videoLatch.reset()` 全代码无人调用——进程级永久。诊断无计数器/错误码，离线无法区分「一首内双报」与「两首各报一次」。
- **双槽同报的候选根源（推测排序）**：① 解码器实例上限：assetContext 变化（包舞者↔Amy 降级）时 `remember(assetContext)` 先建两台新播放器、旧的随后才在 DisposableEffect 释放（AmyVideoStage.kt:304-305/:380-385），瞬时 4 台视频播放器 + 主音频，Tegra 编解码实例数可能触顶。② 分档 setFixedSize 中途改表面尺寸（:1237，AndroidView update 每轮重组都走 setter :1027，靠同尺寸守卫防重入）→ EGL 表面重建 → 纹理重建 → 两台播放器被重新指向新 Surface（:370-375，旧 Surface 对象从不 release）；tier 照片时为 full，但会话中是否曾降档无记录可查。③ WHEN_DIRTY 本身不产生 ExoPlayer 错误（只会冻结帧→stall，与证据不符，排除为主因）。无错误码不可定案。
- **修复**：① 按歌去重：同一首歌只计一次失败（videoFailedThisSong 已置位则不再 onFailure）；图形层加本首已报闩，error 后 watchdog/stall 不再重复 invoke。② 诊断捕获 PlaybackException errorCode+message+槽位+片段名+舞者 key，保留最近数次失败（歌序/时间），诊断行加 `fails=n/2`。③ 重试歌用全新播放器实例（失败后标记重建，消除解码器状态疑云）；assetContext 切换时先 release 旧播放器再建新的。④ setFixedSize 只在歌曲边界/图形未播时生效，分档变迁记入诊断（tier 历史）。⑤ 管理页加「重置伴舞」手动解闩，整晚不被一次故障锁死。

### 症三 泡泡一帧帧 — 30Hz 采样时钟未修 + 周边运动变稀

- **时钟（代码证实）**：泡泡位置由 `withFrameMillis` 循环驱动，但状态推送被 `>=33ms` 门控（Bubbles.kt:175-183），即位置至多 30Hz 更新；此门控 v1.1.15 已有（git HEAD 同代码），v1.1.16 只换了精灵图绘制、没动时钟。泡速约 80-170px/s（1080p），30Hz 步进 2.7-5.6px/步；一帧迟到推送间隔变 3 个 vsync，步长翻倍——离散步进感的来源。精灵图 dstOffset 整数取整（:199）使慢速横向 sway 以 1px 跳变，雪上加霜（v1.1.15 的 drawCircle 为浮点圆心）。
- **v1.1.16 退化感来源（代码证实 + 推测）**：星星门控 33→66ms（Stars.kt diff，15fps）；GL 改 WHEN_DIRTY（24fps 视频帧）；重组收窄后常驻失效源变稀，呈现节拍更易成簇——泡泡步进在更安静的背景上更显眼。用户「原来飘下来、一帧帧的」与「周边全变稀、泡泡时钟没变」相容。
- **p95 指标失明（代码证实）**：FrameMetrics TOTAL_DURATION 是已产帧的制作时长（MainActivity.kt:419-422），不测呈现间隔、漏掉的 vsync 不产生样本；统计每 2 秒清窗、样本不分屏（:424-434），照片 p95=12.2ms 是管理页（无 GL 视频/歌词）近 2 秒的制作时长，与播放中感知无关。分档因此停在 full，指标与眼睛不一致是必然。
- **修复**：① 泡泡去 33ms 门控、每帧推送（60Hz），位置用浮点平移绘制（withTransform translate + drawImage 于原点）消除整数跳变；精灵图保留（20 张 drawImage 成本低）。② 星星恢复 33ms 门控。③ 指标改测呈现间隔：帧间隔 p95/max + 10 秒内 >25ms 间隔计数（jank），仅播放屏播放中采样，分档以间隔 p95 为准（或制作/间隔取大）。④ 诊断加 `bub=<推送率>Hz int95=<ms> intMax=<ms> jank=<n>`，真机一截可验平滑。

### v1.1.17 拟建范围（用户已批准「好，修吧」）

三症同版：焦点链 11 处修正 + 标签/救援/诊断补强（+ ui-test 或真机走查证明）；闩锁按歌去重 + 错误码入诊断 + 重试重建播放器 + 手动解闩；泡泡 60Hz + 浮点定位 + 星星 30Hz + 间隔指标分档。验收：单测全绿 + 只用遥控全程走查 + 连唱 3 首伴舞在场 + 诊断行截屏（focus 标签/lastKey/video fails/bub 推送率/int95）。

## v1.1.17 — v1.1.16 真机失败修复版：焦点链 / 闩锁去重 / 泡泡 60Hz / 分档陷阱（用户批准 2026-12-26「好，修吧，泡泡卡得要命」）

- **真机证据链（2026-12-26 晚，Shield，用户照片+报告）**：遥控完全无效（Shield 自带遥控、主界面可用、鼠标可进管理页）；邀请正常、Amy solo 永不出现（与档位无关，装饰回来时仍不出现）；伟霖（包）约 60 秒出现/60 秒消失循环，背景装饰消失（极简档稳定）后整首正常；秀颖旧包全部正常、秀颖结尾+全体鼓掌正常、汉娜中途正常但《大地》结尾鼓掌消失；姿三四郎/瓦力跳舞时泡泡星星倒影全没（极简档特征，瓦力包已装上并在跳）；用户评「这版是最差的一版」。另两项 UI：仪式标题上方鼓掌图标去掉+标题提高（「将标题上的鼓舞图标去掉，标题提高，不会被人物遮住」）；正在唱行归属括号被裁（「（Danny点」后「的）」不见）。
- **遥控焦点**：11 处 `.focusable().onFocusChanged{}.clickable{}` 双焦点链全部去掉显式 `focusable()`，观察者前置于 clickable（clickable 提供唯一焦点节点）；每个锚点/控件打焦点标签（player:/admin:/browse:/panel:/picker: 前缀），诊断 focus 读数覆盖三屏；救援改有界重试（12×120ms）且以「标签落定」为成功标准、结果入诊断 `rescue=ok:<label>/fail:<screen>`；初始焦点重试只认锚点标签、不认 hasAnyFocus；救援触发条件改「无可见焦点（label=none）」——旧 hasAnyFocus 门控被不可见节点骗过、救援永不触发；诊断加 `hasFocus`、`lastKey=<keycode>@<age>s`、`input=touch/keys`。**证明**：新增 Robolectric/ui-test（FocusChainRobolectricTest，LEGACY graphics）——旧链复现真机失败（方向键落焦但观察者盲、CENTER 死），新链落焦可见+方向移动+CENTER 激活+requester 绑可见节点，全部断言通过；源码钉禁止 `.focusable()` 回归。虚拟焦点后备未启用（Compose 路径已证明）。
- **伴舞闩锁/视频**：按歌去重（SongFailureGate，一首歌只计一次；双槽同因/watchdog/stall 重复只记诊断不计数，标 `/dup`）——一首歌内不再闩死会话，Amy 下一首必重试；失败记录 VideoFailure 全字段入诊断历史（reason/phase/slot/clip/dancer/errorCode/tier/时间戳，保留最近 6 条，`lastFail=` 串 + `fails=n/2` + `cat=` + `surf=` 表面重建计数 + `gen=` 播放器代次）；重试歌重建双播放器（playerGeneration）；assetContext 切换/重建先 release 旧播放器再建新（消除瞬时 4 解码器）；旧 Surface 在纹理重建时 release（旧版泄漏）；包舞者失败改可恢复（本首降级 Amy、下一首重试该包、连续 2 次才会话降级，旧版一次会话降级）；Amy 目录加载失败入诊断（`video=off:cat0:<error>`）；管理页加「重置伴舞」手动解闩（清闩锁/包降级/空闲失败+重建播放器）。
- **分档陷阱/表面**：GL 渲染比例只在歌曲边界应用（appliedGlScale，startSong 时更新）——歌中分档变化只减装饰、永不 resize GL 表面（EGL 重建/纹理重铸/槽门关闭/播放器重指是 60 秒循环与汉娜结尾消失的头号嫌疑，极简档稳定后伟霖整首正常为强支持证据）；分档再校准：降档需连续 3 次慢评估（旧 2），升档保持/间隔 30s→20s；指标改呈现间隔（Choreographer 帧间隔，仅播放屏播放中采样，FrameIntervalStats 10 秒窗 p95/max/jank>25ms 计数），分档以间隔 p95 为准（慢 >20ms、快 <17.5ms——60Hz 完美间隔 16.7ms 算快，恢复在播放中可达，旧制作时长指标+<11ms 快门是升不回的陷阱）；诊断加 `bub=<Hz> int95 intMax jank` + `tierHist=` 变迁历史（带时间戳）；星星全效档 66→33ms、精简 100→66ms。
- **泡泡**：去掉 ≥33ms 推送门控、每帧推送（60Hz）；浮点平移绘制（withTransform translate）消除整数 dstOffset 横向跳变；精灵图保留；推送率每秒回报诊断（极简档读 bub=0Hz）。
- **UI 两项**：仪式卡去掉标题上方 👏、卡顶距 5%→2% 屏高（本地 1920×1080 渲染核查：标题距人物头顶约 87dp 净空、不撞齿轮/中EN/QR、倒计时可读；间奏列 👏 无人物遮挡、未动）；正在唱行修复裁尾——测量合并环境文本样式（字距）、留 3% 余量、不再受歌词 0.6 倍下限钳制（最小 9sp 缩到整行放下），「（Danny点的）」完整显示。
- **测试**：**705 个，0 失败**（v1.1.16 的 696 + 新增 9：FocusChainRobolectric 2 / SongFailureGate+VideoFailure 2 / FrameIntervalStats+间隔阈值 4 / 焦点链源码钉 1；QualityTier/FocusNavigation/AmyVideoWiring/ControlGlow 结构钉按新行为更新）。release 编译通过。
- **APK**：`MySing-v1.1.17.apk`，36,754,071 B，SHA-256 `ceb47dd157bd74cc5102ea149aaa5dcf17f12e9052acbcf58b5656db54c30221`，versionCode 108 / versionName 1.1.17（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（apksigner 实测，与 v1.1.16 同证书，可覆盖安装）。
- **验证边界（如实）**：本机无 Shield 真机。代码/测试已证明：焦点链新旧行为（Robolectric 实测）、去重/间隔指标/分档逻辑（单测）、仪式布局几何（本地渲染）。待真机定案：遥控全程手感、Amy 整首在场、伟霖整首无 60 秒循环、汉娜结尾鼓掌、泡泡平滑与装饰保持全效、便宜盒子分档。Amy 若仍不出现，诊断行 lastFail/cat/fails 一截可分清是目录、闩锁还是播放器错误码。
- **真机验收清单**：①只用遥控走查（冷启动→播放控制条→去点歌→选歌选人→管理→返回→队列面板）；②Amy 点一首整首在场；③伟霖一首整首无消失循环；④连唱 3 首伴舞在场+泡泡星星倒影在；⑤汉娜《大地》结尾鼓掌；⑥仪式标题无图标不被人物挡、正在唱括号完整；⑦管理页诊断行截一张（focus 标签/lastKey/fails/lastFail/bub Hz/int95/tier+tierHist）。

## v1.1.18 — v1.1.17 真机四症修复版：分档振荡 / Amy 静止 / 泡泡卡顿 / 遥控失效不恢复（用户报告 2026-12-26 23:17–23:24）

- **真机证据（2026-12-26 晚，Shield）**：好转项——遥控焦点恢复（继续键粉光、管理页 `focus=admin:wechat hasFocus=true lastKey=20@42s input=keys`）、Amy 上台带泡泡星星倒影、手机全正常（`bub=60Hz int95=17.0 jank=0 tier=full fails=0/2`）。仍坏四项：①「amy静止不动」——郑秀文《终身美丽》歌中 Amy 站立静止，诊断 `video=on:dance:dance-u6 x0.85 fails=0/2`（播放器报在跳、人不动）；②「泡泡卡」——`int95=17.0 intMax=67.0 jank=5`（10 秒窗 5 次 >25ms 间隔，手机为 0）；③分档振荡——`tierHist=full>reduced@7415399s,reduced>minimal@7415405s,minimal>reduced@7415427s,reduced>full@7415447s`，48 秒四连跳而 int95 完美 17.0；④遥控 5 分钟内失效两次且「全程失效」（一旦失效按什么都不恢复，后来自己正常，机制不明）。
- **症一 分档振荡根因（代码证实）**：评估循环每 2 秒无条件跑——暂停/管理页时隔窗停止喂数但永不修剪（修剪挂在 addFrame 上），陈旧慢窗每 6 秒 shed 一档；间隔样本 <30 时回退制作时长 p95 + 旧阈值（慢 >20ms 在 Shield 重屏是常态、快 <11ms 不可达）——只降不升。10 秒窗每 2 秒评估：连续 3 次慢评估 = 同一段坏帧被三重计数。无降档冷却/升档宽限。装饰歌中即时切换（只有 GL 比例锁歌曲边界），每次切换重组装饰层本身就是卡顿源。**修复**：评估只在采样活着时跑（播放屏+播放中+样本 ≥30+无锁定），制作时长回退删除（仅诊断）；降档需慢评估跨度 ≥10 秒（≥3 次）+ 降档冷却 30 秒 + 升档后宽限 30 秒；严重证据（间隔 p95 >33ms 持续 ≥4 秒）立即 shed 无视冷却（便宜盒子仍快速降，稳 30fps 盒子约 10 秒到极简）；装饰改 appliedTier 歌曲边界锁定（startSong 与 appliedGlScale 同步），严重 shed 才歌中即时减装饰（GL 比例仍只边界），管理锁定即时生效，无歌时 applied 跟随控制器；诊断 `tier=<控制器>(applied:<x>)` 两者不一致时并显。Shield 回放模拟单测（hitchClustersNeverOscillate）证明卡顿簇不再振荡。
- **症二 Amy 静止根因（代码证实链路、真机触发点待证）**：WHEN_DIRTY 链帧到达→主线程 handler→requestRender→draw→updateTexImage 任一环断裂（回调合并/丢失、生产者堵在满的 SurfaceTexture 队列），表面冻帧而 ExoPlayer 位置照常推进，位置停滞检查全盲；亦有前台播放器暂停竞态可能。旧诊断无任何读数能分开冻表面与冻播放器。**修复**：ChromaKeyRenderer 绘制计数/末次绘制/末次帧到达时间戳（AtomicLong，仅真消费纹理时打戳）；AmyGlView + GroupGlView 渲染心跳（可见播放中 Choreographer 循环，绘制年龄 ≥33ms 主动 requestRender，dispose/detach 停）；纯函数 RenderWatchdog（绘制年龄 >1000ms 且距上次恢复 ≥1000ms 才恢复）；驱动循环看门狗恢复（requestRender+计数）+ 前台播放器自愈（READY 且未播而歌在播→play()）；诊断加 `rnd=<绘制数>@<年龄>ms rec=<恢复数>`——一截分清冻表面（rnd 年龄大/rec 涨）与冻播放器。组渲染器顶点数组预分配（去逐帧 FloatArray）。
- **症三 泡泡卡顿**：主源为分档变迁重组装饰层（症一修复后歌中不再切换）；次源逐泡 withTransform lambda 60Hz×20 分配——改 canvas save/translate/drawImageRect + 单个 remember Paint（逐泡 alpha）。
- **症四 遥控失效全程不恢复根因（代码证实）**：焦点标签只在获得时写、只在根聚合 hasFocus=false 时清——焦点落在无标签节点（Material 对话框按钮）或持有者销毁后标签陈旧而聚合仍 true 时，救援被永久否决（v1.1.17 触发条件只认 label=none，陈旧标签骗过它；这正是「全程失效」）。对话框无初始焦点无标签；救援纯异步、单锚点、12×120ms 有界后放弃；每次按键都被失败救援吞掉。**修复**：`noteFocus(ownLabel,isFocused)` 全标签点统一（失去只清自己的标签，labelAfter 纯函数）；救援判据放宽为 label=none 或 hasAnyFocus=false 任一触发；救援单飞 + 按键当下同步首试 + 锚点回退链（播放：控制条→齿轮；浏览：首卡→搜索框→语音→齿轮；管理：首卡→微信行）+ 持续重试约 5 秒（42×120ms），结果 `rescue=ok:<label>#<n>/fail:<screen>#<n>` 入诊断；焦点看门狗每 500ms（仅 input=keys 且无对话框时）查真空/陈旧 dialog: 标签并救援——不等按键也自愈；四对话框按钮打标 dialog:confirm/cancel 且确认键初始落焦（requestFocusWithRetry）。控制条六键标签 player:pause/replay/accomp/dancers/quit/order。
- **测试**：**717 个，0 失败**（v1.1.17 的 705 + 新增 12：QualityTier 跨度/冷却/严重 shed/振荡回放/升档宽限 5、RenderWatchdog 4、labelAfter+看门狗接线钉 1、Robolectric 焦点丢失救援 2——持有者销毁后标签不指已销毁者（Compose 自动回焦锚点或真空，二者标签都说真话）、硬真空后一次同步救援落可见焦点且 CENTER 可激活）。release 编译 + lintVital 通过。注：`:app:testReleaseUnitTest` 任务不存在（只有 debug 变体单测），用 `:app:testDebugUnitTest`。
- **APK**：`MySing-v1.1.18.apk`，36,754,076 B，SHA-256 `8ad4b533a7ce4bf86e7f210f2d0a52032f1e80b6abd7b38779cdca3450c6a694`，versionCode 109 / versionName 1.1.18（aapt 实测），签名证书 SHA-256 `1336ee0aefc229c3f0e6c025060ec0267825dbfc83f8799c3981dd74ea2befcc`（apksigner 实测，与 v1.1.17 同证书，可覆盖安装、勿卸载）。
- **验证边界（如实）**：本机无 Shield。已证明：分档迟滞/冷却/严重 shed 逻辑与 Shield 卡顿簇回放不振荡（单测）、看门狗判据（单测）、标签真话规则与真空救援落焦+CENTER（Robolectric 实测）。待真机定案：Amy 整首 visibly 在跳、泡泡平滑、tierHist 整首平在 full、遥控故意丢焦后一键恢复（诊断 `rescue=ok:<label>#<n>` 为证）、便宜盒子严重 shed 手感。Amy 若仍静止，诊断 `rnd/rec` 一截分清冻表面还是冻播放器。
- **真机验收清单**：①Amy 一首整首在跳（不静止）；②泡泡平滑飘、装饰全程在；③管理页诊断 tierHist 整首平在 full（无 full>reduced 跳变）；④各屏/各转场故意丢焦（切歌、仪式、队列面板开关、确认框），一次方向键恢复可见焦点，诊断 `rescue=ok:<label>#<n>`；⑤诊断行截一张（rnd/rec/focus/lastKey/tier+tierHist/int95/jank）。

## v1.1.19 — v1.1.18 真机两症：泡泡每秒一卡 / 全体邀请有时没出现（用户报告+诊断截图 2026-12-27 19:15–19:17，Shield）

- **真机证据**：用户「泡泡很卡，全体邀请有时没出现」。诊断行（管理页，暂停中）：`video=on:dance:dance-w1 x1.14 · tier=full p95=18.6ms · win=1920x1080 · fails=0/2 · surf=10 · rnd=4689@50289ms rec=0 · bub=60Hz int95=17.0 intMax=84.0 jank=10 · tierHist=full>reduced@7486891s,reduced>full@7486915s · focus=admin:wechat hasFocus=true input=keys · 舞者：瓦力`，版本 v1.1.18。读法：泡泡不是恒定步进（bub=60Hz、int95 完美 17.0），是约每秒一次可见卡顿（jank 10/10s、最差间隔 84ms≈5 帧），且 jank 比 v1.1.17 的 5 翻倍；分档只抖了一次（full→reduced→full，24s，迟滞大体有效）；全体邀请缺失时 fails=0/2、无任何失败记录；焦点健康；rnd 年龄 50s 是暂停在管理页的正常读数。
- **全体邀请缺失根因（代码证实，主因）**：仪式期间点歌切掉邀请。歌播完后队列已 advance，队列读作 idle；仪式 10–20s 窗口内任何点歌（手机/TV）走 `KaraokeState.order` 的 wasIdle 路径 → onShouldStart → startSong → clearCeremony()——邀请被切掉或根本没开始。「有时」= 恰好在仪式窗口点歌的那些晚。与仪式驱动「never aborts on queue edits」的设计注释直接矛盾。**修复**：`Ceremony.deferOrderStart(ceremonyRunning)`——仪式运行中点歌只排队+舞台前置，驱动在 act 2 完成时启动队首，一首不丢。单测钉住。
- **全体邀请静默失败路径（代码证实，次因）**：组视频两条失败路全静默——播放器报错只 `groupFailed=true` 隐藏场景，lastFail/fails 永不记录；首帧门（firstFrameRendered）永不打开时渲染器永远画空、无看门狗，邀请无声消失、诊断无字。fails=0/2 与此完全相容。**修复**：GroupVideoFigure 失败带 VideoFailure（error/watchdog、phase=group、clip 名、errorCode、时间戳）进同一失败历史（只记录、不喂 solo 闩锁）；首帧看门狗 4s（GROUP_FIRST_FRAME_WATCHDOG_MS）报 gate 卡死。surf=10 解读：onTexturesReady 每次 solo 图形进组合都计数（含首次创建、换舞者/仪式进出），10 次/会话属正常进出量级，非歌中反复重建的证据；但每次图形进组合都是新 GLSurfaceView+EGL 上下文+着色器编译，是转场卡顿簇的一员（见分档宽限）。
- **泡泡每秒一卡（结构证实、量级待真机）**：泡泡/星星两个全屏 Canvas 无 graphicsLayer 隔离，与根共享 display list——泡泡 60Hz draw 失效可连带整舞台（歌词阴影文本、队列面板、按钮光晕）每帧在渲染线程重录/光栅；星星每重绘 216 次 Color.copy 分配（108×2×30Hz GC churn）；歌词 positionState 在组合期读，33ms tick 整列歌词重组（含文本布局）在主线程与泡泡时钟抢帧。手机正常（1463×720、SoC 更强、compact 计数 14/72）与此结构相容。int95/jank 只测主线程 vsync 节拍，测不到渲染线程光栅落后——指标完美而眼睛卡顿由此而来。**修复**：泡泡/星星各加 graphicsLayer 隔离（失效只重绘自身）；星星单 Paint 复用去 Color 分配；歌词改 derivedStateOf 当前行 + sweep 边界绘制期读 position（tick 只失效 sweep draw，换行才重组）。
- **分档单次下抖（推测+低风险修复）**：int95 健康时仍 full→reduced 一次——慢证据须跨度 ≥10s 或严重 p95>33 跨度 ≥4s，单靠每秒一卡（10/600 间隔）撑不起 p95>20，最像歌曲开头转场簇（表面创建/片段 prepare/歌词+BPM 加载）持续慢。**修复**：歌曲开头 12s 分档评估宽限（songStartedAtElapsedMs），转场簇不再 shed 档；便宜盒子严重 shed 路径不变（宽限后仍快速降）。
- **按设计跳过（非缺陷，备查）**：单人前奏邀请在首句 <2500ms 或无 LRC 时按设计不出现（DancerActivity.MIN_INTRO_MS，直接跳舞）；全体邀请在切歌/跳歌/源错误跳过时按设计无仪式；仪式期间不在播放屏则看不见（驱动照跑、下一首照常开始）。与本次「有时没出现」的区别：以上都与点歌时机无关，仪式窗口点歌是唯一与「有时」吻合的代码路径。

### 追加证据与修复（2026-12-27 19:33–19:36 EST，同一晚）
- 秀颖「有时出现有时消失，没有规律」；诊断：playing=true、video=on:dance:dance-x29、fails=0/2、surf=4、rnd=941@13170ms、rec=15、jank=0、tier 又一次 full>reduced>full（38s）、focus=none hasFocus=false rescue=fail:admin#3（照片里有鼠标光标，lastKey 780s 前）。随后《Lydia》《One Time》舞台全空、按钮又变「继续」。
- **渲染链断裂根因（代码查实）**：首帧门控关闭后没有任何自愈路径。onSurfaceCreated 把两个槽的门都关上；暂停的预载槽永远不会有帧入队、开不了门；前台槽若 frame-available 回调丢失同样关死一整段。看门狗只会 requestRender，门后画不出任何东西（drewAny=false，lastDraw 永不更新），rec 一路数到 15、rnd 年龄 13s，舞台全空而 fails=0。全体邀请同病：Group 渲染器的 frame-available 回调根本不开门，只靠 onRenderedFirstFrame（已知会不重发，v1.1.14 教训），门关死即邀请隐形。
- 修复：①门状态跨 surface 重建保留（新片段加载仍关门）；②Group 的 frame-available 回调开门；③看门狗改为全模式（邀请/庆祝也有网），升级策略：>1s requestRender，>2s 强制开门让下一帧消费纹理队列；诊断新增 gf=（强制开门次数）与 g=（双槽门状态）。④setReflectionEnabled 改为变化才 requestRender（此前每次重组都请求）。
- **管理页救援失败（代码查实）**：inputModeLabel 只在按键时更新，用户拿起空中鼠标后它停在 "keys" 13 分钟，看门狗每 500ms 在触摸模式里跟焦点真空搏斗并记录 fail:admin。修复：看门狗实时读 decorView.isInTouchMode；触摸模式下焦点真空正常，真遥控按键会退出触摸模式并走 dispatch 救援。
- **暂停标签再加固**：标签改读 playWhenReady（isPlaying 在重缓冲时也掉，唱着也会翻成「继续」），33ms tick 刷新快照状态。
- 泡泡 jank 间歇（jank=10 与 jank=0 两次采样）：与 surface 重建/tier 抖动/图层重录的簇状卡顿一致，而非稳态成本；本版图层隔离 + 歌首宽限 + 门控修复共同针对簇源。验收须多首连唱：舞者不消失、gf 不涨（涨说明还在愈合而非健康）、jank≈0、全体邀请在仪式中点歌也不丢、按钮标签与播放一致、管理页遥控救援 rescue=ok。

### v1.1.19 构建与交付（2026-12-27 20:09 EST）
- `:app:testDebugUnitTest :app:assembleRelease` BUILD SUCCESSFUL（含 lintVitalRelease）；718 tests，0 failures（新增 Ceremony 仪式中点歌延后用例）。
- APK：`MySing-v1.1.19.apk`，36,754,069 B，SHA-256 `0e191b5abc50abb9d607154678c0d880e780e6102f17b8814d92081baf3f2a60`，versionCode 110 / versionName 1.1.19，签名证书 SHA-256 `1336ee0a…befcc`（与 v1.1.15–18 及各伴舞包一致，可覆盖安装）。
- 验证边界：本机无 Shield，图层隔离与门控修复的实际效果未在真机证明；不报「已修好」，等用户多首连唱验收：舞者不消失、泡泡顺滑 jank≈0、gf 不涨、全体邀请仪式中点歌不丢、暂停标签与播放一致、管理页遥控救援 rescue=ok。诊断截图看：bub/int95/intMax/jank、tier+tierHist、rnd/rec/gf/g、lastFail（全体失败现记 error:group 或 watchdog:group）、focus/rescue/input。

## Publish v1.1.19 to GitHub (2026-12-28)

User directive: 「别发伴舞包，只发主程序」after his Shield verdict 「太漂亮了」.
Committed v1.1.16–v1.1.19 accumulated main-program changes (33 files: app/ +
gradle/libs.versions.toml test deps + README + this report) as 1d2744e on
v1.1.0-amy; fast-forwarded origin/main f3d2b78..1d2744e (push v1.1.0-amy:main,
no checkout, working tree untouched); tagged v1.1.19. README rewritten from
user-approved INTRO.md + install essentials; states dancer packs are
distributed separately. Release https://github.com/dannycom888/MySing/releases/tag/v1.1.19
with ONLY MySing-v1.1.19.apk (36,754,069 B, GitHub asset digest
sha256:0e191b5a…f2a60 = delivered file, verified via API). No pack APKs
uploaded. Left uncommitted by design: pack-william/pack-xiuying version bumps,
tools/pack_xiuying_pack.py, dancers/ deletions (771) and untracked media
(1,789) — not part of this release. This entry itself is uncommitted.

## v1.1.19 跟进调查 — 集体邀请仍没出来（用户报告+照片 2026-12-28 20:31 EST，Shield；诊断截图待到）

- **照片定案范围**：下一首卡「下一首：电视点的 云朵 - 化风行万里 / 4 秒后开始」在屏、泡泡星星在、首钮「暂停」粉光、伴奏中、伴舞开，舞台无全体人物。卡是 `CeremonyStage` 的仪式卡（`ceremonyNext != null` 才有），倒计时 4 秒 ⇒ `ceremonyRunning=true` 且相位已是 GROUP_INVITE、邀请段已走约 6 秒（outro 路总长 10s / 无 outro 路总长 20s、邀请段同为后 10s，两种读法邀请都已开始约 6 秒）。**相位机、仪式驱动、点歌延后、舞者选择、伴舞开关全部排除**：相位对了、卡对了、人在播放屏，缺的只是集体场景的画面。`GroupScene` 与卡同在 `CeremonyStage` 内合成，场景要么被 `groupFailed` 隐藏，要么合成了但没画出东西。
- **剩余路径枚举（逐条，含是否记 lastFail）**：
  1. **播放器报错 → 隐藏**（记 `error:group/group-invite.mp4/code<N>@<age>s`）：解码器争用（转场时单人双槽释放 + 集体 prepare + 主播放器）、源错误等。资产在仓内实测存在（2,427,089 B），非缺文件。
  2. **首帧门 4 秒内没开 → 看门狗报并隐藏**（记 `watchdog:group/group-invite.mp4@<age>s`）：真卡死（帧永不入队）与**冷启动慢**（邀请段入口才冷建 GLSurfaceView+EGL+着色器编译+解码器 prepare，4 秒预算被转场负载吃掉）记的是同一个 token，**现诊断分不开**。且看门狗不查 surface 是否就绪、播放器状态，`groupFailed=true` 后本段内永不恢复——帧 4.1 秒到也整段无邀请。这一条是代码可证的竞态缺陷候选（误杀+不恢复），但是否就是本次，须截图 token 定案。
  3. **画了但看不见**（**静默，无任何记录**）：门已开、帧在消费，但 viewport 退化/alpha/z-order/表面尺寸异常。集体场景无绘制计数进诊断行（`rnd/rec/gf/g` 全是单人舞台的），此路径现在完全不可观测——可观测性缺陷。
  4. **仪式中途离开播放屏**（按设计，静默）：驱动照跑、邀请段在屏外走完；回屏时只剩卡。照片时人在播放屏，但此前 6 秒是否在屏未知，截图无 group 记录时须问这一句。
  5. 按设计切断（不唱了/现在唱 during 仪式）：卡会同时消失，照片排除。仪式中点歌已延后（v1.1.19），且有下一首时 `queue.current != null` 本就不触发 onShouldStart。垫歌被 `celebrating` 挡住。`groupFailed` 按 assetPath remember、仪式间离组合即清，跨歌残留排除。表面中途重建：门状态保留、新纹理 frame-available 重开，至多瞬时空白，非整段缺失。暂停钮只停主播放器，`GroupScene` 硬编码 `playing=true`，排除。
- **截图决策树（到图即定案）**：lastFail 有 `watchdog:group/group-invite.mp4` 且 age 与转场吻合 → 路径 2：修法为看门狗只记录不隐藏（门晚开也能出场）+ 记录带播放器状态/surface 就绪标志以分真卡死与慢启动，必要时仪式前段预热集体 figure。lastFail 有 `error:group/.../code<N>` → 路径 1：按 errorCode 定（解码器类则 prepare 重试一次/surface 重绑）。无 group 记录 → 路径 3/4：先问是否全程在播放屏；下一版诊断行加集体绘制计数与门状态（`grp=`），再抓一次。`gf` 涨/`g` 关是单人门问题，与集体门无关；`fails=2/2` 是单人闩锁，集体独立、非病因。tierHist 若在转场掉档，appliedGlScale 变化引发表面 resize，与路径 2 冷启动叠加看。
- **处置**：等诊断截图，不凭猜测出版本。路径 2 的「误杀不恢复」与路径 3 的不可观测已确认为代码层缺陷候选，修法随截图定案一并进下一版。

## v1.1.20 — code1004 段内恢复：集体邀请 + 瓦力消失（用户真机证据 2026-12-28 20:31–20:33 EST，Shield，v1.1.19）

- **真机证据定案**：「集体邀请没出来」+ 诊断行 + 舞台照 +「瓦力不见了」。诊断：`video=on:dance:dance-u2 x1.41 · fails=0/2 · surf=13 · rnd=0 rec=0 gf=0 g=00 · lastFail=error:group/group-invite.mp4/code1004/full@150s,error:dance/s1/dance-w1/robot/code1004/full@19s,error:dance/s0/dance-w1/robot/code1004/full/dup@19s,watchdog:dance/s0/dance-u2/modern/full/dup@11s,watchdog:dance/s1/dance-u19/modern/full/dup@11s · packRetry=robot · bub=60Hz int95=17.0 intMax=67.0 jank=1 · focus=admin:wechat hasFocus=true input=keys · 舞者：瓦力`，版本 v1.1.19。决策树路径 1 命中：播放器报错（非看门狗、非静默）。同一 code1004 同秒打中瓦力双槽；降级 Amy 后双看门狗 8 秒后同 trip（dup），舞台全空而 video=on、rnd=0、g=00。泡泡 jank=1、焦点健康——不动。
- **code1004 是什么（库内查实）**：交付 APK 的 media3-common 1.8.1 dex 实测 `PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK = 1004`——渲染器/源内未预期运行时失败。资产打开 IO 错误是 2000（AssetDataSourceException 实测），非缺文件/读包失败；同片其他转场正常播放。签名与转场解码器/表面竞态吻合：集体邀请冷 prepare 的同一时刻单人图形离组合、双播放器 release；单人双槽被表面重建重新指向（surf=13）。转场解码器清点：主音频 ExoPlayer（音频解码）+ 掌声 MediaPlayer（音频）+ 单人双视频播放器（前台+预载各持一解码器）+ 集体视频播放器；舞蹈入口此前双视频解码器同瞬 prepare。
- **降级后舞台全空根因（代码查实）**：驱动 effect 只以 mode+clip 为 key。包→Amy 降级时 assetContext 切换触发播放器重建（旧对 release、新对新建），而舞蹈入口 effect 已对着刚 release 的旧播放器跑过一次；新 Amy 播放器身份变了但 effect key 没变，入口永不重跑——新播放器没人喂片，双看门狗 trip，rnd=0/g=00 舞台全空。修复：四个驱动 effect（specials 入口、舞蹈入口、播放/暂停、steering）全部加 playerA/playerB 为 key，播放器一换入口即在新播放器上重跑。
- **修复（段内恢复，不再一错整段/整首）**：纯函数策略 `VideoErrorRecovery`（仅 code1004、每爆发最多 2 次重备、30 秒干净期后重置、双槽错峰 550ms）。集体：可重试错误重建播放器+同段重载（仪式段内出场），重试耗尽才报告并隐藏；看门狗改只记录不隐藏（慢冷启动不误杀，帧到门自开）；被替换 Surface 释放（补 v1.1.17 单人侧同课）。单人：可重试错误原地错峰 re-prepare（恢复位置/速度/repeat/播放意图，门保持开、末帧不 blank；已被驱动换片或播放器对重建则放弃重试不打架），耗尽才走原降级/闩锁（且降级现已能真正出场）。舞蹈入口预载改为恒延后到 steering reload（此前仅 holdSlot1 延后）：转场同一时刻只 prepare 一个视频解码器。恢复的瞬时错误不进 lastFail，改计数入诊断 `grpr=`（集体重试）/`vr=`（单人重试）；集体绘制计数 `grp=<绘制>@<年龄>ms` 入诊断，画了看不见路径不再静默。
- **未动**：泡泡/星星图层、分档、焦点救援、歌词——jank=1、焦点健康，不回归。
- **测试与构建**：723 tests 0 failures（718 + VideoErrorRecoveryTest 4 + 接线钉 1；两条旧钉随入口预载延后更新：resetSlotFrameGate 4→3、playerB.seekTo 1→0 + slotPlayer.seekTo 1）。注：首轮 test+assemble 合跑 daemon 被 OOM 杀，分开 `--max-workers=1` 串行跑通（test 2m42s、assembleRelease 4m46s，含 lintVital）。
- **APK**：`MySing-v1.1.20.apk`，36,770,461 B，SHA-256 `b6814dcd6a29615bd17a9af35ea15fbf0f8738f946aa47c8bd7d64fa5fe71087`，versionCode 111 / versionName 1.1.20（aapt 实测），签名证书 SHA-256 `1336ee0a…befcc`（apksigner 实测，与 v1.1.15–19 一致，可覆盖安装、勿卸载）。
- **验证边界**：本机无 Shield，段内恢复的实际幅度未真机证明，不报已修好。验收：①转场集体邀请出场（仪式中点歌也不丢）；②瓦力整首在跳；③诊断 lastFail 无 code1004（恢复计数看 grpr/vr）；④grp 随集体场景涨；⑤gf/jank/focus 与 v1.1.19 同水平（gf 不涨、jank≈0–1、遥控救援正常）。多首连唱验收，非单首。

## Publish v1.1.20 to GitHub (2026-12-28)

User directive: 「更新吧，还有发一个下载连接给我，我发给朋友」.
Committed 8cfb563 on v1.1.0-amy (app/ + this report), fast-forwarded
origin/main 1d2744e..8cfb563, tagged v1.1.20. Release
https://github.com/dannycom888/MySing/releases/tag/v1.1.20 with ONLY
MySing-v1.1.20.apk (36,770,461 B, GitHub asset digest
sha256:b6814dcd…1087 = delivered file, verified via API). Direct
download: https://github.com/dannycom888/MySing/releases/download/v1.1.20/MySing-v1.1.20.apk
No pack APKs uploaded; v1.1.19 release untouched. This entry itself
is uncommitted.

## v1.1.21 — code4001 集体邀请 + 黑块 + 改名字（用户真机证据 2026-12-29 20:13–20:44 EST，Shield，v1.1.20）

- **真机证据**：①集体邀请两次没出来（《流星雨》前、《大地》前），诊断 `lastFail=error:group/group-invite.mp4/code4001` 两条、`grpr=2 grp=0`（本进程集体一次没画出）、单人正常、jank=0。②随机 Amy 伴舞位置纯黑矩形（照片），`video=on:dance:dance-u11 x0.83 rnd=1455@13018ms rec=6 gf=3 g=01 grp=360@73341ms grpr=3 jank=11 intMax=117 bpm=200 fails=0/2`。
- **集体 code4001 根因（代码+计数查实，解码器释放时序为推断）**：v1.1.20 恢复名单只认 code1004，4001（ERROR_CODE_DECODER_INIT_FAILED）直接报告隐藏。且重试时序有缺陷：延迟先跑，之后 release 旧播放器+建新+prepare 同一瞬间，旧解码器未释放完新解码器初始化即失败——每次邀请 grpr 只涨 1 后以 4001 隐藏、触发重试的 1004 被消费不记录，与证据吻合。集体片实测 1232×660 High@L3.1（单人 512×800 High@L3.0），播放器构建参数与单人一致（裸 Builder+volume=0），转场解码器清点：主音频+单人双视频+集体视频（掌声为 wav 无解码器）。修复：报错即 release 旧播放器并换入新实例，延迟在新 prepare 之前跑、让解码器池排空；恢复名单扩大到 4000/4001/4002/4003（瞬时解码类），4004/4005（格式超能力/不支持，重建同判）不纳入。重试次数/间隔/错峰不变。
- **黑块根因（代码查实）**：门关着不画（透明），但看门狗 forceOpenSlotGates（gf=3）强开门后，若生产者真卡死、纹理从未入队帧，采样空纹理读黑，黑色色度远离抠像绿，shader 画不透明黑块。修复：单人+集体绘制前查 SurfaceTexture.timestamp，==0（从未消费过真帧）不画，失败保持透明。黑块与集体 4001 是否同源（解码器资源耗尽）为猜测，未证实；jank=11 与 rnd 停滞说明当晚转场负载高。
- **chen jing Muse 评审三条恢复缺口（代码核实属实，全部修）**：a. 集体恢复从头播→按仪式时钟位置估计（load/toggle 时 rebase，不信任卡死播放器的 currentPosition）seek 恢复，循环取模。b. 集体只在 playing 时重试→暂停也重试，新播放器保持暂停待时钟恢复。c. solo 恢复 seek 没补延迟→纯函数 recoverySeekMs 加实际恢复耗时×速度（暂停不加），specials 不再慢 350–1450ms。
- **点歌页改名字**：顶部「（名字）」可点（下划线），prompt 改名，空/取消保留旧名，存 sk_name 并刷新；中英 i18n。布局/黄框未动。
- **未动**：泡泡/星星/分档/焦点。
- **测试与构建**：724 tests 0 failures（723 + recoverySeekMs 1；4001 用例由不重试改重试）。assembleRelease 含 lintVital 通过。注：首轮误跑不存在的 testReleaseUnitTest（只有 debug 变体单测，同 v1.1.18 记录）。
- **APK**：`MySing-v1.1.21.apk`，36,770,471 B，SHA-256 `48a4ce8e2cbe37432a90688f004546fc36cd4a3d73ef98c6ccdd16a1e65a2ff5`，versionCode 112 / versionName 1.1.21（aapt 实测），证书 SHA-256 `1336ee0a…befcc`（apksigner 实测，与 v1.1.20 一致，覆盖安装勿卸载）。未发 GitHub（等用户「更新吧」），README 本地已同步 v1.1.21 未 push。
- **验证边界**：本机无 Shield，不报已修好。验收：①集体邀请连场出场、grp 涨、lastFail 无 4001；②无黑块（最差透明无伴舞）；③点歌页点名字能改；④多首连唱。
