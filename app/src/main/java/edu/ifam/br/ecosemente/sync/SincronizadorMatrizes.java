package edu.ifam.br.ecosemente.sync;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import edu.ifam.br.ecosemente.R;
import edu.ifam.br.ecosemente.auth.SessaoApp;
import edu.ifam.br.ecosemente.dto.SyncDTO;
import edu.ifam.br.ecosemente.entity.NomeCientifico;
import edu.ifam.br.ecosemente.entity.Semente;
import edu.ifam.br.ecosemente.interfaces.SyncAPI;
import edu.ifam.br.ecosemente.repository.DataHora;
import edu.ifam.br.ecosemente.repository.NomeCientificoDAO;
import edu.ifam.br.ecosemente.repository.SementeDAO;
import edu.ifam.br.ecosemente.service.SementeiraService;
import retrofit2.Response;

public final class SincronizadorMatrizes {

    public static final int MAX_POR_ENVIO = 500;

    public enum Situacao { CONCLUIDA, NADA_PENDENTE, SEM_INTERNET, PRECISA_ENTRAR, CONTA_SEM_VINCULO, FALHOU, EM_ANDAMENTO }

    public static final class Resultado {
        public final Situacao situacao;
        public final int enviadas;
        public final int erros;
        public final String mensagem;

        Resultado(Situacao situacao, int enviadas, int erros, String mensagem) {
            this.situacao = situacao;
            this.enviadas = enviadas;
            this.erros = erros;
            this.mensagem = mensagem;
        }
    }

    public interface Retorno {
        void concluiu(Resultado resultado);
    }

    private static final ExecutorService FILA = Executors.newSingleThreadExecutor();
    private static final AtomicBoolean RODANDO = new AtomicBoolean(false);
    private static final Handler PRINCIPAL = new Handler(Looper.getMainLooper());

    private SincronizadorMatrizes() {
    }

