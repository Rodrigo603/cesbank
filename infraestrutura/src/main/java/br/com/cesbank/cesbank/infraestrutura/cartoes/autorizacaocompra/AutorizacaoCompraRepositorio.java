package br.com.cesbank.cesbank.infraestrutura.cartoes.autorizacaocompra;

import java.util.List;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.ICartaoCreditoRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaovirtual.ICartaoVirtualRepositorioJpa;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.spi.IAutorizacaoCompraRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

public final class AutorizacaoCompraRepositorio
        extends AgregadoRepositorioAbstrato<AutorizacaoCompraIdentificador, AutorizacaoCompra, String, AutorizacaoCompraJpa>
        implements IAutorizacaoCompraRepositorio {
    private static final String INEXISTENTE = "Autorização de compra não encontrado: %s";
    private final IAutorizacaoCompraRepositorioJpa jpa;
    private final ICartaoCreditoRepositorioJpa cartoes;
    private final ICartaoVirtualRepositorioJpa virtuais;

    public AutorizacaoCompraRepositorio(IAutorizacaoCompraRepositorioJpa jpa, ICartaoCreditoRepositorioJpa cartoes, ICartaoVirtualRepositorioJpa virtuais) {
        super(jpa, INEXISTENTE);
        this.jpa = jpa;
        this.cartoes = cartoes;
        this.virtuais = virtuais;
    }

    @Override
    protected AutorizacaoCompraJpa paraJpa(AutorizacaoCompra dominio) {
        return new AutorizacaoCompraJpa(dominio, cartoes.getReferenceById(dominio.getCartaoCredito().toString()),
                dominio.getCartaoVirtual().map(id -> virtuais.getReferenceById(id.toString())).orElse(null));
    }

    @Override
    protected AutorizacaoCompra paraAgregado(AutorizacaoCompraJpa entidade) {
        return entidade.paraDominio();
    }

    @Override
    protected String paraIdentificadorJpa(AutorizacaoCompraIdentificador id) {
        return id.toString();
    }

    @Override
    public List<AutorizacaoCompra> listarDoCartao(CartaoCreditoIdentificador cartao) {
        return jpa.findByCartaoIdentificadorOrderByIdentificadorAsc(cartao.toString()).stream()
                .map(this::paraAgregado).toList();
    }
}
