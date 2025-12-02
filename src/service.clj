(ns service
  (:require [clj-http.client :as client]
            [cheshire.core :as json]
            [storage :as db]))

(defn busca-preco-acao [ticker]
  (println (str "Buscando preço REAL para " ticker " na Brapi..."))
  (try
    (let [url (str "https://brapi.dev/api/quote/" ticker)
          response (client/get url) 
          data (json/parse-string (:body response) true)
          current-price (get-in data [:results 0 :regularMarketPrice])] 
      (if current-price
        (do
          (println (str "Preço REAL encontrado: " current-price))
          current-price)
        (do
          (println "Ação não encontrada ou preço indisponível. Usando fallback.")
          nil)))
    (catch Exception e
      (println (str "ERRO DE CONEXÃO ou FORMATO da API Brapi: " (.getMessage e)))
      nil)))


(defn calcula-transacao [quantity price]
  (* quantity price))

(defn cria-mapa-transacao [ticker quantity type price total-value]
  {:date (str (java.time.LocalDate/now))
   :ticker ticker
   :type type
   :quantity quantity
   :price price
   :total-value total-value})

(defn processa-e-registra-transacao [ticker quantity type]
  (let [price (busca-preco-acao ticker)]
    (if (nil? price)
      :price-error
      (let [total-value (calcula-transacao quantity price)
            new-transaction (cria-mapa-transacao ticker quantity type price total-value)]
        (db/add-transaction new-transaction)
        new-transaction))))


(defn get-todas-transacoes-service [] 
  (db/get-all-transactions))

(defn- calcula-quantidade-posicao [transactions]
  (reduce
   (fn [total transaction]
     (let [quantity (:quantity transaction)
           type (:type transaction)]
       (if (= type :buy)
         (+ total quantity)
         (- total quantity))))
   0
   transactions))

(defn calcula-saldo-carteira []
  (let [all-transactions (db/get-all-transactions)
        transactions-by-ticker (group-by :ticker all-transactions)
        balance-map (into {}
                          (map
                           (fn [[ticker transactions]]
                             (let [total-quantity (calcula-quantidade-posicao transactions)]
                               [ticker total-quantity]))
                           transactions-by-ticker))]
    (dissoc balance-map nil)))

(defn get-extrato-por-periodo [start-date end-date]
  (let [all-transactions (db/get-all-transactions)
        start-dt (java.time.LocalDate/parse start-date)
        end-dt (java.time.LocalDate/parse end-date)
        filtra-intervalo (fn [transaction]
                           (let [trans-dt (java.time.LocalDate/parse (:date transaction))]
                             (and
                              (or (= trans-dt start-dt) (.isAfter trans-dt start-dt))
                              (or (= trans-dt end-dt) (.isBefore trans-dt end-dt)))))]
    (filter filtra-intervalo all-transactions)))
