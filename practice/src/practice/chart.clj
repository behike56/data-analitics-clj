(ns practice.chart
  (:require [clojure.java.io :as io])
  (:import [java.awt Color Font Graphics2D]
           [java.awt.geom Line2D$Double]
           [java.awt.image BufferedImage]
           [java.io File]
           [java.nio.file AtomicMoveNotSupportedException CopyOption Files StandardCopyOption]
           [java.nio.file.attribute FileAttribute]
           [javax.imageio ImageIO]))

(def ^:private ink (Color/decode "#19344a"))

(defn draw-text [^Graphics2D graphics ^String label x y {:keys [align color size style]
                                                         :or {align :left color ink size 13 style Font/PLAIN}}]
  (.setFont graphics (Font. Font/SANS_SERIF style size))
  (.setColor graphics color)
  (let [width (.stringWidth (.getFontMetrics graphics) label)
        offset (case align
                 :center (/ width 2.0)
                 :right width
                 :left 0)]
    (.drawString graphics label (float (- x offset)) (float y))))

(defn draw-line [^Graphics2D graphics x1 y1 x2 y2]
  (.draw graphics (Line2D$Double. x1 y1 x2 y2)))

(defn save-png! [^BufferedImage image ^File output]
  (io/make-parents output)
  (let [destination (.toPath (.getAbsoluteFile output))
        temp (Files/createTempFile (.getParent destination) ".plot-" ".png"
                                   (make-array FileAttribute 0))]
    (try
      (when-not (ImageIO/write image "png" (.toFile temp))
        (throw (ex-info "PNGを書き出せません。" {:path (str destination)})))
      (try
        (Files/move temp destination (into-array CopyOption [StandardCopyOption/ATOMIC_MOVE
                                                             StandardCopyOption/REPLACE_EXISTING]))
        (catch AtomicMoveNotSupportedException _
          (Files/move temp destination (into-array CopyOption [StandardCopyOption/REPLACE_EXISTING]))))
      (finally
        (Files/deleteIfExists temp)))))
