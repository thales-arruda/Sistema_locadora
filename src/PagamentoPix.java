import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

public class PagamentoPix extends Pagamento {
    public PagamentoPix(BigDecimal valorTotal) {
        super(valorTotal);
    }

    @Override
    public List<BigDecimal> gerarParcelas() {
        return Collections.singletonList(getValorTotal());
    }
}