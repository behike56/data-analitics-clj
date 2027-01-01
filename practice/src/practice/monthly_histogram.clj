(ns practice.monthly-histogram
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [practice.chart :refer [draw-line draw-text save-png!]]
            [practice.household-spending :as spending])
  (:import [java.awt Color Font Graphics2D RenderingHints]
           [java.awt.geom Rectangle2D$Double]
           [java.awt.image BufferedImage]
           [java.text NumberFormat]
           [java.time YearMonth]
           [java.time.format DateTimeFormatter]
           [java.util Locale]))

(def ^:private default-input "data/FEH_00200561_261230161118.csv")
(def ^:private default-output "target/monthly-histogram.png")
(def ^:private first-year 2015)
(def ^:private month-label (DateTimeFormatter/ofPattern "uuuu年M月" Locale/JAPAN))
(def ^:private grid-color (Color/decode "#dce6ec"))
(def ^:private axis-color (Color/decode "#8fa3b4"))
(def ^:private secondary-ink (Color/decode "#455e70"))
(def ^:private bar-fill (Color/decode "#2875a9"))
(def ^:private bar-outline (Color/decode "#18537e"))

(defn- bins [amounts]
  (let [lo (apply min amounts)
        hi (apply max amounts)
        width (* 200 (inc (quot (- hi lo) 2000)))
        counts (frequencies (map #(quot % width) amounts))]
    (mapv (fn [index]
            {:lower (*' index width)
             :upper (*' (inc index) width)
             :frequency (get counts index 0)})
          (range (quot lo width) (inc (quot hi width))))))

(defn- draw-bar [^Graphics2D graphics left right top bottom]
  (let [rect (Rectangle2D$Double. left top (- right left) (- bottom top))]
    (.setColor graphics bar-fill)
    (.fill graphics rect)
    (.setColor graphics bar-outline)
    (.draw graphics rect)))

(defn- chart [observations]
  (let [intervals (bins (map :yen observations))
        start (:date (first observations))
        end (:date (peek observations))
        minimum (:lower (first intervals))
        maximum (:upper (peek intervals))
        bin-width (- (:upper (first intervals)) minimum)
        highest (apply max (map :frequency intervals))
        y-step (* 5 (max 1 (long (Math/ceil (/ highest 30.0)))))
        y-max (* y-step (long (Math/ceil (/ (double highest) y-step))))
        number-format (NumberFormat/getIntegerInstance Locale/JAPAN)
        number-label #(.format number-format ^Object %)
        left 91
        right 908
        top 132
        bottom 449
        x #(+ left (* (- right left) (/ (- % minimum) (double (- maximum minimum)))))
        y #(- bottom (* (- bottom top) (/ % (double y-max))))
        width 960
        height 540
        image (BufferedImage. (* 2 width) (* 2 height) BufferedImage/TYPE_INT_RGB)
        graphics (.createGraphics image)]
    (try
      (.scale graphics 2 2)
      (.setRenderingHint graphics RenderingHints/KEY_ANTIALIASING RenderingHints/VALUE_ANTIALIAS_ON)
      (.setRenderingHint graphics RenderingHints/KEY_TEXT_ANTIALIASING RenderingHints/VALUE_TEXT_ANTIALIAS_ON)
      (.setColor graphics Color/WHITE)
      (.fillRect graphics 0 0 width height)
      (draw-text graphics "チョコレートの月間支出の分布" 36 47 {:size 28 :style Font/BOLD})
      (draw-text graphics (str "全国・二人以上の世帯　｜　"
                               (.format ^YearMonth start month-label) "〜" (.format ^YearMonth end month-label)
                               "　｜　" (count observations) "か月")
                 36 75 {:size 15 :color secondary-ink})
      (draw-text graphics "月数" left 117 {:size 14 :style Font/BOLD})
      (doseq [tick (range 0 (inc y-max) y-step)]
        (.setColor graphics grid-color)
        (draw-line graphics left (y tick) right (y tick))
        (draw-text graphics (number-label tick) (- left 10) (+ (y tick) 4)
                   {:align :right :color secondary-ink}))
      (doseq [{:keys [lower upper frequency]} intervals
              :let [x1 (x lower) x2 (x upper) bar-top (y frequency)]]
        (when (pos? frequency)
          (draw-bar graphics x1 x2 bar-top bottom))
        (draw-text graphics (number-label frequency) (/ (+ x1 x2) 2) (- bar-top 7)
                   {:align :center :style Font/BOLD}))
      (.setColor graphics axis-color)
      (draw-line graphics left top left bottom)
      (draw-line graphics left bottom right bottom)
      (doseq [edge (conj (mapv :lower intervals) maximum)]
        (.setColor graphics axis-color)
        (draw-line graphics (x edge) bottom (x edge) (+ bottom 5))
        (draw-text graphics (number-label edge) (x edge) (+ bottom 23)
                   {:align :center :color secondary-ink}))
      (draw-text graphics (str "1世帯当たりの月間支出（円）　｜　" (number-label bin-width) "円刻み")
                 (/ (+ left right) 2) (+ bottom 47) {:align :center :size 14 :style Font/BOLD})
      (draw-text graphics "出典　総務省統計局「家計調査」表010（e-Stat）"
                 36 524 {:size 12 :color secondary-ink})
      image
      (finally
        (.dispose graphics)))))

(defn render-plot [input]
  (let [path (or input default-input)
        observations (into [] (filter (fn [{:keys [^YearMonth date]}]
                                        (>= (.getYear date) first-year)))
                           (spending/read-observations path {:yen spending/chocolate-column}))]
    (when (empty? observations)
      (throw (ex-info (str first-year "年以降の有効な支出額がありません。") {:path path})))
    (when (some (comp neg? :yen) observations)
      (throw (ex-info "支出額に負の値が含まれています。" {:path path})))
    {:image (chart observations) :count (count observations)}))

(defn -main [& args]
  (when (> (count args) 2)
    (throw (ex-info "使用方法は clojure -M:histogram [入力.csv [出力.png]] です。" {:args args})))
  (let [[input output] args
        result (io/file (or output default-output))]
    (when-not (str/ends-with? (str/lower-case (.getName result)) ".png")
      (throw (ex-info "出力ファイルの拡張子に .png を指定してください。" {:path output})))
    (let [{:keys [image count]} (render-plot input)]
      (save-png! image result)
      (println (str (.getPath result) " を生成しました（" count "か月）。")))))
