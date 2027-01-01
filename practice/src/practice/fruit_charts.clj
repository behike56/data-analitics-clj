(ns practice.fruit-charts
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [practice.chart :refer [draw-line draw-text save-png!]]
            [practice.household-spending :as spending]
            [practice.monthly-boxplot :as boxplot])
  (:import [java.awt BasicStroke Color Font Graphics2D RenderingHints]
           [java.awt.geom Arc2D Arc2D$Double Ellipse2D$Double Path2D$Double Rectangle2D$Double]
           [java.awt.image BufferedImage]
           [java.util Locale]))

(def ^:private default-input "data/FEH_00200561_261230183311.csv")
(def ^:private first-year 2015)
(def ^:private fruit
  [{:key :apple :label "りんご" :column "300 りんご【円】" :color (Color/decode "#a54843")}
   {:key :mandarin :label "みかん" :column "301 みかん【円】" :color (Color/decode "#d17a30")}
   {:key :watermelon :label "すいか" :column "309 すいか【円】" :color (Color/decode "#24836b")}
   {:key :strawberry :label "いちご" :column "311 いちご【円】" :color (Color/decode "#8a589d")}
   {:key :banana :label "バナナ" :column "312 バナナ【円】" :color (Color/decode "#347eab")}])
(def ^:private composition
  (conj fruit {:key :other :label "その他の生鮮果物" :color (Color/decode "#8a98a5")}))
(def ^:private secondary-ink (Color/decode "#455e70"))
(def ^:private axis-color (Color/decode "#8fa3b4"))
(def ^:private grid-color (Color/decode "#dce6ec"))
(def ^:private line-stroke (BasicStroke. 2.5 BasicStroke/CAP_ROUND BasicStroke/JOIN_ROUND))
(def ^:private dash-stroke (BasicStroke. 2.5 BasicStroke/CAP_ROUND BasicStroke/JOIN_ROUND
                                         10.0 (float-array [7 4]) 0.0))
(def ^:private left 96)
(def ^:private right 916)
(def ^:private top 146)
(def ^:private bottom 466)

(defn- number-label [value]
  (String/format Locale/JAPAN "%,d" (object-array [(biginteger value)])))

(defn- year-of [row]
  (.getYear ^java.time.YearMonth (:date row)))

(defn- read-data [input]
  (let [path (or input default-input)
        columns (into {:total "1.6.1 生鮮果物【円】"} (map (juxt :key :column)) fruit)
        rows (filter #(>= (year-of %) first-year) (spending/read-observations path columns))]
    (when (empty? rows)
      (throw (ex-info (str first-year "年以降に生鮮果物と5品目の金額がそろう月がありません。") {:path path})))
    (mapv (fn [{:keys [date total] :as row}]
            (let [amounts (map #((:key %) row) fruit)
                  other (-' total (reduce +' amounts))]
              (when (or (neg? other) (some neg? amounts))
                (throw (ex-info "生鮮果物の合計と内訳が整合していません。" {:path path :date date})))
              (assoc row :other other)))
          rows)))

(defn- annual-items [items rows]
  (mapv (fn [{:keys [key] :as item}]
          (assoc item :amount (reduce +' (map key rows))))
        items))

(defn- image [title subtitle draw]
  (let [canvas (BufferedImage. 1920 1100 BufferedImage/TYPE_INT_RGB)
        graphics (.createGraphics canvas)]
    (try
      (.scale graphics 2 2)
      (.setRenderingHint graphics RenderingHints/KEY_ANTIALIASING RenderingHints/VALUE_ANTIALIAS_ON)
      (.setRenderingHint graphics RenderingHints/KEY_TEXT_ANTIALIASING RenderingHints/VALUE_TEXT_ANTIALIAS_ON)
      (.setColor graphics Color/WHITE)
      (.fillRect graphics 0 0 960 550)
      (draw-text graphics title 36 46 {:size 27 :style Font/BOLD})
      (draw-text graphics (str "全国・二人以上の世帯　｜　" subtitle) 36 75 {:size 15 :color secondary-ink})
      (draw graphics)
      (draw-text graphics "出典　総務省統計局「家計調査」表010（e-Stat）" 36 530
                 {:size 12 :color secondary-ink})
      canvas
      (finally
        (.dispose graphics)))))

(defn- ticks [maximum unit]
  (let [step (*' unit (max 1 (quot (+' maximum (dec (* 5 unit))) (* 5 unit))))
        ceiling (*' step (max 1 (quot (+' maximum (dec step)) step)))]
    (vec (range 0 (inc ceiling) step))))

