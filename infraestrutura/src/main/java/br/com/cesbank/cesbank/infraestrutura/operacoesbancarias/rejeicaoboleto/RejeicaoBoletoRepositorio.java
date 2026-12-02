package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.rejeicaoboleto;

import static java.util.Objects.requireNonNull;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IRejeicaoBoletoRepositorio;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

public class RejeicaoBoletoRepositorio
        extends AgregadoRepositorioAbstrato<RejeicaoBoletoIdentificador, RejeicaoBoleto, Long, RejeicaoBoletoJpa>
        implements IRejeicaoBoletoRepositorio {
    private final IRejeicaoBoletoRepositorioJpa rejeicoes;

    public RejeicaoBoletoRepositorio(IRejeicaoBoletoRepositorioJpa rejeicoes) {
        super(rejeicoes, RejeicaoBoletoServico.INEXISTENTE_MODELO);
        this.rejeicoes = rejeicoes;
    }

    @Override
    protected RejeicaoBoletoJpa paraJpa(RejeicaoBoleto rejeicao) {
        return new RejeicaoBoletoJpa(rejeicoes.buscarChave(rejeicao.getIdentificador().orElseThrow().toString())
                .orElse(null), rejeicao);
    }

    @Override
    protected RejeicaoBoleto paraAgregado(RejeicaoBoletoJpa rejeicao) {
        return rejeicao.paraDominio();
    }

    @Override
    protected Long paraIdentificadorJpa(RejeicaoBoletoIdentificador identificador) {
        return rejeicoes.buscarChave(requireNonNull(identificador).toString())
                .orElseThrow(() -> new AgregadoInexistenteExcecao(RejeicaoBoletoServico.INEXISTENTE_MODELO.formatted(identificador)));
    }

    @Override
    public boolean existePorIdentificador(RejeicaoBoletoIdentificador identificador) {
        return rejeicoes.buscarChave(requireNonNull(identificador).toString()).isPresent();
    }
}
