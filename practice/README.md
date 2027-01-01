# 家計調査の月別箱ひげ図

e-Statの家計調査から、全国の二人以上の世帯における「356 アイスクリーム・シャーベット」の1世帯当たりの月間支出額を読み込みます。同じ暦月の値を年をまたいでまとめ、1〜12月の箱ひげ図を1枚に描きます。

## PNGファイルを生成する

JavaとClojure CLIが入った環境で、リポジトリのルートから次を実行します。

```sh
make -C practice plot
```

生成した `practice/target/monthly-boxplot.png`（1920 × 1200ピクセル）を画像ビューアで開きます。入力と出力のパスを指定する場合は、`practice/` で `clojure -M:plot 入力.csv 出力.png` を実行します。入力は同じ系列のe-Stat統計表CSV（UTF-8）です。日本語の描画には、実行環境にインストールされたフォントを使います。

macOSでHomebrewのOpenJDKが入っていても `Unable to locate a Java Runtime` と表示される場合は、`JAVA_HOME` を指定します。

```sh
JAVA_HOME="$(brew --prefix openjdk)/libexec/openjdk.jdk/Contents/Home" make -C practice plot
```

## ブラウザで表示する

リポジトリのルートから次を実行します。ブラウザの上部でグラフを切り替えられます。コマンドを実行したターミナルで `Ctrl+C` を押すと終了します。[箱ひげ図](http://127.0.0.1:8080/) · [二重軸グラフ](http://127.0.0.1:8080/dual-axis) · [ヒートマップ](http://127.0.0.1:8080/heatmap) · [散布図](http://127.0.0.1:8080/scatter) · [ヒストグラム](http://127.0.0.1:8080/histogram) · [平行座標](http://127.0.0.1:8080/parallel-coordinates) · [テーブルレンズ](http://127.0.0.1:8080/table-lens) · [散布図行列](http://127.0.0.1:8080/scatter-matrix)

```sh
make -C practice web
```

画面の「CSVを再読み込み」または「Excelを再読み込み」を押すと、HTMXがグラフや表を更新します。ブラウザ表示とPNG出力は同じデータを読み込みます。Javaの設定が必要な場合は、上の `JAVA_HOME` の例で `plot` を `web` に置き換えます。

起動時にデータファイルやポートを変える場合は、`practice/` で箱ひげ図のCSV、ポート、二重軸グラフのExcel、ヒートマップのCSV、散布図のCSV、ヒストグラムのCSV、平行座標のCSV、テーブルレンズのCSV、散布図行列のCSV、下記6図で共用する果物のCSVの順に指定します。省略した引数には既定値が使われます。

```sh
clojure -M:web data/FEH_00200561_261216120653.csv 8081 data/lt01-a10.xlsx \
  data/FEH_00200561_261226125125.csv data/FEH_00200561_261226131904.csv \
  data/FEH_00200561_261230161118.csv data/FEH_00200561_261230164642.csv \
  data/FEH_00200561_261230175244.csv data/FEH_00200561_261230182524.csv \
  data/FEH_00200561_261230183311.csv
```

HTMX 2.0.11は同梱のスクリプトを使用します。[配布元](https://htmx.org/docs/#installing) · [HTMXのライセンス](resources/vendor/htmx-LICENSE.txt)

## 図の読み方

- 箱の両端は第1・第3四分位数で、箱の中の線は中央値です。四分位数は、値を昇順に並べて線形補間で求めます。
- ひげは、箱から四分位範囲の1.5倍以内にある最も端の観測値まで伸びます。範囲外の値は白丸で描きます。
- `n` は各月の有効な観測数です。付属CSVの期間は2015年1月〜2026年10月で、1〜10月が各12件、11〜12月が各11件です。

## 労働力調査の二重軸グラフを生成する

リポジトリのルートから次を実行すると、`practice/target/employment-dual-axis.png`（1920 × 1024ピクセル）が生成されます。

```sh
make -C practice dual-axis
```

付属の [Excel原表](data/lt01-a10.xlsx) の「季節調整値」シートを直接読みます。2018年1月〜2023年9月の全国・男女計を対象に、就業者数（H列）を左軸の実線で、完全失業率（T列）を右軸の破線で描きます。左軸は6,550〜6,850万人、右軸は2.0〜3.2%です。[e-Stat「労働力調査」長期時系列表1 a-1](https://www.e-stat.go.jp/stat-search/files?layout=dataset&stat_infid=000040115411)

同じ形式のExcelや別の出力先を指定するには、`practice/` で次のように実行します。抽出する期間は上記と同じです。

```sh
clojure -M:dual-axis data/lt01-a10.xlsx target/employment-dual-axis.png
```

## 家計調査のヒートマップを生成する

リポジトリのルートから次を実行すると、`practice/target/monthly-heatmap.png` が生成されます。

```sh
make -C practice heatmap
```

[ダウンロードしたCSV](data/FEH_00200561_261226125125.csv)から、全国の二人以上の世帯におけるアイスクリーム・シャーベットの月間支出額を読みます。箱ひげ図と期間をそろえ、2015年1月〜2026年10月の142か月を描きます。各行が年、各列が月を表し、金額が大きいほどマスの青が濃くなります。データのない月は灰色の「—」で表示します。[e-Stat「家計調査」表010](https://www.e-stat.go.jp/dbview?sid=0004023601)

同じ形式のCSVや別の出力先を指定するには、`practice/` で次のように実行します。表示対象は、入力CSVに含まれる2015年以降のデータです。

```sh
clojure -M:heatmap data/FEH_00200561_261226125125.csv target/monthly-heatmap.png
```

## 家計調査の散布図を生成する

リポジトリのルートから次を実行すると、`practice/target/monthly-scatter.png`（1920 × 1110ピクセル）が生成されます。

```sh
make -C practice scatter
```

[ダウンロードしたCSV](data/FEH_00200561_261226131904.csv)から、全国の二人以上の世帯の1世帯当たり月間支出額を読みます。1点は同じ月の2品目の組で、横軸がアイスクリーム・シャーベット、縦軸がチョコレートです。点の色と形は季節を表します。付属CSVでは2015年1月〜2026年10月の142か月を描きます。[e-Stat「家計調査」表010](https://www.e-stat.go.jp/dbview?sid=0004023601)

同じ形式のCSVや別の出力先を指定するには、`practice/` で次のように実行します。2015年以降で両品目の支出額がそろう月が対象です。

```sh
clojure -M:scatter data/FEH_00200561_261226131904.csv target/monthly-scatter.png
```

## 家計調査のヒストグラムを生成する

リポジトリのルートから次を実行すると、`practice/target/monthly-histogram.png` が生成されます。

```sh
make -C practice histogram
```

[ダウンロードしたCSV](data/FEH_00200561_261230161118.csv)から、全国の二人以上の世帯の1世帯当たりチョコレートの月間支出を読みます。付属CSVでは2015年1月〜2026年10月の142か月を200円幅の金額帯に分けます。各棒の高さは、その金額帯に入る月の数です。たとえば200円から400円までの棒は200円以上400円未満の月を数えます。[e-Stat「家計調査」表010](https://www.e-stat.go.jp/dbview?sid=0004023601)

同じ形式のCSVや別の出力先を指定するには、`practice/` で次のように実行します。2015年以降の有効な値を描き、金額の幅が広い場合は区間幅を200円の倍数に広げます。

```sh
clojure -M:histogram data/FEH_00200561_261230161118.csv target/monthly-histogram.png
```

## 家計調査の平行座標を生成する

リポジトリのルートから次を実行すると、`practice/target/monthly-parallel-coordinates.png` が生成されます。

```sh
make -C practice parallel-coordinates
```

[ダウンロードしたCSV](data/FEH_00200561_261230164642.csv)から、全国の二人以上の世帯の1世帯当たり月間支出額を読みます。みかん、いちご、チョコレート、アイスクリーム・シャーベット、すいかの5品目にそれぞれ縦軸を置き、同じ月の支出額を線で結びます。軸ごとの目盛りは実際の支出額（円）です。凡例の色と線種で月を識別できます。[e-Stat「家計調査」表010](https://www.e-stat.go.jp/dbview?sid=0004023601)

5品目の値が1〜12月すべてそろう最新年を描きます。付属CSVでは2025年の12か月です。同じ形式のCSVや別の出力先を指定するには、`practice/` で次を実行します。

```sh
clojure -M:parallel-coordinates data/FEH_00200561_261230164642.csv target/monthly-parallel-coordinates.png
```

## 家計調査のテーブルレンズを生成する

リポジトリのルートから次を実行すると、`practice/target/monthly-table-lens.png` が生成されます。

```sh
make -C practice table-lens
```

全国の二人以上の世帯について、みかん、チョコレート、アイスクリーム・シャーベット、すいかの1世帯当たり月間支出を表示します。4品目の金額がそろう直近36件を年月順に並べ、棒の長さを各列の最大額に対する割合で表します。PNGではアイスクリーム・シャーベットの支出が最大の月の行を広げ、金額を表示します。[ダウンロードしたCSV](data/FEH_00200561_261230175244.csv) · [e-Stat「家計調査」表010](https://www.e-stat.go.jp/dbview?sid=0004023601)

ブラウザでは左端の年月を選ぶと、HTMXが表を更新し、その月の金額を表示します。[テーブルレンズを開く](http://127.0.0.1:8080/table-lens)

同じ形式のCSVや別の出力先を指定するには、`practice/` で次を実行します。

```sh
clojure -M:table-lens data/FEH_00200561_261230175244.csv target/monthly-table-lens.png
```

## 家計調査の散布図行列を生成する

リポジトリのルートから次を実行すると、`practice/target/monthly-scatter-matrix.png` が生成されます。

```sh
make -C practice scatter-matrix
```

全国の二人以上の世帯の1世帯当たり月間支出について、アイスクリーム・シャーベット、すいか、チョコレート、いちごを行と列に並べます。列が横軸、行が縦軸です。対角以外のマスは2品目の散布図で、1点が同じ月の金額の組です。対角のマスは各品目のヒストグラムで、棒の高さは金額帯に入る月の数です。[ダウンロードしたCSV](data/FEH_00200561_261230182524.csv) · [e-Stat「家計調査」表010](https://www.e-stat.go.jp/dbview?sid=0004023601)

2015年以降に4品目の値がそろう月を使います。付属CSVでは2015年1月〜2026年10月の142か月です。同じ形式のCSVや別の出力先を指定するには、`practice/` で次を実行します。

```sh
clojure -M:scatter-matrix data/FEH_00200561_261230182524.csv target/monthly-scatter-matrix.png
```

## 生鮮果物の支出を6種類の図で見る

リポジトリのルートで `make -C practice fruit-charts` を実行すると、6枚のPNGを `practice/target/` に生成します。1枚だけ生成する場合は、`make -C practice` の後に該当するターゲットを指定します。

| 図 | Makeターゲット | 読み方 |
| --- | --- | --- |
| [棒グラフ](http://127.0.0.1:8080/bar) | `bar` | 棒の高さで5品目の年間支出額を比較します。 |
| [折れ線グラフ](http://127.0.0.1:8080/line) | `line` | 月順に点を結び、いちごとすいかの支出の変化を追います。 |
| [箱ひげ図](http://127.0.0.1:8080/fruit-boxplot) | `fruit-boxplot` | 箱の中央線は中央値、箱の上下端は第1・第3四分位数です。ひげは箱の上下から四分位範囲の1.5倍以内にある端の値まで伸び、範囲外の値は白丸です。 |
| [円グラフ](http://127.0.0.1:8080/pie) | `pie` | 円全体が年間支出の合計で、扇形の大きさが各品目の割合です。 |
| [積み上げ縦棒グラフ](http://127.0.0.1:8080/stacked-bar) | `stacked-bar` | 棒全体の高さで月の合計を、各色の部分の高さで品目の金額を読みます。 |
| [バブルチャート](http://127.0.0.1:8080/bubble) | `bubble` | 1つの円が1か月を表します。横がすいか、縦がいちご、円の面積がみかんの支出額です。 |

対象は全国の二人以上の世帯の1世帯当たり支出額です。箱ひげ図は2015年以降の月を使い、ほかの5図はすべての金額がそろう最新の通年データを使います。付属CSVではそれぞれ2015年1月〜2026年10月の142か月と2025年の12か月です。円グラフと積み上げ縦棒グラフの「その他の生鮮果物」は、生鮮果物の合計から5品目を引いた額です。[取得したCSV](data/FEH_00200561_261230183311.csv) · [e-Stat「家計調査」表010](https://www.e-stat.go.jp/dbview?sid=0004023601)

同じ形式のCSVや別のPNG出力先を指定するには、`practice/` で次のように実行します。

```sh
clojure -M:fruit-charts bar data/FEH_00200561_261230183311.csv target/monthly-bar.png
```
