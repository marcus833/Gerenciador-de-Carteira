(ns core
  (:require [ring.adapter.jetty :as jetty]
            [routes :as r]))

(defn -main []
  (println "🚀 Servidor Clojure Iniciando em http://localhost:3000/api")
  (jetty/run-jetty r/app-routes {:port 3000 :join? false}))