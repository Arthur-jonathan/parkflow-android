package br.fatecgru.gesto_de_estacionamento;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import br.fatecgru.gesto_de_estacionamento.data.RetrofitClient;
import br.fatecgru.gesto_de_estacionamento.data.Ticket;
import br.fatecgru.gesto_de_estacionamento.data.TicketDTO;
import br.fatecgru.gesto_de_estacionamento.data.Vaga;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;


public class EntradaVeiculoActivity extends AppCompatActivity {

    private PreviewView viewFinder;
    private ImageView ivFotoTirada;
    private Button btnTirarFoto, btnSalvarEImprimir;
    private EditText etPlaca, etModelo, etCor;
    private android.widget.Spinner spinnerVagas;

    private ImageCapture imageCapture;
    private ExecutorService cameraExecutor;
    private String caminhoFotoSalva = null;
    
    // Formato de data e hora (ex: "13/08/2026 07:54:11")
    private final SimpleDateFormat dataFormatada = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", new Locale("pt", "BR"));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_entrada_veiculo);

        // Ligando as variáveis aos IDs do XML
        viewFinder = findViewById(R.id.viewFinder);
        ivFotoTirada = findViewById(R.id.ivFotoTirada);
        btnTirarFoto = findViewById(R.id.btnTirarFoto);
        btnSalvarEImprimir = findViewById(R.id.btnSalvarEImprimir);
        etPlaca = findViewById(R.id.etPlaca);
        etModelo = findViewById(R.id.etModelo);
        etCor = findViewById(R.id.etCor);
        spinnerVagas = findViewById(R.id.spinnerVagas);

        cameraExecutor = Executors.newSingleThreadExecutor();

