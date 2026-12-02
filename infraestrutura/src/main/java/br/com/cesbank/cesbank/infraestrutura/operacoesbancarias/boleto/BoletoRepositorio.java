package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import java.util.NoSuchElementException;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.LinhaDigitavel;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoServico;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.pagamentoboleto.IPagamentoBoletoRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.rejeicaoboleto.IRejeicaoBoletoRepositorioJpa;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

public class BoletoRepositorio extends AgregadoRepositorioAbstrato<BoletoIdentificador, Boleto, Long, BoletoJpa>
        implements IBoletoRepositorio {
    private final IBoletoRepositorioJpa boletos;
    private final IRejeicaoBoletoRepositorioJpa rejeicoes;
    private final IPagamentoBoletoRepositorioJpa pagamentos;

    public BoletoRepositorio(IBoletoRepositorioJpa boletos, IRejeicaoBoletoRepositorioJpa rejeicoes,
            IPagamentoBoletoRepositorioJpa pagamentos) {
        super(boletos, BoletoServico.INEXISTENTE_MODELO);
        this.boletos = boletos;
        this.rejeicoes = requireNonNull(rejeicoes);
        this.pagamentos = requireNonNull(pagamentos);
    }

    @Override
    public Boleto buscarPorLinhaDigitavel(LinhaDigitavel linhaDigitavel) {
        return boletos.findByLinhaDigitavel(requireNonNull(linhaDigitavel).toString()).map(this::paraAgregado)
                .orElseThrow(() -> new NoSuchElementException("Boleto não encontrado para o código informado."));
    }

    @Override
    public Boleto bloquearPorIdentificador(BoletoIdentificador identificador) {
        return boletos.bloquear(identificador.toString()).map(this::paraAgregado)
                .orElseThrow(() -> new AgregadoInexistenteExcecao(BoletoServico.INEXISTENTE_MODELO.formatted(identificador)));
    }

    @Override
    protected BoletoJpa paraJpa(Boleto boleto) {
        var rejeicao = boleto.getRejeicao().map(id -> rejeicoes.findByIdentificador(id.toString())
                .orElseThrow(() -> new AgregadoInexistenteExcecao(RejeicaoBoletoServico.INEXISTENTE_MODELO.formatted(id)))).orElse(null);
        return new BoletoJpa(boletos.buscarChave(boleto.getIdentificador().orElseThrow().toString())
                .orElse(null), boleto, rejeicao);
    }

    @Override
    protected Boleto paraAgregado(BoletoJpa boleto) {
        var pagamento = pagamentos.buscarIdentificadorPorBoleto(boleto.getIdentificador())
                .map(PagamentoBoletoIdentificador::new);
        return boleto.paraDominio(pagamento);
    }

    @Override
    protected Long paraIdentificadorJpa(BoletoIdentificador identificador) {
        return boletos.buscarChave(requireNonNull(identificador).toString())
                .orElseThrow(() -> new AgregadoInexistenteExcecao(BoletoServico.INEXISTENTE_MODELO.formatted(identificador)));
    }

    @Override
    public boolean existePorIdentificador(BoletoIdentificador identificador) {
        return boletos.buscarChave(requireNonNull(identificador).toString()).isPresent();
    }
}
