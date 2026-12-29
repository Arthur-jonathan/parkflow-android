package br.fatecgru.gesto_de_estacionamento;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.dantsu.escposprinter.EscPosPrinter;
import com.dantsu.escposprinter.connection.bluetooth.BluetoothConnection;
import com.dantsu.escposprinter.connection.bluetooth.BluetoothPrintersConnections;

public class ConfiguracaoImpressoraActivity extends AppCompatActivity {

    private ListView lvDispositivos;
    private TextView tvStatusImpressora;
    private Button btnTestarImpressao;

    // Variável para guardar a conexão da impressora escolhida
    public static BluetoothConnection impressoraSelecionada = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_configuracao_impressora);

        lvDispositivos = findViewById(R.id.lvDispositivos);
        tvStatusImpressora = findViewById(R.id.tvStatusImpressora);
        btnTestarImpressao = findViewById(R.id.btnTestarImpressao);

        // Checar permissões de Bluetooth para listar dispositivos
        if (checarPermissoesBluetooth()) {
            listarImpressoras();
        }

        // Ação do botão de teste
        btnTestarImpressao.setOnClickListener(v -> testarImpressao());
    }

    private boolean checarPermissoesBluetooth() {
        // No Android 12 ou superior (API 31+), as permissões de Bluetooth mudaram
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN}, 11);
                return false;
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.BLUETOOTH, Manifest.permission.BLUETOOTH_ADMIN}, 11);
                return false;
            }
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 11) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Se a permissão foi concedida, lista as impressoras
                listarImpressoras();
            } else {
                Toast.makeText(this, "Permissão de Bluetooth negada.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @SuppressWarnings("MissingPermission")
    private void listarImpressoras() {
        // Busca todos os dispositivos Bluetooth pareados usando a biblioteca Dantsu
        BluetoothPrintersConnections connections = new BluetoothPrintersConnections();
        BluetoothConnection[] impresorasPareadas = connections.getList();

        if (impresorasPareadas == null || impresorasPareadas.length == 0) {
            Toast.makeText(this, "Nenhuma impressora Bluetooth pareada encontrada no celular.", Toast.LENGTH_LONG).show();
            return;
        }

        // Cria uma lista de nomes para colocar no ListView
        String[] nomesDispositivos = new String[impresorasPareadas.length];
        for (int i = 0; i < impresorasPareadas.length; i++) {
            nomesDispositivos[i] = impresorasPareadas[i].getDevice().getName();
        }

        // Configura o ListView para mostrar os nomes
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, nomesDispositivos);
        lvDispositivos.setAdapter(adapter);

        // Quando clicar em um nome da lista...
        lvDispositivos.setOnItemClickListener((parent, view, position, id) -> {
            // Salva a impressora escolhida na variável global
            impressoraSelecionada = impresorasPareadas[position];
            tvStatusImpressora.setText(getString(R.string.impressora_selecionada_format, impressoraSelecionada.getDevice().getName()));
            
            // Habilita o botão de teste
            btnTestarImpressao.setEnabled(true);
            
            Toast.makeText(this, "Impressora " + impressoraSelecionada.getDevice().getName() + " pronta!", Toast.LENGTH_SHORT).show();
        });
    }

    private void testarImpressao() {
        if (impressoraSelecionada == null) return;

        try {
            // Retornando para 32 caracteres (Padrão exato físico da impressora 58mm)
            EscPosPrinter printer = new EscPosPrinter(impressoraSelecionada, 203, 35f, 32);
            
            // Monta o texto de teste usando as tags da biblioteca
            String teste = "[C]<b>TESTE DE IMPRESSAO</b>\n" +
                           "[L]\n" +
                           "[C]A impressora configurada\n" +
                           "[C]e pronta para uso!\n" +
                           "[L]\n" +
                           "[C]Obrigado por usar nosso app!\n" +
                           "[L]\n\n"; // 2 quebras de linha a mais para dar espaço pro rasgo do papel

            // Envia para impressão
            printer.printFormattedText(teste);
            
            Toast.makeText(this, "Enviado para a impressora!", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this, "Erro ao imprimir: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}