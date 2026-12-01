package edu.ifam.br.ecosemente.interfaces;

import edu.ifam.br.ecosemente.dto.SyncDTO;
import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

public interface SyncAPI {

    @POST("sync/matrizes")
    Call<SyncDTO.Resposta> enviarMatrizes(@Body SyncDTO.Requisicao requisicao);

    @GET("sync/matrizes/uuids")
    Call<List<String>> uuidsNoServidor();

    @GET("sync/status")
    Call<SyncDTO.Status> status();
}
