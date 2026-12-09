package br.com.cesbank.cesbank.dominio.cartoes.cartaocredito;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.spi.IAutorizacaoCompraRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.LimitesPorCanal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.Situacao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IFaturaCartaoConsulta;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IPerfilCartaoConsulta;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ISenhaCartao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtual;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtualIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.spi.ICartaoVirtualRepositorio;
import br.com.cesbank.cesbank.dominio.Autorizacao;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoAutorizacoes;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import org.apache.commons.lang3.Validate;

public final class CartaoCreditoServico extends
        AgregadoServicoAbstrato<CartaoCreditoIdentificador, CartaoCredito, AgregadoAutorizacoes<CartaoCredito>> {
    public static final String INEXISTENTE_MODELO = "Cartão de crédito não encontrado: %s";

    private final ICartaoCreditoRepositorio cartoes;
    private final ICartaoVirtualRepositorio virtuais;
    private final IAutorizacaoCompraRepositorio compras;
    private final IPerfilCartaoConsulta perfis;
    private final ISenhaCartao senhas;
    private final Optional<IFaturaCartaoConsulta> faturas;

    public CartaoCreditoServico(ISegurancaServico seguranca, ICartaoCreditoRepositorio cartoes,
            ICartaoVirtualRepositorio virtuais, IAutorizacaoCompraRepositorio compras,
            IPerfilCartaoConsulta perfis, ISenhaCartao senhas, Optional<IFaturaCartaoConsulta> faturas) {
        super(seguranca, cartoes, "Cartão já cadastrado: %s", INEXISTENTE_MODELO);
        this.cartoes = cartoes;
        this.virtuais = virtuais;
        this.compras = compras;
        this.perfis = perfis;
        this.senhas = senhas;
        this.faturas = faturas;
    }

    @Override
    public AgregadoAutorizacoes<CartaoCredito> criarAutorizacoes(Optional<CartaoCreditoIdentificador> id) {
        boolean permitido = getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name())
                || getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
        return new AgregadoAutorizacoes<>(false, id.isEmpty() && permitido, false, false);
    }

    public PoliticaCartao.Decisao analisar(String titular, String conta, ZonedDateTime agora) {
        return PoliticaCartao.analisar(perfis.consultar(titular, conta, agora), agora.toLocalDate());
    }

    public CartaoCredito emitir(String titular, String cliente, String conta, ZonedDateTime agora) {
        perfis.bloquearConta(cliente, conta);
        var decisao = analisar(cliente, conta, agora);
        Validate.validState(decisao.aprovada(), decisao.criterio());
        Validate.validState(!cartoes.existeNaoCanceladoNaConta(conta),
                "Cancele o cartão físico anterior antes de emitir outro para a conta.");
        var limite = decisao.limite();
        return cartoes.incluir(new CartaoCredito(new CartaoCreditoIdentificador(UUID.randomUUID().toString()),
                titular, conta, decisao.criterio(), YearMonth.from(agora).plusMonths(PoliticaCartao.VALIDADE_MESES),
                limite, new LimitesPorCanal(limite, limite, limite)));
    }

    public CartaoCredito bloquearDoTitular(CartaoCreditoIdentificador id, String titular) {
        return validarTitular(cartoes.bloquear(id), titular);
    }

    public CartaoCredito buscarDoTitular(CartaoCreditoIdentificador id, String titular) {
        return validarTitular(cartoes.buscarPorIdentificador(id), titular);
    }

    private static CartaoCredito validarTitular(CartaoCredito cartao, String titular) {
        if (!cartao.getTitular().equals(titular)) {
            throw new NoSuchElementException("Cartão de crédito não encontrado.");
        }
        return cartao;
    }

    public void ativar(CartaoCredito cartao, String cliente, String senha, ZonedDateTime agora) {
        var perfil = perfis.consultar(cliente, cartao.getConta(), agora);
        PoliticaCartao.validarSenha(senha, perfil.nascimento());
        cartao.ativar();
        senhas.definir(cartao.getIdentificador().orElseThrow(), senha);
        cartoes.alterar(cartao);
    }

    public void desbloquear(CartaoCredito cartao) {
        var identificador = cartao.getIdentificador().orElseThrow();
        Validate.validState(faturas.filter(fatura -> fatura.bloqueadoPorFatura(identificador)).isEmpty(),
                "O cartão está bloqueado por inadimplência. Regularize a fatura para desbloqueá-lo.");
        cartao.desbloquear();
    }

    public void alterarLimite(CartaoCredito cartao, String cliente, BigDecimal limite, LimitesPorCanal canais,
            ZonedDateTime agora) {
        if (limite.compareTo(cartao.getLimiteTotal()) > 0) {
            var decisao = analisar(cliente, cartao.getConta(), agora);
            Validate.validState(decisao.aprovada() && limite.compareTo(decisao.limite()) <= 0,
                    "O aumento não foi aprovado pela análise de crédito.");
        }
        var autorizacoes = compras.listarDoCartao(cartao.getIdentificador().orElseThrow());
        cartao.aplicarLimiteAprovado(limite, canais, agora.toInstant(), utilizado(cartao, autorizacoes), autorizacoes);
        cartoes.alterar(cartao);
    }

    public AutorizacaoCompra autorizar(CartaoCredito cartao, BigDecimal valor, Canal canal,
            Optional<CartaoVirtualIdentificador> virtual, Optional<String> senha, ZonedDateTime agora) {
        var id = cartao.getIdentificador().orElseThrow();
        var autorizacoes = compras.listarDoCartao(id);
        boolean exigeSenha = canal == Canal.APROXIMACAO && valor.compareTo(PoliticaCartao.TETO_APROXIMACAO) > 0;
        return compras.incluir(cartao.autorizarCompra(new AutorizacaoCompraIdentificador(UUID.randomUUID().toString()),
                valor, canal, virtual.map(virtuais::buscarPorIdentificador), agora,
                agora.plusMinutes(PoliticaCartao.RESERVA_MINUTOS).toInstant(), PoliticaCartao.TETO_APROXIMACAO,
                exigeSenha && senha.filter(s -> s.matches("[0-9]{4}")).filter(s -> senhas.confere(id, s)).isPresent(),
                utilizado(cartao, autorizacoes), autorizacoes));
    }

    public BigDecimal utilizado(CartaoCredito cartao, List<AutorizacaoCompra> autorizacoes) {
        var posicao = faturas.flatMap(f -> f.consultar(cartao.getIdentificador().orElseThrow()));
        var incorporadas = posicao.map(IFaturaCartaoConsulta.Posicao::incorporadas).orElseGet(java.util.Set::of);
        var confirmadoNaF10 = autorizacoes.stream()
                .filter(a -> a.getSituacao() == AutorizacaoCompra.Situacao.CONFIRMADA)
                .filter(a -> !incorporadas.contains(a.getIdentificador().orElseThrow()))
                .map(AutorizacaoCompra::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
        return posicao.map(IFaturaCartaoConsulta.Posicao::utilizado).orElse(BigDecimal.ZERO).add(confirmadoNaF10);
    }

    public void renovarSeDevido(CartaoCreditoIdentificador id, YearMonth mes) {
        var cartao = cartoes.bloquear(id);
        if (cartao.getSituacao() != Situacao.ATIVO || cartao.getValidade().isAfter(mes.plusMonths(1))) {
            return;
        }
        var posicao = faturas.flatMap(f -> f.consultar(id));
        boolean atrasoOuDesconhecido = posicao.map(IFaturaCartaoConsulta.Posicao::emAtraso).orElseGet(() ->
                compras.listarDoCartao(id).stream().anyMatch(a -> a.getSituacao() == AutorizacaoCompra.Situacao.CONFIRMADA));
        if (!atrasoOuDesconhecido) {
            cartao.renovar(mes.plusMonths(PoliticaCartao.VALIDADE_MESES), false);
            cartoes.alterar(cartao);
        }
    }

    public void confirmar(CartaoCredito cartao, AutorizacaoCompraIdentificador compra, ZonedDateTime agora) {
        var autorizacao = compras.buscarPorIdentificador(compra);
        if (!autorizacao.getCartaoCredito().equals(cartao.getIdentificador().orElseThrow())) {
            throw new NoSuchElementException("Autorização não encontrada.");
        }
        autorizacao.confirmar(agora.toInstant());
        compras.alterar(autorizacao);
    }

    public void descartar(CartaoCredito cartao, CartaoVirtualIdentificador id) {
        CartaoVirtual virtual = virtuais.buscarPorIdentificador(id);
        if (!virtual.getCartaoCredito().equals(cartao.getIdentificador().orElseThrow())) {
            throw new NoSuchElementException("Cartão virtual não encontrado.");
        }
        virtual.descartar();
        virtuais.alterar(virtual);
    }
}
