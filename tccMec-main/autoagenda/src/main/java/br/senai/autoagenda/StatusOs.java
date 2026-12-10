package br.senai.autoagenda;

public enum StatusOs {
    AGENDADO("Agendado"), RECEBIDO("Recebido"), EM_DIAGNOSTICO("Em diagnóstico"),
    AGUARDANDO_APROVACAO("Aguardando aprovação"), EM_REPARO("Em reparo"),
    PRONTO("Pronto"), ENTREGUE("Entregue"), CANCELADO("Cancelado");

    private final String rotulo;
    StatusOs(String rotulo) { this.rotulo = rotulo; }
    public String getRotulo() { return rotulo; }
}
