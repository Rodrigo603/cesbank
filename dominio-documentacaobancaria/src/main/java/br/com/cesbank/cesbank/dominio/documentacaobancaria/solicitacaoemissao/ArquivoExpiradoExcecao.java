package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

public final class ArquivoExpiradoExcecao extends IllegalStateException {
  public ArquivoExpiradoExcecao() {
    super("Arquivo expirado. Solicite uma nova emissão.");
  }
}
