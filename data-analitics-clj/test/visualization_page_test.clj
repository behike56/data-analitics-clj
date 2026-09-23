(ns visualization-page-test
  (:require [clojure.test :refer [deftest is testing]]
            [visualization-page :as sut]))

(deftest chart-pages-test
  (testing "トップページから全グラフへのリンクを定義する"
    (is (= 5 (count sut/chart-pages)))
    (is (= #{"charts/sales-by-category/.clay.html"
             "charts/product-quantity/.clay.html"
             "charts/weekday-average/.clay.html"
             "charts/quantity-histogram/.clay.html"
             "charts/sales-amount-histogram/.clay.html"}
           (set (map :href sut/chart-pages)))))
  (testing "各グラフを生成物専用ディレクトリへ出力する"
    (is (= #{"target/visualization-site/charts/sales-by-category"
             "target/visualization-site/charts/product-quantity"
             "target/visualization-site/charts/weekday-average"
             "target/visualization-site/charts/quantity-histogram"
             "target/visualization-site/charts/sales-amount-histogram"}
           (set (map :output-path sut/chart-pages)))))
  (testing "各グラフページにトップページへのリンクを定義する"
    (is (every? #(= "../../index.html" (:home-href %))
                sut/chart-pages))))

(deftest page-by-id-test
  (testing "ページIDに対応するページ定義を返す"
    (is (= "カテゴリー別売上"
           (:title (sut/page-by-id :sales-by-category)))))
  (testing "未定義のページIDにはnilを返す"
    (is (nil? (sut/page-by-id :unknown)))))
