package edu.ifam.br.ecosemente;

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
import edu.ifam.br.ecosemente.dto.CadastroDTO;
import edu.ifam.br.ecosemente.dto.SessaoDTO;
import edu.ifam.br.ecosemente.interfaces.AuthAPI;
import edu.ifam.br.ecosemente.service.SementeiraService;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CadastroActivity extends AppCompatActivity {

    private static final int TAMANHO_MINIMO_SENHA = 8;

    private EditText etNome;
    private EditText etEmail;
    private EditText etSenha;
    private EditText etConfirmacao;
    private Button btnCriarConta;
    private ProgressBar pbCadastro;
    private TextView tvErro;
    private AuthAPI authAPI;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_cadastro);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etNome = findViewById(R.id.etCadastroNome);
        etEmail = findViewById(R.id.etCadastroEmail);
        etSenha = findViewById(R.id.etCadastroSenha);
        etConfirmacao = findViewById(R.id.etCadastroConfirmacao);
        btnCriarConta = findViewById(R.id.btnCriarConta);
        pbCadastro = findViewById(R.id.pbCadastro);
        tvErro = findViewById(R.id.tvCadastroErro);

        authAPI = SementeiraService.createService(this, AuthAPI.class);

        btnCriarConta.setOnClickListener(v -> cadastrar());
        etConfirmacao.setOnEditorActionListener((v, acao, evento) -> {
            if (acao == EditorInfo.IME_ACTION_DONE) {
                cadastrar();
                return true;
            }
            return false;
        });
        findViewById(R.id.tvIrParaLogin).setOnClickListener(v -> finish());
    }

    private void cadastrar() {
        String nome = etNome.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String senha = etSenha.getText().toString();
        String confirmacao = etConfirmacao.getText().toString();

        if (nome.isEmpty() || email.isEmpty() || senha.isEmpty() || confirmacao.isEmpty()) {
            mostrarErro(getString(R.string.error_fill_all));
            return;
        }
        if (senha.length() < TAMANHO_MINIMO_SENHA) {
            mostrarErro(getString(R.string.error_password_short));
            return;
        }
        if (!senha.equals(confirmacao)) {
            mostrarErro(getString(R.string.error_password_mismatch));
            return;
        }

        carregando(true);
        authAPI.cadastrar(new CadastroDTO(nome, email, senha)).enqueue(new Callback<SessaoDTO>() {
            @Override
            public void onResponse(Call<SessaoDTO> call, Response<SessaoDTO> response) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                carregando(false);
                if (response.isSuccessful() && response.body() != null) {
                    SessaoApp.salvar(CadastroActivity.this, response.body());
                    Intent intent = new Intent(CadastroActivity.this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                    return;
                }
                etSenha.setText("");
                etConfirmacao.setText("");
                mostrarErro(SementeiraService.mensagemDeErro(response, getString(R.string.error_unexpected)));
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
        btnCriarConta.setEnabled(!sim);
        pbCadastro.setVisibility(sim ? View.VISIBLE : View.GONE);
        if (sim) {
            tvErro.setVisibility(View.GONE);
        }
    }

    private void mostrarErro(String mensagem) {
        tvErro.setText(mensagem);
        tvErro.setVisibility(View.VISIBLE);
    }
}
