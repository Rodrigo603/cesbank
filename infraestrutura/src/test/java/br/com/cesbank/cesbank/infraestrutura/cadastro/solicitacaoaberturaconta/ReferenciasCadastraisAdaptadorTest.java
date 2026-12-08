package br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import java.math.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class ReferenciasCadastraisAdaptadorTest {
  @Test
  void preservaFontesVersoesFaixasECapacidades() throws Exception {
    var cep = mock(ConsultaCepViaCep.class);
    when(cep.consultar("50000000"))
        .thenReturn(new ConsultaCepViaCep.EnderecoCep("Recife", "PE", "2611606"));
    var pasta = Path.of("../ui-backend/src/main/resources/cadastro");
    var refs =
        new ReferenciasCadastraisAdaptador(
            cep,
            Files.readString(pasta.resolve("referencias-academicas.json")),
            Files.readString(pasta.resolve("termos-uso-academicos.md")),
            Files.readString(pasta.resolve("privacidade-academica.md")));
    assertEquals("2611606", refs.codigoIbgePara("50000000", "RECIFE", "PE"));
    assertThrows(
        IllegalArgumentException.class, () -> refs.codigoIbgePara("50000000", "Olinda", "PE"));
    assertTrue(
        refs.enderecoCompativel(
            new Endereco("Rua A", "Centro", "Recife", "PE", "50000000", "2611606")));
    assertFalse(
        refs.enderecoCompativel(
            new Endereco("Rua A", "Centro", "Recife", "PE", "50000000", "1234567")));
    assertEquals(
        Set.of(SubtipoContaSolicitada.INDIVIDUAL), refs.informacoes().subtiposDisponiveis());
    assertFalse(refs.informacoes().termosUso().isBlank());
    assertEquals(refs.vigentes().versaoTermos(), refs.informacoes().versaoTermos());
    assertEquals(
        new BigDecimal("3000.00"),
        refs.limitesPara(
                new QualificacaoCliente(
                    "EMPREGADO",
                    new RendaInformada(
                        new BigDecimal("36000.00"),
                        "ANUAL",
                        LocalDate.of(2026, 12, 8),
                        Optional.empty())))
            .diario());
    assertEquals(
        0,
        refs.limitesPara(
                new QualificacaoCliente(
                    "OUTROS",
                    new RendaInformada(
                        new BigDecimal("1000.00"),
                        "OUTROS",
                        LocalDate.of(2026, 12, 8),
                        Optional.of("eventual"))))
            .saque()
            .signum());
    when(cep.consultar("50000000"))
        .thenThrow(new IllegalStateException("Integração pendente: CEP"));
    assertThrows(
        IllegalStateException.class, () -> refs.codigoIbgePara("50000000", "Recife", "PE"));
  }
}
