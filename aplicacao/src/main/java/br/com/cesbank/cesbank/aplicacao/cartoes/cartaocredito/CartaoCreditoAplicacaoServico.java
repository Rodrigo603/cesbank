package br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.spi.ICartaoCreditoAplicacaoRepositorio;
import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.spi.ITransacaoCartao;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.spi.IAutorizacaoCompraRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.LimitesPorCanal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoServico;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.PoliticaCartao.Decisao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IPerfilCartaoConsulta;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtualIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.spi.ICartaoVirtualRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.spi.ICompraCartaoRepositorio;

import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;

public final class CartaoCreditoAplicacaoServico extends AgregadoAplicacaoServicoAbstrato<
        CartaoCreditoIdentificador, CartaoCredito, AgregadoAutorizacoes<CartaoCredito>,
        CartaoCreditoResumo, CartaoCreditoConsulta> {
    public enum Acao { BLOQUEAR, DESBLOQUEAR, CANCELAR }
    public record Painel(List<IPerfilCartaoConsulta.Conta> contas, List<CartaoCreditoProjecao> cartoes) {}

    private static final ZoneId FUSO = ZoneId.of("America/Fortaleza");
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private final CartaoCreditoServico dominio;
    private final ICartaoCreditoRepositorio cartoes;
    private final ICartaoVirtualRepositorio virtuais;
    private final IAutorizacaoCompraRepositorio compras;
    private final ICompraCartaoRepositorio comprasFaturaveis;
    private final IPerfilCartaoConsulta perfis;
    private final ITransacaoCartao transacoes;

    public CartaoCreditoAplicacaoServico(ICartaoCreditoAplicacaoRepositorio consulta, CartaoCreditoServico dominio,
            ICartaoCreditoRepositorio cartoes,
            ICartaoVirtualRepositorio virtuais, IAutorizacaoCompraRepositorio compras,
            IPerfilCartaoConsulta perfis, ITransacaoCartao transacoes, ICompraCartaoRepositorio comprasFaturaveis) {
        super(consulta, dominio);
        this.dominio = dominio;
        this.cartoes = cartoes;
        this.virtuais = virtuais;
        this.compras = compras;
        this.comprasFaturaveis = comprasFaturaveis;
        this.perfis = perfis;
        this.transacoes = transacoes;
    }

    public Painel painel(String titular, String cliente) {
        return transacoes.executar(() -> new Painel(perfis.listarContas(cliente),
                cartoes.listarDoTitular(titular).stream().map(this::projetar).toList()));
    }

    public CartaoCreditoProjecao visualizar(String titular, CartaoCreditoIdentificador id) {
        return transacoes.executar(() -> projetar(dominio.buscarDoTitular(id, titular)));
    }

    public Decisao analisar(String titular, String conta) {
        return transacoes.executar(() -> dominio.analisar(titular, conta, agora()));
    }

    public CartaoCreditoProjecao emitir(String titular, String cliente, String conta) {
        return transacoes.executar(() -> projetar(dominio.emitir(titular, cliente, conta, agora())));
    }

    public CartaoCreditoProjecao ativar(String titular, String cliente, CartaoCreditoIdentificador id, String senha) {
        return executar(titular, id, cartao -> dominio.ativar(cartao, cliente, senha, agora()));
    }

    public CartaoCreditoProjecao mudarSituacao(String titular, CartaoCreditoIdentificador id, Acao acao) {
        return executar(titular, id, cartao -> {
            switch (acao) {
                case BLOQUEAR -> cartao.bloquear();
                case DESBLOQUEAR -> dominio.desbloquear(cartao);
                case CANCELAR -> cartao.cancelar();
            }
            cartoes.alterar(cartao);
        });
    }

    public CartaoCreditoProjecao alterarLimites(String titular, String cliente, CartaoCreditoIdentificador id,
            BigDecimal total, LimitesPorCanal canais) {
        return executar(titular, id, cartao -> dominio.alterarLimite(cartao, cliente, total, canais, agora()));
    }

    public CartaoCreditoProjecao criarVirtual(String titular, CartaoCreditoIdentificador id) {
        return executar(titular, id, cartao -> {
            var numero = "999999" + String.format(Locale.ROOT, "%013d", ALEATORIO.nextLong(10_000_000_000_000L));
            virtuais.incluir(cartao.criarVirtual(new CartaoVirtualIdentificador(UUID.randomUUID().toString()), numero));
        });
    }

    public CartaoCreditoProjecao descartarVirtual(String titular, CartaoCreditoIdentificador id,
            CartaoVirtualIdentificador virtual) {
        return executar(titular, id, cartao -> dominio.descartar(cartao, virtual));
    }

    public CartaoCreditoProjecao autorizar(String titular, CartaoCreditoIdentificador id, BigDecimal valor, Canal canal,
            Optional<CartaoVirtualIdentificador> virtual, Optional<String> senha) {
        return executar(titular, id, cartao -> dominio.autorizar(cartao, valor, canal, virtual, senha, agora()));
    }

    public CartaoCreditoProjecao confirmar(String titular, CartaoCreditoIdentificador id, AutorizacaoCompraIdentificador compra) {
        return executar(titular, id, cartao -> dominio.confirmar(cartao, compra, agora()));
    }

    public CartaoCreditoProjecao confirmarAvista(String titular, CartaoCreditoIdentificador id,
            AutorizacaoCompraIdentificador compra, String estabelecimento) {
        return executar(titular, id, cartao -> {
            var instante = agora();
            dominio.confirmar(cartao, compra, instante);
            var autorizacao = compras.buscarPorIdentificador(compra);
            var dataCompra = autorizacao.getCriadaEm().atZone(instante.getZone()).toLocalDate();
            comprasFaturaveis.incluir(CompraCartao.realizar(id, compra, estabelecimento, autorizacao.getValor(),
                    1, BigDecimal.ZERO, autorizacao.getCanal(), dataCompra));
        });
    }

    public List<CartaoCreditoIdentificador> listarParaRenovacao() {
        return cartoes.listarParaRenovacao(YearMonth.from(agora()).plusMonths(1));
    }

    public void renovar(CartaoCreditoIdentificador id) {
        transacoes.executar(() -> {
            dominio.renovarSeDevido(id, YearMonth.from(agora()));
            return Boolean.TRUE;
        });
    }

    private CartaoCreditoProjecao executar(String titular, CartaoCreditoIdentificador id, Consumer<CartaoCredito> acao) {
        return transacoes.executar(() -> {
            var cartao = dominio.bloquearDoTitular(id, titular);
            acao.accept(cartao);
            return projetar(cartao);
        });
    }

    private CartaoCreditoProjecao projetar(CartaoCredito cartao) {
        var id = cartao.getIdentificador().orElseThrow();
        var instante = agora().toInstant();
        var autorizacoes = compras.listarDoCartao(id);
        var limite = cartao.calcularLimiteDisponivel(instante, dominio.utilizado(cartao, autorizacoes), autorizacoes);
        return CartaoCreditoProjecao.de(cartao, limite.toPlainString(),
                virtuais.listarDoCartao(id).stream().map(CartaoCreditoProjecao.Virtual::de).toList(),
                autorizacoes.stream().sorted(Comparator.comparing(AutorizacaoCompra::getCriadaEm).reversed())
                        .map(compra -> CartaoCreditoProjecao.Compra.de(compra, instante)).toList());
    }

    private static ZonedDateTime agora() { return ZonedDateTime.now(FUSO); }
}
