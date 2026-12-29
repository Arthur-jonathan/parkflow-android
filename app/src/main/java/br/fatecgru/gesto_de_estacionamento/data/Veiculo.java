package br.fatecgru.gesto_de_estacionamento.data;

public class Veiculo {
    private Long idDeVeiculo;
    private String placa;
    private String modelo;
    private String cor;

    public Long getIdDeVeiculo() { return idDeVeiculo; }
    public void setIdDeVeiculo(Long idDeVeiculo) { this.idDeVeiculo = idDeVeiculo; }

    public String getPlaca() { return placa; }
    public void setPlaca(String placa) { this.placa = placa; }

    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }

    public String getCor() { return cor; }
    public void setCor(String cor) { this.cor = cor; }
}