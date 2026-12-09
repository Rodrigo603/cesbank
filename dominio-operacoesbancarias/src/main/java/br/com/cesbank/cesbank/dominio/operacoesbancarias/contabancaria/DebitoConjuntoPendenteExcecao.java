package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

public final class DebitoConjuntoPendenteExcecao extends IllegalStateException {
  private final String identificador;

  public DebitoConjuntoPendenteExcecao(String identificador) {
    super(
        "Débito aguardando aprovação de todos os titulares. Acesse Contas conjuntas para aprovar e"
            + " depois retome a operação.");
    this.identificador = java.util.Objects.requireNonNull(identificador);
  }

  public String getIdentificador() {
    return identificador;
  }
}
