(ns practice.web
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [practice.employment-dual-axis :as employment]
            [practice.fruit-charts :as fruit]
            [practice.monthly-boxplot :as household]
            [practice.monthly-heatmap :as household-heatmap]
            [practice.monthly-histogram :as household-histogram]
            [practice.monthly-parallel-coordinates :as household-parallel]
            [practice.monthly-scatter :as household-scatter]
            [practice.monthly-scatter-matrix :as household-matrix]
            [practice.monthly-table-lens :as household-lens])
  (:import [clojure.lang ExceptionInfo]
           [com.sun.net.httpserver HttpExchange HttpHandler HttpServer]
           [java.awt.image BufferedImage]
           [java.io ByteArrayOutputStream IOException]
           [java.net InetSocketAddress]
           [java.time DateTimeException]
           [java.util Base64]
           [javax.imageio ImageIO]
           [org.apache.poi EmptyFileException UnsupportedFileFormatException]
           [org.apache.poi.ooxml POIXMLException]))

(def ^:private html-type "text/html; charset=UTF-8")
(def ^:private text-type "text/plain; charset=UTF-8")

(def ^:private boxplot
  {:render household/render-plot
   :title "家計調査の箱ひげ図"
   :label "月ごとの支出額"
   :alt "アイスクリーム・シャーベットの月別支出の箱ひげ図。全国の二人以上の世帯、"
   :count-unit "件"
   :file-type "CSV"
   :path "/"
   :fragment-path "/chart"})

(def ^:private dual-axis
  {:render employment/render-plot
   :title "労働力調査の二重軸グラフ"
   :label "全国の就業者数と完全失業率"
   :alt "全国の就業者数（左軸・万人）と完全失業率（右軸・%）。月次、男女計、季節調整値、"
   :count-unit "か月"
   :file-type "Excel"
   :path "/dual-axis"
   :fragment-path "/dual-axis/chart"})

(def ^:private heatmap
  {:render household-heatmap/render-plot
   :title "家計調査のヒートマップ"
   :label "年・月ごとの支出額"
   :alt "アイスクリーム・シャーベットの月間支出。縦は年、横は月、色が濃いほど支出額が大きい。全国の二人以上の世帯、"
   :count-unit "か月"
   :file-type "CSV"
   :path "/heatmap"
   :fragment-path "/heatmap/chart"})

(def ^:private scatter
  {:render household-scatter/render-plot
   :title "家計調査の散布図"
   :label "アイスクリーム・シャーベットとチョコレートの月間支出"
   :alt "横軸はアイスクリーム・シャーベット、縦軸はチョコレートの支出額。1点は同じ月。全国の二人以上の世帯、"
   :count-unit "か月"
   :file-type "CSV"
   :path "/scatter"
   :fragment-path "/scatter/chart"})

(def ^:private histogram
  {:render household-histogram/render-plot
   :title "家計調査のヒストグラム"
   :label "チョコレートの月間支出の分布"
   :alt "横軸は1世帯当たりのチョコレートの支出額、縦軸は各金額帯の月数。全国の二人以上の世帯、"
   :count-unit "か月"
   :file-type "CSV"
   :path "/histogram"
   :fragment-path "/histogram/chart"})

(def ^:private parallel-coordinates
  {:render household-parallel/render-plot
   :title "家計調査の平行座標"
   :label "5品目の月間支出を比較する平行座標"
   :alt "5品目の支出額にそれぞれ縦軸があり、同じ月の金額を1本の線で結んだ図。全国の二人以上の世帯、"
   :count-unit "か月"
   :file-type "CSV"
   :path "/parallel-coordinates"
   :fragment-path "/parallel-coordinates/chart"})

(def ^:private table-lens
  {:render-html household-lens/render-html
   :title "家計調査のテーブルレンズ"
   :label "4品目の月間支出を比較するテーブルレンズ"
   :file-type "CSV"
   :path "/table-lens"
   :fragment-path "/table-lens/chart"
   :live "off"
   :reload-attributes " hx-include=\"#chart\" hx-sync=\"#chart:replace\" hx-vals='{\"reload\":\"1\"}'"})

(def ^:private scatter-matrix
  {:render household-matrix/render-plot
   :title "家計調査の散布図行列"
   :label "4品目の月間支出を比較する散布図行列"
   :alt "アイスクリーム・シャーベット、すいか、チョコレート、いちごの月次支出。列が横軸、行が縦軸、対角はヒストグラム。全国の二人以上の世帯、"
   :count-unit "か月"
   :file-type "CSV"
   :path "/scatter-matrix"
   :fragment-path "/scatter-matrix/chart"})

(def ^:private fruit-charts
  (mapv (fn [[id name label alt]]
          (let [path (str "/" id)]
            {:render (partial fruit/render-plot id)
             :title (str "生鮮果物の" name)
             :nav-label (if (= id "fruit-boxplot") "果物の箱ひげ図" name)
             :label label
             :alt (str alt "。全国の二人以上の世帯、")
             :count-unit "か月"
             :file-type "CSV"
             :path path
             :fragment-path (str path "/chart")}))
        [["bar" "棒グラフ" "果物5品目の年間支出" "果物5品目の年間支出を金額の大きい順に並べた棒グラフ"]
         ["line" "折れ線グラフ" "いちごとすいかの月間支出" "いちごとすいかの月間支出を年月順に結んだ折れ線グラフ"]
         ["fruit-boxplot" "箱ひげ図" "果物5品目の月間支出の分布" "果物5品目の月間支出の中央値、四分位数、外れ値を比較する箱ひげ図"]
         ["pie" "円グラフ" "生鮮果物の年間支出の構成" "生鮮果物の年間支出に占める5品目とその他の割合を示す円グラフ"]
         ["stacked-bar" "積み上げ縦棒グラフ" "生鮮果物の月間支出と内訳" "月ごとの生鮮果物支出の合計と品目別内訳を示す積み上げ縦棒グラフ"]
         ["bubble" "バブルチャート" "すいか・いちご・みかんの月間支出" "横軸はすいか、縦軸はいちご、円の面積はみかんの支出額"]]))

