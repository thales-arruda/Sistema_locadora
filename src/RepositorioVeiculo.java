import java.time.LocalDate;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RepositorioVeiculo {

    public List<String> listarResumos(Connection conexao) throws SQLException {
        String sql = "SELECT placa, modelo, situacao FROM veiculo ORDER BY placa";
        List<String> veiculos = new ArrayList<>();

        try (PreparedStatement consulta = conexao.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {

            // Cada linha retornada pelo banco representa um veículo.
            while (resultado.next()) {
                String placa = resultado.getString("placa");
                String modelo = resultado.getString("modelo");
                String situacao = resultado.getString("situacao");

                veiculos.add(placa + " | " + modelo + " | " + situacao);
            }
        }

        return veiculos;
    }
    public boolean removerPorPlaca(Connection conexao, String placa)
        throws SQLException, VeiculoComHistoricoException {

        String sql = "DELETE FROM veiculo WHERE placa = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, placa);
            return comando.executeUpdate() == 1;

        }catch (SQLException erro) {
            // No PostgreSQL, 23503 indica violação de chave estrangeira.
            if ("23503".equals(erro.getSQLState())) {
                throw new VeiculoComHistoricoException(placa, erro);
            }
            throw erro;
        }
    }
    
    public int cadastrarVan(Connection conexao, int filialId, String placa,
                        String marca, String modelo, int ano, int kmAtual,
                        BigDecimal valorDiaria, int lugares) throws SQLException {

        String sql = "INSERT INTO veiculo "
                + "(filial_id, tipo, placa, marca, modelo, ano, quilometragem_atual, "
                + "valor_diaria, quantidade_lugares) "
                + "VALUES (?, 'VAN', ?, ?, ?, ?, ?, ?, ?) RETURNING id";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            // Cada número indica a posição de um ? no SQL, começando em 1.
            comando.setInt(1, filialId);
            comando.setString(2, placa);
            comando.setString(3, marca);
            comando.setString(4, modelo);
            comando.setInt(5, ano);
            comando.setInt(6, kmAtual);
            comando.setBigDecimal(7, valorDiaria);
            comando.setInt(8, lugares);

            try (ResultSet resultado = comando.executeQuery()) {
                if (resultado.next()) {
                    return resultado.getInt("id");
                }
                throw new SQLException("O banco não retornou o ID da van.");
            }
        }
    }
    public int cadastrarCarroPasseio(Connection conexao, int filialId, String placa,
                                    String marca, String modelo, int ano, int kmAtual,
                                    BigDecimal valorDiaria, int lugares,
                                    int portaMalasLitros, TipoCarroceria carroceria)
            throws SQLException {

        if (carroceria == null) {
            throw new IllegalArgumentException("Informe a carroceria do veículo.");
        }

        String sql = "INSERT INTO veiculo ("
        + "filial_id, tipo, placa, marca, modelo, ano, quilometragem_atual, "
        + "valor_diaria, quantidade_lugares, capacidade_porta_malas_litros, carroceria"
        + ") VALUES ("
        + "?, 'CARRO_PASSEIO', "  // 1: filial_id; tipo já tem valor fixo
        + "?, ?, ?, "             // 2 a 4: placa, marca, modelo
        + "?, ?, ?, "             // 5 a 7: ano, quilometragem_atual, valor_diaria
        + "?, ?, ?"               // 8 a 10: lugares, porta-malas, carroceria
        + ") RETURNING id";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setInt(1, filialId);
            comando.setString(2, placa);
            comando.setString(3, marca);
            comando.setString(4, modelo);
            comando.setInt(5, ano);
            comando.setInt(6, kmAtual);
            comando.setBigDecimal(7, valorDiaria);
            comando.setInt(8, lugares);
            comando.setInt(9, portaMalasLitros);
            comando.setString(10, carroceria.name());

            try (ResultSet resultado = comando.executeQuery()) {
                if (resultado.next()) {
                    return resultado.getInt("id");
                }
                throw new SQLException("O banco não retornou o ID do carro de passeio.");
            }
        }
    }
    public int cadastrarUtilitario(Connection conexao, int filialId, String placa,
                               String marca, String modelo, int ano, int kmAtual,
                               BigDecimal valorDiaria, int capacidadeCargaKg,
                               int volumeCargaLitros) throws SQLException {

        String sql = "INSERT INTO veiculo ("
                + "filial_id, tipo, placa, marca, modelo, ano, quilometragem_atual, "
                + "valor_diaria, capacidade_carga_kg, volume_carga_litros"
                + ") VALUES ("
                + "?, 'UTILITARIO', "  // 1: filial; tipo já tem valor fixo
                + "?, ?, ?, "          // 2 a 4: placa, marca, modelo
                + "?, ?, ?, "          // 5 a 7: ano, km atual, diária
                + "?, ?"               // 8 e 9: capacidade e volume de carga
                + ") RETURNING id";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setInt(1, filialId);
            comando.setString(2, placa);
            comando.setString(3, marca);
            comando.setString(4, modelo);
            comando.setInt(5, ano);
            comando.setInt(6, kmAtual);
            comando.setBigDecimal(7, valorDiaria);
            comando.setInt(8, capacidadeCargaKg);
            comando.setInt(9, volumeCargaLitros);

            try (ResultSet resultado = comando.executeQuery()) {
                if (resultado.next()) {
                    return resultado.getInt("id");
                }
                throw new SQLException("O banco não retornou o ID do utilitário.");
            }
        }
        }
    public boolean alterarDiaria(Connection conexao, String placa,
                            BigDecimal novaDiaria) throws SQLException {
        if (novaDiaria == null || novaDiaria.signum() <= 0) {
            throw new IllegalArgumentException("A diária deve ser maior que zero.");
        }

        String sql = "UPDATE veiculo SET valor_diaria = ? WHERE placa = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setBigDecimal(1, novaDiaria);
            comando.setString(2, placa);

            return comando.executeUpdate() == 1;
        }
    }
/*LISTAR DISPONÍVEIS, obs: */
    public List<String> listarDisponiveis(Connection conexao, LocalDate inicio,
                                        LocalDate fim) throws SQLException {
        if (inicio == null || fim == null || !fim.isAfter(inicio)) {
            throw new IllegalArgumentException(
                    "A devolução deve ser posterior à retirada."
            );
        }
        String sql = "SELECT v.placa, v.modelo, v.valor_diaria "
                + "FROM veiculo v "
                + "WHERE NOT EXISTS ("
                + "    SELECT 1 FROM locacao l "
                + "    WHERE l.veiculo_id = v.id "
                + "      AND l.estado IN ('RESERVADA', 'EM_ANDAMENTO') "
                + "      AND l.retirada_prevista < ? "
                + "      AND l.devolucao_prevista > ?"
                + ") ORDER BY v.placa";

        List<String> disponiveis = new ArrayList<>();
        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setObject(1, fim);
            comando.setObject(2, inicio);

            try (ResultSet resultado = comando.executeQuery()) {
                while (resultado.next()) {
                    disponiveis.add(
                            resultado.getString("placa") + " | "
                            + resultado.getString("modelo") + " | R$ "
                            + resultado.getBigDecimal("valor_diaria") + " por dia"
                    );
                }
            }
        }

        return disponiveis;
    }
}