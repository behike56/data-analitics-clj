(ns practice.monthly-parallel-coordinates
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [practice.chart :refer [draw-line draw-text save-png!]]
            [practice.household-spending :as spending])
  (:import [java.awt BasicStroke Color Font Graphics2D RenderingHints]
           [java.awt.geom Path2D$Double]
           [java.awt.image BufferedImage]
           [java.text NumberFormat]
           [java.time YearMonth]
           [java.util Locale]))

(def ^:private default-input "data/FEH_00200561_261230164642.csv")
(def ^:private default-output "target/monthly-parallel-coordinates.png")
(def ^:private items
  [{:key :mandarin :label "みかん" :column "301 みかん【円】"}
   {:key :strawberry :label "いちご" :column "311 いちご【円】"}
   {:key :chocolate :label "チョコレート" :column spending/chocolate-column}
   {:key :ice-cream :label "アイスクリーム・シャーベット" :column spending/ice-cream-column}
   {:key :watermelon :label "すいか" :column "309 すいか【円】"}])

(def ^:private seasons
  [{:label "春" :months [3 4 5] :color (Color/decode "#218061")}
   {:label "夏" :months [6 7 8] :color (Color/decode "#b85117")}
   {:label "秋" :months [9 10 11] :color (Color/decode "#7b548d")}
   {:label "冬" :months [12 1 2] :color (Color/decode "#215da0")}])
(def ^:private strokes
  [(BasicStroke. 2.1 BasicStroke/CAP_ROUND BasicStroke/JOIN_ROUND)
   (BasicStroke. 2.1 BasicStroke/CAP_ROUND BasicStroke/JOIN_ROUND 10.0 (float-array [8 5]) 0.0)
   (BasicStroke. 2.1 BasicStroke/CAP_ROUND BasicStroke/JOIN_ROUND 10.0 (float-array [1 5]) 0.0)])
(def ^:private axis-stroke (BasicStroke. 1.0))
(def ^:private axis-color (Color/decode "#8299ac"))
(def ^:private secondary-ink (Color/decode "#455e70"))
(def ^:private tick-font (Font. Font/SANS_SERIF Font/PLAIN 12))
(def ^:private tick-halo (BasicStroke. 2.6 BasicStroke/CAP_ROUND BasicStroke/JOIN_ROUND))

(defn- year-of [{:keys [^YearMonth date]}]
  (.getYear date))

