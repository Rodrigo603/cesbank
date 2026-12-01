package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix.*;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class VinculoChavePixAplicacaoRepositorioTest {
  @Autowired IVinculoChavePixRepositorioJpa jpa;
  @Autowired IContaChavePixBloqueioJpa bloqueios;
  @Autowired EntityManager em;

  @Test
  void projetaSomenteClienteEContaSolicitadosComFiltroDeSituacao() {
    var dominio = new VinculoChavePixRepositorio(jpa, bloqueios, em);
    var agora = Instant.parse("2026-12-01T12:00:00Z");
    var email =
        new ChavePix(TipoChavePix.EMAIL, "cliente@cesbank.com");
    var ativo =
        VinculoChavePix.novo(
            "cliente1",
            "conta1",
            email,
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
            Optional.of(new DesafioConfirmacao("otp-1", agora.plusSeconds(300))),
            UUID.randomUUID().toString(),
            agora);
    ativo.confirmarPosse(agora.plusSeconds(30));
    dominio.incluir(ativo);
    dominio.incluir(
        VinculoChavePix.novo(
            "cliente2",
            "conta2",
            new ChavePix(TipoChavePix.CPF, "11144477735"),
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
            Optional.empty(),
            UUID.randomUUID().toString(),
            agora));
    em.flush();
    em.clear();

    var consulta =
        new VinculoChavePixConsulta(
                Optional.of("conta1"),
                Optional.of(SituacaoVinculoChavePix.ATIVA.name()),
                Optional.empty(),
                Optional.empty(),
                Optional.of(0),
                Optional.of(20))
            .paraCliente("cliente1");
    var pagina = new VinculoChavePixAplicacaoRepositorio(jpa).pesquisar(consulta);
    assertEquals(1, pagina.getTotal());
    assertEquals("cliente@cesbank.com", pagina.getProjecoes().getFirst().valor());
    assertEquals(SituacaoVinculoChavePix.ATIVA, pagina.getProjecoes().getFirst().situacao());
  }
}