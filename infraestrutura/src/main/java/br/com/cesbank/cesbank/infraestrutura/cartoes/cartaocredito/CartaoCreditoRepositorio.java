package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.util.List;
import java.time.YearMonth;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.IContaBancariaRepositorioJpa;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

public final class CartaoCreditoRepositorio
        extends AgregadoRepositorioAbstrato<CartaoCreditoIdentificador, CartaoCredito, String, CartaoCreditoJpa>
        implements ICartaoCreditoRepositorio {
    private static final String INEXISTENTE = "Cartão de crédito não encontrado: %s";
    private final ICartaoCreditoRepositorioJpa jpa;
    private final IContaBancariaRepositorioJpa contas;

    public CartaoCreditoRepositorio(ICartaoCreditoRepositorioJpa jpa, IContaBancariaRepositorioJpa contas) {
        super(jpa, INEXISTENTE);
        this.jpa = jpa;
        this.contas = contas;
    }

    @Override
    protected CartaoCreditoJpa paraJpa(CartaoCredito dominio) {
        return new CartaoCreditoJpa(dominio, contas.getReferenceById(Long.valueOf(dominio.getConta())));
    }

    @Override
    protected CartaoCredito paraAgregado(CartaoCreditoJpa entidade) {
        return entidade.paraDominio();
    }

    @Override
    protected String paraIdentificadorJpa(CartaoCreditoIdentificador id) {
        return id.toString();
    }

    @Override
    public boolean existeNaoCanceladoNaConta(String conta) {
        return jpa.existsByContaComCartaoVigente(Long.valueOf(conta));
    }

    @Override
    public List<CartaoCredito> listarDoTitular(String titular) {
        return jpa.findByTitularOrderByValidadeDesc(titular).stream().map(this::paraAgregado).toList();
    }

    @Override
    public List<CartaoCreditoIdentificador> listarParaRenovacao(YearMonth ate) {
        return jpa.identificarParaRenovacao(ate.toString()).stream().map(CartaoCreditoIdentificador::new).toList();
    }

    @Override
    public CartaoCredito bloquear(CartaoCreditoIdentificador id) {
        return jpa.bloquear(id.toString()).map(this::paraAgregado)
                .orElseThrow(() -> new AgregadoInexistenteExcecao(INEXISTENTE.formatted(id)));
    }
}
