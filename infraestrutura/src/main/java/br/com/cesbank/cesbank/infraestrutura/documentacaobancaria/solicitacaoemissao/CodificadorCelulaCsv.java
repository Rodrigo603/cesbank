package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import java.util.Objects;

public final class CodificadorCelulaCsv implements ICodificadorCelulaCsv {
  @Override
  public String codificar(String texto) {
    return "\"" + Objects.requireNonNull(texto).replace("\"", "\"\"") + "\"";
  }
}
