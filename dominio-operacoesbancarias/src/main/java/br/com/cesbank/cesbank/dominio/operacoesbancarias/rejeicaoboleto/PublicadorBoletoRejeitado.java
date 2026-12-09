package br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto;

import static java.util.Objects.requireNonNull;

import java.util.List;

final class PublicadorBoletoRejeitado {
    private final List<IObservadorBoletoRejeitado> observadores;

    PublicadorBoletoRejeitado(List<IObservadorBoletoRejeitado> observadores) {
        this.observadores = List.copyOf(observadores);
    }

    void publicar(BoletoRejeitado evento) {
        requireNonNull(evento);
        // O registro dos avisos participa da mesma transação da rejeição.
        observadores.forEach(observador -> observador.aoRejeitar(evento));
    }
}
