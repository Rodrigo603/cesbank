package br.com.cesbank.cesbank.infraestrutura.favoritos.favorito;

import br.com.cesbank.cesbank.dominio.favoritos.favorito.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi.IChavePixConsulta;
import java.util.Objects;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
public class FavoritoIntegracaoConfiguracao {
  @Bean
  public IClienteFavoritoConsulta clienteFavorito(IClienteOperacoesConsulta identidade) {
    return Objects.requireNonNull(identidade)::clienteAutenticado;
  }

  @Bean
  public IDestinoFavoritoConsulta destinoFavorito(
      IChavePixConsulta chaves, IContaBancariaRepositorio contas) {
    return new DestinoFavoritoIntegracao(chaves, contas);
  }
}
