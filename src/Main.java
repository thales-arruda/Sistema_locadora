import java.math.BigDecimal;
import java.time.LocalDate;

public class Main {
    public static void main(String[] args) {
        System.out.println("Teste");
        Filial filial = new Filial(
            1, "Natal Centro", "Rua das Flores", "12B",
            "Centro", "Natal", "RN", "59000000"
);

        Usuario usuario = new Usuario(
        1, "Ana", "ana@exemplo.com", "000000000", "senha-teste"
        );
        Cliente cliente = new Cliente(1, usuario, "01234567890", LocalDate.of(2027, 6, 30));

        Veiculo carro = new CarroPasseio(
            1, "ABC1D23", "Fiat", "Argo", 2024, 20000,
            new BigDecimal("120.00"), 5, 300, TipoCarroceria.HATCH
);
        Veiculo utilitario = new Utilitario(
            2, "DEF4G56", "Fiat", "Strada", 2024, 18000,
            new BigDecimal("160.00"), 650, 800
);
        Veiculo van = new Van(
            3, "GHI7J89", "Renault", "Master", 2024, 25000,
            new BigDecimal("240.00"), 15
);
            BigDecimal tarifaPorKm = new BigDecimal("1.00");
            System.out.println(carro.calcularTaxaQuilometragem(4, 350, tarifaPorKm));       // 0.00
            System.out.println(utilitario.calcularTaxaQuilometragem(4, 350, tarifaPorKm));  // 50.00
            System.out.println(van.calcularTaxaQuilometragem(4, 350, tarifaPorKm));

            System.out.println(usuario.temPerfilCliente());       // true
            System.out.println(usuario.senhaConfere("senha-teste")); // true   // false
            System.out.println(filial.getNome()); // Natal Centro
    }
}
