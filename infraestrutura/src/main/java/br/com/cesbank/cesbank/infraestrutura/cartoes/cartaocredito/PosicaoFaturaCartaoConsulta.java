package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.util.Optional;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IFaturaCartaoConsulta;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.spi.ICompraCartaoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.Fatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.SituacaoFatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.spi.IFaturaRepositorio;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

final class PosicaoFaturaCartaoConsulta implements IFaturaCartaoConsulta {
    private final IFaturaRepositorio faturas;
    private final ICompraCartaoRepositorio compras;
    private final IRelogio relogio;

    PosicaoFaturaCartaoConsulta(IFaturaRepositorio faturas, ICompraCartaoRepositorio compras, IRelogio relogio) {
        this.faturas = faturas;
        this.compras = compras;
        this.relogio = relogio;
    }

    @Override
    public Optional<Posicao> consultar(CartaoCreditoIdentificador cartao) {
        var hoje = relogio.hoje();
        var ciclo = faturas.buscarAberta(cartao).map(Fatura::getCiclo)
                .orElseGet(() -> CicloFaturamento.daData(hoje));
        var utilizado = compras.somarPrincipalAPartirDoCiclo(cartao, ciclo)
                .add(faturas.somarSaldoDevedor(cartao));
        var emAtraso = faturas.pesquisarEmCobranca(cartao).stream()
                .anyMatch(fatura -> fatura.getSituacao() == SituacaoFatura.EM_ATRASO
                        || hoje.isAfter(fatura.getDataVencimento()));
        return Optional.of(new Posicao(utilizado, emAtraso, compras.listarAutorizacoesDoCartao(cartao)));
    }

    @Override
    public boolean bloqueadoPorFatura(CartaoCreditoIdentificador cartao) {
        return faturas.buscarQueBloqueouCartao(cartao).isPresent();
    }
}
