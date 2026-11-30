import java.math.BigDecimal;

public abstract class Veiculo {
    private final int id;
    private String placa;
    private String marca;
    private String modelo;
    private int ano;
    private int quilometragemAtual;
    private BigDecimal valorDiaria;
    private SituacaoVeiculo situacao;

    protected Veiculo(int id, String placa, String marca, String modelo,
                      int ano, int quilometragemAtual, BigDecimal valorDiaria) {
        if (quilometragemAtual < 0) {
            throw new IllegalArgumentException("A quilometragem não pode ser negativa.");
        }
        if (valorDiaria == null || valorDiaria.signum() <= 0) {
            throw new IllegalArgumentException("O valor da diária deve ser positivo.");
        }

        this.id = id;
        this.placa = placa;
        this.marca = marca;
        this.modelo = modelo;
        this.ano = ano;
        this.quilometragemAtual = quilometragemAtual;
        this.valorDiaria = valorDiaria;
        this.situacao = SituacaoVeiculo.DISPONIVEL;
    }

    public boolean disponivelParaRetirada() {
        return situacao == SituacaoVeiculo.DISPONIVEL;
    }

    public void registrarRetirada() {
        if (!disponivelParaRetirada()) {
            throw new IllegalStateException("O veículo não está disponível para retirada.");
        }
        situacao = SituacaoVeiculo.ALUGADO;
    }

    public void registrarRetorno(int quilometragemFinal) {
        if (situacao != SituacaoVeiculo.ALUGADO) {
            throw new IllegalStateException("O veículo não está alugado.");
        }
        if (quilometragemFinal < quilometragemAtual) {
            throw new IllegalArgumentException("A quilometragem final é menor que a atual.");
        }

        quilometragemAtual = quilometragemFinal;
        situacao = SituacaoVeiculo.DISPONIVEL;
    }

    // Cada subclasse define sua própria franquia.
    public abstract int calcularFranquiaKm(int dias);

    // Todos os veículos usam a mesma fórmula para cobrar o excedente.
    public BigDecimal calcularTaxaQuilometragem(int dias, int kmRodados,
                                               BigDecimal tarifaPorKm) {
        if (dias <= 0 || kmRodados < 0) {
            throw new IllegalArgumentException("Quantidade de diárias ou quilometragem inválida.");
        }
        if (tarifaPorKm == null || tarifaPorKm.signum() < 0) {
            throw new IllegalArgumentException("Tarifa por quilômetro inválida.");
        }

        int franquia = calcularFranquiaKm(dias);
        int kmExcedentes = Math.max(0, kmRodados - franquia);
        return tarifaPorKm.multiply(BigDecimal.valueOf(kmExcedentes));
    }

    public int getId() { return id; }
    public String getPlaca() { return placa; }
    public String getMarca() { return marca; }
    public String getModelo() { return modelo; }
    public int getAno() { return ano; }
    public int getQuilometragemAtual() { return quilometragemAtual; }
    public BigDecimal getValorDiaria() { return valorDiaria; }
    public SituacaoVeiculo getSituacao() { return situacao; }
}