package br.senai.autoagenda;

public enum StatusOs {
    AGENDADO("Agendado"), RECEBIDO("Recebido"), EM_DIAGNOSTICO("Em diagnóstico"),
    AGUARDANDO_APROVACAO("Aguardando aprovação"), EM_REPARO("Em reparo"),
    PRONTO("Pronto"), ENTREGUE("Entregue"), CANCELADO("Cancelado");

    private final String rotulo;
    StatusOs(String rotulo) { this.rotulo = rotulo; }
    public String getRotulo() { return rotulo; }

    /**
     * Regra de transição: o status só avança (nunca volta) e pode ser cancelado até a entrega.
     * ENTREGUE e CANCELADO são finais: depois deles nada mais muda.
     */
    public boolean podeIrPara(StatusOs novo) {
        if (this == ENTREGUE || this == CANCELADO) return false;
        return novo.ordinal() > this.ordinal();
    }
}
