

# KPIS




## KPIS do Processo



| Objetivo                                                 | Pergunta                                                | KPI   | Métrica                          | Fórmula                                                       | Fonte                       | Periodicidade      |
| -------------------------------------------------------- | ------------------------------------------------------- | ----- | -------------------------------- | ------------------------------------------------------------- | --------------------------- | ------------------ |
| Garantir a previsibilidade das entregas de cada sprint   | A equipe entrega o que planeja em cada sprint?          | KPI 1 | Taxa de cumprimento do planejado | (itens Feitos ÷ itens planejados na sprint) × 100             |                             | Fim de cada sprint |
| Garantir a previsibilidade das entregas de cada sprint   | O MVP está cobrindo os requisitos essenciais?           | KPI 2 | Cobertura dos requisitos Must    | (Must aceitos pelo PO ÷ total de Must) × 100                  | [[Documentação do Projeto]] | Fim de cada sprint |
| Garantir a qualidade do incremento entregue              | Os testes estão passando?                               | KPI 3 | Taxa de aprovação nos testes     | (casos de teste aprovados ÷ casos executados) × 100           | [[Documentação do Projeto]] | Fim de cada sprint |
| Garantir a qualidade do incremento entregue              | Quantos defeitos aparecem em relação ao que é entregue? | KPI 4 | Defeitos por item entregue       | defeitos registrados na sprint ÷ itens entregues              |                             | Fim de cada sprint |
| Manter o escopo sob controle                             | Os requisitos mudam muito ao longo do projeto?          | KPI 5 | Volatilidade dos requisitos      | (mudanças registradas ÷ total de requisitos) × 100, acumulado |                             | Fim de cada sprint |
| Verificar a aplicação das práticas do modelo de processo | O pair programming está realmente sendo praticado?      | KPI 6 | Itens desenvolvidos em dupla     | (itens Feitos em dupla ÷ itens Feitos) × 100                  |                             | Fim de cada sprint |



## KPIS do Produto




| Objetivo                                              | Pergunta                                                | KPI   | Métrica                                  | Fórmula                                                                                    | Fonte                                                           | Periodicidade |
| ----------------------------------------------------- | ------------------------------------------------------- | ----- | ---------------------------------------- | ------------------------------------------------------------------------------------------ | --------------------------------------------------------------- | ------------- |
| Reduzir o desperdício de alimentos por vencimento     | Quanto do que a ONG recebe acaba descartado por vencer? | KPI 1 | Taxa de perda por vencimento             | (lotes descartados com motivo "vencido" ÷ lotes recebidos no período) × 100                | `lotes.csv`, `descartes.csv`, `itens_descarte.csv`              | Mensal        |
| Reduzir o desperdício de alimentos por vencimento     | Quanto do estoque atual está em risco de vencer?        | KPI 2 | Estoque em risco                         | (lotes com saldo que vencem em até 15 dias ÷ lotes com saldo) × 100                        | `lotes.csv` (TelaEstoque, linhas amarelas)                      | Semanal       |
| Garantir que a distribuição siga critério             | As saídas estão respeitando o FEFO?                     | KPI 3 | Aderência ao FEFO                        | (saídas em que os lotes baixados eram os de validade mais próxima ÷ total de saídas) × 100 | `itens_distribuicao.csv`, `lotes.csv`                           | Mensal        |
| Garantir a confiabilidade das informações do estoque  | O saldo do sistema bate com o que existe fisicamente?   | KPI 4 | Acuracidade do estoque                   | (produtos com saldo do sistema igual à contagem física ÷ produtos conferidos) × 100        | Contagem física × TelaEstoque                                   | Mensal        |
| Garantir que o sistema seja fácil para os voluntários | Um voluntário consegue usar o sistema sem ajuda?        | KPI 5 | Taxa de sucesso em tarefas               | (tarefas concluídas sem ajuda ÷ tarefas propostas no teste) × 100                          | Teste de usabilidade com usuários (cadastrar, doar, distribuir) | A cada versão |
| Garantir um desempenho adequado nas consultas         | O sistema responde rápido mesmo com muitos registros?   | KPI 6 | Tempo de resposta da consulta de estoque | tempo (em segundos) para carregar a TelaEstoque com um volume de lotes de referência       | Medição com carga simulada de lotes                             | A cada versão |







