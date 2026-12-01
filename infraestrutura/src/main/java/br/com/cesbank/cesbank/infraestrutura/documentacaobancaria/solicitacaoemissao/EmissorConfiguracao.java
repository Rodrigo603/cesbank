package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi.IEmissorArquivo;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
public class EmissorConfiguracao {
  @Bean
  public IEmissorArquivo emissorDocumentos() {
    return new EmissorArquivo();
  }
}
