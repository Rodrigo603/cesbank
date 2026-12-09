package br.com.cesbank.cesbank.infraestrutura.cadastro.cliente;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IReferenciasCadastrais.LimitesIniciais;
import br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta.*;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QualificacaoClienteConsultaAdaptadorTest {
  private final IClienteRepositorio clientes = mock(IClienteRepositorio.class);
  private final ClienteIdentificador id = new ClienteIdentificador("42");

  @ParameterizedTest
  @CsvSource({
    "0,MENSAL,1000.00,200.00,500.00,300.00",
    "2000,MENSAL,1000.00,200.00,500.00,300.00",
    "2000.01,MENSAL,3000.00,500.00,1500.00,700.00",
    "5000,MENSAL,3000.00,500.00,1500.00,700.00",
    "5000.01,MENSAL,6000.00,1000.00,3000.00,1000.00",
    "36000,ANUAL,3000.00,500.00,1500.00,700.00",
    "1000,OUTROS,0,0,0,0"
  })
  void consultaIdCadastralComPoliticaReal(
      String renda, String periodo, String diario, String noturno, String transacao, String saque)
      throws Exception {
    var cep = mock(ConsultaCepViaCep.class);
    var pasta = Path.of("../ui-backend/src/main/resources/cadastro");
    var referencias =
        new ReferenciasCadastraisAdaptador(
            cep,
            Files.readString(pasta.resolve("referencias-academicas.json")),
            Files.readString(pasta.resolve("termos-uso-academicos.md")),
            Files.readString(pasta.resolve("privacidade-academica.md")));
    var qualificacao = qualificacao(renda, periodo);
    doReturn(cliente(qualificacao)).when(clientes).buscarPorIdentificador(id);
    IQualificacaoClienteConsulta consulta =
        new QualificacaoClienteConsultaAdaptador(clientes, referencias);

    var resultado = consulta.consultar(id);

    assertEquals(qualificacao, resultado.qualificacao());
    assertEquals(
        new LimitesIniciais(
            new BigDecimal(diario), new BigDecimal(noturno),
            new BigDecimal(transacao), new BigDecimal(saque)),
        resultado.limites());
    verify(clientes).buscarPorIdentificador(id);
    verifyNoMoreInteractions(clientes);
    verifyNoInteractions(cep);
  }

  @Test
  void releQualificacaoPersistidaSemCache() {
    var referencias = mock(IReferenciasCadastrais.class);
    var primeira = qualificacao("1000", "MENSAL");
    var atual = qualificacao("6000", "MENSAL");
    var limites =
        new LimitesIniciais(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE);
    doReturn(cliente(primeira), cliente(atual)).when(clientes).buscarPorIdentificador(id);
    when(referencias.limitesPara(any())).thenReturn(limites);
    var consulta = new QualificacaoClienteConsultaAdaptador(clientes, referencias);

    assertEquals(primeira, consulta.consultar(id).qualificacao());
    assertEquals(atual, consulta.consultar(id).qualificacao());
    verify(referencias).limitesPara(primeira);
    verify(referencias).limitesPara(atual);
  }

  @Test
  void clienteAusenteNaoRecebeFaixaPadrao() {
    var referencias = mock(IReferenciasCadastrais.class);
    var ausencia = new AgregadoInexistenteExcecao("Cliente inexistente");
    when(clientes.buscarPorIdentificador(id)).thenThrow(ausencia);
    var consulta = new QualificacaoClienteConsultaAdaptador(clientes, referencias);

    var erro = assertThrows(IllegalStateException.class, () -> consulta.consultar(id));
    assertTrue(erro.getMessage().startsWith("Integração pendente: qualificação indisponível"));
    assertSame(ausencia, erro.getCause());
    verifyNoInteractions(referencias);
  }

  @Test
  void falhasDeRepositorioEPoliticaNaoProduzemResultado() {
    var referencias = mock(IReferenciasCadastrais.class);
    var consulta = new QualificacaoClienteConsultaAdaptador(clientes, referencias);
    var falha = new IllegalStateException("Fonte indisponível");
    when(clientes.buscarPorIdentificador(id)).thenThrow(falha);
    assertSame(falha, assertThrows(IllegalStateException.class, () -> consulta.consultar(id)));
    verifyNoInteractions(referencias);
    var qualificacao = qualificacao("1000", "MENSAL");
    doReturn(cliente(qualificacao)).when(clientes).buscarPorIdentificador(id);
    when(referencias.limitesPara(qualificacao)).thenThrow(falha);
    assertSame(falha, assertThrows(IllegalStateException.class, () -> consulta.consultar(id)));
  }

  @Test
  void rejeitaDependenciasEIdentificadorNulos() {
    var referencias = mock(IReferenciasCadastrais.class);
    assertThrows(
        NullPointerException.class,
        () -> new QualificacaoClienteConsultaAdaptador(null, referencias));
    assertThrows(
        NullPointerException.class, () -> new QualificacaoClienteConsultaAdaptador(clientes, null));
    var consulta = new QualificacaoClienteConsultaAdaptador(clientes, referencias);
    assertThrows(NullPointerException.class, () -> consulta.consultar(null));
    verifyNoInteractions(clientes, referencias);
  }

  private QualificacaoCliente qualificacao(String renda, String periodo) {
    return new QualificacaoCliente(
        "EMPREGADO",
        new RendaInformada(
            new BigDecimal(renda),
            periodo,
            LocalDate.of(2026, 12, 8),
            periodo.equals("OUTROS") ? Optional.of("eventual") : Optional.empty()));
  }

  private Cliente cliente(QualificacaoCliente qualificacao) {
    var cliente = mock(Cliente.class);
    when(cliente.getQualificacao()).thenReturn(qualificacao);
    return cliente;
  }
}