(def ^:private charts
  (into [boxplot dual-axis heatmap scatter histogram parallel-coordinates table-lens scatter-matrix]
        fruit-charts))

(defn- chart-fragment [{:keys [render render-html alt count-unit file-type]} input refreshed? query]
  (try
    (if render-html
      (render-html input query)
      (let [{:keys [^BufferedImage image count]} (render input)
            png (ByteArrayOutputStream.)]
        (ImageIO/write image "png" png)
        (str "<img src=\"data:image/png;base64,"
             (.encodeToString (Base64/getEncoder) (.toByteArray png))
             "\" width=\"" (.getWidth image) "\" height=\"" (.getHeight image)
             "\" alt=\"" alt count count-unit "。\">"
             (when refreshed?
               (str "<figcaption>" file-type "を再読み込みしました。</figcaption>")))))
    (catch Exception e
      (when-not (or (instance? IOException e)
                    (instance? ExceptionInfo e)
                    (instance? DateTimeException e)
                    (instance? EmptyFileException e)
                    (instance? UnsupportedFileFormatException e)
                    (instance? POIXMLException e))
        (throw e))
      (binding [*out* *err*]
        (println (str file-type "の読み込みに失敗しました。") (ex-message e)))
      (str "<p class=\"error\" role=\"alert\">" file-type
           "を読み込めませんでした。ファイルを確認して、もう一度更新してください。</p>"))))

(defn- chart-page [page {:keys [path] :as chart} input query]
  (let [links (for [{destination :path :keys [title nav-label]} charts]
                (str "<a href=\"" destination "\""
                     (when (= path destination) " aria-current=\"page\"")
                     ">" (or nav-label title) "</a>"))
        values (assoc (merge {:live "polite" :reload-attributes ""} chart)
                      :content (chart-fragment chart input false query)
                      :navigation (str/join "\n      " links))]
    (str/replace page #"\{\{([a-z-]+)\}\}" (fn [[_ name]] (get values (keyword name))))))

(defn- respond [^HttpExchange exchange status content-type ^String body]
  (let [bytes (.getBytes body "UTF-8")
        headers (.getResponseHeaders exchange)]
    (.set headers "Content-Type" content-type)
    (.set headers "Cache-Control" "no-store")
    (.sendResponseHeaders exchange status (alength bytes))
    (with-open [output (.getResponseBody exchange)]
      (.write output bytes))))

(defn- handler [inputs page htmx]
  (let [routes (into {}
                     (for [[chart input] (map vector charts inputs)
                           [path fragment?] [[(:path chart) false] [(:fragment-path chart) true]]]
                       [path {:chart chart :input input :fragment? fragment?}]))]
    (reify HttpHandler
      (handle [_ exchange]
        (with-open [request exchange]
          (if (= "GET" (.getRequestMethod request))
            (let [uri (.getRequestURI request)
                  path (.getRawPath uri)
                  query (.getRawQuery uri)]
              (if-let [{:keys [chart input fragment?]} (get routes path)]
                (respond request 200 html-type (if fragment?
                                                 (chart-fragment chart input true query)
                                                 (chart-page page chart input query)))
                (case path
                  "/htmx.min.js" (respond request 200 "text/javascript; charset=UTF-8" htmx)
                  (respond request 404 text-type "ページが見つかりません。"))))
            (do
              (.set (.getResponseHeaders request) "Allow" "GET")
              (respond request 405 text-type "GETでアクセスしてください。"))))))))

(defn -main [& args]
  (let [[csv-input port-arg excel-input heatmap-input scatter-input histogram-input
         parallel-input lens-input matrix-input fruit-input] args
        port (if-let [configured-port (or port-arg (System/getenv "PRACTICE_WEB_PORT"))]
               (parse-long configured-port)
               8080)]
    (when-not (and (<= (count args) 10) port (<= 0 port 65535))
      (throw (ex-info "使用方法は clojure -M:web [箱ひげ図.csv [ポート [二重軸.xlsx [ヒートマップ.csv [散布図.csv [ヒストグラム.csv [平行座標.csv [テーブルレンズ.csv [散布図行列.csv [果物6図.csv]]]]]]]]]] です。"
                      {:args args})))
    (let [page (slurp (io/resource "index.html") :encoding "UTF-8")
          htmx (slurp (io/resource "vendor/htmx-2.0.11.min.js") :encoding "UTF-8")
          server (HttpServer/create (InetSocketAddress. "127.0.0.1" port) 0)
          inputs (into [csv-input excel-input heatmap-input scatter-input histogram-input
                        parallel-input lens-input matrix-input]
                       (repeat (count fruit-charts) fruit-input))]
      (.createContext server "/" (handler inputs page htmx))
      (.start server)
      (println (str "http://127.0.0.1:" (.getPort (.getAddress server)) "/")))))
