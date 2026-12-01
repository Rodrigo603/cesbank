package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.NoSuchElementException;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IRegistroCobrancaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.ComprovanteBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IOperacoesContaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IPagamentoBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IRejeicaoBoletoRepositorio;

public final class BoletoAplicacaoServico {
    private final IBoletoRepositorio boletos;
    private final BoletoServico consulta;
    private final IPagamentoBoletoRepositorio pagamentos;
    private final IRejeicaoBoletoRepositorio rejeicoes;

    public BoletoAplicacaoServico(IBoletoRepositorio boletos, IPagamentoBoletoRepositorio pagamentos,
            IRejeicaoBoletoRepositorio rejeicoes) {
        this.boletos = requireNonNull(boletos);
        this.consulta = new BoletoServico(boletos);
        this.pagamentos = requireNonNull(pagamentos);
        this.rejeicoes = requireNonNull(rejeicoes);
    }

    public List<BoletoProjecao> listar(IRegistroCobrancaBoleto registro, String cliente) {
        return requireNonNull(registro).listarVinculados(cliente).stream()
                .distinct()
                .map(boletos::buscarPorIdentificador)
                .filter(boleto -> boleto.getSituacao() != Boleto.Situacao.LIQUIDADO)
                .map(boleto -> projetar(boleto, true))
                .toList();
    }

    public BoletoProjecao consultar(String codigo) {
        return projetar(consulta.consultarPorCodigo(codigo), false);
    }

    public ComprovanteBoleto emitirComprovante(BoletoIdentificador identificador, String cliente,
            IOperacoesContaBoleto contas) {
        var boleto = boletos.buscarPorIdentificador(requireNonNull(identificador));
        var pagamento = boleto.getPagamento().map(pagamentos::buscarPorIdentificador)
                .orElseThrow(() -> new NoSuchElementException("O boleto ainda não possui um comprovante."));
        contas.validarTitularidade(cliente, pagamento.getContaPagadora());
        return ComprovanteBoleto.emitir(boleto, pagamento);
    }

    private BoletoProjecao projetar(Boleto boleto, boolean exibirRecurso) {
        String situacao = boleto.getSituacao().name();
        @Nullable String recurso = null;
        if (exibirRecurso && boleto.getSituacao() == Boleto.Situacao.REJEITADO) {
            var rejeicao = rejeicoes.buscarPorIdentificador(boleto.getRejeicao().orElseThrow());
            if (rejeicao.getSituacao() == RejeicaoBoleto.Situacao.RECORRIDA) {
                situacao = "REJEITADO_RECORRIDO";
                recurso = rejeicao.getIdentificador().orElseThrow().toString();
            }
        }
        return new BoletoProjecao(boleto.getIdentificador().orElseThrow().toString(), boleto.getLinhaDigitavel(),
                boleto.getBeneficiario(), boleto.getValorNominal().toPlainString(), boleto.getVencimento(), situacao,
                recurso);
    }
}
