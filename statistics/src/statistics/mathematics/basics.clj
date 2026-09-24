(ns statistics.mathematics.basics)

(defn average
  [all_data]
  (double
   (/ (reduce + 0 all_data) (count all_data))))

(defn square
  [x]
  (* x x))

(defn sum-of-squared-deviations
  "偏差平方和"
  [all-data mean]
  (reduce + 0
          (map #(square (- % mean))
               all-data)))

(defn unbiased_variance
  "不偏分散"
  [all_data number_of_data average_n]
  (/
   (sum-of-squared-deviations all_data average_n)
   (double (- number_of_data 1))))

(defn standard_deviation
  "標準偏差"
  [number_of_data all_data mean]
  (Math/sqrt (/ (sum-of-squared-deviations all_data mean) number_of_data)))

(defn- normal-exponential-term [x mu sigma]
  (Math/exp
   (- (/ (Math/pow (- x mu) 2)
         (* 2.0 sigma sigma)))))

(defn- normalization-coefficient [sigma]
  (/ 1.0
     (* sigma
        (Math/sqrt (* 2.0 Math/PI)))))

(defn normal-pdf
  "平均 mu、標準偏差 sigma の正規分布について、x における確率密度を返す。
  sigma は正の有限値でなければならない。"
  [x mu sigma]
  (when-not (and (number? sigma)
                 (Double/isFinite (double sigma))
                 (pos? sigma))
    (throw (ex-info "sigma must be a positive finite number"
                    {:sigma sigma})))
  (let [coefficient      (normalization-coefficient sigma)
        exponential-term (normal-exponential-term x mu sigma)]
    (* coefficient exponential-term)))
