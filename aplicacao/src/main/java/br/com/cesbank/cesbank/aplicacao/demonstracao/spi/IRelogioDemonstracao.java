package br.com.cesbank.cesbank.aplicacao.demonstracao.spi;

import java.time.LocalDateTime;

/**
 * Relógio da demonstração, igual ao do protótipo: permite avançar dias para ver fechamentos,
 * vencimentos e prazos sem esperar. Só anda para a frente.
 */
public interface IRelogioDemonstracao {
	LocalDateTime agora();

	long getDiasAvancados();

	void avancarDias(long dias);
}
