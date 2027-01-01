# data-analitics-clj

Clojureでデータ分析を学習するためのリポジトリです。

## 必要なツール

ローカル品質チェックでは、GitHub Actionsと同じツールを使用します。

| ツール | CIのバージョン | 用途 |
| --- | --- | --- |
| Java | 25 | Clojureの実行 |
| Clojure CLI | 1.12.3.1577 | 依存関係の解決、テスト、namespaceの読み込み |
| clj-kondo | 2026.07.24 | Clojureコードと`deps.edn`のlint |
| cljfmt | 0.16.4 | Clojureコードのformat検査 |
| actionlint | 1.7.12 | GitHub Actions Workflowのlint |
| zizmor | 1.28.0 | GitHub Actions Workflowのセキュリティ検査 |
| Make | OS付属バージョン | 品質チェックの一括実行 |
| file | OS付属バージョン | 生成した画像のPNG形式を確認 |

ツールは各配布元の手順でインストールし、CIのバージョンに合わせてください。Makefileからパッケージマネージャーやインストーラーは実行しません。

インストール後、必要なコマンドが利用できることを確認します。

```bash
make doctor
```

利用中のバージョンを確認する場合は、次のコマンドを実行します。

```bash
make versions
```

## 品質チェック

ワークフローの検査、Clojureの品質チェック、練習用PNGの生成確認をまとめて実行します。

```bash
make check
```

用途別に実行する場合は、次のターゲットを使用します。

| コマンド | 実行内容 |
| --- | --- |
| `make check-workflows` | `actionlint`と`zizmor`を実行 |
| `make check-clojure` | 依存関係、lint、format、テスト、namespace読み込み、練習用PNGの生成を確認 |
| `make lint` | `practice/` を含むClojureコードを `clj-kondo` で検査 |
| `make format-check` | `practice/` を含むClojureコードの整形を `cljfmt` で検査 |
| `make test` | 単体テストを実行 |
| `make smoke` | アプリケーションのnamespaceを読み込み |
| `make check-practice-plot` | `make -C practice plot` を実行し、`practice/target/monthly-boxplot.png` がPNG形式であることを確認 |
| `make check-practice-web` | `make -C practice web` を起動し、Chromiumで箱ひげ図の初期表示とHTMXによる再読み込みを確認 |

Web画面のチェックをローカルで実行するには、Node.js 22を用意し、リポジトリのルートで次を実行します。

```sh
npm --prefix practice/browser-test ci --ignore-scripts
npm --prefix practice/browser-test exec -- playwright install --only-shell chromium
make check-practice-web
```

ブラウザテストは `127.0.0.1:18080` でサーバーを起動し、終了時に停止します。別のポートを使う場合は `PRACTICE_WEB_PORT=18081 make check-practice-web` のように指定します。

formatを修正する場合は、次のコマンドを実行します。このコマンドは対象ファイルを変更します。

```bash
make format
```

## アプリケーションの実行

メインのnamespaceを実行します。

```bash
clojure -M -m core
```

統計学習用のnamespaceを実行します。

```bash
clojure -M -m statistics.core
```

## グラフの表示

ClayとVega-Liteでトップページと各グラフページを生成します。

```bash
make run
```

生成後、`target/visualization-site/index.html`をブラウザで開くと、グラフ一覧から各ページへ移動できます。各グラフページの「グラフ一覧へ戻る」リンクでトップページへ戻れます。

`target/visualization-site/`は自動生成されるビルド成果物です。

## データ分析の知識体系をブラウザで読む

[知識体系の Markdown](data_science_bok/README.md) から、目次と各章の HTML を生成します。この生成には [Pandoc](https://pandoc.org/installing.html) 3.11 以降が必要です。Pandoc 3.14 で動作を確認しています。

```bash
make bok
```

生成後、`target/bok-site/index.html` をブラウザで直接開いてください。章間リンクと数式はオフラインでも利用できます。Markdown の変更を反映するには、`make bok` を再実行してページを再読み込みします。

目次の「全体の階層図」から知識体系マップを開けます。図のノードを選ぶと関連する項目が強調され、「章を読む」から本文に移動できます。図の説明や関係を編集する場合は [`overview-map.json`](data_science_bok/overview-map.json) を更新して再生成します。

Pandoc が PATH にない場合は `make bok PANDOC=/path/to/pandoc` で実行ファイルを指定できます。生成結果は `target/bok-site/` に配置されます。
