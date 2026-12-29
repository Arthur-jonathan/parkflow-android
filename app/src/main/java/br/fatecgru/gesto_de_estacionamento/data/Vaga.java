package br.fatecgru.gesto_de_estacionamento.data;

public class Vaga {
    private Long id;
    private String codigo; // Ex: A1, A2
    private boolean ocupada;
    private Veiculo veiculo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public boolean isOcupada() { return ocupada; }
    public void setOcupada(boolean ocupada) { this.ocupada = ocupada; }

    public Veiculo getVeiculo() { return veiculo; }
    public void setVeiculo(Veiculo veiculo) { this.veiculo = veiculo; }

    // Utilizado para mostrar o nome da vaga bonito no Spinner
    @Override
    public String toString() {
        return (codigo != null ? codigo : "Vaga " + id) + (ocupada ? " (Ocupada)" : " (Livre)");
    }
}