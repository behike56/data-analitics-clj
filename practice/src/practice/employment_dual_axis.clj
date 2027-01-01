(ns practice.employment-dual-axis
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [practice.chart :refer [draw-line draw-text save-png!]])
  (:import [java.awt BasicStroke Color Font Graphics2D RenderingHints]
           [java.awt.geom Path2D$Double]
           [java.awt.image BufferedImage]
           [java.io InputStream]
           [java.time YearMonth]
           [java.time.format DateTimeFormatter]
           [java.time.temporal ChronoUnit]
           [java.util Locale]
           [org.apache.poi.ss.usermodel Cell CellType Row Sheet]
           [org.apache.poi.xssf.usermodel XSSFWorkbook]))

(def ^:private default-input "data/lt01-a10.xlsx")
(def ^:private default-output "target/employment-dual-axis.png")
(def ^:private ^YearMonth start (YearMonth/of 2018 1))
(def ^:private ^YearMonth end (YearMonth/of 2023 9))
(def ^:private month-label (DateTimeFormatter/ofPattern "uuuu年M月" Locale/JAPAN))
(def ^:private ^String sheet-name "季節調整値")

;; 列番号は0始まり。H列とT列はいずれも男女計。
(def ^:private year-column 0)
(def ^:private month-column 1)
(def ^:private employed-column 7)
(def ^:private unemployment-column 19)

(defn- cell-text [^Row row column]
  (when-let [^Cell cell (some-> row (.getCell column))]
    (when (= CellType/STRING (.getCellType cell))
      (.getStringCellValue cell))))

(defn- cell-number [^Row row column]
  (when-let [^Cell cell (some-> row (.getCell column))]
    (let [type (.getCellType cell)
          value-type (if (= CellType/FORMULA type) (.getCachedFormulaResultType cell) type)]
      (when (= CellType/NUMERIC value-type)
        (.getNumericCellValue cell)))))

