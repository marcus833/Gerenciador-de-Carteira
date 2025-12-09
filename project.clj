(defproject gerenciador-acoes "0.1.0-SNAPSHOT"
  :description "Gerenciador de Carteira de Ações - Back-end em Clojure"
  :url "http://example.com/FIXME"
  :min-lein-version "2.0.0"
  :dependencies [[org.clojure/clojure "1.11.1"]
                 [ring/ring-core "1.9.5"]
                 [ring/ring-jetty-adapter "1.9.5"]
                 [compojure/compojure "1.7.0"]
                 [cheshire/cheshire "5.11.0"]
                 [clj-http/clj-http "3.12.3"]
                 [ring/ring-defaults "0.3.3"]
                 [seesaw "1.5.0"]]
  :main ^:skip-aot core
  :target-path "target/%s"
  :profiles {:uberjar {:aot :all
                       :jvm-opts ["-Dclojure.compiler.direct-linking=true"]}})
