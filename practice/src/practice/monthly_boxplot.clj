(ns practice.monthly-boxplot
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [practice.chart :refer [draw-line draw-text]]
            [practice.household-spending :as spending])
  (:import [java.awt BasicStroke Color Font Graphics2D RenderingHints]
           [java.awt.geom Ellipse2D$Double Rectangle2D$Double]
           [java.awt.image BufferedImage]
           [javax.imageio ImageIO]))

(def ^:private default-input "data/FEH_00200561_261216120653.csv")
(def ^:private default-output "target/monthly-boxplot.png")

(defn- quantile [sorted-values p]
  (let [index (* p (dec (count sorted-values)))
        lower (int index)
        upper (int (Math/ceil index))]
    (+ (nth sorted-values lower)
       (* (- index lower)
          (- (nth sorted-values upper) (nth sorted-values lower))))))

(defn summarize [values]
  (when (seq values)
    (let [ordered (vec (sort values))
          [q1 median q3] (map #(quantile ordered %) [0.25 0.5 0.75])
          extent (* 1.5 (- q3 q1))
          inside? #(<= (- q1 extent) % (+ q3 extent))
          within (filter inside? ordered)]
      {:q1 q1 :median median :q3 q3
       :lower-whisker (first within) :upper-whisker (last within)
       :outliers (remove inside? ordered)})))

(def ^:private secondary-ink (Color/decode "#455e70"))
(def ^:private box-outline (Color/decode "#255976"))
(def ^:private box-fill (Color/decode "#bfe3ed"))
(def ^:private median-color (Color/decode "#183f59"))
(def ^:private axis-color (Color/decode "#7b95a7"))
(def ^:private grid-color (Color/decode "#dce6ec"))

(defn draw-box [^Graphics2D graphics x y {:keys [q1 median q3 lower-whisker upper-whisker outliers]}]
  (let [box-left (- x 19)
        box-right (+ x 19)
        box (Rectangle2D$Double. box-left (y q3) (- box-right box-left)
                                 (max 1 (- (y q1) (y q3))))]
    (.setColor graphics box-outline)
    (.setStroke graphics (BasicStroke. 1.5))
    (draw-line graphics x (y upper-whisker) x (y lower-whisker))
    (doseq [value [lower-whisker upper-whisker]]
      (draw-line graphics (- x 9) (y value) (+ x 9) (y value)))
    (.setColor graphics box-fill)
    (.fill graphics box)
    (.setColor graphics box-outline)
    (.draw graphics box)
    (.setColor graphics median-color)
    (.setStroke graphics (BasicStroke. 2.5))
    (draw-line graphics box-left (y median) box-right (y median))
    (.setStroke graphics (BasicStroke. 1.5))
    (doseq [value outliers
            :let [point (Ellipse2D$Double. (- x 3.5) (- (y value) 3.5) 7 7)]]
      (.setColor graphics Color/WHITE)
      (.fill graphics point)
      (.setColor graphics box-outline)
      (.draw graphics point))))

(defn- chart [observations]
  (let [months (group-by :month observations)
        start (:date (first observations))
        end (:date (last observations))
        highest (apply max (map :yen observations))
        tick-step (* 500 (max 1 (long (Math/ceil (/ highest 2500.0)))))
        ceiling (* tick-step (max 1 (long (Math/ceil (/ (double highest) tick-step)))))
        left 100
        right 920
        top 142
        bottom 487
        y #(- bottom (* (- bottom top) (/ (double %) ceiling)))
        month-width (/ (- right left) 12.0)
        image (BufferedImage. 1920 1200 BufferedImage/TYPE_INT_RGB)
        graphics (.createGraphics image)]
    (try
      (.scale graphics 2 2)
      (.setRenderingHint graphics RenderingHints/KEY_ANTIALIASING RenderingHints/VALUE_ANTIALIAS_ON)
      (.setRenderingHint graphics RenderingHints/KEY_TEXT_ANTIALIASING RenderingHints/VALUE_TEXT_ANTIALIAS_ON)
      (.setColor graphics Color/WHITE)
      (.fillRect graphics 0 0 960 600)
      (draw-text graphics "アイスクリーム・シャーベットの月別支出" 36 51 {:size 28 :style Font/BOLD})
      (draw-text graphics (str "全国・二人以上の世帯　｜　" start " 〜 " end "　｜　" (count observations) "件")
                 36 83 {:size 15 :color secondary-ink})
      (draw-text graphics "1世帯当たりの月間支出（円）" 36 117 {:color secondary-ink})
      (doseq [tick (range 0 (inc ceiling) tick-step)]
        (.setColor graphics (if (zero? tick) axis-color grid-color))
        (draw-line graphics left (y tick) right (y tick))
        (draw-text graphics (format "%,d" tick) (- left 12) (+ (y tick) 4) {:align :right}))
      (doseq [month (range 1 13)
              :let [values (map :yen (get months month))
                    x (+ left (* (- month 0.5) month-width))]]
        (when-let [summary (summarize values)]
          (draw-box graphics x y summary))
        (draw-text graphics (str month "月") x 514 {:align :center :size 15 :style Font/BOLD})
        (draw-text graphics (str "n=" (count values)) x 537 {:align :center :size 12 :color secondary-ink}))
      (draw-text graphics "出典　総務省統計局「家計調査」　　箱の中の線は中央値、白丸は外れ値、nは観測数"
                 36 574 {:size 12 :color secondary-ink})
      image
      (finally
        (.dispose graphics)))))

(defn render-plot [input]
  (let [observations (spending/read-observations (or input default-input))]
    {:image (chart observations) :count (count observations)}))

(defn -main [& args]
  (when (> (count args) 2)
    (throw (ex-info "使用方法: clojure -M:plot [入力.csv [出力.png]]" {:args args})))
  (let [[input output] args
        result (io/file (or output default-output))]
    (when-not (str/ends-with? (str/lower-case (.getName result)) ".png")
      (throw (ex-info "出力ファイルの拡張子に .png を指定してください。" {:path output})))
    (let [{:keys [image count]} (render-plot input)]
      (io/make-parents result)
      (ImageIO/write image "png" result)
      (println (str (.getPath result) " を生成しました（" count "件）。")))))
