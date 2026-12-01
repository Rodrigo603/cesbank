package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Aviso ao cliente sobre as contestações (F012, RN012). Fica do lado da F012 enquanto o subdomínio genérico
 * de notificações não define a sua entrega.
 */
@Entity
@Table(name = "NCL_NOTIFICACAO_CLIENTE")
public class NotificacaoClienteJpa {
	public static final int MENSAGEM_TAMANHO = 300;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "NCL_ID", updatable = false)
	private @Nullable Long identificador;

	@Column(name = "NCL_CLIENTE", updatable = false)
	@NotNull
	@Size(max = 50)
	private String cliente;

	@Column(name = "NCL_MENSAGEM", length = MENSAGEM_TAMANHO, updatable = false)
	@NotNull
	@Size(max = MENSAGEM_TAMANHO)
	private String mensagem;

	@Column(name = "NCL_MOMENTO", updatable = false)
	@NotNull
	private LocalDateTime momento;

	protected NotificacaoClienteJpa() {
	}

	public NotificacaoClienteJpa(String cliente, String mensagem, LocalDateTime momento) {
		this.cliente = cliente;
		this.mensagem = mensagem;
		this.momento = momento;
	}

	public String getCliente() {
		return cliente;
	}

	public String getMensagem() {
		return mensagem;
	}

	public LocalDateTime getMomento() {
		return momento;
	}
}
