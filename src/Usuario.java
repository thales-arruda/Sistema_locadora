public class Usuario {
    private final int id;
    private String nome;
    private final String email;
    private String telefone;
    private final String senha;
    private Cliente cliente;

    public Usuario(int id, String nome, String email, String telefone, String senha) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Informe o e-mail.");
        }
        if (senha == null || senha.isEmpty()) {
            throw new IllegalArgumentException("Informe a senha.");
        }

        this.id = id;
        this.nome = nome;
        this.email = email.trim();
        this.telefone = telefone;
        this.senha = senha;
    }

    public void atualizarDados(String nome, String telefone) {
        this.nome = nome;
        this.telefone = telefone;
    }

    public boolean senhaConfere(String senhaInformada) {
        return senha.equals(senhaInformada);
    }

    public boolean temPerfilCliente() {
        return cliente != null;
    }

    void vincularCliente(Cliente cliente) {
        if (temPerfilCliente()) {
            throw new IllegalStateException("Esta conta já tem um cadastro de cliente.");
        }
        this.cliente = cliente;
    }

    public int getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getTelefone() { return telefone; }
}