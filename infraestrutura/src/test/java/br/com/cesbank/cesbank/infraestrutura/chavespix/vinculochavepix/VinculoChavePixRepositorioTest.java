package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class VinculoChavePixRepositorioTest {
  @Autowired IVinculoChavePixRepositorioJpa jpa;
  @Autowired IContaChavePixBloqueioJpa bloqueios;
  @Autowired EntityManager em;

  private static final Instant AGORA = Instant.parse("2026-12-01T12:00:00Z");

  private VinculoChavePix ativo(String email, String requestId) {
    return VinculoChavePix.novo(
        "cliente1",
        "conta1",
        new ChavePix(TipoChavePix.EMAIL, email),
        MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
        Optional.of(new DesafioConfirmacao("otp-" + requestId, AGORA.plusSeconds(300))),
        requestId,
        AGORA);
  }

  @Test
  void carregaAuditoriaParaLerVinculoForaDaSessao() {
    var repositorio = new VinculoChavePixRepositorio(jpa, bloqueios, em);
    var vinculo = repositorio.incluir(ativo("cliente@example.test", UUID.randomUUID().toString()));
    var id = Long.valueOf(vinculo.getIdentificador().orElseThrow().toString());
    em.flush();
    em.clear();

    var entidade = jpa.findById(id).orElseThrow();
    em.detach(entidade);

    var carregado = entidade.paraDominio();
    assertEquals(SituacaoVinculoChavePix.PENDENTE_CONFIRMACAO, carregado.getSituacao());
    assertEquals(1, carregado.getAuditoria().size());
  }

  @Test
  void dictReservaChavePendenteSemBloquearSuaConfirmacaoPeloTitular() {
    var repositorio = new VinculoChavePixRepositorio(jpa, bloqueios, em);
    var pedido = UUID.randomUUID().toString();
    var vinculo = repositorio.incluir(ativo("cliente@example.test", pedido));
    var dict = new DictChavesPixAdaptador(jpa, mock(IContaBancariaRepositorio.class));
    var titular = new TitularContaChavePix(
        "cliente1", "conta1", TipoPessoa.PF, "52998224725", "Titular Teste", true, true, true);
    var outro = new TitularContaChavePix(
        "cliente2", "conta2", TipoPessoa.PF, "11144477735", "Outro Titular", true, true, true);

    assertFalse(dict.disponivel(vinculo.getChave()));
    assertThrows(NoSuchElementException.class, () -> dict.consultar(vinculo.getChave()));
    assertThrows(ChaveJaExisteExcecao.class, () -> dict.cadastrar(pedido, vinculo.getChave(), outro));
    assertDoesNotThrow(() -> dict.cadastrar(pedido, vinculo.getChave(), titular));
  }

  @Test
  void exclusaoPreservaAuditoriaELiberaChaveParaNovoVinculo() {
    var repositorio = new VinculoChavePixRepositorio(jpa, bloqueios, em);
    var vinculo =
        VinculoChavePix.novo(
            "cliente1",
            "conta1",
            new ChavePix(TipoChavePix.CPF, "52998224725"),
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
            Optional.empty(),
            UUID.randomUUID().toString(),
            AGORA);
    var salvo = repositorio.incluir(vinculo);
    var id = salvo.getIdentificador().orElseThrow();
    repositorio.bloquearPorConta("conta1");
    salvo.excluir(
        MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
        UUID.randomUUID().toString(),
        AGORA.plusSeconds(10));
    repositorio.alterar(salvo);
    em.flush();
    em.clear();

    var historico = repositorio.buscarPorIdentificador(id);
    assertEquals(SituacaoVinculoChavePix.EXCLUIDA, historico.getSituacao());
    assertEquals(2, historico.getAuditoria().size());
    assertFalse(repositorio.existeVigentePorChave(historico.getChave()));

    repositorio.incluir(
        VinculoChavePix.novo(
            "cliente2",
            "conta2",
            historico.getChave(),
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
            Optional.empty(),
            UUID.randomUUID().toString(),
            AGORA.plusSeconds(20)));
    em.flush();
    assertEquals(2, jpa.count());
  }

  @Test
  void bancoImpedeChaveVigenteDuplicadaInclusiveDuranteConfirmacaoPendente() {
    var repositorio = new VinculoChavePixRepositorio(jpa, bloqueios, em);
    var pendente = ativo("pessoa@cesbank.com", UUID.randomUUID().toString());
    repositorio.incluir(pendente);
    em.flush();
    assertThrows(
        org.springframework.dao.DataIntegrityViolationException.class,
        () -> {
          repositorio.incluir(ativo("pessoa@cesbank.com", UUID.randomUUID().toString()));
          em.flush();
        });
  }

  @Test
  void contaAtivaEListagemPreservamEstadoEIsolamento() {
    var repositorio = new VinculoChavePixRepositorio(jpa, bloqueios, em);
    var primeira =
        VinculoChavePix.novo(
            "cliente1",
            "conta1",
            new ChavePix(TipoChavePix.CPF, "52998224725"),
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
            Optional.empty(),
            UUID.randomUUID().toString(),
            AGORA);
    repositorio.incluir(primeira);
    repositorio.incluir(
        VinculoChavePix.novo(
            "cliente2",
            "conta2",
            new ChavePix(TipoChavePix.CPF, "11144477735"),
            MotivoOperacaoChavePix.SOLICITADO_PELO_USUARIO,
            Optional.empty(),
            UUID.randomUUID().toString(),
            AGORA));
    em.flush();
    em.clear();

    assertEquals(1, repositorio.contarAtivosPorConta("conta1"));
    assertEquals(1, repositorio.daConta("cliente1", "conta1").size());
    assertTrue(repositorio.existeVigentePorChave(primeira.getChave()));
  }
}
