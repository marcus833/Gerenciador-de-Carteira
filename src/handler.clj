(ns handler
  (:require [cheshire.core :as json]
            [service :as service]))

(defn parse-json-body [req]
  (try
    (-> req :body slurp (json/parse-string true))
    (catch Exception e
      (println "Erro ao parsear JSON:" (.getMessage e))
      nil)))




(defn dados-de-ações [{{:keys [ticker]} :params}]
  (let [price-resp (service/busca-preco-acao ticker)
        price (when price-resp (:price price-resp))
        fetched-at (when price-resp (:fetched_at price-resp))
        data {:ticker ticker, :last-price price, :fetched_at fetched-at, :name (str "Ação " ticker)}]
    {:status 200
     :headers {"Content-Type" "application/json"}
     :body (json/generate-string data)}))

(defn get-lucro-por-ticker [{{:keys [ticker]} :params}]
  (let [res (service/calcula-lucro-por-ticker ticker)]
    {:status 200
     :headers {"Content-Type" "application/json"}
     :body (json/generate-string res)}))

(defn transação-de-compra [req]
  (let [{:keys [ticker quantity]} (parse-json-body req)
        quantity-num (Integer/parseInt (str quantity))
        new-transaction (service/processa-e-registra-transacao ticker quantity-num :buy)]
    {:status 201
     :headers {"Content-Type" "application/json"}
     :body (json/generate-string {:message "Compra registrada!" :transaction new-transaction})}))

(defn transação-de-venda [req]
  (let [{:keys [ticker quantity]} (parse-json-body req)
        quantity-num (Integer/parseInt (str quantity))
        new-transaction (service/processa-e-registra-transacao ticker quantity-num :sell)]
    {:status 201
     :headers {"Content-Type" "application/json"}
     :body (json/generate-string {:message "Venda registrada!" :transaction new-transaction})}))

(defn get-extrato [req]
  (let [{{:keys [start-date end-date]} :query-params} req
        start-dt (or start-date "1900-01-01")
        end-dt (or end-date (str (java.time.LocalDate/now)))
        transactions (service/get-extrato-por-periodo start-dt end-dt)]
    {:status 200
     :headers {"Content-Type" "application/json"}
     :body (json/generate-string transactions)}))

(defn get-saldo [_]
  (let [balance (service/calcula-saldo-carteira)]
    {:status 200
     :headers {"Content-Type" "application/json"}
     :body (json/generate-string balance)}))
