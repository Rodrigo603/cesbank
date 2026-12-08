package br.com.cesbank.cesbank.ui.backend.documentacaobancaria.solicitacaoemissao;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.SolicitacaoEmissaoServico;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi.IEmissorArquivo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

@SpringBootTest(
    properties = {
      "spring.datasource.url=${cesbank.test.datasource.url:jdbc:h2:mem:f014-contexto;DB_CLOSE_DELAY=-1}",
      "spring.datasource.username=${cesbank.test.datasource.username:sa}",
      "spring.datasource.password=${cesbank.test.datasource.password:}",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.agendamentos.ativo=false",
      "cesbank.documentacao.expiracao-ativa=false"
    })
class DocumentoContextoTest {
  @Autowired SolicitacaoEmissaoServico dominio;
  @Autowired IEmissorArquivo emissor;
  @Autowired SolicitacaoEmissaoControlador controlador;

  @Autowired
  @Qualifier("descarteDocumentos")
  ScheduledTaskRegistrar descarte;

  @Test
  void registraComponentesEGeradorSemSimularIdentidade() {
    assertNotNull(emissor);
    assertNotNull(controlador);
    assertTrue(descarte.getScheduledTasks().isEmpty());
    assertThrows(
        dev.sauloaraujo.d5.framework.dominio.spi.NaoAutenticadoExcecao.class,
        () -> dominio.clienteAutenticado());
  }

  @Test
  @org.springframework.security.test.context.support.WithMockUser(
      username = "u",
      authorities = "USUARIO")
  void identidadeIntegradaUsaClienteDaSessao() {
    assertEquals("u", dominio.clienteAutenticado());
  }
}
