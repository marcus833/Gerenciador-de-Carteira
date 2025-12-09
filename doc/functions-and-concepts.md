**Functions and Concepts — Documentação do Projeto

Este arquivo descreve cada função principal do projeto, o que ela faz, como foi aplicada a ideia dos capítulos do livro (princípios de design, separação de responsabilidades, testes, persistência etc.) e os pontos do código onde a função foi necessária.

**Local:** `doc/functions-and-concepts.md`

**Visão Geral do Projeto**
- **Objetivo:** gerenciar uma carteira de ações simples: buscar preços via BRAPI, registrar compras/vendas, persistir transações, expor endpoints HTTP e oferecer uma GUI mínima.
- **Arquitetura:** separação por camadas: `service` (lógica de negócio), `storage` (persistência + estado), `handler/routes/core` (HTTP), `ui` (desktop GUI). Isso segue o princípio de "separação de responsabilidades" do livro.

**Arquivo: `src/service.clj`**
- **`busca-preco-acao`**:
  - O que faz: consulta a BRAPI para obter preço atual de um ticker; retorna mapa `{:price <num> :fetched_at <timestamp>}` ou `nil` em erros.
  - Entradas/Saídas: `ticker` (string) → mapa ou `nil`.
  - Conceitos do livro aplicados: encapsula I/O externo (consulta HTTP) em camada de serviço; trata erros com `try/catch` e logs, mantendo o resto da aplicação independente do detalhe da API.
  - Onde era necessário: usado em operações de registro (obter preço na hora da compra) e em relatórios (calcular valor de mercado atual).

- **`calcula-transacao`**:
  - O que faz: multiplica `quantity * price`.
  - Puro e testável: função pura, fácil de testar (boa prática do livro: separar lógica pura de E/S).

- **`cria-mapa-transacao`**:
  - O que faz: constrói o mapa de transação com `:date`, `:purchase_date`, `:fetched_at`, `:ticker`, `:type`, `:quantity`, `:price`, `:total-value`.
  - Conceito: centraliza o formato do domínio (modelo de transação), facilitando evolução e testes.

- **`processa-e-registra-transacao`**:
  - O que faz: coordena `busca-preco-acao`, calcula total, cria a transação e delega para `storage/add-transaction`.
  - Padrão aplicado: "orquestrador" de operações (composição de funções puras e efeitos), mantendo a persistência isolada em `storage`.
  - Por que necessário: implementa o fluxo de negócio "comprar/vender"; ponto de integração entre E/S (BRAPI), lógica de negócio e persistência.

- **`get-todas-transacoes-service`**:
  - O que faz: passthrough para `db/get-all-transactions` (camada de serviço como adaptador).
  - Conceito: seam para injeção/mocking em testes.

- **`calcula-media-ponderada-compra`** / **`calcula-quantidade-posicao`**:
  - O que fazem: agregações sobre transações para calcular média do custo de compra e quantidade em carteira.
  - Padrão: funções puras e determinísticas — fáceis de testar isoladamente (bom design por testabilidade).

- **`calcula-lucro-por-ticker`**:
  - O que faz: agrupa transações por ticker, calcula quantidade detida, média de compra e busca preço atual para calcular lucro não realizado.
  - Conceito: demonstra composição de funções puras com I/O (busca-preco-acao). Retorna estrutura que handler pode serializar.

- **`calcula-saldo-carteira`**:
  - O que faz: retorna mapa ticker → quantidade atual.
  - Uso: endpoint de saldo / UI para saber posições.

- **`calcula-valor-carteira`** (quando presente):
  - O que faz: para cada ticker calcula `quantity`, `avg_buy`, `current_price` (via `busca-preco-acao`), `market_value`, `cost_basis`, `profit`; devolve totais agregados.
  - Conceito: exemplo de relatório composto, combina agregação local com consultas a serviços externos.

- **`get-extrato-por-periodo`**:
  - O que faz: filtra transações entre `start-date` e `end-date` (strings no formato ISO `YYYY-MM-DD`).
  - Observação: deve tratar `nil`/format errors para robustez; o livro recomenda validar entradas antes de parsear datas.

**Arquivo: `src/storage.clj`**
- **`app-db`** (atom):
  - O que faz: estado em memória do aplicativo — contém `:transactions` e `:portfolio-state`.
  - Conceito do livro: uso de estado controlado (atom) para armazenar dados mutáveis localmente, tornando os efeitos explícitos.

- **`persist!` / `load-db!` / `init!`**:
  - O que fazem: serializam e desserializam `app-db` em `data/transactions.edn` usando EDN.
  - Conceitos: persistência simples baseada em arquivos (exercício comum para aprender I/O e serialização). Mantém o app idempotente entre reinícios.
  - Ponto necessário: garantir que transações sobrevivam reinícios; usado no `-main` e na UI para carregar dados.

- **`add-transaction`**:
  - O que faz: atualiza o `app-db` atomicamente e chama `persist!`.
  - Observação: chama `swap!` para manter atomicidade; grava no disco imediatamente para durabilidade. O livro discute trade-offs entre performance e durabilidade (cada operação persiste imediatamente — simples e seguro, porém pouco eficiente em grande escala).

