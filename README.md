# Sistema de Locadora de Veículos

**Repositório:** https://github.com/thales-arruda/Sistema_locadora

**Integrantes****

1. LUIZ ROBERTO GUIMARAES CAMPOS   - 20250032396
2. JOÃO MARIA MAURICIO DE CARVALHO - 20260040284
3. MAYAN VICTOR AZEVEDO DA SILVA   - 20250055372
4. THALES ROCHA ARRUDA FERREIRA    - 20230036825

## Como executar

1. Clone o repositório. No PostgreSQL, crie um banco vazio chamado `lp2_locadora`. Abra o Query Tool **nesse banco** e execute [db/schema.sql](db/schema.sql) uma vez. A conta precisa ter permissão para criar as tabelas e a extensão `btree_gist`.
2. Execute [db/seed.sql](db/seed.sql) para carregar os dados fictícios da demonstração. Se estiver usando um banco já configurado, não execute o script de criação novamente.
3. A URL padrão está em `src/Main.java`: `jdbc:postgresql://localhost:5432/lp2_locadora`. Ajuste-a apenas se usar outro servidor, porta ou nome de banco.
4. No terminal do Linux, na raiz do repositório, compile e execute:

   ```bash
   mkdir -p bin
   javac -encoding UTF-8 -d bin src/*.java
   java -cp "bin:lib/*" Main
   ```

5. Informe o usuário e a senha do **PostgreSQL**. Depois, escolha um perfil no menu da locadora e use um dos acessos fictícios do `seed.sql`:

   | Perfil | Login no menu | Senha do seed |
   |---|---|---|
   | Cliente — Lia Demo | `lia.seed@example.invalid` | `demo-lia` |
   | Funcionário — Rui Demo | `DEMO-F01` | `demo-rui` |
   | Cliente — Rui Demo | `rui.seed@example.invalid` | `demo-rui` |

   As credenciais da tabela são apenas para a demonstração local. Em um banco já usado, senhas alteradas manualmente podem ser diferentes.

## Funcionalidades

-- Funcionário:
1. Cadastrar veículo: carro de passeio, utilitário ou van;
2. Listar veículos;
3. Alterar diária de veículo;
4. Remover veículo sem histórico de locação;
5. Cadastrar cliente e criar sua conta;
6. Listar clientes;
7. Atualizar a validade da CNH;
8. Remover perfil de cliente sem histórico de locação;

10. Cancelar uma reserva;
11. Registrar a vistoria de saída e a retirada;
12. Registrar a vistoria de devolução, calcular o total e liberar o veículo;
13. Registrar pagamento por Pix ou cartão e exibir as parcelas;
14. Consultar locações atrasadas;
15. Listar todas as locações, com código, estado e indicação de pagamento;
-- Cliente:
15. Consultar disponibilidade por período;
16. Reservar um veículo.

## Modelagem e polimorfismo

O código tem dez classes de domínio: `Usuario`, `Cliente`, `Filial`, `Veiculo`, `CarroPasseio`, `Utilitario`, `Van`, `Pagamento`, `PagamentoPix` e `PagamentoCartao`.

- **Franquia de quilometragem:** na devolução, o repositório monta um objeto `Veiculo` da classe correspondente. A chamada `calcularTaxaQuilometragem` usa a franquia da subclasse: carro de passeio tem 100 km por diária, utilitário tem 200 km por locação e van tem 300 km por locação.
- **Parcelamento:** após registrar o pagamento, o menu usa uma referência do tipo `Pagamento` para chamar `gerarParcelas()`. Pix gera uma parcela pelo total. Cartão gera até três, com ajuste de centavos na última para manter o total exato.

Os atributos do modelo ficam encapsulados. Por exemplo, `Veiculo` controla as mudanças de situação nos métodos `registrarRetirada()` e `registrarRetorno(...)`; no retorno, o veículo só pode passar de `ALUGADO` para `DISPONIVEL` se a quilometragem final for válida. O bloqueio de remoções com histórico usa `VeiculoComHistoricoException` e `ClienteComHistoricoException`.

## Regras de negócio implementadas

