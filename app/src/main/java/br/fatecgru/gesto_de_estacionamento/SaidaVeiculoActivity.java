package br.fatecgru.gesto_de_estacionamento;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.common.HybridBinarizer;

import java.io.File;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import br.fatecgru.gesto_de_estacionamento.data.RetrofitClient;
import br.fatecgru.gesto_de_estacionamento.data.Ticket;
import br.fatecgru.gesto_de_estacionamento.util.ImpressoraHelper;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SaidaVeiculoActivity extends AppCompatActivity {

    private PreviewView qrCodeViewFinder;
    private EditText etBuscaPlaca;
    private Button btnBuscarPlaca, btnFinalizarEImprimir;
    private LinearLayout layoutLeitorQrCode, layoutDetalhesCobranca;
    private ImageView ivFotoVeiculo;
    private TextView tvDadosVeiculo, tvTempoEValor;

    private ExecutorService cameraExecutor;
    private Long idTicketLido = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saida_veiculo);

        // Bindings
        qrCodeViewFinder = findViewById(R.id.qrCodeViewFinder);
        etBuscaPlaca = findViewById(R.id.etBuscaPlaca);
        btnBuscarPlaca = findViewById(R.id.btnBuscarPlaca);
        btnFinalizarEImprimir = findViewById(R.id.btnFinalizarEImprimir);
        layoutLeitorQrCode = findViewById(R.id.layoutLeitorQrCode);
        layoutDetalhesCobranca = findViewById(R.id.layoutDetalhesCobranca);
        ivFotoVeiculo = findViewById(R.id.ivFotoVeiculo);
        tvDadosVeiculo = findViewById(R.id.tvDadosVeiculo);
        tvTempoEValor = findViewById(R.id.tvTempoEValor);

        cameraExecutor = Executors.newSingleThreadExecutor();

        // Checar permissão para ler o QR Code
        if (allPermissionsGranted()) {
            iniciarLeitorQrCode();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 12);
        }

        // Ação de buscar manualmente pela placa
        btnBuscarPlaca.setOnClickListener(v -> buscarPorPlaca());

        // Ação de finalizar o pagamento
        btnFinalizarEImprimir.setOnClickListener(v -> finalizarPagamento());
    }

    private void iniciarLeitorQrCode() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(qrCodeViewFinder.getSurfaceProvider());

                // Configura a análise de imagem frame a frame para achar o QR Code
                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(cameraExecutor, new ImageAnalysis.Analyzer() {
                    @Override
                    public void analyze(@NonNull ImageProxy image) {
                        lerQrCodeFrame(image);
                    }
                });

                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);

            } catch (ExecutionException | InterruptedException e) {
                Toast.makeText(this, "Erro ao iniciar a câmera.", Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void lerQrCodeFrame(ImageProxy image) {
        // Converte a imagem da câmera para um formato que o ZXing entende
        ByteBuffer buffer = image.getPlanes()[0].getBuffer();
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);

        PlanarYUVLuminanceSource source = new PlanarYUVLuminanceSource(
                bytes, image.getWidth(), image.getHeight(), 0, 0, image.getWidth(), image.getHeight(), false
        );
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));

        try {
            // Tenta achar o QR Code
            Result result = new MultiFormatReader().decode(bitmap);
            String textoQrCode = result.getText();

            // Volta para a Thread principal (UI) para atualizar a tela
            runOnUiThread(() -> {
                try {
                    int idTicket = Integer.parseInt(textoQrCode);
                    buscarPorIdViaQrCode(idTicket);
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "QR Code inválido.", Toast.LENGTH_SHORT).show();
                }
            });

        } catch (NotFoundException e) {
            // Nenhum QR Code encontrado neste frame, ignora
        } finally {
            image.close();
        }
    }

    private void buscarPorIdViaQrCode(int id) {
        // Busca manual pelo ID usando o listarTodos e filtrando (apenas para evitar criar rota nova no Spring agora)
        RetrofitClient.getApi(this).listarTodos().enqueue(new Callback<java.util.List<Ticket>>() {
            @Override
            public void onResponse(Call<java.util.List<Ticket>> call, Response<java.util.List<Ticket>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Ticket ticketEncontrado = null;
                    for (Ticket t : response.body()) {
                        if (t.getId() == id && t.getHoraSaida() == null) {
                            ticketEncontrado = t;
                            break;
                        }
                    }
                    if (ticketEncontrado != null) {
                        carregarDadosDoVeiculo(ticketEncontrado);
                    } else {
                        Toast.makeText(SaidaVeiculoActivity.this, "Ticket inválido ou já pago!", Toast.LENGTH_SHORT).show();
                    }
                }
            }

            @Override
            public void onFailure(Call<java.util.List<Ticket>> call, Throwable t) {
                Toast.makeText(SaidaVeiculoActivity.this, "Falha de rede ao buscar", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private Ticket ticketFechadoCache = null;
    private String caminhoFoto = null;

    private void buscarPorPlaca() {
        String placa = etBuscaPlaca.getText().toString().trim();
        if (placa.isEmpty()) {
            Toast.makeText(this, "Digite a placa", Toast.LENGTH_SHORT).show();
            return;
        }

        // Busca manual: listar todos os tickets e filtrar pela placa no Android
        RetrofitClient.getApi(this).listarTodos().enqueue(new Callback<java.util.List<Ticket>>() {
            @Override
            public void onResponse(Call<java.util.List<Ticket>> call, Response<java.util.List<Ticket>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Ticket ticketEncontrado = null;
                    
                    for (Ticket t : response.body()) {
                        // Encontra o ticket com a mesma placa e que a horaSaida seja nula (ainda está no estacionamento)
                        if (t.getVeiculo() != null && t.getVeiculo().getPlaca().equalsIgnoreCase(placa) && t.getHoraSaida() == null) {
                            ticketEncontrado = t;
                            break;
                        }
                    }
                    
                    if (ticketEncontrado != null) {
                        carregarDadosDoVeiculo(ticketEncontrado);
                    } else {
                        Toast.makeText(SaidaVeiculoActivity.this, "Nenhum veículo estacionado com essa placa", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(SaidaVeiculoActivity.this, "Erro da API ao buscar veículos", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<java.util.List<Ticket>> call, Throwable t) {
                Toast.makeText(SaidaVeiculoActivity.this, "Falha de rede ao buscar", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void carregarDadosDoVeiculo(Ticket ticket) {
        idTicketLido = ticket.getId();
        
        layoutLeitorQrCode.setVisibility(View.GONE);
        layoutDetalhesCobranca.setVisibility(View.VISIBLE);

        String texto = "Ticket ID: " + ticket.getId() + 
                       "\nPlaca: " + ticket.getVeiculo().getPlaca() + 
                       "\nVaga: " + ticket.getVaga().getCodigo();
        tvDadosVeiculo.setText(texto);
        tvTempoEValor.setText("Aperte o botão abaixo para calcular o tempo e fechar o ticket.");
        btnFinalizarEImprimir.setText("Fechar Ticket");

        // Recupera e exibe a foto salva localmente na hora da Entrada
        caminhoFoto = getSharedPreferences("EstacionamentoPrefs", MODE_PRIVATE).getString("foto_" + ticket.getId(), null);
        if (caminhoFoto != null) {
            ivFotoVeiculo.setImageBitmap(android.graphics.BitmapFactory.decodeFile(caminhoFoto));
            ivFotoVeiculo.setVisibility(View.VISIBLE);
        }
    }

    private void finalizarPagamento() {
        if (idTicketLido == null) return;

        if (ticketFechadoCache != null) {
            // Segunda vez que clica (Imprimir)
            ImpressoraHelper.imprimirReciboSaida(this, ticketFechadoCache.getId(), ticketFechadoCache.getVeiculo().getPlaca(), 
                    ticketFechadoCache.getHoraEntrada(), ticketFechadoCache.getHoraSaida(), ticketFechadoCache.getValorPago(), caminhoFoto);
            finish();
            return;
        }
        
        btnFinalizarEImprimir.setEnabled(false);

        // Faz o PUT na API de Saída para o ticket lido
        RetrofitClient.getApi(this).registrarSaida(idTicketLido).enqueue(new Callback<Ticket>() {
            @Override
            public void onResponse(Call<Ticket> call, Response<Ticket> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ticketFechadoCache = response.body();

                    tvTempoEValor.setText("SAÍDA REGISTRADA!\n\nEntrada: " + br.fatecgru.gesto_de_estacionamento.util.FormatadorData.formatarParaBR(ticketFechadoCache.getHoraEntrada()) + 
                                          "\nSaída: " + br.fatecgru.gesto_de_estacionamento.util.FormatadorData.formatarParaBR(ticketFechadoCache.getHoraSaida()) + 
                                          "\n\nTOTAL A PAGAR: R$ " + String.format(Locale.getDefault(), "%.2f", ticketFechadoCache.getValorPago()));
                    tvTempoEValor.setTextSize(20f);
                    tvTempoEValor.setTextColor(android.graphics.Color.parseColor("#4CAF50")); // Verde
                    
                    btnFinalizarEImprimir.setText("Imprimir Recibo e Concluir");
                    btnFinalizarEImprimir.setEnabled(true);
                } else {
                    btnFinalizarEImprimir.setEnabled(true);
                    Toast.makeText(SaidaVeiculoActivity.this, "Erro da API ao registrar saída do Ticket: " + idTicketLido, Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<Ticket> call, Throwable t) {
                btnFinalizarEImprimir.setEnabled(true);
                Toast.makeText(SaidaVeiculoActivity.this, "Falha de rede: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean allPermissionsGranted() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 12) {
            if (allPermissionsGranted()) {
                iniciarLeitorQrCode();
            } else {
                Toast.makeText(this, "Permissão da câmera negada.", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
    }
}