(ns visualization-page-test
  (:require [clojure.test :refer [deftest is testing]]
            [visualization-page :as sut]))

(deftest chart-pages-test
  (testing "トップページから全グラフへのリンクを定義する"
    (is (= 5 (count sut/chart-pages)))
    (is (= #{".clay.html"
             "product_quantity_bar_chart.html/.clay.html"
             "weekday_avg_quantity_bar_chart.html/.clay.html"
             "quantity-sold-histogram.html/.clay.html"
             "sales-amount-histogram.html/.clay.html"}
           (set (map :href sut/chart-pages)))))
  (testing "各グラフページにトップページへのリンクを定義する"
    (is (every? :home-href sut/chart-pages))))

(deftest page-by-id-test
  (testing "ページIDに対応するページ定義を返す"
    (is (= "カテゴリー別売上"
           (:title (sut/page-by-id :sales-by-category)))))
  (testing "未定義のページIDにはnilを返す"
    (is (nil? (sut/page-by-id :unknown)))))
