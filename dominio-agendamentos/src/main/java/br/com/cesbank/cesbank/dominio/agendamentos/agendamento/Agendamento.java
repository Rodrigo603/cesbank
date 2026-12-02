package br.com.cesbank.cesbank.dominio.agendamentos.agendamento;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class Agendamento implements IAgregado<AgendamentoIdentificador> {
  private final Optional<AgendamentoIdentificador> identificador;
  private final String cliente;
  private final String conta;
  private final String requisicao;
  private final String assinatura;
  private final RegraRecorrencia regra;
  private boolean encerrado;

  public Agendamento(
      Optional<AgendamentoIdentificador> identificador,
      String cliente,
      String conta,
      String requisicao,
      String assinatura,
      RegraRecorrencia regra,
      boolean encerrado) {
    this.identificador = Objects.requireNonNull(identificador);
    this.cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    this.conta = Validate.notBlank(conta, "Conta obrigatória");
    this.requisicao = UUID.fromString(Objects.requireNonNull(requisicao)).toString();
    this.assinatura = Validate.notBlank(assinatura, "Assinatura obrigatória");
    this.regra = Objects.requireNonNull(regra);
    this.encerrado = encerrado;
  }

  public void encerrar() {
    encerrado = true;
  }

  public Optional<AgendamentoIdentificador> getIdentificador() {
    return identificador;
  }

  public String getCliente() {
    return cliente;
  }

  public String getConta() {
    return conta;
  }

  public String getRequisicao() {
    return requisicao;
  }

  public String getAssinatura() {
    return assinatura;
  }

  public RegraRecorrencia getRegra() {
    return regra;
  }

  public boolean isEncerrado() {
    return encerrado;
  }
}
