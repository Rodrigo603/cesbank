package br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto;

import static java.util.Objects.requireNonNull;

import java.util.Optional;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.IntegracaoBoletoIndisponivelExcecao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IAvisoRejeicaoBoleto;

final class AvisoBeneficiarioObservador implements IObservadorBoletoRejeitado {
    private final Optional<IAvisoRejeicaoBoleto> avisos;

    AvisoBeneficiarioObservador(Optional<IAvisoRejeicaoBoleto> avisos) {
        this.avisos = requireNonNull(avisos);
    }

    @Override
    public void aoRejeitar(BoletoRejeitado evento) {
        requireNonNull(evento);
        avisos.orElseThrow(() -> new IntegracaoBoletoIndisponivelExcecao(
                "Integração de notificações indisponível para boletos."))
                .registrarAvisoAoBeneficiario(evento.boleto(), evento.rejeicao());
    }
}
