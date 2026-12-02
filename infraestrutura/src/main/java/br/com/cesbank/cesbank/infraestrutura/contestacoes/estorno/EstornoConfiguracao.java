package br.com.cesbank.cesbank.infraestrutura.contestacoes.estorno;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente;
import br.com.cesbank.cesbank.dominio.contestacoes.estorno.EstornoAutomaticoServico;
import br.com.cesbank.cesbank.dominio.contestacoes.estorno.spi.IFalhasOperacao;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

/** O D5 só registra sozinho os serviços de agregado; o estorno automático não é um. */
@Configuration
public class EstornoConfiguracao {
	@Bean
	public EstornoAutomaticoServico estornoAutomaticoServico(IFalhasOperacao falhas, INotificadorCliente notificador,
			IRelogio relogio) {
		return new EstornoAutomaticoServico(falhas, notificador, relogio);
	}
}
