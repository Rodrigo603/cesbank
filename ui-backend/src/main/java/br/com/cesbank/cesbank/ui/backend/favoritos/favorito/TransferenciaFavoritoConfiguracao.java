package br.com.cesbank.cesbank.ui.backend.favoritos.favorito;

import br.com.cesbank.cesbank.aplicacao.favoritos.favorito.TransferenciaFavoritoServico;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.FavoritoServico;
import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.IDestinoFavoritoConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TransferenciaServico;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
public class TransferenciaFavoritoConfiguracao {
  @Bean
  public TransferenciaFavoritoServico transferenciaFavorito(
      FavoritoServico favoritos,
      TransferenciaServico transferencias,
      IDestinoFavoritoConsulta destinos,
      IContaBancariaRepositorio contas) {
    return new TransferenciaFavoritoServico(favoritos, transferencias, destinos, contas);
  }
}
