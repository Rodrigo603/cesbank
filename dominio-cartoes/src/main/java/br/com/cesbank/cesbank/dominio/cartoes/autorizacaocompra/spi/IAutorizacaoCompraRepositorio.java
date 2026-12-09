package br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.spi;

import java.util.List;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IAutorizacaoCompraRepositorio extends IAgregadoRepositorio<AutorizacaoCompraIdentificador, AutorizacaoCompra> {
    List<AutorizacaoCompra> listarDoCartao(CartaoCreditoIdentificador cartao);
}
