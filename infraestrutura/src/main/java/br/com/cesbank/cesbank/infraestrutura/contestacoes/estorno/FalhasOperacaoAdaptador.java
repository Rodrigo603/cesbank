package br.com.cesbank.cesbank.infraestrutura.contestacoes.estorno;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Component;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.MotivoDevolucao;
import br.com.cesbank.cesbank.dominio.contestacoes.estorno.FalhaOperacao;
import br.com.cesbank.cesbank.dominio.contestacoes.estorno.spi.IFalhasOperacao;

/**
 * Operações da F002 que debitaram a origem sem creditar o destino. A transferência da F002 debita e credita
 * na mesma transação do banco, com as duas contas travadas: se o crédito falha, o débito é desfeito junto e
 * a transferência fica rejeitada. Por isso não existe, hoje, débito sem crédito para estornar, e a lista
 * volta vazia. A regra (RN010) fica pronta no domínio para quando houver liquidação fora do Cesbank.
 */
@Component
public class FalhasOperacaoAdaptador implements IFalhasOperacao {
	@Override
	public List<FalhaOperacao> listarDebitosSemCredito() {
		return List.of();
	}

	@Override
	public void estornar(FalhaOperacao falha, MotivoDevolucao motivo) {
		Objects.requireNonNull(falha);
		throw new IllegalStateException("Não há operação com débito sem crédito para estornar: " + falha.transacao());
	}
}
