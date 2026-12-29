package br.fatecgru.gesto_de_estacionamento;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private TextView tvContadorVeiculos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvContadorVeiculos = findViewById(R.id.tvContadorVeiculos);
        Button btnEntrada = findViewById(R.id.btnEntrada);
        Button btnSaida = findViewById(R.id.btnSaida);
        Button btnConfigurarImpressora = findViewById(R.id.btnConfigurarImpressora);
        Button btnHistorico = findViewById(R.id.btnHistorico);
        Button btnConfigurarIP = findViewById(R.id.btnConfigurarIP);

        // Ações dos botões para abrir as outras telas
        btnEntrada.setOnClickListener(v -> startActivity(new Intent(this, EntradaVeiculoActivity.class)));
        
        btnSaida.setOnClickListener(v -> startActivity(new Intent(this, SaidaVeiculoActivity.class)));
        
        btnConfigurarImpressora.setOnClickListener(v -> startActivity(new Intent(this, ConfiguracaoImpressoraActivity.class)));

        btnHistorico.setOnClickListener(v -> startActivity(new Intent(this, HistoricoActivity.class)));
        
        btnConfigurarIP.setOnClickListener(v -> configurarIpDoServidor());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Atualiza o contador toda vez que voltamos para a tela principal
        atualizarContador();
    }

    private void atualizarContador() {
        // Primeiro, garantimos que as 20 vagas existem no banco de dados.
        verificarECriarVagasIniciais();
        
        // Agora fazemos a chamada via rede através do Retrofit para o contador de tickets
        br.fatecgru.gesto_de_estacionamento.data.RetrofitClient.getApi(this).listarTodos().enqueue(new retrofit2.Callback<java.util.List<br.fatecgru.gesto_de_estacionamento.data.Ticket>>() {
            @Override
            public void onResponse(retrofit2.Call<java.util.List<br.fatecgru.gesto_de_estacionamento.data.Ticket>> call, retrofit2.Response<java.util.List<br.fatecgru.gesto_de_estacionamento.data.Ticket>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    int total = response.body().size();
                    tvContadorVeiculos.setText("Carros registrados na API: " + total);
                } else {
                    tvContadorVeiculos.setText("Falha ao buscar carros da API");
                }
            }

            @Override
            public void onFailure(retrofit2.Call<java.util.List<br.fatecgru.gesto_de_estacionamento.data.Ticket>> call, Throwable t) {
                tvContadorVeiculos.setText("Erro de Conexão com API (XAMPP ativo?)");
            }
        });
    }

    private void verificarECriarVagasIniciais() {
        br.fatecgru.gesto_de_estacionamento.data.RetrofitClient.getApi(this).listarVagas().enqueue(new retrofit2.Callback<java.util.List<br.fatecgru.gesto_de_estacionamento.data.Vaga>>() {
            @Override
            public void onResponse(retrofit2.Call<java.util.List<br.fatecgru.gesto_de_estacionamento.data.Vaga>> call, retrofit2.Response<java.util.List<br.fatecgru.gesto_de_estacionamento.data.Vaga>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    if (response.body().isEmpty()) {
                        // Se o banco está vazio, manda criar as 20 vagas (Vaga 1 até Vaga 20)
                        for (int i = 1; i <= 20; i++) {
                            br.fatecgru.gesto_de_estacionamento.data.Vaga novaVaga = new br.fatecgru.gesto_de_estacionamento.data.Vaga();
                            novaVaga.setCodigo("Vaga " + i);
                            br.fatecgru.gesto_de_estacionamento.data.RetrofitClient.getApi(MainActivity.this).criarVaga(novaVaga).enqueue(new retrofit2.Callback<br.fatecgru.gesto_de_estacionamento.data.Vaga>() {
                                @Override
                                public void onResponse(retrofit2.Call<br.fatecgru.gesto_de_estacionamento.data.Vaga> c, retrofit2.Response<br.fatecgru.gesto_de_estacionamento.data.Vaga> r) {}
                                @Override
                                public void onFailure(retrofit2.Call<br.fatecgru.gesto_de_estacionamento.data.Vaga> c, Throwable t) {}
                            });
                        }
                    }
                }
            }

            @Override
            public void onFailure(retrofit2.Call<java.util.List<br.fatecgru.gesto_de_estacionamento.data.Vaga>> call, Throwable t) {
            }
        });
    }

    private void configurarIpDoServidor() {
        android.widget.EditText etIp = new android.widget.EditText(this);
        String ipSalvo = getSharedPreferences("EstacionamentoPrefs", MODE_PRIVATE).getString("ip_servidor", "10.95.77.127");
        etIp.setText(ipSalvo);
        etIp.setHint("Ex: 192.168.0.15");

        new android.app.AlertDialog.Builder(this)
                .setTitle("Configurar IP do Spring Boot")
                .setMessage("Digite o IP do computador que está rodando a API na rede Wi-Fi:")
                .setView(etIp)
                .setPositiveButton("Salvar", (dialog, which) -> {
                    String novoIp = etIp.getText().toString().trim();
                    getSharedPreferences("EstacionamentoPrefs", MODE_PRIVATE)
                            .edit()
                            .putString("ip_servidor", novoIp)
                            .apply();
                    
                    // Tenta atualizar a tela já com o IP novo
                    atualizarContador();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}