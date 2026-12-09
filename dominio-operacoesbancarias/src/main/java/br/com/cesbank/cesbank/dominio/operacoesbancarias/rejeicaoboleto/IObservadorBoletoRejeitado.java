package br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto;

@FunctionalInterface
interface IObservadorBoletoRejeitado {
    void aoRejeitar(BoletoRejeitado evento);
}
