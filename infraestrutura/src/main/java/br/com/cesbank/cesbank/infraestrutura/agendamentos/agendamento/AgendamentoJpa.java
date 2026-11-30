package br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "AGD_AGENDAMENTO")
public class AgendamentoJpa implements IAgregadoJpa<Agendamento> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "AGD_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "AGD_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Column(name = "AGD_CLIENTE", columnDefinition = "text")
  private String cliente;

  @NotNull
  @Column(name = "AGD_CONTA", columnDefinition = "text")
  private String conta;

  @NotNull
  @Size(max = 36)
  @Column(name = "AGD_REQUISICAO", unique = true)
  private String requisicao;

  @NotNull
  @Column(name = "AGD_ASSINATURA", columnDefinition = "text")
  private String assinatura;

  @NotNull
  @Column(name = "AGD_INICIO")
  private LocalDate inicio;

  @NotNull
  @Size(max = 20)
  @Column(name = "AGD_FREQUENCIA")
  private String frequencia;

  @Column(name = "AGD_QUANTIDADE")
  private @Nullable Integer quantidade;

  @Column(name = "AGD_FIM")
  private @Nullable LocalDate fim;

  @Column(name = "AGD_ANTERIOR")
  private boolean anterior;

  @Column(name = "AGD_ENCERRADO")
  private boolean encerrado;

  @SuppressWarnings("NullAway.Init")
  protected AgendamentoJpa() {}

  public AgendamentoJpa(
      @Nullable Long identificador,
      String cliente,
      String conta,
      String requisicao,
      String assinatura,
      LocalDate inicio,
      String frequencia,
      @Nullable Integer quantidade,
      @Nullable LocalDate fim,
      boolean anterior,
      boolean encerrado) {
    this.identificador = identificador;
    this.cliente = cliente;
    this.conta = conta;
    this.requisicao = requisicao;
    this.assinatura = assinatura;
    this.inicio = inicio;
    this.frequencia = frequencia;
    this.quantidade = quantidade;
    this.fim = fim;
    this.anterior = anterior;
    this.encerrado = encerrado;
  }

  public static AgendamentoJpa de(Agendamento a) {
    var r = a.getRegra();
    return new AgendamentoJpa(
        a.getIdentificador().map(i -> Long.valueOf(i.toString())).orElse(null),
        a.getCliente(),
        a.getConta(),
        a.getRequisicao(),
        a.getAssinatura(),
        r.inicio(),
        r.frequencia().name(),
        r.quantidade().orElse(null),
        r.fim().orElse(null),
        r.diaUtilAnterior(),
        a.isEncerrado());
  }

  public Agendamento paraDominio() {
    return new Agendamento(
        Optional.ofNullable(identificador).map(i -> new AgendamentoIdentificador(i.toString())),
        cliente,
        conta,
        requisicao,
        assinatura,
        new RegraRecorrencia(
            inicio,
            Frequencia.valueOf(frequencia),
            Optional.ofNullable(quantidade),
            Optional.ofNullable(fim),
            anterior),
        encerrado);
  }

  public @Nullable Long getIdentificador() {
    return identificador;
  }

  public @Nullable Long getVersao() {
    return versao;
  }

  public void definirVersao(@Nullable Long valor) {
    versao = valor;
  }
}
