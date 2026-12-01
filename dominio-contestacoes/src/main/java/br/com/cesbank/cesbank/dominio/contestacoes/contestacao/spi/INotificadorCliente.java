package br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi;

import java.time.LocalDateTime;

/**
 * Entrega de avisos ao cliente. A contestação decide quando e o que avisar; a entrega pelo canal é do
 * subdomínio genérico de notificações (F012, RN012).
 */
public interface INotificadorCliente {
	void notificar(String cliente, String mensagem, LocalDateTime momento);
}
