(ns storage
  (:require [clojure.core :as core]
            [clojure.java.io :as io]
            [clojure.edn :as edn]))

(def data-file "data/transactions.edn")

(def app-db (core/atom {:transactions []
                        :portfolio-state {}}))

(defn persist! []
  (try
    (let [f (io/file data-file)
          parent (.getParentFile f)]
      (when parent
        (.mkdirs parent))
      (spit f (pr-str @app-db)))
    (catch Exception e
      (println "Erro ao salvar DB:" (.getMessage e)))))

(defn load-db! []
  (try
    (let [f (io/file data-file)]
      (when (.exists f)
        (let [content (slurp f)
              parsed (edn/read-string content)]
          (when (map? parsed)
            (reset! app-db parsed)))))
    (catch Exception e
      (println "Erro ao carregar DB:" (.getMessage e)))))

(defn init! []
  (load-db!))

(defn add-transaction [transaction]
  (let [res (core/swap! app-db update :transactions conj transaction)]
    (persist!)
    res))

(defn get-all-transactions []
  (:transactions @app-db))

(defn save-db! [] (persist!))

(defn read-db [] @app-db)