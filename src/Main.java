import java.io.Console;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        Console terminal = System.console();
        if (terminal == null) {
            System.out.println("Execute pelo terminal do VS Code.");
            return;
        }

        String usuario = terminal.readLine("Usuário do PostgreSQL: ");
        char[] senha = terminal.readPassword("Senha do PostgreSQL: ");
        if (usuario == null || senha == null) {
            return;
        }

        String url = "jdbc:postgresql://localhost:5432/lp2_locadora";

        try (Connection conexao = DriverManager.getConnection(url, usuario, new String(senha))) {
            while (true) {
                System.out.println("\n=== LOCADORA ===");
                System.out.println("1 - Entrar como cliente");
                System.out.println("2 - Entrar como funcionário");
                System.out.println("0 - Sair");

                String opcao = terminal.readLine("Escolha: ");
                if (opcao == null || opcao.trim().equals("0")) {
                    break;
                }

                switch (opcao.trim()) {
                    case "1":
                        new MenuCliente().executar(conexao, terminal);
                        break;
                    case "2":
                        new MenuFuncionario().executar(conexao, terminal);
                        break;
                    default:
                        System.out.println("Opção inválida.");
                }
            }
        } catch (SQLException erro) {
            System.out.println("Não foi possível conectar ao banco ou verificar o login.");
        }
    }
}