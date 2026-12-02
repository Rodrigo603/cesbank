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
		var protocolo = evento.getProtocolo();
		var prazo = evento.getPrazoResposta().format(DATA);
		return switch (evento.getTipo()) {
		case PRORROGACAO -> "Contestação %s prorrogada até %s: %s".formatted(protocolo, prazo,
				evento.getJustificativa().orElse(""));
		case DEVOLUCAO_EFETIVADA -> "Devolução de %s efetivada %s. Contestação %s.".formatted(valorDevolvido(evento),
				evento.getObjeto().getTipo() == TipoObjetoContestado.COMPRA_CARTAO ? "como crédito na fatura do cartão"
						: "na sua conta",
				protocolo);
		case SITUACAO -> switch (evento.getSituacao()) {
		case ABERTA -> "Contestação %s aberta: %s, %s. Resposta até %s.%s".formatted(protocolo,
				evento.getObjeto().getDescricao(), Moeda.formatar(evento.getObjeto().getValor()), prazo,
				evento.getBloqueio().isPresent() ? " O valor foi bloqueado cautelarmente na conta que o recebeu." : "");
		case EM_ANALISE -> "Contestação %s em análise. Resposta até %s.".formatted(protocolo, prazo);
		case PROCEDENTE -> "Contestação %s procedente: devolução de %s (%s).".formatted(protocolo,
				valorDevolvido(evento), evento.getDevolucao().map(d -> d.getMotivo().name()).orElse(""));
		case IMPROCEDENTE -> "Contestação %s improcedente: %s. %s".formatted(protocolo,
				evento.getJustificativa().orElse(""),
				evento.getObjeto().getTipo() == TipoObjetoContestado.COMPRA_CARTAO
						? "A compra volta à cobrança na próxima fatura."
						: evento.getBloqueio().isPresent() ? "O valor bloqueado foi liberado." : "").strip();
		case ENCERRADA -> "Contestação %s encerrada.".formatted(protocolo);
		};
		};
	}

	private static String valorDevolvido(ContestacaoAlterada evento) {
		return evento.getDevolucao().map(d -> Moeda.formatar(d.getValor())).orElse("");
	}
}
