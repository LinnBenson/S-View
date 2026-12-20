# S View

**在 Android 手机上编写网页工具，也让它们在 Wear OS 手表上运行。**

S View 把 JavaScript 编辑器、项目资源管理和网页运行窗口放在一个应用里。用 HTML、CSS 和 JavaScript 构建界面，通过 `sview` 接口访问设备能力；既可以在手机上直接编辑，也可以连接电脑浏览器继续开发。

[下载安装包](https://github.com/LinnBenson/S-View/releases) · [源代码](https://github.com/LinnBenson/S-View) · [Apache-2.0](LICENSE)

## 可以用它做什么

- **编写和运行网页项目**：支持真实 DOM、HTML、CSS 和 JavaScript，运行内核为 GeckoView。
- **管理独立工作区**：每个项目分别保存代码、资源、全局变量和窗口配置，支持分类、置顶、排序及 ZIP 导入导出。
- **复用公共模板**：多个项目共用入口、样式和脚本，也可以用项目内同名文件单独覆盖。
- **调用 Android 能力**：读写文件、发送网络请求、接收分享、预览图片，以及使用通知、定位、蓝牙、NFC 等接口。
- **在电脑上编辑**：通过局域网网页管理项目文件、模板、项目变量和共享数据库，搜索 Lucide 图标并复制名称。
- **在手表上使用**：同步选定项目到 Wear OS，使用适配圆屏的项目列表和环形磁贴入口。

## 安装

最低要求为 Android 8.0（API 26）。手机与手表使用同一套应用，根据设备支持的 ABI 选择安装包：

| 文件 | 架构 |
| --- | --- |
| `S-View-<版本号>-arm64-v8a.apk` | 64 位 ARM |
| `S-View-<版本号>-armeabi-v7a.apk` | 32 位 ARM |
| `SHA256SUMS.txt` | 安装包 SHA-256 校验值 |

大多数较新的手机使用 ARM64；手表请按实际架构选择，不要仅凭设备类型判断。Wear OS 同步功能需要手机与手表完成系统配对，并且两端均安装 S View。

安装 APK 时，Android 可能要求允许当前文件管理器或浏览器安装应用。更新时使用相同签名的安装包覆盖安装；卸载会删除应用私有目录中的项目和数据，请先备份。

## 第一个项目

1. 打开 S View，点击右上角的添加按钮创建项目。
2. 编辑 `main.js`，写入下面的内容并保存。
3. 返回项目列表，点击项目卡片运行。

```javascript
const app = document.querySelector('#app');

app.innerHTML = `
  <div style="padding: 24px; text-align: center">
    <h2>你好，S View</h2>
    <button id="count">点击了 0 次</button>
  </div>
`;

let count = 0;
document.querySelector('#count').addEventListener('click', (event) => {
  count += 1;
  event.currentTarget.textContent = `点击了 ${count} 次`;
});
```

默认入口是 `/index.html`，其中包含 `<main id="app"></main>`，并加载 `/main.js`。可以继续添加 CSS、图片或其他脚本，通过项目资源路径引用。

在项目设置中调整名称、图标、配色，以及窗口尺寸、位置、边距、圆角和遮罩透明度。手机上将遮罩透明度设为 100% 并允许 S View 显示悬浮窗后，从首页、编辑器或局域网编辑器运行项目时会优先使用系统悬浮窗。其他情况下使用应用内窗口。

运行窗口可见时保持亮屏，关闭项目或退到后台后恢复系统熄屏行为，仍可按电源键主动锁屏。

## 模板、变量与资源

资源按“当前项目优先、全局模板其次”的顺序解析。项目中的同名文件只影响当前项目，不会修改公共模板。

「设置 → 模板文件」用于管理全局模板。内置入口、公共样式和公共脚本，以及 jQuery、Lucide、Alpine.js 库，可供项目引用。系统模板默认折叠在列表顶部，展开后可逐个编辑或还原；点击分组右侧的还原按钮并确认，可恢复全部系统模板，自建模板不受影响。系统模板不能删除，更新应用不会覆盖已有模板修改。Alpine.js 可在项目的「引用 → 快速添加」中选择，默认延后加载（defer），无需联网。

项目的「引用项」支持设备上的 JavaScript 和 CSS，例如 `device:/Download/lib.js`。请先在设置中允许设备存储访问。运行时读取本机文件；同步到手表后，手表上也需要有对应文件。模块相对导入的设备脚本也要加入引用项。

入口模板中的两个占位符用于插入项目配置：

```html
<!-- sview:variables -->
<!-- sview:references -->
```

变量占位符应放在引用项之前。自行编写入口时，如果移除对应占位符，该部分内容就不会自动插入。

脚本可用 `await sview.storage.play('/sounds/done.mp3')` 播放项目音频，也可传入 `device:/Music/bell.mp3` 播放已授权的设备文件。需要循环时传入 `{ loop: true }`，保存返回的句柄即可暂停、恢复或停止播放。窗口关闭时自动停止。

下载、保存或复制到共享存储的常见图片、视频和音频会自动提交媒体扫描。已有文件可用 `await sview.system.scanMedia('device:/Pictures/photo.jpg')` 补扫。需要设备存储权限，仅支持单个可读文件。请求提交后相册可能稍晚刷新，含 `.nomedia` 的目录可能被系统忽略。

用外部应用查看文件时，可调用 `await sview.system.open('/docs/说明.pdf')`，也支持 `device:/Movies/demo.mp4` 等设备文件。APK 同样使用 `open()`，由系统安装器确认。

项目全局变量支持文本、数字、布尔值、数组和对象；数组与对象使用 JSON 编辑。这些变量属于项目配置，与浏览器的 `localStorage`、应用共享数据库是不同的数据。

## 局域网编辑器

在手机打开「设置 → 局域网编辑器」，设置端口和访问密码，启动服务。电脑连接同一局域网后，在浏览器打开手机显示的地址并登录。

网页提供四个入口：

| 页面 | 用途 |
| --- | --- |
| 项目 | 管理项目、编辑代码与资源、修改窗口设置、导出项目 |
| 模板文件 | 编辑所有项目共用的模板和资源 |
| 共享数据库 | 查看、搜索、新增、编辑和删除应用共享变量 |
| 图标库 | 连续预览内置 Lucide 图标，搜索并点击复制名称，不分页 |

项目编辑器右上角可管理当前项目的全局变量。点击“运行”会先保存，再在手机上运行项目；网页本身不提供运行预览。

切换应用后仍可编辑文件，通知中可停止服务；主动退出或移除任务时停止。网页运行项目时需将手机应用切回前台。连接使用 HTTP，应只在可信网络中开启。网页保存直接覆盖本次修改的文件；点击保存或按 ⌘/Ctrl+S 时，当前文本也会重新写入。选中多行后，Tab 增加缩进，Shift+Tab 减少缩进。

代码编辑支持离线 JS、CSS 和 S View 接口补全；输入前缀或点号时显示候选，也可按 Ctrl+Space 呼出。方向键选择、Enter 插入、Esc 关闭，Tab 始终用于缩进。HTML 的 `<script>`、`<style>` 和 `style` 属性也支持对应补全。补全根据文本位置及浏览器提供的原生接口生成，不执行项目代码，不提供完整的跨文件类型分析；超过 20 万字符的文件不启用补全。

网页单文件传输上限为 16 MB，文本直接编辑上限为 2 MB，项目 ZIP 导出上限为 64 MB。较大的项目可在手机端导出。

## FTP 编辑器

在手机打开「设置 → FTP 编辑器」，设置端口和访问密码并启动。电脑连接同一局域网，使用支持 FTP 的客户端或编辑器连接页面中的地址，用户名为 `sview`，选择被动模式。打开远程文件编辑后，需由客户端上传保存。

连接后可访问「项目」和「全局模板」。项目目录名称附带项目 ID，支持文件下载、上传、重命名、删除及目录创建；项目创建和配置仍在手机或局域网网页中完成。单文件上传、下载上限为 16 MB，最多同时连接两个会话，不支持断点续传。项目没有独立 `index.html` 时，继续使用全局入口模板。

上传前请关闭手机代码编辑页面，避免未保存内容被覆盖。FTP 不提供跨客户端的版本冲突检查，请勿同时从多处编辑同一个文件。上传完成后，按原来的手表同步操作将项目更新传到手表，手表端无需开启 FTP。

服务仅在手机端提供，切换应用后通过前台服务继续运行，通知中可停止；主动退出或移除任务时停止。普通 FTP 不加密，仅在可信局域网使用；不支持 SFTP 或 FTPS。

## 桌面小部件与手表磁贴

### 手机桌面

在系统小部件列表中添加「项目快捷方式」，选择需要显示的项目。小部件可随桌面调整大小，最多配置 16 个项目位置，具体尺寸和重新配置入口取决于桌面应用。显示数量与桌面占格不符时，在小部件配置页把「当前占格」设为实际列数和行数后保存；例如一行占两格，设置为 2 列、1 行。在另一尺寸下再次校准可进一步修正格间距。更换桌面网格或折叠状态后，可分别校准。

已授予悬浮窗权限时，点击快捷方式直接打开悬浮运行窗口；未授权时，进入 S View 后运行项目。悬浮窗口沿用项目的窗口配置，锁屏、撤销权限或结束应用会停止运行。

### Wear OS

在手机「设置 → 手表连接」中选择需要同步的项目并调整顺序，然后点击同步。

**同步会替换手表工作区。** 手表上的项目资源、模板和共享数据库以手机同步内容为准，手表本地修改不会反向合并；未选中的旧项目会移除，网页缓存会清除。同步中断时保留原工作区。

每个项目可以分别启用：

- **扩展显示**：同步到手表时，将窗口宽高改为 100%、四边距改为 0dp，手机原配置不变。
- **磁贴入口**：在环形磁贴中显示项目，默认关闭，最多选择 8 个。

同步后，在手表系统中添加 S View 磁贴。点击扇区运行项目，关闭后回到系统；点击中央 Logo 打开应用。手表运行界面可从左侧边缘右滑返回，项目网页自身仍需为圆形屏幕设计布局。

手表日志保存在手表本地，通过手机手表连接页的日志入口查看。读取时需要两端连接，清除缓存会删除日志。同步包上限为 512 MiB、20000 个文件和目录条目。

## 系统接口

脚本通过全局 `sview` 对象调用原生能力。**完整参数、返回值和可复制示例，以应用内「设置 → 系统接口」为准。**

| 命名空间 | 主要能力 |
| --- | --- |
| `sview.system` | 设备和屏幕信息、通知、震动、定位、蓝牙、Wi-Fi、NFC、健康记录等 |
| `sview.interaction` | 运行窗口控制、图片预览、运行事件监听 |
| `sview.storage` | 文件与目录读写、复制、流式处理 |
| `sview.network` | 原生网络请求、TCP 端口扫描、本地热点、聊天及上传服务器 |
| `sview.script` | 共享数据库、接收分享内容等 |

需要权限的能力，请先在「设置 → 权限」中授权。设备硬件、Android 版本和系统服务会影响接口可用性，手机支持的能力不一定在手表上可用。

### 文件与设备路径

普通路径相对于当前项目；`device:/` 指向设备主共享存储，需要设备存储权限，系统保护目录仍受 Android 限制。

```javascript
await sview.storage.write('data/message.txt', '你好');
const file = await sview.storage.open('data/message.txt');
console.log(await file.text());

await sview.storage.copy(
  'data/message.txt',
  'device:/Download/message.txt'
);
```

`open()` 返回标准 `File`，普通读取上限为 32 MB；大文件可使用流式读取。复制默认不覆盖同名目标，是否覆盖可通过参数指定。

图片和链接可以直接使用设备路径：

```html
<img src="device:/Download/photo.jpg">
<a href="device:/Download/document.pdf">打开文档</a>
```

这项映射适用于 `img.src` 和 `a.href`，不包含 `srcset`、CSS 或其他标签。图片也可通过 `sview.interaction.preview(path)` 全屏预览，支持缩放和拖动，双击复位、单击关闭；该接口接收路径，不接收网络 URL。

### 网络与本地服务

`sview.network.request(url)` 使用原生网络请求，不受网页 CORS 限制；普通 `fetch`、`XMLHttpRequest` 和 `$.ajax` 仍遵循浏览器规则。HTTPS 请求保留证书校验。

`hotspot()` 创建供局域网设备通信的本地热点，不共享移动网络。`chatServer()` 提供聊天网页，`uploadServer()` 提供文件接收网页。文件和图片上传默认上限均为 512 MB，可调低。三个接口均可在配置对象中传入 `onError(error)` 和 `onClose()`，分别处理错误和关闭通知。

`server({ home, onRequest, ... })` 可创建自定义 HTTP 服务器。`home` 支持项目路径或 `device:/Download/home.html` 等设备路径，设备路径需要允许设备存储访问。`/` 返回指定 HTML，其他路径优先返回项目文件，找不到文件时交给 `onRequest(request)`，通过标准 `Response` 返回文字、JSON 或 HTML。设备首页的同目录资源不会自动公开。支持 `onError`、`onClose`，默认端口 8080、超时 30 秒、正文上限 16 MiB、并发连接数 4。静态文件只接受 GET/HEAD；动态响应完整接收后发送，不支持 WebSocket、HTTPS 或持续推送。项目文件可通过对应路径访问，不应在其中存放私密资料。


上传服务将完成的文件保存到设备 `Download`，同名文件自动改名。聊天附件只保留在会话缓存中，关闭服务后清理。项目关闭或应用退出时会释放相关服务；已经保存到 `Download` 的文件不会随服务关闭而删除。

### 分享与 URL 启动

手机项目设置中的“共享来源”支持禁用、全部、文本、文件，默认禁用。启用后，其他应用可以分享给 S View；多个项目符合类型时选择目标，只有一个时直接运行。

```javascript
const share = await sview.script.getShare();
console.log(share.title, share.text);
for (const file of share.files) {
  console.log(file.name, file.size);
}
```

文件以标准 `File[]` 返回。手机系统分享最多接收 16 个文件、合计 32 MB；本次运行结束后清理临时副本。普通启动时返回空文本和空文件数组。

手机和手表均支持以下 URL：

```text
sview://task?name=项目名&share=传递参数
```

查询参数需要 URL 编码。按列表顺序运行第一个同名项目，`getShare()` 返回的 `title` 为 `URL Schemes`、`text` 为 `share` 参数。URL 启动不受“共享来源”限制；手表不接收 Android 系统分享。

### 健康记录

`sview.system.getHealthInfo()` 读取已有记录，不启动主动健康测量。手机使用 Health Connect，手表独立读取本机 Health Services 数据。两端返回同一结构，但缺失或不支持的数据会标明状态，不会用 0 代替。

手表暂不支持血氧和睡眠历史，其他数据也取决于设备和系统提供的记录，不保证与厂商健康应用首页一致。

## 数据保存与备份

| 数据 | 保存和清理方式 |
| --- | --- |
| 代码、资源、项目配置 | 保存在应用私有目录，可通过项目 ZIP 导出 |
| 项目全局变量 | 随项目配置保存，并包含在项目导出中 |
| `localStorage`、IndexedDB、持久 Cookie | 按项目隔离，清除缓存或删除项目时清理，不包含在 ZIP 中 |
| 共享数据库 | 所有项目共用，清除缓存或删除项目不会清空，不包含在单个项目 ZIP 中 |
| 运行日志 | 按项目保存，清除缓存或删除项目时清理 |
| `device:/` 中的文件 | 保存在设备共享存储，需由用户或脚本管理 |

手机打开「设置 → 通用 → 数据备份还原」可将全部项目（含资源和日志）、分类、全局模板及共享数据库保存到一个 ZIP。还原前请关闭运行中的脚本；确认后，手机上的这些数据会被备份内容整体替换。网页存储和设备共享目录中的文件需另行保存。

项目菜单中的“导出”生成 ZIP，通过首页导入按钮还原。重复导入会创建独立项目。全局模板随导出包保存快照，导入后成为项目内文件，不覆盖设备上的公共模板；网络引用只保留地址，不打包远程内容。项目导入包最多包含 10000 个条目，解压总大小不超过 512 MB，配置文件不超过 1 MB。

设置中的“清除缓存”会清理网页数据、Cookie、运行产物、日志，以及项目资源根目录下的 `cache` 文件夹。其他资源、配置和模板保留。卸载应用会删除应用私有数据，重要项目请另行保存。

共享数据库可在设置、局域网编辑器或脚本中管理：

```javascript
await sview.script.db.set('preferences', { sound: true });
const preferences = await sview.script.db.get('preferences');
```

数据库最多保存 1000 个键，键名不超过 128 个字符，单值上限为 48 KB，总值大小上限为 2 MB。

## 网页表单

运行页面支持下拉单选、多选，以及 `alert()`、`confirm()`、`prompt()` 弹窗，均在当前界面内显示。手机选择器跟随系统深浅色，三种 JavaScript 消息弹窗沿用应用弹窗样式；手表使用全屏布局。单选点选即返回，多选和输入确认后回传，取消保留原值；`confirm()` 取消返回 `false`，`prompt()` 取消返回 `null`。

文件输入支持单选、多选及 `accept` 类型过滤，直接在弹层中浏览设备目录或项目资源，没有设备存储权限时显示提示，不跳转其他页面。文件夹上传和直接调用相机拍摄暂未接入。

颜色输入提供色板，可展开 RGB 与十六进制调整；日期、月份、周、时间和本地日期时间使用滚轮选择，并检查最小值、最大值与步长。

## 文本模板

`sview.script.code(file, replace = {})` 同步读取 UTF-8 文本并返回字符串，可直接用于 `content()` 或模板字符串，无需 `await`。

```js
// /templates/card.html 内容：<h2>{{title}}</h2><p>{{rows.0.1}}</p>
const html = sview.script.code('/templates/card.html', {
  title: '专注计时', rows: [['分钟', 25]]
});
content('main#app', `<div>${html}</div>`);
```

文件路径相对于资源根目录，仅支持本地文件。先查找全局模板，再查找项目资源；全局同名文件优先，两处都不存在时返回空字符串。路径非法、越界或读取失败会同步抛出错误。读取的是文件原文，不会注入运行脚本。

占位符支持嵌套对象、多维数组和两端空格，只读取对象自身属性。字符串和数字会被替换，其他类型及不存在的路径保留原占位符。不执行表达式，不递归替换，也不转义 HTML；外部输入中的 HTML 会被原样插入。适合小型模板，避免在动画或高频刷新中反复读取。

## 从源码构建

使用 Android Studio 打开仓库根目录，并安装构建配置要求的 Android SDK。当前配置为 `compileSdk 37.2`、`targetSdk 36`、`minSdk 26`。

```sh
./gradlew :app:assembleRelease
```

构建生成 ARM64 和 ARMv7 两个未签名 Release APK。可使用项目提供的脚本签名并打包：

```sh
python3 scripts/package_release.py \
  --version <版本号> \
  --sdk <Android-SDK目录> \
  --keystore <密钥库路径> \
  --password-file <密码文件路径> \
  --alias <密钥别名> \
  --output <输出目录>
```

版本号应与 `app/build.gradle.kts` 一致。密钥库、密码文件与本机 SDK 配置不应提交到仓库。自行签名的安装包不能直接覆盖不同签名的已安装版本。

实现说明见 [架构文档](docs/architecture/)。

## 开源许可

S View 以 [Apache License 2.0](LICENSE) 发布。第三方组件及资源仍遵循各自的许可：

| 组件 | 许可证 |
| --- | --- |
| GeckoView | Mozilla Public License 2.0 |
| Lucide | ISC |
| MDN CSS 补全数据 | CC0 1.0 |
| jQuery | MIT |
| Alpine.js 及其 Vue 响应式模块 | MIT |
| JetBrains Mono | SIL Open Font License |
| OkHttp、Okio、Prism4j、ZXing Core | Apache License 2.0 |

随附许可文件位于 [`app/src/main/assets/licenses/`](app/src/main/assets/licenses/)；Lucide 图标资源另附 [许可证](app/src/main/assets/lucide/LICENSE)。GeckoView 的源码及构建信息可参阅 [Mozilla 项目文档](https://firefox-source-docs.mozilla.org/mobile/android/geckoview/)。

### 监听通知

先在设置 → 权限中授予“通知使用权”，再调用 `sview.system.notifyMonitor({ onStart, onMessage, onError, onClose })`。接口立即返回 `{ close() }`，无需 `await`；`onMessage` 接收启动后的通知新增、更新和移除事件。退到后台后继续监听，运行窗口关闭时自动停止，也可调用返回对象的 `close()`。不读取历史通知；敏感内容是否可见由系统决定。完整字段与示例见应用内系统接口说明。

### 网页录音与相机

手机和手表均可在设置 → 权限中授权麦克风和相机。项目页面在前台调用 `navigator.mediaDevices.getUserMedia({ audio: true })` 采集音频，或传入 `video: true` 使用相机；可用标准 `MediaRecorder` 录制。设备必须具备对应硬件。

`MediaRecorder.stop()` 只结束录制，还应对 `stream.getTracks()` 中的轨道调用 `stop()` 释放设备。运行窗口关闭时会销毁网页会话，原生兜底释放采集；需要保留的录音应在关窗前保存。只授权当前项目的本地来源，不授权外部网页；不提供后台采集保活，格式和设备约束以浏览器实际支持为准。

CSS 补全数据的来源和再生成方式见 [补全数据来源](app/src/main/assets/lan-editor/补全数据来源.md)。
