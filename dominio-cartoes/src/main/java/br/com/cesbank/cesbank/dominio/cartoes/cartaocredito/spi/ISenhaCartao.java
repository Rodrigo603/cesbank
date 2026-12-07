package br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;

public interface ISenhaCartao {
    void definir(CartaoCreditoIdentificador cartao, String senha);
    boolean confere(CartaoCreditoIdentificador cartao, String senha);
}
