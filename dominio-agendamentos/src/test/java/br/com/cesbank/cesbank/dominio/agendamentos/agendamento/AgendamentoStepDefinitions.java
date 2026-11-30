package br.com.cesbank.cesbank.dominio.agendamentos.agendamento;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import io.cucumber.java.pt.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public class AgendamentoStepDefinitions {
  LocalDate hoje;
  LocalDate ajustada;
  List<LocalDate> datas;
  Exception erro;
  OcorrenciaExecucao ocorrencia;
  String referenciaAnterior;

  RegraRecorrencia regra(LocalDate data, boolean anterior) {
    return new RegraRecorrencia(
        data, Frequencia.AVULSA, Optional.empty(), Optional.empty(), anterior);
  }

  boolean util(LocalDate data) {
    return data.getDayOfWeek().getValue() < 6;
  }

  @Dado("que hoje é {string}")
  public void hoje(String data) {
    hoje = LocalDate.parse(data);
  }

  @Quando("agendo {string} com ajuste {string}")
  public void agendar(String data, String ajuste) {
    var d = LocalDate.parse(data);
    ajustada = regra(d, ajuste.equals("ANTERIOR")).ajustar(d, hoje, this::util);
  }

  @Então("a execução será em {string}")
  public void conferirData(String data) {
    assertEquals(LocalDate.parse(data), ajustada);
  }

  @Quando("tento agendar {string} com ajuste anterior")
  public void tentar(String data) {
    try {
      agendar(data, "ANTERIOR");
    } catch (Exception e) {
      erro = e;
    }
  }

  @Então("o agendamento é recusado")
  public void recusado() {
    assertInstanceOf(IllegalArgumentException.class, erro);
  }

  @Quando("programo três ocorrências mensais desde {string}")
  public void mensal(String data) {
    datas =
        new RegraRecorrencia(
                LocalDate.parse(data), Frequencia.MENSAL, Optional.of(3), Optional.empty(), false)
            .datas();
  }

  @Então("as datas nominais serão {string}")
  public void conferirDatas(String esperado) {
    assertEquals(Arrays.stream(esperado.split(",")).map(LocalDate::parse).toList(), datas);
  }

  @Quando("tento programar recorrência sem término")
  public void semTermino() {
    try {
      new RegraRecorrencia(
          hoje.plusDays(1), Frequencia.DIARIA, Optional.empty(), Optional.empty(), false);
    } catch (Exception e) {
      erro = e;
    }
  }

  @Dado("uma ocorrência pendente para {string} sem consulta de saldo prévia")
  public void pendente(String data) {
    var d = LocalDate.parse(data);
    ocorrencia =
        OcorrenciaExecucao.nova(
            new AgendamentoIdentificador("1"),
            1,
            d,
            d,
            new DadosPagamento(TipoPagamento.PIX, "destino", new BigDecimal("100.00")));
  }

  Instant instante() {
    return ocorrencia.getExecucao().atTime(10, 0).atZone(OcorrenciaExecucao.FUSO).toInstant();
  }

  @Quando("a operação é confirmada pela transação {string}")
  public void confirmar(String transacao) {
    ocorrencia.registrar(
        new ResultadoExecucao("CONFIRMADO", "Efetivada", Optional.of(transacao)),
        instante(),
        new PoliticaTentativas(3, 60));
  }

  @Então("a ocorrência fica {string}")
  public void situacao(String situacao) {
    assertEquals(situacao, ocorrencia.getSituacao().name());
  }

  @Então("uma nova execução é impedida")
  public void repetida() {
    assertThrows(IllegalStateException.class, () -> confirmar("outra"));
  }

  @Quando("três tentativas falham por saldo insuficiente")
  public void falhas() {
    for (int i = 0; i < 3; i++)
      ocorrencia.registrar(
          new ResultadoExecucao("TEMPORARIO", "Saldo insuficiente", Optional.empty()),
          instante().plusSeconds(3600L * i),
          new PoliticaTentativas(3, 60));
  }

  @Então("existe aviso pendente")
  public void aviso() {
    assertTrue(ocorrencia.avisoPendente());
  }

  @Então("editar a ocorrência é impedido")
  public void editar() {
    var d = ocorrencia.getExecucao().plusDays(1);
    assertThrows(
        IllegalStateException.class,
        () -> ocorrencia.alterar(ocorrencia.getPagamento(), d, d, d.minusDays(1)));
  }

  @Quando("cancelo em {string}")
  public void cancelar(String data) {
    ocorrencia.cancelar(LocalDate.parse(data));
  }

  @Quando("tento cancelar em {string}")
  public void tentarCancelar(String data) {
    try {
      cancelar(data);
    } catch (Exception e) {
      erro = e;
    }
  }

  @Então("o cancelamento é impedido")
  public void cancelamentoImpedido() {
    assertInstanceOf(IllegalStateException.class, erro);
  }

  @Quando("o destino é recusado definitivamente")
  public void definitivo() {
    ocorrencia.registrar(
        new ResultadoExecucao("DEFINITIVO", "Destino inexistente", Optional.empty()),
        instante(),
        new PoliticaTentativas(3, 60));
  }

  @Quando("uma tentativa falha e altero valor e destino no mesmo dia")
  public void alterarDepoisDaTentativa() {
    referenciaAnterior = ocorrencia.getReferencia();
    ocorrencia.registrar(
        new ResultadoExecucao("TEMPORARIO", "Sem saldo", Optional.empty()),
        instante(),
        new PoliticaTentativas(3, 60));
    var d = ocorrencia.getExecucao();
    ocorrencia.alterar(
        new DadosPagamento(TipoPagamento.PIX, "outro-destino", new BigDecimal("200.00")), d, d, d);
  }

  @Então("a alteração preserva a tentativa e usa nova referência financeira")
  public void conferirAlteracao() {
    assertEquals(1, ocorrencia.getTentativas().size());
    assertNotEquals(referenciaAnterior, ocorrencia.getReferencia());
    assertEquals("outro-destino", ocorrencia.getPagamento().destino());
    assertEquals(new BigDecimal("200.00"), ocorrencia.getPagamento().valor());
  }

  @Quando("altero os dados da ocorrência cancelada")
  public void alterarCancelada() {
    var d = ocorrencia.getExecucao().plusDays(1);
    ocorrencia.alterar(ocorrencia.getPagamento(), d, d, d.minusDays(1));
  }
}
