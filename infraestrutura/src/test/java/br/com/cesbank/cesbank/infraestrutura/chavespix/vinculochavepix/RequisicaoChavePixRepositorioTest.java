package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import java.time.Instant;
import java.util.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class RequisicaoChavePixRepositorioTest {
  @Autowired IRequisicaoChavePixRepositorioJpa jpa;
  @Autowired EntityManager entityManager;

  @Test
  void persisteResultadoOriginalDaRequisicao() {
    var id = new RequisicaoChavePixIdentificador(UUID.randomUUID().toString());
    var original =
        new RequisicaoChavePix(
            id,
          "a".repeat(64),
            "cliente1",
            "conta1",
            TipoOperacaoChavePix.CADASTRO,
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
            Instant.parse("2026-12-01T12:00:00Z"),
            SituacaoRequisicaoChavePix.CONCLUIDA,
            Optional.of("17"),
            Optional.of("PENDENTE_CONFIRMACAO"));
    jpa.saveAndFlush(RequisicaoChavePixJpa.de(original));
    jpa.flush();
    entityManager.clear();

    var recuperada = jpa.findById(id.toString()).orElseThrow().paraDominio();
    assertEquals(original.resultado(), recuperada.resultado());
    assertEquals("cliente1", recuperada.getCliente());
  }

  @Test
  void requestIdEhChaveUnicaParaComandos() {
    var id = new RequisicaoChavePixIdentificador(UUID.randomUUID().toString());
    var primeira =
        new RequisicaoChavePix(
            id,
          "a".repeat(64),
            "cliente1",
            "conta1",
            TipoOperacaoChavePix.CADASTRO,
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
            Instant.parse("2026-12-01T12:00:00Z"),
            SituacaoRequisicaoChavePix.EM_PROCESSAMENTO,
            Optional.empty(),
            Optional.empty());
    jpa.saveAndFlush(RequisicaoChavePixJpa.de(primeira));
    assertThrows(
        org.springframework.dao.DataIntegrityViolationException.class,
        () -> jpa.saveAndFlush(RequisicaoChavePixJpa.de(primeira)));
  }
}
