package edu.ifam.br.ecosemente.auth;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import java.util.Map;

import edu.ifam.br.ecosemente.dto.SessaoDTO;
import edu.ifam.br.ecosemente.dto.UsuarioDTO;

public final class SessaoApp {

    private static final String ARQUIVO_ANTIGO = "ecosemente_sessao";
    private static final String ARQUIVO = "ecosemente_sessao_segura";
    private static final String TOKEN = "token";
    private static final String EXPIRA_EM = "expiraEm";
    private static final String NOME = "nome";
    private static final String EMAIL = "email";
    private static final String CONTA_ECOSEMENTE = "contaEcoSemente";
    private static final String PRECISA_ENTRAR_DE_NOVO = "precisaEntrarDeNovo";
    private static final String ULTIMA_SINCRONIZACAO = "ultimaSincronizacao";
    private static final String ULTIMO_RESULTADO = "ultimoResultado";

    private static SharedPreferences prefs;

    private SessaoApp() {
    }

    private static synchronized SharedPreferences prefs(Context context) {
        if (prefs == null) {
            Context app = context.getApplicationContext();
            prefs = abrirCriptografado(app);
            migrarArquivoAntigo(app, prefs);
        }
        return prefs;
    }

    private static SharedPreferences abrirCriptografado(Context app) {
        try {
            String chave = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            return EncryptedSharedPreferences.create(ARQUIVO, chave, app,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (Exception e) {
            Log.w("SessaoApp", "Armazenamento criptografado indisponível; usando o privado do app", e);
            return app.getSharedPreferences(ARQUIVO + "_privado", Context.MODE_PRIVATE);
        }
    }

    private static void migrarArquivoAntigo(Context app, SharedPreferences destino) {
        SharedPreferences antigo = app.getSharedPreferences(ARQUIVO_ANTIGO, Context.MODE_PRIVATE);
        Map<String, ?> valores = antigo.getAll();
        if (valores.isEmpty()) {
            return;
        }
        SharedPreferences.Editor editor = destino.edit();
        for (Map.Entry<String, ?> e : valores.entrySet()) {
            if (e.getValue() instanceof String) {
                editor.putString(e.getKey(), (String) e.getValue());
            } else if (e.getValue() instanceof Boolean) {
                editor.putBoolean(e.getKey(), (Boolean) e.getValue());
            }
        }
        editor.apply();
        antigo.edit().clear().apply();
    }

    public static void salvar(Context context, SessaoDTO sessao) {
        UsuarioDTO usuario = sessao.getUsuario();
        prefs(context).edit()
                .putString(TOKEN, sessao.getToken())
                .putString(EXPIRA_EM, sessao.getExpiraEm())
                .putString(NOME, usuario == null ? null : usuario.getNome())
                .putString(EMAIL, usuario == null ? null : usuario.getEmail())
                .putBoolean(CONTA_ECOSEMENTE, usuario != null && usuario.isContaEcoSemente())
                .putBoolean(PRECISA_ENTRAR_DE_NOVO, false)
                .apply();
    }

    public static void atualizarUsuario(Context context, UsuarioDTO usuario) {
        if (usuario == null || !estaLogado(context)) {
            return;
        }
        prefs(context).edit()
                .putString(NOME, usuario.getNome())
                .putString(EMAIL, usuario.getEmail())
                .putBoolean(CONTA_ECOSEMENTE, usuario.isContaEcoSemente())
                .apply();
    }

    public static boolean estaLogado(Context context) {
        return token(context) != null && email(context) != null && !email(context).isEmpty();
    }

    public static String token(Context context) {
        return prefs(context).getString(TOKEN, null);
    }

    public static String nome(Context context) {
        return prefs(context).getString(NOME, "");
    }

    public static String email(Context context) {
        return prefs(context).getString(EMAIL, "");
    }

    public static boolean contaEcoSemente(Context context) {
        return prefs(context).getBoolean(CONTA_ECOSEMENTE, false);
    }

    public static void exigirNovoLogin(Context context) {
        prefs(context).edit().putBoolean(PRECISA_ENTRAR_DE_NOVO, true).apply();
    }

    public static boolean precisaEntrarDeNovo(Context context) {
        return prefs(context).getBoolean(PRECISA_ENTRAR_DE_NOVO, false);
    }

    public static void registrarSincronizacao(Context context, String quando, String resultado) {
        SharedPreferences.Editor editor = prefs(context).edit().putString(ULTIMO_RESULTADO, resultado);
        if (quando != null) {
            editor.putString(ULTIMA_SINCRONIZACAO, quando);
        }
        editor.apply();
    }

    public static String ultimaSincronizacao(Context context) {
        return prefs(context).getString(ULTIMA_SINCRONIZACAO, null);
    }

    public static String ultimoResultado(Context context) {
        return prefs(context).getString(ULTIMO_RESULTADO, null);
    }

    public static void encerrar(Context context) {
        prefs(context).edit().clear().apply();
    }
}
