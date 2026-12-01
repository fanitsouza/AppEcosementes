package edu.ifam.br.ecosemente.repository;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import edu.ifam.br.ecosemente.auth.SessaoApp;
import edu.ifam.br.ecosemente.entity.Semente;

public class SementeDAO {

    private static final String PENDENTE =
            "(sincronizado_em IS NULL OR atualizado_em IS NULL OR sincronizado_em < atualizado_em)"
                    + " AND (conta_email IS NULL OR conta_email = ?)";

    private final Context context;
    private final BDEcoSemente helper;
    private SQLiteDatabase sqLiteDatabase;

    public SementeDAO(Context context){
        this.context = context.getApplicationContext();
        helper = new BDEcoSemente(this.context);
    }

    public void open() {
        sqLiteDatabase = helper.getWritableDatabase();
    }

    private void ensureOpen() {
        if (sqLiteDatabase == null || !sqLiteDatabase.isOpen()) {
            open();
        }
    }

    public void close() {
        helper.close();
    }

    @SuppressLint("Range")
    private Semente cursorToSemente(Cursor c) {
        Semente semente = new Semente();

        semente.setId(c.getLong(c.getColumnIndex("id")));
        semente.setNome(c.getString(c.getColumnIndex("nome")));
        semente.setTempoMedioColheita(c.getInt(c.getColumnIndex("tempo_medio_colheita")));

        if (c.isNull(c.getColumnIndex("nome_cientifico_id"))) {
            semente.setNomeCientificoId(null);
        } else {
            semente.setNomeCientificoId(c.getLong(c.getColumnIndex("nome_cientifico_id")));
        }

        semente.setEpocaInicio(c.getString(c.getColumnIndex("epoca_inicio")));
        semente.setEpocaFim(c.getString(c.getColumnIndex("epoca_fim")));
        semente.setTipoCultivo(c.getString(c.getColumnIndex("tipo_cultivo")));
        semente.setTamanhoPorte(c.getString(c.getColumnIndex("tamanho_porte")));
        semente.setLatitude(c.getDouble(c.getColumnIndex("latitude")));
        semente.setLongitude(c.getDouble(c.getColumnIndex("longitude")));
        semente.setCaminhoImagem(c.getString(c.getColumnIndex("caminho_imagem")));
        semente.setUuid(c.getString(c.getColumnIndex("uuid")));
        semente.setAtualizadoEm(c.getString(c.getColumnIndex("atualizado_em")));
        semente.setSincronizadoEm(c.getString(c.getColumnIndex("sincronizado_em")));
        semente.setContaEmail(c.getString(c.getColumnIndex("conta_email")));
        semente.setErroSincronizacao(c.getString(c.getColumnIndex("erro_sincronizacao")));

        return semente;
    }

    private List<Semente> listar(String sql, String[] args) {
        ensureOpen();
        List<Semente> sementes = new ArrayList<>();
        try (Cursor c = sqLiteDatabase.rawQuery(sql, args)) {
            while (c.moveToNext()) {
                sementes.add(cursorToSemente(c));
            }
        }
        return sementes;
    }

    public List<Semente> getSemente(){
        return listar("SELECT * FROM semente ORDER BY nome COLLATE NOCASE", null);
    }

    public Semente getSemente(Long id){
        List<Semente> encontradas = listar("SELECT * FROM semente WHERE id = ?", new String[]{Long.toString(id)});
        return encontradas.isEmpty() ? null : encontradas.get(0);
    }

    public List<Semente> listarPendentes(String email) {
        return listar("SELECT * FROM semente WHERE " + PENDENTE + " ORDER BY id", new String[]{email == null ? "" : email});
    }

    public Semente buscarDuplicada(String nome, String nomeCientifico, Double latitude, Double longitude, Long ignorarId) {
        if (nome == null || latitude == null || longitude == null || (latitude == 0.0 && longitude == 0.0)) {
            return null;
        }
        ensureOpen();
        String alvoPopular = MesmaArvore.normalizar(nome);
        String alvoCientifico = MesmaArvore.normalizar(nomeCientifico);
        String sql = "SELECT s.*, nc.nome AS nc_nome FROM semente s LEFT JOIN nome_cientifico nc ON nc.id = s.nome_cientifico_id"
                + " WHERE NOT (s.latitude = 0 AND s.longitude = 0)";
        try (Cursor c = sqLiteDatabase.rawQuery(sql, null)) {
            int colunaCientifico = c.getColumnIndex("nc_nome");
            while (c.moveToNext()) {
                Semente s = cursorToSemente(c);
                if (ignorarId != null && s.getId() == ignorarId) {
                    continue;
                }
                boolean mesmoPopular = alvoPopular.equals(MesmaArvore.normalizar(s.getNome()));
                boolean mesmoCientifico = !alvoCientifico.isEmpty()
                        && alvoCientifico.equals(MesmaArvore.normalizar(c.getString(colunaCientifico)));
                if ((mesmoPopular || mesmoCientifico)
                        && MesmaArvore.distanciaEmMetros(latitude, longitude, s.getLatitude(), s.getLongitude()) <= MesmaArvore.RAIO_METROS) {
                    return s;
                }
            }
        }
        return null;
    }

