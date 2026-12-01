package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import java.util.function.Supplier;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.ITransacaoBoleto;

@Component
public class TransacaoBoleto implements ITransacaoBoleto {
    @Override
    @Transactional
    public <T> T executar(Supplier<T> operacao) {
        return requireNonNull(operacao).get();
    }
}
