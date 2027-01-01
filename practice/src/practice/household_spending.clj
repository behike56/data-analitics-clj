(ns practice.household-spending
  (:require [clojure.data.csv :as csv]
            [clojure.string :as str])
  (:import [java.time YearMonth]))

(def ^:private month-column "時間軸（月次）")
(def ice-cream-column "356 アイスクリーム・シャーベット【円】")
(def chocolate-column "352 チョコレート【円】")
(def ^:private series-columns ["表章項目" "世帯区分" "地域区分"])
(def ^:private expected-series ["金額" "二人以上の世帯（2000年～）" "全国"])
(def ^:private missing-values #{"" "-" "***" "X"})

(defn latest-complete-year [observations]
  (->> observations
       (group-by (fn [{:keys [^YearMonth date]}] (.getYear date)))
       (filter (fn [[_ rows]] (= 12 (count rows))))
       (sort-by key)
       last
       second))

(defn- parse-date [label]
  (if-let [[_ year month] (re-matches #"(\d{4})年(\d{1,2})月" label)]
    (YearMonth/of (parse-long year) (parse-long month))
    (throw (ex-info (str "年月を読み取れません: " label) {:value label}))))

(defn- parse-amount [date amount]
  (when-not (contains? missing-values amount)
    (or (some-> amount (str/replace "," "") parse-long)
        (throw (ex-info (str "支出額を読み取れません: " date) {:date date :value amount})))))

(defn read-observations
  ([path] (read-observations path {:yen ice-cream-column}))
  ([path amount-columns]
   (let [csv-text (str/replace-first (slurp path :encoding "UTF-8") "\ufeff" "")
         [header & rows] (drop-while #(not (some #{month-column} %)) (csv/read-csv csv-text))
         columns (vec header)
         date-index (.indexOf columns month-column)
         series-indexes (mapv #(.indexOf columns %) series-columns)
         amount-indexes (into {} (map (fn [[key label]] [key (.indexOf columns label)])) amount-columns)]
     (when (some neg? (concat [date-index] series-indexes (vals amount-indexes)))
       (throw (ex-info "CSVに必要な家計調査の列がありません。" {:path path})))
     (let [observations
           (into []
                 (keep (fn [row]
                         (when-not (every? str/blank? row)
                           (let [date (parse-date (get row date-index ""))]
                             (when-not (= expected-series (mapv #(get row %) series-indexes))
                               (throw (ex-info (str "対象外の系列が含まれています: " date) {:date date})))
                             (let [amounts (into {} (map (fn [[key index]]
                                                           [key (parse-amount date (get row index))]))
                                                 amount-indexes)]
                               (when (every? some? (vals amounts))
                                 (assoc amounts :date date :month (.getMonthValue date))))))))
                 rows)]
       (when (empty? observations)
         (throw (ex-info "CSVに有効な支出額がありません。" {:path path})))
       (when-not (apply distinct? (map :date observations))
         (throw (ex-info "CSVに同じ年月の支出額が複数あります。" {:path path})))
       (sort-by :date observations)))))
