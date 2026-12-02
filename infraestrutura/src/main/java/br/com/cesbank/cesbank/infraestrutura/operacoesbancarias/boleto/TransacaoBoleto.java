package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import java.util.function.Supplier;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.ITransacaoBoleto;

@Component
public class TransacaoBoleto implements ITransacaoBoleto {
    @Override
    public <T> T executar(Supplier<T> operacao) {
        requireNonNull(operacao);
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("A operação de boleto exige uma transação do chamador.");
        }
        return operacao.get();
    }
}
