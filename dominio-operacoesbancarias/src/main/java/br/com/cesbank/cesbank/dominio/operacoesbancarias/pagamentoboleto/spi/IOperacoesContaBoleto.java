package br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto;

public interface IOperacoesContaBoleto {
    void validarTitularidade(String cliente, String conta);

    /**
     * Verifica saldo e limite diário e registra o débito do tipo BOLETO na mesma
     * transação da liquidação. Usa o identificador do pagamento como referência.
     */
    void debitar(PagamentoBoleto pagamento);
}
