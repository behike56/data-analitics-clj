(ns practice.monthly-scatter
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [practice.chart :refer [draw-line draw-text save-png!]]
            [practice.household-spending :as spending])
  (:import [java.awt Color Font Graphics2D RenderingHints]
           [java.awt.geom Ellipse2D$Double Path2D$Double Rectangle2D$Double]
           [java.awt.image BufferedImage]
           [java.text NumberFormat]
           [java.time YearMonth]
           [java.time.format DateTimeFormatter]
           [java.util Locale]))

(def ^:private default-input "data/FEH_00200561_261226131904.csv")
(def ^:private default-output "target/monthly-scatter.png")
(def ^:private first-year 2015)
(def ^:private month-label (DateTimeFormatter/ofPattern "uuuu年M月" Locale/JAPAN))
(def ^:private grid-color (Color/decode "#dce6ec"))
(def ^:private axis-color (Color/decode "#8fa3b4"))
(def ^:private secondary-ink (Color/decode "#455e70"))
(def ^:private seasons
  [{:label "春（3〜5月）" :shape :diamond :color (Color/decode "#218061")}
   {:label "夏（6〜8月）" :shape :triangle :color (Color/decode "#b85117")}
   {:label "秋（9〜11月）" :shape :square :color (Color/decode "#7b548d")}
   {:label "冬（12〜2月）" :shape :circle :color (Color/decode "#215da0")}])

(defn- axis-ticks [maximum]
  (let [step (* 250 (max 1 (long (Math/ceil (/ maximum 1500.0)))))
        ceiling (* step (max 1 (long (Math/ceil (/ (double maximum) step)))))]
    (vec (range 0 (inc ceiling) step))))

(defn- polygon [points]
  (let [path (Path2D$Double.)
        [[x y] & corners] points]
    (.moveTo path x y)
    (doseq [[px py] corners]
      (.lineTo path px py))
    (.closePath path)
    path))

(defn- draw-point [^Graphics2D graphics x y radius {:keys [shape color]}]
  (.setColor graphics color)
  (.fill graphics
         (case shape
           :circle (Ellipse2D$Double. (- x radius) (- y radius) (* radius 2) (* radius 2))
           :square (Rectangle2D$Double. (- x radius) (- y radius) (* radius 2) (* radius 2))
           :diamond (polygon [[x (- y radius)] [(+ x radius) y] [x (+ y radius)] [(- x radius) y]])
           :triangle (polygon [[x (- y radius)] [(+ x radius) (+ y radius)] [(- x radius) (+ y radius)]]))))

(defn- draw-legend [graphics y]
  (doseq [[index {:keys [label color] :as season}] (map-indexed vector seasons)
          :let [x (+ 347 (* index 143))]]
    (draw-point graphics x (- y 5) 4 season)
    (draw-text graphics label (+ x 11) y {:color color :size 13})))

(defn- chart [observations]
  (let [^YearMonth start (:date (first observations))
        ^YearMonth end (:date (peek observations))
        x-ticks (axis-ticks (apply max (map :ice-cream observations)))
        y-ticks (axis-ticks (apply max (map :chocolate observations)))
        number-format (NumberFormat/getIntegerInstance Locale/JAPAN)
        number-label #(.format number-format (long %))
        left 92
        right 918
        top 136
        bottom 464
        x #(+ left (* (- right left) (/ % (double (peek x-ticks)))))
        y #(- bottom (* (- bottom top) (/ % (double (peek y-ticks)))))
        width 960
        height 555
        image (BufferedImage. (* 2 width) (* 2 height) BufferedImage/TYPE_INT_RGB)
        graphics (.createGraphics image)]
    (try
      (.scale graphics 2 2)
      (.setRenderingHint graphics RenderingHints/KEY_ANTIALIASING RenderingHints/VALUE_ANTIALIAS_ON)
      (.setRenderingHint graphics RenderingHints/KEY_TEXT_ANTIALIASING RenderingHints/VALUE_TEXT_ANTIALIAS_ON)
      (.setColor graphics Color/WHITE)
      (.fillRect graphics 0 0 width height)
      (draw-text graphics "アイスクリーム・シャーベットとチョコレートの月間支出"
                 36 47 {:size 26 :style Font/BOLD})
      (draw-text graphics (str "全国・二人以上の世帯　｜　" (.format start month-label) "〜"
                               (.format end month-label) "　｜　1点＝1か月")
                 36 75 {:size 15 :color secondary-ink})
      (draw-text graphics "チョコレート（円／世帯）" left 119 {:size 14 :style Font/BOLD})
      (draw-legend graphics 119)
      (doseq [tick y-ticks]
        (.setColor graphics grid-color)
        (draw-line graphics left (y tick) right (y tick))
        (draw-text graphics (number-label tick) (- left 9) (+ (y tick) 4)
                   {:align :right :color secondary-ink}))
      (doseq [tick x-ticks]
        (.setColor graphics grid-color)
        (draw-line graphics (x tick) top (x tick) bottom)
        (draw-text graphics (number-label tick) (x tick) (+ bottom 22)
                   {:align :center :color secondary-ink}))
      (.setColor graphics axis-color)
      (draw-line graphics left top left bottom)
      (draw-line graphics left bottom right bottom)
      (doseq [{:keys [month ice-cream chocolate]} observations]
        (draw-point graphics (x ice-cream) (y chocolate) 3.6
                    (nth seasons (quot (mod (- month 3) 12) 3))))
      (draw-text graphics "アイスクリーム・シャーベット（円／世帯）"
                 (/ (+ left right) 2) (+ bottom 46) {:align :center :size 14 :style Font/BOLD})
      (draw-text graphics "出典　総務省統計局「家計調査」表010（e-Stat）"
                 36 539 {:size 12 :color secondary-ink})
      image
      (finally
        (.dispose graphics)))))

(defn render-plot [input]
  (let [path (or input default-input)
        observations (into [] (filter (fn [{:keys [^YearMonth date]}]
                                        (>= (.getYear date) first-year)))
                           (spending/read-observations path {:ice-cream spending/ice-cream-column
                                                             :chocolate spending/chocolate-column}))]
    (when (empty? observations)
      (throw (ex-info (str first-year "年以降に両品目の支出額がそろう月がありません。") {:path path})))
    (when (some (fn [{:keys [ice-cream chocolate]}] (or (neg? ice-cream) (neg? chocolate))) observations)
      (throw (ex-info "支出額に負の値が含まれています。" {:path path})))
    {:image (chart observations) :count (count observations)}))

(defn -main [& args]
  (when (> (count args) 2)
    (throw (ex-info "使用方法は clojure -M:scatter [入力.csv [出力.png]] です。" {:args args})))
  (let [[input output] args
        result (io/file (or output default-output))]
    (when-not (str/ends-with? (str/lower-case (.getName result)) ".png")
      (throw (ex-info "出力ファイルの拡張子に .png を指定してください。" {:path output})))
    (let [{:keys [image count]} (render-plot input)]
      (save-png! image result)
      (println (str (.getPath result) " を生成しました（" count "か月）。")))))
