package br.fatecgru.gesto_de_estacionamento.data;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {
    // URL Padrão vazia (será preenchida dinamicamente pelo SharedPreferences)
    private static Retrofit retrofit = null;
    private static String baseUrlAtual = "";

    public static Retrofit getClient(android.content.Context context) {
        String ipSalvo = context.getSharedPreferences("EstacionamentoPrefs", android.content.Context.MODE_PRIVATE).getString("ip_servidor", "10.95.77.127");
        String urlEsperada = "http://" + ipSalvo + ":8080/";

        if (retrofit == null || !baseUrlAtual.equals(urlEsperada)) {
            baseUrlAtual = urlEsperada;
            retrofit = new Retrofit.Builder()
                    .baseUrl(baseUrlAtual)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    public static TicketApi getApi(android.content.Context context) {
        return getClient(context).create(TicketApi.class);
    }
}