package edu.ifam.br.ecosemente.dto;

public class LoginDTO {

    private final String email;
    private final String senha;
    private final String origem = SessaoDTO.ORIGEM_ECOSEMENTE;

    public LoginDTO(String email, String senha) {
        this.email = email;
        this.senha = senha;
    }

    public String getEmail() { return email; }
    public String getSenha() { return senha; }
    public String getOrigem() { return origem; }
}
