package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

public final class ChaveJaExisteExcecao extends IllegalStateException {
  public ChaveJaExisteExcecao() {
    super("ChaveJaExiste");
  }
}