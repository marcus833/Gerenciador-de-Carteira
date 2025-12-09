(ns core
  (:require [ring.adapter.jetty :as jetty]
            [ring.middleware.defaults :refer [wrap-defaults api-defaults]]
            [routes :as r]))

(def app
  "Aplicação Ring já empacotada com defaults (serve `resources/public` automaticamente)."
  (wrap-defaults r/app-routes api-defaults))

(defn -main []
  (println "🚀 Servidor Clojure Iniciando em http://localhost:3000")
  (try (require 'storage) (catch Exception _))
  (when (resolve 'storage/init!)
    ((resolve 'storage/init!)))
  (jetty/run-jetty app {:port 3000 :join? false}))