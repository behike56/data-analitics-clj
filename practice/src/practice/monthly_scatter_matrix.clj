(ns practice.monthly-scatter-matrix
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [practice.chart :refer [draw-line draw-text save-png!]]
            [practice.household-spending :as spending])
  (:import [java.awt Color Font Graphics2D RenderingHints]
           [java.awt.geom Ellipse2D$Double Rectangle2D$Double]
           [java.awt.image BufferedImage]
           [java.text NumberFormat]
           [java.time YearMonth]
           [java.util Locale]))

(def ^:private default-input "data/FEH_00200561_261230182524.csv")
(def ^:private default-output "target/monthly-scatter-matrix.png")
(def ^:private first-year 2015)
(def ^:private items
  [{:key :ice-cream :column spending/ice-cream-column :labels ["アイスクリーム・" "シャーベット"]}
   {:key :watermelon :column "309 すいか【円】" :labels ["すいか"]}
   {:key :chocolate :column spending/chocolate-column :labels ["チョコレート"]}
   {:key :strawberry :column "311 いちご【円】" :labels ["いちご"]}])

(def ^:private panel-width 180)
(def ^:private panel-height 156)
(def ^:private panel-gap 14)
(def ^:private bin-count 8)
(def ^:private point-color (Color. 20 104 155 115))
(def ^:private frame-color (Color/decode "#a9bdc9"))
(def ^:private grid-color (Color/decode "#e1eaf0"))
(def ^:private bar-fill (Color/decode "#72a5bb"))
(def ^:private distribution-panel (Color/decode "#f1f7fa"))
(def ^:private secondary-ink (Color/decode "#455e70"))

(defn- rounded-upper-bound [maximum unit]
  (*' unit (max 1 (quot (+' maximum (dec unit)) unit))))

