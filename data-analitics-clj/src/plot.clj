(ns plot
  (:require [tablecloth.api :as tc]
            [visualization-chart :as chart]
            [visualization-page :as page]))

(def sales
  (-> "data/sample.csv"
      tc/dataset
      (tc/rename-columns keyword)
      (tc/map-columns :sales_amount
                      [:quantity :unit_price]
                      (fn [quantity unit-price]
                        (* quantity unit-price)))))

(def category-summary
  (-> sales
      (tc/group-by :category)
      (tc/aggregate {:total-sales #(reduce + (:sales_amount %))
                     :total-quantity #(reduce + (:quantity %))})
      (tc/rename-columns {:$group-name :category})
      (tc/order-by [:total-sales] :desc)))

(def sales-by-category-chart
  (chart/bar-chart
   category-summary
   {:encoding {:x {:field "category"
                   :type "nominal"
                   :sort "-y"
                   :title "Category"}
               :y {:field "total-sales"
                   :type "quantitative"
                   :title "Total sales"}
               :color {:field "category"
                       :type "nominal"
                       :legend nil}}
    :title "Sales by category"}))

(defn -main
  [& _args]
  (println "Rendering target/visualization-site with Clay...")
  (page/render-chart! sales-by-category-chart
                      (page/page-by-id :sales-by-category)))