(defn- row-month [row]
  (some->> (cell-text row month-column)
           (re-find #"^(\d{1,2})月")
           second
           parse-long))

(defn- expected-sheet? [^Sheet sheet]
  (when sheet
    (let [labels (.getRow sheet 6)
          units (.getRow sheet 3)
          sexes (.getRow sheet 8)]
      (and (= "(ten thousand persons)" (cell-text units 5))
           (= "Employed person" (cell-text labels employed-column))
           (= "Unemployment rate (percent)"
              (some-> (cell-text labels unemployment-column) (str/replace #"\s+" " ")))
           (= "Both sexes" (cell-text sexes employed-column) (cell-text sexes unemployment-column))))))

(defn- year-start-rows [^Sheet sheet]
  ;; 西暦が入る2月の行から、その年の1月の行番号を得る。
  (group-by first
            (for [^Row row sheet
                  :when (= 2 (row-month row))
                  :let [year (cell-number row year-column)]
                  :when (and year (== year (long year)))]
              [(long year) (dec (.getRowNum row))])))

(defn- read-month [^Sheet sheet year-starts ^YearMonth date]
  (let [matches (get year-starts (.getYear date))]
    (when-not (= 1 (count matches))
      (throw (ex-info (str date " の年の開始行を特定できません。") {:date date})))
    (let [[_ january-row] (first matches)
          month (.getMonthValue date)
          row (.getRow sheet (+ january-row (dec month)))
          employed (cell-number row employed-column)
          unemployment-rate (cell-number row unemployment-column)]
      (when-not (and (= month (row-month row)) employed unemployment-rate)
        (throw (ex-info (str date " の年月・就業者数・完全失業率を読み取れません。") {:date date})))
      {:date date
       :employed employed
       :unemployment-rate unemployment-rate})))

(defn read-observations [input]
  (with-open [^InputStream stream (io/input-stream input)
              workbook (XSSFWorkbook. stream)]
    (let [sheet (.getSheet workbook sheet-name)]
      (when-not (expected-sheet? sheet)
        (throw (ex-info "Excelの「季節調整値」シートに労働力調査の対象列がありません。"
                        {:path input :sheet sheet-name})))
      (let [year-starts (year-start-rows sheet)
            offsets (range (inc (.between ChronoUnit/MONTHS start end)))]
        (mapv #(read-month sheet year-starts (.plusMonths start %)) offsets)))))

(def ^:private employed-ticks [6550 6600 6650 6700 6750 6800 6850])
(def ^:private unemployment-ticks [2.0 2.2 2.4 2.6 2.8 3.0 3.2])
(def ^:private employed-color (Color/decode "#1764a3"))
(def ^:private unemployment-color (Color/decode "#a94714"))
(def ^:private secondary-ink (Color/decode "#455e70"))
(def ^:private axis-color (Color/decode "#8fa3b4"))
(def ^:private grid-color (Color/decode "#dce6ec"))
(def ^:private solid-stroke (BasicStroke. 2.5 BasicStroke/CAP_ROUND BasicStroke/JOIN_ROUND))
(def ^:private dashed-stroke (BasicStroke. 2.5 BasicStroke/CAP_BUTT BasicStroke/JOIN_ROUND
                                           10.0 (float-array [7.0 4.0]) 0.0))

(defn- linear-scale [domain-min domain-max pixel-min pixel-max]
  (fn [value]
    (+ pixel-min (* (- pixel-max pixel-min) (/ (- value domain-min) (double (- domain-max domain-min)))))))

(defn- epoch-day [^YearMonth date]
  (.toEpochDay (.atDay date 1)))

(defn- draw-series [^Graphics2D graphics observations x y series color stroke]
  (let [line (Path2D$Double.)
        [initial & remaining] observations]
    (.moveTo line (x (:date initial)) (y (series initial)))
    (doseq [point remaining]
      (.lineTo line (x (:date point)) (y (series point))))
    (.setColor graphics color)
    (.setStroke graphics stroke)
    (.draw graphics line)))

(defn- draw-key [^Graphics2D graphics label x y color stroke]
  (.setColor graphics color)
  (.setStroke graphics stroke)
  (draw-line graphics x (- y 5) (+ x 24) (- y 5))
  (draw-text graphics label (+ x 32) y {:color color :size 15 :style Font/BOLD}))

(defn- chart [observations]
  (let [left 98
        right 884
        top 132
        bottom 437
        date-scale (linear-scale (epoch-day start) (epoch-day end) left right)
        x #(date-scale (epoch-day %))
        y-employed (linear-scale (first employed-ticks) (peek employed-ticks) bottom top)
        y-unemployment (linear-scale (first unemployment-ticks) (peek unemployment-ticks) bottom top)
        width 960
        height 512
        image (BufferedImage. (* 2 width) (* 2 height) BufferedImage/TYPE_INT_RGB)
        graphics (.createGraphics image)]
    (try
      (.scale graphics 2 2)
      (.setRenderingHint graphics RenderingHints/KEY_ANTIALIASING RenderingHints/VALUE_ANTIALIAS_ON)
      (.setRenderingHint graphics RenderingHints/KEY_TEXT_ANTIALIASING RenderingHints/VALUE_TEXT_ANTIALIAS_ON)
      (.setColor graphics Color/WHITE)
      (.fillRect graphics 0 0 width height)
      (draw-text graphics "全国の就業者数と完全失業率" 36 48 {:size 28 :style Font/BOLD})
      (draw-text graphics (str (.format start month-label) "〜" (.format end month-label)
                               "　｜　月次・男女計・季節調整値")
                 36 75 {:size 15 :color secondary-ink})
      (draw-key graphics "左軸　就業者数（万人）" left 108 employed-color solid-stroke)
      (draw-key graphics "右軸　完全失業率（%）" (- right 195) 108 unemployment-color dashed-stroke)
      (.setStroke graphics (BasicStroke. 1.0))
      (doseq [[employed-tick unemployment-tick] (map vector employed-ticks unemployment-ticks)
              :let [y (y-employed employed-tick)]]
        (.setColor graphics grid-color)
        (draw-line graphics left y right y)
        (draw-text graphics (String/format Locale/JAPAN "%,d" (object-array [employed-tick]))
                   (- left 10) (+ y 4) {:align :right :color employed-color})
        (draw-text graphics (String/format Locale/JAPAN "%.1f" (object-array [unemployment-tick]))
                   (+ right 10) (+ y 4) {:color unemployment-color}))
      (.setColor graphics axis-color)
      (draw-line graphics left top left bottom)
      (draw-line graphics right top right bottom)
      (draw-line graphics left bottom right bottom)
      (doseq [year (range (.getYear start) (inc (.getYear end)))
              :let [tick-x (x (YearMonth/of (int year) 1))]]
        (.setColor graphics axis-color)
        (draw-line graphics tick-x bottom tick-x (+ bottom 5))
        (draw-text graphics (str year) tick-x (+ bottom 24) {:align :center}))
      (draw-series graphics observations x y-employed :employed employed-color solid-stroke)
      (draw-series graphics observations x y-unemployment :unemployment-rate unemployment-color dashed-stroke)
      (draw-text graphics "出典　総務省統計局「労働力調査」長期時系列表1 a-1（e-Stat）"
                 36 490 {:size 12 :color secondary-ink})
      image
      (finally
        (.dispose graphics)))))

(defn render-plot [input]
  (let [observations (read-observations (or input default-input))]
    (doseq [{:keys [date employed unemployment-rate] :as observation} observations
            :when (not (and (<= (first employed-ticks) employed (peek employed-ticks))
                            (<= (first unemployment-ticks) unemployment-rate (peek unemployment-ticks))))]
      (throw (ex-info (str date " の値がグラフの表示範囲を外れています。") observation)))
    {:image (chart observations) :count (count observations)}))

(defn -main [& args]
  (when (> (count args) 2)
    (throw (ex-info "使用方法は clojure -M:dual-axis [入力.xlsx [出力.png]] です。" {:args args})))
  (let [[input output] args
        result (io/file (or output default-output))]
    (when-not (str/ends-with? (str/lower-case (.getName result)) ".png")
      (throw (ex-info "出力ファイルの拡張子に .png を指定してください。" {:path output})))
    (let [{:keys [image count]} (render-plot input)]
      (save-png! image result)
      (println (str (.getPath result) " を生成しました（" count "か月）。")))))
