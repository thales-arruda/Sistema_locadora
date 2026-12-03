import java.math.BigDecimal;

public class TestePagamento {
    public static void main(String[] args) {
        BigDecimal total = new BigDecimal("100.00");

        Pagamento pix = new PagamentoPix(total);
        Pagamento cartao = new PagamentoCartao(total, 3);

        System.out.println("Pix: " + pix.gerarParcelas());
        System.out.println("Cartão: " + cartao.gerarParcelas());
    }
}