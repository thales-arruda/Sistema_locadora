import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;



public class RepositorioLocacao {

    public int reservar(Connection conexao, String cnh, String placa,
                        LocalDate inicio, LocalDate fim) throws SQLException {
        if (inicio == null || fim == null || !fim.isAfter(inicio)) {
            throw new IllegalArgumentException(
                    "A devolução deve ser posterior à retirada."
            );
        }

        String sql = "INSERT INTO locacao (cliente_id, veiculo_id, filial_retirada_id, "
                   + "retirada_prevista, devolucao_prevista, valor_diaria_contratada) "
                   + "SELECT c.id, v.id, v.filial_id, ?, ?, v.valor_diaria "
                   + "FROM cliente c CROSS JOIN veiculo v "
                   + "WHERE c.cnh = ? AND v.placa = ? "
                   + "RETURNING id";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setObject(1, inicio);
            comando.setObject(2, fim);
            comando.setString(3, cnh);
            comando.setString(4, placa);

            try (ResultSet resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    throw new SQLException("Cliente ou veículo não encontrado.");
                }
                return resultado.getInt("id");
            }
        }
    }
    public boolean cancelarReserva(Connection conexao, int reservaId)
            throws SQLException {

        String sql = "UPDATE locacao SET estado = 'CANCELADA' "
                + "WHERE id = ? AND estado = 'RESERVADA'";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setInt(1, reservaId);
            return comando.executeUpdate() == 1;
        }
    }
    
    public boolean registrarVistoriaRetirada(Connection conexao, int reservaId,
                                            int combustivel, String observacoes,
                                            boolean liberada) throws SQLException {
        String sql = "INSERT INTO vistoria (locacao_id, tipo, quilometragem, "
                + "percentual_combustivel, observacoes, resultado) "
                + "SELECT l.id, 'RETIRADA', v.quilometragem_atual, ?, ?, ? "
                + "FROM locacao l JOIN veiculo v ON v.id = l.veiculo_id "
                + "WHERE l.id = ? AND l.estado = 'RESERVADA' "
                + "AND l.retirada_prevista = CURRENT_DATE "
                + "AND v.situacao = 'DISPONIVEL'";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setInt(1, combustivel);
            comando.setString(2, observacoes);
            comando.setString(3, liberada ? "LIBERADA" : "BLOQUEADA");
            comando.setInt(4, reservaId);
            return comando.executeUpdate() == 1;
        }
    }

    public boolean registrarRetirada(Connection conexao, int reservaId,
                                    String matriculaFuncionario) throws SQLException {
        String sql = "WITH retirada AS ("
                + "    UPDATE locacao AS l "
                + "    SET estado = 'EM_ANDAMENTO', retirada_real = CURRENT_DATE, "
                + "        funcionario_retirada_id = f.id "
                + "    FROM cliente AS c, veiculo AS v, funcionario AS f "
                + "    WHERE l.id = ? AND f.matricula = ? "
                + "      AND c.id = l.cliente_id AND v.id = l.veiculo_id "
                + "      AND f.filial_id = l.filial_retirada_id "
                + "      AND l.estado = 'RESERVADA' "
                + "      AND l.retirada_prevista = CURRENT_DATE "
                + "      AND c.validade_cnh >= CURRENT_DATE "
                + "      AND v.situacao = 'DISPONIVEL' "
                + "      AND EXISTS ("
                + "          SELECT 1 FROM vistoria AS vi "
                + "          WHERE vi.locacao_id = l.id "
                + "            AND vi.tipo = 'RETIRADA' "
                + "            AND vi.resultado = 'LIBERADA'"
                + "      ) "
                + "    RETURNING l.veiculo_id"
                + ") "
                + "UPDATE veiculo AS v SET situacao = 'ALUGADO' "
                + "FROM retirada AS r WHERE v.id = r.veiculo_id";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setInt(1, reservaId);
            comando.setString(2, matriculaFuncionario);
            return comando.executeUpdate() == 1;
        }
    }

    public boolean registrarVistoriaDevolucao(Connection conexao, int locacaoId,
                                            int kmFinal, int combustivel,
                                            String observacoes) throws SQLException {
        return registrarVistoriaDevolucao(
                conexao, locacaoId, kmFinal, combustivel, observacoes, ""
        );
    }
    public boolean registrarVistoriaDevolucao(Connection conexao, int locacaoId,
                                            int kmFinal, int combustivel,
                                            String observacoes, String novaAvaria)
            throws SQLException {
        String descricao = novaAvaria == null ? "" : novaAvaria.trim();

        String sql = "WITH dados AS (SELECT CAST(? AS TEXT) AS descricao), "
                + "nova AS ("
                + "    INSERT INTO vistoria (locacao_id, tipo, quilometragem, "
                + "                          percentual_combustivel, observacoes, resultado) "
                + "    SELECT l.id, 'DEVOLUCAO', ?, ?, ?, "
                + "           CASE WHEN d.descricao = '' THEN 'SEM_NOVAS_AVARIAS' "
                + "                ELSE 'COM_NOVAS_AVARIAS' END "
                + "    FROM locacao l "
                + "    JOIN vistoria saida ON saida.locacao_id = l.id "
                + "    CROSS JOIN dados d "
                + "    WHERE l.id = ? AND l.estado = 'EM_ANDAMENTO' "
                + "      AND saida.tipo = 'RETIRADA' AND ? >= saida.quilometragem "
                + "    ON CONFLICT (locacao_id, tipo) DO NOTHING "
                + "    RETURNING id"
                + "), avaria AS ("
                + "    INSERT INTO vistoria_avaria (vistoria_id, descricao) "
                + "    SELECT n.id, d.descricao FROM nova n CROSS JOIN dados d "
                + "    WHERE d.descricao <> ''"
                + ") SELECT id FROM nova";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, descricao);
            comando.setInt(2, kmFinal);
            comando.setInt(3, combustivel);
            comando.setString(4, observacoes);
            comando.setInt(5, locacaoId);
            comando.setInt(6, kmFinal);

            try (ResultSet resultado = comando.executeQuery()) {
                return resultado.next();
            }
        }
    }

    public BigDecimal finalizarDevolucao(Connection conexao, int locacaoId,
                                        BigDecimal tarifaPorKm) throws SQLException {
        if (conexao.getAutoCommit()) {
            throw new SQLException("A devolução precisa de uma transação ativa.");
        }

        String consulta = "SELECT v.*, l.valor_diaria_contratada, "
                        + "GREATEST(1, CURRENT_DATE - l.retirada_real) AS dias, "
                        + "saida.quilometragem AS km_saida, volta.quilometragem AS km_volta "
                        + "FROM locacao l "
                        + "JOIN veiculo v ON v.id = l.veiculo_id "
                        + "JOIN vistoria saida ON saida.locacao_id = l.id AND saida.tipo = 'RETIRADA' "
                        + "JOIN vistoria volta ON volta.locacao_id = l.id AND volta.tipo = 'DEVOLUCAO' "
                        + "WHERE l.id = ? AND l.estado = 'EM_ANDAMENTO' AND v.situacao = 'ALUGADO' "
                        + "AND CURRENT_DATE >= l.retirada_real "
                        + "AND volta.quilometragem >= saida.quilometragem "
                        + "AND volta.quilometragem >= v.quilometragem_atual "
                        + "FOR UPDATE OF l, v";

        Veiculo veiculo;
        BigDecimal total;

        try (PreparedStatement comando = conexao.prepareStatement(consulta)) {
            comando.setInt(1, locacaoId);

            try (ResultSet dados = comando.executeQuery()) {
                if (!dados.next()) {
                    throw new SQLException("Não foi possível finalizar a devolução.");
                }

                veiculo = montarVeiculo(dados);
                int dias = dados.getInt("dias");
                int kmFinal = dados.getInt("km_volta");
                int kmRodados = kmFinal - dados.getInt("km_saida");

                BigDecimal diarias = dados.getBigDecimal("valor_diaria_contratada")
                        .multiply(BigDecimal.valueOf(dias));
                total = diarias.add(veiculo.calcularTaxaQuilometragem(dias, kmRodados, tarifaPorKm));

                // Reproduz em memória o estado ALUGADO lido do banco.
                veiculo.registrarRetirada();
                veiculo.registrarRetorno(kmFinal);
            }
        }

        String atualizar = "WITH devolucao AS ("
                        + "    UPDATE locacao SET estado = 'FINALIZADA', "
                        + "        devolucao_real = CURRENT_DATE, valor_final = ? "
                        + "    WHERE id = ? AND estado = 'EM_ANDAMENTO' "
                        + "    RETURNING veiculo_id, valor_final"
                        + ") UPDATE veiculo v SET situacao = ?, quilometragem_atual = ? "
                        + "FROM devolucao d WHERE v.id = d.veiculo_id RETURNING d.valor_final";

        try (PreparedStatement comando = conexao.prepareStatement(atualizar)) {
            comando.setBigDecimal(1, total);
            comando.setInt(2, locacaoId);
            comando.setString(3, veiculo.getSituacao().name());
            comando.setInt(4, veiculo.getQuilometragemAtual());

            try (ResultSet resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    throw new SQLException("Não foi possível gravar a devolução.");
                }
                return resultado.getBigDecimal("valor_final");
            }
        }
    }

    private Veiculo montarVeiculo(ResultSet dados) throws SQLException {
        int id = dados.getInt("id");
        String placa = dados.getString("placa");
        String marca = dados.getString("marca");
        String modelo = dados.getString("modelo");
        int ano = dados.getInt("ano");
        int km = dados.getInt("quilometragem_atual");
        BigDecimal diaria = dados.getBigDecimal("valor_diaria");

        switch (dados.getString("tipo")) {
            case "CARRO_PASSEIO":
                return new CarroPasseio(id, placa, marca, modelo, ano, km, diaria,
                        dados.getInt("quantidade_lugares"),
                        dados.getInt("capacidade_porta_malas_litros"),
                        TipoCarroceria.valueOf(dados.getString("carroceria")));
            case "UTILITARIO":
                return new Utilitario(id, placa, marca, modelo, ano, km, diaria,
                        dados.getInt("capacidade_carga_kg"), dados.getInt("volume_carga_litros"));
            case "VAN":
                return new Van(id, placa, marca, modelo, ano, km, diaria,
                        dados.getInt("quantidade_lugares"));
            default:
                throw new SQLException("Tipo de veículo desconhecido.");
        }
    }

    public boolean registrarPagamento(Connection conexao, int locacaoId,
                                    String forma, int parcelas) throws SQLException {
        return registrarPagamentoComTotal(conexao, locacaoId, forma, parcelas) != null;
    }

    public BigDecimal registrarPagamentoComTotal(Connection conexao, int locacaoId,
                                                String forma, int parcelas) throws SQLException {
        boolean pixValido = "PIX".equals(forma) && parcelas == 1;
        boolean cartaoValido = "CARTAO".equals(forma) && parcelas >= 1 && parcelas <= 3;

        if (!pixValido && !cartaoValido) {
            throw new IllegalArgumentException("Use Pix à vista ou cartão em 1 a 3 parcelas.");
        }

        String sql = "INSERT INTO pagamento "
                + "    (locacao_id, forma, valor_total, quantidade_parcelas) "
                + "SELECT l.id, ?, l.valor_final, ? "
                + "FROM locacao l "
                + "WHERE l.id = ? AND l.estado = 'FINALIZADA' "
                + "ON CONFLICT (locacao_id) DO NOTHING RETURNING valor_total";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, forma);
            comando.setInt(2, parcelas);
            comando.setInt(3, locacaoId);

            try (ResultSet resultado = comando.executeQuery()) {
                return resultado.next() ? resultado.getBigDecimal("valor_total") : null;
            }
        }
    }

    public List<String> listarLocacoesEmAtraso(Connection conexao) throws SQLException {
        String sql = "SELECT u.nome, v.placa, v.modelo, l.devolucao_prevista, "
                + "       CURRENT_DATE - l.devolucao_prevista AS dias_atraso "
                + "FROM locacao l "
                + "JOIN cliente c ON c.id = l.cliente_id "
                + "JOIN usuario u ON u.id = c.usuario_id "
                + "JOIN veiculo v ON v.id = l.veiculo_id "
                + "WHERE l.estado = 'EM_ANDAMENTO' "
                + "  AND l.devolucao_prevista < CURRENT_DATE "
                + "ORDER BY l.devolucao_prevista, l.id";

        List<String> atrasadas = new ArrayList<>();

        try (PreparedStatement comando = conexao.prepareStatement(sql);
            ResultSet resultado = comando.executeQuery()) {
            while (resultado.next()) {
                atrasadas.add(resultado.getString("nome") + " | "
                        + resultado.getString("placa") + " | "
                        + resultado.getString("modelo") + " | Devolução prevista: "
                        + resultado.getDate("devolucao_prevista") + " | Dias em atraso: "
                        + resultado.getInt("dias_atraso"));
            }
        }
        return atrasadas;
    }
    public List<String> listarTodasLocacoes(Connection conexao) throws SQLException {
        String sql = "SELECT l.id, u.nome, v.placa, l.estado, "
                + "l.retirada_prevista, l.devolucao_prevista, "
                + "CASE WHEN p.id IS NOT NULL THEN 'PAGO (' || p.forma || ')' "
                + "     WHEN l.estado = 'FINALIZADA' THEN 'PENDENTE' "
                + "     ELSE '-' END AS pagamento "
                + "FROM locacao l "
                + "JOIN cliente c ON c.id = l.cliente_id "
                + "JOIN usuario u ON u.id = c.usuario_id "
                + "JOIN veiculo v ON v.id = l.veiculo_id "
                + "LEFT JOIN pagamento p ON p.locacao_id = l.id "
                + "ORDER BY l.id DESC";

        List<String> lista = new ArrayList<>();

        try (PreparedStatement comando = conexao.prepareStatement(sql);
            ResultSet dados = comando.executeQuery()) {
            while (dados.next()) {
                lista.add("Código: " + dados.getInt("id")
                        + " | " + dados.getString("nome")
                        + " | " + dados.getString("placa")
                        + " | " + dados.getString("estado")
                        + " | Período previsto: " + dados.getDate("retirada_prevista")
                        + " a " + dados.getDate("devolucao_prevista")
                        + " | Pagamento: " + dados.getString("pagamento"));
            }
        }

        return lista;
    }
}