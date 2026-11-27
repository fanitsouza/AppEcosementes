package edu.ifam.br.ecosemente.dto;

public class CadastroDTO {

    private final String nome;
    private final String email;
    private final String senha;
    private final String origem = SessaoDTO.ORIGEM_ECOSEMENTE;

    public CadastroDTO(String nome, String email, String senha) {
        this.nome = nome;
        this.email = email;
        this.senha = senha;
    }

    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenha() { return senha; }
    public String getOrigem() { return origem; }
}
