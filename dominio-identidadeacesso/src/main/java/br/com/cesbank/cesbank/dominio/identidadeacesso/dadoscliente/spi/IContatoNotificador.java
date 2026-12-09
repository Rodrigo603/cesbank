package br.com.cesbank.cesbank.dominio.identidadeacesso.dadoscliente.spi;

import java.time.Instant;

/** Entrega o código de confirmação do novo contato por um canal configurado. */
public interface IContatoNotificador {
  void notificar(String cliente, String tipo, String valor, String codigo, Instant instante);
}
