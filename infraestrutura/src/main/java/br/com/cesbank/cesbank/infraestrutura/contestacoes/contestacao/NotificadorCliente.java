package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.time.LocalDateTime;
import java.util.Objects;

import org.springframework.stereotype.Component;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente;

/** Entrega os avisos da contestação gravando-os para o cliente ver na tela (F012, RN012). */
@Component
public class NotificadorCliente implements INotificadorCliente {
	private final INotificacaoClienteRepositorioJpa repositorioJpa;

	public NotificadorCliente(INotificacaoClienteRepositorioJpa repositorioJpa) {
		this.repositorioJpa = Objects.requireNonNull(repositorioJpa);
	}

	@Override
	public void notificar(String cliente, String mensagem, LocalDateTime momento) {
		repositorioJpa.save(new NotificacaoClienteJpa(cliente, mensagem, momento));
	}
}
