package edu.ifam.br.ecosemente.repository;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class DataHora {

    private static final String FORMATO_ISO = "yyyy-MM-dd'T'HH:mm:ss";
    private static final String FORMATO_TELA = "dd/MM/yyyy 'às' HH:mm";

    private DataHora() {
    }

    public static String agora() {
        return new SimpleDateFormat(FORMATO_ISO, Locale.US).format(new Date());
    }

    public static String paraTela(String iso) {
        if (iso == null || iso.isEmpty()) {
            return null;
        }
        String semFracao = iso.length() > 19 ? iso.substring(0, 19) : iso;
        try {
            Date data = new SimpleDateFormat(FORMATO_ISO, Locale.US).parse(semFracao);
            return data == null ? iso : new SimpleDateFormat(FORMATO_TELA, new Locale("pt", "BR")).format(data);
        } catch (ParseException e) {
            return iso;
        }
    }
}
