package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.IAberturaContaIntegracao.Pedido;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais.LimitesIniciais;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ClienteLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.LimitesConta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ValoresLimites;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaInicializacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.ILimitesContaRepositorio;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AberturaContaAdaptadorTest {
  static final IClienteRepositorio CLIENTES = mock(IClienteRepositorio.class);
  static final ILimitesContaRepositorio LIMITES = mock(ILimitesContaRepositorio.class);
  static final ILimitesContaInicializacao INICIALIZACAO = mock(ILimitesContaInicializacao.class);

  @TestConfiguration
  static class Configuracao {
    @Bean
    AberturaContaAdaptador aberturaContaAdaptador(IContaBancariaRepositorioJpa jpa, EntityManager em) {
      var contas =
          new ContaBancariaServico(
              mock(ISegurancaServico.class), new ContaBancariaRepositorio(jpa, em), Optional.empty());
      return new AberturaContaAdaptador(contas, CLIENTES, LIMITES, INICIALIZACAO);
    }
  }

  @Autowired AberturaContaAdaptador adaptador;
  @Autowired IContaBancariaRepositorioJpa contasJpa;
  @Autowired EntityManager em;

  @BeforeEach
  void prepararCliente() {
    reset(CLIENTES, LIMITES, INICIALIZACAO);
    var cliente = mock(Cliente.class);
    when(cliente.nomeExibido()).thenReturn("Ulisses Demonstração");
    when(cliente.getCpf()).thenReturn(new Cpf("52998224725"));
    when(CLIENTES.buscarPorIdentificador(any())).thenReturn(cliente);
    when(LIMITES.buscarPorConta(any())).thenThrow(new NoSuchElementException());
  }

  Pedido pedido(String referencia) {
    return pedido(referencia, SubtipoContaSolicitada.INDIVIDUAL);
  }

  Pedido pedido(String referencia, SubtipoContaSolicitada subtipo) {
    return new Pedido(
        referencia,
        "1",
        TipoContaSolicitada.CONTA_DEPOSITO_A_VISTA,
        subtipo,
        new QualificacaoCliente(
            "Analista",
            new RendaInformada(
                new BigDecimal("5000.00"), "MENSAL", LocalDate.of(2026, 12, 1), Optional.empty())),
        new LimitesIniciais(
            new BigDecimal("5000.00"),
            new BigDecimal("1000.00"),
            new BigDecimal("2000.00"),
            new BigDecimal("1500.00")),
        BigDecimal.ZERO);
  }

  boolean contaGravada(String referencia) {
    return new ContaBancariaRepositorio(contasJpa, em).existePorReferenciaAbertura(referencia);
  }

  @Test
  void falhaAoGravarOsLimitesDesfazAContaAberta() {
    var referencia = UUID.randomUUID().toString();
    when(INICIALIZACAO.inicializar(any(), any(), any()))
        .thenThrow(new IllegalStateException("Falha ao gravar limites"));
    assertThrows(IllegalStateException.class, () -> adaptador.abrir(pedido(referencia)));
    assertFalse(contaGravada(referencia));
  }

  @Test
  void aberturaInicializaOsQuatroLimitesPeloContratoDaF7() {
    var referencia = UUID.randomUUID().toString();
    when(INICIALIZACAO.inicializar(any(), any(), any())).thenReturn(mock(LimitesConta.class));
    var conta = adaptador.abrir(pedido(referencia));
    assertTrue(contaGravada(referencia));
    var valores = ArgumentCaptor.forClass(ValoresLimites.class);
    verify(INICIALIZACAO)
        .inicializar(
            eq(new ContaBancariaIdentificador(conta)), eq(new ClienteLimites("1")), valores.capture());
    assertEquals(new BigDecimal("5000.00"), valores.getValue().diario().valor());
    assertEquals(new BigDecimal("2000.00"), valores.getValue().porTransacao().valor());
    assertEquals(new BigDecimal("1000.00"), valores.getValue().noturno().valor());
    assertEquals(new BigDecimal("1500.00"), valores.getValue().saque().valor());
    verify(LIMITES, never()).incluir(any());
  }

  @Test
  void recusaDosTetosDaF7DesfazAContaAberta() {
    var referencia = UUID.randomUUID().toString();
    when(INICIALIZACAO.inicializar(any(), any(), any()))
        .thenThrow(
            new IllegalStateException(
                "Integração pendente: qualificação indisponível para cliente não cadastrado"));
    var erro = assertThrows(IllegalStateException.class, () -> adaptador.abrir(pedido(referencia)));
    assertTrue(erro.getMessage().startsWith("Integração pendente"));
    assertFalse(contaGravada(referencia));
  }

  @Test
  void reenvioDaMesmaReferenciaNaoReinicializaOsLimites() {
    var referencia = UUID.randomUUID().toString();
    when(INICIALIZACAO.inicializar(any(), any(), any())).thenReturn(mock(LimitesConta.class));
    var primeira = adaptador.abrir(pedido(referencia));
    reset(LIMITES);
    when(LIMITES.buscarPorConta(any())).thenReturn(mock(LimitesConta.class));
    assertEquals(primeira, adaptador.abrir(pedido(referencia)));
    verify(INICIALIZACAO, times(1)).inicializar(any(), any(), any());
  }

  @ParameterizedTest
  @EnumSource(
      value = SubtipoContaSolicitada.class,
      names = {"CONJUNTA_SIMPLES", "CONJUNTA_SOLIDARIA"})
  void contaConjuntaSemCotitularesERecusadaSemGravarNada(SubtipoContaSolicitada subtipo) {
    var referencia = UUID.randomUUID().toString();
    var erro =
        assertThrows(
            IllegalArgumentException.class, () -> adaptador.abrir(pedido(referencia, subtipo)));
    assertTrue(erro.getMessage().contains("titulares"));
    assertFalse(contaGravada(referencia));
    verifyNoInteractions(CLIENTES, LIMITES, INICIALIZACAO);
  }

  @ParameterizedTest
  @EnumSource(value=SubtipoContaSolicitada.class,names={"CONJUNTA_SIMPLES","CONJUNTA_SOLIDARIA"})
  void conjuntaPersisteSubtipoTitularesELimitesSemDuplicar(SubtipoContaSolicitada subtipo) {
    var segundo=mock(Cliente.class);
    when(segundo.nomeExibido()).thenReturn("Outra titular");when(segundo.getCpf()).thenReturn(new Cpf("11144477735"));
    when(CLIENTES.buscarPorIdentificador(new ClienteIdentificador("2"))).thenReturn(segundo);
    when(INICIALIZACAO.inicializar(any(),any(),any())).thenReturn(mock(LimitesConta.class));
    var original=pedido(UUID.randomUUID().toString());
    var conjunto=new Pedido(original.referencia(),original.cliente(),original.tipo(),subtipo,original.qualificacao(),original.limites(),original.saldoInicial(),List.of("1","2"));
    var id=adaptador.abrir(conjunto);
    var conta=new ContaBancariaRepositorio(contasJpa,em).buscarPorReferenciaAbertura(original.referencia());
    assertEquals(subtipo.name(),conta.getSubtipo().name());assertEquals(Set.of("1","2"),conta.clientesTitulares());
    assertEquals(0,conta.getSaldo().valor().signum());
    reset(LIMITES);when(LIMITES.buscarPorConta(any())).thenReturn(mock(LimitesConta.class));
    assertEquals(id,adaptador.abrir(conjunto));verify(INICIALIZACAO,times(1)).inicializar(any(),any(),any());
  }
}
