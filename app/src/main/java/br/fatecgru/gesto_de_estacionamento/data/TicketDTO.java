package br.fatecgru.gesto_de_estacionamento.data;

public class TicketDTO {

    private String placa;
    private String modelo;
    private String cor;
    private Long idVaga; // Qual vaga o operador escolheu na tela

    public String getPlaca() { return placa; }
    public void setPlaca(String placa) { this.placa = placa; }

    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }

    public String getCor() { return cor; }
    public void setCor(String cor) { this.cor = cor; }

    public Long getIdVaga() { return idVaga; }
    public void setIdVaga(Long idVaga) { this.idVaga = idVaga; }
}