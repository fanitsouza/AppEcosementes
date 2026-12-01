package edu.ifam.br.ecosemente.interfaces;

import edu.ifam.br.ecosemente.dto.SyncDTO;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

public interface SyncAPI {

    @POST("sync/matrizes")
    Call<SyncDTO.Resposta> enviarMatrizes(@Body SyncDTO.Requisicao requisicao);

    @GET("sync/status")
    Call<SyncDTO.Status> status();
}
