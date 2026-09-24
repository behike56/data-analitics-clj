(ns statistics.mathematics.basics-test
  (:require [clojure.test :refer [are deftest is testing]]
            [statistics.mathematics.basics :as sut]))

(def ^:private tolerance 1.0e-12)

(defn- approximately-equal?
  [expected actual]
  (< (Math/abs (- expected actual)) tolerance))

(deftest normal-pdf-test
  (testing "標準正規分布の平均における既知の確率密度を返す"
    (is (approximately-equal? 0.3989422804014327
                              (sut/normal-pdf 0 0 1))))

  (testing "平均から等距離の値では同じ確率密度を返す"
    (is (approximately-equal? (sut/normal-pdf -2 0 1)
                              (sut/normal-pdf 2 0 1))))

  (testing "正の有限な標準偏差では有限な非負の確率密度を返す"
    (let [density (sut/normal-pdf 2 2 3)]
      (is (Double/isFinite density))
      (is (not (neg? density)))))

  (testing "正でない、または有限でない標準偏差を拒否する"
    (are [sigma]
         (thrown-with-msg? clojure.lang.ExceptionInfo
                           #"sigma must be a positive finite number"
                           (sut/normal-pdf 0 0 sigma))
      0 Double/NaN
      -1 Double/POSITIVE_INFINITY)))
