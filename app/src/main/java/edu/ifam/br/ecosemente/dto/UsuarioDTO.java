package edu.ifam.br.ecosemente.dto;

public class UsuarioDTO {

    private String nome;
    private String email;
    private String cargo;
    private boolean contaEcoSemente;

    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getCargo() { return cargo; }
    public boolean isContaEcoSemente() { return contaEcoSemente; }
}
