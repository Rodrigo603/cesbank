package br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class ArquivoGerado implements IAgregado<ArquivoGeradoIdentificador> {
  private final Optional<ArquivoGeradoIdentificador> identificador;
  private final FormatoArquivo formato;
  private Optional<byte[]> conteudo;

  public ArquivoGerado(
      Optional<ArquivoGeradoIdentificador> identificador,
      FormatoArquivo formato,
      Optional<byte[]> conteudo) {
    this.identificador = Objects.requireNonNull(identificador);
    this.formato = Objects.requireNonNull(formato);
    this.conteudo =
        Objects.requireNonNull(conteudo)
            .map(
                c -> {
                  Validate.isTrue(c.length > 0, "Arquivo vazio");
                  return c.clone();
                });
  }

  public static ArquivoGerado novo(FormatoArquivo formato, byte[] conteudo) {
    return new ArquivoGerado(
        Optional.empty(), formato, Optional.of(Objects.requireNonNull(conteudo)));
  }

  public byte[] copiarConteudo() {
    return conteudo.orElseThrow(() -> new IllegalStateException("Conteúdo descartado")).clone();
  }

  public void descartar() {
    conteudo = Optional.empty();
  }

  public boolean isDescartado() {
    return conteudo.isEmpty();
  }

  public Optional<ArquivoGeradoIdentificador> getIdentificador() {
    return identificador;
  }

  public FormatoArquivo getFormato() {
    return formato;
  }
}
