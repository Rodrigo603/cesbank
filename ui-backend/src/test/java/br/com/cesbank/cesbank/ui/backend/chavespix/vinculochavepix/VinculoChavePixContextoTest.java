package br.com.cesbank.cesbank.ui.backend.chavespix.vinculochavepix;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.VinculoChavePixServico;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.IVinculoChavePixRepositorio;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutenticadoExcecao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:f001-contexto;DB_CLOSE_DELAY=-1",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.agendamentos.ativo=false"
    })
class VinculoChavePixContextoTest {
  @Autowired VinculoChavePixServico dominio;
  @Autowired IVinculoChavePixRepositorio repositorio;
  @Autowired VinculoChavePixControlador controlador;

  @Test
  void registraComponentesComIntegracoesReais() {
    assertNotNull(repositorio);
    assertNotNull(controlador);
    assertThrows(NaoAutenticadoExcecao.class, () -> dominio.clienteAutenticado());
  }
}
