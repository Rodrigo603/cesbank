package br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

public class SolicitacaoAberturaContaAplicacaoServicoTest {
  @Test
  void aprovacaoEncaminhaClienteSaldoZeroEQuatroLimites() {
    var clientes = mock(ClienteServico.class);
    var solicitacoes = mock(SolicitacaoAberturaContaServico.class);
    var rc = mock(IClienteRepositorio.class);
    var rs = mock(ISolicitacaoAberturaContaRepositorio.class);
    var refs = mock(IReferenciasCadastrais.class);
    var val = mock(IValidacaoCadastral.class);
    var abrir = mock(IAberturaContaIntegracao.class);
    var s = mock(SolicitacaoAberturaConta.class);
    var c = mock(Cliente.class);
    var q =
        new QualificacaoCliente(
            "123",
            new RendaInformada(
                new BigDecimal("3000.00"), "MENSAL", LocalDate.of(2026, 11, 1), Optional.empty()));
    var limites =
        new IReferenciasCadastrais.LimitesIniciais(
            new BigDecimal("5000.00"),
            new BigDecimal("1000.00"),
            new BigDecimal("2000.00"),
            new BigDecimal("500.00"));
    when(s.criarCliente()).thenReturn(c);
    when(s.getRequisicao()).thenReturn("2e3ee20c-24d9-4000-8000-a2b6dd85cc1d");
    when(s.getTipoConta()).thenReturn(TipoContaSolicitada.CONTA_POUPANCA);
    when(s.getSubtipoConta()).thenReturn(SubtipoContaSolicitada.INDIVIDUAL);
    when(c.getIdentificador()).thenReturn(Optional.of(new ClienteIdentificador("1")));
    when(c.getQualificacao()).thenReturn(q);
    when(solicitacoes.incluir(s)).thenReturn(s);
    when(solicitacoes.analisar(eq(s), eq(refs), eq(val), anyBoolean(), any()))
        .thenReturn(new DecisaoCadastro(true, "Aprovado", "todos", Instant.EPOCH));
    when(clientes.incluir(c)).thenReturn(c);
    when(refs.limitesPara(q)).thenReturn(limites);
    when(abrir.abrir(any())).thenReturn("conta-confirmada");
    new SolicitacaoAberturaContaAplicacaoServico(clientes, solicitacoes, rc, rs, refs, val, abrir)
        .incluir(s, Instant.EPOCH);
    var pedido = org.mockito.ArgumentCaptor.forClass(IAberturaContaIntegracao.Pedido.class);
    verify(abrir).abrir(pedido.capture());
    assertEquals("1", pedido.getValue().cliente());
    assertEquals(0, pedido.getValue().saldoInicial().signum());
    assertEquals(limites, pedido.getValue().limites());
    assertEquals(s.getRequisicao(), pedido.getValue().referencia());
    verify(s).confirmarConta("conta-confirmada");
  }

  @Test
  void recusaNaoAbreConta() {
    var clientes = mock(ClienteServico.class);
    var solicitacoes = mock(SolicitacaoAberturaContaServico.class);
    var rc = mock(IClienteRepositorio.class);
    var rs = mock(ISolicitacaoAberturaContaRepositorio.class);
    var refs = mock(IReferenciasCadastrais.class);
    var val = mock(IValidacaoCadastral.class);
    var abrir = mock(IAberturaContaIntegracao.class);
    var s = mock(SolicitacaoAberturaConta.class);
    var c = mock(Cliente.class);
    when(s.criarCliente()).thenReturn(c);
    when(s.getRequisicao()).thenReturn("req");
    when(solicitacoes.incluir(s)).thenReturn(s);
    when(solicitacoes.analisar(eq(s), eq(refs), eq(val), anyBoolean(), any()))
        .thenReturn(new DecisaoCadastro(false, "Restrição", "restricoes", Instant.EPOCH));
    var servico =
        new SolicitacaoAberturaContaAplicacaoServico(
            clientes, solicitacoes, rc, rs, refs, val, abrir);
    assertSame(s, servico.incluir(s, Instant.EPOCH));
    verifyNoInteractions(abrir, clientes);
  }

  @Test
  void referenciaRepetidaRetornaResultadoPersistido() {
    var rs = mock(ISolicitacaoAberturaContaRepositorio.class);
    var s = mock(SolicitacaoAberturaConta.class);
    var anterior = mock(SolicitacaoAberturaConta.class);
    when(s.getRequisicao()).thenReturn("req");
    when(rs.existePorRequisicao("req")).thenReturn(true);
    when(rs.buscarPorRequisicao("req")).thenReturn(anterior);
    when(anterior.mesmaEntrada(s)).thenReturn(true);
    var abrir = mock(IAberturaContaIntegracao.class);
    var servico =
        new SolicitacaoAberturaContaAplicacaoServico(
            mock(ClienteServico.class),
            mock(SolicitacaoAberturaContaServico.class),
            mock(IClienteRepositorio.class),
            rs,
            mock(IReferenciasCadastrais.class),
            mock(IValidacaoCadastral.class),
            abrir);
    assertSame(anterior, servico.incluir(s, Instant.EPOCH));
    verifyNoInteractions(abrir);
  }
}
