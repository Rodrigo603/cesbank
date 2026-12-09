package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.limitesconta;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteIdentificador;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.QualificacaoCliente;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IQualificacaoClienteConsulta;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais.LimitesIniciais;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.ClienteLimites;
import org.junit.jupiter.api.Test;

class TetosLimitesConsultaAdaptadorTest {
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

    var tetos = new TetosLimitesConsultaAdaptador(qualificacoes)
        .consultar(new ClienteLimites("42"));

    assertEquals("20000.00", tetos.diario().formatado());
    assertEquals("10000.00", tetos.porTransacao().formatado());
    assertEquals("1000.00", tetos.noturno().formatado());
    assertEquals("3000.00", tetos.saque().formatado());
    verify(qualificacoes).consultar(identificador);
  }

  @Test
  void informaQuandoAPoliticaDeCarenciaAindaNaoFoiPublicada() {
    var adaptador = new TetosLimitesConsultaAdaptador(mock(IQualificacaoClienteConsulta.class));

    var erro = assertThrows(
        IllegalStateException.class,
        () -> adaptador.consultarCarenciaHoras(new ClienteLimites("42")));

    assertEquals("Integração pendente: política de carência da F7 indisponível", erro.getMessage());
  }
}
