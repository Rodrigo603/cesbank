package br.com.cesbank.cesbank.ui.backend.favoritos.favorito;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.FavoritoServico;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.IFavoritoRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:f008-contexto;DB_CLOSE_DELAY=-1",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "cesbank.agendamentos.ativo=false"
    })
class FavoritoContextoTest {
  @Autowired FavoritoServico dominio;
  @Autowired IFavoritoRepositorio repositorio;
  @Autowired FavoritoControlador controlador;

  @Test
  void registraComponentesSemSimularIntegracoes() {
    assertNotNull(repositorio);
    assertNotNull(controlador);
    assertThrows(IllegalStateException.class, () -> dominio.clienteAutenticado());
  }
}
