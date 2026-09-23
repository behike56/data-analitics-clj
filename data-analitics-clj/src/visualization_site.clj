(ns visualization-site
  (:require [plot]
            [sales-forecast-practice.forecast-plot :as forecast-plot]
            [visualization-page :as page]))

(def charts
  {:sales-by-category plot/sales-by-category-chart
   :product-quantity forecast-plot/product_quantity_bar_chart
   :weekday-average forecast-plot/weekday_avg_quantity_bar_chart
   :quantity-histogram forecast-plot/quantity-sold-histogram
   :sales-amount-histogram forecast-plot/sales-amount-histogram})

(defn -main
  [& _args]
  (println "Rendering visualization pages...")
  (doseq [page page/chart-pages]
    (let [chart (get charts (:id page))]
      (when-not chart
        (throw (ex-info "Chart is not registered."
                        {:page-id (:id page)})))
      (page/render-chart! chart page)))
  (page/render-index!)
  (println "Open target/visualization-site/index.html in a browser."))
