package br.com.cesbank.cesbank.infraestrutura.credito.propostacredito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IValidacaoCadastral;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

class DadosAnaliseCreditoAdaptadorTest {
  @SuppressWarnings("unchecked")
  @Test
  void consultaFontesSemTransformarAusenciaEmAprovacao() {
    var identidade = mock(DadosClienteServico.class);
    var perfil = mock(DadosCliente.class);
    when(identidade.consultar("cliente.login")).thenReturn(perfil);
    when(perfil.getCpf()).thenReturn("52998224725");
    var clientes = mock(IClienteRepositorio.class);
    var cliente = mock(Cliente.class);
    when(clientes.buscarPorCpf(new Cpf("52998224725"))).thenReturn(cliente);
    when(cliente.getQualificacao())
        .thenReturn(
            new QualificacaoCliente(
                "EMPREGADO",
                new RendaInformada(
                    new BigDecimal("36000.00"),
                    "ANUAL",
                    LocalDate.of(2026, 12, 8),
                    Optional.empty())));
    var leitura = mock(IHistoricoMovimentacaoCreditoJpa.class);
    when(leitura.totalCreditos(anyString(), any(), any())).thenReturn(new BigDecimal("9000.00"));
    var parametros = mock(ParametrosCreditoAdaptador.class);
    when(parametros.criterios())
        .thenReturn(
            new br.com.cesbank.cesbank.dominio.credito.propostacredito.CriteriosAnaliseCredito(3));
    ObjectProvider<IValidacaoCadastral> fonte = mock(ObjectProvider.class);
    var adaptador =
        new DadosAnaliseCreditoAdaptador(
            identidade,
            clientes,
            leitura,
            parametros,
            fonte,
            Clock.fixed(Instant.parse("2026-12-08T12:00:00Z"), ZoneOffset.UTC));
    assertThrows(IllegalStateException.class, () -> adaptador.consultar("cliente.login"));
    var validacao = mock(IValidacaoCadastral.class);
    when(fonte.getIfAvailable()).thenReturn(validacao);
    when(validacao.restricoes(new Cpf("52998224725"))).thenReturn(List.of("Restrição real"));
    var dados = adaptador.consultar("cliente.login");
    assertEquals(new BigDecimal("3000.00"), dados.rendaMensal());
    assertEquals(new BigDecimal("3000.00"), dados.mediaMovimentacao());
    assertEquals(List.of("Restrição real"), dados.restricoes());
    verify(leitura)
        .totalCreditos(
            "cliente.login",
            Instant.parse("2026-09-01T03:00:00Z"),
            Instant.parse("2026-12-01T03:00:00Z"));
    when(identidade.consultar("sem-vinculo")).thenThrow(new NoSuchElementException("Sem cadastro"));
    assertThrows(IllegalStateException.class, () -> adaptador.consultar("sem-vinculo"));
  }
}
