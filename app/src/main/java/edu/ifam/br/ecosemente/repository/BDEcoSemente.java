package edu.ifam.br.ecosemente.repository;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.UUID;

public class BDEcoSemente extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "ecosementedb";

    private static final int DATABASE_VERSION = 10;

    public BDEcoSemente(Context context){
        super(context, DATABASE_NAME, null,DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.execSQL("PRAGMA foreign_keys=ON");
    }

    @Override
    public void onCreate(SQLiteDatabase sqLiteDatabase) {
        sqLiteDatabase.execSQL(
                "CREATE TABLE comprador (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "cpf_cnpj TEXT," +
                        "email TEXT," +
                        "nome TEXT," +
                        "telefone TEXT)"
        );

        sqLiteDatabase.execSQL(
                "CREATE TABLE venda (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "data_venda TEXT ," +
                        "valor_total REAL," +
                        "comprador_id INTEGER," +
                        "FOREIGN KEY (comprador_id) REFERENCES comprador(id))"
        );

        sqLiteDatabase.execSQL(
                "CREATE TABLE nome_cientifico (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "nome TEXT NOT NULL UNIQUE,"+
                        "nome_popular TEXT)"
        );

        sqLiteDatabase.execSQL(
                "CREATE TABLE semente (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "nome TEXT," +
                        "nome_cientifico_id INTEGER," +
                        "epoca_inicio TEXT," +
                        "epoca_fim TEXT," +
                        "tipo_cultivo TEXT," +
                        "tempo_medio_colheita INTEGER," +
                        "tamanho_porte TEXT," +
                        "latitude REAL," +
                        "longitude REAL," +
                        "caminho_imagem TEXT," +
                        "uuid TEXT," +
                        "atualizado_em TEXT," +
                        "sincronizado_em TEXT," +
                        "conta_email TEXT," +
                        "erro_sincronizacao TEXT," +
                        "FOREIGN KEY (nome_cientifico_id) REFERENCES nome_cientifico(id))"
        );
        sqLiteDatabase.execSQL("CREATE UNIQUE INDEX idx_semente_uuid ON semente(uuid)");
        criarTabelaExclusoes(sqLiteDatabase);

        sqLiteDatabase.execSQL(
                "CREATE TABLE item_venda (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "preco_item REAL," +
                        "quantidade INTEGER," +
                        "semente_id INTEGER," +
                        "venda_id INTEGER," +
                        "FOREIGN KEY (semente_id) REFERENCES semente(id)," +
                        "FOREIGN KEY (venda_id) REFERENCES venda(id))"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 8) {
            db.execSQL("DROP TABLE IF EXISTS item_venda");
            db.execSQL("DROP TABLE IF EXISTS semente");
            db.execSQL("DROP TABLE IF EXISTS venda");
            db.execSQL("DROP TABLE IF EXISTS comprador");
            db.execSQL("DROP TABLE IF EXISTS nome_cientifico");
            onCreate(db);
            return;
        }
        if (oldVersion < 9) {
            migrarParaVersao9(db);
        }
        if (oldVersion < 10) {
            criarTabelaExclusoes(db);
        }
    }

    private void criarTabelaExclusoes(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS semente_excluida (" +
                "uuid TEXT PRIMARY KEY," +
                "conta_email TEXT," +
                "excluida_em TEXT)");
    }

    private void migrarParaVersao9(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE semente ADD COLUMN uuid TEXT");
        db.execSQL("ALTER TABLE semente ADD COLUMN atualizado_em TEXT");
        db.execSQL("ALTER TABLE semente ADD COLUMN sincronizado_em TEXT");
        db.execSQL("ALTER TABLE semente ADD COLUMN conta_email TEXT");
        db.execSQL("ALTER TABLE semente ADD COLUMN erro_sincronizacao TEXT");

        String agora = DataHora.agora();
        try (Cursor c = db.rawQuery("SELECT id FROM semente", null)) {
            while (c.moveToNext()) {
                ContentValues cv = new ContentValues();
                cv.put("uuid", UUID.randomUUID().toString());
                cv.put("atualizado_em", agora);
                db.update("semente", cv, "id = ?", new String[]{Long.toString(c.getLong(0))});
            }
        }
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_semente_uuid ON semente(uuid)");
    }
}
