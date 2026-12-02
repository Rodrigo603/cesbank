package br.com.cesbank.cesbank.ui.backend.cartoes.cartaocredito;

import java.util.Optional;

import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoAplicacaoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IClienteOperacoesConsulta;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
public class CartaoBackendConfiguracao {
    @Bean
    TitularCartaoAutenticado titularCartaoAutenticado(ISegurancaServico seguranca,
            Optional<IClienteOperacoesConsulta> identidade, Environment ambiente,
            @Value("${cesbank.cartao.usuario-local:}") String usuarioLocal,
            @Value("${cesbank.cartao.cliente-local:}") String clienteLocal) {
        return new TitularCartaoAutenticado(seguranca, identidade, ambiente.acceptsProfiles(Profiles.of("local")),
                usuarioLocal, clienteLocal);
    }

    @Bean
    RenovacaoCartaoAgendada renovacaoCartaoAgendada(CartaoCreditoAplicacaoServico aplicacao) {
        return new RenovacaoCartaoAgendada(aplicacao);
    }
}
