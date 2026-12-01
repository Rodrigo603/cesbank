package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.rejeicaoboleto;

import static java.util.Objects.requireNonNull;

import org.springframework.transaction.annotation.Transactional;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IRejeicaoBoletoRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

@Transactional
public class RejeicaoBoletoRepositorio
        extends AgregadoRepositorioAbstrato<RejeicaoBoletoIdentificador, RejeicaoBoleto, String, RejeicaoBoletoJpa>
        implements IRejeicaoBoletoRepositorio {
    public RejeicaoBoletoRepositorio(IRejeicaoBoletoRepositorioJpa rejeicoes) {
        super(rejeicoes, "Rejeição de boleto %s não encontrada.");
    }

    @Override
    protected RejeicaoBoletoJpa paraJpa(RejeicaoBoleto rejeicao) {
        return new RejeicaoBoletoJpa(rejeicao);
    }

    @Override
    protected RejeicaoBoleto paraAgregado(RejeicaoBoletoJpa rejeicao) {
        return rejeicao.paraDominio();
    }

    @Override
    protected String paraIdentificadorJpa(RejeicaoBoletoIdentificador identificador) {
        return requireNonNull(identificador).toString();
    }
}
