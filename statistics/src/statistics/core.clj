(ns statistics.core
  (:require [statistics.mathematics.basics :as basic]))

(def sample_list '(1 2 3 4 5 6 7 8 9 10 11 12 13 14))

(defn -main [& _args]
  (println "平均:" (basic/average sample_list))
  (println "不偏分散:" (basic/unbiased_variance
                    sample_list
                    (count sample_list)
                    (basic/average sample_list)))
  (println "標準偏差(5):" (basic/standard_deviation 5 sample_list (basic/average sample_list)))
  (println "標準偏差(11):" (basic/standard_deviation 11 sample_list (basic/average sample_list)))
  (println "標準正規分布の確率密度(x=0):" (basic/normal-pdf 0 0 1)))