        // Checando permissão da câmera
        if (allPermissionsGranted()) {
            iniciarCamera();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 10);
        }

        // Buscar vagas na API e preencher o spinner com os OBJETOS reais
        carregarVagas();

        // Ação do botão de tirar foto
        btnTirarFoto.setOnClickListener(v -> tirarFoto());

        // Ação do botão de salvar no banco e imprimir
        btnSalvarEImprimir.setOnClickListener(v -> salvarRegistroEImprimir());
    }

    private void carregarVagas() {
        RetrofitClient.getApi(this).listarVagas().enqueue(new Callback<java.util.List<Vaga>>() {
            @Override
            public void onResponse(Call<java.util.List<Vaga>> call, Response<java.util.List<Vaga>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    java.util.List<Vaga> vagas = response.body();
                    
                    // Mostra todas as vagas válidas cadastradas no Spring (ignora as que tem ID antigo nulo se houver)
                    java.util.List<Vaga> vagasValidas = new java.util.ArrayList<>();
                    for(Vaga v : vagas) {
                        if (v.getCodigo() != null) vagasValidas.add(v);
                    }

                    android.widget.ArrayAdapter<Vaga> adapter = new android.widget.ArrayAdapter<>(
                            EntradaVeiculoActivity.this,
                            android.R.layout.simple_spinner_item,
                            vagasValidas
                    );
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerVagas.setAdapter(adapter);
                } else {
                    Toast.makeText(EntradaVeiculoActivity.this, "Falha ao carregar vagas da API.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<java.util.List<Vaga>> call, Throwable t) {
                Toast.makeText(EntradaVeiculoActivity.this, "Erro de rede ao carregar vagas.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void iniciarCamera() {
        // Inicializa a câmera usando o provider do CameraX
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                // Configura o Preview (aquilo que vemos na tela)
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(viewFinder.getSurfaceProvider());

                // Configura o capturador de imagens
                imageCapture = new ImageCapture.Builder().build();

                // Seleciona a câmera traseira como padrão
                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

                // Desvincula usos anteriores e vincula no ciclo de vida (lifecycle) da Activity
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);

            } catch (ExecutionException | InterruptedException e) {
                Toast.makeText(this, "Erro ao iniciar a câmera.", Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void tirarFoto() {
        if (imageCapture == null) return;

        // Cria o arquivo onde a foto será salva na pasta interna do aplicativo
        File photoFile = new File(getFilesDir(), "veiculo_" + System.currentTimeMillis() + ".jpg");

        // Prepara as opções de saída da imagem
        ImageCapture.OutputFileOptions outputOptions = new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        // Manda o CameraX capturar e salvar a foto
        imageCapture.takePicture(outputOptions, ContextCompat.getMainExecutor(this), new ImageCapture.OnImageSavedCallback() {
            @Override
            public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                // Se salvou com sucesso, guarda o caminho da foto na variável
                caminhoFotoSalva = photoFile.getAbsolutePath();
                
                // Esconde a câmera e mostra a foto tirada na ImageView (para o usuário ver como ficou)
                viewFinder.setVisibility(View.GONE);
                ivFotoTirada.setVisibility(View.VISIBLE);
                ivFotoTirada.setImageURI(Uri.fromFile(photoFile));
                
                // Habilita o botão de salvar, que antes estava desabilitado (cinza)
                btnSalvarEImprimir.setEnabled(true);
                
                Toast.makeText(EntradaVeiculoActivity.this, "Foto capturada com sucesso!", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(@NonNull ImageCaptureException exception) {
                Toast.makeText(EntradaVeiculoActivity.this, "Erro ao salvar foto.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void salvarRegistroEImprimir() {
        String placa = etPlaca.getText().toString().trim();
        String modelo = etModelo.getText().toString().trim();
        String cor = etCor.getText().toString().trim();
        
        // Pega o número da vaga (Posição 0 = Vaga 1, Posição 1 = Vaga 2, etc)
        // Se a vaga já estiver ocupada no BD ela não vai aparecer aqui, mas se mandarmos o número cego,
        // pode bater errado com o banco se tivermos "Vaga 1 (Livre)", "Vaga 3 (Livre)".
        // A forma correta é pegar o Objeto que está na spinner e pegar o ID dele!
        Vaga vagaSelecionada = (Vaga) spinnerVagas.getSelectedItem();

        if (placa.isEmpty() || modelo.isEmpty() || cor.isEmpty() || vagaSelecionada == null) {
            Toast.makeText(this, "Preencha todos os campos e selecione uma vaga.", Toast.LENGTH_SHORT).show();
            return;
        }
        
        btnSalvarEImprimir.setEnabled(false); // Evita cliques duplos

        TicketDTO dto = new TicketDTO();
        dto.setPlaca(placa);
        dto.setModelo(modelo);
        dto.setCor(cor);
        dto.setIdVaga(vagaSelecionada.getId());

        RetrofitClient.getApi(this).registrarEntrada(dto).enqueue(new Callback<Ticket>() {
            @Override
            public void onResponse(Call<Ticket> call, Response<Ticket> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Ticket ticketSalvo = response.body();
                    
                    // SAVE PHOTO PATH LOCALLY (Se tirou foto)
                    if (caminhoFotoSalva != null) {
                        getSharedPreferences("EstacionamentoPrefs", MODE_PRIVATE)
                            .edit()
                            .putString("foto_" + ticketSalvo.getId(), caminhoFotoSalva)
                            .apply();
                    }

                    // SUCESSO! A API conseguiu salvar e a vaga estava livre
                    Toast.makeText(EntradaVeiculoActivity.this, "Veículo registrado com ID: " + ticketSalvo.getId(), Toast.LENGTH_SHORT).show();
                    
                    // Chama a lógica de impressão do ticket com os novos dados
                    br.fatecgru.gesto_de_estacionamento.util.ImpressoraHelper.imprimirTicketEntrada(
                        EntradaVeiculoActivity.this, ticketSalvo.getId(), placa, modelo + " - " + cor, ticketSalvo.getHoraEntrada()
                    );
                    
                    finish();
                } else {
                    // ERRO 400/500 da API (A vaga já está ocupada ou deu erro no Spring)
                    btnSalvarEImprimir.setEnabled(true);
                    Toast.makeText(EntradaVeiculoActivity.this, "ERRO: Esta vaga já está ocupada ou é inválida!", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<Ticket> call, Throwable t) {
                btnSalvarEImprimir.setEnabled(true);
                Toast.makeText(EntradaVeiculoActivity.this, "Falha de rede: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean allPermissionsGranted() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 10) {
            if (allPermissionsGranted()) {
                iniciarCamera();
            } else {
                Toast.makeText(this, "Permissão da câmera negada.", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Desliga a thread da câmera para economizar recursos
        cameraExecutor.shutdown();
    }
}