package br.com.cesbank.cesbank.infraestrutura.favoritos.favorito;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.*;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class FavoritoAplicacaoRepositorioTest {
  @Autowired IFavoritoRepositorioJpa jpa;
  @Autowired EntityManager em;

  @Test
  void pesquisaOcultaRemovidosEOutrosClientesEPagina() {
    var r = new FavoritoRepositorio(jpa, em);
    var dados = new FavoritoRepositorioTest();
    r.incluir(dados.novo("cliente1", "João", "conta1"));
    var removido = r.incluir(dados.novo("cliente1", "Antigo", "conta2"));
    removido.remover();
    r.alterar(removido);
    var invalido = r.incluir(dados.novo("cliente1", "Inválido", "conta3"));
    invalido.invalidar();
    r.alterar(invalido);
    r.incluir(dados.novo("terceiro", "Privado", "conta4"));
    em.flush();
    em.clear();
    var consulta =
        new FavoritoConsulta(Optional.empty(), Optional.empty(), Optional.of(0), Optional.of(1))
            .paraCliente("cliente1");
    var pagina = new FavoritoAplicacaoRepositorio(jpa).pesquisar(consulta);
    assertEquals(2, pagina.getTotal());
    assertEquals(1, pagina.getProjecoes().size());
    assertTrue(pagina.getProjecoes().getFirst().invalido());
    assertEquals(Optional.of("João"), pagina.getProjecoes().getFirst().nomeTitular());
  }
}
