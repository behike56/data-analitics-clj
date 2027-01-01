SHELL := /bin/sh

.DEFAULT_GOAL := plot

FRUIT_CHARTS := bar line fruit-boxplot pie stacked-bar bubble

.PHONY: plot dual-axis heatmap scatter histogram parallel-coordinates table-lens scatter-matrix fruit-charts $(FRUIT_CHARTS) web

plot:
	clojure -M:plot

dual-axis:
	clojure -M:dual-axis

heatmap:
	clojure -M:heatmap

scatter:
	clojure -M:scatter

histogram:
	clojure -M:histogram

parallel-coordinates:
	clojure -M:parallel-coordinates

table-lens:
	clojure -M:table-lens

scatter-matrix:
	clojure -M:scatter-matrix

fruit-charts:
	clojure -M:fruit-charts

$(FRUIT_CHARTS):
	clojure -M:fruit-charts $@

web:
	clojure -M:web
