package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.DesafioConfirmacao;
import java.time.Instant;

public interface IConfirmacaoPosseChavePix {
  /** Entrega de OTP externa; falhas técnicas usam IntegracaoChavesPixExcecao. */
  DesafioConfirmacao emitir(String contato, String requestId);
  boolean confirmar(String desafio, String codigo, Instant instante);
  DesafioConfirmacao reenviar(String desafio, String requestId);
}