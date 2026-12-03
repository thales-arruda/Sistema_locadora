import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class PagamentoCartao extends Pagamento {
    private final int quantidadeParcelas;

    public PagamentoCartao(BigDecimal valorTotal, int quantidadeParcelas) {
        super(valorTotal);
        if (quantidadeParcelas < 1 || quantidadeParcelas > 3) {
            throw new IllegalArgumentException("O cartão aceita de 1 a 3 parcelas.");
        }
        this.quantidadeParcelas = quantidadeParcelas;
    }

    @Override
    public List<BigDecimal> gerarParcelas() {
        List<BigDecimal> parcelas = new ArrayList<>();
        BigDecimal parcelaBase = getValorTotal().divide(
                BigDecimal.valueOf(quantidadeParcelas), 2, RoundingMode.DOWN
        );
        BigDecimal restante = getValorTotal();

        for (int i = 1; i < quantidadeParcelas; i++) {
            parcelas.add(parcelaBase);
            restante = restante.subtract(parcelaBase);
        }
        parcelas.add(restante);
        return parcelas;
    }
}