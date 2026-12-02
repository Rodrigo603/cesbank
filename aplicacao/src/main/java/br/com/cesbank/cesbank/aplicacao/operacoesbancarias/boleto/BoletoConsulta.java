package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto;

import java.util.List;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import dev.sauloaraujo.d5.framework.aplicacao.IOrdenacao;
import dev.sauloaraujo.d5.framework.aplicacao.impl.Consulta;

public final class BoletoConsulta extends Consulta<BoletoConsulta.Ordenacao> {
    public enum Ordenacao implements IOrdenacao<BoletoProjecao> {
        VENCIMENTO, BENEFICIARIO
    }

    private final List<BoletoIdentificador> vinculados;

    public BoletoConsulta(Optional<Ordenacao> ordenacao, Optional<Boolean> descendente,
            Optional<Integer> indicePagina, Optional<Integer> tamanhoPagina) {
        super(ordenacao.or(() -> Optional.of(Ordenacao.VENCIMENTO)), descendente, indicePagina, tamanhoPagina);
        vinculados = List.of();
    }

    private BoletoConsulta(BoletoConsulta origem, List<BoletoIdentificador> vinculados) {
        super(origem.getOrdenacao(), Optional.of(origem.isDescendente()), Optional.of(origem.getIndicePagina()),
                Optional.of(origem.getTamanhoPagina()));
        this.vinculados = List.copyOf(vinculados);
    }

    public BoletoConsulta paraVinculados(List<BoletoIdentificador> vinculados) {
        return new BoletoConsulta(this, vinculados);
    }

    public List<BoletoIdentificador> vinculados() {
        return vinculados;
    }
}
