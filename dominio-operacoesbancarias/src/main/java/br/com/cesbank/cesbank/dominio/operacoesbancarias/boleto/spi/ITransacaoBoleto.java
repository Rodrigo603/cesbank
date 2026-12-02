package br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi;

import java.util.function.Supplier;

public interface ITransacaoBoleto {
    /** Confirma todas as gravações em conjunto ou desfaz todas se a operação falhar. */
    <T> T executar(Supplier<T> operacao);
}
