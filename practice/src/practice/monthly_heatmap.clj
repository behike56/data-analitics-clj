(ns practice.monthly-heatmap
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [practice.chart :refer [draw-text save-png!]]
            [practice.household-spending :as spending])
  (:import [java.awt Color Font Graphics2D RenderingHints]
           [java.awt.image BufferedImage]
           [java.text NumberFormat]
           [java.time YearMonth]
           [java.time.format DateTimeFormatter]
           [java.util Locale]))

(def ^:private default-input "data/FEH_00200561_261226125125.csv")
(def ^:private default-output "target/monthly-heatmap.png")
(def ^:private first-year 2015)
(def ^:private month-label (DateTimeFormatter/ofPattern "uuuu年M月" Locale/JAPAN))
(def ^:private secondary-ink (Color/decode "#455e70"))
(def ^:private missing-fill (Color/decode "#eef1f5"))
(def ^:private blue-ramp [[235 247 252] [120 182 217] [13 54 97]])

(defn- heat-color [fraction]
  (let [position (* 2 fraction)
        pair (min 1 (int position))
        weight (- position pair)
        [red green blue] (map (fn [low high] (Math/round (+ low (* weight (- high low)))))
                              (nth blue-ramp pair) (nth blue-ramp (inc pair)))]
    (Color. (int red) (int green) (int blue))))

(defn- linear-intensity [channel]
  (let [value (/ channel 255.0)]
    (if (<= value 0.04045)
      (/ value 12.92)
      (Math/pow (/ (+ value 0.055) 1.055) 2.4))))

(defn- cell-ink [^Color fill]
  (let [luminance (+ (* 0.2126 (linear-intensity (.getRed fill)))
                     (* 0.7152 (linear-intensity (.getGreen fill)))
                     (* 0.0722 (linear-intensity (.getBlue fill))))]
    (if (> luminance 0.179) Color/BLACK Color/WHITE)))

(defn- draw-cell [^Graphics2D graphics x y width height yen ceiling number-label]
  (let [fill (if (some? yen) (heat-color (/ yen (double ceiling))) missing-fill)
        label (if (some? yen) (number-label yen) "—")]
    (.setColor graphics fill)
    (.fillRect graphics x y (- width 2) (- height 2))
    (draw-text graphics label (+ x (/ width 2)) (+ y (/ height 2) 4)
               {:align :center :color (cell-ink fill) :size 14})))

(defn- draw-legend [^Graphics2D graphics x y ticks number-label]
  (let [width 376
        max-value (peek ticks)]
    (draw-text graphics "1世帯当たりの月間支出（円）" x y {:size 14 :style Font/BOLD})
    (dotimes [offset width]
      (.setColor graphics (heat-color (/ offset (double (dec width)))))
      (.fillRect graphics (+ x offset) (+ y 12) 1 13))
    (doseq [tick ticks]
      (draw-text graphics (number-label tick) (+ x (* width (/ tick max-value))) (+ y 44)
                 {:align :center :color secondary-ink :size 12}))
    (.setColor graphics missing-fill)
    (.fillRect graphics (+ x 457) (+ y 12) 24 13)
    (draw-text graphics "—　データなし" (+ x 488) (+ y 23) {:color secondary-ink})))

(defn- chart [observations]
  (let [^YearMonth start (:date (first observations))
        ^YearMonth end (:date (peek observations))
        years (range (.getYear start) (inc (.getYear end)))
        by-month (into {} (map (juxt :date :yen)) observations)
        highest (apply max (vals by-month))
        step (* 500 (max 1 (long (Math/ceil (/ highest 2000.0)))))
        ceiling (* step (max 1 (long (Math/ceil (/ (double highest) step)))))
        ticks (vec (range 0 (inc ceiling) step))
        number-format (NumberFormat/getIntegerInstance Locale/JAPAN)
        number-label #(.format number-format (long %))
        left 84
        top 123
        cell-width 70
        cell-height 32
        bottom (+ top (* cell-height (count years)))
        width 960
        height (+ bottom 122)
        image (BufferedImage. (* 2 width) (* 2 height) BufferedImage/TYPE_INT_RGB)
        graphics (.createGraphics image)]
    (try
      (.scale graphics 2 2)
      (.setRenderingHint graphics RenderingHints/KEY_TEXT_ANTIALIASING RenderingHints/VALUE_TEXT_ANTIALIAS_ON)
      (.setColor graphics Color/WHITE)
      (.fillRect graphics 0 0 width height)
      (draw-text graphics "アイスクリーム・シャーベットの月間支出" 36 46 {:size 28 :style Font/BOLD})
      (draw-text graphics (str "全国・二人以上の世帯　｜　" (.format start month-label) "〜" (.format end month-label))
                 36 74 {:size 15 :color secondary-ink})
      (doseq [month (range 1 13)]
        (draw-text graphics (str month "月") (+ left (* cell-width (- month 0.5))) (- top 10)
                   {:align :center :size 14 :style Font/BOLD}))
      (doseq [[index year] (map-indexed vector years)
              :let [y (+ top (* cell-height index))]]
        (draw-text graphics (str year) (- left 10) (+ y (/ cell-height 2) 4)
                   {:align :right :size 14 :style Font/BOLD})
        (doseq [month (range 1 13)
                :let [x (+ left (* cell-width (dec month)))
                      yen (get by-month (YearMonth/of (int year) month))]]
          (draw-cell graphics x y cell-width cell-height yen ceiling number-label)))
      (draw-legend graphics left (+ bottom 29) ticks number-label)
      (draw-text graphics "出典　総務省統計局「家計調査」表010（e-Stat）"
                 36 (+ bottom 104) {:size 12 :color secondary-ink})
      image
      (finally
        (.dispose graphics)))))

(defn render-plot [input]
  (let [path (or input default-input)
        observations (into [] (filter (fn [{:keys [^YearMonth date]}]
                                        (>= (.getYear date) first-year)))
                           (spending/read-observations path))]
    (when (empty? observations)
      (throw (ex-info (str first-year "年以降の有効な支出額がありません。") {:path path})))
    (when (some (comp neg? :yen) observations)
      (throw (ex-info "支出額に負の値が含まれています。" {:path path})))
    {:image (chart observations) :count (count observations)}))

(defn -main [& args]
  (when (> (count args) 2)
    (throw (ex-info "使用方法は clojure -M:heatmap [入力.csv [出力.png]] です。" {:args args})))
  (let [[input output] args
        result (io/file (or output default-output))]
    (when-not (str/ends-with? (str/lower-case (.getName result)) ".png")
      (throw (ex-info "出力ファイルの拡張子に .png を指定してください。" {:path output})))
    (let [{:keys [image count]} (render-plot input)]
      (save-png! image result)
      (println (str (.getPath result) " を生成しました（" count "か月）。")))))
