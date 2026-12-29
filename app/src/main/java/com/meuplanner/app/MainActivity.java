package com.meuplanner.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int ESCOLHER_ARQUIVO = 1;
    private static final int CRIAR_BACKUP = 2;

    private WebView web;
    private BancoDados banco;
    private ValueCallback<Uri[]> retornoArquivo;
    private String backupPendente;
    private String diaAberto;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        banco = new BancoDados(this);
        if (estado != null) backupPendente = banco.carregar();

        web = new WebView(this);
        WebSettings config = web.getSettings();
        config.setJavaScriptEnabled(true);
        config.setDomStorageEnabled(true);
        web.setBackgroundColor(0xFF1D0A0F);
        web.addJavascriptInterface(new Ponte(), "Banco");
        // links externos não abrem dentro do app, para não expor a ponte com o banco
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> retorno, FileChooserParams p) {
                if (retornoArquivo != null) retornoArquivo.onReceiveValue(null);
                retornoArquivo = retorno;
                try {
                    startActivityForResult(p.createIntent(), ESCOLHER_ARQUIVO);
                } catch (Exception e) {
                    retornoArquivo = null;
                    return false;
                }
                return true;
            }
        });

        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(0xFF1D0A0F);
        raiz.addView(web);
        // Android 15+ desenha atrás das barras do sistema: abre espaço para elas e o teclado
        if (Build.VERSION.SDK_INT >= 35) {
            raiz.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets i) {
                    v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(),
                            i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
                    return i.consumeSystemWindowInsets();
                }
            });
        }
        setContentView(raiz);
        abrir();
    }

    private String hoje() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private void abrir() {
        diaAberto = hoje();
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onResume() {
        super.onResume();
        // virou o dia com o app em segundo plano: recarrega para atualizar o "hoje"
        if (!diaAberto.equals(hoje())) abrir();
    }

    @Override
    protected void onPause() {
        web.evaluateJavascript("window.guardar&&guardar()", null);
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.voltar?voltar():false", new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String r) {
                if (!"true".equals(r)) finish();
            }
        });
    }

    @Override
    protected void onActivityResult(int pedido, int resultado, Intent dados) {
        if (pedido == ESCOLHER_ARQUIVO && retornoArquivo != null) {
            retornoArquivo.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultado, dados));
            retornoArquivo = null;
        } else if (pedido == CRIAR_BACKUP && resultado == RESULT_OK && dados != null && backupPendente != null) {
            try {
                OutputStream saida = getContentResolver().openOutputStream(dados.getData(), "wt");
                try {
                    saida.write(backupPendente.getBytes("UTF-8"));
                } finally {
                    saida.close();
                }
                aviso("Backup salvo");
            } catch (Exception e) {
                aviso("Não foi possível salvar o backup");
            }
        }
    }

    private void aviso(String texto) {
        Toast.makeText(this, texto, Toast.LENGTH_SHORT).show();
    }

    /** Funções chamadas pelo JavaScript como Banco.xxx(). */
    private class Ponte {
        @JavascriptInterface
        public String carregar() {
            return banco.carregar();
        }

        @JavascriptInterface
        public boolean salvar(String json) {
            try {
                banco.salvar(json);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public void exportar(final String json) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    backupPendente = json;
                    Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.setType("application/json");
                    i.putExtra(Intent.EXTRA_TITLE, "planner-backup-" + hoje() + ".json");
                    try {
                        startActivityForResult(i, CRIAR_BACKUP);
                    } catch (Exception e) {
                        aviso("Nenhum app de arquivos encontrado");
                    }
                }
            });
        }

        @JavascriptInterface
        public void copiar(final String texto) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        ClipboardManager area = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        area.setPrimaryClip(ClipData.newPlainText("planner", texto));
                    } catch (Exception e) {
                        aviso("Backup grande demais para copiar. Use o arquivo.");
                    }
                }
            });
        }
    }
}
