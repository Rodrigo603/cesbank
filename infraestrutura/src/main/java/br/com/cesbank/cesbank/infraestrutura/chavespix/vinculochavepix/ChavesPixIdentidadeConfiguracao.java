package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.IIdentidadeChavesPixConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IClienteOperacoesConsulta;
import java.util.Objects;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChavesPixIdentidadeConfiguracao {
  @Bean
  IIdentidadeChavesPixConsulta identidadeChavesPix(IClienteOperacoesConsulta identidade) {
    var fonte = Objects.requireNonNull(identidade);
    return fonte::clienteAutenticado;
  }
}
