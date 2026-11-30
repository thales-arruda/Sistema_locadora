import java.time.LocalDate;

public class Cliente {
    private final int id;
    private String cnh;
    private LocalDate validadeCnh;

    private final Usuario usuario;

        public Cliente(int id, Usuario usuario, String cnh, LocalDate validadeCnh) {
        if (usuario == null) {
            throw new IllegalArgumentException("Informe a conta do cliente.");
        }

        this.id = id;
        this.usuario = usuario;
        atualizarCnh(cnh, validadeCnh);
        usuario.vincularCliente(this);
}
public Usuario getUsuario() { return usuario; }

    public boolean temCnhValidaEm(LocalDate data) {
        if (data == null) {
            throw new IllegalArgumentException("Informe a data da retirada.");
        }
        return !data.isAfter(validadeCnh);
    }

    public void atualizarCnh(String cnh, LocalDate validadeCnh) {
        if (cnh == null || cnh.trim().isEmpty()) {
            throw new IllegalArgumentException("Informe o número da CNH.");
        }
        if (validadeCnh == null) {
            throw new IllegalArgumentException("Informe a validade da CNH.");
        }

        this.cnh = cnh.trim();
        this.validadeCnh = validadeCnh;
    }

    public int getId() { return id; }
    public String getCnh() { return cnh; }
    public LocalDate getValidadeCnh() { return validadeCnh; }
}