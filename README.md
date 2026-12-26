# CourseFlow

[下载 1.3.3 APK](release/CourseFlow-1.3.3.apk)　·　Android 10 及以上　·　`com.etherealnymph.courseflow.next`

课表、日程、笔记、待办、录音和闹钟都保存在手机上。无需账号，仅手动检查与下载更新时需要网络。

CourseFlow is a local Android planner with timetables, notes, tasks, recordings and alarms. The public build starts with optional sample content.

在「设置」中点「检查更新」。若当前版本还没有该按钮，先下载安装上方的 APK 覆盖升级。手动检查时读取 [更新清单](release/update.json)，选下载后校验大小、SHA-256、包名、签名及版本号，再交给系统确认。也可以在更新页选本地 APK。首次安装更新可能需要在系统设置中允许此来源安装应用。请勿卸载旧版。更新不上传个人数据。

Updates are optional. Use **Check for updates** in settings to download or select a newer, same-signed APK. Confirm installation in Android to keep existing data.

沿用上一版的应用 ID 和签名，可覆盖升级。无 .next 后缀的早期版本仍为独立应用，数据和授权彼此独立。

<p>
  <img src="preview/day.webp" width="260" alt="日间界面">
  <img src="preview/night.webp" width="260" alt="夜间界面">
</p>

*Android 14 模拟器截图。*

## 开始使用

- **首次启动**　选择「看看示例」或「从空白开始」。示例课表从本周一开始，示例闹钟和待办提醒默认关闭。
- **从旧版迁移**　在旧版分别导出课表及笔记与待办 JSON，在 CourseFlow 的设置里导入。确认内容无误后再处理旧版。附件和录音文件需单独保留，原来的文件访问授权可能需要重新授予。
- **课表和日程**　点击周次选择日期，点击星期或节次高亮一列或一行。支持跨节次、多周段、单双周、冲突分栏和分次指定教师与地点。轻触课程可查看详情。
- **笔记和待办**　支持富文本、图片、录音和私密笔记。私密空间密码无法找回。待办可设置开始、提前和截止提醒，已完成项目排在末尾。
- **闹钟**　支持工作日、非工作日、额外日期与星期组合。节假日和调休可手动修订。需要提醒时，请检查通知与精确闹钟权限。
- **外观**　在「设置」中调整主题，进入「显示设置」调整字号和窗口宽度。

## 1.3.3 的变化（2026-12-26）

增加手动更新、在本机选择 APK 和系统安装确认。检查版本不会自动下载或安装。

## 1.3.2 的变化（2026-12-26）

显示设置和关于页列出安装包版本号、该版更新日期和作者主页入口。版本信息来自已安装的应用，日期来自 `res/values/release.xml` 中的发布记录。自定义版本与记录不符时，日期显示为待确认。

## 1.3.1 的变化

周日程按本地日期索引待办，保存数据或切换时区后重建索引。课表预先计算每列的课程布局和可显示文字。已保存的数据不再在每次启动时重写，内部文件使用紧凑 JSON，导出文件保持可读。普通前台切换不再重复登记闹钟。

## 显示设置

主题可选跟随系统、日间和夜间。字号支持跟随系统、90%、115% 和 130%。默认窗口大小可选自适应或 360、480、720 dp 的内容宽度上限，小屏和分屏会按可用空间缩小。选择会保存在本机。

## 在 Windows 构建

需要 JDK 17、Android SDK Platform 34 和 Build-Tools 34.0.0。可在 Android Studio 打开项目，或使用 PowerShell 脚本。脚本使用 AAPT2、javac、R8、zipalign 和 apksigner，输出 `dist/CourseFlow-1.3.1.apk`。

```powershell
.\build-apk.ps1 -JdkPath $env:JAVA_HOME -SdkPath $env:ANDROID_HOME
```

签名密钥别名为 `courseflow`。可使用 `APK_KEYSTORE_PATH` 指定密钥库，口令从 `APK_KEYSTORE_PASSWORD` 读取。默认路径是 `%LOCALAPPDATA%\Guanlan\AndroidSigning\CourseFlow\next.p12`。脚本也能读取同目录中由当前 Windows 用户通过 DPAPI 保护的 `password.dpapi`。请在仓库外保管签名文件，后续更新须沿用同一私钥。

默认脚本和 Gradle 使用示例数据构建。若需要仓库原有的学期预置数据，可在 PowerShell 本地运行 `.\build-apk.ps1 -Demo:$false -OutputSuffix '-personal'`。两种构建共享应用 ID，使用各自的数据文件。公开发布请使用默认配置。

## 测试

在项目根目录执行以下命令。数据层测试使用 JVM 与临时目录，性能测试使用 10,000 条模拟待办，分别报告第一次查询及后续的中位数与 P95。

