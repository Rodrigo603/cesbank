package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta.spi.*;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class SegundoFatorLimitesProxyTest {
  @Test
  void validaEntradasAntesDeDelegar() {
    var provedor = mock(ISegundoFatorLimites.class);
    var proxy = new SegundoFatorLimitesProxy(provedor);
    var instante = LocalDateTime.of(2026, 12, 8, 10, 0);
    var confirmacao = new ConfirmacaoSegundoFator("desafio-1", instante);
    when(provedor.verificar("cliente-1", "123456", instante)).thenReturn(confirmacao);

    assertSame(confirmacao, proxy.verificar("cliente-1", "123456", instante));
    verify(provedor).verificar("cliente-1", "123456", instante);
  }

  @Test
  void rejeitaDadosAusentesSemChamarProvedor() {
    var provedor = mock(ISegundoFatorLimites.class);
    var proxy = new SegundoFatorLimitesProxy(provedor);
    var instante = LocalDateTime.of(2026, 12, 8, 10, 0);

    assertThrows(IllegalArgumentException.class, () -> proxy.verificar(" ", "123456", instante));
    assertThrows(IllegalArgumentException.class, () -> proxy.verificar("cliente-1", " ", instante));
    assertThrows(NullPointerException.class, () -> proxy.verificar("cliente-1", "123456", null));
    verifyNoInteractions(provedor);
  }
}
