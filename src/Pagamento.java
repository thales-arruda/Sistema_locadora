import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public abstract class Pagamento {
    private final BigDecimal valorTotal;

    protected Pagamento(BigDecimal valorTotal) {
        if (valorTotal == null || valorTotal.signum() < 0) {
            throw new IllegalArgumentException("Informe um valor total não negativo.");
        }
        this.valorTotal = valorTotal.setScale(2, RoundingMode.UNNECESSARY);
    }

    public BigDecimal getValorTotal() {
        return valorTotal;
    }

    public abstract List<BigDecimal> gerarParcelas();
}