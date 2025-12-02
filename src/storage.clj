(ns storage
  (:require [clojure.core :as core]))

(def app-db (core/atom {:transactions []
                        :portfolio-state {}}))

(defn add-transaction [transaction]
  (core/swap! app-db core/update :transactions core/conj transaction))

(defn get-all-transactions []
  (:transactions @app-db))