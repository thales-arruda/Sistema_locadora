import java.io.Console;
import java.sql.*;

public class Teste {
    public static void main(String[] args) {
        String url = "jdbc:postgresql://localhost:5432/lp2_locadora";

        Console terminal = System.console();
        if (terminal == null) {
            System.out.println("Execute pelo terminal do VS Code.");
            return;
        }

        String usuario = terminal.readLine("Usuário do PostgreSQL: ");
        String senha = new String(terminal.readPassword("Senha do PostgreSQL: "));

        try (Connection conexao = DriverManager.getConnection(url, usuario, senha);
             Statement consulta = conexao.createStatement();
             ResultSet resultado = consulta.executeQuery("SELECT nome, cidade FROM filial")) {

            System.out.println("Conexão realizada!");
            while (resultado.next()) {
                System.out.println(resultado.getString("nome") + " - " +
                                   resultado.getString("cidade"));
            }
        } catch (SQLException erro) {
            System.out.println("Erro ao acessar o banco: " + erro.getMessage());
        }
    }
}