(ns practice.monthly-table-lens
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [practice.chart :refer [draw-line draw-text save-png!]]
            [practice.household-spending :as spending])
  (:import [java.awt Color Font Graphics2D RenderingHints]
           [java.awt.image BufferedImage]
           [java.text NumberFormat]
           [java.time YearMonth]
           [java.time.format DateTimeFormatter]
           [java.util Locale]))

(def ^:private default-input "data/FEH_00200561_261230175244.csv")
(def ^:private default-output "target/monthly-table-lens.png")
(def ^:private items
  [{:key :mandarin :label "みかん" :column "301 みかん【円】"}
   {:key :chocolate :label "チョコレート" :column spending/chocolate-column}
   {:key :ice-cream :label "アイスクリーム・シャーベット" :column spending/ice-cream-column}
   {:key :watermelon :label "すいか" :column "309 すいか【円】"}])

(def ^:private month-label (DateTimeFormatter/ofPattern "uuuu/MM" Locale/JAPAN))
(def ^:private subtle-ink (Color/decode "#455e70"))
(def ^:private focus-fill (Color/decode "#e3f3f2"))
(def ^:private context-bar (Color/decode "#83b3bf"))
(def ^:private focus-bar (Color/decode "#126a74"))
(def ^:private track-fill (Color/decode "#e8f0f2"))
(def ^:private grid-color (Color/decode "#c7dadf"))

(defn- format-month [^YearMonth month]
  (.format month month-label))

