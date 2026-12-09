package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.*;
import org.junit.jupiter.api.Test;

class DictChavesPixProxyTest {
  @Test
  void encaminhaOperacoesAoProvedor() {
    var provedor = mock(IDictChavesPix.class);
    var proxy = new DictChavesPixProxy(provedor);
    var chave = new ChavePix(TipoChavePix.EMAIL, "cliente@example.com");
    var titular = new TitularContaChavePix(
        "cliente-1", "conta-1", TipoPessoa.PF, "52998224725", "Maria Souza", true, true, true);
    var dados = new DadosChaveDict("Maria Souza", "52998224725", "CESBANK", "CACC", "conta-1");
    when(provedor.disponivel(chave)).thenReturn(true);
    when(provedor.consultar(chave)).thenReturn(dados);

    assertTrue(proxy.disponivel(chave));
    proxy.cadastrar("req-1", chave, titular);
    proxy.excluir("req-2", chave);
    assertSame(dados, proxy.consultar(chave));
    verify(provedor).cadastrar("req-1", chave, titular);
    verify(provedor).excluir("req-2", chave);
    verify(provedor).consultar(chave);
  }

  @Test
  void rejeitaRequestIdVazioSemChamarProvedor() {
    var provedor = mock(IDictChavesPix.class);
    var proxy = new DictChavesPixProxy(provedor);
    var chave = new ChavePix(TipoChavePix.EMAIL, "cliente@example.com");
    var titular = new TitularContaChavePix(
        "cliente-1", "conta-1", TipoPessoa.PF, "52998224725", "Maria Souza", true, true, true);

    assertThrows(IllegalArgumentException.class, () -> proxy.cadastrar(" ", chave, titular));
    assertThrows(IllegalArgumentException.class, () -> proxy.excluir(" ", chave));
    verifyNoInteractions(provedor);
  }
}
