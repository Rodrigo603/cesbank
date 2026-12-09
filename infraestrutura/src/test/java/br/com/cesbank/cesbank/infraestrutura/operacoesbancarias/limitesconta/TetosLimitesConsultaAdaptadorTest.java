package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.limitesconta;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cliente;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteIdentificador;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cpf;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.QualificacaoCliente;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IQualificacaoClienteConsulta;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais.LimitesIniciais;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ClienteLimites;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ClienteCadastralContaAdaptador;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.IContaBancariaRepositorioJpa;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TetosLimitesConsultaAdaptadorTest {
  private final IContaBancariaRepositorioJpa contas = mock(IContaBancariaRepositorioJpa.class);
  private final IClienteRepositorio clientes = mock(IClienteRepositorio.class);
  private final ClienteCadastralContaAdaptador cadastrais =
      new ClienteCadastralContaAdaptador(contas, clientes);

  @Test
  void converteOsValoresCadastraisParaOsTetosDaF7() {
    var qualificacoes = mock(IQualificacaoClienteConsulta.class);
    var identificador = new ClienteIdentificador("42");
    var limites = new LimitesIniciais(
        new java.math.BigDecimal("20000.00"),
        new java.math.BigDecimal("1000.00"),
        new java.math.BigDecimal("10000.00"),
        new java.math.BigDecimal("3000.00"));
    var vigente = new IQualificacaoClienteConsulta.QualificacaoVigente(
        mock(QualificacaoCliente.class), limites);
    when(qualificacoes.consultar(identificador)).thenReturn(vigente);

    var tetos = new TetosLimitesConsultaAdaptador(qualificacoes, cadastrais)
        .consultar(new ClienteLimites("42"));

    assertEquals("20000.00", tetos.diario().formatado());
    assertEquals("10000.00", tetos.porTransacao().formatado());
    assertEquals("1000.00", tetos.noturno().formatado());
    assertEquals("3000.00", tetos.saque().formatado());
    verify(qualificacoes).consultar(identificador);
    verifyNoInteractions(contas);
  }

  @Test
  void resolveOClienteDaSessaoPeloCpfDoTitularDaConta() {
    var qualificacoes = mock(IQualificacaoClienteConsulta.class);
    var identificador = new ClienteIdentificador("7");
    var cadastrado = mock(Cliente.class);
    when(cadastrado.getIdentificador()).thenReturn(Optional.of(identificador));
    when(contas.documentosTitular("u")).thenReturn(List.of("52998224725"));
    when(clientes.existePorCpf(new Cpf("52998224725"), Optional.empty())).thenReturn(true);
    when(clientes.buscarPorCpf(new Cpf("52998224725"))).thenReturn(cadastrado);
    when(qualificacoes.consultar(identificador)).thenReturn(
        new IQualificacaoClienteConsulta.QualificacaoVigente(mock(QualificacaoCliente.class),
            new LimitesIniciais(new java.math.BigDecimal("6000.00"),
                new java.math.BigDecimal("1000.00"), new java.math.BigDecimal("3000.00"),
                new java.math.BigDecimal("1000.00"))));

    var tetos = new TetosLimitesConsultaAdaptador(qualificacoes, cadastrais)
        .consultar(new ClienteLimites("u"));

    assertEquals("3000.00", tetos.porTransacao().formatado());
    verify(qualificacoes).consultar(identificador);
  }

  @Test
  void informaIndisponibilidadeQuandoOClienteDaSessaoNaoTemCadastro() {
    when(contas.documentosTitular("maria")).thenReturn(List.of("12345678909"));
    when(clientes.existePorCpf(new Cpf("12345678909"), Optional.empty())).thenReturn(false);
    var adaptador = new TetosLimitesConsultaAdaptador(mock(IQualificacaoClienteConsulta.class),
        cadastrais);

    var erro = assertThrows(IllegalStateException.class,
        () -> adaptador.consultar(new ClienteLimites("maria")));

    assertEquals(ClienteCadastralContaAdaptador.SEM_CADASTRO, erro.getMessage());
  }

  @Test
  void informaIndisponibilidadeQuandoOClienteNaoTemConta() {
    when(contas.documentosTitular("x")).thenReturn(List.of());
    var adaptador = new TetosLimitesConsultaAdaptador(mock(IQualificacaoClienteConsulta.class),
        cadastrais);

    assertThrows(IllegalStateException.class, () -> adaptador.consultar(new ClienteLimites("x")));
    verifyNoInteractions(clientes);
  }

  @Test
  void aplicaCarenciaDeVinteEQuatroHorasAosAumentos() {
    var adaptador = new TetosLimitesConsultaAdaptador(mock(IQualificacaoClienteConsulta.class),
        cadastrais);

    assertEquals(24, adaptador.consultarCarenciaHoras(new ClienteLimites("42")));
  }
}
