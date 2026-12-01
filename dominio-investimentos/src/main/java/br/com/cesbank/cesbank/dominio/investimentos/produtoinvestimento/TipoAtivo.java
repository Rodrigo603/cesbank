package br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento;

public enum TipoAtivo {
  CDB,
  FUNDO,
  ACAO;

  public boolean isRendaFixa() {
    return this != ACAO;
  }
}
