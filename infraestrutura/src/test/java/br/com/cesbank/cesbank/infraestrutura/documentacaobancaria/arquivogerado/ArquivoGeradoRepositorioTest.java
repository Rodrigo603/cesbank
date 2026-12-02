package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.arquivogerado;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class ArquivoGeradoRepositorioTest {
  @Autowired IArquivoGeradoRepositorioJpa jpa;
  @Autowired EntityManager em;

  @Test
  void preservaBytesEDescartaConteudoSemApagarMetadados() {
    var r = new ArquivoGeradoRepositorio(jpa);
    var a =
        r.incluir(
            ArquivoGerado.novo(FormatoArquivo.CSV, "áéç;dados".getBytes(StandardCharsets.UTF_8)));
    var id = a.getIdentificador().orElseThrow();
    em.flush();
    em.clear();
    var lido = r.buscarPorIdentificador(id);
    assertEquals("áéç;dados", new String(lido.copiarConteudo(), StandardCharsets.UTF_8));
    lido.descartar();
    r.alterar(lido);
    em.flush();
    em.clear();
    assertTrue(r.buscarPorIdentificador(id).isDescartado());
    assertEquals(1, jpa.count());
    assertNull(
        em.createNativeQuery("select AQR_CONTEUDO from AQR_ARQUIVO_GERADO where AQR_ID=?")
            .setParameter(1, Long.valueOf(id.toString()))
            .getSingleResult());
    assertFalse(r.existePorIdentificador(new ArquivoGeradoIdentificador("inexistente")));
  }
}
