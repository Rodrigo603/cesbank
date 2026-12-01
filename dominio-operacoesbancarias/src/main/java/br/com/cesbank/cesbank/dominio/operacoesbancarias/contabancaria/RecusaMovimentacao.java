package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

public enum RecusaMovimentacao {
  CONTA_INEXISTENTE_OU_INATIVA(
      "ContaInexistenteOuInativa", "A conta de destino não existe ou não está ativa."),
  SALDO_INSUFICIENTE("SaldoInsuficiente", "O saldo disponível é menor que o valor da operação."),
  LIMITE_DIARIO_EXCEDIDO("LimiteDiarioExcedido", "O valor ultrapassa o limite diário configurado."),
  LIMITE_NOTURNO_EXCEDIDO(
      "LimiteNoturnoExcedido", "O valor ultrapassa o limite permitido entre 20h e 6h."),
  LIMITE_POR_TRANSACAO_EXCEDIDO(
      "LimitePorTransacaoExcedido", "O valor ultrapassa o limite por transação configurado.");

  private final String codigo;
  private final String descricao;

  RecusaMovimentacao(String codigo, String descricao) {
    this.codigo = codigo;
    this.descricao = descricao;
  }

  public String getCodigo() {
    return codigo;
  }

  public String getDescricao() {
    return descricao;
  }

  public String mensagem() {
    return codigo + ": " + descricao;
  }
}
