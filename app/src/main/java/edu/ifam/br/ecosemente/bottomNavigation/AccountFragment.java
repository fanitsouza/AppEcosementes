package edu.ifam.br.ecosemente.bottomNavigation;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import edu.ifam.br.ecosemente.LoginActivity;
import edu.ifam.br.ecosemente.R;
import edu.ifam.br.ecosemente.auth.SessaoApp;
import edu.ifam.br.ecosemente.dto.UsuarioDTO;
import edu.ifam.br.ecosemente.interfaces.AuthAPI;
import edu.ifam.br.ecosemente.service.SementeiraService;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AccountFragment extends Fragment {

    private TextView tvNome;
    private TextView tvEmail;

    public AccountFragment() {
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account, container, false);
        tvNome = view.findViewById(R.id.tvContaNome);
        tvEmail = view.findViewById(R.id.tvContaEmail);
        view.findViewById(R.id.btnSair).setOnClickListener(v -> sair(null));
        mostrarDadosSalvos();
        atualizarDoServidor();
        return view;
    }

    private void mostrarDadosSalvos() {
        tvNome.setText(SessaoApp.nome(requireContext()));
        tvEmail.setText(SessaoApp.email(requireContext()));
    }

    private void atualizarDoServidor() {
        final Context context = requireContext().getApplicationContext();
        SementeiraService.createService(context, AuthAPI.class).eu().enqueue(new Callback<UsuarioDTO>() {
            @Override
            public void onResponse(Call<UsuarioDTO> call, Response<UsuarioDTO> response) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    SessaoApp.atualizarUsuario(context, response.body());
                    mostrarDadosSalvos();
                } else if (response.code() == 401) {
                    sair(getString(R.string.session_expired));
                }
            }

            @Override
            public void onFailure(Call<UsuarioDTO> call, Throwable t) {
            }
        });
    }

    private void sair(@Nullable String aviso) {
        SessaoApp.encerrar(requireContext());
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        if (aviso != null) {
            intent.putExtra(LoginActivity.EXTRA_AVISO, aviso);
        }
        startActivity(intent);
        requireActivity().finish();
    }
}
