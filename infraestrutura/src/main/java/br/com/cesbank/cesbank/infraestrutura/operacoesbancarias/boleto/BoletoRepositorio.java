package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import java.util.NoSuchElementException;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.LinhaDigitavel;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoIdentificador;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.pagamentoboleto.IPagamentoBoletoRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.rejeicaoboleto.IRejeicaoBoletoRepositorioJpa;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

@Transactional
public class BoletoRepositorio extends AgregadoRepositorioAbstrato<BoletoIdentificador, Boleto, String, BoletoJpa>
        implements IBoletoRepositorio {
    private static final String INEXISTENTE = "Boleto %s não encontrado.";
    private final IBoletoRepositorioJpa boletos;
    private final IRejeicaoBoletoRepositorioJpa rejeicoes;
    private final IPagamentoBoletoRepositorioJpa pagamentos;

    public BoletoRepositorio(IBoletoRepositorioJpa boletos, IRejeicaoBoletoRepositorioJpa rejeicoes,
            IPagamentoBoletoRepositorioJpa pagamentos) {
        super(boletos, INEXISTENTE);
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
    @Transactional(propagation = Propagation.MANDATORY)
    public Boleto bloquearPorIdentificador(BoletoIdentificador identificador) {
        return boletos.bloquear(paraIdentificadorJpa(identificador)).map(this::paraAgregado)
                .orElseThrow(() -> new AgregadoInexistenteExcecao(INEXISTENTE.formatted(identificador)));
    }

    @Override
    protected BoletoJpa paraJpa(Boleto boleto) {
        var rejeicao = boleto.getRejeicao().map(id -> rejeicoes.getReferenceById(id.toString())).orElse(null);
        return new BoletoJpa(boleto, rejeicao);
    }

    @Override
    protected Boleto paraAgregado(BoletoJpa boleto) {
        var pagamento = pagamentos.buscarIdentificadorPorBoleto(boleto.getIdentificador())
                .map(PagamentoBoletoIdentificador::new);
        return boleto.paraDominio(pagamento);
    }

    @Override
    protected String paraIdentificadorJpa(BoletoIdentificador identificador) {
        return requireNonNull(identificador).toString();
    }
}
