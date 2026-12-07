package br.com.cesbank.cesbank.dominio.favoritos.favorito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.*;
import io.cucumber.java.pt.*;
import java.util.*;

public class FavoritoStepDefinitions {
  FavoritoServicoTest.Cenario c;
  RuntimeException erro;
  DestinoValidado retrato;

  @Dado("um cliente autenticado e um destino Pix existente")
  public void preparar() {
    c = new FavoritoServicoTest.Cenario();
  }

  @Quando("cadastro o favorito {string}")
  public void cadastrar(String apelido) {
    try {
      c.servico.cadastrar(new PedidoFavorito(apelido, c.entrada), c.agora);
    } catch (RuntimeException e) {
      erro = e;
    }
  }

  @Então("o favorito registra o titular resolvido e está válido")
  public void valido() {
    assertNull(erro);
    assertEquals(Optional.of("João"), c.salvo.getDestino().nomeTitular());
    assertFalse(c.salvo.isInvalido());
    assertEquals(c.validado, c.servico.paraUso(c.id));
  }

  @Quando("tento cadastrar apelido vazio")
  public void vazio() {
    cadastrar("  ");
  }

  @Então("o cadastro é recusado")
  public void recusado() {
    assertNotNull(erro);
    verify(c.repo, never()).incluir(any());
  }

  @Dado("que já existe um favorito com o apelido informado")
  public void apelidoDuplicado() {
    when(c.repo.existePorApelido("cliente1", "joão", Optional.empty())).thenReturn(true);
  }

  @Dado("que o destino deixou de existir")
  public void inexistente() {
    when(c.destinos.validar(c.entrada)).thenThrow(new DestinoFavoritoInexistenteExcecao());
  }

  @Dado("que já existe um favorito para a conta destinatária")
  public void destinoDuplicado() {
    when(c.repo.existePorDestino("cliente1", "conta-destino", Optional.empty())).thenReturn(true);
  }

  @Dado("um favorito cadastrado e utilizado")
  public void utilizado() {
    c.cadastrar();
    retrato = c.servico.paraUso(c.id);
  }

  @Quando("altero seu destino")
  public void editar() {
    var novo = DestinoFavorito.pix("EMAIL", "outro@exemplo.com");
    when(c.destinos.validar(novo))
        .thenReturn(new DestinoValidado(novo, "outra-conta", Optional.of("Outra pessoa")));
    c.servico.editar(c.id, new PedidoFavorito("Outro", novo), c.agora.plusSeconds(5));
  }

  @Então("o retrato anterior permanece inalterado")
  public void historico() {
    assertEquals("conta-destino", retrato.identificadorDestino());
    assertEquals(c.entrada, retrato.destino());
    assertEquals("outra-conta", c.servico.paraUso(c.id).identificadorDestino());
  }

  @Quando("a transferência falha por destino inexistente")
  public void falha() {
    c.resultado(c.entrada, c.agora.plusSeconds(10), true);
  }

  @Quando("a integração registra internamente a inexistência do destino")
  public void resultadoInterno() {
    c.servico.registrarResultadoInterno(
        new ResultadoUsoFavorito(
            "cliente1", c.id, retrato.destino(), c.agora.plusSeconds(10), true));
    verifyNoInteractions(c.resultados);
  }

  @Então("o favorito fica inválido e seu uso é impedido")
  public void invalido() {
    assertTrue(c.salvo.isInvalido());
    assertThrows(IllegalStateException.class, () -> c.servico.paraUso(c.id));
  }

  @Dado("um favorito inválido")
  public void favoritoInvalido() {
    utilizado();
    c.salvo.invalidar();
  }

  @Quando("revalido o favorito com destino existente")
  public void revalidar() {
    assertTrue(c.servico.revalidar(c.id, c.agora.plusSeconds(20)));
  }

  @Quando("removo o favorito")
  public void remover() {
    c.servico.remover(c.id);
  }

  @Então("o registro permanece removido e seu uso é impedido")
  public void removido() {
    assertTrue(c.salvo.isRemovido());
    assertEquals(c.entrada, c.salvo.getDestino().destino());
    assertThrows(NoSuchElementException.class, () -> c.servico.paraUso(c.id));
    verify(c.repo, never()).excluir(any());
  }
}
