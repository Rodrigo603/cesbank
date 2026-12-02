package br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto;

public final class IntegracaoBoletoIndisponivelExcecao extends RuntimeException {
    public IntegracaoBoletoIndisponivelExcecao(String mensagem) {
        super(mensagem);
    }
}
