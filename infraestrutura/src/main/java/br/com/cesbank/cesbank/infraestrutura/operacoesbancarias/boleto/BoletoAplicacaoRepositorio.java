package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoConsulta;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoConsulta.Ordenacao;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoProjecao;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.spi.IBoletoAplicacaoRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;

public final class BoletoAplicacaoRepositorio
        extends AgregadoAplicacaoRepositorioAbstrato<BoletoProjecao, Ordenacao, BoletoConsulta>
        implements IBoletoAplicacaoRepositorio {
    private final IBoletoRepositorioJpa boletos;

    public BoletoAplicacaoRepositorio(IBoletoRepositorioJpa boletos) {
        this.boletos = requireNonNull(boletos);
    }

    @Override
    protected Page<BoletoProjecao> pesquisar(BoletoConsulta consulta, Pageable pagina) {
        if (consulta.vinculados().isEmpty()) {
            return Page.empty(pagina);
        }
        return boletos.pesquisarVinculados(consulta.vinculados().stream().map(Object::toString).toList(), pagina);
    }

    @Override
    protected String paraPropriedadeOrdenacao(Ordenacao ordenacao) {
        return switch (ordenacao) {
            case VENCIMENTO -> "vencimento";
            case BENEFICIARIO -> "beneficiario";
        };
    }
}