    public static boolean temInternet(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return cm.getActiveNetwork() != null;
        }
        NetworkInfo info = cm.getActiveNetworkInfo();
        return info != null && info.isConnected();
    }

    public static void sincronizar(Context context, @Nullable Retorno retorno) {
        final Context app = context.getApplicationContext();
        if (!RODANDO.compareAndSet(false, true)) {
            entregar(retorno, new Resultado(Situacao.EM_ANDAMENTO, 0, 0, app.getString(R.string.sync_em_andamento)));
            return;
        }
        FILA.execute(() -> {
            Resultado resultado;
            try {
                resultado = executar(app);
            } catch (RuntimeException e) {
                resultado = new Resultado(Situacao.FALHOU, 0, 0, app.getString(R.string.error_unexpected));
            } finally {
                RODANDO.set(false);
            }
            entregar(retorno, resultado);
        });
    }

    private static void entregar(@Nullable Retorno retorno, Resultado resultado) {
        if (retorno != null) {
            PRINCIPAL.post(() -> retorno.concluiu(resultado));
        }
    }

    private static Resultado executar(Context app) {
        if (!SessaoApp.estaLogado(app)) {
            return new Resultado(Situacao.PRECISA_ENTRAR, 0, 0, app.getString(R.string.sync_precisa_entrar));
        }
        if (SessaoApp.precisaEntrarDeNovo(app)) {
            return new Resultado(Situacao.PRECISA_ENTRAR, 0, 0, app.getString(R.string.sync_precisa_entrar));
        }
        String email = SessaoApp.email(app);
        SementeDAO sementeDAO = new SementeDAO(app);
        NomeCientificoDAO nomeDAO = new NomeCientificoDAO(app);
        try {
            SyncAPI api = SementeiraService.createService(app, SyncAPI.class);
            if (temInternet(app)) {
                Resultado problema = conferirServidor(app, api, sementeDAO, email);
                if (problema != null) {
                    return problema;
                }
            }

            List<Semente> pendentes = sementeDAO.listarPendentes(email);
            List<String> exclusoes = sementeDAO.listarExclusoesPendentes(email);
            if (exclusoes.size() > MAX_POR_ENVIO) {
                exclusoes = new ArrayList<>(exclusoes.subList(0, MAX_POR_ENVIO));
            }
            if (pendentes.isEmpty() && exclusoes.isEmpty()) {
                return new Resultado(Situacao.NADA_PENDENTE, 0, 0, app.getString(R.string.sync_tudo_em_dia));
            }
            if (!temInternet(app)) {
                return new Resultado(Situacao.SEM_INTERNET, 0, 0, app.getString(R.string.sync_sem_internet));
            }

            int enviadas = 0;
            int erros = 0;
            int removidas = 0;
            String ultimoErro = null;
            for (int inicio = 0; inicio == 0 || inicio < pendentes.size(); inicio += MAX_POR_ENVIO) {
                List<Semente> lote = pendentes.subList(Math.min(inicio, pendentes.size()), Math.min(pendentes.size(), inicio + MAX_POR_ENVIO));
                List<String> exclusoesDoLote = inicio == 0 ? exclusoes : new ArrayList<>();
                Map<String, String> versaoEnviada = new HashMap<>();
                List<SyncDTO.Matriz> matrizes = new ArrayList<>();
                for (Semente s : lote) {
                    SyncDTO.Matriz m = paraMatriz(s, nomeDAO);
                    matrizes.add(m);
                    versaoEnviada.put(m.getUuid(), m.getAtualizadoEm());
                }

                Response<SyncDTO.Resposta> resposta;
                try {
                    resposta = api.enviarMatrizes(new SyncDTO.Requisicao(dispositivo(), matrizes, exclusoesDoLote)).execute();
                } catch (IOException e) {
                    return parcial(app, enviadas, erros, Situacao.SEM_INTERNET, app.getString(R.string.sync_sem_internet));
                }

                if (resposta.code() == 401) {
                    SessaoApp.exigirNovoLogin(app);
                    return parcial(app, enviadas, erros, Situacao.PRECISA_ENTRAR, app.getString(R.string.sync_precisa_entrar));
                }
                if (resposta.code() == 403) {
                    return parcial(app, enviadas, erros, Situacao.CONTA_SEM_VINCULO,
                            SementeiraService.mensagemDeErro(resposta, app.getString(R.string.sync_conta_sem_vinculo)));
                }
                if (!resposta.isSuccessful() || resposta.body() == null) {
                    return parcial(app, enviadas, erros, Situacao.FALHOU,
                            SementeiraService.mensagemDeErro(resposta, app.getString(R.string.error_unexpected)));
                }

                List<String> confirmadas = resposta.body().getExclusoesConfirmadas();
                if (confirmadas != null) {
                    sementeDAO.confirmarExclusoes(confirmadas);
                    removidas += confirmadas.size();
                }

                List<SyncDTO.Resultado> resultados = resposta.body().getResultados();
                if (resultados != null) {
                    for (SyncDTO.Resultado r : resultados) {
                        if (r.getUuid() == null) {
                            continue;
                        }
                        if ("ERRO".equals(r.getSituacao())) {
                            sementeDAO.registrarErro(r.getUuid(), r.getMensagem(), email);
                            erros++;
                            ultimoErro = r.getMensagem();
                        } else {
                            sementeDAO.marcarSincronizada(r.getUuid(), versaoEnviada.get(r.getUuid()), email);
                            enviadas++;
                        }
                    }
                }
            }
            String mensagem = erros == 0
                    ? app.getResources().getQuantityString(R.plurals.sync_enviadas, enviadas, enviadas)
                    : app.getString(R.string.sync_com_erros, enviadas, erros, ultimoErro);
            if (removidas > 0) {
                String exclusoesTexto = app.getResources().getQuantityString(R.plurals.sync_exclusoes, removidas, removidas);
                mensagem = enviadas == 0 && erros == 0 ? exclusoesTexto : mensagem + " " + exclusoesTexto;
            }
            SessaoApp.registrarSincronizacao(app, DataHora.agora(), mensagem);
            return new Resultado(erros == 0 ? Situacao.CONCLUIDA : Situacao.FALHOU, enviadas, erros, mensagem);
        } finally {
            sementeDAO.close();
            nomeDAO.close();
        }
    }

    private static Resultado conferirServidor(Context app, SyncAPI api, SementeDAO sementeDAO, String email) {
        Response<List<String>> resposta;
        try {
            resposta = api.uuidsNoServidor().execute();
        } catch (IOException e) {
            return null;
        }
        if (resposta.code() == 401) {
            SessaoApp.exigirNovoLogin(app);
            return new Resultado(Situacao.PRECISA_ENTRAR, 0, 0, app.getString(R.string.sync_precisa_entrar));
        }
        if (resposta.isSuccessful() && resposta.body() != null) {
            sementeDAO.reenviarAusentes(new java.util.HashSet<>(resposta.body()), email);
        }
        return null;
    }

    private static Resultado parcial(Context app, int enviadas, int erros, Situacao situacao, String mensagem) {
        SessaoApp.registrarSincronizacao(app, enviadas > 0 ? DataHora.agora() : null, mensagem);
        return new Resultado(situacao, enviadas, erros, mensagem);
    }

    private static SyncDTO.Matriz paraMatriz(Semente s, NomeCientificoDAO nomeDAO) {
        String nomeCientifico = null;
        if (s.getNomeCientificoId() != null) {
            NomeCientifico nc = nomeDAO.buscarPorId(s.getNomeCientificoId());
            nomeCientifico = nc == null ? null : nc.getNome();
        }
        boolean semCoordenadas = s.getLatitude() == null || s.getLongitude() == null
                || (s.getLatitude() == 0.0 && s.getLongitude() == 0.0);
        return new SyncDTO.Matriz(
                s.getUuid(),
                s.getNome(),
                nomeCientifico,
                s.getTempoMedioColheita(),
                vazioParaNulo(s.getEpocaInicio()),
                vazioParaNulo(s.getEpocaFim()),
                vazioParaNulo(s.getTipoCultivo()),
                vazioParaNulo(s.getTamanhoPorte()),
                semCoordenadas ? null : s.getLatitude(),
                semCoordenadas ? null : s.getLongitude(),
                s.getAtualizadoEm());
    }

    private static String vazioParaNulo(String valor) {
        return valor == null || valor.trim().isEmpty() ? null : valor.trim();
    }

    private static String dispositivo() {
        String nome = (Build.MANUFACTURER + " " + Build.MODEL).trim();
        return nome.length() > 100 ? nome.substring(0, 100) : nome;
    }
}
