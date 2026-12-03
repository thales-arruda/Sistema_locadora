import java.time.LocalDate;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RepositorioCliente {

    public List<String> listarResumos(Connection conexao) throws SQLException {
        String sql = "SELECT u.nome, c.cnh, c.validade_cnh "
                   + "FROM cliente c "
                   + "JOIN usuario u ON u.id = c.usuario_id "
                   + "ORDER BY u.nome, c.id";

        List<String> clientes = new ArrayList<>();

        try (PreparedStatement comando = conexao.prepareStatement(sql);
             ResultSet resultado = comando.executeQuery()) {

            while (resultado.next()) {
                String nome = resultado.getString("nome");
                String cnh = resultado.getString("cnh");
                String validade = resultado.getString("validade_cnh");

                clientes.add(nome + " | CNH: " + cnh + " | Validade: " + validade);
            }
        }

        return clientes;
    }
    public int cadastrarNovoCliente(Connection conexao, String nome, String email,
                                    String telefone, String senha, String cnh,
                                    LocalDate validadeCnh) throws SQLException {

        String sqlUsuario = "INSERT INTO usuario (nome, email, telefone, senha) "
                        + "VALUES (?, ?, ?, ?) RETURNING id";

        String sqlCliente = "INSERT INTO cliente (usuario_id, cnh, validade_cnh) "
                        + "VALUES (?, ?, ?) RETURNING id";

        int usuarioId;

        try (PreparedStatement comando = conexao.prepareStatement(sqlUsuario)) {
            comando.setString(1, nome);
            comando.setString(2, email);
            comando.setString(3, telefone);
            comando.setString(4, senha);

            try (ResultSet resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    throw new SQLException("O banco não retornou o ID do usuário.");
                }
                usuarioId = resultado.getInt("id");
            }
        }

        try (PreparedStatement comando = conexao.prepareStatement(sqlCliente)) {
            comando.setInt(1, usuarioId); // Liga a CNH à conta criada acima.
            comando.setString(2, cnh);
            comando.setObject(3, validadeCnh);

            try (ResultSet resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    throw new SQLException("O banco não retornou o ID do cliente.");
                }
                return resultado.getInt("id");
            }
        }
    }

    public boolean atualizarValidadeCnh(Connection conexao, String cnh,
                                        LocalDate novaValidade) throws SQLException {
        if (novaValidade == null) {
            throw new IllegalArgumentException("Informe a nova validade da CNH.");
        }

        String sql = "UPDATE cliente SET validade_cnh = ? WHERE cnh = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setObject(1, novaValidade);
            comando.setString(2, cnh);

            return comando.executeUpdate() == 1;
        }
    }

    public boolean removerPorCnh(Connection conexao, String cnh)
            throws SQLException, ClienteComHistoricoException {

        String sql = "DELETE FROM cliente WHERE cnh = ?";

        try (PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, cnh);
            return comando.executeUpdate() == 1;

        } catch (SQLException erro) {
            // O PostgreSQL bloqueia a exclusão se uma locação referencia o cliente.
            if ("23503".equals(erro.getSQLState())) {
                throw new ClienteComHistoricoException(erro);
            }
            throw erro;
        }
    }
}