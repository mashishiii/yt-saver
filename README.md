# yt-saver（YT保存）

YouTube の動画や音声を、自分の Android 端末に**個人用に**保存するアプリです。
[yt-dlp](https://github.com/yt-dlp/yt-dlp) と ffmpeg を端末の中で動かすので、外部の変換サーバーは使いません。

> [!WARNING]
> **YouTube の利用規約では、公式機能（YouTube Premium のオフライン再生など）以外でのダウンロードは禁止されています。**
> このアプリは個人利用に限り、**自分の動画や、ダウンロードが許可された動画**（クリエイティブ・コモンズのライセンスのものなど）だけに使ってください。
> 保存したものを再配布しないでください。使い方の責任は利用者にあります。

## できること（v0.1）

- URL を貼り付けるか、YouTube アプリの「共有」から「YT保存」を選ぶ
  - `youtube.com/watch`・`youtu.be`・`shorts`・`live`・`music.youtube.com` に対応。共有テキストの中から URL を取り出します
- タイトル・投稿者・サムネイル・長さ・最大画質を表示
- 形式を選ぶ: 動画 MP4（**最高 / 1080p / 720p**）、**音声のみ M4A**
  - その動画にない画質は出しません
- 端末の **「ダウンロード/YTDL」** フォルダに保存（ファイル名は「タイトル [画質].mp4」）
- 進み具合を ％・速度・残り時間で表示。画面からも通知からもキャンセルできる
- 画面を消してもダウンロードを続ける（フォアグラウンドサービス）。通知に進み具合を出す
- 履歴から **開く・共有・削除**
- 設定から **yt-dlp を最新にする**（YouTube 側の変更で保存できなくなったときに使う）

後回し: プレイリストのまとめて保存、字幕、MP3、YouTube 以外のサイト。

## インストール

1. [Releases](https://github.com/mashishiii/yt-saver/releases) から最新の `yt-saver-vX.Y.Z.apk` を端末でダウンロードする
2. 開いてインストールする（初回は「この提供元のアプリを許可」をオンにする）
3. 初めてダウンロードするときに通知の許可を聞かれるので、許可すると進み具合が通知に出ます

### 対応端末

- **Android 10 以降**（minSdk 29）
- **64bit ARM（arm64-v8a）の端末だけ**。Python と ffmpeg を丸ごと含むため、全 ABI 入りだと APK が 200MB 近くになるので絞っています。最近のスマホ（Pixel など）はほぼすべて arm64-v8a です
- APK は約 80MB。初回の起動・情報取得では中身の展開に数秒かかります

## 使い方

1. YouTube アプリで動画を開き、「共有」→「YT保存」を選ぶ（または URL をコピーして「貼り付け」）
2. 情報が出たら形式を選び、「ダウンロード/YTDL に保存」を押す
3. 終わったら「履歴」から開く・共有する

保存できなくなったら「設定」→「yt-dlp を最新にする」を押してください。

## 仕組み

| 部分 | 使っているもの |
| --- | --- |
| UI | Kotlin + Jetpack Compose（Material 3） |
| ダウンロード | [youtubedl-android](https://github.com/yausername/youtubedl-android) 0.18.1（yt-dlp + Python + QuickJS）、ffmpeg（映像と音声のマージ・M4A 化） |
| 裏で続ける | フォアグラウンドサービス（種類 `dataSync`） |
| 保存 | アプリの一時フォルダに書き出し → MediaStore で「ダウンロード/YTDL」にコピー |
| 履歴 | アプリ専用領域の JSON |

通信するのは YouTube と、yt-dlp の更新時の GitHub だけです。

## 開発

- AGP 9.5.3 / Gradle 9.6.0 / Kotlin 2.4.21 / Compose BOM 2026.11.01 / JDK 17
- compileSdk 37.1 / targetSdk 37 / minSdk 29

```sh
./gradlew testDebugUnitTest assembleDebug
# 主要画面のスクショ（サンプルデータ）を書き出す
./gradlew testDebugUnitTest -PshotsDir=/tmp/shots --tests '*ScreenshotTest*'
```

### リリース

`v*` のタグを push すると GitHub Actions が署名済みの `yt-saver-vX.Y.Z.apk` を作って Releases に上げます。
署名の鍵はリポジトリに入れず、GitHub Secrets（`KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`）に置いています。

要件は [docs/requirements.md](docs/requirements.md) にあります。

## ライセンス

GPL-3.0（youtubedl-android が GPL-3.0 のため、それに合わせています）。
