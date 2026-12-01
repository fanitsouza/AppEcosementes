package edu.ifam.br.ecosemente;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import edu.ifam.br.ecosemente.auth.SessaoApp;
import edu.ifam.br.ecosemente.dto.LoginDTO;
import edu.ifam.br.ecosemente.dto.SessaoDTO;
import edu.ifam.br.ecosemente.interfaces.AuthAPI;
import edu.ifam.br.ecosemente.service.SementeiraService;
import edu.ifam.br.ecosemente.sync.SincronizadorMatrizes;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    public static final String EXTRA_AVISO = "aviso";
    public static final String EXTRA_ENTRAR_DE_NOVO = "entrarDeNovo";

    private EditText etEmail;
    private EditText etSenha;
    private Button btnEntrar;
    private ProgressBar pbLogin;
    private TextView tvErro;
    private AuthAPI authAPI;
    private boolean entrarDeNovo;

    public static Intent paraEntrarDeNovo(Context context) {
        return new Intent(context, LoginActivity.class).putExtra(EXTRA_ENTRAR_DE_NOVO, true);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        entrarDeNovo = getIntent().getBooleanExtra(EXTRA_ENTRAR_DE_NOVO, false) && SessaoApp.estaLogado(this);
        if (SessaoApp.estaLogado(this) && !entrarDeNovo) {
            abrirInicio();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etEmail = findViewById(R.id.etLoginEmail);
        etSenha = findViewById(R.id.etLoginSenha);
        btnEntrar = findViewById(R.id.btnEntrar);
        pbLogin = findViewById(R.id.pbLogin);
        tvErro = findViewById(R.id.tvLoginErro);

        authAPI = SementeiraService.createService(this, AuthAPI.class);

        if (entrarDeNovo) {
            ((TextView) findViewById(R.id.tvLoginTitulo)).setText(R.string.login_again_title);
            ((TextView) findViewById(R.id.tvLoginSubtitulo)).setText(R.string.login_again_subtitle);
            etEmail.setText(SessaoApp.email(this));
            etEmail.setEnabled(false);
            etSenha.requestFocus();
            findViewById(R.id.tvIrParaCadastro).setVisibility(View.GONE);
        } else {
            findViewById(R.id.tvIrParaCadastro).setOnClickListener(v ->
                    startActivity(new Intent(this, CadastroActivity.class)));
        }

        String aviso = getIntent().getStringExtra(EXTRA_AVISO);
        if (aviso != null) {
            mostrarErro(aviso);
        }

        btnEntrar.setOnClickListener(v -> entrar());
        etSenha.setOnEditorActionListener((v, acao, evento) -> {
            if (acao == EditorInfo.IME_ACTION_DONE) {
                entrar();
                return true;
            }
            return false;
        });
    }

    private void entrar() {
        String email = etEmail.getText().toString().trim();
        String senha = etSenha.getText().toString();
        if (email.isEmpty() || senha.isEmpty()) {
            mostrarErro(getString(R.string.error_fill_login));
            return;
        }
        if (!SincronizadorMatrizes.temInternet(this)) {
            mostrarErro(getString(R.string.error_login_offline));
            return;
        }

        carregando(true);
        authAPI.entrar(new LoginDTO(email, senha)).enqueue(new Callback<SessaoDTO>() {
            @Override
            public void onResponse(Call<SessaoDTO> call, Response<SessaoDTO> response) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                carregando(false);
                if (response.isSuccessful() && response.body() != null) {
                    SessaoApp.salvar(LoginActivity.this, response.body());
                    SincronizadorMatrizes.sincronizar(LoginActivity.this, null);
                    if (entrarDeNovo) {
                        setResult(RESULT_OK);
                        finish();
                    } else {
                        abrirInicio();
                    }
                    return;
                }
                etSenha.setText("");
                if (response.code() == 401) {
                    mostrarErro(getString(R.string.error_invalid_credentials));
                } else {
                    mostrarErro(SementeiraService.mensagemDeErro(response, getString(R.string.error_unexpected)));
                }
            }

            @Override
            public void onFailure(Call<SessaoDTO> call, Throwable t) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                carregando(false);
                mostrarErro(getString(R.string.error_server));
            }
        });
    }

    private void carregando(boolean sim) {
        btnEntrar.setEnabled(!sim);
        pbLogin.setVisibility(sim ? View.VISIBLE : View.GONE);
        if (sim) {
            tvErro.setVisibility(View.GONE);
        }
    }

    private void mostrarErro(String mensagem) {
        tvErro.setText(mensagem);
        tvErro.setVisibility(View.VISIBLE);
    }

    private void abrirInicio() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
