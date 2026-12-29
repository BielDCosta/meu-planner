package com.meuplanner.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Guarda o planner (um JSON) no SQLite, em pedaços. */
public class BancoDados extends SQLiteOpenHelper {
    // O Android não lê linhas maiores que ~2 MB, e fotos deixam o JSON grande.
    private static final int PEDACO = 200_000;

    public BancoDados(Context c) {
        super(c, "planner.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE dados (parte INTEGER PRIMARY KEY, texto TEXT NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int antiga, int nova) {
        // Versão 1. Em mudanças futuras, migre aqui sem apagar a tabela.
    }

    /** Troca o conteúdo inteiro numa transação: ou grava tudo, ou mantém o anterior. */
    public synchronized void salvar(String json) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("dados", null, null);
            int inicio = 0;
            for (int parte = 0; inicio < json.length(); parte++) {
                int fim = Math.min(inicio + PEDACO, json.length());
                // não corta um emoji ao meio
                if (fim < json.length() && Character.isHighSurrogate(json.charAt(fim - 1))) fim--;
                ContentValues v = new ContentValues();
                v.put("parte", parte);
                v.put("texto", json.substring(inicio, fim));
                db.insertOrThrow("dados", null, v);
                inicio = fim;
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public synchronized String carregar() {
        StringBuilder s = new StringBuilder();
        Cursor c = getReadableDatabase().rawQuery("SELECT texto FROM dados ORDER BY parte", null);
        try {
            while (c.moveToNext()) s.append(c.getString(0));
        } finally {
            c.close();
        }
        return s.toString();
    }
}
