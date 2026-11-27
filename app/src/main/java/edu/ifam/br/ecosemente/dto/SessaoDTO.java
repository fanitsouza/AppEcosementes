package edu.ifam.br.ecosemente.dto;

public class SessaoDTO {

    public static final String ORIGEM_ECOSEMENTE = "ECOSEMENTE";

    private String token;
    private String expiraEm;
    private UsuarioDTO usuario;

    public String getToken() { return token; }
    public String getExpiraEm() { return expiraEm; }
    public UsuarioDTO getUsuario() { return usuario; }
}
