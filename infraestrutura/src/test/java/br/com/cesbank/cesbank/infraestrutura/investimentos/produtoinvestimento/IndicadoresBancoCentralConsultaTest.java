package br.com.cesbank.cesbank.infraestrutura.investimentos.produtoinvestimento;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;

class IndicadoresBancoCentralConsultaTest {
  static class Simulado extends IndicadoresBancoCentralConsulta {
    final Optional<String> resposta;
    final List<URI> chamadas = new ArrayList<>();

    Simulado(Optional<String> resposta) {
      this.resposta = resposta;
    }

    @Override
    protected Optional<String> buscar(URI uri) {
      chamadas.add(uri);
      return uri.toString().contains(SERIE_CDI_ANUAL)
          ? resposta
          : Optional.of("[{\"data\":\"01/12/2025\",\"valor\":\"4.46\"},{\"data\":\"01/01/2026\",\"valor\":\"4.44\"}]");
    }
  }

  @Test
  void usaOValorDoDiaOuOUltimoPublicado() {
    var bc =
        new Simulado(
            Optional.of(
                "[{\"data\":\"08/01/2026\",\"valor\":\"14.90\"},{\"data\":\"09/01/2026\",\"valor\":\"14.65\"}]"));
    assertEquals(new BigDecimal("14.90"), bc.cdiAnual(LocalDate.of(2026, 1, 8)));
    assertEquals(new BigDecimal("14.65"), bc.cdiAnual(LocalDate.of(2026, 1, 10)));
    assertEquals(new BigDecimal("4.44"), bc.ipcaAnual(LocalDate.of(2026, 1, 20)));
    assertEquals(2, bc.chamadas.size());
    assertTrue(bc.chamadas.getFirst().toString().contains("bcdata.sgs.4389"));
  }

  @Test
  void usaOValorFixoQuandoOBancoCentralFalha() {
    var bc = new Simulado(Optional.empty());
    assertEquals(IndicadoresFixosConsulta.CDI_ANUAL, bc.cdiAnual(LocalDate.of(2026, 1, 8)));
    bc.cdiAnual(LocalDate.of(2026, 1, 9));
    assertEquals(1, bc.chamadas.stream().filter(u -> u.toString().contains("4389")).count());
  }
}