(defn- scale [maximum zero end]
  (fn [value] (+ zero (* (- end zero) (/ value (double maximum))))))

(defn- center [index categories]
  (+ left (* (+ index 0.5) (/ (- right left) categories))))

(defn- fill-rectangle [^Graphics2D graphics x y width height color]
  (.setColor graphics color)
  (.fill graphics (Rectangle2D$Double. x y width height)))

(defn- y-grid [^Graphics2D graphics y-ticks y unit]
  (draw-text graphics unit left 123 {:color secondary-ink})
  (doseq [tick y-ticks]
    (.setColor graphics (if (zero? tick) axis-color grid-color))
    (draw-line graphics left (y tick) right (y tick))
    (draw-text graphics (number-label tick) (- left 11) (+ (y tick) 4)
               {:align :right :color secondary-ink})))

(defn- category-label [graphics label x]
  (draw-text graphics label x 493 {:align :center :size 14 :style Font/BOLD}))

(defn- annual-subtitle [rows period]
  (str (year-of (first rows)) "年　｜　1世帯当たりの" period))

(defn- bar-chart [rows]
  (let [items (sort-by (comp - :amount) (annual-items fruit rows))
        y-ticks (ticks (apply max (map :amount items)) 1000)
        y (scale (peek y-ticks) bottom top)]
    (image "棒グラフ｜果物5品目の年間支出" (annual-subtitle rows "12か月分の合計")
           (fn [graphics]
             (y-grid graphics y-ticks y "年間支出（円）")
             (doseq [[index {:keys [label amount color]}] (map-indexed vector items)
                     :let [x (center index (count items)) bar-top (y amount)]]
               (fill-rectangle graphics (- x 43) bar-top 86 (- bottom bar-top) color)
               (draw-text graphics (number-label amount) x (- bar-top 10)
                          {:align :center :size 15 :style Font/BOLD})
               (category-label graphics label x))))))

(defn- draw-line-series [^Graphics2D graphics points color stroke]
  (let [path (Path2D$Double.)
        [[x y] & remaining] points]
    (.moveTo path x y)
    (doseq [[px py] remaining]
      (.lineTo path px py))
    (.setColor graphics color)
    (.setStroke graphics stroke)
    (.draw graphics path)
    (doseq [[px py] points]
      (.fill graphics (Ellipse2D$Double. (- px 3) (- py 3) 6 6)))))

