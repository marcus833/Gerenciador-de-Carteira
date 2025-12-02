(ns routes
  (:require [compojure.core :refer [defroutes GET POST]]
            [compojure.route :as route]
            [handler :as h]))

(defroutes app-routes
  ;; Consultar os dados de uma ação
  (GET "/api/stock/:ticker" req (h/dados-de-ações req))

  ;; Registrar compra de ações
  (POST "/api/transactions/buy" req (h/transação-de-compra req))

  ;; Registrar venda de ações (Liquidação)
  (POST "/api/transactions/sell" req (h/transação-de-venda req))

  ;; Exibir extrato de transações por período
  ;; Ex: GET /api/extract?start-date=2025-01-01&end-date=2025-12-31
  (GET "/api/extract" req (h/get-extrato req))

  ;; Exibir saldo da carteira
  (GET "/api/balance" [] (h/get-saldo {}))

  (route/not-found "Endpoint não encontrado"))