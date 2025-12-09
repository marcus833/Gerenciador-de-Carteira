(ns ui
  (:require [seesaw.core :refer :all]
            [clojure.string :as str]
            [service :as service]
            [storage :as storage]))

(defn show-text [ta v]
  (invoke-later
   (config! ta :text (with-out-str (pr v)))))

(defn fetch-action [ticker ta]
  (future
    (let [res (service/busca-preco-acao ticker)]
      (show-text ta res))))
 
(defn buy-action [ticker qty ta]
  (future
    (let [qtyn (try (Integer/parseInt (str qty)) (catch Exception _ 0))
          res (service/processa-e-registra-transacao ticker qtyn :buy)]
      (show-text ta res))))

(defn sell-action [ticker qty ta]
  (future
    (let [qtyn (try (Integer/parseInt (str qty)) (catch Exception _ 0))
          res (service/processa-e-registra-transacao ticker qtyn :sell)]
      (show-text ta res))))

(defn make-ui []
  (invoke-later
   (do
     (storage/init!)

     (let [
           ticker (text :columns 10)
           fetch-btn (button :text "Buscar")
           fetch-ta (text :multi-line? true :editable? false :wrap-lines? true :rows 6 :columns 60)

           buy-ticker (text :columns 8)
           buy-qty (text :columns 6)
           buy-btn (button :text "Comprar")
           sell-ticker (text :columns 8)
           sell-qty (text :columns 6)
           sell-btn (button :text "Vender")

           tx-ta (text :multi-line? true :editable? false :wrap-lines? true :rows 8 :columns 80)

           panel (vertical-panel :items [
                                         (horizontal-panel :items [(label "Buscar Ticker:") ticker fetch-btn])
                                         (flow-panel :align :left :items [fetch-ta])

                                         (separator)

                                         (horizontal-panel :items [(label "Comprar:") buy-ticker (label "Qty:") buy-qty buy-btn
                                                                    (str "   ") (label "Vender:") sell-ticker (label "Qty:") sell-qty sell-btn])
                                         (flow-panel :align :left :items [tx-ta])])

           f (frame :title "Gerenciador de Carteira - GUI" :content panel :on-close :dispose :width 800 :height 600)]

       (listen fetch-btn :action (fn [_]
                                   (let [t (text ticker)]
                                     (if (str/blank? t)
                                       (show-text fetch-ta {:error "Informe um ticker"})
                                       (fetch-action t fetch-ta)))))

       (listen buy-btn :action (fn [_]
                                 (let [t (text buy-ticker)
                                       q (text buy-qty)]
                                   (if (or (str/blank? t) (str/blank? q))
                                     (show-text tx-ta {:error "Informe ticker e quantity"})
                                     (buy-action t q tx-ta)))))

       (listen sell-btn :action (fn [_]
                                  (let [t (text sell-ticker)
                                        q (text sell-qty)]
                                    (if (or (str/blank? t) (str/blank? q))
                                      (show-text tx-ta {:error "Informe ticker e quantity"})
                                      (sell-action t q tx-ta)))))

       (pack! f)
       (show! f)))))

(defn -main []
  (make-ui))
