# yt-saver 要件定義

## 目的

自分のスマホ（Pixel Fold / Android 17）で、YouTube の動画や音声を**個人用に**保存する Android アプリ。

> **注意:** YouTube の利用規約では、公式機能（YouTube Premium のオフライン再生など）以外でのダウンロードが禁止されています。
> このアプリは個人利用に限り、**自分の動画や、ダウンロードが許可された動画**（クリエイティブ・コモンズなど）だけに使ってください。

## 仕組み

- ライブラリ [youtubedl-android](https://github.com/yausername/youtubedl-android)（Maven: `io.github.junkfood02.youtubedl-android`）を使う。
  - `library`: yt-dlp と Python を端末内で動かす。
  - `ffmpeg`: 映像と音声をくっつける（マージ）・音声の変換に使う。
- 処理はすべて端末の中で行い、外部のサーバー（変換サイトなど）は通さない。
  - 通信するのは YouTube 本体と、yt-dlp の更新時の GitHub だけ。

## 技術構成

| 項目 | 内容 |
| --- | --- |
| 言語・UI | Kotlin + Jetpack Compose（Material 3） |
| ビルド | AGP 9.5.3 / Gradle 9.6.0 / Kotlin 2.4.21 / Compose BOM 2026.11.01 / JDK 17 |
| minSdk / targetSdk | 29（Android 10）/ 37 |
| ABI | arm64-v8a のみ |
| ライセンス | GPL-3.0（youtubedl-android に合わせる） |
| 配布 | GitHub Releases の署名済み APK（`yt-saver-vX.Y.Z.apk`）のみ。Google Play には出さない |
| テスト端末 | Pixel Fold（Android 17） |

## v0.1 でやること

### 1. URL を入れる
- 画面の入力欄に貼り付ける（クリップボードから貼り付けボタンも置く）。
- YouTube アプリなどの「共有」からこのアプリを選ぶ（`ACTION_SEND` / `text/plain`）。共有テキストの中から YouTube の URL を取り出し、自動で情報を取りに行く。
- 対応する URL: `youtube.com/watch?v=`、`youtu.be/`、`youtube.com/shorts/`、`m.youtube.com`、`music.youtube.com`、`youtube.com/live/`、`youtube.com/embed/`。
  - プレイリストの URL でも、動画 ID があればその 1 本だけを扱う（`--no-playlist`）。

### 2. 情報を見る
- タイトル、投稿者、サムネイル、長さ、選べる画質（取れる最大の高さ）を表示する。

### 3. 形式を選ぶ
- 動画（MP4）: **最高** / **1080p** / **720p**。
  - その画質がない動画は、それ以下で一番良いものになる。
- 音声のみ（M4A）。

### 4. 保存
- 保存先は端末の「ダウンロード/YTDL」フォルダ。
- yt-dlp はアプリ専用の一時フォルダに書き出し、終わったら MediaStore（Downloads）にコピーしてから一時ファイルを消す。
- ファイル名は「タイトル [画質].拡張子」。ファイル名に使えない文字は置き換え、長すぎる名前は切り詰める。

### 5. 進み具合とキャンセル
- 進み具合を ％・速度・残り時間で表示する。
- 途中でキャンセルできる（画面と通知の両方から）。

### 6. 裏で続ける
- フォアグラウンドサービス（種類は `dataSync`）でダウンロードする。画面を消してもアプリを閉じても続く。
- 通知に進み具合を出す。完了・失敗も通知する。
- 複数頼んだときは順番に 1 本ずつ処理する。

### 7. 履歴
- 保存したものの一覧（新しい順）。
- それぞれ **開く**（他のアプリで再生）・**共有**・**削除**（ファイルごと消す。確認あり）ができる。
- ファイルが消えていたら、そのことを表示し、履歴からだけ消せるようにする。

### 8. 設定
- yt-dlp の今のバージョンを表示し、**更新ボタン**で最新（安定版）にできる。
  - YouTube 側の仕様が変わると古い yt-dlp では取れなくなるため、これが大事。
- アプリのバージョン、利用上の注意を表示する。

### 9. 画面
- UI はすべて日本語。
- 下のボタン（ダウンロード / 履歴 / 設定）で画面を切り替える。下のボタンが内容に重ならないようにする。

## 後回しにするもの

- プレイリストのまとめて保存
- 字幕
- MP3 への変換
- YouTube 以外のサイト

## GitHub 連携

- 公開リポジトリ `mashishiii/yt-saver`。README は日本語で、利用上の注意を書く。
- `ci.yml`: push と PR でユニットテストとデバッグ APK のビルド。
- `release.yml`: `v*` タグで署名済みの `yt-saver-vX.Y.Z.apk` を作り、GitHub Releases に上げる。
- 署名はこのアプリ専用の新しい鍵。鍵とパスワードはリポジトリに入れず、GitHub Secrets（`KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`）に置く。

## テスト

- ユニットテスト: URL の解析（youtu.be、shorts、共有テキストからの抽出など）、形式から yt-dlp オプションへの変換、ファイル名のサニタイズ、進捗・時間の表示。
- Robolectric で主要画面（サンプルデータ）の表示を確認する。
- 実際の YouTube からのダウンロードは自動テストしない（端末で確認する）。

## 気をつけること

- ffmpeg と Python を中に入れるので APK が大きい。全 ABI だと 200MB 近くになるため、64bit ARM（arm64-v8a）だけに絞る。
- ネイティブライブラリを展開して使う仕組みなので、`extractNativeLibs`（レガシーパッケージング）を有効にする。

## 決めたこと（実装時）

- **minSdk 29（Android 10）**: ライブラリ自体は 24 から動くが、保存先を MediaStore の Downloads（Android 10 から）に一本化するため。Android 9 以下用の保存処理（ストレージ権限・別の保存経路）を持たずに済む。
- **arm64-v8a のみ**: youtubedl-android 0.18.1 は arm64-v8a / armeabi-v7a / x86 / x86_64 に対応するが、Python と ffmpeg で 1 ABI あたり約 50MB あるため。
- **ライセンス GPL-3.0**: youtubedl-android が GPL-3.0 のため。
- **画質の選び方**: 動画は `-f bv*+ba/b` と `-S res[:高さ],ext:mp4:m4a`（解像度優先・同じなら mp4/m4a）、`--merge-output-format mp4` と `--remux-video mp4` で必ず MP4 にする。音声は `-f ba[ext=m4a]/ba/b -x --audio-format m4a`。
- **画質の候補**: 動画の最大の高さより上の固定画質（例: 720p までの動画の 1080p）は出さない。
- **YouTube の JavaScript 対策**: ライブラリが同梱の QuickJS を `--js-runtimes` で yt-dlp に渡す。
