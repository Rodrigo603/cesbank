package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.Test;

class LimitesContaTest {
  private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 10, 0);

  private LimitesConta limites() {
    return new LimitesConta(Optional.of(new LimitesContaIdentificador("1")),
        new ContaBancariaIdentificador("10"), new ClienteLimites("cliente"),
        valores("3000.00", "1000.00", "500.00", "400.00"), List.of());
  }

  private ValoresLimites valores(String diario, String transacao, String noturno, String saque) {
    return new ValoresLimites(Dinheiro.reais(diario), Dinheiro.reais(transacao),
        Dinheiro.reais(noturno), Dinheiro.reais(saque));
  }

  @Test
  void reducaoSoEntraEmVigorDepoisDaConfirmacao() {
    var limites = limites();
    limites.solicitar(valores("3000.00", "800.00", "500.00", "400.00"), AGORA, AGORA.plusHours(48));
    assertEquals("1000.00", limites.getValoresVigentes().porTransacao().formatado());
    limites.confirmar(new ConfirmacaoSegundoFator("fator", AGORA), AGORA.plusMinutes(1));
    assertEquals("800.00", limites.getValoresVigentes().porTransacao().formatado());
    assertEquals(SituacaoAlteracaoLimites.VIGENTE, limites.getAlteracoes().get(0).situacao());
  }

  @Test
  void aumentoPermanecePendenteAteADataDeVigencia() {
    var limites = limites();
    limites.solicitar(valores("5000.00", "1000.00", "500.00", "400.00"), AGORA, AGORA.plusHours(48));
    limites.confirmar(new ConfirmacaoSegundoFator("fator", AGORA), AGORA.plusMinutes(1));
    assertEquals("3000.00", limites.getValoresVigentes().diario().formatado());
    limites.efetivar(AGORA.plusHours(49));
    assertEquals("5000.00", limites.getValoresVigentes().diario().formatado());
  }

  @Test
  void rejeitaMisturaDeAumentoEReducao() {
    var limites = limites();
    assertThrows(IllegalArgumentException.class, () -> limites.solicitar(
        valores("3500.00", "1000.00", "500.00", "300.00"), AGORA, AGORA.plusHours(48)));
  }

  @Test
  void rejeitaNoturnoMaiorQueTransacao() {
    assertThrows(IllegalArgumentException.class, () -> valores("3000.00", "1000.00", "1000.01", "400.00"));
  }
}