    public long contarPendentes(String email) {
        ensureOpen();
        String[] args = new String[]{email == null ? "" : email};
        return DatabaseUtils.queryNumEntries(sqLiteDatabase, "semente", PENDENTE, args)
                + DatabaseUtils.queryNumEntries(sqLiteDatabase, "semente_excluida", "conta_email IS NULL OR conta_email = ?", args);
    }

    private ContentValues sementeToContentValues(Semente semente) {
        ContentValues cv = new ContentValues();
        cv.put("nome", semente.getNome());
        cv.put("tempo_medio_colheita", semente.getTempoMedioColheita());
        cv.put("nome_cientifico_id", semente.getNomeCientificoId());
        cv.put("epoca_inicio", semente.getEpocaInicio());
        cv.put("epoca_fim", semente.getEpocaFim());
        cv.put("tipo_cultivo", semente.getTipoCultivo());
        cv.put("tamanho_porte", semente.getTamanhoPorte());
        cv.put("latitude", semente.getLatitude());
        cv.put("longitude", semente.getLongitude());
        cv.put("caminho_imagem", semente.getCaminhoImagem());
        cv.put("atualizado_em", DataHora.agora());
        cv.putNull("erro_sincronizacao");
        return cv;
    }

    public void insert(Semente semente){
        ensureOpen();
        ContentValues cv = sementeToContentValues(semente);
        cv.put("uuid", semente.getUuid() == null ? UUID.randomUUID().toString() : semente.getUuid());
        String email = SessaoApp.email(context);
        if (email != null && !email.isEmpty()) {
            cv.put("conta_email", email);
        }
        sqLiteDatabase.insertOrThrow("semente", null, cv);
    }

    public void update(long id, Semente semente){
        ensureOpen();
        ContentValues cv = sementeToContentValues(semente);
        sqLiteDatabase.update("semente", cv, "id = ?", new String[]{Long.toString(id)});
    }

    public void delete(long id){
        ensureOpen();
        Semente semente = getSemente(id);
        sqLiteDatabase.beginTransaction();
        try {
            if (semente != null && semente.getUuid() != null && semente.getSincronizadoEm() != null) {
                ContentValues cv = new ContentValues();
                cv.put("uuid", semente.getUuid());
                String email = semente.getContaEmail() != null ? semente.getContaEmail() : SessaoApp.email(context);
                cv.put("conta_email", email == null || email.isEmpty() ? null : email);
                cv.put("excluida_em", DataHora.agora());
                sqLiteDatabase.insertWithOnConflict("semente_excluida", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            }
            sqLiteDatabase.delete("semente", "id = ?", new String[]{Long.toString(id)});
            sqLiteDatabase.setTransactionSuccessful();
        } finally {
            sqLiteDatabase.endTransaction();
        }
    }

    public List<String> listarExclusoesPendentes(String email) {
        ensureOpen();
        List<String> uuids = new ArrayList<>();
        try (Cursor c = sqLiteDatabase.rawQuery(
                "SELECT uuid FROM semente_excluida WHERE conta_email IS NULL OR conta_email = ? ORDER BY excluida_em",
                new String[]{email == null ? "" : email})) {
            while (c.moveToNext()) {
                uuids.add(c.getString(0));
            }
        }
        return uuids;
    }

    public void confirmarExclusoes(List<String> uuids) {
        if (uuids == null || uuids.isEmpty()) {
            return;
        }
        ensureOpen();
        for (String uuid : uuids) {
            sqLiteDatabase.delete("semente_excluida", "uuid = ?", new String[]{uuid});
        }
    }

    public int reenviarAusentes(java.util.Set<String> noServidor, String email) {
        ensureOpen();
        int marcadas = 0;
        String[] args = new String[]{email == null ? "" : email};
        try (Cursor c = sqLiteDatabase.rawQuery(
                "SELECT uuid FROM semente WHERE sincronizado_em IS NOT NULL AND uuid IS NOT NULL"
                        + " AND (conta_email IS NULL OR conta_email = ?)", args)) {
            while (c.moveToNext()) {
                String uuid = c.getString(0);
                if (!noServidor.contains(uuid)) {
                    ContentValues cv = new ContentValues();
                    cv.putNull("sincronizado_em");
                    sqLiteDatabase.update("semente", cv, "uuid = ?", new String[]{uuid});
                    marcadas++;
                }
            }
        }
        return marcadas;
    }

    public void marcarSincronizada(String uuid, String atualizadoEmEnviado, String email) {
        ensureOpen();
        ContentValues cv = new ContentValues();
        cv.put("sincronizado_em", atualizadoEmEnviado);
        cv.putNull("erro_sincronizacao");
        sqLiteDatabase.update("semente", cv, "uuid = ? AND atualizado_em = ?", new String[]{uuid, atualizadoEmEnviado});
        reivindicar(uuid, email);
    }

    public void registrarErro(String uuid, String mensagem, String email) {
        ensureOpen();
        ContentValues cv = new ContentValues();
        cv.put("erro_sincronizacao", mensagem);
        sqLiteDatabase.update("semente", cv, "uuid = ?", new String[]{uuid});
        reivindicar(uuid, email);
    }

    private void reivindicar(String uuid, String email) {
        if (email == null || email.isEmpty()) {
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("conta_email", email);
        sqLiteDatabase.update("semente", cv, "uuid = ? AND conta_email IS NULL", new String[]{uuid});
    }
}
