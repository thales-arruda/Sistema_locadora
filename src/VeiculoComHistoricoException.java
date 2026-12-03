public class VeiculoComHistoricoException extends Exception {

    public VeiculoComHistoricoException(String placa, Throwable causa) {
        super("O veículo com a placa " + placa
                + " possui contrato de locação e não pode ser removido.", causa);
    }
}