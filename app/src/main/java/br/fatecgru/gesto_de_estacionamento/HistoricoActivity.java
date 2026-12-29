package br.fatecgru.gesto_de_estacionamento;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import br.fatecgru.gesto_de_estacionamento.data.RetrofitClient;
import br.fatecgru.gesto_de_estacionamento.data.Ticket;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HistoricoActivity extends AppCompatActivity {

    private ListView lvHistorico;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historico);

        lvHistorico = findViewById(R.id.lvHistorico);

        carregarHistorico();
    }

    private void carregarHistorico() {
        RetrofitClient.getApi(this).listarTodos().enqueue(new Callback<List<Ticket>>() {
            @Override
            public void onResponse(Call<List<Ticket>> call, Response<List<Ticket>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<String> exibicao = new ArrayList<>();
                    
                    for (Ticket t : response.body()) {
                        String status = (t.getHoraSaida() == null) ? "ESTACIONADO" : "PAGO/SAIU";
                        String placa = (t.getVeiculo() != null) ? t.getVeiculo().getPlaca() : "Desconhecida";
                        String vaga = (t.getVaga() != null && t.getVaga().getCodigo() != null) ? t.getVaga().getCodigo() : "Sem Vaga";
                        
                        String item = "Placa: " + placa + " | " + vaga + "\nStatus: " + status;
                        exibicao.add(item);
                    }
                    
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(HistoricoActivity.this, android.R.layout.simple_list_item_1, exibicao);
                    lvHistorico.setAdapter(adapter);
                } else {
                    Toast.makeText(HistoricoActivity.this, "Falha ao carregar histórico.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Ticket>> call, Throwable t) {
                Toast.makeText(HistoricoActivity.this, "Erro de rede: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}