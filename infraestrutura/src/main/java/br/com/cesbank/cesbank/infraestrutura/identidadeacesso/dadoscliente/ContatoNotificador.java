package br.com.cesbank.cesbank.infraestrutura.identidadeacesso.dadoscliente;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente;
import br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.spi.IContatoNotificador;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;
import org.springframework.stereotype.Component;

/** Entrega o OTP de contato na caixa interna de notificações do cliente. */
@Component
public final class ContatoNotificador implements IContatoNotificador {
  private final INotificadorCliente notificador;

  public ContatoNotificador(INotificadorCliente notificador) {
    this.notificador = Objects.requireNonNull(notificador);
  }

  @Override
  public void notificar(String cliente, String tipo, String valor, String codigo, Instant instante) {
    var mensagem = "Código para confirmar o novo " + tipo.toLowerCase() + " ("
        + mascarar(valor) + "): " + codigo;
    notificador.notificar(cliente, mensagem,
        LocalDateTime.ofInstant(instante, ZoneId.of("America/Sao_Paulo")));
  }

  private static String mascarar(String valor) {
    return valor.length() <= 4 ? "****" : valor.substring(0, 2) + "***"
        + valor.substring(valor.length() - 2);
  }
}