**Arquivo: `src/handler.clj`**
- **`parse-json-body`**:
  - O que faz: lê `req` e parseia o corpo JSON para mapa Clojure.
  - Segurança: trata falhas de parse com `try/catch`.

- **`dados-de-ações`** / **`get-lucro-por-ticker`** / **`transação-de-compra`** / **`transação-de-venda`** / **`get-extrato`** / **`get-saldo`**:
  - O que fazem: adaptadores HTTP que transformam request/response para as funções de `service`.
  - Conceito: handlers devem ser finos — orquestram parsing de entrada e serialização de saída, delegando lógica pesada ao `service`.
  - Observação prática: `get-extrato` aplica defaults (`1900-01-01`, hoje) quando parâmetros ausentes — exemplo de defesa contra entradas faltantes.

**Arquivo: `src/routes.clj`**
- Define rotas Compojure que mapeiam endpoints HTTP para handlers.
- Conceito do livro: roteamento como camada de entrega; mantemos a lógica fora das rotas.

**Arquivo: `src/core.clj`**
- *`app`* com `wrap-defaults` / `api-defaults`:
  - O que faz: aplica middleware padrão para a app Ring. Usamos `api-defaults` para que ferramentas como Insomnia não falhem com anti-forgery.
  - Conceito: middleware compõe responsabilidades transversais (CORS, parsing, anti-forgery). Separar defaults para API vs site é boa prática.
- **`-main`**: inicializa storage e inicia Jetty. Exemplo de bootstrap do app.

**Arquivo: `src/ui.clj`**
- Implementa GUI com Seesaw (Swing wrapper).
- Componentes e funções:
  - `make-ui`: cria janela, campos (buscar, comprar, vender) e área de resultados.
  - `fetch-action`, `buy-action`, `sell-action`: funções que disparam futures para não bloquear UI; atualizam área de resultado via `invoke-later`.
  - Conceitos aplicados: distinção entre thread UI (invoke-later) e trabalho de I/O (futures) — importante para manter UI responsiva. Separação de responsabilidades: UI chama `service`.

**Conceitos do livro aplicados ao longo do projeto**
- **Separação de responsabilidades (SoC)**: `service` para lógica, `storage` para persistência, `handler/routes` para HTTP, `ui` para interface. Isso facilita testes e evolução.
- **Funções puras vs. efeitos**: cálculos e agregações são funções puras (testáveis); I/O (HTTP, disco) localizados em funções separadas (`busca-preco-acao`, `persist!`).
- **Testabilidade**: ao manter lógica pura isolada, tornamos possível escrever testes unitários. O projeto já tem testes para funções puras.
- **Tratamento de erros e robustez**: `try/catch` em pontos de E/S para evitar falhas globais; handlers retornam respostas JSON apropriadas.
- **Estado controlado**: uso de `atom` com `swap!` para alterações atômicas; persistência com EDN para durabilidade mínima.
- **Concisão e simplicidade**: escolhas deliberadas (EDN, arquivo local) mantêm o projeto simples para aprendizado, como prescreve o livro ao construir protótipos.
- **UI Responsiva**: uso de `future` + `invoke-later` para não bloquear a thread Swing.

**Pontos onde as escolhas foram necessárias no trabalho**
- Persistência imediata em `add-transaction`: necessária para que compras/vendas não se percam quando o app for fechado; trade-off com latência de I/O.
- `calcula-valor-carteira`: exigência funcional do usuário (mostrar valor atual e lucro) — combinou agregação local com chamadas a BRAPI.
- `api-defaults` no `core`: requisito prático para testar endpoints com Insomnia sem lidar com tokens anti-forgery.
- Normalização de tickers e logging: necessário para depurar casos em que a BRAPI não retorna preço (tickers inválidos / formato diferente).
- `config.edn` (opção de configuração em arquivo): seguindo conveniência do usuário (prefere arquivo ao invés de variável de ambiente).

**Melhorias recomendadas (próximos passos)**
- Retirar `config.edn` do controle de versão (`.gitignore`) para não vazar chaves.
- Tornar `busca-preco-acao` tolerante e com retry/backoff; implementar cache para evitar múltiplas chamadas ao mesmo ticker na mesma requisição (ou paralelizar buscas com limites).
- Adicionar testes para handlers (integração leve) e mocks para `busca-preco-acao` em testes de serviço.
- Fazer parsing de entrada mais robusto em `get-extrato-por-periodo` (aceitar `nil`, formatos diferentes ou defaults explícitos).
- Extrair interface de persistência para permitir trocar EDN por DB sem alterar `service`.

**Como usar este documento**
- Referência rápida para entender responsabilidades de cada função.
- Guia para futuros desenvolvimentos: onde adicionar caching, testes e melhorias de resiliência.
- Checklist de segurança/produção: mover chave para variáveis de ambiente, remover `config.edn` do VCS, proteger endpoints se expostos publicamente.

---

Se quiser, eu atualizo este documento para incluir exemplos de chamadas (cURL/Insomnia), snippets de teste unitário para cada função pura, e trechos de configuração (`.gitignore`, `README`). Quer que eu adicione um exemplo de teste unitário para `calcula-media-ponderada-compra` e `calcula-valor-carteira` agora?