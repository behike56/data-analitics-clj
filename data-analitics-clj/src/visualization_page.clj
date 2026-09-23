(ns visualization-page
  (:require [clojure.java.io :as io]
            [scicloj.clay.v2.api :as clay]
            [scicloj.kindly.v4.kind :as kind]))

(def visualization-output-root "target/visualization-site")
(def charts-output-root (str visualization-output-root "/charts"))

(def chart-pages
  [{:id :sales-by-category
    :title "カテゴリー別売上"
    :description "商品カテゴリーごとの売上合計を比較します。"
    :href "charts/sales-by-category/.clay.html"
    :output-path (str charts-output-root "/sales-by-category")
    :home-href "../../index.html"}
   {:id :product-quantity
    :title "商品別の合計販売数量"
    :description "商品ごとの販売数量と売上を確認します。"
    :href "charts/product-quantity/.clay.html"
    :output-path (str charts-output-root "/product-quantity")
    :home-href "../../index.html"}
   {:id :weekday-average
    :title "曜日別の平均販売数量"
    :description "曜日ごとの平均販売数量と合計販売数量を確認します。"
    :href "charts/weekday-average/.clay.html"
    :output-path (str charts-output-root "/weekday-average")
    :home-href "../../index.html"}
   {:id :quantity-histogram
    :title "販売数量の分布"
    :description "1取引あたりの販売数量の分布を確認します。"
    :href "charts/quantity-histogram/.clay.html"
    :output-path (str charts-output-root "/quantity-histogram")
    :home-href "../../index.html"}
   {:id :sales-amount-histogram
    :title "売上金額の分布"
    :description "1取引あたりの売上金額の分布を確認します。"
    :href "charts/sales-amount-histogram/.clay.html"
    :output-path (str charts-output-root "/sales-amount-histogram")
    :home-href "../../index.html"}])

(defn page-by-id
  [page-id]
  (some #(when (= page-id (:id %)) %) chart-pages))

(defn index-page
  []
  (kind/hiccup
   [:main {:style {:max-width "960px"
                   :margin "0 auto"
                   :padding "48px 20px"}}
    [:header {:style {:margin-bottom "32px"}}
     [:p {:style {:color "#52606d"
                  :font-weight "600"
                  :letter-spacing "0.08em"
                  :margin-bottom "8px"}}
      "DATA ANALYTICS"]
     [:h1 {:style {:font-weight "700"
                   :margin-bottom "12px"}}
      "データ可視化"]
     [:p {:style {:color "#52606d"
                  :font-size "1.1rem"
                  :max-width "680px"}}
      "確認したいグラフを選択してください。各ページでは、グラフにマウスを重ねると詳細な値を確認できます。"]]
    [:section {:aria-label "グラフ一覧"
               :style {:display "grid"
                       :grid-template-columns "repeat(auto-fit, minmax(260px, 1fr))"
                       :gap "16px"}}
     (for [{:keys [title description href]} chart-pages]
       [:a {:href href
            :style {:display "block"
                    :height "100%"
                    :padding "22px"
                    :border "1px solid #d9e2ec"
                    :border-radius "12px"
                    :background "#ffffff"
                    :color "#102a43"
                    :text-decoration "none"
                    :box-shadow "0 4px 12px rgba(16, 42, 67, 0.08)"}}
        [:h2 {:style {:font-size "1.2rem"
                      :font-weight "700"
                      :margin-bottom "8px"}}
         title]
        [:p {:style {:color "#52606d"
                     :margin-bottom "16px"}}
         description]
        [:span {:style {:color "#1565c0"
                        :font-weight "600"}}
         "グラフを開く →"]])]]))

(defn chart-page
  [chart {:keys [title description home-href]}]
  (kind/hiccup
   [:main {:style {:max-width "960px"
                   :margin "0 auto"
                   :padding "32px 20px"}}
    [:nav {:aria-label "ページナビゲーション"
           :style {:margin-bottom "24px"}}
     [:a {:href home-href
          :style {:color "#1565c0"
                  :font-weight "600"
                  :text-decoration "none"}}
      "← グラフ一覧へ戻る"]]
    [:header {:style {:margin-bottom "24px"}}
     [:h1 {:style {:font-weight "700"
                   :margin-bottom "8px"}}
      title]
     [:p {:style {:color "#52606d"}}
      description]]
    chart]))

(defn render-chart!
  [chart {:keys [output-path title] :as page}]
  (clay/make! {:single-value (chart-page chart page)
               :base-target-path output-path
               :title title
               :show false
               :browse false}))

(defn render-index!
  []
  (let [temporary-directory (io/file visualization-output-root ".index-page")
        clay-output (io/file temporary-directory ".clay.html")
        index-output (io/file visualization-output-root "index.html")]
    (clay/make! {:single-value (index-page)
                 :base-target-path (.getPath temporary-directory)
                 :title "データ可視化"
                 :show false
                 :browse false})
    (io/copy clay-output index-output)
    (io/delete-file clay-output)
    (io/delete-file temporary-directory)
    index-output))
