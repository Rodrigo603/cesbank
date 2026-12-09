package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoConsulta;
import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoConsulta.Ordenacao;
import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoResumo;
import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.spi.ICartaoCreditoAplicacaoRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;

public final class CartaoCreditoAplicacaoRepositorio
        extends AgregadoAplicacaoRepositorioAbstrato<CartaoCreditoResumo, Ordenacao, CartaoCreditoConsulta>
        implements ICartaoCreditoAplicacaoRepositorio {
    private final ICartaoCreditoRepositorioJpa cartoes;

    public CartaoCreditoAplicacaoRepositorio(ICartaoCreditoRepositorioJpa cartoes) {
        this.cartoes = cartoes;
    }

    @Override
    protected Page<CartaoCreditoResumo> pesquisar(CartaoCreditoConsulta consulta, Pageable pagina) {
        return consulta.titular().map(titular -> cartoes.pesquisar(titular, pagina)).orElseGet(() -> Page.empty(pagina));
    }

    @Override
    protected String paraPropriedadeOrdenacao(Ordenacao ordenacao) {
        return switch (ordenacao) {
            case VALIDADE -> "validade";
            case LIMITE_TOTAL -> "limiteTotal";
        };
    }
}
