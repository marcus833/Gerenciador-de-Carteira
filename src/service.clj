(ns service
  (:require [clj-http.client :as client]
            [cheshire.core :as json]
            [storage :as db]))

(defn busca-preco-acao [ticker]
  (println (str "Buscando preço REAL para " ticker " na Brapi..."))
  (try
    (let [url (str "https://brapi.dev/api/quote/" ticker)
          api-key (or (System/getenv "BRAPI_KEY") (System/getenv "BRAPI_API_KEY"))
          opts (if api-key {:query-params {"token" api-key}} {})
          response (client/get url opts)
          data (json/parse-string (:body response) true)
          current-price (get-in data [:results 0 :regularMarketPrice])
          fetched-at (str (java.time.LocalDateTime/now))]
      (if current-price
        (do
          (println (str "Preço REAL encontrado: " current-price))
          {:price current-price :fetched_at fetched-at})
        (do
          (println "Ação não encontrada ou preço indisponível. Usando fallback.")
          nil)))
    (catch Exception e
      (println (str "ERRO DE CONEXÃO ou FORMATO da API Brapi: " (.getMessage e)))
      nil)))


(defn calcula-transacao [quantity price]
  (* quantity price))


(defn cria-mapa-transacao [ticker quantity type price total-value fetched-at]
  (let [today (str (java.time.LocalDate/now))]
    {:date today
     :purchase_date today
     :fetched_at fetched-at
     :ticker ticker
     :type type
     :quantity quantity
     :price price
     :total-value total-value}))

(defn processa-e-registra-transacao [ticker quantity type]
  (let [price-resp (busca-preco-acao ticker)]
    (if (or (nil? price-resp) (nil? (:price price-resp)))
      :price-error
      (let [price (:price price-resp)
            fetched-at (:fetched_at price-resp)
            total-value (calcula-transacao quantity price)
            new-transaction (cria-mapa-transacao ticker quantity type price total-value fetched-at)]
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

(defn calcula-media-ponderada-compra [transactions]
  (let [buys (filter #(= (:type %) :buy) transactions)
        total-qty (reduce (fn [acc t] (+ acc (or (:quantity t) 0))) 0 buys)]
    (when (pos? total-qty)
      (/ (reduce (fn [acc t] (+ acc (* (or (:quantity t) 0) (or (:price t) 0)))) 0 buys)
         total-qty))))

(defn calcula-lucro-por-ticker [ticker]
  (let [all-transactions (db/get-all-transactions)
        transactions (filter #(= (:ticker %) ticker) all-transactions)
        quantity-held (calcula-quantidade-posicao transactions)
        avg-buy (calcula-media-ponderada-compra transactions)
        price-resp (busca-preco-acao ticker)
        current-price (when price-resp (:price price-resp))
        fetched-at (when price-resp (:fetched_at price-resp))]
    (cond
      (nil? current-price) {:ticker ticker :error "price-unavailable"}
      (or (nil? avg-buy) (zero? quantity-held)) {:ticker ticker :quantity quantity-held :profit 0 :fetched_at fetched-at}
      :else (let [profit (* (- current-price avg-buy) quantity-held)]
              {:ticker ticker
               :quantity quantity-held
               :avg_buy avg-buy
               :current_price current-price
               :profit profit
               :fetched_at fetched-at}))))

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
