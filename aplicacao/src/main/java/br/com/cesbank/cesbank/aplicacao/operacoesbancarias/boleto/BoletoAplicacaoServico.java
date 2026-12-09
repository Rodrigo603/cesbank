package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.spi.IBoletoAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoAutorizacoes;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.IntegracaoBoletoIndisponivelExcecao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IClienteOperacoesConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IRegistroCobrancaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.ComprovanteBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IPagamentoBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IRejeicaoBoletoRepositorio;

import dev.sauloaraujo.d5.framework.aplicacao.IConsultaResultado;
import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;

public final class BoletoAplicacaoServico extends
        AgregadoAplicacaoServicoAbstrato<BoletoIdentificador, Boleto, BoletoAutorizacoes<Boleto>,
                BoletoProjecao, BoletoConsulta> {
    private final IBoletoRepositorio boletos;
    private final BoletoServico consulta;
    private final IPagamentoBoletoRepositorio pagamentos;
    private final IRejeicaoBoletoRepositorio rejeicoes;

    private final PagamentoBoletoServico liquidacao;
    private final Optional<IRegistroCobrancaBoleto> registro;
    private final Optional<IClienteOperacoesConsulta> identidade;

    public BoletoAplicacaoServico(IBoletoAplicacaoRepositorio repositorio, BoletoServico consulta,
            IBoletoRepositorio boletos, IPagamentoBoletoRepositorio pagamentos, IRejeicaoBoletoRepositorio rejeicoes,
            PagamentoBoletoServico liquidacao, Optional<IRegistroCobrancaBoleto> registro,
            Optional<IClienteOperacoesConsulta> identidade) {
        super(repositorio, consulta);
        this.boletos = requireNonNull(boletos);
        this.consulta = consulta;
        this.pagamentos = requireNonNull(pagamentos);
        this.rejeicoes = requireNonNull(rejeicoes);
        this.liquidacao = requireNonNull(liquidacao);
        this.registro = requireNonNull(registro);
        this.identidade = requireNonNull(identidade);
    }

    @Override
    public IConsultaResultado<BoletoProjecao> pesquisar(BoletoConsulta consulta) {
        return super.pesquisar(requireNonNull(consulta).paraVinculados(identificadoresVinculados()));
    }

    public String clienteAutenticado() {
        if (!consulta.criarAutorizacoes(Optional.empty()).getOperar()) {
            throw new NaoAutorizadoExcecao("Ação não autorizada");
        }
        return identidade.orElseThrow(() -> new IntegracaoBoletoIndisponivelExcecao(
                "Integração de associação usuário e cliente indisponível para boletos.")).clienteAutenticado();
    }

    public IRegistroCobrancaBoleto registro() {
        return registro.orElseThrow(() -> new IntegracaoBoletoIndisponivelExcecao(
                "Integração de registro de cobrança indisponível para boletos."));
    }

    public List<BoletoProjecao> listar() {
        return identificadoresVinculados().stream()
                .distinct()
                .map(boletos::buscarPorIdentificador)
                .filter(boleto -> boleto.getSituacao() != Boleto.Situacao.LIQUIDADO)
                .map(boleto -> projetar(boleto, true))
                .toList();
    }

    public List<BoletoProjecao> listarRecursosPendentes() {
        return registro().listarComoBeneficiario(clienteAutenticado()).stream()
                .distinct()
                .map(boletos::buscarPorIdentificador)
                .filter(boleto -> boleto.getSituacao() == Boleto.Situacao.REJEITADO)
                .filter(boleto -> boleto.getRejeicao().map(rejeicoes::buscarPorIdentificador)
                        .filter(rejeicao -> rejeicao.getSituacao() == RejeicaoBoleto.Situacao.AGUARDANDO_RECURSO)
                        .isPresent())
                .map(boleto -> projetar(boleto, false))
                .toList();
    }

    private List<BoletoIdentificador> identificadoresVinculados() {
        String cliente = clienteAutenticado();
        return registro().listarVinculados(cliente);
    }

    public BoletoProjecao consultar(String codigo) {
        return projetar(consulta.consultarPorCodigo(codigo), false);
    }

    public ComprovanteBoleto emitirComprovante(BoletoIdentificador identificador, String cliente) {
        var boleto = boletos.buscarPorIdentificador(requireNonNull(identificador));
        var pagamento = boleto.getPagamento().map(pagamentos::buscarPorIdentificador)
                .orElseThrow(() -> new NoSuchElementException("O boleto ainda não possui um comprovante."));
        liquidacao.validarTitularidade(cliente, pagamento.getContaPagadora());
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
