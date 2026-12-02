package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.arquivogerado.*;
import jakarta.persistence.EntityManager;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class SolicitacaoEmissaoAplicacaoRepositorioTest {
  @Autowired ISolicitacaoEmissaoRepositorioJpa jpa;
  @Autowired IArquivoGeradoRepositorioJpa arquivos;
  @Autowired EntityManager em;

  @Test
  void historicoFiltraClienteEPaginaSemCarregarConteudoDosArquivos() {
    var r = new SolicitacaoEmissaoRepositorio(jpa, arquivos, em);
    var ar = new ArquivoGeradoRepositorio(arquivos);
    var dados = new SolicitacaoEmissaoRepositorioTest();
    var s = r.incluir(dados.nova("cliente1"));
    s.concluir(
        ar.incluir(ArquivoGerado.novo(FormatoArquivo.PDF, new byte[200000]))
            .getIdentificador()
            .orElseThrow());
    r.alterar(s);
    r.incluir(dados.nova("cliente1"));
    r.incluir(dados.nova("terceiro"));
    em.flush();
    em.clear();
    var stats =
        em.getEntityManagerFactory().unwrap(org.hibernate.SessionFactory.class).getStatistics();
    var anterior = stats.isStatisticsEnabled();
    stats.setStatisticsEnabled(true);
    stats.clear();
    try {
      var c =
          new SolicitacaoEmissaoConsulta(
                  Optional.empty(), Optional.empty(), Optional.of(0), Optional.of(1))
              .paraCliente("cliente1");
      var pagina = new SolicitacaoEmissaoAplicacaoRepositorio(jpa).pesquisar(c);
      assertEquals(2, pagina.getTotal());
      assertEquals(1, pagina.getProjecoes().size());
      assertEquals(0, stats.getEntityLoadCount());
    } finally {
      stats.setStatisticsEnabled(anterior);
    }
  }
}