(defn- axis-ticks [maximum]
  (let [step (* 50 (max 1 (long (Math/ceil (/ maximum 250.0)))))
        ceiling (*' step (max 1 (long (Math/ceil (/ maximum (double step))))))]
    (vec (range 0 (inc ceiling) step))))

(defn- profile-points [axes observation]
  (mapv (fn [{:keys [key x y]}] [x (y (key observation))]) axes))

(defn- draw-profile [^Graphics2D graphics points color stroke]
  (let [path (Path2D$Double.)
        [[x y] & other-points] points]
    (.moveTo path x y)
    (doseq [[px py] other-points]
      (.lineTo path px py))
    (.setColor graphics color)
    (.setStroke graphics stroke)
    (.draw graphics path)))

(defn- draw-legend [^Graphics2D graphics y]
  (doseq [[index {:keys [label months color]}] (map-indexed vector seasons)
          :let [x (+ 42 (* index 228))]]
    (draw-text graphics label x y {:color color :size 15 :style Font/BOLD})
    (doseq [[month-index month stroke] (map vector (range) months strokes)
            :let [sample-x (+ x 28 (* month-index 63))]]
      (.setColor graphics color)
      (.setStroke graphics stroke)
      (draw-line graphics sample-x (- y 5) (+ sample-x 23) (- y 5))
      (draw-text graphics (str month "月") (+ sample-x 28) y {:color color :size 12}))))

(defn- draw-tick-label [^Graphics2D graphics ^String label right baseline]
  (let [glyphs (.createGlyphVector tick-font (.getFontRenderContext graphics) label)
        width (.stringWidth (.getFontMetrics graphics tick-font) label)
        outline (.getOutline glyphs (float (- right width)) (float baseline))]
    (.setColor graphics Color/WHITE)
    (.setStroke graphics tick-halo)
    (.draw graphics outline)
    (.setColor graphics secondary-ink)
    (.fill graphics outline)))

(defn- chart [observations]
  (let [top 151
        bottom 457
        axes (mapv (fn [index {:keys [key] :as item}]
                     (let [ticks (axis-ticks (apply max (map key observations)))
                           ceiling (peek ticks)]
                       (assoc item :x (+ 95 (* index 189))
                              :ticks ticks
                              :y #(- bottom (* (- bottom top) (/ % (double ceiling)))))))
                   (range) items)
        by-month (into {} (map (juxt :month identity)) observations)
        number-format (NumberFormat/getIntegerInstance Locale/JAPAN)
        number-label #(.format number-format ^Object %)
        width 960
        height 558
        image (BufferedImage. (* 2 width) (* 2 height) BufferedImage/TYPE_INT_RGB)
        graphics (.createGraphics image)]
    (try
      (.scale graphics 2 2)
      (.setRenderingHint graphics RenderingHints/KEY_ANTIALIASING RenderingHints/VALUE_ANTIALIAS_ON)
      (.setRenderingHint graphics RenderingHints/KEY_TEXT_ANTIALIASING RenderingHints/VALUE_TEXT_ANTIALIAS_ON)
      (.setColor graphics Color/WHITE)
      (.fillRect graphics 0 0 width height)
      (draw-text graphics "5品目の月間支出を平行座標で見る" 36 47 {:size 28 :style Font/BOLD})
      (draw-text graphics (str (year-of (first observations)) "年　｜　全国・二人以上の世帯　｜　1本＝1か月")
                 36 75 {:size 15 :color secondary-ink})
      (draw-text graphics "1世帯当たりの支出（円）" 36 104 {:color secondary-ink :size 13})
      (doseq [{:keys [label x y ticks]} axes]
        (draw-text graphics label x 131 {:align :center :size 14 :style Font/BOLD})
        (.setStroke graphics axis-stroke)
        (.setColor graphics axis-color)
        (draw-line graphics x top x bottom)
        (doseq [tick ticks]
          (draw-line graphics (- x 5) (y tick) (+ x 5) (y tick))))
      (doseq [{:keys [months color]} seasons
              [month stroke] (map vector months strokes)]
        (draw-profile graphics (profile-points axes (by-month month)) color stroke))
      (doseq [{:keys [x y ticks]} axes
              tick ticks]
        (draw-tick-label graphics (number-label tick) (- x 9) (+ (y tick) 4)))
      (draw-legend graphics 507)
      (draw-text graphics "出典　総務省統計局「家計調査」表010（e-Stat）"
                 36 542 {:size 12 :color secondary-ink})
      image
      (finally
        (.dispose graphics)))))

(defn render-plot [input]
  (let [path (or input default-input)
        amount-columns (into {} (map (juxt :key :column)) items)
        observations (spending/latest-complete-year (spending/read-observations path amount-columns))]
    (when-not observations
      (throw (ex-info "5品目の支出額が1〜12月すべてそろう年がありません。" {:path path})))
    (when (some neg? (mapcat (fn [row] (map #(get row %) (keys amount-columns))) observations))
      (throw (ex-info "支出額に負の値が含まれています。" {:path path})))
    {:image (chart observations) :count (count observations)}))

(defn -main [& args]
  (when (> (count args) 2)
    (throw (ex-info "使用方法は clojure -M:parallel-coordinates [入力.csv [出力.png]] です。" {:args args})))
  (let [[input output] args
        result (io/file (or output default-output))]
    (when-not (str/ends-with? (str/lower-case (.getName result)) ".png")
      (throw (ex-info "出力ファイルの拡張子に .png を指定してください。" {:path output})))
    (let [{:keys [image count]} (render-plot input)]
      (save-png! image result)
      (println (str (.getPath result) " を生成しました（" count "か月）。")))))
