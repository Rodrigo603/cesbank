package br.com.cesbank.cesbank.ui.backend.cartoes.cartaocredito;

import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoAplicacaoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IClienteOperacoesConsulta;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
public class CartaoBackendConfiguracao {
    @Bean
    TitularCartaoAutenticado titularCartaoAutenticado(ISegurancaServico seguranca,
            IClienteOperacoesConsulta identidade) {
        return new TitularCartaoAutenticado(seguranca, identidade);
    }

    @Bean
    RenovacaoCartaoAgendada renovacaoCartaoAgendada(CartaoCreditoAplicacaoServico aplicacao) {
        return new RenovacaoCartaoAgendada(aplicacao);
    }
}
