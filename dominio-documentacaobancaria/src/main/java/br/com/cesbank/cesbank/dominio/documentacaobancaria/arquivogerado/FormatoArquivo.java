package br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado;

public enum FormatoArquivo {
  PDF("application/pdf", "pdf"),
  CSV("text/csv; charset=UTF-8", "csv");
  private final String tipoConteudo;
  private final String extensao;

  FormatoArquivo(String tipoConteudo, String extensao) {
    this.tipoConteudo = tipoConteudo;
    this.extensao = extensao;
  }

  public String tipoConteudo() {
    return tipoConteudo;
  }

  public String extensao() {
    return extensao;
  }
}
