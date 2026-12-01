package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.time.LocalDateTime;

/**
 * Strategy dos prazos de efetivação da devolução (F012, RN009): cada motivo tem a sua regra, contada a
 * partir da referência (a identificação da falha ou a conclusão da análise).
 */
public interface IPrazoDevolucaoStrategy {
	PrazosDevolucao calcular(LocalDateTime referencia);
}
