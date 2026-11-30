import java.math.BigDecimal;

public class Van extends Veiculo {
    private static final int FRANQUIA_KM_POR_LOCACAO = 300;
    private int quantidadeLugares;

    public Van(int id, String placa, String marca, String modelo,
               int ano, int quilometragemAtual, BigDecimal valorDiaria,
               int quantidadeLugares) {
        super(id, placa, marca, modelo, ano, quilometragemAtual, valorDiaria);

        if (quantidadeLugares <= 0) {
            throw new IllegalArgumentException("A quantidade de lugares deve ser positiva.");
        }
        this.quantidadeLugares = quantidadeLugares;
    }
    @Override
    public int calcularFranquiaKm(int dias) {
        if (dias <= 0) {
            throw new IllegalArgumentException("A quantidade de diárias deve ser positiva.");
        }
        return FRANQUIA_KM_POR_LOCACAO;
    }

    public int getQuantidadeLugares() { return quantidadeLugares; }
}