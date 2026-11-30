package br.com.cesbank.cesbank.dominio.favoritos.favorito;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class Favorito implements IAgregado<FavoritoIdentificador> {
  public static final int TAMANHO_APELIDO = 100;
  private final Optional<FavoritoIdentificador> identificador;
  private final String cliente;
  private String apelido;
  private DestinoValidado destino;
  private Instant validadoEm;
  private boolean invalido;
  private boolean removido;

  public Favorito(
      Optional<FavoritoIdentificador> identificador,
      String cliente,
      String apelido,
      DestinoValidado destino,
      Instant validadoEm,
      boolean invalido,
      boolean removido) {
    this.identificador = Objects.requireNonNull(identificador);
    this.cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    this.apelido = validarApelido(apelido);
    this.destino = Objects.requireNonNull(destino);
    this.validadoEm = Objects.requireNonNull(validadoEm);
    this.invalido = invalido;
    this.removido = removido;
  }

  public static String validarApelido(String apelido) {
    var texto = Validate.notBlank(apelido, "Apelido obrigatório").trim();
    Validate.isTrue(texto.length() <= TAMANHO_APELIDO, "Apelido excede 100 caracteres");
    return texto;
  }

  public static String normalizarApelido(String apelido) {
    return validarApelido(apelido).toLowerCase(Locale.ROOT);
  }

  private void exigirAtivo() {
    Validate.validState(!removido, "Favorito removido");
  }

  public void editarApelido(String apelido) {
    var texto = validarApelido(apelido);
    exigirAtivo();
    this.apelido = texto;
  }

  public void revalidar(DestinoValidado destino, Instant instante) {
    Objects.requireNonNull(destino);
    Objects.requireNonNull(instante);
    exigirAtivo();
    this.destino = destino;
    validadoEm = instante;
    invalido = false;
  }

  public void invalidar() {
    exigirAtivo();
    invalido = true;
  }

  public void remover() {
    exigirAtivo();
    removido = true;
  }

  public DestinoValidado paraUso() {
    exigirAtivo();
    Validate.validState(!invalido, "Favorito inválido: revalide antes de usar");
    return destino;
  }

  public Optional<FavoritoIdentificador> getIdentificador() {
    return identificador;
  }

  public String getCliente() {
    return cliente;
  }

  public String getApelido() {
    return apelido;
  }

  public DestinoValidado getDestino() {
    return destino;
  }

  public Instant getValidadoEm() {
    return validadoEm;
  }

  public boolean isInvalido() {
    return invalido;
  }

  public boolean isRemovido() {
    return removido;
  }
}
