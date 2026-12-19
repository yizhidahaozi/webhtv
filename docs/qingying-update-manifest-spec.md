# 轻影升级清单（update manifest）规范

本文记录 `com.qingying.tv` 定制版升级清单的字段约定，重点是 **`name` 字段必须带构建时间戳**。这个坑曾导致「已装 5.6.1 仍反复提示可更新」，务必遵守。

## 背景：为什么 name 必须带时间戳

客户端 `Update.hasUpdate()` 判断是否有更新的逻辑：

```java
if (code > BuildConfig.VERSION_CODE) return true;   // 清单 code 更大 → 有更新
if (code < BuildConfig.VERSION_CODE) return false;  // 更小 → 无更新
return AppVersion.isNewer(name);                     // code 相等时 → 比较 name
```

`AppVersion.isNewer()` 比较的是 **tag 里的构建时间戳**（`yyyyMMddHHmm`，12–14 位数字），且有一行兜底：

```java
if (currentStamp.isEmpty() || targetStamp.isEmpty()) return true;  // 任一方无时间戳 → 判为有更新
```

已装 APK 的 `fullName()` 形如 `5.6.1-202612191514`（带时间戳）。如果清单 `name` 写成 `v5.6.1-qingying` 这种**无时间戳**的格式，就会触发兜底逻辑，导致永远判为「有更新」。

## 字段规范

| 字段 | 要求 | 示例 |
|---|---|---|
| `name` | **`vX.Y.Z-yyyyMMddHHmm`**，时间戳与 APK 的 `BUILD_TIME` 一致 | `v5.6.1-202612191514` |
| `versionName` | 与 `app/build.gradle` 的 `versionName` 一致 | `5.6.1` |
| `code` | 与 `app/build.gradle` 的 `versionCode` 一致 | `561` |
| `apk` | 完整 https 直链 | `https://github.com/.../leanback-armeabi_v7a.apk` |
| `size` | APK 实际字节数 | `141520492` |
| `sha256` | APK 的 SHA-256，逐字节一致，否则 `verifyApk()` 拒绝安装 | `81a0b7c8...` |

> **禁止**把 `name` 写成 `v5.6.1-qingying`、`v5.6.1` 这类不带 12 位时间戳的格式。

## 官方 workflow 发布（推荐，不会踩坑）

`.github/workflows/android-release.yml` 的 `Generate update manifests` 步骤用 release tag 作为 `name`，而 tag 由 meta 步骤生成，格式为 `v<versionName>-yyyyMMddHHmm`（自带时间戳）——走这条路发布天然合规。

## 手动发布（历史踩坑点，必须校验）

此前用 `publish.sh` 手动发布时，`manifests/*.json` 的 `name` 是手工填写的，曾误写为 `v5.6.1-qingying` 导致误报。手动发布必须：

1. 从 APK 反查 `BUILD_TIME`：
   ```bash
   python3 -c "import zipfile,re;z=zipfile.ZipFile('leanback-armeabi_v7a.apk');print(next(re.search(rb'5\\.6\\.1-(\\d{12})',n).group(1).decode() for n in z.namelist() if n.endswith('.dex') and re.search(rb'5\\.6\\.1-(\\d{12})',z.read(n))))"
   ```
2. 把 3 份清单 `name` 写成 `v5.6.1-<上一步的时间戳>`。
3. 同步更新到三处：通道 release `qingying-update-channel`、版本 release `v5.6.1-qingying`、`main/apk/` raw 兜底。
4. 用校验脚本检查：`bash scripts/validate-update-manifests.sh manifests/`

## 校验脚本

`scripts/validate-update-manifests.sh` 检查：`name` 是否带合法时间戳、`code` 是否与 `app/build.gradle` 一致、`versionName` 是否一致、`sha256` 字段格式是否正确。CI 与手动发布前都应运行。

## 升级通道

客户端读取顺序（`Updater.getUpdate()`）：

1. `https://github.com/yizhidahaozi/webhtv/releases/download/qingying-update-channel/<manifest>`（主通道）
2. `https://raw.githubusercontent.com/yizhidahaozi/webhtv/main/apk/<manifest>`（raw 兜底）
3. `/releases/latest/download/<manifest>`（latest 兜底）
4. GitHub Releases API 扫描

官方 `update-channel` tag 服务于原生包名 `com.fongmi.android.tv`，**不要覆盖**。
