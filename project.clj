(defproject gerenciador-acoes "0.1.0-SNAPSHOT"
  :description "Gerenciador de Carteira de Ações - Back-end em Clojure"
  :url "http://example.com/FIXME"
  :min-lein-version "2.0.0"
  :dependencies [[org.clojure/clojure "1.11.1"]
                 ;; Servidor HTTP (Jetty)
                 [ring/ring-core "1.9.5"]
                 [ring/ring-jetty-adapter "1.9.5"]
                 ;; Roteamento HTTP (Rotas/Endpoints)
                 [compojure/compojure "1.7.0"]
                 ;; Processamento de JSON
                 [cheshire/cheshire "5.11.0"]
                 ;; Cliente HTTP para APIs Externas (Ex: buscar preço da ação)
                 [clj-http/clj-http "3.12.3"]]
  :main ^:skip-aot core
  :target-path "target/%s"
  :profiles {:uberjar {:aot :all
                       :jvm-opts ["-Dclojure.compiler.direct-linking=true"]}})