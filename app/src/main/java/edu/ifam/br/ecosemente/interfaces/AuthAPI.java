package edu.ifam.br.ecosemente.interfaces;

import edu.ifam.br.ecosemente.dto.CadastroDTO;
import edu.ifam.br.ecosemente.dto.LoginDTO;
import edu.ifam.br.ecosemente.dto.SessaoDTO;
import edu.ifam.br.ecosemente.dto.UsuarioDTO;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

public interface AuthAPI {

    @POST("auth/login")
    Call<SessaoDTO> entrar(@Body LoginDTO login);

    @POST("auth/cadastro")
    Call<SessaoDTO> cadastrar(@Body CadastroDTO cadastro);

    @GET("auth/me")
    Call<UsuarioDTO> eu();
}
