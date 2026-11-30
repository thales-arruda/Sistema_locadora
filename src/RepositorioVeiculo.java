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
}