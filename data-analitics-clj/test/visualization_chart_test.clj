(ns visualization-chart-test
  (:require [clojure.test :refer [deftest is testing]]
            [tablecloth.api :as tc]
            [visualization-chart :as sut]))

(def sample-dataset
  (tc/dataset {:category ["A" "B"]
               :quantity [10 20]}))

(deftest dataset-values-test
  (testing "列名をVega-Lite向けの文字列キーへ変換する"
    (is (= [{"category" "A" "quantity" 10}
            {"category" "B" "quantity" 20}]
           (sut/dataset-values sample-dataset)))))

(deftest bar-chart-test
  (let [chart (sut/bar-chart
               sample-dataset
               {:encoding {:x {:field "category" :type "nominal"}
                           :y {:field "quantity" :type "quantitative"}}
                :title "数量"})]
    (testing "共通のschema、サイズ、mark、データを設定する"
      (is (= "https://vega.github.io/schema/vega-lite/v5.json"
             (:$schema chart)))
      (is (= {:type "bar" :tooltip true} (:mark chart)))
      (is (= 520 (:width chart)))
      (is (= 320 (:height chart)))
      (is (= [{"category" "A" "quantity" 10}
              {"category" "B" "quantity" 20}]
             (get-in chart [:data :values]))))))

(deftest histogram-test
  (let [chart (sut/histogram sample-dataset
                             {:field "quantity"
                              :x-title "数量"
                              :title "数量の分布"})]
    (testing "数値フィールドをbin化し、件数を集計する"
      (is (= {:field "quantity"
              :type "quantitative"
              :bin true
              :title "数量"}
             (get-in chart [:encoding :x])))
      (is (= {:aggregate "count"
              :type "quantitative"
              :title "件数"}
             (get-in chart [:encoding :y]))))))
