package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import java.util.Objects;

public abstract class CodificadorCelulaCsvDecorador implements ICodificadorCelulaCsv {
  private final ICodificadorCelulaCsv envolvido;

  protected CodificadorCelulaCsvDecorador(ICodificadorCelulaCsv envolvido) {
    this.envolvido = Objects.requireNonNull(envolvido);
  }

  @Override
  public String codificar(String texto) {
    return envolvido.codificar(Objects.requireNonNull(texto));
  }
}
