public class ClienteComHistoricoException extends Exception {

    public ClienteComHistoricoException(Throwable causa) {
        super("O cliente possui histórico de locação e não pode ser removido.", causa);
    }
}