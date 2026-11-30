import java.math.BigDecimal;

public class Utilitario extends Veiculo {
    private static final int FRANQUIA_KM_POR_LOCACAO = 200;

    private int capacidadeCargaKg;
    private int volumeCargaLitros;

    public Utilitario(int id, String placa, String marca, String modelo,
                      int ano, int quilometragemAtual, BigDecimal valorDiaria,
                      int capacidadeCargaKg, int volumeCargaLitros) {
        super(id, placa, marca, modelo, ano, quilometragemAtual, valorDiaria);

        if (capacidadeCargaKg <= 0 || volumeCargaLitros <= 0) {
            throw new IllegalArgumentException(
                "A capacidade e o volume estão com números negativo!"
            );
        }

        this.capacidadeCargaKg = capacidadeCargaKg;
        this.volumeCargaLitros = volumeCargaLitros;
    }

    @Override
    public int calcularFranquiaKm(int dias) {
        if (dias <= 0) {
            throw new IllegalArgumentException("A diária está com número negativo");
        }
        return FRANQUIA_KM_POR_LOCACAO;
    }

    public int getCapacidadeCargaKg() { return capacidadeCargaKg; }
    public int getVolumeCargaLitros() { return volumeCargaLitros; }
}