(defn- lens-data [input requested-month]
  (let [path (or input default-input)
        amount-columns (into {} (map (juxt :key :column)) items)
        rows (vec (take-last 36 (spending/read-observations path amount-columns)))
        columns (mapv (fn [{:keys [key] :as item}]
                        (let [amounts (map key rows)]
                          (when (some neg? amounts)
                            (throw (ex-info "支出額に負の値が含まれています。" {:path path :item key})))
                          (assoc item :maximum (apply max amounts))))
                      items)
        selected (some #(when (= requested-month (str (:date %))) %) rows)
        focus (:date (or selected (apply max-key :ice-cream rows)))]
    {:rows rows :columns columns :focus focus}))

(defn- bar-ratio [amount maximum]
  (/ amount (double (max 1 maximum))))

(defn- draw-bar [^Graphics2D graphics x y width height ratio color]
  (.setColor graphics track-fill)
  (.fillRect graphics x y width height)
  (.setColor graphics color)
  (.fillRect graphics x y (int (Math/round (* width ratio))) height))

(defn- chart [{:keys [rows columns focus]}]
  (let [width 960
        left 36
        columns-left 137
        column-width 196
        bar-width 174
        top 143
        context-height 14
        focus-height 42
        bottom (+ top (* context-height (dec (count rows))) focus-height)
        height (+ bottom 45)
        number-format (NumberFormat/getIntegerInstance Locale/JAPAN)
        number-label #(.format number-format (long %))
        image (BufferedImage. (* 2 width) (* 2 height) BufferedImage/TYPE_INT_RGB)
        graphics (.createGraphics image)]
    (try
      (.scale graphics 2 2)
      (.setRenderingHint graphics RenderingHints/KEY_TEXT_ANTIALIASING RenderingHints/VALUE_TEXT_ANTIALIAS_ON)
      (.setColor graphics Color/WHITE)
      (.fillRect graphics 0 0 width height)
      (draw-text graphics "4品目の月間支出をテーブルレンズで見る" left 47 {:size 27 :style Font/BOLD})
      (draw-text graphics (str "全国・二人以上の世帯　｜　" (format-month (:date (first rows)))
                               "〜" (format-month (:date (peek rows))) "　｜　1世帯当たりの支出（円）")
                 left 75 {:size 15 :color subtle-ink})
      (draw-text graphics "年月" left 114 {:size 13 :style Font/BOLD})
      (doseq [[index {:keys [label maximum]}] (map-indexed vector columns)
              :let [x (+ columns-left (* index column-width))]]
        (draw-text graphics label x 114 {:size 13 :style Font/BOLD})
        (draw-text graphics (str "0〜" (number-label maximum) "円") x 132 {:size 11 :color subtle-ink}))
      (loop [[row & more] rows
             y top]
        (when row
          (let [focused? (= (:date row) focus)
                row-height (if focused? focus-height context-height)]
            (when focused?
              (.setColor graphics focus-fill)
              (.fillRect graphics (- left 8) y (- width left 25) row-height))
            (when (or (= 1 (:month row)) (= y top))
              (.setColor graphics grid-color)
              (draw-line graphics left y (- width 34) y))
            (draw-text graphics (format-month (:date row)) left (+ y (if focused? 18 11))
                       (if focused? {:size 15 :style Font/BOLD} {:size 10 :color subtle-ink}))
            (doseq [[index {:keys [key maximum]}] (map-indexed vector columns)
                    :let [x (+ columns-left (* index column-width))
                          amount (key row)]]
              (when focused?
                (draw-text graphics (str (number-label amount) "円") x (+ y 18)
                           {:size 15 :style Font/BOLD}))
              (draw-bar graphics x (+ y (if focused? 26 4)) bar-width (if focused? 9 6)
                        (bar-ratio amount maximum) (if focused? focus-bar context-bar)))
            (recur more (+ y row-height)))))
      (draw-text graphics "棒の長さは各列の最大額が基準　｜　出典　総務省統計局「家計調査」表010（e-Stat）"
                 left (+ bottom 29) {:size 12 :color subtle-ink})
      image
      (finally
        (.dispose graphics)))))

(defn render-plot [input]
  (let [data (lens-data input nil)]
    {:image (chart data) :count (count (:rows data))}))

(defn- month-link [date focused?]
  (let [query (str "?month=" date)]
    (str "<a id=\"lens-row-" date "\" href=\"/table-lens" query "\""
         " hx-get=\"/table-lens/chart" query "\" hx-target=\"#chart\" hx-sync=\"#chart:replace\""
         " hx-replace-url=\"/table-lens" query "\""
         (when focused? " aria-current=\"true\"")
         ">" (format-month date) "</a>")))

(defn- amount-cell [amount maximum focused? number-label]
  (let [percent (String/format Locale/ROOT "%.4f" (object-array [(* 100 (bar-ratio amount maximum))]))
        label (str (number-label amount) "円")]
    (str "<td><span class=\"lens-value" (when-not focused? " lens-visually-hidden") "\">" label "</span>"
         "<span class=\"lens-track\" aria-hidden=\"true\"><span style=\"width:" percent "%\"></span></span></td>")))

(defn render-html [input query]
  (let [query (or query "")
        requested (second (re-find #"(?:^|&)month=(\d{4}-\d{2})(?:&|$)" query))
        refreshed? (re-find #"(?:^|&)reload=1(?:&|$)" query)
        {:keys [rows columns focus]} (lens-data input requested)
        number-format (NumberFormat/getIntegerInstance Locale/JAPAN)
        number-label #(.format number-format (long %))]
    (str "<figcaption class=\"lens-caption\">"
         (format-month (:date (first rows))) "〜" (format-month (:date (peek rows)))
         "（" (count rows) "か月） · 全国の二人以上の世帯 · 1世帯当たりの月間支出"
         "<span>年月を選ぶと、その行の金額を表示します。棒の長さは各列の最大額が基準です。</span>"
         (when refreshed? "<span role=\"status\">CSVを再読み込みしました。</span>")
         "</figcaption><input type=\"hidden\" name=\"month\" value=\"" focus "\">"
         "<table class=\"table-lens\" aria-label=\"4品目の月間支出\"><thead><tr><th scope=\"col\">年月</th>"
         (apply str (for [{:keys [label maximum]} columns]
                      (str "<th scope=\"col\">" label "<small>0〜" (number-label maximum) "円</small></th>")))
         "</tr></thead><tbody>"
         (apply str (for [{:keys [date month] :as row} rows
                          :let [focused? (= date focus)]]
                      (str "<tr class=\"" (when focused? "lens-focused ") (when (= 1 month) "lens-year") "\">"
                           "<th scope=\"row\">" (month-link date focused?) "</th>"
                           (apply str (for [{:keys [key maximum]} columns]
                                        (amount-cell (key row) maximum focused? number-label)))
                           "</tr>")))
         "</tbody></table><p class=\"lens-source\">出典　<a href=\"https://www.e-stat.go.jp/dbview?sid=0004023601\">総務省統計局「家計調査」表010（e-Stat）</a></p>")))

(defn -main [& args]
  (when (> (count args) 2)
    (throw (ex-info "使用方法は clojure -M:table-lens [入力.csv [出力.png]] です。" {:args args})))
  (let [[input output] args
        result (io/file (or output default-output))]
    (when-not (str/ends-with? (str/lower-case (.getName result)) ".png")
      (throw (ex-info "出力ファイルの拡張子に .png を指定してください。" {:path output})))
    (let [{:keys [image count]} (render-plot input)]
      (save-png! image result)
      (println (str (.getPath result) " を生成しました（" count "か月）。")))))
