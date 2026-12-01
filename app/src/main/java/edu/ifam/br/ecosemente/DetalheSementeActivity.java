package edu.ifam.br.ecosemente;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import edu.ifam.br.ecosemente.entity.NomeCientifico;
import edu.ifam.br.ecosemente.entity.Semente;

import edu.ifam.br.ecosemente.repository.NomeCientificoDAO;
import edu.ifam.br.ecosemente.repository.SementeDAO;
import edu.ifam.br.ecosemente.sync.SincronizadorMatrizes;
import edu.ifam.br.ecosemente.navegacao.Navegacao;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class DetalheSementeActivity extends AppCompatActivity {

    // --- Componentes ---
    private EditText etNomePopular;
    private EditText etTempoMedio;
    private Button btnConfirmar;
    private Button btnLimpar;
    private Button btnDelete; // <-- ADICIONADO DE VOLTA
    private ScrollView svDetalheSemente;
    private ProgressBar pbDetalheSemente;
    private AutoCompleteTextView tvNomeCientificoResultado;
    private boolean nomeCientificoEditadoManualmente = false;
    private boolean preenchendoAutomatico = false;
    private boolean salvando = false;
    private TextView tvEpocaInicio;
    private TextView tvEpocaFim;
    private RadioGroup rgTipoCultivo;
    private RadioGroup rgTamanhoPorte;
    private TextView tvLatitude, tvLongitude;
    private ImageView ivImagem;

    // --- Componentes (GPS e Câmera) ---
    private Button btnCapturarCoordenadas;
    private Button btnTirarFoto;
    private Button btnGaleria;

    // --- DAOs e Variáveis ---
    private SementeDAO sementeDAO;
    private NomeCientificoDAO nomeCientificoDAO;
    private long id;

    private Long nomeCientificoEncontradoId = null;
    private final Calendar myCalendar = Calendar.getInstance();

    // --- Variáveis de Permissão, GPS e Câmera ---
    private FusedLocationProviderClient fusedLocationClient;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;
    private ActivityResultLauncher<String[]> cameraPermissionLauncher;
    private ActivityResultLauncher<String[]> galleryPermissionLauncher;
    private ActivityResultLauncher<Uri> cameraLauncher;
    private ActivityResultLauncher<String[]> galleryLauncher;

    private double latitude = 0.0;
    private double longitude = 0.0;
    private String caminhoImagem = null;
    private Uri fotoUri = null;

    private static final int REQUEST_IMAGE_CAPTURE = 1;
    private static final int REQUEST_IMAGE_PICK = 2;


    private final String[] locationPermissions = new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};
    private final String[] cameraPermissions = new String[]{Manifest.permission.CAMERA};
    private String[] galleryPermissions;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalhe_semente);
        Navegacao.configurar(this, (BottomNavigationView) findViewById(R.id.bnvNavegacao), R.id.menuMatrizes, false);

        // --- Inicialização de DAOs e GPS ---
        sementeDAO = new SementeDAO(this);
        nomeCientificoDAO = new NomeCientificoDAO(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // --- Encontrar Views (Corrigido) ---
        etNomePopular = findViewById(R.id.etCadastroNomePopular);
        etTempoMedio = findViewById(R.id.etCadastroTempoMedioColheita);
        btnConfirmar = findViewById(R.id.btnCadastroConfirmar);
        btnLimpar = findViewById(R.id.btnCadastroLimpar);
        btnDelete = findViewById(R.id.btnDelete); // <-- ADICIONADO DE VOLTA
        svDetalheSemente = findViewById(R.id.svCadastroSemente);
        pbDetalheSemente = findViewById(R.id.pbCadastroSemente);
        tvNomeCientificoResultado = findViewById(R.id.tvNomeCientificoResultado);
        tvEpocaInicio = findViewById(R.id.tvDetalheSementeEpocaInicio);
        tvEpocaFim = findViewById(R.id.tvDetalheSementeEpocaFim);
        rgTipoCultivo = findViewById(R.id.rgCadastroTipoCultivo);
        rgTamanhoPorte = findViewById(R.id.rgCadastroTamanhoPorte);
        tvLatitude = findViewById(R.id.tvDetalheSementeLatitude);
        tvLongitude = findViewById(R.id.tvDetalheSementeLongitude);
        ivImagem = findViewById(R.id.ivDetalheSementeImagem);
        btnCapturarCoordenadas = findViewById(R.id.btnCapturarCoordenadas);
        btnTirarFoto = findViewById(R.id.btnTirarFoto);
        btnGaleria = findViewById(R.id.btnGaleria);

        svDetalheSemente.setVisibility(View.INVISIBLE);
        pbDetalheSemente.setVisibility(View.INVISIBLE);
        btnDelete.setVisibility(View.INVISIBLE); // <-- ADICIONADO DE VOLTA (Esconde por padrão)

        // --- Configurar Permissões e Lançadores ---
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            galleryPermissions = new String[]{Manifest.permission.READ_MEDIA_IMAGES};
        } else {
            galleryPermissions = new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
        }

        registrarLaunchersPermissao();
        registrarLaunchersAtividade();

        // --- Configurar Listeners ---
        setupDatePickerListeners();
        btnCapturarCoordenadas.setOnClickListener(v -> onCapturarCoordenadasClick());
        btnTirarFoto.setOnClickListener(v -> onTirarFotoClick());
        btnGaleria.setOnClickListener(v -> onGaleriaClick());
        btnLimpar.setOnClickListener(v -> btnClearSementeOnClick(v));

        configurarBuscaNomeCientifico();

        Intent intent = getIntent();
        if(intent.hasExtra("id")){
            // MODO EDIÇÃO
            id = intent.getLongExtra("id",0);
            pbDetalheSemente.setVisibility(View.VISIBLE);

            btnDelete.setVisibility(View.VISIBLE); // <-- ADICIONADO DE VOLTA (Mostra)
            btnConfirmar.setOnClickListener(v -> updateSemente(id));
            btnDelete.setOnClickListener(v -> confirmarExclusao(id));

            btnLimpar.setVisibility(View.GONE);

            if (savedInstanceState == null) {
                // Precisamos abrir os DAOs aqui, já que onResume pode
                // não ter rodado ainda ou não vai carregar o getSemente
                sementeDAO.open();
                nomeCientificoDAO.open();
                getSemente(id); // Carrega os dados do DB
                // Não feche os DAOs, onPause() cuidará disso.
            } else {
                pbDetalheSemente.setVisibility(View.INVISIBLE);
                svDetalheSemente.setVisibility(View.VISIBLE);
            }
        } else {
            // MODO CADASTRO
            svDetalheSemente.setVisibility(View.VISIBLE);
            btnConfirmar.setOnClickListener(v -> saveSemente());
            btnDelete.setVisibility(View.GONE); // <-- ADICIONADO DE VOLTA (Garante que está escondido)
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        sementeDAO.open();
        nomeCientificoDAO.open();
    }

    @Override
    protected void onPause() {
        super.onPause();
        sementeDAO.close();
        nomeCientificoDAO.close();
    }

    // --- LÓGICA DE PERMISSÕES E LANÇADORES ---
    // (Esta parte está correta e permanece igual)
    private void registrarLaunchersPermissao() {
        locationPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            if (Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))
                    || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION))) {
                buscarUltimaLocalizacao();
            } else {
                Toast.makeText(this, R.string.permission_gps_denied, Toast.LENGTH_SHORT).show();
            }
        });
        cameraPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            if (Boolean.TRUE.equals(result.get(Manifest.permission.CAMERA))) {
                abrirCamera();
            } else {
                Toast.makeText(this, R.string.permission_camera_denied, Toast.LENGTH_SHORT).show();
            }
        });
        galleryPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            boolean granted = false;
            for (String perm : galleryPermissions) {
                if (Boolean.TRUE.equals(result.get(perm))) {
                    granted = true;
                    break;
                }
            }
            if (granted) {
                abrirGaleria();
            } else {
                Toast.makeText(this, R.string.permission_gallery_denied, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void registrarLaunchersAtividade() {
        cameraLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), result -> {
            if (result && fotoUri != null) { // Check fotoUri is not null
                Log.d("DetalheSemente", "Camera Result: Success. URI: " + fotoUri);
                // Directly use the URI the camera was told to write to
                this.caminhoImagem = fotoUri.toString(); // Update the member variable FIRST
                ivImagem.setImageURI(null); // Clear previous image first (helps with redraw)
                ivImagem.setImageURI(fotoUri); // Set the new image
                Log.d("DetalheSemente", "Camera: caminhoImagem updated to: " + this.caminhoImagem);
            } else {
                Log.e("DetalheSemente", "Camera Result: Failed or fotoUri is null.");
            }
        });

        galleryLauncher = registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri != null) {
                Log.d("DetalheSemente", "Gallery Result: URI: " + uri);
                try {
                    // Make sure we only ask for READ permission
                    final int takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
                    // Try taking persistable permission
                    getContentResolver().takePersistableUriPermission(uri, takeFlags);
                    Log.d("DetalheSemente", "Persistable permission requested for: " + uri);

                    // Update the member variable FIRST
                    this.caminhoImagem = uri.toString();
                    ivImagem.setImageURI(null); // Clear previous image
                    ivImagem.setImageURI(uri); // Set the new image
                    Log.d("DetalheSemente", "Gallery: caminhoImagem updated to: " + this.caminhoImagem);

                } catch (SecurityException e) {
                    Log.e("DetalheSemente", "SecurityException taking persistable permission for URI: " + uri, e);
                    // If persistable fails, try to load it directly anyway (might work temporarily)
                    try {
                        this.caminhoImagem = uri.toString();
                        ivImagem.setImageURI(null);
                        ivImagem.setImageURI(uri);
                        Log.w("DetalheSemente", "Loaded gallery image without guaranteed persistent permission for: " + this.caminhoImagem);
                    } catch (Exception innerE) {
                        Log.e("DetalheSemente", "Failed even loading gallery image directly for URI: " + uri, innerE);
                        Toast.makeText(this, R.string.image_load_error, Toast.LENGTH_SHORT).show();
                        this.caminhoImagem = null; // Clear if loading failed
                        ivImagem.setImageResource(android.R.drawable.ic_menu_gallery); // Reset to default
                    }
                } catch (Exception e) {
                    Log.e("DetalheSemente", "Error processing gallery URI: " + uri, e);
                    Toast.makeText(this, R.string.image_process_error, Toast.LENGTH_SHORT).show();
                    this.caminhoImagem = null; // Clear on general error
                    ivImagem.setImageResource(android.R.drawable.ic_menu_gallery); // Reset to default
                }
            } else {
                Log.e("DetalheSemente", "Gallery Result: URI is null.");
            }
        });
    }

    // --- LÓGICA DE CLIQUE (GPS/CÂMERA/GALERIA) ---
    // (Esta parte está correta e permanece igual)
    private void onCapturarCoordenadasClick() {
        boolean hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (hasFine || hasCoarse) {
            buscarUltimaLocalizacao();
        } else {
            locationPermissionLauncher.launch(locationPermissions);
        }
    }
    private void onTirarFotoClick() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            abrirCamera();
        } else {
            cameraPermissionLauncher.launch(cameraPermissions);
        }
    }
    private void onGaleriaClick() {
        boolean granted = false;
        for (String perm : galleryPermissions) {
            if (ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
                granted = true;
                break;
            }
        }
        if (granted) {
            abrirGaleria();
        } else {
            galleryPermissionLauncher.launch(galleryPermissions);
        }
    }

    // --- LÓGICA DE EXECUÇÃO (GPS/CÂMERA/GALERIA) ---
    // (Esta parte está correta e permanece igual)
    @SuppressLint("MissingPermission")
    private void buscarUltimaLocalizacao() {
        pbDetalheSemente.setVisibility(View.VISIBLE);
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    pbDetalheSemente.setVisibility(View.GONE);
                    if (location != null) {
                        latitude = location.getLatitude();
                        longitude = location.getLongitude();
                        tvLatitude.setText(String.format(Locale.US, "Latitude: %.6f", latitude));
                        tvLongitude.setText(String.format(Locale.US, "Longitude: %.6f", longitude));
                    } else {
                        Toast.makeText(this, R.string.location_unavailable, Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(this, e -> {
                    pbDetalheSemente.setVisibility(View.GONE);
                    Toast.makeText(this, R.string.location_error, Toast.LENGTH_SHORT).show();
                });
    }
    private void abrirCamera() {
        File arquivoFoto = null;
        try {
            arquivoFoto = criarArquivoFoto();
        } catch (IOException ex) {
            Toast.makeText(this, R.string.photo_file_error, Toast.LENGTH_SHORT).show();
            return;
        }
        if (arquivoFoto != null) {
            fotoUri = FileProvider.getUriForFile(this,
                    "edu.ifam.br.ecosemente.provider",
                    arquivoFoto);
            cameraLauncher.launch(fotoUri);
        }
    }
    private File criarArquivoFoto() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (storageDir == null) {
            throw new IOException("Diretório de imagens indisponível.");
        }
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }
    private void abrirGaleria() {
        // MUDANÇA: "image/*" deve estar dentro de um array
        galleryLauncher.launch(new String[]{"image/*"});
    }

    // --- LÓGICA DO DATEPICKER ---
    // (Esta parte está correta e permanece igual)
    private void setupDatePickerListeners() {
        tvEpocaInicio.setOnClickListener(v -> showDatePickerDialog(tvEpocaInicio));
        tvEpocaFim.setOnClickListener(v -> showDatePickerDialog(tvEpocaFim));
    }
    private void showDatePickerDialog(final TextView textView) {
        DatePickerDialog.OnDateSetListener dateSetListener = (view, year, month, dayOfMonth) -> {
            myCalendar.set(Calendar.YEAR, year);
            myCalendar.set(Calendar.MONTH, month);
            myCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            updateLabel(textView);
        };
        new DatePickerDialog(DetalheSementeActivity.this, dateSetListener,
                myCalendar.get(Calendar.YEAR),
                myCalendar.get(Calendar.MONTH),
                myCalendar.get(Calendar.DAY_OF_MONTH)).show();
    }
    private void updateLabel(TextView textView) {
        String myFormat = "dd/MM/yyyy";
        SimpleDateFormat sdf = new SimpleDateFormat(myFormat, new Locale("pt", "BR"));
        textView.setText(sdf.format(myCalendar.getTime()));
    }

    private void configurarBuscaNomeCientifico() {
        List<String> nomes = new java.util.ArrayList<>();
        for (NomeCientifico nc : nomeCientificoDAO.listarTodos()) {
            nomes.add(nc.getNome());
        }
        tvNomeCientificoResultado.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, nomes));

        tvNomeCientificoResultado.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                if (!preenchendoAutomatico) {
                    nomeCientificoEditadoManualmente = s.toString().trim().length() > 0;
                }
            }
        });

        etNomePopular.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                if (nomeCientificoDAO == null || nomeCientificoEditadoManualmente) {
                    return;
                }
                String nomePopularDigitado = s.toString().trim();
                NomeCientifico nc = nomePopularDigitado.isEmpty() ? null : nomeCientificoDAO.buscarPorNomePopular(nomePopularDigitado);
                preenchendoAutomatico = true;
                tvNomeCientificoResultado.setText(nc != null ? nc.getNome() : "");
                tvNomeCientificoResultado.dismissDropDown();
                preenchendoAutomatico = false;
            }
        });
    }

    private Long resolverNomeCientifico(String nomePopular) {
        String texto = tvNomeCientificoResultado.getText().toString().trim();
        if (texto.isEmpty()) {
            return null;
        }
        NomeCientifico existente = nomeCientificoDAO.buscarPorNome(texto);
        if (existente != null) {
            return existente.getId();
        }
        long novo = nomeCientificoDAO.inserir(texto, nomePopular);
        return novo > 0 ? novo : null;
    }

    private boolean existeDuplicada(Semente semente, Long ignorarId) {
        Semente igual = sementeDAO.buscarDuplicada(semente.getNome(), tvNomeCientificoResultado.getText().toString(),
                semente.getLatitude(), semente.getLongitude(), ignorarId);
        if (igual == null) {
            return false;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.seed_duplicate_title)
                .setMessage(getString(R.string.seed_duplicate_message, igual.getNome()))
                .setNegativeButton(R.string.btn_back, null)
                .setPositiveButton(R.string.seed_duplicate_open, (d, w) -> {
                    Intent intent = new Intent(this, DetalheSementeActivity.class);
                    intent.putExtra("id", igual.getId());
                    startActivity(intent);
                    finish();
                })
                .show();
        return true;
    }

    private void liberarBotaoSalvar() {
        salvando = false;
        btnConfirmar.setEnabled(true);
    }


    // (Este método está correto, pois já removemos os campos)
    private Semente getSementeFromEditText(){
        Semente semente = new Semente();

        semente.setNome(etNomePopular.getText().toString());

        try {
            semente.setTempoMedioColheita(Integer.parseInt(etTempoMedio.getText().toString()));
        } catch (NumberFormatException e) {
            semente.setTempoMedioColheita(0); // Default or handle error
        }

        semente.setNomeCientificoId(this.nomeCientificoEncontradoId);

        semente.setEpocaInicio(tvEpocaInicio.getText().toString());
        semente.setEpocaFim(tvEpocaFim.getText().toString());

        int selectedTipoId = rgTipoCultivo.getCheckedRadioButtonId();
        if (selectedTipoId == R.id.rbCadastroNatural) {
            semente.setTipoCultivo("Natural");
        } else if (selectedTipoId == R.id.rbCadastroPlantada) {
            semente.setTipoCultivo("Plantada");
        } else {
            semente.setTipoCultivo("");
        }

        int selectedTamanhoId = rgTamanhoPorte.getCheckedRadioButtonId();
        if (selectedTamanhoId == R.id.rbCadastroTamanhoPequeno) {
            semente.setTamanhoPorte("Pequeno");
        } else if (selectedTamanhoId == R.id.rbCadastroTamanhoMedio) {
            semente.setTamanhoPorte("Médio");
        } else if (selectedTamanhoId == R.id.rbCadastroTamanhoGrande) {
            semente.setTamanhoPorte("Grande");
        } else {
            semente.setTamanhoPorte("");
        }

        semente.setLatitude(this.latitude);
        semente.setLongitude(this.longitude);

        // --- VERIFICATION ---
        // Log the value just before assigning it to the Semente object
        Log.d("DetalheSemente", "getSementeFromEditText: Assigning caminhoImagem = " + this.caminhoImagem);
        semente.setCaminhoImagem(this.caminhoImagem);
        // --- END VERIFICATION ---

        return semente;
    }

    // (Este método está correto, pois já removemos os campos)
    private void setSementeOnEditText(Semente semente) {
        if (semente == null) return;

        etNomePopular.setText(semente.getNome());
        etTempoMedio.setText(String.valueOf(semente.getTempoMedioColheita()));

        // Se a semente tem um ID científico, buscamos no banco para exibir
        if (semente.getNomeCientificoId() != null) {
            NomeCientifico nc = nomeCientificoDAO.buscarPorId(semente.getNomeCientificoId());
            if (nc != null) {
                tvNomeCientificoResultado.setText(nc.getNome());
                this.nomeCientificoEncontradoId = nc.getId();
            } else {
                // ID existe na semente, mas não no banco (ex: foi deletado)
                tvNomeCientificoResultado.setText("");
                this.nomeCientificoEncontradoId = null; // Zera para não salvar lixo
            }
        } else {
            // Semente não tem nome científico associado
            tvNomeCientificoResultado.setText("");
            this.nomeCientificoEncontradoId = null;
        }

        tvEpocaInicio.setText(semente.getEpocaInicio());
        tvEpocaFim.setText(semente.getEpocaFim());

        // --- Lógica CORRETA para marcar RadioButton Tipo Cultivo ---
        if ("Natural".equals(semente.getTipoCultivo())) {
            rgTipoCultivo.check(R.id.rbCadastroNatural);
        } else if ("Plantada".equals(semente.getTipoCultivo())) {
            rgTipoCultivo.check(R.id.rbCadastroPlantada);
        } else {
            rgTipoCultivo.clearCheck(); // Desmarca todos
        }
        // --- FIM DA LÓGICA CORRETA ---

        // --- Lógica CORRETA para marcar RadioButton Tamanho Porte ---
        if ("Pequeno".equals(semente.getTamanhoPorte())) {
            rgTamanhoPorte.check(R.id.rbCadastroTamanhoPequeno);
        } else if ("Médio".equals(semente.getTamanhoPorte())) {
            rgTamanhoPorte.check(R.id.rbCadastroTamanhoMedio);
        } else if ("Grande".equals(semente.getTamanhoPorte())) {
            rgTamanhoPorte.check(R.id.rbCadastroTamanhoGrande);
        } else {
            rgTamanhoPorte.clearCheck(); // Desmarca todos
        }
        // --- FIM DA LÓGICA CORRETA ---


        this.latitude = semente.getLatitude();
        this.longitude = semente.getLongitude();
        this.caminhoImagem = semente.getCaminhoImagem();
        System.out.println("Caminho da foto no setSementeOnEditText: " + semente.getCaminhoImagem());

        tvLatitude.setText(String.format(Locale.US, "Latitude: %.6f", this.latitude));
        tvLongitude.setText(String.format(Locale.US, "Longitude: %.6f", this.longitude));

        // --- Lógica CORRETA para carregar Imagem com try-catch ---
        try {
            if (this.caminhoImagem != null && !this.caminhoImagem.isEmpty()) {
                Uri imageUri = Uri.parse(this.caminhoImagem);
                ivImagem.setImageURI(imageUri);
            } else {
                ivImagem.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } catch (SecurityException e) {
            Log.e("DetalheSemente", "Permission error loading image URI: " + this.caminhoImagem, e);
            ivImagem.setImageResource(android.R.drawable.ic_menu_gallery); // Imagem padrão em caso de erro
        } catch (Exception e) {
            Log.e("DetalheSemente", "Error loading image URI: " + this.caminhoImagem, e);
            ivImagem.setImageResource(android.R.drawable.ic_menu_gallery); // Imagem padrão em caso de erro
        }
        // --- FIM DA LÓGICA CORRETA ---
    }

    public void btnClearSementeOnClick(View view){
        etNomePopular.setText("");
        etTempoMedio.setText("");
        tvEpocaInicio.setText("");
        tvEpocaInicio.setHint(R.string.seed_start_hint);
        tvEpocaFim.setText("");
        tvEpocaFim.setHint(R.string.seed_end_hint);
        tvLatitude.setText(R.string.latitude_waiting);
        tvLongitude.setText(R.string.longitude_waiting);
        ivImagem.setImageResource(android.R.drawable.ic_menu_gallery);
        tvNomeCientificoResultado.setText("");
        this.nomeCientificoEncontradoId = null;

        rgTipoCultivo.clearCheck();
        rgTamanhoPorte.clearCheck();

        this.latitude = 0.0;
        this.longitude = 0.0;
        this.caminhoImagem = null;
    }

    private void getSemente(Long id){
        Semente semente = sementeDAO.getSemente(id);

        if (semente != null) {
            setSementeOnEditText(semente);
        } else {
            Toast.makeText(this, R.string.seed_not_found, Toast.LENGTH_SHORT).show();
            finish();
        }

        pbDetalheSemente.setVisibility(View.INVISIBLE);
        svDetalheSemente.setVisibility(View.VISIBLE);
    }

    // --- LÓGICA DE VALIDAÇÃO E CRUD ---

    // (Este método está correto, pois já removemos os campos)
    private boolean validarCampos(Semente semente) {
        if (semente.getNome() == null || semente.getNome().trim().isEmpty()) {
            Toast.makeText(this, R.string.seed_error_name, Toast.LENGTH_SHORT).show();
            etNomePopular.requestFocus();
            return false;
        }

        if (semente.getTempoMedioColheita() == null || semente.getTempoMedioColheita() <= 0) {
            Toast.makeText(this, R.string.seed_error_harvest, Toast.LENGTH_SHORT).show();
            etTempoMedio.requestFocus();
            return false;
        }

        if (semente.getEpocaInicio() == null || semente.getEpocaInicio().trim().isEmpty() || semente.getEpocaInicio().equals("Data início")) {
            Toast.makeText(this, R.string.seed_error_start, Toast.LENGTH_SHORT).show();
            return false;
        }

        if (semente.getEpocaFim() == null || semente.getEpocaFim().trim().isEmpty() || semente.getEpocaFim().equals("Data fim")) {
            Toast.makeText(this, R.string.seed_error_end, Toast.LENGTH_SHORT).show();
            return false;
        }

        if (semente.getTipoCultivo() == null || semente.getTipoCultivo().trim().isEmpty()) {
            Toast.makeText(this, R.string.seed_error_cultivation, Toast.LENGTH_SHORT).show();
            return false;
        }

        if (semente.getTamanhoPorte() == null || semente.getTamanhoPorte().trim().isEmpty()) {
            Toast.makeText(this, R.string.seed_error_size, Toast.LENGTH_SHORT).show();
            return false;
        }

        if (semente.getLatitude() == null || semente.getLongitude() == null
                || (semente.getLatitude() == 0.0 && semente.getLongitude() == 0.0)) {
            Toast.makeText(this, R.string.seed_error_coordinates, Toast.LENGTH_LONG).show();
            return false;
        }

        return true;
    }

    // (Este método está correto, pois já removemos os campos)
    private void saveSemente() {
        Semente semente = getSementeFromEditText();

        if (salvando || !validarCampos(semente) || existeDuplicada(semente, null)) {
            return;
        }
        salvando = true;
        btnConfirmar.setEnabled(false);

        try {
            semente.setNomeCientificoId(resolverNomeCientifico(semente.getNome()));
            sementeDAO.insert(semente);
            Toast.makeText(this, R.string.seed_saved, Toast.LENGTH_LONG).show();
            enviarSeHouverInternet();
            finish();
        } catch (Exception e) {
            Toast.makeText(this, getString(R.string.seed_error_save, e.getMessage()), Toast.LENGTH_LONG).show();
            liberarBotaoSalvar();
            e.printStackTrace();
        }
    }

    // (Este método está correto, pois já removemos os campos)
    private void updateSemente(Long id) {
        Semente semente = getSementeFromEditText();

        if (salvando || !validarCampos(semente) || existeDuplicada(semente, id)) {
            return;
        }
        salvando = true;
        btnConfirmar.setEnabled(false);

        try {
            semente.setNomeCientificoId(resolverNomeCientifico(semente.getNome()));
            sementeDAO.update(id, semente);
            Toast.makeText(this, R.string.seed_updated, Toast.LENGTH_LONG).show();
            enviarSeHouverInternet();
            finish();
        } catch (Exception e) {
            Toast.makeText(this, getString(R.string.seed_error_update, e.getMessage()), Toast.LENGTH_LONG).show();
            liberarBotaoSalvar();
            e.printStackTrace();
        }
    }

    private void enviarSeHouverInternet() {
        if (SincronizadorMatrizes.temInternet(this)) {
            SincronizadorMatrizes.sincronizar(this, null);
        }
    }

    private void confirmarExclusao(Long id) {
        Semente atual = sementeDAO.getSemente(id);
        int mensagem = atual != null && atual.getSincronizadoEm() != null
                ? R.string.seed_delete_confirm_synced
                : R.string.seed_delete_confirm;
        new AlertDialog.Builder(this)
                .setTitle(R.string.seed_delete_title)
                .setMessage(mensagem)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_delete, (d, w) -> deleteSemente(id))
                .show();
    }

    private void deleteSemente(Long id) {
        try {
            sementeDAO.delete(id);
            Toast.makeText(this, R.string.seed_deleted, Toast.LENGTH_SHORT).show();
            finish();
        } catch (Exception e) {
            Toast.makeText(this, getString(R.string.seed_error_delete, e.getMessage()), Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    // --- Lifecycle State Saving ---

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        // Save the current image URI string
        if (caminhoImagem != null) {
            outState.putString("caminhoImagem", caminhoImagem);
        }
        // Save the camera URI if it exists (needed if camera was opened but not confirmed yet)
        if (fotoUri != null) {
            outState.putParcelable("fotoUri", fotoUri);
        }
        outState.putDouble("latitude", latitude);
        outState.putDouble("longitude", longitude);
        if (nomeCientificoEncontradoId != null) {
            outState.putLong("nomeCientificoEncontradoId", nomeCientificoEncontradoId);
        }
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        // Restore the image URI string if it was saved
        if (savedInstanceState.containsKey("caminhoImagem")) {
            caminhoImagem = savedInstanceState.getString("caminhoImagem");
            // Update the ImageView if the restored path is valid
            if (caminhoImagem != null) {
                try {
                    Uri restoredUri = Uri.parse(caminhoImagem);
                    ivImagem.setImageURI(restoredUri);
                } catch (Exception e) {
                    Log.e("DetalheSemente", "Error restoring image URI: " + caminhoImagem, e);
                    ivImagem.setImageResource(android.R.drawable.ic_menu_gallery); // Fallback
                }
            }
        }
        // Restore the camera URI if it was saved
        if (savedInstanceState.containsKey("fotoUri")) {
            fotoUri = savedInstanceState.getParcelable("fotoUri");
        }
        latitude = savedInstanceState.getDouble("latitude", 0.0);
        longitude = savedInstanceState.getDouble("longitude", 0.0);
        if (latitude != 0.0 || longitude != 0.0) {
            tvLatitude.setText(String.format(Locale.US, "Latitude: %.6f", latitude));
            tvLongitude.setText(String.format(Locale.US, "Longitude: %.6f", longitude));
        }
        if (savedInstanceState.containsKey("nomeCientificoEncontradoId")) {
            nomeCientificoEncontradoId = savedInstanceState.getLong("nomeCientificoEncontradoId");
        }
    }
    // --- End Lifecycle State Saving ---



}