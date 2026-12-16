# LumaCode

AIが生成したコードを素早く確認・修正することに特化した、外部依存ゼロの軽量Windowsコードエディタです。Java Swingのみで動作し、ElectronやWebViewを使用しません。

**超絶軽量・爆速起動**

> **起動までにかかる時間は約0.57秒！**

## 操作画面

- 上部の操作バーはファイル操作と検索・置換に分かれています。新規（`Ctrl+N`）は空のタブを即座に開き、保存したときにファイル名を選びます。
- 下部に文字コード・言語・カーソル位置・表示倍率が並びます。倍率をクリックすると100%に戻ります。
- [Liquid Glass Design](https://github.com/Ghoscro/liquid-glass-design-skill)、[Astryxのデザイン原則](https://github.com/meta/astryx/wiki/Design-Conventions)、[Hallmark](https://github.com/oxfordpierpont/Anti-slop-ui-skill)を参考に、操作部分だけをSwingで描画しています。エディターにはぼかし・アニメーションを使わず、外部UIライブラリも不要です。

## 主な機能

- 複数ファイルのタブ編集、行番号、現在行表示
- Java / Kotlin / JavaScript / TypeScript / Python / HTML / XML / CSS / JSON / SQL / Markdown / YAML / C / C++ / C# / Rust / Go / Shell の構文色分け
- フォルダーツリー、ファイルのドラッグ＆ドロップ
- Windows標準のエクスプローラー形式によるファイル／保存先／フォルダー選択
- 初回起動時にWindowsの「プログラムから開く」候補へLumaCode名・アイコン・対応形式をユーザー単位で自動登録
- 検索、正規表現検索、大文字小文字の区別、置換、一括置換
- `Ctrl+Z` / `Ctrl+Y`によるUndo／Redo（構文色分けは履歴から自動除外）
- UTF-8 / Shift_JIS / EUC-JP / ISO-2022-JP / UTF-16の自動判定と元の文字コードを維持した保存
- コメント切り替え、行移動、主要キーボードショートカット
- 大きなファイルでは編集箇所周辺だけを再解析し、入力応答を維持

## 起動

配布版は、ダウンロードしたフォルダー直下の `LumaCode.exe` から起動できます。実体は `dist\LumaCode\LumaCode.exe` にあり、Javaの事前インストールは不要です。`LumaCode.exe` と `dist` フォルダーは同じ場所に置いてください。

※スマートアプリコントロールが安全でない可能性のあるアプリをブロックしました。と表示された場合は、Microsoft公式アプリではありませんが、安全のためこの設定をオフにして再度起動してください。

※「WindowsによりPCが保護されました。」と表示された場合も、本アプリは安全に実行できます。「詳細情報」から「実行」を選択して起動していただいて問題ありません。この警告は初回起動時のみに表示されます。

## ダウンロード

- ソースコード: GitHubの `Code` → `Download ZIP`
- Windows実行版: GitHubの `Releases` にある `LumaCode-Windows-x64.zip`

実行版の生成物はリポジトリへ直接commitせず、GitHub Releaseの添付ファイルとして配布します。

## ビルド

JDK 21以上をインストールし、PowerShellで次を実行します。

```powershell
.\build.ps1 -Package
```

Smart App Control対応の配布版を生成する場合は、Microsoft Trusted Root Program参加CAが発行したRSAコード署名証明書をWindowsの「個人」証明書ストアへ登録し、その拇印を指定します。本体とネイティブファイル選択ヘルパーの両方がSHA-256で署名・タイムスタンプ・検証されます。

```powershell
.\build.ps1 -Package -SigningCertificateThumbprint "証明書の拇印"
```

自己署名証明書ではSmart App Controlの配布要件を満たせません。証明書の秘密鍵やパスワードをプロジェクト内へ保存しないでください。

コンパイルだけを行う場合は `.\build.ps1` を実行してください。

## GitHubでの一般公開

公開するファイル、公開してはいけないファイル、初回push前の確認方法は [PUBLIC_RELEASE_CHECKLIST.md](PUBLIC_RELEASE_CHECKLIST.md) を参照してください。`build/`、`dist/`、環境変数ファイル、秘密鍵、認証情報、個人用IDE設定などは `.gitignore` で除外しています。

現在はプロジェクトのライセンスを指定していません。第三者による利用・改変・再配布を許可する場合は、公開前に方針に合う `LICENSE` を追加してください。

## お問い合わせ

要望や、バグ報告はこちらの[お問い合わせ](https://www.frontolia.com/#contact)から、件名を「LumaCodeに関する〇〇」(〇〇には要望、バグ、エラーなどを入れてください。)にして内容を記載し、送信してください。

## ショートカット

| 操作 | キー |
|---|---|
| 新規 | `Ctrl+N` |
| ファイルを開く | `Ctrl+O` |
| フォルダーを開く | `Ctrl+Shift+O` |
| 保存 / 名前を付けて保存 | `Ctrl+S` / `Ctrl+Shift+S` |
| 検索 / 置換 | `Ctrl+F` / `Ctrl+H` |
| 指定行へ移動 | `Ctrl+G` |
| 拡大 / 縮小 / 100%へ戻す | `Ctrl++` / `Ctrl+-` / `Ctrl+0` |
| 行コメント切り替え | `Ctrl+/` |
| タブを閉じる | `Ctrl+W` |
