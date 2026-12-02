package br.com.cesbank.cesbank.dominio.agendamentos.agendamento;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AgendamentoServicoTest {
  IAgendamentoRepositorio series = mock(IAgendamentoRepositorio.class);
  IOcorrenciaExecucaoRepositorio ocorrencias = mock(IOcorrenciaExecucaoRepositorio.class);
  IClienteAgendamentoConsulta identidade = () -> "cliente1";
  IContaAgendamentoConsulta contas = mock(IContaAgendamentoConsulta.class);
  ICalendarioBancario calendario = d -> d.getDayOfWeek().getValue() < 6;
  Instant agora = Instant.parse("2026-11-30T12:00:00Z");

  PedidoAgendamento pedido() {
    return new PedidoAgendamento(
        "d83a8085-d6df-4d3a-9961-d42d46cacde0",
        "conta1",
        TipoPagamento.PIX,
        "chave",
        new BigDecimal("100.00"),
        LocalDate.of(2026, 12, 1),
        Frequencia.MENSAL,
        Optional.of(3),
        Optional.empty(),
        false);
  }

  Agendamento salvo(PedidoAgendamento p) {
    return new Agendamento(
        Optional.of(new AgendamentoIdentificador("1")),
        "cliente1",
        p.conta(),
        p.requisicao(),
        p.assinatura(),
        p.regra(),
        false);
  }

  ISegurancaServico seguranca() {
    var s = mock(ISegurancaServico.class);
    when(s.possuiAutorizacao(anyString())).thenReturn(true);
    return s;
  }

  AgendamentoServico servico() {
    return new AgendamentoServico(
        seguranca(),
        series,
        ocorrencias,
        Optional.of(identidade),
        Optional.of(contas),
        Optional.of(calendario));
  }

  @Test
  void registraSemSaldoOuExecucaoFinanceiraEComReferenciasDistintas() {
    var p = pedido();
    when(series.incluir(any())).thenReturn(salvo(p));
    servico().programar(p, agora);
    verify(contas).validarContaPropriaAtiva("cliente1", "conta1");
    var captor = ArgumentCaptor.forClass(OcorrenciaExecucao.class);
    verify(ocorrencias, times(3)).incluir(captor.capture());
    assertEquals(
        3,
        captor.getAllValues().stream().map(OcorrenciaExecucao::getReferencia).distinct().count());
    assertTrue(captor.getAllValues().stream().allMatch(o -> o.getTentativas().isEmpty()));
  }

  @Test
  void reenvioMesmoConteudoNaoCriaNovamente() {
    var p = pedido();
    when(series.existePorRequisicao(p.requisicao())).thenReturn(true);
    when(series.buscarPorRequisicao(p.requisicao())).thenReturn(salvo(p));
    assertEquals(
        "1",
        servico()
            .programar(p, agora.plusSeconds(864000))
            .getIdentificador()
            .orElseThrow()
            .toString());
    verifyNoInteractions(contas, ocorrencias);
    verify(series, never()).incluir(any());
  }

  @Test
  void reenvioComOutroConteudoERecusado() {
    var p = pedido();
    when(series.existePorRequisicao(p.requisicao())).thenReturn(true);
    when(series.buscarPorRequisicao(p.requisicao()))
        .thenReturn(
            new Agendamento(
                Optional.of(new AgendamentoIdentificador("1")),
                "cliente1",
                "conta1",
                p.requisicao(),
                "outro-conteudo",
                p.regra(),
                false));
    assertThrows(IllegalStateException.class, () -> servico().programar(p, agora));
    verifyNoInteractions(contas, ocorrencias);
  }

  @Test
  void terceiroNaoPodeModificarNemBloquear() {
    var id = new AgendamentoIdentificador("1");
    var s = salvo(pedido());
    when(series.buscarPorIdentificador(id)).thenReturn(s);
    var outro =
        new AgendamentoServico(
            seguranca(),
            series,
            ocorrencias,
            Optional.of(() -> "terceiro"),
            Optional.of(contas),
            Optional.of(calendario));
    assertThrows(NoSuchElementException.class, () -> outro.encerrar(id, agora));
    verify(series, never()).bloquear(any());
    verifyNoInteractions(ocorrencias);
  }

  @Test
  void encerrarPreservaOcorrenciaDoDiaEExecutada() {
    var s = salvo(pedido());
    var id = s.getIdentificador().orElseThrow();
    when(series.buscarPorIdentificador(id)).thenReturn(s);
    var hoje = LocalDate.of(2026, 11, 30);
    var amanha = hoje.plusDays(1);
    var a = OcorrenciaExecucao.nova(id, 1, hoje, hoje, pedido().pagamento());
    var b = OcorrenciaExecucao.nova(id, 2, amanha, amanha, pedido().pagamento());
    var ia = new OcorrenciaExecucaoIdentificador("1");
    var ib = new OcorrenciaExecucaoIdentificador("2");
    when(ocorrencias.daSerie(id)).thenReturn(List.of(ia, ib));
    when(ocorrencias.buscarPorIdentificador(ia)).thenReturn(a);
    when(ocorrencias.buscarPorIdentificador(ib)).thenReturn(b);
    servico().encerrar(id, agora);
    assertTrue(s.isEncerrado());
    assertEquals(SituacaoOcorrencia.PENDENTE, a.getSituacao());
    assertEquals(SituacaoOcorrencia.CANCELADA, b.getSituacao());
    verifyNoInteractions(contas);
  }

  @Test
  void adiarOcorrenciaDoDiaNaoReabreSerieEncerrada() {
    var s = salvo(pedido());
    s.encerrar();
    var id = s.getIdentificador().orElseThrow();
    var oid = new OcorrenciaExecucaoIdentificador("1");
    var hoje = LocalDate.of(2026, 11, 30);
    var o = OcorrenciaExecucao.nova(id, 1, hoje, hoje, pedido().pagamento());
    when(series.buscarPorIdentificador(id)).thenReturn(s);
    when(ocorrencias.buscarPorIdentificador(oid)).thenReturn(o);
    servico().alterar(id, oid, pedido().pagamento(), hoje, agora);
    assertEquals(SituacaoOcorrencia.PENDENTE, o.getSituacao());
    servico().alterar(id, oid, pedido().pagamento(), hoje.plusDays(1), agora);
    assertEquals(hoje.plusDays(1), o.getExecucao());
    assertEquals(SituacaoOcorrencia.CANCELADA, o.getSituacao());
    assertTrue(s.isEncerrado());
  }
}
