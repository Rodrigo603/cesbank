package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;

class VinculoChavePixTest {
  private static final Instant AGORA = Instant.parse("2026-12-01T12:00:00Z");

  @Test
  void emailPendenteSoAtivaComDesafioValidoEAtivoPodeSerExcluidoComHistorico() {
    var desafio = new DesafioConfirmacao("otp-1", AGORA.plusSeconds(300));
    var requestId = UUID.randomUUID().toString();
    var vinculo =
        VinculoChavePix.novo(
            "cliente1",
            "conta1",
            new ChavePix(TipoChavePix.EMAIL, "cliente@cesbank.com"),
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
            Optional.of(desafio),
            requestId,
            AGORA);
    assertEquals(SituacaoVinculoChavePix.PENDENTE_CONFIRMACAO, vinculo.getSituacao());
    assertFalse(vinculo.podeReceber());
    vinculo.confirmarPosse(AGORA.plusSeconds(30));
    assertTrue(vinculo.podeReceber());
    vinculo.excluir(
        MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
        UUID.randomUUID().toString(),
        AGORA.plusSeconds(60));
    assertEquals(SituacaoVinculoChavePix.EXCLUIDA, vinculo.getSituacao());
    assertEquals(2, vinculo.getAuditoria().size());
    assertTrue(vinculo.getExcluidoEm().isPresent());
  }

  @Test
  void rejeitaAtivacaoExpiradaEOtpParaChaveQueNaoExigeConfirmacao() {
    var vencido = new DesafioConfirmacao("otp-1", AGORA);
    var vinculo =
        VinculoChavePix.novo(
            "cliente1",
            "conta1",
            new ChavePix(TipoChavePix.TELEFONE, "+5581999998888"),
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
            Optional.of(vencido),
            UUID.randomUUID().toString(),
            AGORA.minusSeconds(300));
    assertThrows(IllegalStateException.class, () -> vinculo.confirmarPosse(AGORA));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            VinculoChavePix.novo(
                "cliente1",
                "conta1",
                new ChavePix(TipoChavePix.CNPJ, "00000000000191"),
                MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
                Optional.of(vencido),
                UUID.randomUUID().toString(),
                AGORA));
  }

  @Test
  void conservaTetoDiferenciadoParaPfEPj() {
    assertEquals(5, VinculoChavePix.LIMITE_PF);
    assertEquals(20, VinculoChavePix.LIMITE_PJ);
  }
}