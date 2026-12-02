package br.com.cesbank.cesbank.infraestrutura.investimentos.aplicacao;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import java.net.URI;
import java.util.*;
import org.junit.jupiter.api.Test;

class CotacoesBrapiConsultaTest {
  static class Simulada extends CotacoesBrapiConsulta {
    final Optional<String> resposta;
    int chamadas;

    Simulada(String token, Optional<String> resposta) {
      super(token, "4.90");
      this.resposta = resposta;
    }

    @Override
    protected Optional<String> buscar(URI uri) {
      chamadas++;
      assertEquals("https://brapi.dev/api/quote/PETR4", uri.toString());
      return resposta;
    }
  }

  @Test
  void usaACotacaoDaBrapiEReaproveitaPorUmMinuto() {
    var brapi =
        new Simulada(
            "token",
            Optional.of("{\"results\":[{\"symbol\":\"PETR4\",\"regularMarketPrice\":41.79}]}"));
    assertEquals(Dinheiro.reais("41.79"), brapi.cotacao("PETR4"));
    assertEquals(Dinheiro.reais("41.79"), brapi.cotacao("PETR4"));
    assertEquals(1, brapi.chamadas);
    assertEquals(Dinheiro.reais("4.90"), brapi.corretagem());
  }

  @Test
  void semTokenOuComFalhaUsaAReserva() {
    var semToken = new Simulada("", Optional.empty());
    assertEquals(CotacoesFixasConsulta.COTACOES.get("PETR4"), semToken.cotacao("PETR4"));
    assertEquals(0, semToken.chamadas);
    var falhando = new Simulada("token", Optional.of("{\"error\":true}"));
    assertEquals(CotacoesFixasConsulta.COTACOES.get("PETR4"), falhando.cotacao("PETR4"));
  }

  @Test
  void recusaCodigoForaDoFormato() {
    var brapi = new Simulada("token", Optional.empty());
    assertThrows(IllegalArgumentException.class, () -> brapi.cotacao("PETR4/../x"));
  }
}