1. Uma conta pode ter os perfis de cliente e funcionário. Um funcionário que aluga como cliente segue as mesmas regras de preço.
2. A retirada da reserva deve ser hoje ou depois no menu do cliente, e a devolução prevista deve ser posterior à retirada.
3. Uma reserva válida é confirmada automaticamente e começa como `RESERVADA`.
4. O banco impede reservas e locações ativas do mesmo veículo em períodos sobrepostos. O dia da devolução prevista pode ser o início de outra reserva.
5. Só uma locação `RESERVADA` pode ser cancelada. Ela fica no histórico como `CANCELADA`.
6. A retirada só ocorre no dia previsto, com CNH válida, vistoria liberada, veículo disponível e funcionário da filial de retirada.
7. Ao retirar, a locação passa para `EM_ANDAMENTO` e o veículo para `ALUGADO`.
8. Cada locação aceita no máximo uma vistoria de retirada e uma de devolução.
9. A devolução só finaliza uma locação em andamento com as duas vistorias. A quilometragem de volta não pode ser menor que a registrada na saída nem que a quilometragem atual do veículo.
10. Uma avaria nova identificada pelo funcionário é salva no histórico da vistoria de devolução sem cobrança automática.
11. A diária é gravada no momento da reserva. Mudar o preço cadastrado depois não altera o valor da diária contratada.
12. A cobrança tem no mínimo uma diária e só cobra taxa de quilometragem pelo que exceder a franquia. A tarifa demonstrada é de R$ 1,00 por km excedente.
13. A devolução grava o total, atualiza a quilometragem, libera o veículo e marca a locação como `FINALIZADA`.
14. Uma locação finalizada aceita no máximo um pagamento. Pix é à vista; cartão admite de uma a três parcelas.
15. Um veículo ou cliente ligado ao histórico de locações não pode ser removido. Remover um perfil de cliente sem histórico preserva a conta em `usuario`.
16. É considerada atrasada uma locação que ainda está `EM_ANDAMENTO` após a data prevista da devolução.

**Estados da locação:** `RESERVADA → EM_ANDAMENTO → FINALIZADA` ou `RESERVADA → CANCELADA`. A indicação do pagamento é separada do estado da locação.

## Organização

- `src/`: modelo Java, repositórios, menus e testes de terminal.
- `db/schema.sql`: estrutura de nove tabelas e restrições do PostgreSQL.
- `db/seed.sql`: dados fictícios com reserva, cancelamento, atraso, devolução, avaria e pagamento.
- `lib/`: driver JDBC do PostgreSQL.
- `bin/`: classes compiladas localmente.

As tabelas `filial`, `usuario`, `cliente` e `funcionario` registram as unidades e os perfis. `veiculo` registra a frota, `locacao` guarda os contratos, `vistoria` e `vistoria_avaria` guardam as inspeções e `pagamento` guarda o valor, a forma e a quantidade de parcelas. A aplicação consulta os dados diretamente no PostgreSQL, e a retirada e a devolução usam transações para gravar as alterações relacionadas em conjunto.

## Cinco situações de risco

| Situação | Problema | Impacto | Mitigação e classe relacionada |
|---|---|---|---|
| Dois clientes tentam reservar o mesmo Argo nas mesmas datas após ambos o verem disponível. | A consulta de disponibilidade pode ficar desatualizada entre a busca e a confirmação. | Os dois podem esperar retirar o mesmo veículo. | O PostgreSQL recusa a sobreposição e o menu informa que a reserva não foi concluída. `RepositorioLocacao`, `MenuCliente`. |
| A CNH vence entre a reserva e a retirada. | Uma reserva válida pode chegar ao balcão com documentação vencida. | O veículo seria entregue a um cliente com CNH vencida. | Conferir a validade na data da retirada e desfazer a vistoria do atendimento caso a entrega seja recusada. `Cliente`, `RepositorioLocacao`, `MenuFuncionario`. |
| A próxima reserva começa hoje, mas o veículo da locação anterior ainda não voltou. | O calendário previsto não representa a disponibilidade física. | O próximo cliente chega e não consegue retirar o veículo. | Bloquear a retirada se o veículo estiver alugado e exibir a locação anterior no relatório de atrasos quando a data prevista já tiver passado. `Veiculo`, `RepositorioLocacao`. |
| O funcionário digita 12.100 km na devolução de um carro que saiu com 12.120 km. | A distância calculada seria negativa. | O hodômetro e a cobrança ficariam inconsistentes. | Recusar a devolução quando o km final é menor que o da saída ou o km atual. `Veiculo`, `RepositorioLocacao`. |
| Um pagamento de R$ 100,00 é dividido em três parcelas iguais de R$ 33,33. | A soma em centavos dá R$ 99,99. | O total das parcelas não corresponde ao valor da locação. | Calcular com `BigDecimal` e atribuir o centavo restante à última parcela. `PagamentoCartao`. |

## Regras identificadas e não implementadas

- Bloquear reservas durante períodos de manutenção programada.
- Permitir devolução em outra filial, com regras de disponibilidade e tarifa.
- Cobrar multa por atraso com tolerância e critérios definidos.
- Registrar avarias de saída de forma estruturada e comparar automaticamente com a devolução. Hoje o funcionário faz a comparação e informa a nova avaria.
- Calcular uma taxa por avaria após aprovação de um orçamento de reparo.

## Demonstração

1. Entre como cliente e consulte um período disponível. Reserve o veículo e anote o código.
2. Entre como funcionário, registre a retirada na data prevista e a devolução com a quilometragem final. Observe a mudança de situação do veículo.
3. Registre o pagamento em três parcelas e confira a soma. A mesma locação não pode receber outro pagamento.
4. Use o relatório de atrasos para encontrar o Fiorino fictício de placa `DMS1A02`. A listagem geral permite encontrar o código e conferir o estado de cada locação.

Para testar apenas o parcelamento sem usar o banco, compile como acima e rode `java -cp bin TestePagamento`.
