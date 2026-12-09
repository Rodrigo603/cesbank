package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.boleto;

import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.ICalendarioBancario;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PoliticaLiquidacaoBoleto;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
public class BoletoConfiguracao {
    @Bean
    PoliticaLiquidacaoBoleto politicaLiquidacaoBoleto(Optional<ICalendarioBancario> calendario) {
        return calendario.map(valor -> new PoliticaLiquidacaoBoleto(valor::diaUtil))
                .orElseGet(PoliticaLiquidacaoBoleto::new);
    }
}
