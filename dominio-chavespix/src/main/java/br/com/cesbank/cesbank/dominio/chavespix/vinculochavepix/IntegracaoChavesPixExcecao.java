package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

public final class IntegracaoChavesPixExcecao extends RuntimeException {
  public IntegracaoChavesPixExcecao(String mensagem, Throwable causa) {
    super(mensagem, causa);
  }

  public IntegracaoChavesPixExcecao(String mensagem) {
    super(mensagem);
  }
}