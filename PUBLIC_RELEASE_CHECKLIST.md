# GitHub一般公開前チェックリスト

このファイルは、LumaCodeを公開リポジトリとして安全に管理するための基準です。

## GitHubへ登録するファイル

- `src/` — Javaソースコード
- `native/` — Windowsネイティブファイル選択ダイアログのソースコード
- `test/` — スモークテスト
- `assets/` — 公開・再配布の権利を確認したロゴ画像
- `build.ps1` — ビルドスクリプト
- `README.md`、`.gitignore`、このチェックリスト
- ライセンスを決定した後の `LICENSE`

## GitHubへ登録してはいけないファイル

以下は `.gitignore` でも除外しています。`git add -f` で強制追加しないでください。

- `build/`、`dist/`、`release/` — コンパイル結果、同梱JRE、配布用生成物
- `.env`、`.env.*` — 環境変数やローカル設定（共有用の `.env.example` のみ例外）
- `*.pem`、`*.key`、`*.pfx`、`*.p12`、`*.jks`、`*.keystore` — 秘密鍵、証明書、署名鍵
- `credentials*.json`、`secrets*.json` — 認証情報
- `*.log`、`*.dmp`、`hs_err_pid*` — ログやクラッシュダンプ
- `.idea/`、`.vscode/`、`*.user`、`*.suo` — 個人用IDE設定
- `*.zip`、`*.7z`、`*.tar*` — ローカルで作成した配布物やバックアップ
- 個人名、メールアドレス、ユーザーフォルダーの絶対パスを含むサンプル、スクリーンショット、テストデータ
- 公開・再配布する権利を確認できない画像、フォント、ライブラリ、コード

`assets/lumacode-horizontal-ad.png` は画像内に「FRONTOLIAインターネット」という名義があるため、権利確認が終わるまで個別に除外しています。権利者本人または許諾済みであることを確認できた場合に限り、`.gitignore` の該当行を削除して追加してください。

秘密情報を一度でもcommitした場合、後からファイルを削除するだけではGit履歴に残ります。該当する鍵やトークンを直ちに無効化・再発行したうえで、履歴からの削除が必要です。

## 初回push前の確認

PowerShellで次を実行し、意図したファイルだけが表示されることを確認します。

```powershell
git status --short
git diff --cached --stat
git ls-files
git check-ignore -v build dist
```

最低限、次も目視確認します。

- APIキー、トークン、パスワード、接続文字列、個人情報がない
- `assets/` の画像を一般公開・再配布できる
- commit履歴に秘密情報や不要なバイナリがない
- 選択したライセンスの `LICENSE` がある
- GitHubのリポジトリ公開範囲が `Public` になっている

## ダウンロード配布

GitHubの `Code` → `Download ZIP` はソースコードのダウンロード用です。

Windows実行版は、ローカルで次のように生成します。

```powershell
.\build.ps1 -Package
Compress-Archive -Path .\LumaCode.exe, .\dist -DestinationPath .\LumaCode-Windows-x64.zip
```

生成した `LumaCode-Windows-x64.zip` はGitへcommitせず、GitHubの `Releases` からリリース添付ファイルとしてアップロードします。同梱JREを配布するときは、`dist\LumaCode\runtime\legal` 以下のライセンス文書を削除しないでください。

## ライセンス

公開リポジトリは、`LICENSE` がなくても閲覧やGitHubからのダウンロードはできますが、第三者に利用・改変・再配布の許諾を明確に与えるものではありません。オープンソースとして利用を許可する場合は、権利者がライセンスを選択してから `LICENSE` を追加します。
