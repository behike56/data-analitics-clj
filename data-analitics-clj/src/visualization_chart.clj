(ns visualization-chart
  (:require [scicloj.kindly.v4.kind :as kind]
            [tablecloth.api :as tc]))

(def default-width 520)
(def default-height 320)

(defn dataset-values
  "TableclothのデータセットをVega-Liteで扱える文字列キーの行へ変換する。"
  [dataset]
  (mapv #(update-keys % name)
        (tc/rows dataset :as-maps)))

(defn vega-lite-chart
  "データセットとグラフ固有の設定から、共通設定済みのVega-Liteグラフを作る。"
  [dataset chart-spec]
  (kind/vega-lite
   (merge {:$schema "https://vega.github.io/schema/vega-lite/v5.json"
           :data {:values (dataset-values dataset)}
           :width default-width
           :height default-height}
          chart-spec)))

(defn bar-chart
  "棒グラフ共通のmarkを付与する。軸やtooltipはchart-specの:encodingで指定する。"
  [dataset chart-spec]
  (vega-lite-chart dataset
                   (merge {:mark {:type "bar" :tooltip true}}
                          chart-spec)))

(defn histogram
  "指定した数値フィールドの件数分布を表すヒストグラムを作る。"
  [dataset {:keys [field x-title title]}]
  (bar-chart
   dataset
   {:encoding {:x {:field field
                   :type "quantitative"
                   :bin true
                   :title x-title}
               :y {:aggregate "count"
                   :type "quantitative"
                   :title "件数"}}
    :title title}))
