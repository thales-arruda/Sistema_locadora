import java.io.Console;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class MenuCliente {
    private final RepositorioVeiculo veiculos = new RepositorioVeiculo();
    private final RepositorioLocacao locacoes = new RepositorioLocacao();

    public void executar(Connection conexao, Console terminal) throws SQLException {
        String email = terminal.readLine("E-mail do cliente: ");
        char[] senha = terminal.readPassword("Senha do cliente: ");

        if (email == null || senha == null) {
            return;
        }

        String cnh = buscarCnhDoCliente(conexao, email.trim(), new String(senha));
        if (cnh == null) {
            System.out.println("Login inválido ou conta sem perfil de cliente.");
            return;
        }

        while (true) {
            System.out.println("\n=== MENU DO CLIENTE ===");
            System.out.println("1 - Consultar veículos disponíveis");
            System.out.println("2 - Reservar um veículo");
            System.out.println("0 - Sair");

            String opcao = terminal.readLine("Escolha: ");
            if (opcao == null || opcao.trim().equals("0")) {
                return;
            }
            opcao = opcao.trim();

            if (!opcao.equals("1") && !opcao.equals("2")) {
                System.out.println("Opção inválida.");
                continue;
            }

            String dataInicio = terminal.readLine("Retirada (AAAA-MM-DD): ");
            String dataFim = terminal.readLine("Devolução (AAAA-MM-DD): ");
            if (dataInicio == null || dataFim == null) {
                return;
            }

            try {
                LocalDate inicio = LocalDate.parse(dataInicio.trim());
                LocalDate fim = LocalDate.parse(dataFim.trim());

                if (inicio.isBefore(LocalDate.now()) || !fim.isAfter(inicio)) {
                    System.out.println("A retirada deve ser hoje ou depois, "
                            + "e a devolução deve ser posterior à retirada.");
                    continue;
                }

                List<String> disponiveis = veiculos.listarDisponiveis(conexao, inicio, fim);
                if (disponiveis.isEmpty()) {
                    System.out.println("Nenhum veículo disponível nesse período.");
                    continue;
                }

                System.out.println("\nVeículos disponíveis:");
                for (String veiculo : disponiveis) {
                    System.out.println(veiculo);
                }

                if (opcao.equals("2")) {
                    String placa = terminal.readLine("Placa do veículo: ");
                    if (placa == null) {
                        return;
                    }

                    int reservaId = locacoes.reservar(conexao, cnh, placa.trim(), inicio, fim);
                    System.out.println("Reserva confirmada! Código: " + reservaId);
                }
            } catch (DateTimeParseException erro) {
                System.out.println("Digite as datas no formato AAAA-MM-DD.");
            } catch (SQLException erro) {
                System.out.println("Não foi possível concluir a operação. "
                        + "Confira a placa ou consulte a disponibilidade novamente.");
            }
        }
    }

    private String buscarCnhDoCliente(Connection conexao, String email, String senha)
            throws SQLException {
        String sql = "SELECT c.cnh FROM cliente c "
                   + "JOIN usuario u ON u.id = c.usuario_id "
                   + "WHERE lower(btrim(u.email)) = lower(?) AND u.senha = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, email);
            comando.setString(2, senha);

            try (ResultSet resultado = comando.executeQuery()) {
                return resultado.next() ? resultado.getString("cnh") : null;
            }
        }
    }
}