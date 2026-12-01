package edu.ifam.br.ecosemente.bottomNavigation;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import edu.ifam.br.ecosemente.LoginActivity;
import edu.ifam.br.ecosemente.R;
import edu.ifam.br.ecosemente.auth.SessaoApp;
import edu.ifam.br.ecosemente.dto.UsuarioDTO;
import edu.ifam.br.ecosemente.interfaces.AuthAPI;
import edu.ifam.br.ecosemente.repository.DataHora;
import edu.ifam.br.ecosemente.repository.SementeDAO;
import edu.ifam.br.ecosemente.service.SementeiraService;
import edu.ifam.br.ecosemente.sync.SincronizadorMatrizes;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AccountFragment extends Fragment {

    private TextView tvNome;
    private TextView tvEmail;
    private TextView tvPendentes;
    private TextView tvUltima;
    private TextView tvResultado;
    private TextView tvAvisoLogin;
    private Button btnEntrarDeNovo;
    private Button btnSincronizar;
    private ProgressBar pbSync;

    public AccountFragment() {
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account, container, false);
        tvNome = view.findViewById(R.id.tvContaNome);
        tvEmail = view.findViewById(R.id.tvContaEmail);
        tvPendentes = view.findViewById(R.id.tvSyncPendentes);
        tvUltima = view.findViewById(R.id.tvSyncUltima);
        tvResultado = view.findViewById(R.id.tvSyncResultado);
        tvAvisoLogin = view.findViewById(R.id.tvSyncAvisoLogin);
        btnEntrarDeNovo = view.findViewById(R.id.btnEntrarDeNovo);
        btnSincronizar = view.findViewById(R.id.btnSincronizar);
        pbSync = view.findViewById(R.id.pbSync);

        view.findViewById(R.id.btnSair).setOnClickListener(v -> confirmarSaida());
        btnSincronizar.setOnClickListener(v -> sincronizar());
        btnEntrarDeNovo.setOnClickListener(v -> startActivity(LoginActivity.paraEntrarDeNovo(requireContext())));
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        mostrarDadosSalvos();
        mostrarSincronizacao();
        atualizarDoServidor();
    }

    private void mostrarDadosSalvos() {
        tvNome.setText(SessaoApp.nome(requireContext()));
        tvEmail.setText(SessaoApp.email(requireContext()));
    }

    private long pendentes() {
        SementeDAO dao = new SementeDAO(requireContext());
        try {
            return dao.contarPendentes(SessaoApp.email(requireContext()));
        } finally {
            dao.close();
        }
    }

    private void mostrarSincronizacao() {
        Context context = requireContext();
        long pendentes = pendentes();
        tvPendentes.setText(pendentes == 0
                ? getString(R.string.sync_tudo_em_dia)
                : getResources().getQuantityString(R.plurals.sync_pendentes, (int) pendentes, (int) pendentes));

        String ultima = DataHora.paraTela(SessaoApp.ultimaSincronizacao(context));
        tvUltima.setText(ultima == null ? getString(R.string.sync_nunca) : getString(R.string.sync_ultima, ultima));

        String resultado = SessaoApp.ultimoResultado(context);
        tvResultado.setText(resultado);
        tvResultado.setVisibility(resultado == null ? View.GONE : View.VISIBLE);

        boolean entrarDeNovo = SessaoApp.precisaEntrarDeNovo(context);
        tvAvisoLogin.setVisibility(entrarDeNovo ? View.VISIBLE : View.GONE);
        btnEntrarDeNovo.setVisibility(entrarDeNovo ? View.VISIBLE : View.GONE);
        btnSincronizar.setEnabled(!entrarDeNovo);
    }

    private void sincronizar() {
        if (!SincronizadorMatrizes.temInternet(requireContext())) {
            Toast.makeText(requireContext(), R.string.sync_sem_internet, Toast.LENGTH_LONG).show();
            return;
        }
        btnSincronizar.setEnabled(false);
        pbSync.setVisibility(View.VISIBLE);
        SincronizadorMatrizes.sincronizar(requireContext(), resultado -> {
            if (!isAdded()) {
                return;
            }
            pbSync.setVisibility(View.GONE);
            btnSincronizar.setEnabled(true);
            Toast.makeText(requireContext(), resultado.mensagem, Toast.LENGTH_LONG).show();
            mostrarSincronizacao();
        });
    }

    private void atualizarDoServidor() {
        final Context context = requireContext().getApplicationContext();
        if (!SincronizadorMatrizes.temInternet(context) || SessaoApp.precisaEntrarDeNovo(context)) {
            return;
        }
        SementeiraService.createService(context, AuthAPI.class).eu().enqueue(new Callback<UsuarioDTO>() {
            @Override
            public void onResponse(Call<UsuarioDTO> call, Response<UsuarioDTO> response) {
                if (response.isSuccessful() && response.body() != null) {
                    SessaoApp.atualizarUsuario(context, response.body());
                } else if (response.code() == 401) {
                    SessaoApp.exigirNovoLogin(context);
                }
                if (isAdded()) {
                    mostrarDadosSalvos();
                    mostrarSincronizacao();
                }
            }

            @Override
            public void onFailure(Call<UsuarioDTO> call, Throwable t) {
            }
        });
    }

    private void confirmarSaida() {
        long pendentes = pendentes();
        String mensagem = pendentes == 0
                ? getString(R.string.logout_confirm_message)
                : getResources().getQuantityString(R.plurals.logout_confirm_pending, (int) pendentes, (int) pendentes);
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.logout_confirm_title)
                .setMessage(mensagem)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.logout, (d, w) -> sair())
                .show();
    }

    private void sair() {
        SessaoApp.encerrar(requireContext());
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }
}