(defn- line-chart [rows]
  (let [series [(first (filter #(= :strawberry (:key %)) fruit))
                (first (filter #(= :watermelon (:key %)) fruit))]
        y-ticks (ticks (apply max (mapcat (juxt :strawberry :watermelon) rows)) 100)
        y (scale (peek y-ticks) bottom top)
        x #(center (dec %) 12)]
    (image "折れ線グラフ｜いちごとすいかの月間支出" (annual-subtitle rows "月間支出")
           (fn [^Graphics2D graphics]
             (y-grid graphics y-ticks y "月間支出（円）")
             (doseq [[index {:keys [key label color]} stroke] (map vector (range) series [line-stroke dash-stroke])
                     :let [legend-x (+ 643 (* index 130))]]
               (draw-line-series graphics (mapv (fn [row] [(x (:month row)) (y (key row))]) rows) color stroke)
               (.setColor graphics color)
               (draw-line graphics legend-x 115 (+ legend-x 30) 115)
               (draw-text graphics label (+ legend-x 39) 120 {}))
             (doseq [{:keys [month]} rows]
               (category-label graphics (str month "月") (x month)))))))

(defn- box-chart [rows]
  (let [amounts (for [{:keys [key]} fruit row rows] (key row))
        y-ticks (ticks (apply max amounts) 250)
        y (scale (peek y-ticks) bottom top)
        subtitle (str (:date (first rows)) "〜" (:date (peek rows)) "　｜　" (count rows) "か月")]
    (image "箱ひげ図｜果物5品目の月間支出のばらつき" subtitle
           (fn [graphics]
             (y-grid graphics y-ticks y "1世帯当たりの月間支出（円）")
             (draw-text graphics "箱の中の線は中央値、白丸は外れ値" 628 123 {:color secondary-ink})
             (doseq [[index {:keys [key label]}] (map-indexed vector fruit)
                     :let [x (center index (count fruit))]]
               (boxplot/draw-box graphics x y (boxplot/summarize (map key rows)))
               (category-label graphics label x))))))

(defn- draw-pie [^Graphics2D graphics items total]
  (loop [[{:keys [amount color] :as item} & more] items
         start 90.0]
    (when item
      (let [sweep (* -360.0 (/ amount (double total)))
            slice (Arc2D$Double. 126 140 320 320 start sweep Arc2D/PIE)]
        (when (pos? amount)
          (.setColor graphics color)
          (.fill graphics slice)
          (.setStroke graphics (BasicStroke. 1.7))
          (.setColor graphics Color/WHITE)
          (.draw graphics slice))
        (recur more (+ start sweep))))))

(defn- pie-chart [rows]
  (let [items (annual-items composition rows)
        total (reduce +' (map :total rows))]
    (image "円グラフ｜生鮮果物の年間支出の構成" (annual-subtitle rows "12か月分の合計")
           (fn [graphics]
             (if (pos? total)
               (draw-pie graphics items total)
               (draw-text graphics "合計0円のため割合なし" 286 292 {:align :center}))
             (draw-text graphics (str "生鮮果物の合計　" (number-label total) "円")
                        520 143 {:size 18 :style Font/BOLD})
             (doseq [[index {:keys [label amount color]}] (map-indexed vector items)
                     :let [y (+ 190 (* index 44))
                           percent (if (pos? total)
                                     (String/format Locale/JAPAN "%.1f%%"
                                                    (object-array [(* 100 (/ amount (double total)))]))
                                     "—")]]
               (fill-rectangle graphics 521 (- y 11) 13 13 color)
               (draw-text graphics label 545 y {:size 15})
               (draw-text graphics (str (number-label amount) "円") 809 y {:align :right :size 15})
               (draw-text graphics percent 902 y {:align :right :size 16 :style Font/BOLD}))))))

(defn- stacked-bar-chart [rows]
  (let [y-ticks (ticks (apply max (map :total rows)) 500)
        y (scale (peek y-ticks) bottom top)]
    (image "積み上げ縦棒グラフ｜生鮮果物の月間支出と内訳" (annual-subtitle rows "月間支出")
           (fn [graphics]
             (y-grid graphics y-ticks y "月間支出（円）")
             (doseq [[index {:keys [label color]}] (map-indexed vector composition)
                     :let [x (+ 359 (* index 88))]]
               (fill-rectangle graphics x 112 12 12 color)
               (draw-text graphics label (+ x 18) 122 {:size 12}))
             (doseq [{:keys [month] :as row} rows
                     :let [x (center (dec month) 12)
                           edges (reductions +' 0 (map #((:key %) row) composition))]]
               (doseq [[[low high] {:keys [color]}] (map vector (partition 2 1 edges) composition)]
                 (fill-rectangle graphics (- x 21) (y high) 42 (- (y low) (y high)) color))
               (category-label graphics (str month "月") x))))))

(defn- draw-bubble [^Graphics2D graphics x y radius]
  (let [circle (Ellipse2D$Double. (- x radius) (- y radius) (* 2 radius) (* 2 radius))]
    (.setColor graphics (Color. 42 128 139 100))
    (.fill graphics circle)
    (.setColor graphics (Color/decode "#217783"))
    (.draw graphics circle)))

(defn- bubble-chart [rows]
  (let [x-ticks (ticks (apply max (map :watermelon rows)) 100)
        y-ticks (ticks (apply max (map :strawberry rows)) 100)
        z-max (peek (ticks (apply max (map :mandarin rows)) 500))
        radius #(* 34 (Math/sqrt (/ % (double z-max))))
        x (scale (peek x-ticks) 145 688)
        y (scale (peek y-ticks) 437 148)
        labelled (distinct (map #(apply max-key % rows) [:watermelon :strawberry :mandarin]))]
    (image "バブルチャート｜すいか・いちご・みかんの月間支出"
           (str (annual-subtitle rows "月間支出") "　｜　1つの円＝1か月")
           (fn [^Graphics2D graphics]
             (draw-text graphics "いちご（円）" 101 117 {:size 14 :style Font/BOLD})
             (doseq [tick y-ticks]
               (.setColor graphics grid-color)
               (draw-line graphics 108 (y tick) 711 (y tick))
               (draw-text graphics (number-label tick) 98 (+ (y tick) 4) {:align :right :color secondary-ink}))
             (doseq [tick x-ticks]
               (.setColor graphics grid-color)
               (draw-line graphics (x tick) 132 (x tick) 471)
               (draw-text graphics (number-label tick) (x tick) 487 {:align :center :color secondary-ink}))
             (doseq [{:keys [watermelon strawberry mandarin]} (sort-by (comp - :mandarin) rows)]
               (draw-bubble graphics (x watermelon) (y strawberry) (radius mandarin)))
             (doseq [{:keys [month watermelon strawberry mandarin]} labelled
                     :let [px (x watermelon)
                           py (y strawberry)]]
               (draw-text graphics (str month "月") (+ px (radius mandarin) 6) (+ py 4)
                          {:size 13 :style Font/BOLD}))
             (draw-text graphics "すいか（円）" 417 509 {:align :center :size 14 :style Font/BOLD})
             (draw-text graphics "円の面積　みかん（円）" 744 153 {:size 15 :style Font/BOLD})
             (doseq [[index amount] (map-indexed vector [(quot z-max 5) (quot z-max 2) z-max])
                     :let [py (+ 204 (* index 89))]]
               (draw-bubble graphics 784 py (radius amount))
               (draw-text graphics (number-label amount) 827 (+ py 5) {:size 14}))))))

(def ^:private renderers
  (array-map "bar" bar-chart
             "line" line-chart
             "fruit-boxplot" box-chart
             "pie" pie-chart
             "stacked-bar" stacked-bar-chart
             "bubble" bubble-chart))

(defn- render [kind observations]
  (let [rows (if (= kind "fruit-boxplot") observations (spending/latest-complete-year observations))]
    (when-not rows
      (throw (ex-info "生鮮果物と5品目の金額が1〜12月すべてそろう年がありません。" {})))
    {:image ((renderers kind) rows) :count (count rows)}))

(defn render-plot [kind input]
  (render kind (read-data input)))

(defn -main [& args]
  (let [[kind input output] args]
    (when (or (> (count args) 3) (and kind (not (contains? renderers kind))))
      (throw (ex-info "使用方法は clojure -M:fruit-charts [種類 [入力.csv [出力.png]]] です。"
                      {:kinds (keys renderers) :args args})))
    (when (and output (not (str/ends-with? (str/lower-case output) ".png")))
      (throw (ex-info "出力ファイルの拡張子に .png を指定してください。" {:path output})))
    (let [observations (read-data input)]
      (doseq [chart-kind (if kind [kind] (keys renderers))
              :let [result (io/file (or output (str "target/monthly-" chart-kind ".png")))
                    {:keys [image]} (render chart-kind observations)]]
        (save-png! image result)
        (println (str (.getPath result) " を生成しました。"))))))
