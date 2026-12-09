package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaovirtual;

import java.util.List;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.ICartaoCreditoRepositorioJpa;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtual;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtualIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.spi.ICartaoVirtualRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

public final class CartaoVirtualRepositorio
        extends AgregadoRepositorioAbstrato<CartaoVirtualIdentificador, CartaoVirtual, String, CartaoVirtualJpa>
        implements ICartaoVirtualRepositorio {
    private static final String INEXISTENTE = "Cartão virtual não encontrado: %s";
    private final ICartaoVirtualRepositorioJpa jpa;
    private final ICartaoCreditoRepositorioJpa cartoes;

    public CartaoVirtualRepositorio(ICartaoVirtualRepositorioJpa jpa, ICartaoCreditoRepositorioJpa cartoes) {
        super(jpa, INEXISTENTE);
        this.jpa = jpa;
        this.cartoes = cartoes;
    }

    @Override
    protected CartaoVirtualJpa paraJpa(CartaoVirtual dominio) {
        return new CartaoVirtualJpa(dominio, cartoes.getReferenceById(dominio.getCartaoCredito().toString()));
    }

    @Override
    protected CartaoVirtual paraAgregado(CartaoVirtualJpa entidade) {
        return entidade.paraDominio();
    }

    @Override
    protected String paraIdentificadorJpa(CartaoVirtualIdentificador id) {
        return id.toString();
    }

    @Override
    public List<CartaoVirtual> listarDoCartao(CartaoCreditoIdentificador cartao) {
        return jpa.findByCartaoIdentificadorOrderByIdentificadorAsc(cartao.toString()).stream()
                .map(this::paraAgregado).toList();
    }
}
