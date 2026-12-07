package br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.spi;

import java.util.function.Supplier;

public interface ITransacaoCartao {
    <T> T executar(Supplier<T> operacao);
}
