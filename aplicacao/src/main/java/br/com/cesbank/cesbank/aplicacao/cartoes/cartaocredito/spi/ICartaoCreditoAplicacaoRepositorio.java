package br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.spi;

import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoConsulta;
import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoResumo;
import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;

public interface ICartaoCreditoAplicacaoRepositorio
        extends IAgregadoAplicacaoRepositorio<CartaoCreditoResumo, CartaoCreditoConsulta> {
}
