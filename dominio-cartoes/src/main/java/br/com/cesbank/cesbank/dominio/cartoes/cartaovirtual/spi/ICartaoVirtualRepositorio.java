package br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.spi;

import java.util.List;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtual;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtualIdentificador;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface ICartaoVirtualRepositorio extends IAgregadoRepositorio<CartaoVirtualIdentificador, CartaoVirtual> {
    List<CartaoVirtual> listarDoCartao(CartaoCreditoIdentificador cartao);
}