```powershell
.\_test\run-tests.ps1
& "$env:JAVA_HOME\bin\java.exe" -cp "_test\out;_test\lib\json.jar" AgendaBench
```

## JSON 格式

### 课程表（schema v2）

完整示例见 [`samples/timetable-example.json`](samples/timetable-example.json)。

```json
{
  "schema": "courseflow.timetable",
  "version": 2,
  "name": "2026–2027 第一学期",
  "termStartDate": "2026-08-31",
  "timeSlots": [
    { "id": "p1", "name": "第 1 节", "segments": [{ "start": "08:30", "end": "09:15" }] },
    { "id": "p2", "name": "第 2 节", "segments": [{ "start": "09:20", "end": "10:05" }] }
  ],
  "courses": [
    {
      "id": "c1",
      "name": "高等数学",
      "code": "MATH1001",
      "location": "教学楼A201",
      "teachers": ["李老师"],
      "color": "#6C78D2",
      "sessions": [
        {
          "dayOfWeek": 1,
          "slotId": "p1",
          "endSlotId": "p2",
          "weeks": "1-10, 12-17",
          "weekRanges": [
            { "start": 1, "end": 10, "parity": "all" },
            { "start": 12, "end": 17, "parity": "all" }
          ],
          "location": "教学楼A201",
          "teachers": ["李老师"]
        }
      ]
    }
  ]
}
```

| 字段 | 说明 |
| --- | --- |
| `termStartDate` | 第一周开始日，`yyyy-MM-dd`，按周一归一 |
| `timeSlots[].segments` | 一个时间段可包含多个分段 |
| `courses[].code` | 课程代码 |
| `courses[].sessions[].slotId` | 开始节次 |
| `endSlotId` | 结束节次；省略表示单节 |
| `weeks` | 周次字符串，支持多区间与单双周 |
| `weekRanges` | 结构化周次，优先于 `weeks` |
| `location` / `teachers` | 可选的单个安排覆盖；省略则用课程级默认 |
| `weekParity` | 兼容旧字段：`all` / `odd` / `even` |

同时兼容原始中文格式（可直接导入）：

```json
{
  "timetable": {
    "星期一": [
      {
        "节次": "第一节",
        "课程": "高等数学",
        "教师": "李老师",
        "课程代码": "MATH1001",
        "周次": "1-10, 12-17",
        "地点": "教学楼A201"
      }
    ]
  },
  "extra_courses": [
    {
      "课程": "数学竞赛精讲",
      "教师": "王老师",
      "周次": "2-3, 7-10",
      "星期": "星期六",
      "节次": "第1-8节",
      "地点": "教学楼A209"
    }
  ]
}
```

导入时会自动合并连续节次、跳过「停课」行，并把同一课程的不同教师/地点/周次拆成独立安排。

### 笔记与待办

完整示例见 [`samples/notes-example.json`](samples/notes-example.json)。

- `notes[].attachments` / `todos[].attachments` 保存附件元数据。
- 私密空间导出结构：

```json
{
  "private": {
    "salt": "base64…",
    "verifierIv": "base64…",
    "verifierCipher": "base64…",
    "notes": [
      { "id": "secret_…", "iv": "base64…", "cipher": "base64…", "updatedAt": 1793960000000 }
    ],
    "cipher": "AES-256-GCM",
    "kdf": "PBKDF2-HMAC-SHA256"
  }
}
```

密码永远不会写入文件。私密附件文件保存在应用私有目录，附件路径/名称等元数据在密文中。

### 待办清单

可从应用中载入三条示例待办，也能导入以下格式的清单。

```json
{
  "todo_list": [
    { "title": "练习册 P30-31", "deadline": "2026/11/9 00:00 (周日24:00)" },
    { "title": "期中考试", "content": "11月14日（周六）下午2点-4点", "timestamp": "2026/11/14 14:00" },
    { "title": "大学物理考试", "content": "明天 12:30" }
  ]
}
```

也支持 `category` + `items` 的知识清单形式，会作为一项无日期待办导入，正文保留换行。

### 节假日

完整示例见 [`samples/holidays-example.json`](samples/holidays-example.json)。

```json
{
  "holidays": [
    { "date": "2026-10-01", "name": "国庆节", "type": "holiday" },
    { "date": "2026-10-10", "name": "调休上班", "type": "workday" }
  ]
}
```

未列出的日期：周一至周五为工作日，周六周日为休息日。`workday` 会覆盖周末，`holiday` 会覆盖工作日。


作者 [Etherealnymph](https://etherealnymph.github.io/web-projects/index.html)。在显示设置中轻点作者按钮即可打开主页。
