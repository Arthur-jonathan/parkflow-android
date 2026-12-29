package br.fatecgru.gesto_de_estacionamento.util;

import android.content.Context;
import android.widget.Toast;

import br.fatecgru.gesto_de_estacionamento.ConfiguracaoImpressoraActivity;
import com.dantsu.escposprinter.EscPosPrinter;
import com.dantsu.escposprinter.connection.bluetooth.BluetoothConnection;
import com.dantsu.escposprinter.connection.bluetooth.BluetoothPrintersConnections;

import java.util.Locale;

public class ImpressoraHelper {

    // Método responsável por imprimir o ticket de entrada com o QR Code
    public static void imprimirTicketEntrada(Context context, long idTicket, String placa, String nomeCliente, String dataEntrada) {
        String dataFormatada = FormatadorData.formatarParaBR(dataEntrada);
        try {
            BluetoothConnection conexao = obterConexao();
            if (conexao == null) {
                Toast.makeText(context, "Nenhuma impressora conectada! Salvo apenas no banco.", Toast.LENGTH_LONG).show();
                return;
            }

            // Retornando para 32 caracteres (Padrão exato físico da impressora 58mm)
            EscPosPrinter printer = new EscPosPrinter(conexao, 203, 20f, 28);

            // Monta o layout do Ticket de Entrada
            String textoImpressao = 
                "[C]<b>ESTACIONAMENTO FATEC</b>\n" +
                "[L]\n" +
                "[C]================================\n" +
                "[L]\n" +
                "[C]<b>TICKET DE ENTRADA</b>\n" +
                "[L]\n" +
                "[L]<b>Num do Ticket:</b> " + idTicket + "\n" +
                "[L]<b>Placa:</b> " + placa + "\n" +
                "[L]<b>Cliente:</b> " + nomeCliente + "\n" +
                "[L]<b>Data/Hora:</b> " + dataFormatada + "\n" +
                "[L]\n" +
                "[C]================================\n" +
                // A tag <qrcode> já gera o QR code de forma nativa na impressora térmica!
                "[C]<qrcode size='30'>" + idTicket + "</qrcode>\n" +
                "[L]\n" +
                "[C]Aponte o QR Code na saida\n" +
                        "[L]\n" +
                        "[L]\n" +
                        "[L]\n\n";

            printer.printFormattedText(textoImpressao);

        } catch (Exception e) {
            Toast.makeText(context, "Erro na impressao: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // Método responsável por imprimir o recibo de pagamento na saída
    public static void imprimirReciboSaida(Context context, long idTicket, String placa, String entrada, String saida, double valor, String caminhoFoto) {
        String entradaFormatada = FormatadorData.formatarParaBR(entrada);
        String saidaFormatada = FormatadorData.formatarParaBR(saida);
        try {
            BluetoothConnection conexao = obterConexao();
            if (conexao == null) {
                Toast.makeText(context, "Nenhuma impressora conectada!", Toast.LENGTH_LONG).show();
                return;
            }

            // Retornando para 32 caracteres (Padrão exato físico da impressora 58mm)
            EscPosPrinter printer = new EscPosPrinter(conexao, 203, 40f, 28);

            String tagImagem = "";
            if (caminhoFoto != null) {
                android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeFile(caminhoFoto);
                if (bitmap != null) {
                    // Impressora 58mm suporta max ~380px de largura. Escalando para ficar seguro.
                    int width = 300;
                    int height = (bitmap.getHeight() * width) / bitmap.getWidth();
                    android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(bitmap, width, height, true);
                    android.graphics.drawable.Drawable drawable = new android.graphics.drawable.BitmapDrawable(context.getResources(), scaled);
                    tagImagem = "[C]<img>" + com.dantsu.escposprinter.textparser.PrinterTextParserImg.bitmapToHexadecimalString(printer, drawable) + "</img>\n[L]\n";
                }
            }

            // Formata o valor monetário para duas casas decimais
            String valorFormatado = String.format(Locale.getDefault(), "R$ %.2f", valor);

            // Monta o layout do Recibo de Pagamento
            String textoImpressao = 
                "[C]<b>ESTACIONAMENTO FATEC</b>\n" +
                "[L]\n" +
                tagImagem +
                "[C]================================\n" +
                "[L]\n" +
                "[C]<b>RECIBO DE PAGAMENTO</b>\n" +
                "[L]\n" +
                "[L]<b>Ticket:</b> " + idTicket + "\n" +
                "[L]<b>Placa:</b> " + placa + "\n" +
                "[L]<b>Entrada:</b> " + entradaFormatada + "\n" +
                "[L]<b>Saida:</b> " + saidaFormatada + "\n" +
                "[L]\n" +
                "[C]<b>TOTAL PAGO:</b>" + valorFormatado + "\n" +
                "[L]\n" +
                "[C]================================\n" +
                "[C]Obrigado e volte sempre!\n" +
                "[L]\n" +
                "[L]\n" +
                "[L]\n\n";

            printer.printFormattedText(textoImpressao);

        } catch (Exception e) {
            Toast.makeText(context, "Erro na impressao: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // Verifica se tem uma impressora selecionada na tela de configuração. Se não, pega a primeira pareada.
    @SuppressWarnings("MissingPermission")
    private static BluetoothConnection obterConexao() {
        if (ConfiguracaoImpressoraActivity.impressoraSelecionada != null) {
            return ConfiguracaoImpressoraActivity.impressoraSelecionada;
        } else {
            // Se o usuário esqueceu de selecionar, tenta achar qualquer uma
            BluetoothPrintersConnections connections = new BluetoothPrintersConnections();
            BluetoothConnection[] impresorasPareadas = connections.getList();
            if (impresorasPareadas != null && impresorasPareadas.length > 0) {
                return impresorasPareadas[0];
            }
            return null;
        }
    }
}