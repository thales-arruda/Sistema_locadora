import java.math.BigDecimal;

public class CarroPasseio extends Veiculo {
    private static final int FRANQUIA_KM_POR_DIARIA = 100;

    private int quantidadeLugares;
    private int capacidadePortaMalasLitros;
    private TipoCarroceria carroceria;

    public CarroPasseio(int id, String placa, String marca, String modelo,
                        int ano, int quilometragemAtual, BigDecimal valorDiaria,
                        int quantidadeLugares, int capacidadePortaMalasLitros,
                        TipoCarroceria carroceria) {
        // Envia os dados comuns para o construtor de Veiculo.
        super(id, placa, marca, modelo, ano, quilometragemAtual, valorDiaria);

        if (quantidadeLugares <= 0 || capacidadePortaMalasLitros < 0) {
            throw new IllegalArgumentException("Quantidade de lugares ou porta-malas inválido.");
        }
        if (carroceria == null) {
            throw new IllegalArgumentException("Informe o tipo de carroceria.");
        }

        this.quantidadeLugares = quantidadeLugares;
        this.capacidadePortaMalasLitros = capacidadePortaMalasLitros;
        this.carroceria = carroceria;
    }

    @Override
    public int calcularFranquiaKm(int dias) {
        if (dias <= 0) {
            throw new IllegalArgumentException("A quantidade de diárias deve ser positiva.");
        }

        return FRANQUIA_KM_POR_DIARIA * dias;
    }

    public int getQuantidadeLugares() { return quantidadeLugares; }
    public int getCapacidadePortaMalasLitros() { return capacidadePortaMalasLitros; }
    public TipoCarroceria getCarroceria() { return carroceria; }
}