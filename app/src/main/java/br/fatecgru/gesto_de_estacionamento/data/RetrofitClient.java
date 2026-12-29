package br.fatecgru.gesto_de_estacionamento.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {
    private static Retrofit retrofit = null;
    private static String baseUrlAtual = "";

    public static Retrofit getClient(Context context) {
        Context appCtx = context.getApplicationContext();
        String ipSalvo = appCtx
                .getSharedPreferences("EstacionamentoPrefs", Context.MODE_PRIVATE)
                .getString("ip_servidor", "10.95.77.127");
        if (ipSalvo == null || ipSalvo.trim().isEmpty()) {
            ipSalvo = "10.95.77.127";
        }
        String urlEsperada = "http://" + ipSalvo.trim() + ":8080/";

        if (retrofit == null || !baseUrlAtual.equals(urlEsperada)) {
            baseUrlAtual = urlEsperada;
            OkHttpClient okHttpClient = new OkHttpClient.Builder()
                    .connectTimeout(1500, TimeUnit.MILLISECONDS)
                    .readTimeout(3500, TimeUnit.MILLISECONDS)
                    .addInterceptor(new LocalFallbackInterceptor(appCtx))
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(baseUrlAtual)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    public static TicketApi getApi(Context context) {
        return getClient(context).create(TicketApi.class);
    }

    /**
     * Conecta à API Spring Boot real na rede quando ativa; caso não haja servidor acessível
     * (ex.: usuário testando o APK diretamente no smartphone), processa os endpoints
     * localmente com persistência em SharedPreferences.
     */
    private static class LocalFallbackInterceptor implements Interceptor {
        private static final String PREFS_DB = "ParkFlowOfflineDB";
        private static final String KEY_VAGAS = "vagas_json";
        private static final String KEY_TICKETS = "tickets_json";
        private static final MediaType JSON_MEDIA = MediaType.parse("application/json; charset=utf-8");

        private final Context appContext;
        private final Gson gson = new Gson();

        LocalFallbackInterceptor(Context appContext) {
            this.appContext = appContext;
        }

        @Override
        public Response intercept(Chain chain) throws IOException {
            Request request = chain.request();
            try {
                return chain.proceed(request);
            } catch (IOException networkError) {
                return handleLocally(request);
            }
        }

        private synchronized Response handleLocally(Request request) throws IOException {
            SharedPreferences db = appContext.getSharedPreferences(PREFS_DB, Context.MODE_PRIVATE);
            ensureSeeded(db);

            String method = request.method().toUpperCase(Locale.ROOT);
            String path = request.url().encodedPath();
            String bodyStr = readBody(request);

            List<Vaga> vagas = loadVagas(db);
            List<Ticket> tickets = loadTickets(db);

            if ("GET".equals(method) && path.endsWith("/vagas")) {
                return jsonResponse(request, 200, gson.toJson(vagas));
            }

            if ("POST".equals(method) && path.endsWith("/vagas")) {
                Vaga nova = gson.fromJson(bodyStr, Vaga.class);
                if (nova == null) nova = new Vaga();
                if (nova.getId() == null) nova.setId((long) (vagas.size() + 1));
                if (nova.getCodigo() == null) nova.setCodigo("Vaga " + nova.getId());
                vagas.add(nova);
                saveVagas(db, vagas);
                return jsonResponse(request, 200, gson.toJson(nova));
            }

            if ("GET".equals(method) && path.endsWith("/tickets")) {
                return jsonResponse(request, 200, gson.toJson(tickets));
            }

            if ("POST".equals(method) && path.endsWith("/tickets/entrada")) {
                TicketDTO dto = gson.fromJson(bodyStr, TicketDTO.class);
                if (dto == null) dto = new TicketDTO();

                long nextId = 101L;
                for (Ticket t : tickets) {
                    if (t.getId() != null && t.getId() >= nextId) {
                        nextId = t.getId() + 1L;
                    }
                }

                Veiculo veiculo = new Veiculo();
                veiculo.setIdDeVeiculo(nextId);
                veiculo.setPlaca(dto.getPlaca() != null ? dto.getPlaca().toUpperCase(Locale.ROOT) : "SEM-PLACA");
                veiculo.setModelo(dto.getModelo() != null ? dto.getModelo() : "Veículo");
                veiculo.setCor(dto.getCor() != null ? dto.getCor() : "Prata");

                Vaga vagaEscolhida = null;
                if (dto.getIdVaga() != null) {
                    for (Vaga v : vagas) {
                        if (dto.getIdVaga().equals(v.getId())) {
                            vagaEscolhida = v;
                            break;
                        }
                    }
                }
                if (vagaEscolhida == null) {
                    for (Vaga v : vagas) {
                        if (!v.isOcupada()) {
                            vagaEscolhida = v;
                            break;
                        }
                    }
                }
                if (vagaEscolhida == null && !vagas.isEmpty()) {
                    vagaEscolhida = vagas.get(0);
                }
                if (vagaEscolhida != null) {
                    vagaEscolhida.setOcupada(true);
                    vagaEscolhida.setVeiculo(veiculo);
                }

                Ticket novoTicket = new Ticket();
                novoTicket.setId(nextId);
                novoTicket.setVeiculo(veiculo);
                novoTicket.setVaga(vagaEscolhida);
                novoTicket.setHoraEntrada(nowIso());
                novoTicket.setHoraSaida(null);
                novoTicket.setValorPago(null);

                tickets.add(0, novoTicket);
                saveVagas(db, vagas);
                saveTickets(db, tickets);
                return jsonResponse(request, 200, gson.toJson(novoTicket));
            }

            if ("PUT".equals(method) && path.contains("/tickets/saida/")) {
                String idPart = path.substring(path.lastIndexOf('/') + 1);
                long targetId;
                try {
                    targetId = Long.parseLong(idPart);
                } catch (NumberFormatException e) {
                    targetId = -1L;
                }

                Ticket alvo = null;
                for (Ticket t : tickets) {
                    if (t.getId() != null && t.getId() == targetId) {
                        alvo = t;
                        break;
                    }
                }
                if (alvo == null) {
                    for (Ticket t : tickets) {
                        if (t.getHoraSaida() == null) {
                            alvo = t;
                            break;
                        }
                    }
                }

                if (alvo == null) {
                    return jsonResponse(request, 404, "{\"erro\":\"Ticket nao encontrado\"}");
                }

                String saidaIso = nowIso();
                alvo.setHoraSaida(saidaIso);
                alvo.setValorPago(calcularTarifa(alvo.getHoraEntrada(), saidaIso));

                if (alvo.getVaga() != null && alvo.getVaga().getId() != null) {
                    for (Vaga v : vagas) {
                        if (alvo.getVaga().getId().equals(v.getId())) {
                            v.setOcupada(false);
                            v.setVeiculo(null);
                            break;
                        }
                    }
                }

                saveVagas(db, vagas);
                saveTickets(db, tickets);
                return jsonResponse(request, 200, gson.toJson(alvo));
            }

            return jsonResponse(request, 200, "[]");
        }

        private void ensureSeeded(SharedPreferences db) {
            if (db.contains(KEY_VAGAS)) return;

            List<Vaga> vagas = new ArrayList<>();
            for (long i = 1; i <= 20; i++) {
                Vaga v = new Vaga();
                v.setId(i);
                v.setCodigo("Vaga " + i);
                v.setOcupada(false);
                vagas.add(v);
            }

            Veiculo demoCar = new Veiculo();
            demoCar.setIdDeVeiculo(101L);
            demoCar.setPlaca("FATEC-26");
            demoCar.setModelo("Honda Civic");
            demoCar.setCor("Prata");

            Vaga v1 = vagas.get(0);
            v1.setOcupada(true);
            v1.setVeiculo(demoCar);

            Ticket demoTicket = new Ticket();
            demoTicket.setId(101L);
            demoTicket.setVeiculo(demoCar);
            demoTicket.setVaga(v1);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            demoTicket.setHoraEntrada(sdf.format(new Date(System.currentTimeMillis() - 45L * 60L * 1000L)));

            List<Ticket> tickets = new ArrayList<>();
            tickets.add(demoTicket);

            saveVagas(db, vagas);
            saveTickets(db, tickets);
        }

        private List<Vaga> loadVagas(SharedPreferences db) {
            Type type = new TypeToken<List<Vaga>>() {}.getType();
            List<Vaga> list = gson.fromJson(db.getString(KEY_VAGAS, "[]"), type);
            return list != null ? list : new ArrayList<>();
        }

        private List<Ticket> loadTickets(SharedPreferences db) {
            Type type = new TypeToken<List<Ticket>>() {}.getType();
            List<Ticket> list = gson.fromJson(db.getString(KEY_TICKETS, "[]"), type);
            return list != null ? list : new ArrayList<>();
        }

        private void saveVagas(SharedPreferences db, List<Vaga> vagas) {
            db.edit().putString(KEY_VAGAS, gson.toJson(vagas)).apply();
        }

        private void saveTickets(SharedPreferences db, List<Ticket> tickets) {
            db.edit().putString(KEY_TICKETS, gson.toJson(tickets)).apply();
        }

        private String readBody(Request request) throws IOException {
            if (request.body() == null) return "";
            Buffer buffer = new Buffer();
            request.body().writeTo(buffer);
            return buffer.readUtf8();
        }

        private String nowIso() {
            return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(new Date());
        }

        private double calcularTarifa(String entradaIso, String saidaIso) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
                Date d1 = sdf.parse(entradaIso);
                Date d2 = sdf.parse(saidaIso);
                if (d1 != null && d2 != null) {
                    long mins = Math.max(15L, (d2.getTime() - d1.getTime()) / 60000L);
                    long horasCobradas = Math.max(1L, (mins + 59L) / 60L);
                    return horasCobradas * 20.0;
                }
            } catch (Exception ignored) {
            }
            return 20.0;
        }

        private Response jsonResponse(Request request, int code, String json) {
            return new Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message(code == 200 ? "OK" : "Error")
                    .body(ResponseBody.create(JSON_MEDIA, json))
                    .build();
        }
    }
}
