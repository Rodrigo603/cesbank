package br.com.cesbank.cesbank.dominio.contestacoes.estorno;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Moeda;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente;
import br.com.cesbank.cesbank.dominio.contestacoes.estorno.spi.IFalhasOperacao;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

/**
 * Rotina do sistema que estorna, sem o cliente precisar abrir ocorrência, as operações que falharam depois
 * de debitar a conta de origem. O prazo vem da mesma estratégia da devolução por falha operacional (BE08) e o
 * cliente é avisado (F012, RN009, RN010 e RN012).
 */
public final class EstornoAutomaticoServico {
	private final IFalhasOperacao falhas;
	private final INotificadorCliente notificador;
	private final IRelogio relogio;

	public EstornoAutomaticoServico(IFalhasOperacao falhas, INotificadorCliente notificador, IRelogio relogio) {
		this.falhas = Objects.requireNonNull(falhas);
		this.notificador = Objects.requireNonNull(notificador);
		this.relogio = Objects.requireNonNull(relogio);
	}

	public List<EstornoAutomatico> estornarFalhas() {
		var estornos = new ArrayList<EstornoAutomatico>();
		for (var falha : falhas.listarDebitosSemCredito()) {
			var agora = relogio.agora();
			var prazos = EstornoAutomatico.MOTIVO.calcularPrazos(falha.identificadaEm());
			falhas.estornar(falha, EstornoAutomatico.MOTIVO);
			var estorno = new EstornoAutomatico(falha, EstornoAutomatico.MOTIVO, prazos, agora);
			notificador.notificar(falha.cliente(), "Estorno automático de %s na sua conta: a operação %s falhou depois do débito (BE08)."
					.formatted(Moeda.formatar(falha.valor()), falha.transacao()), agora);
			estornos.add(estorno);
		}
		return List.copyOf(estornos);
	}

}
