package br.com.cesbank.cesbank.infraestrutura.credito.propostacredito;

import static org.junit.jupiter.api.Assertions.*;

import java.math.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;

class ParametrosCreditoAdaptadorTest {
  @Test
  void usaSomenteAPoliticaAprovadaERejeitaConfiguracaoInvalida() throws Exception {
    var texto =
        Files.readString(
            Path.of("../ui-backend/src/main/resources/credito/politica-academica.json"));
    var fonte = new ParametrosCreditoAdaptador(texto);
    var politica = fonte.vigente("cliente.login");
    assertEquals(new BigDecimal("0.01"), politica.jurosMensais());
    assertEquals(0, new BigDecimal("0.30").compareTo(politica.comprometimentoMaximo()));
    assertEquals(0, politica.tarifa().signum());
    assertEquals(3, fonte.criterios().mesesHistorico());
    assertThrows(IllegalArgumentException.class, () -> fonte.vigente(" "));
    assertThrows(IllegalStateException.class, () -> new ParametrosCreditoAdaptador("{}"));
  }
}
