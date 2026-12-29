package br.fatecgru.gesto_de_estacionamento.data;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface TicketApi {

    @POST("tickets/entrada")
    Call<Ticket> registrarEntrada(@Body TicketDTO dto);

    @PUT("tickets/saida/{id}")
    Call<Ticket> registrarSaida(@Path("id") Long id);

    @GET("tickets")
    Call<List<Ticket>> listarTodos();
    
    @GET("vagas")
    Call<List<Vaga>> listarVagas();

    @POST("vagas")
    Call<Vaga> criarVaga(@Body Vaga vaga);
}