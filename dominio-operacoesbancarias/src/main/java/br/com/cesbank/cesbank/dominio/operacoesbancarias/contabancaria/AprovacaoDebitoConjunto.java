package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

/** Consentimento para um único débito exato; o consumo pertence à transação financeira. */
public final class AprovacaoDebitoConjunto
    implements dev.sauloaraujo.d5.framework.dominio.IAgregado<AprovacaoDebitoIdentificador> {
  private final AprovacaoDebitoIdentificador identificador;
  private final ContaBancariaIdentificador conta;
  private final String referencia;
  private final String assinatura;
  private final String solicitante;
  private final String caminho;
  private final Dinheiro valor;
  private final Set<String> titulares;
  private final Map<String, String> aprovacoes;
  private boolean consumida;

  public AprovacaoDebitoConjunto(
      AprovacaoDebitoIdentificador identificador,
      ContaBancariaIdentificador conta,
      String referencia,
      String assinatura,
      String solicitante,
      String caminho,
      Dinheiro valor,
      Set<String> titulares,
      Map<String, String> aprovacoes,
      boolean consumida) {
    this.identificador = Objects.requireNonNull(identificador);
    this.conta = Objects.requireNonNull(conta);
    this.referencia = Validate.notBlank(referencia);
    this.assinatura = Validate.notBlank(assinatura);
    this.solicitante = Validate.notBlank(solicitante);
    this.caminho = Validate.notBlank(caminho);
    this.valor = Objects.requireNonNull(valor);
    Validate.isTrue(valor.isPositivo(), "Débito deve ser positivo");
    this.titulares = Set.copyOf(titulares);
    this.titulares.forEach(t -> Validate.notBlank(t));
    this.aprovacoes = new HashMap<>(Map.copyOf(aprovacoes));
    this.consumida = consumida;
    Validate.isTrue(
        titulares.size() >= 2 && titulares.containsAll(aprovacoes.keySet()),
        "Aprovações incompatíveis com os titulares");
    Validate.isTrue(
        !consumida || aprovacoes.keySet().equals(titulares),
        "Débito consumido sem todos os aceites");
  }

  public void aprovar(String cliente, String usuario, Instant instante) {
    Validate.notBlank(usuario);
    Objects.requireNonNull(instante);
    if (!titulares.contains(Objects.requireNonNull(cliente)))
      throw new SecurityException("Aprovação não pertence ao titular");
    Validate.validState(!consumida, "Aprovação já utilizada");
    aprovacoes.putIfAbsent(cliente, usuario + " | " + instante);
  }

  public boolean todosAprovaram() {
    return aprovacoes.keySet().equals(titulares);
  }

  public void consumir() {
    Validate.validState(!consumida && todosAprovaram(), "Débito exige aprovação de todos");
    consumida = true;
  }

  @Override
  public Optional<AprovacaoDebitoIdentificador> getIdentificador() {
    return Optional.of(identificador);
  }

  public ContaBancariaIdentificador getConta() {
    return conta;
  }

  public String getReferencia() {
    return referencia;
  }

  public String getAssinatura() {
    return assinatura;
  }

  public String getSolicitante() {
    return solicitante;
  }

  public String getCaminho() {
    return caminho;
  }

  public Dinheiro getValor() {
    return valor;
  }

  public Set<String> getTitulares() {
    return titulares;
  }

  public Map<String, String> getAprovacoes() {
    return Map.copyOf(aprovacoes);
  }

  public boolean isConsumida() {
    return consumida;
  }
}
