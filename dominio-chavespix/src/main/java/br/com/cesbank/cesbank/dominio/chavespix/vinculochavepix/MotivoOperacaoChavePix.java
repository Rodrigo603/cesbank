package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

public enum MotivoOperacaoChavePix {
  SOLICITADO_PELO_USUARIO("Solicitado pelo usuário"),
  PORTABILIDADE("Portabilidade de chave"),
  REIVINDICACAO_DE_POSSE("Reivindicação de posse"),
  ENCERRAMENTO_DE_CONTA("Encerramento de conta"),
  FRAUDE_OU_SUSPEITA("Suspeita de fraude"),
  INATIVIDADE_OU_IRREGULARIDADE_CADASTRAL("Irregularidade cadastral na Receita Federal");

  private final String descricao;

  MotivoOperacaoChavePix(String descricao) {
    this.descricao = descricao;
  }

  public String getDescricao() {
    return descricao;
  }
}