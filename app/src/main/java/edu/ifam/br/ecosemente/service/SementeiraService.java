package edu.ifam.br.ecosemente.service;

import android.content.Context;

import com.google.gson.Gson;

import edu.ifam.br.ecosemente.BuildConfig;
import edu.ifam.br.ecosemente.auth.SessaoApp;
import edu.ifam.br.ecosemente.dto.ErroDTO;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.ResponseBody;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class SementeiraService {

    private static Retrofit retrofit;

    private SementeiraService() {
    }

    public static synchronized <S> S createService(Context context, Class<S> serviceClass) {
        if (retrofit == null) {
            final Context app = context.getApplicationContext();
            OkHttpClient cliente = new OkHttpClient.Builder()
                    .addInterceptor(chain -> {
                        Request original = chain.request();
                        String token = SessaoApp.token(app);
                        String caminho = original.url().encodedPath();
                        boolean rotaPublica = caminho.endsWith("/auth/login") || caminho.endsWith("/auth/cadastro");
                        if (token == null || rotaPublica || original.header("Authorization") != null) {
                            return chain.proceed(original);
                        }
                        return chain.proceed(original.newBuilder()
                                .header("Authorization", "Bearer " + token)
                                .build());
                    })
                    .build();
            retrofit = new Retrofit.Builder()
                    .baseUrl(BuildConfig.SEMENTEIRA_URL)
                    .client(cliente)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit.create(serviceClass);
    }

    public static String mensagemDeErro(Response<?> resposta, String padrao) {
        ResponseBody corpo = resposta.errorBody();
        if (corpo == null) {
            return padrao;
        }
        try {
            ErroDTO erro = new Gson().fromJson(corpo.charStream(), ErroDTO.class);
            if (erro != null && erro.getMensagem() != null && !erro.getMensagem().isEmpty()) {
                return erro.getMensagem();
            }
        } catch (RuntimeException ignorada) {
            return padrao;
        } finally {
            corpo.close();
        }
        return padrao;
    }
}
