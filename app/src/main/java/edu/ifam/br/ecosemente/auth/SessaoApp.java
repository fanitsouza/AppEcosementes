package edu.ifam.br.ecosemente.auth;

import android.content.Context;
import android.content.SharedPreferences;

import edu.ifam.br.ecosemente.dto.SessaoDTO;
import edu.ifam.br.ecosemente.dto.UsuarioDTO;

public final class SessaoApp {

    private static final String ARQUIVO = "ecosemente_sessao";
    private static final String TOKEN = "token";
    private static final String EXPIRA_EM = "expiraEm";
    private static final String NOME = "nome";
    private static final String EMAIL = "email";
    private static final String CONTA_ECOSEMENTE = "contaEcoSemente";

    private SessaoApp() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
    }

    public static void salvar(Context context, SessaoDTO sessao) {
        UsuarioDTO usuario = sessao.getUsuario();
        prefs(context).edit()
                .putString(TOKEN, sessao.getToken())
                .putString(EXPIRA_EM, sessao.getExpiraEm())
                .putString(NOME, usuario == null ? null : usuario.getNome())
                .putString(EMAIL, usuario == null ? null : usuario.getEmail())
                .putBoolean(CONTA_ECOSEMENTE, usuario != null && usuario.isContaEcoSemente())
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
        return token(context) != null;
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

    public static void encerrar(Context context) {
        prefs(context).edit().clear().apply();
    }
}
