import java.io.Console;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class MenuFuncionario {
    private final RepositorioLocacao locacoes = new RepositorioLocacao();
    private final RepositorioVeiculo veiculos = new RepositorioVeiculo();
    private final RepositorioCliente clientes = new RepositorioCliente();

    public void executar(Connection conexao, Console terminal) throws SQLException {
        String matricula = terminal.readLine("Matrícula do funcionário: ");
        char[] senha = terminal.readPassword("Senha do funcionário: ");

        if (matricula == null || senha == null) {
            return;
        }

        if (!autenticar(conexao, matricula.trim(), new String(senha))) {
            System.out.println("Matrícula ou senha inválida.");
            return;
        }

        while (true) {
            System.out.println("\n=== MENU DO FUNCIONÁRIO ===");
            System.out.println("1 - Cancelar reserva");
            System.out.println("2 - Consultar locações em atraso");
            System.out.println("3 - Registrar retirada");
            System.out.println("4 - Registrar devolução");
            System.out.println("5 - Registrar pagamento");
            System.out.println("6 - Gerenciar veículos");
            System.out.println("7 - Gerenciar clientes");
            System.out.println("8 - Listar todas as locações");
            System.out.println("0 - Voltar");

            String opcao = terminal.readLine("Escolha: ");
            if (opcao == null) {
                return;
            }

            switch (opcao.trim()) {
                case "1":
                    cancelarReserva(conexao, terminal);
                    break;
                case "2":
                    List<String> atrasadas = locacoes.listarLocacoesEmAtraso(conexao);
                    if (atrasadas.isEmpty()) {
                        System.out.println("Não há locações em atraso.");
                    }
                    for (String locacao : atrasadas) {
                        System.out.println(locacao);
                    }
                    break;
                case "3":
                    registrarRetirada(conexao, terminal, matricula.trim());
                    break;
                case "4":
                    registrarDevolucao(conexao, terminal);
                    break;
                case "5":
                    registrarPagamento(conexao, terminal);
                    break;
                case "6":
                    gerenciarVeiculos(conexao, terminal);
                    break;
                case "7":
                    gerenciarClientes(conexao, terminal);
                    break;
                case "8":
                    List<String> historico = locacoes.listarTodasLocacoes(conexao);
                    if (historico.isEmpty()) {
                        System.out.println("Nenhuma locação cadastrada.");
                    }
                    for (String locacao : historico) {
                        System.out.println(locacao);
                    }
                    break;
                case "0":
                    return;
                default:
                    System.out.println("Opção inválida.");
            }
        }
    }

    private boolean autenticar(Connection conexao, String matricula, String senha)
            throws SQLException {
        String sql = "SELECT f.id FROM funcionario f "
                   + "JOIN usuario u ON u.id = f.usuario_id "
                   + "WHERE f.matricula = ? AND u.senha = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, matricula);
            comando.setString(2, senha);

            try (ResultSet resultado = comando.executeQuery()) {
                return resultado.next();
            }
        }
    }

    private void cancelarReserva(Connection conexao, Console terminal)
            throws SQLException {
        String codigo = terminal.readLine("Código da reserva: ");
        if (codigo == null) {
            return;
        }

        try {
            int reservaId = Integer.parseInt(codigo.trim());
            boolean cancelou = locacoes.cancelarReserva(conexao, reservaId);
            System.out.println(cancelou
                    ? "Reserva cancelada."
                    : "Reserva não encontrada ou fora do estado RESERVADA.");
        } catch (NumberFormatException erro) {
            System.out.println("Digite um código numérico.");
        }
    }

    private void registrarRetirada(Connection conexao, Console terminal,
                                String matricula) throws SQLException {
        String codigo = terminal.readLine("Código da reserva: ");
        String combustivel = terminal.readLine("Combustível na saída (0 a 100): ");
        String observacoes = terminal.readLine("Observações da vistoria: ");
        String liberado = terminal.readLine("A vistoria liberou o veículo? (s/n): ");

        if (codigo == null || combustivel == null || observacoes == null || liberado == null) {
            return;
        }

        int reservaId;
        int percentual;

        try {
            reservaId = Integer.parseInt(codigo.trim());
            percentual = Integer.parseInt(combustivel.trim());
        } catch (NumberFormatException erro) {
            System.out.println("Digite números inteiros para o código e o combustível.");
            return;
        }

        if (reservaId <= 0 || percentual < 0 || percentual > 100) {
            System.out.println("Use um código positivo e um percentual de 0 a 100.");
            return;
        }

        if (!liberado.trim().equalsIgnoreCase("s")) {
            System.out.println("Retirada não registrada: o veículo precisa ser liberado na vistoria.");
            return;
        }

        conexao.setAutoCommit(false);
        boolean confirmada = false;

        try {
            boolean vistoria = locacoes.registrarVistoriaRetirada(
                    conexao, reservaId, percentual, observacoes, true
            );

            if (!vistoria) {
                System.out.println("Vistoria não registrada. Confira o código, a data e a situação do veículo.");
                return;
            }

            if (!locacoes.registrarRetirada(conexao, reservaId, matricula)) {
                System.out.println("Retirada recusada. Confira a validade da CNH e a filial do funcionário.");
                return;
            }

            conexao.commit();
            confirmada = true;
            System.out.println("Retirada registrada. O veículo agora está ALUGADO.");

        } finally {
            if (!confirmada) {
                conexao.rollback();
            }
            conexao.setAutoCommit(true);
        }
    }

    private void registrarDevolucao(Connection conexao, Console terminal)
            throws SQLException {
        String codigo = terminal.readLine("Código da locação: ");
        String km = terminal.readLine("Quilometragem na devolução: ");
        String combustivel = terminal.readLine("Combustível na devolução (0 a 100): ");
        String observacoes = terminal.readLine("Observações da vistoria: ");

        if (codigo == null || km == null || combustivel == null || observacoes == null) {
            return;
        }

        int locacaoId;
        int kmFinal;
        int percentual;

        try {
            locacaoId = Integer.parseInt(codigo.trim());
            kmFinal = Integer.parseInt(km.trim());
            percentual = Integer.parseInt(combustivel.trim());
        } catch (NumberFormatException erro) {
            System.out.println("Digite números inteiros para o código, o km e o combustível.");
            return;
        }

        if (locacaoId <= 0 || kmFinal < 0 || percentual < 0 || percentual > 100) {
            System.out.println("Informe um código positivo, km não negativo e combustível de 0 a 100.");
            return;
        }

        String novaAvaria = terminal.readLine(
                "Nova avaria em relação à vistoria de saída (Enter se não houver): "
        );
        if (novaAvaria == null) {
            return;
        }

        conexao.setAutoCommit(false);
        boolean confirmada = false;

        try {
            boolean vistoria = locacoes.registrarVistoriaDevolucao(
                    conexao, locacaoId, kmFinal, percentual, observacoes
            );

            if (!vistoria) {
                System.out.println("Vistoria não registrada. Confira o código, "
                        + "a situação da locação e o km informado.");
                return;
            }

            BigDecimal total = locacoes.finalizarDevolucao(
                    conexao, locacaoId, new BigDecimal("1.00")
            );

            conexao.commit();
            confirmada = true;
            System.out.println("Devolução registrada. Valor: R$ " + total);
            System.out.println("O veículo está DISPONIVEL. Pagamento pendente.");
        } finally {
            if (!confirmada) {
                conexao.rollback();
            }
            conexao.setAutoCommit(true);
        }
    }
    private void registrarPagamento(Connection conexao, Console terminal)
            throws SQLException {
        String codigo = terminal.readLine("Código da locação: ");
        if (codigo == null) {
            return;
        }

        try {
            int locacaoId = Integer.parseInt(codigo.trim());
            if (locacaoId <= 0) {
                System.out.println("Informe um código positivo.");
                return;
            }

            String opcao = terminal.readLine("Forma de pagamento (1 - Pix, 2 - Cartão): ");
            if (opcao == null) {
                return;
            }

            String forma;
            int parcelas = 1;

            switch (opcao.trim()) {
                case "1":
                    forma = "PIX";
                    break;
                case "2":
                    forma = "CARTAO";
                    String entrada = terminal.readLine("Número de parcelas (1 a 3): ");
                    if (entrada == null) {
                        return;
                    }
                    parcelas = Integer.parseInt(entrada.trim());
                    break;
                default:
                    System.out.println("Forma de pagamento inválida.");
                    return;
            }

            if (parcelas < 1 || parcelas > 3) {
                System.out.println("Informe de 1 a 3 parcelas.");
                return;
            }

            BigDecimal total = locacoes.registrarPagamentoComTotal(conexao, locacaoId, forma, parcelas);

            if (total == null) {
                System.out.println("Pagamento não registrado: confira se a locação existe, "
                        + "foi finalizada e ainda está sem pagamento.");
                return;
            }

            Pagamento pagamento = "PIX".equals(forma)
                    ? new PagamentoPix(total)
                    : new PagamentoCartao(total, parcelas);

            System.out.println("Pagamento registrado. Total: R$ " + pagamento.getValorTotal());

            int numero = 1;
            for (BigDecimal valorParcela : pagamento.gerarParcelas()) {
                System.out.println("Parcela " + numero + ": R$ " + valorParcela);
                numero++;
            }
        } catch (NumberFormatException erro) {
            System.out.println("Digite números inteiros para o código e as parcelas.");
        }
    }
    private void gerenciarVeiculos(Connection conexao, Console terminal)
            throws SQLException {
        while (true) {
            System.out.println("\n=== GERENCIAR VEÍCULOS ===");
            System.out.println("1 - Listar veículos");
            System.out.println("2 - Alterar diária");
            System.out.println("3 - Remover veículo");
            System.out.println("4 - Cadastrar veículo");
            System.out.println("0 - Voltar");

            String opcao = terminal.readLine("Escolha: ");
            if (opcao == null) {
                return;
            }

            switch (opcao.trim()) {
                case "1":
                    List<String> frota = veiculos.listarResumos(conexao);
                    if (frota.isEmpty()) {
                        System.out.println("Nenhum veículo cadastrado.");
                    }
                    for (String veiculo : frota) {
                        System.out.println(veiculo);
                    }
                    break;
                case "2":
                    String placa = terminal.readLine("Placa do veículo: ");
                    String entrada = terminal.readLine("Nova diária (ex.: 215,00): ");
                    if (placa == null || entrada == null) {
                        return;
                    }

                    BigDecimal diaria;
                    try {
                        diaria = new BigDecimal(entrada.trim().replace(',', '.'));
                    } catch (NumberFormatException erro) {
                        System.out.println("Digite um valor como 215,00.");
                        break;
                    }

                    if (diaria.signum() <= 0) {
                        System.out.println("A diária deve ser maior que zero.");
                        break;
                    }

                    boolean alterou = veiculos.alterarDiaria(conexao, placa.trim(), diaria);
                    System.out.println(alterou ? "Diária atualizada." : "Placa não encontrada.");
                    break;
                case "3":
                    removerVeiculo(conexao, terminal);
                    break;
                case "4":
                    cadastrarVeiculo(conexao, terminal);
                    break;
                case "0":
                    return;
                default:
                    System.out.println("Opção inválida.");
            }
        }
    }
    private void removerVeiculo(Connection conexao, Console terminal)
            throws SQLException {
        String placa = terminal.readLine("Placa do veículo: ");
        if (placa == null || placa.trim().isEmpty()) {
            return;
        }

        String confirma = terminal.readLine("Confirma a remoção de %s? (s/n): ", placa.trim());
        if (confirma == null || !confirma.trim().equalsIgnoreCase("s")) {
            System.out.println("Remoção cancelada.");
            return;
        }

        try {
            boolean removeu = veiculos.removerPorPlaca(conexao, placa.trim());
            System.out.println(removeu ? "Veículo removido." : "Placa não encontrada.");
        } catch (VeiculoComHistoricoException erro) {
            System.out.println(erro.getMessage());
        }
    }
    private void cadastrarVeiculo(Connection conexao, Console terminal) {
        try {
            String tipo = lerCampoVeiculo(terminal, "Tipo (1 - Van, 2 - Passeio, 3 - Utilitário): ");
            if (!tipo.equals("1") && !tipo.equals("2") && !tipo.equals("3")) {
                System.out.println("Tipo de veículo inválido.");
                return;
            }

            int filialId = Integer.parseInt(lerCampoVeiculo(terminal, "ID da filial: "));
            String placa = lerCampoVeiculo(terminal, "Placa: ").toUpperCase(java.util.Locale.ROOT);
            String marca = lerCampoVeiculo(terminal, "Marca: ");
            String modelo = lerCampoVeiculo(terminal, "Modelo: ");
            int ano = Integer.parseInt(lerCampoVeiculo(terminal, "Ano: "));
            int km = Integer.parseInt(lerCampoVeiculo(terminal, "Quilometragem atual: "));
            BigDecimal diaria = new BigDecimal(
                    lerCampoVeiculo(terminal, "Diária (ex.: 200,00): ").replace(',', '.')
            );

            int id;

            if (tipo.equals("3")) {
                int carga = Integer.parseInt(lerCampoVeiculo(terminal, "Capacidade de carga (kg): "));
                int volume = Integer.parseInt(lerCampoVeiculo(terminal, "Volume de carga (litros): "));
                id = veiculos.cadastrarUtilitario(
                        conexao, filialId, placa, marca, modelo, ano, km, diaria, carga, volume
                );
            } else {
                int lugares = Integer.parseInt(lerCampoVeiculo(terminal, "Quantidade de lugares: "));

                if (tipo.equals("1")) {
                    id = veiculos.cadastrarVan(
                            conexao, filialId, placa, marca, modelo, ano, km, diaria, lugares
                    );
                } else {
                    int portaMalas = Integer.parseInt(lerCampoVeiculo(terminal, "Porta-malas (litros): "));
                    String entrada = lerCampoVeiculo(terminal, "Carroceria (HATCH ou SEDA): ");
                    TipoCarroceria carroceria = TipoCarroceria.valueOf(
                            entrada.toUpperCase(java.util.Locale.ROOT)
                    );
                    id = veiculos.cadastrarCarroPasseio(
                            conexao, filialId, placa, marca, modelo, ano, km, diaria,
                            lugares, portaMalas, carroceria
                    );
                }
            }

            System.out.println("Veículo cadastrado! ID: " + id);
        } catch (IllegalArgumentException erro) {
            System.out.println("Confira os campos obrigatórios, os valores numéricos e a carroceria.");
        } catch (SQLException erro) {
            System.out.println("Cadastro não concluído. Confira a filial, a placa e os valores informados.");
        }
    }

    private String lerCampoVeiculo(Console terminal, String pergunta) {
        String valor = terminal.readLine("%s", pergunta);
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException("Campo obrigatório.");
        }
        return valor.trim();
    }
    private void gerenciarClientes(Connection conexao, Console terminal)
            throws SQLException {
        while (true) {
            System.out.println("\n=== GERENCIAR CLIENTES ===");
            System.out.println("1 - Listar clientes");
            System.out.println("2 - Atualizar validade da CNH");
            System.out.println("3 - Cadastrar cliente");
            System.out.println("4 - Remover cliente");
            System.out.println("0 - Voltar");

            String opcao = terminal.readLine("Escolha: ");
            if (opcao == null) {
                return;
            }

            switch (opcao.trim()) {
                case "1":
                    List<String> lista = clientes.listarResumos(conexao);
                    if (lista.isEmpty()) {
                        System.out.println("Nenhum cliente cadastrado.");
                    }
                    for (String cliente : lista) {
                        System.out.println(cliente);
                    }
                    break;

                case "2":
                    String cnh = terminal.readLine("Número da CNH: ");
                    String entrada = terminal.readLine("Nova validade (AAAA-MM-DD): ");
                    if (cnh == null || entrada == null) {
                        return;
                    }

                    try {
                        LocalDate validade = LocalDate.parse(entrada.trim());
                        boolean atualizou = clientes.atualizarValidadeCnh(
                                conexao, cnh.trim(), validade
                        );
                        System.out.println(atualizou
                                ? "Validade da CNH atualizada."
                                : "CNH não encontrada.");
                    } catch (DateTimeParseException erro) {
                        System.out.println("Informe uma data válida no formato AAAA-MM-DD.");
                    }
                    break;
                
                case "3":
                    cadastrarCliente(conexao, terminal);
                    break;
                case "4":
                    removerCliente(conexao, terminal);
                    break;
                
                case "0":
                    return;

                default:
                    System.out.println("Opção inválida.");
            }
        }
    }
    private void cadastrarCliente(Connection conexao, Console terminal)
            throws SQLException {
        String nome = terminal.readLine("Nome: ");
        String email = terminal.readLine("E-mail: ");
        String telefone = terminal.readLine("Telefone: ");
        char[] senha = terminal.readPassword("Senha do cliente: ");
        String cnh = terminal.readLine("Número da CNH: ");
        String entrada = terminal.readLine("Validade da CNH (AAAA-MM-DD): ");

        if (nome == null || email == null || telefone == null
                || senha == null || cnh == null || entrada == null) {
            return;
        }

        if (nome.trim().isEmpty() || email.trim().isEmpty()
                || senha.length == 0 || cnh.trim().isEmpty()) {
            System.out.println("Preencha nome, e-mail, senha e CNH.");
            return;
        }

        LocalDate validade;
        try {
            validade = LocalDate.parse(entrada.trim());
        } catch (DateTimeParseException erro) {
            System.out.println("Informe uma data válida no formato AAAA-MM-DD.");
            return;
        }

        conexao.setAutoCommit(false);
        boolean confirmado = false;

        try {
            int id = clientes.cadastrarNovoCliente(
                    conexao, nome.trim(), email.trim(), telefone.trim(),
                    new String(senha), cnh.trim(), validade
            );

            conexao.commit();
            confirmado = true;
            System.out.println("Cliente cadastrado! ID: " + id);
        } catch (SQLException erro) {
            System.out.println("Cadastro não concluído. Confira se o e-mail ou a CNH já estão em uso.");
        } finally {
            if (!confirmado) {
                conexao.rollback();
            }
            conexao.setAutoCommit(true);
        }
    }

    private void removerCliente(Connection conexao, Console terminal)
            throws SQLException {
        String cnh = terminal.readLine("Número da CNH: ");
        if (cnh == null || cnh.trim().isEmpty()) {
            return;
        }

        String confirma = terminal.readLine("Confirma a remoção do perfil de cliente? (s/n): ");
        if (confirma == null || !confirma.trim().equalsIgnoreCase("s")) {
            System.out.println("Remoção cancelada.");
            return;
        }

        try {
            boolean removeu = clientes.removerPorCnh(conexao, cnh.trim());
            System.out.println(removeu ? "Perfil de cliente removido." : "CNH não encontrada.");
        } catch (ClienteComHistoricoException erro) {
            System.out.println(erro.getMessage());
        }
    }
}