package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.time.format.DateTimeFormatter;
import java.util.Objects;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente;

/** Observador que avisa o cliente da abertura, das mudanças e do encerramento da ocorrência (RN012). */
public final class NotificacaoClienteObserver implements IContestacaoAlteradaObserver {
	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final INotificadorCliente notificador;

	public NotificacaoClienteObserver(INotificadorCliente notificador) {
		this.notificador = Objects.requireNonNull(notificador);
	}

	@Override
	public void observarContestacaoAlterada(ContestacaoAlterada evento) {
		Objects.requireNonNull(evento);
		notificador.notificar(evento.getCliente(), montarMensagem(evento), evento.getMomento());
	}

	private static String montarMensagem(ContestacaoAlterada evento) {
		var objeto = evento.getObjeto();
		return switch (evento.getSituacao()) {
		case ABERTA -> "Contestação %s aberta: %s, %s. Resposta até %s.".formatted(evento.getProtocolo(),
				objeto.getDescricao(), Moeda.formatar(objeto.getValor()), evento.getPrazoResposta().format(DATA));
		case EM_ANALISE -> "Contestação %s em análise. Resposta até %s.".formatted(evento.getProtocolo(),
				evento.getPrazoResposta().format(DATA));
		case PROCEDENTE -> "Contestação %s procedente: o valor será devolvido.".formatted(evento.getProtocolo());
		case IMPROCEDENTE -> "Contestação %s improcedente.".formatted(evento.getProtocolo());
		case ENCERRADA -> "Contestação %s encerrada.".formatted(evento.getProtocolo());
		};
	}
}
