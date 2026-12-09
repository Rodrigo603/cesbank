package br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtual;

public record CartaoCreditoProjecao(String identificador, String conta, String situacao, String validade,
        String criterioEmissao, String limiteTotal, String limiteDisponivel, Canais limitesPorCanal,
        List<Virtual> virtuais, List<Compra> compras) {
    public record Canais(String presencial, String naoPresencial, String aproximacao) {}
    public record Virtual(String identificador, String numeroMascarado, boolean descartado) {
        static Virtual de(CartaoVirtual virtual) {
            return new Virtual(virtual.getIdentificador().orElseThrow().toString(),
                    virtual.getNumeroMascarado(), virtual.isDescartado());
        }
    }
    public record Compra(String identificador, String valor, String canal, String situacao, Instant expiraEm,
            Optional<String> cartaoVirtual) {
        static Compra de(AutorizacaoCompra compra, Instant agora) {
            var situacao = compra.getSituacao();
            if (situacao == AutorizacaoCompra.Situacao.RESERVADA && !agora.isBefore(compra.getExpiraEm())) {
                situacao = AutorizacaoCompra.Situacao.EXPIRADA;
            }
            return new Compra(compra.getIdentificador().orElseThrow().toString(), compra.getValor().toPlainString(),
                    compra.getCanal().name(), situacao.name(), compra.getExpiraEm(),
                    compra.getCartaoVirtual().map(Object::toString));
        }
    }

    static CartaoCreditoProjecao de(CartaoCredito cartao, String disponivel, List<Virtual> virtuais, List<Compra> compras) {
        var canais = cartao.getLimitesPorCanal();
        return new CartaoCreditoProjecao(cartao.getIdentificador().orElseThrow().toString(), cartao.getConta(),
                cartao.getSituacao().name(), cartao.getValidade().toString(), cartao.getCriterioEmissao(),
                cartao.getLimiteTotal().toPlainString(), disponivel,
                new Canais(canais.presencial().toPlainString(), canais.naoPresencial().toPlainString(),
                        canais.aproximacao().toPlainString()),
                List.copyOf(virtuais), List.copyOf(compras));
    }
}