(defn- histogram-counts [values maximum]
  (let [counts (frequencies (map #(min (dec bin-count) (quot (*' % bin-count) maximum)) values))]
    (mapv #(get counts % 0) (range bin-count))))

(defn- chart-items [observations]
  (mapv (fn [{:keys [key] :as item}]
          (let [values (map key observations)
                maximum (rounded-upper-bound (apply max values) 100)]
            (assoc item :values values :maximum maximum :bins (histogram-counts values maximum))))
        items))

(defn- draw-panel-frame [^Graphics2D graphics left top]
  (let [right (+ left panel-width)
        bottom (+ top panel-height)
        center-x (+ left (/ panel-width 2))
        center-y (+ top (/ panel-height 2))]
    (.setColor graphics grid-color)
    (draw-line graphics center-x top center-x bottom)
    (draw-line graphics left center-y right center-y)
    (.setColor graphics frame-color)
    (.draw graphics (Rectangle2D$Double. left top panel-width panel-height))))

(defn- draw-scatter [^Graphics2D graphics left top x-item y-item]
  (draw-panel-frame graphics left top)
  (.setColor graphics point-color)
  (doseq [[x y] (map vector (:values x-item) (:values y-item))]
    (let [radius 2.1
          px (+ left (* panel-width (/ x (double (:maximum x-item)))))
          py (+ top (* panel-height (- 1 (/ y (double (:maximum y-item))))))]
      (.fill graphics (Ellipse2D$Double. (- px radius) (- py radius) (* radius 2) (* radius 2))))))

(defn- draw-histogram [^Graphics2D graphics left top bins frequency-ceiling]
  (.setColor graphics distribution-panel)
  (.fillRect graphics left top panel-width panel-height)
  (draw-panel-frame graphics left top)
  (let [bottom (+ top panel-height)
        bar-width (/ panel-width bin-count)]
    (.setColor graphics bar-fill)
    (doseq [[index frequency] (map-indexed vector bins)]
      (let [height (* panel-height (/ frequency (double frequency-ceiling)))]
        (.fill graphics (Rectangle2D$Double. (+ left (* index bar-width)) (- bottom height)
                                             (- bar-width 1) height)))))
  (draw-text graphics "月数" (+ left panel-width -8) (+ top 17)
             {:align :right :size 11 :color secondary-ink}))

(defn- draw-label [graphics labels x center-y]
  (doseq [[index label] (map-indexed vector labels)]
    (draw-text graphics label x (+ center-y (* 15 (- index (/ (dec (count labels)) 2.0))))
               {:align :center :size 13 :style Font/BOLD})))

(defn- chart [observations]
  (let [variables (chart-items observations)
        frequency-ceiling (rounded-upper-bound (apply max (mapcat :bins variables)) 10)
        number-format (NumberFormat/getIntegerInstance Locale/JAPAN)
        number-label #(.format number-format ^Object %)
        matrix-left 158
        matrix-top 144
        matrix-bottom (+ matrix-top (* panel-height (count variables)) (* panel-gap (dec (count variables))))
        width 960
        height (+ matrix-bottom 65)
        image (BufferedImage. (* 2 width) (* 2 height) BufferedImage/TYPE_INT_RGB)
        graphics (.createGraphics image)]
    (try
      (.scale graphics 2 2)
      (.setRenderingHint graphics RenderingHints/KEY_ANTIALIASING RenderingHints/VALUE_ANTIALIAS_ON)
      (.setRenderingHint graphics RenderingHints/KEY_TEXT_ANTIALIASING RenderingHints/VALUE_TEXT_ANTIALIAS_ON)
      (.setColor graphics Color/WHITE)
      (.fillRect graphics 0 0 width height)
      (draw-text graphics "4品目の月間支出を比べる散布図行列" 35 44 {:size 27 :style Font/BOLD})
      (draw-text graphics (str "全国・二人以上の世帯　｜　" (:date (first observations))
                               "〜" (:date (peek observations)) "　｜　1点＝1か月（" (count observations) "か月）")
                 35 72 {:size 15 :color secondary-ink})
      (draw-text graphics "列が横軸、行が縦軸　｜　1世帯当たり支出（円）"
                 35 97 {:size 13 :color secondary-ink})
      (doseq [[row y-item] (map-indexed vector variables)
              :let [top (+ matrix-top (* row (+ panel-height panel-gap)))]]
        (draw-label graphics (:labels y-item) 72 (+ top (/ panel-height 2)))
        (draw-text graphics (str "0〜" (number-label (:maximum y-item)) "円") 72 (+ top (/ panel-height 2) 25)
                   {:align :center :size 11 :color secondary-ink})
        (doseq [[column x-item] (map-indexed vector variables)
                :let [left (+ matrix-left (* column (+ panel-width panel-gap)))]]
          (when (zero? row)
            (draw-label graphics (:labels x-item) (+ left (/ panel-width 2)) 124))
          (if (= row column)
            (draw-histogram graphics left top (:bins x-item) frequency-ceiling)
            (draw-scatter graphics left top x-item y-item))
          (when (= row (dec (count variables)))
            (draw-text graphics "0" left (+ matrix-bottom 18) {:size 11 :color secondary-ink})
            (draw-text graphics (number-label (:maximum x-item)) (+ left panel-width) (+ matrix-bottom 18)
                       {:align :right :size 11 :color secondary-ink}))))
      (draw-text graphics (str "対角の棒は各品目のヒストグラム（縦軸 0〜" (number-label frequency-ceiling) "か月）"
                               "　｜　出典　総務省統計局「家計調査」表010（e-Stat）")
                 35 (+ matrix-bottom 46) {:size 12 :color secondary-ink})
      image
      (finally
        (.dispose graphics)))))

(defn render-plot [input]
  (let [path (or input default-input)
        amount-columns (into {} (map (juxt :key :column)) items)
        observations (into [] (filter (fn [{:keys [^YearMonth date]}]
                                        (>= (.getYear date) first-year)))
                           (spending/read-observations path amount-columns))]
    (when (empty? observations)
      (throw (ex-info (str first-year "年以降に4品目の値がそろう月がありません。") {:path path})))
    (when (some neg? (mapcat (fn [row] (map #(get row %) (keys amount-columns))) observations))
      (throw (ex-info "支出額に負の値が含まれています。" {:path path})))
    {:image (chart observations) :count (count observations)}))

(defn -main [& args]
  (when (> (count args) 2)
    (throw (ex-info "使用方法は clojure -M:scatter-matrix [入力.csv [出力.png]] です。" {:args args})))
  (let [[input output] args
        result (io/file (or output default-output))]
    (when-not (str/ends-with? (str/lower-case (.getName result)) ".png")
      (throw (ex-info "出力ファイルの拡張子に .png を指定してください。" {:path output})))
    (let [{:keys [image count]} (render-plot input)]
      (save-png! image result)
      (println (str (.getPath result) " を生成しました（" count "か月）。")))))
