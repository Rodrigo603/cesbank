package br.com.cesbank.cesbank.infraestrutura.favoritos.favorito;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.*;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class FavoritoRepositorioTest {
  @Autowired IFavoritoRepositorioJpa jpa;
  @Autowired EntityManager em;

  Favorito novo(String cliente, String apelido, String destino) {
    return new Favorito(
        Optional.empty(),
        cliente,
        apelido,
        new DestinoValidado(
            DestinoFavorito.pix("EMAIL", "joao@exemplo.com"), destino, Optional.of("João")),
        Instant.parse("2026-12-01T12:00:00Z"),
        false,
        false);
  }

  @Test
  void preservaRemovidoELiberaChavesSemApagarHistorico() {
    var r = new FavoritoRepositorio(jpa, em);
    var f = r.incluir(novo("cliente1", "João", "conta1"));
    var id = f.getIdentificador().orElseThrow();
    assertTrue(r.existePorApelido("cliente1", "joão", Optional.empty()));
    assertFalse(r.existePorApelido("cliente1", "joão", Optional.of(id)));
    assertFalse(r.existePorApelido("cliente2", "joão", Optional.empty()));
    f.remover();
    r.alterar(f);
    em.flush();
    em.clear();
    assertTrue(r.buscarPorIdentificador(id).isRemovido());
    assertFalse(r.existePorDestino("cliente1", "conta1", Optional.empty()));
    assertFalse(r.existePorApelido("cliente1", "joão", Optional.empty()));
    r.incluir(novo("cliente1", " JOÃO ", "conta1"));
    em.flush();
    assertEquals(2, jpa.count());
  }

  @Test
  void bancoImpedeApelidoDuplicadoDoMesmoCliente() {
    var r = new FavoritoRepositorio(jpa, em);
    r.incluir(novo("cliente1", "João", "conta1"));
    em.flush();
    assertThrows(
        org.springframework.dao.DataIntegrityViolationException.class,
        () -> {
          r.incluir(novo("cliente1", "JOÃO", "conta2"));
          em.flush();
        });
  }

  @Test
  void bancoImpedeDestinoDuplicadoMasPermiteClientesDiferentes() {
    var r = new FavoritoRepositorio(jpa, em);
    r.incluir(novo("cliente1", "João", "conta1"));
    r.incluir(novo("cliente2", "João", "conta1"));
    em.flush();
    assertThrows(
        org.springframework.dao.DataIntegrityViolationException.class,
        () -> {
          r.incluir(novo("cliente1", "Outro", "conta1"));
          em.flush();
        });
  }

  @Test
  void persisteNomeDestinoEstadoEInstanteDeValidacao() {
    var r = new FavoritoRepositorio(jpa, em);
    var f = r.incluir(novo("cliente1", "João", "conta1"));
    var id = f.getIdentificador().orElseThrow();
    r.bloquear(id);
    f.invalidar();
    r.alterar(f);
    em.flush();
    em.clear();
    var lido = r.buscarPorIdentificador(id);
    assertTrue(lido.isInvalido());
    assertEquals(f.getDestino(), lido.getDestino());
    assertEquals(f.getValidadoEm(), lido.getValidadoEm());
    assertFalse(r.existePorIdentificador(new FavoritoIdentificador("inválido")));
  }
}
